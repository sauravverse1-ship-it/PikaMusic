/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Process-scoped gate ensuring the cold-start intro animation runs at most once
 * while the app process or playback service is running.
 */
internal class ColdStartIntroGate {
    private val uiLaunchHandled = AtomicBoolean(false)

    val hasHandledUiLaunch: Boolean
        get() = uiLaunchHandled.get()

    /**
     * Records that the main UI has launched and returns true only on the first
     * UI launch in this process when [eligibleLaunch] is true and
     * [isPlaybackServiceRunning] is false.
     */
    fun claimIntroForLaunch(
        eligibleLaunch: Boolean,
        isPlaybackServiceRunning: Boolean,
    ): Boolean {
        val firstLaunch = uiLaunchHandled.compareAndSet(false, true)
        return eligibleLaunch && firstLaunch && !isPlaybackServiceRunning
    }
}
