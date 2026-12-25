/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 */

package com.nexamusic.music.ui.lockscreen

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import timber.log.Timber

/**
 * When the lock screen player comes up, driven by the playback service's
 * screen receiver.
 *
 * Android has no API for replacing the keyguard, so the player is an activity
 * that stands *over* it ([LockScreenActivity], `showWhenLocked`): the system
 * lock screen is still there underneath, still holding the PIN, the pattern and
 * the fingerprint, and swiping the player away hands over to it.
 *
 * Started on screen-off rather than screen-on so the player is already drawn
 * by the time the screen lights up, with no frame of the system lock screen
 * first. Screen-on covers the cases screen-off missed: a keyguard that locks a
 * few seconds after the screen goes dark, or a start the system deferred.
 */
internal object LockScreenController {

    /** Synced from DataStore inside MusicService so broadcasts read without blocking. */
    @Volatile
    var enabled: Boolean = false

    /** Also launch when playback is paused (matching BitChord's `lockScreenWhenPaused`). */
    @Volatile
    var showWhenPaused: Boolean = false

    /** The player is on screen. */
    @Volatile
    var isVisible: Boolean = false

    /**
     * The listener swiped the player away to the system lock screen and has
     * not unlocked since. Holds it down for the rest of this lock, so waking
     * the screen again doesn't put back what they just put away.
     */
    @Volatile
    var dismissedWhileLocked: Boolean = false

    /** The lock screen player's lyrics were up when it last closed; they come back up with it. */
    @Volatile
    var lyricsOpen: Boolean = false

    private fun wanted(context: Context, playing: Boolean, hasTrack: Boolean): Boolean =
        enabled && LockScreenAccess.granted(context) && (playing || (showWhenPaused && hasTrack))

    fun onScreenOff(context: Context, playing: Boolean, hasTrack: Boolean) {
        dismissedWhileLocked = false
        if (!wanted(context, playing, hasTrack)) return
        launch(context)
    }

    fun onScreenOn(context: Context, playing: Boolean, hasTrack: Boolean) {
        if (dismissedWhileLocked || isVisible || !wanted(context, playing, hasTrack)) return
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard?.isKeyguardLocked != true) return
        launch(context)
    }

    fun onUserPresent() {
        dismissedWhileLocked = false
    }

    private fun launch(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, LockScreenActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            )
        }.onFailure { Timber.tag(TAG).d(it, "Lock screen player start refused") }
    }

    private const val TAG = "LockScreenPlayer"
}
