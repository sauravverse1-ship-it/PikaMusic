/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.nexamusic.music.constants.AppLanguageKey
import com.nexamusic.music.constants.DisableScreenshotKey
import com.nexamusic.music.constants.SYSTEM_DEFAULT
import com.nexamusic.music.constants.StopMusicOnTaskClearKey
import com.nexamusic.music.db.MusicDatabase
import com.nexamusic.music.history.HistoryLocalDataSource
import com.nexamusic.music.playback.DownloadUtil
import com.nexamusic.music.playback.MusicService
import com.nexamusic.music.playback.PlaybackServiceConnector
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.utils.StartupFastCache
import com.nexamusic.music.utils.SyncUtils
import com.nexamusic.music.utils.dataStore
import com.nexamusic.music.utils.setAppLocale
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_PLAY_INTRO = "com.nexamusic.music.extra.PLAY_INTRO"
        private const val STATE_SHOW_INTRO = "com.nexamusic.music.state.SHOW_INTRO"
        internal const val ACTION_SEARCH = "com.nexamusic.music.action.SEARCH"
        internal const val ACTION_LIBRARY = "com.nexamusic.music.action.LIBRARY"
    }

    @Inject
    lateinit var database: dagger.Lazy<MusicDatabase>

    @Inject
    lateinit var downloadUtil: dagger.Lazy<DownloadUtil>

    @Inject
    lateinit var syncUtils: dagger.Lazy<SyncUtils>

    @Inject
    lateinit var historyDataSource: dagger.Lazy<HistoryLocalDataSource>

    @Inject
    lateinit var listenTogetherManager: dagger.Lazy<com.nexamusic.music.listentogether.ListenTogetherManager>

    @Inject
    lateinit var partyManager: dagger.Lazy<com.nexamusic.music.jam.JamManager>

    @Inject
    lateinit var playbackServiceConnector: PlaybackServiceConnector

    private var pendingIntent: Intent? = null

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var showIntro by mutableStateOf(false)
    private var activityStarted = false
    private var stopMusicOnTaskClear = false
    private var pendingPlaybackBind: Runnable? = null

    override fun onStart() {
        super.onStart()
        activityStarted = true
        lifecycleScope.launch {
            // Do not create the playback service until Application has restored preferences.
            (application as App).awaitStartupPreferences()
            if (!activityStarted) return@launch
            if (MusicService.isRunning) {
                bindPlaybackService()
            } else {
                val bind = Runnable {
                    pendingPlaybackBind = null
                    if (activityStarted) bindPlaybackService()
                }
                pendingPlaybackBind = bind
                window.decorView.postDelayed(bind, 32L)
            }
        }
    }

    override fun onStop() {
        activityStarted = false
        pendingPlaybackBind?.let(window.decorView::removeCallbacks)
        pendingPlaybackBind = null
        playbackServiceConnector.unbind(this)
        super.onStop()
    }

    private fun bindPlaybackService() {
        // The service promotes itself when bound, so bind only while this activity is visible.
        playbackServiceConnector.bind(this, lifecycleScope) { connection ->
            playerConnection = connection
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Handle back navigation here; swiping the task away is handled by the service.
        if (stopMusicOnTaskClear &&
            playerConnection?.isPlaying?.value == true &&
            isFinishing
        ) {
            // onStop already unbound the connection; only stop the service here.
            stopService(Intent(this, MusicService::class.java))
            playerConnection = null
        }
    }

    internal fun takePendingIntent(): Intent? {
        val current = pendingIntent
        pendingIntent = null
        return current
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Retain the intent until Compose's listener is ready to handle it.
        pendingIntent = intent
        if (!isLauncherLaunch(intent)) {
            showIntro = false
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SHOW_INTRO, showIntro)
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            com.nexamusic.music.ui.component.MenuAnchor.lastDown =
                androidx.compose.ui.geometry.Offset(ev.x, ev.y)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val app = application as App
        if (savedInstanceState != null) {
            showIntro = savedInstanceState.getBoolean(STATE_SHOW_INTRO, false)
        }

        lifecycleScope.launch {
            // Wait for Application's first DataStore snapshot and account hydration.
            // This is suspendable IO, not a blocking read on the launcher thread.
            app.awaitStartupPreferences()
            val settings = dataStore.data.first()
            stopMusicOnTaskClear = settings[StopMusicOnTaskClearKey] ?: false

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                val locale = settings[AppLanguageKey]
                    ?.takeUnless { it == SYSTEM_DEFAULT }
                    ?.let { Locale.forLanguageTag(it) }
                    ?: Locale.getDefault()
                setAppLocale(this@MainActivity, locale)
            }

            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    if (it) {
                        window.setFlags(
                            WindowManager.LayoutParams.FLAG_SECURE,
                            WindowManager.LayoutParams.FLAG_SECURE,
                        )
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
        }

        val isFreshCreate = savedInstanceState == null
        val cachedFirstRun = StartupFastCache.getCachedIsFirstRun()
        if (app.isStartupPreferencesReady() || cachedFirstRun != null) {
            val resolvedFirstRun = if (app.isStartupPreferencesReady()) app.isFirstRun else cachedFirstRun ?: true
            completeLaunchFlow(app, isFreshCreate, splashScreen, resolvedFirstRun)
        } else {
            var keepSplashOnScreen = true
            splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
            splashScreen.setOnExitAnimationListener { it.remove() }
            lifecycleScope.launch {
                app.awaitStartupPreferences()
                completeLaunchFlow(app, isFreshCreate, splashScreen, app.isFirstRun)
                keepSplashOnScreen = false
            }
        }
    }

    private fun completeLaunchFlow(
        app: App,
        isFreshCreate: Boolean,
        splashScreen: SplashScreen,
        isFirstRun: Boolean,
    ) {
        if (isFinishing || isDestroyed) return
        splashScreen.setOnExitAnimationListener { it.remove() }
        if (isFreshCreate && isFirstRun && isLauncherLaunch(intent)) {
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
            return
        }

        if (isFreshCreate) {
            // Cold launch from the launcher only (or handoff from first-run WelcomeActivity);
            // re-opens while the app/service is running and notification/deep-link opens skip the intro.
            showIntro = app.claimColdStartIntro(isIntroEligibleLaunch(intent))
        }
        setAppContent()
    }

    private fun setAppContent() {
        setContent {
            var rootContentMounted by remember { mutableStateOf(!showIntro) }
            LaunchedEffect(showIntro) {
                if (showIntro && !rootContentMounted) {
                    // Let frame 1 of the splash animation draw cleanly before inflating the main UI tree.
                    withFrameNanos { }
                    rootContentMounted = true
                } else if (!showIntro) {
                    rootContentMounted = true
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (showIntro) {
                            Modifier.background(com.nexamusic.music.ui.component.IntroBackgroundColor)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (rootContentMounted) {
                    AppRootContent(
                        activity = this@MainActivity,
                        intentRouter = deepLinkRouter,
                        playerConnection = playerConnection,
                        database = database,
                        downloadUtil = downloadUtil,
                        syncUtils = syncUtils,
                        historyDataSource = historyDataSource,
                    )
                }
                if (showIntro) {
                    com.nexamusic.music.ui.component.NexaMusicIntro(
                        onFinished = { showIntro = false },
                    )
                }
            }
        }
    }

    private fun isLauncherLaunch(launchIntent: Intent?): Boolean =
        launchIntent?.action == Intent.ACTION_MAIN &&
            launchIntent.hasCategory(Intent.CATEGORY_LAUNCHER)

    private fun isIntroEligibleLaunch(launchIntent: Intent?): Boolean =
        isLauncherLaunch(launchIntent) ||
            launchIntent?.getBooleanExtra(EXTRA_PLAY_INTRO, false) == true

    internal val deepLinkRouter by lazy {
        AppIntentRouter(this, { playerConnection }, listenTogetherManager, partyManager)
    }
}
