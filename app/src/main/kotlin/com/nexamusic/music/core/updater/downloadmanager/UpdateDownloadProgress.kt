/**
 * Pika Music / NexaMusic Project (C) 2026
 * Live progress feed for in-app APK update downloads shown in AppTopBar.
 */
package com.nexamusic.music.core.updater.downloadmanager

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UpdateDownloadProgress {
    private val _fraction = MutableStateFlow<Float?>(null)
    val fraction: StateFlow<Float?> = _fraction.asStateFlow()

    fun update(value: Float) {
        _fraction.value = value.coerceIn(0f, 1f)
    }

    fun clear() {
        _fraction.value = null
    }
}
