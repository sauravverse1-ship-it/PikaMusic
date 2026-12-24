package com.nexamusic.music.utils

import android.content.Context
import android.os.Build
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors device thermal status (API 29+) and Battery Saver mode via a zero-polling
 * [PowerManager.OnThermalStatusChangedListener], automatically pacing decorative
 * animations and glass blur layers so Pika Music stays smooth and cool during long sessions.
 *
 * Adapted from Music Paglu (GPL-3.0, https://github.com/sudhanshu632008-hash/Musicpaglu).
 */
object ThermalGuard {

    enum class Level { NORMAL, WARM, HOT }

    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _level = MutableStateFlow(Level.NORMAL)
    val level: StateFlow<Level> = _level.asStateFlow()

    private val _throttled = MutableStateFlow(false)
    val throttled: StateFlow<Boolean> = _throttled.asStateFlow()

    private val _pauseDecorative = MutableStateFlow(false)
    val pauseDecorative: StateFlow<Boolean> = _pauseDecorative.asStateFlow()

    private var thermalListener: Any? = null

    fun setEnabled(context: Context, enabled: Boolean) {
        _enabled.value = enabled
        if (enabled) {
            attach(context)
        } else {
            detach(context)
            _level.value = Level.NORMAL
            _throttled.value = false
            _pauseDecorative.value = false
        }
    }

    fun attach(context: Context) {
        if (!_enabled.value) return
        val appContext = context.applicationContext
        refresh(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener == null) {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                update(status, runCatching { pm.isPowerSaveMode }.getOrDefault(false))
            }
            runCatching {
                pm.addThermalStatusListener(listener)
                thermalListener = listener
            }
        }
    }

    fun detach(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener ?: return
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            runCatching { pm?.removeThermalStatusListener(listener) }
            thermalListener = null
        }
    }

    fun refresh(context: Context) {
        if (!_enabled.value) return
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val powerSave = runCatching { pm.isPowerSaveMode }.getOrDefault(false)
        val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { pm.currentThermalStatus }.getOrDefault(PowerManager.THERMAL_STATUS_NONE)
        } else {
            0
        }
        update(status, powerSave)
    }

    internal fun computeLevel(thermalStatus: Int, powerSave: Boolean, sdkInt: Int = Build.VERSION.SDK_INT): Level = when {
        sdkInt >= Build.VERSION_CODES.Q && thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> Level.HOT
        powerSave || (sdkInt >= Build.VERSION_CODES.Q && thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) -> Level.WARM
        else -> Level.NORMAL
    }

    private fun update(thermalStatus: Int, powerSave: Boolean) {
        if (!_enabled.value) return
        val next = computeLevel(thermalStatus, powerSave)
        _level.value = next
        _throttled.value = next != Level.NORMAL
        _pauseDecorative.value = next == Level.HOT
    }

    fun frameIntervalNanos(baseMinFrameNanos: Long, lowRamDevice: Boolean): Long = when {
        _level.value == Level.HOT -> 66_000_000L // ~15 fps fallback (animations paused separately)
        _level.value == Level.WARM -> maxOf(baseMinFrameNanos, 33_000_000L) // ~30 fps when warm/battery saver
        lowRamDevice -> maxOf(baseMinFrameNanos, 33_000_000L)
        else -> baseMinFrameNanos // unlocked native 60-120+ fps VSync
    }

    fun glassScale(baseScale: Float): Float = when (_level.value) {
        Level.NORMAL -> baseScale
        Level.WARM -> (baseScale * 0.65f).coerceAtLeast(0.25f)
        Level.HOT -> 0.25f
    }

    fun allowExtraGlassLayers(userEnabled: Boolean): Boolean =
        userEnabled && _level.value != Level.HOT
}
