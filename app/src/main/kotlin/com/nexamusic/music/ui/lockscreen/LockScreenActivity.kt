/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 */

package com.nexamusic.music.ui.lockscreen

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.nexamusic.music.LocalDatabase
import com.nexamusic.music.LocalDownloadUtil
import com.nexamusic.music.constants.LockScreenKeepAwakeKey
import com.nexamusic.music.constants.LockScreenPlayerKey
import com.nexamusic.music.constants.LockScreenQuickActionsKey
import com.nexamusic.music.db.MusicDatabase
import com.nexamusic.music.playback.DownloadUtil
import com.nexamusic.music.ui.theme.NexaMusicTheme
import com.nexamusic.music.utils.rememberPreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The lock screen player's window: drawn over the keyguard
 * (`showWhenLocked`), never in place of it.
 *
 * Its own task, out of Recents, and never a way into the rest of the app: the
 * library stays behind the lock. It closes itself the moment the phone is
 * unlocked by any route — the swipe, a fingerprint, a face — and Back puts the
 * system lock screen back on top for the rest of this lock.
 */
@AndroidEntryPoint
class LockScreenActivity : ComponentActivity() {

    @Inject
    lateinit var downloadUtil: dagger.Lazy<DownloadUtil>

    @Inject
    lateinit var database: dagger.Lazy<MusicDatabase>

    /** Bumped when an unlock that was asked for is called off, so the player settles back down. */
    private var unlockCancels by mutableIntStateOf(0)

    private var torchOn by mutableStateOf(false)
    private var torchCamera: String? = null
    private val cameraManager by lazy { getSystemService(CAMERA_SERVICE) as? CameraManager }
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCamera) torchOn = enabled
        }
    }

    private var receiverRegistered = false
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                LockScreenController.onUserPresent()
                finishQuietly()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        window.decorView.setBackgroundColor(AndroidColor.rgb(0x14, 0x0A, 0x10))
        // The player draws its own home indicator, as the lock screen it is
        // modelled on does; the system's bar comes back with an edge swipe.
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }

        // Already unlocked by the time it got here (a lock that waits a few
        // seconds, or a fast fingerprint): nothing to stand over.
        if (!keyguardLocked()) {
            finishQuietly()
            return
        }

        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
        torchCamera = findTorchCamera()
        if (torchCamera != null) {
            cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
        }

        setContent {
            val enabled by rememberPreference(LockScreenPlayerKey, defaultValue = false)
            val keepAwake by rememberPreference(LockScreenKeepAwakeKey, defaultValue = false)
            val quickActions by rememberPreference(LockScreenQuickActionsKey, defaultValue = true)
            LaunchedEffect(enabled) {
                if (!enabled && !LockScreenController.enabled) finishQuietly()
            }
            DisposableEffect(keepAwake) {
                if (keepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }
            BackHandler { dismissToSystemLockScreen() }
            NexaMusicTheme(darkTheme = true, pureBlack = false) {
                CompositionLocalProvider(
                    LocalDownloadUtil provides downloadUtil,
                    LocalDatabase provides database,
                ) {
                    LockScreenPlayer(
                        unlockCancels = unlockCancels,
                        onUnlock = ::requestUnlock,
                        quickActions = quickActions,
                        torchAvailable = torchCamera != null,
                        torchOn = torchOn,
                        onToggleTorch = ::toggleTorch,
                        onOpenApp = ::openApp,
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        LockScreenController.isVisible = true
    }

    override fun onResume() {
        super.onResume()
        if (!keyguardLocked()) finishQuietly()
    }

    override fun onStop() {
        LockScreenController.isVisible = false
        super.onStop()
    }

    override fun onDestroy() {
        LockScreenController.isVisible = false
        if (receiverRegistered) {
            runCatching { unregisterReceiver(unlockReceiver) }
            receiverRegistered = false
        }
        if (torchCamera != null) runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        super.onDestroy()
    }

    private fun keyguardLocked(): Boolean =
        (getSystemService(KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true

    /**
     * The swipe up: asks the keyguard to step aside. A secure lock brings up
     * its own PIN, pattern or biometric prompt; a swipe lock just opens. The
     * player only goes once the keyguard says it has — called off, it settles
     * back into place and stays.
     */
    private fun requestUnlock() = requestUnlock(then = null)

    /**
     * The Pika Music button: unlocks as the swipe does, then opens the app.
     * Where the keyguard won't step aside for this window, the app is started
     * anyway — it waits behind the system lock screen until that is unlocked.
     */
    private fun openApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            ?: return
        requestUnlock(then = { runCatching { startActivity(launch) } })
    }

    private fun requestUnlock(then: (() -> Unit)?) {
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1 || keyguard == null || !keyguard.isKeyguardLocked) {
            then?.invoke()
            dismissToSystemLockScreen()
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    LockScreenController.onUserPresent()
                    then?.invoke()
                    finishQuietly()
                }

                override fun onDismissCancelled() {
                    unlockCancels++
                }

                override fun onDismissError() {
                    // Some ROMs refuse to dismiss from an activity over the
                    // keyguard at all. Their own lock screen is the way in.
                    then?.invoke()
                    dismissToSystemLockScreen()
                }
            },
        )
    }

    private fun dismissToSystemLockScreen() {
        LockScreenController.dismissedWhileLocked = true
        finishQuietly()
    }

    private fun findTorchCamera(): String? = runCatching {
        val manager = cameraManager ?: return null
        manager.cameraIdList.firstOrNull { id ->
            val traits = manager.getCameraCharacteristics(id)
            traits.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                traits.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    private fun toggleTorch() {
        val id = torchCamera ?: return
        runCatching { cameraManager?.setTorchMode(id, !torchOn) }
    }

    private fun finishQuietly() {
        if (isFinishing || isDestroyed) return
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
