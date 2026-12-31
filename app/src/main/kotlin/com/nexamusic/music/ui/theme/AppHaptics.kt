/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.theme

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext

/**
 * Reliable app-wide haptics driven directly on the platform [Vibrator].
 *
 * Fixes silent drops across Samsung / Xiaomi / Vivo / Realme / OnePlus OEM ROMs by:
 * 1. Checking [Vibrator.areEffectsSupported] before using predefined effects.
 * 2. Falling back to crisp waveform / one-shot pulses instead of silent Composition primitives.
 * 3. Passing explicit [VibrationAttributes.USAGE_MEDIA] (API 33+) / [AudioAttributes.USAGE_GAME]
 *    (API 21–32) so disabling system "Touch interactions" vibration does not kill feedback.
 */
class AppHaptics(private val vibrator: Vibrator?) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        when (hapticFeedbackType) {
            HapticFeedbackType.LongPress,
            HapticFeedbackType.Confirm,
            HapticFeedbackType.Reject -> {
                if (!tryPredefined(v, VibrationEffect.EFFECT_HEAVY_CLICK)) {
                    playOneShotHaptic(v, ms = 24L, amplitude = 235)
                }
            }
            HapticFeedbackType.TextHandleMove,
            HapticFeedbackType.SegmentTick,
            HapticFeedbackType.SegmentFrequentTick -> {
                if (!tryPredefined(v, VibrationEffect.EFFECT_TICK)) {
                    playOneShotHaptic(v, ms = 11L, amplitude = 135)
                }
            }
            else -> {
                if (!tryPredefined(v, VibrationEffect.EFFECT_CLICK)) {
                    playOneShotHaptic(v, ms = 15L, amplitude = 185)
                }
            }
        }
    }
}

private fun tryPredefined(vibrator: Vibrator, effectId: Int): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val support = vibrator.areEffectsSupported(effectId)
            if (support.isEmpty() || support[0] != Vibrator.VIBRATION_EFFECT_SUPPORT_YES) {
                return@runCatching false
            }
        }
        vibrateReliably(vibrator, VibrationEffect.createPredefined(effectId))
    }.getOrDefault(false)
}

/**
 * Plays a single crisp haptic pulse with OEM-safe attribute routing and legacy fallback.
 */
fun playOneShotHaptic(vibrator: Vibrator?, ms: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE): Boolean {
    val v = vibrator?.takeIf { it.hasVibrator() } ?: return false
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val safeAmp = if (v.hasAmplitudeControl()) {
                amplitude.coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            vibrateReliably(v, VibrationEffect.createOneShot(ms.coerceAtLeast(1L), safeAmp))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(ms.coerceAtLeast(1L))
            true
        }
    }.getOrDefault(false)
}

/**
 * Plays a rich multi-step tactile waveform (timings in ms starting with delay, amplitudes 0..255).
 * Automatically falls back cleanly on motors without amplitude control or pre-Oreo devices.
 */
fun playWaveformHaptic(vibrator: Vibrator?, timings: LongArray, amplitudes: IntArray): Boolean {
    val v = vibrator?.takeIf { it.hasVibrator() } ?: return false
    if (timings.isEmpty()) return false
    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (v.hasAmplitudeControl() && amplitudes.size == timings.size) {
                val clamped = IntArray(amplitudes.size) { i -> amplitudes[i].coerceIn(0, 255) }
                VibrationEffect.createWaveform(timings, clamped, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vibrateReliably(v, effect)
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(timings, -1)
            true
        }
    }.getOrDefault(false)
}

private fun vibrateReliably(vibrator: Vibrator, effect: VibrationEffect): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val attrs = runCatching {
            VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_MEDIA)
                .build()
        }.getOrNull()
        if (attrs != null && runCatching { vibrator.vibrate(effect, attrs); true }.getOrDefault(false)) {
            return true
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val audioAttrs = runCatching {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        }.getOrNull()
        if (audioAttrs != null && runCatching {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, audioAttrs)
                true
            }.getOrDefault(false)
        ) {
            return true
        }
        return runCatching { vibrator.vibrate(effect); true }.getOrDefault(false)
    }
    return false
}

@Composable
fun rememberAppHaptics(): HapticFeedback {
    val context = LocalContext.current
    return remember(context) { AppHaptics(context.appVibrator()) }
}

/**
 * Resolves the device default [Vibrator] safely across Android 7–16.
 */
fun Context.appVibrator(): Vibrator? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}.getOrNull()?.takeIf { it.hasVibrator() }
