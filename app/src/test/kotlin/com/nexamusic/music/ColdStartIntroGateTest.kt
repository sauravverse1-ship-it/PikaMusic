/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColdStartIntroGateTest {
    @Test fun `cold launcher start plays intro once and skips on reopen while running`() {
        val gate = ColdStartIntroGate()

        assertTrue(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = false))
        assertTrue(gate.hasHandledUiLaunch)
        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = false))
        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = true))
    }

    @Test fun `launcher open skips intro when playback service is already running`() {
        val gate = ColdStartIntroGate()

        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = true))
        assertTrue(gate.hasHandledUiLaunch)
        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = false))
    }

    @Test fun `non-launcher cold launch skips intro and prevents replay on later reopen`() {
        val gate = ColdStartIntroGate()

        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = false, isPlaybackServiceRunning = false))
        assertTrue(gate.hasHandledUiLaunch)
        assertFalse(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = false))
    }

    @Test fun `fresh gate remains unclaimed until UI actually launches`() {
        val gate = ColdStartIntroGate()

        assertFalse(gate.hasHandledUiLaunch)
        assertTrue(gate.claimIntroForLaunch(eligibleLaunch = true, isPlaybackServiceRunning = false))
    }
}
