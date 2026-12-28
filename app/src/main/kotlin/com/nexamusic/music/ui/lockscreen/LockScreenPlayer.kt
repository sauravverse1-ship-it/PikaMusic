/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 *
 * Complete port of BitChord's Lock Screen Now Playing Player:
 * - iOS 26 Liquid Glass `GlassText` Clock (real glyph path clip + Haze blur + inner specular rim)
 * - Compact single-line clock option using BitChord's SF Pro Display & `"case"` colon
 * - Full-bleed artwork with smootherstep edge fades + BitChordFullArtworkBlurBackdrop / ArtworkMesh fallback
 * - Optional animated Canvas video via Pika Music's CanvasVideoController / CanvasVideoSurface
 * - Live Haze blurs (top clock band, bottom Canvas band, full-screen lyrics blur, frosted MediaCard, QuickAction circles)
 * - Synced lyrics overlay with 120dp/80dp smootherstep DstIn feather mask & tap-to-seek
 * - Horizontal track swipe across the card, expandable scrubber (6dp -> 11dp), Like/Prev/Play-Pause/Next/Lyrics
 * - Swipe-up anywhere (110dp or 900dp/s flick) to unlock + HomeIndicator
 * - Flashlight & Open Pika Music quick-action glass buttons
 */

package com.nexamusic.music.ui.lockscreen

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.nexamusic.music.R
import com.nexamusic.music.constants.LockScreenAnimatedArtworkKey
import com.nexamusic.music.constants.LockScreenLargeClockKey
import com.nexamusic.music.constants.LockScreenTallArtworkKey
import com.nexamusic.music.extensions.metadata
import com.nexamusic.music.lyrics.LyricsEntry
import com.nexamusic.music.lyrics.LyricsUtils
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.MusicService
import com.nexamusic.music.ui.player.BitChordFullArtworkBlurBackdrop
import com.nexamusic.music.ui.player.CanvasVideoSurface
import com.nexamusic.music.ui.player.optimizedHazeEffect
import com.nexamusic.music.ui.player.rememberCanvasVideoController
import com.nexamusic.music.ui.player.renderEffectBlurSupported
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import com.nexamusic.music.ui.utils.VibrantChromeInk
import com.nexamusic.music.ui.utils.flamingoChrome
import com.nexamusic.music.ui.utils.resize
import com.nexamusic.music.ui.utils.vibrantChrome
import com.nexamusic.music.utils.rememberPreference
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** How much of the sleeve's height melts into the blurred cover below it. */
private const val ART_FADE_FRACTION = 0.42f

/** How much of the sleeve's height melts into the blurred cover above it. */
private const val ART_TOP_FADE_FRACTION = 0.2f

private const val FADE_CURVE_STOPS = 12

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

private fun artTop(cardTop: Dp, screen: Dp, art: Dp): Dp {
    val centre = if (cardTop > 0.dp) cardTop / 2 else screen / 2
    return (centre - art / 2).coerceIn(0.dp, (screen - art).coerceAtLeast(0.dp))
}

private val LYRICS_SIDE_PADDING = 26.dp
private val LYRICS_FADE_TOP = 120.dp
private val LYRICS_FADE_BOTTOM = 80.dp
private val UNLOCK_DISTANCE = 110.dp
private const val UNLOCK_FLING_DP_S = 900f
private val CardShape = RoundedCornerShape(30.dp)
private val LARGE_CLOCK_GAP = 10.dp
private const val CLOCK_FEATURES = "case"
private val LOCK_CREDIT_SIZE = 18.sp
private val LOCK_SKIP_SIZE = 37.dp
private val LOCK_PLAY_SIZE = 52.dp
private val LOCK_TOUCH_SIZE = 56.dp
private val QUICK_ACTION_SIZE = 52.dp

private val lockLyricsBlurStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = emptyList(),
    blurRadius = 56.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color.Black.copy(alpha = 0.55f)),
)

private val lockEdgeBlurStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = emptyList(),
    blurRadius = 36.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color.Black.copy(alpha = 0.25f)),
)

private val lockCardGlassStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = listOf(HazeTint(Color.White.copy(alpha = 0.10f))),
    blurRadius = 30.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color(0xFF3A3A3C).copy(alpha = 0.72f)),
)

private val lockButtonGlassStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = listOf(HazeTint(Color.Black.copy(alpha = 0.16f))),
    blurRadius = 24.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color.Black.copy(alpha = 0.38f)),
)

private val lockClockGlassStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = listOf(HazeTint(Color.White.copy(alpha = 0.38f))),
    blurRadius = 14.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color.White.copy(alpha = 0.6f)),
)

@OptIn(ExperimentalHazeApi::class)
private fun Modifier.lockGlass(
    haze: HazeState,
    style: HazeStyle,
    inputScaleValue: Float = 0.33f,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier = if (!renderEffectBlurSupported) {
    background(style.fallbackTint.color)
} else {
    optimizedHazeEffect(haze, style) {
        inputScale = HazeInputScale.Fixed(inputScaleValue)
        canDrawArea = { true }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurEnabled = true
        block?.invoke(this)
    }
}

private fun Modifier.edgeFade(top: Float, bottom: Float): Modifier = drawWithContent {
    drawContent()
    val stops = Array(FADE_CURVE_STOPS + 1) { i ->
        val t = i / FADE_CURVE_STOPS.toFloat()
        t to Color.Black.copy(alpha = 1f - smootherStep(t))
    }
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = size.height * (1f - bottom), endY = size.height),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        brush = Brush.verticalGradient(colorStops = stops, startY = size.height * top, endY = 0f),
        blendMode = BlendMode.DstIn,
    )
}

@Composable
private fun rememberBoundMusicService(): MusicService? {
    val context = LocalContext.current
    var service by remember { mutableStateOf<MusicService?>(null) }
    DisposableEffect(context) {
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = (binder as? MusicService.MusicBinder)?.service
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }
        val intent = Intent(context, MusicService::class.java)
        runCatching { context.bindService(intent, connection, Context.BIND_AUTO_CREATE) }
        onDispose {
            runCatching { context.unbindService(connection) }
        }
    }
    return service
}

private data class LockTrackState(
    val metadata: MediaMetadata? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
)

@Composable
internal fun LockScreenPlayer(
    unlockCancels: Int,
    onUnlock: () -> Unit,
    quickActions: Boolean,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
) {
    val largeClock by rememberPreference(LockScreenLargeClockKey, defaultValue = true)
    val animatedArtwork by rememberPreference(LockScreenAnimatedArtworkKey, defaultValue = true)
    val tallArtwork by rememberPreference(LockScreenTallArtworkKey, defaultValue = false)

    val service = rememberBoundMusicService()
    var track by remember { mutableStateOf(LockTrackState()) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var liked by remember { mutableStateOf(false) }

    DisposableEffect(service) {
        val player = service?.player
        if (player == null) {
            onDispose { }
        } else {
            fun sync() {
                track = LockTrackState(
                    metadata = player.currentMediaItem?.metadata,
                    isPlaying = player.isPlaying,
                    isLoading = player.playbackState == Player.STATE_BUFFERING,
                    durationMs = player.duration.coerceAtLeast(0L),
                    hasNext = player.hasNextMediaItem(),
                    hasPrevious = player.hasPreviousMediaItem(),
                )
                positionMs = player.currentPosition.coerceAtLeast(0L)
            }
            val listener = object : Player.Listener {
                override fun onEvents(p: Player, events: Player.Events) = sync()
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = sync()
                override fun onIsPlayingChanged(isPlaying: Boolean) = sync()
                override fun onPlaybackStateChanged(playbackState: Int) = sync()
            }
            sync()
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
    }

    // Track live playback position smoothly (only while playing), and recover immediately
    // if metadata wasn't ready yet when the lock screen first connected.
    LaunchedEffect(service, track.isPlaying, track.metadata?.id) {
        while (true) {
            service?.player?.let { p ->
                val curMeta = p.currentMediaItem?.metadata
                if (curMeta != null && track.metadata?.id != curMeta.id) {
                    track = LockTrackState(
                        metadata = curMeta,
                        isPlaying = p.isPlaying,
                        isLoading = p.playbackState == Player.STATE_BUFFERING,
                        durationMs = p.duration.coerceAtLeast(0L),
                        hasNext = p.hasNextMediaItem(),
                        hasPrevious = p.hasPreviousMediaItem(),
                    )
                }
                positionMs = p.currentPosition.coerceAtLeast(0L)
            }
            delay(if (track.isPlaying) 250L else if (track.metadata == null) 300L else 1000L)
        }
    }

    // Observe liked status from Room DB.
    val songId = track.metadata?.id
    LaunchedEffect(service, songId) {
        if (service == null || songId == null) {
            liked = false
            return@LaunchedEffect
        }
        service.database.song(songId).collect { entity ->
            liked = entity?.song?.liked == true
        }
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val lift = remember { Animatable(0f) }
    val unlockPx = with(density) { UNLOCK_DISTANCE.toPx() }
    var unlocking by remember { mutableStateOf(false) }
    var cardTop by remember { mutableStateOf(0.dp) }
    var lyricsOpen by remember { mutableStateOf(LockScreenController.lyricsOpen) }
    val toggleLyrics: () -> Unit = {
        lyricsOpen = !lyricsOpen
        LockScreenController.lyricsOpen = lyricsOpen
    }

    LaunchedEffect(unlockCancels) {
        if (unlockCancels == 0) return@LaunchedEffect
        unlocking = false
        lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 380f))
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(unlockPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (unlocking) return@awaitEachGesture
                    val velocity = VelocityTracker()
                    velocity.addPosition(down.uptimeMillis, down.position)
                    var dx = 0f
                    var dy = 0f
                    var claimed = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!claimed && change.isConsumed) return@awaitEachGesture
                        val delta = change.positionChangeIgnoreConsumed()
                        dx += delta.x
                        dy += delta.y
                        velocity.addPosition(change.uptimeMillis, change.position)
                        if (!claimed && -dy > touchSlop && abs(dy) > abs(dx) * 1.2f) claimed = true
                        if (claimed) {
                            change.consume()
                            scope.launch { lift.snapTo(dy.coerceAtMost(0f)) }
                        }
                    }
                    if (!claimed) return@awaitEachGesture
                    val flingUp = -velocity.calculateVelocity().y / density.density > UNLOCK_FLING_DP_S
                    if (-lift.value >= unlockPx || flingUp) {
                        unlocking = true
                        scope.launch { lift.animateTo(-size.height * 0.22f, tween(220, easing = FastOutSlowInEasing)) }
                        onUnlock()
                    } else {
                        scope.launch { lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f)) }
                    }
                }
            },
    ) {
        val width = maxWidth
        val height = maxHeight
        val heightPx = constraints.maxHeight.toFloat()
        val liftShare = { (-lift.value / (heightPx * 0.35f)).coerceIn(0f, 1f) }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1F0C14), Color(0xFF12080E), Color(0xFF0A060A)),
                    ),
                )
                .graphicsLayer {
                    translationY = lift.value
                    alpha = 1f - liftShare() * 0.75f
                },
        ) {
            val metadata = track.metadata
            if (metadata != null) {
                LockScreenSleeve(
                    metadata = metadata,
                    isPlaying = track.isPlaying,
                    width = width,
                    height = height,
                    statusTop = statusTop,
                    largeClock = largeClock,
                    tallArtwork = tallArtwork,
                    animatedArtwork = animatedArtwork,
                    lyricsOpen = lyricsOpen,
                    cardTop = cardTop,
                ) { haze, canvasShowing ->
                    LockScreenChrome(
                        metadata = metadata,
                        service = service,
                        isPlaying = track.isPlaying,
                        isLoading = track.isLoading,
                        positionMs = positionMs,
                        durationMs = track.durationMs,
                        liked = liked,
                        hasNext = track.hasNext,
                        hasPrevious = track.hasPrevious,
                        lyricsOpen = lyricsOpen,
                        onToggleLyrics = toggleLyrics,
                        haze = haze,
                        statusTop = statusTop,
                        largeClock = largeClock,
                        quickActions = quickActions,
                        torchAvailable = torchAvailable,
                        torchOn = torchOn,
                        onToggleTorch = onToggleTorch,
                        onOpenApp = onOpenApp,
                        onCardTop = { cardTop = it },
                        canvasShowing = canvasShowing,
                    )
                }
            } else {
                LockScreenClock(
                    large = largeClock,
                    haze = null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusTop + 42.dp),
                )
            }
        }

        HomeIndicator(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .graphicsLayer { translationY = lift.value * 0.4f },
        )
    }
}

@Composable
private fun LockScreenSleeve(
    metadata: MediaMetadata,
    isPlaying: Boolean,
    width: Dp,
    height: Dp,
    statusTop: Dp,
    largeClock: Boolean,
    tallArtwork: Boolean,
    animatedArtwork: Boolean,
    lyricsOpen: Boolean,
    cardTop: Dp,
    chrome: @Composable (haze: HazeState, canvasShowing: Boolean) -> Unit,
) {
    val haze = remember { HazeState() }
    val artworkUrl = metadata.thumbnailUrl?.resize(1200, 1200)
    val canvasVideo = if (animatedArtwork) {
        rememberCanvasVideoController(
            mediaMetadata = metadata,
            isPlaying = isPlaying,
            trackFadeMillis = 450,
        )
    } else {
        null
    }
    val canvasShowing = canvasVideo != null && canvasVideo.hasCanvasMedia && canvasVideo.hasRenderedCanvasFrame
    val stillAlpha by animateFloatAsState(if (canvasShowing) 0f else 1f, tween(450), label = "lockStill")
    val stillHeight = if (tallArtwork) width * 4f / 3f else width
    val stillTop = artTop(cardTop, height, stillHeight)
    val topBlurHeight = statusTop + if (largeClock) 168.dp else 96.dp

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeSource(haze),
        ) {
            BitChordFullArtworkBlurBackdrop(
                imageUrl = metadata.thumbnailUrl?.resize(600, 600),
                modifier = Modifier.fillMaxSize(),
            )
            if (stillAlpha > 0f && artworkUrl != null) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .offset(y = stillTop)
                        .fillMaxWidth()
                        .height(stillHeight)
                        .graphicsLayer {
                            alpha = stillAlpha
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .edgeFade(top = ART_TOP_FADE_FRACTION, bottom = ART_FADE_FRACTION),
                )
            }
            // Wait until the first real video frame has rendered before fading the Canvas
            // surface over the sharp album artwork — prevents an unrendered black TextureView
            // flash when waking the lock screen on Android 12-16 / OriginOS.
            if (canvasVideo != null && canvasVideo.hasCanvasMedia) {
                CanvasVideoSurface(
                    controller = canvasVideo,
                    crop = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (canvasShowing) 1f else 0f },
                )
            }
        }

        // Top blur band behind the status bar and clock.
        Box(
            Modifier
                .fillMaxWidth()
                .height(topBlurHeight)
                .lockGlass(haze, lockEdgeBlurStyle, inputScaleValue = if (canvasShowing) 0.18f else 0.33f) {
                    mask = Brush.verticalGradient(
                        0f to Color.Black,
                        0.55f to Color.Black.copy(alpha = 0.6f),
                        1f to Color.Transparent,
                    )
                }
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.32f), 1f to Color.Transparent)),
        )

        // Bottom live blur band when a full-screen Canvas is showing.
        if (canvasShowing) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(height * 0.42f)
                    .lockGlass(haze, lockEdgeBlurStyle, inputScaleValue = 0.18f) {
                        mask = Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color.Black, 1f to Color.Black)
                    }
                    .background(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.38f))),
            )
        }

        // Full-screen live blur behind Lyrics (live-blurs Canvas video when playing!).
        val lyricsBlur by animateFloatAsState(
            targetValue = if (lyricsOpen) 1f else 0f,
            animationSpec = tween(if (lyricsOpen) 380 else 280, easing = FastOutSlowInEasing),
            label = "lockLyricsBlur",
        )
        if (lyricsBlur > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = lyricsBlur }
                    .lockGlass(haze, lockLyricsBlurStyle, inputScaleValue = if (canvasShowing) 0.18f else 0.33f)
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
        }

        chrome(haze, canvasShowing)
    }
}

@Composable
private fun LockScreenChrome(
    metadata: MediaMetadata,
    service: MusicService?,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    durationMs: Long,
    liked: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    lyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    haze: HazeState,
    statusTop: Dp,
    largeClock: Boolean,
    quickActions: Boolean,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
    onCardTop: (Dp) -> Unit,
    @Suppress("UNUSED_PARAMETER") canvasShowing: Boolean,
) {
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(bottom = 27.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LockFadeSlot(
                    visible = !lyricsOpen,
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    LockScreenClock(
                        large = largeClock,
                        haze = haze,
                        modifier = Modifier.padding(top = statusTop + 42.dp),
                    )
                }
                LockFadeSlot(
                    visible = lyricsOpen,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LockScreenLyricsPanel(
                        service = service,
                        songId = metadata.id,
                        positionMs = positionMs,
                        onSeek = { service?.player?.seekTo(it) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = statusTop)
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .drawWithContent {
                                drawContent()
                                val top = LYRICS_FADE_TOP.toPx().coerceAtMost(size.height / 2)
                                val bottom = LYRICS_FADE_BOTTOM.toPx().coerceAtMost(size.height / 2)
                                val stops = Array(FADE_CURVE_STOPS + 1) { i ->
                                    val t = i / FADE_CURVE_STOPS.toFloat()
                                    t to Color.Black.copy(alpha = smootherStep(t))
                                }
                                drawRect(
                                    Brush.verticalGradient(colorStops = stops, startY = 0f, endY = top),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, top),
                                    blendMode = BlendMode.DstIn,
                                )
                                drawRect(
                                    Brush.verticalGradient(colorStops = stops, startY = size.height, endY = size.height - bottom),
                                    topLeft = Offset(0f, size.height - bottom),
                                    size = Size(size.width, bottom),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            .padding(horizontal = LYRICS_SIDE_PADDING),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LockMediaCard(
                metadata = metadata,
                isPlaying = isPlaying,
                isLoading = isLoading,
                positionMs = positionMs,
                durationMs = durationMs,
                liked = liked,
                hasNext = hasNext,
                hasPrevious = hasPrevious,
                lyricsOpen = lyricsOpen,
                onToggleLyrics = onToggleLyrics,
                onToggleLike = { service?.toggleLike() },
                onPrevious = { service?.player?.seekToPrevious() },
                onNext = { service?.player?.seekToNextMediaItem() },
                onPlayPause = {
                    service?.player?.let { p ->
                        if (p.isPlaying) {
                            p.pause()
                        } else {
                            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
                            if (p.playbackState == Player.STATE_IDLE) p.prepare()
                            p.play()
                        }
                    }
                },
                onSeek = { service?.player?.seekTo(it) },
                haze = haze,
                modifier = Modifier
                    .padding(horizontal = 13.dp)
                    .onGloballyPositioned { onCardTop(with(density) { it.positionInParent().y.toDp() }) },
            )

            Spacer(Modifier.height(19.dp))

            if (!quickActions) {
                Spacer(Modifier.height(QUICK_ACTION_SIZE))
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 49.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (torchAvailable) {
                        QuickAction(
                            iconSize = DpSize(22.dp, 22.dp),
                            icon = rememberVectorPainter(
                                if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            ),
                            contentDescription = stringResource(R.string.lock_screen_flashlight),
                            active = torchOn,
                            haze = haze,
                            onClick = onToggleTorch,
                        )
                    } else {
                        Spacer(Modifier.size(QUICK_ACTION_SIZE))
                    }
                    QuickAction(
                        icon = painterResource(R.drawable.nexamusic_logo_mark),
                        iconSize = DpSize(26.dp, 26.dp),
                        contentDescription = stringResource(R.string.lock_screen_open_app),
                        active = false,
                        haze = haze,
                        onClick = onOpenApp,
                    )
                }
            }
        }
    }
}

@Composable
private fun LockMediaCard(
    metadata: MediaMetadata,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    durationMs: Long,
    liked: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    lyricsOpen: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    haze: HazeState,
    modifier: Modifier = Modifier,
) {
    val swipeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val artistText = metadata.artists.joinToString(", ") { it.name }.ifBlank { "Pika Music" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .lockGlass(haze, lockCardGlassStyle)
            .border(
                0.8.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f)),
                ),
                CardShape,
            )
            .pointerInput(metadata.id, hasNext, hasPrevious) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragCancel = { scope.launch { swipeOffset.animateTo(0f, spring(stiffness = 420f)) } },
                    onDragEnd = {
                        when {
                            total <= -threshold && hasNext -> onNext()
                            total >= threshold && hasPrevious -> onPrevious()
                        }
                        scope.launch { swipeOffset.animateTo(0f, spring(stiffness = 420f)) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        total += dragAmount
                        scope.launch { swipeOffset.snapTo((total * 0.25f).coerceIn(-64f, 64f)) }
                    },
                )
            }
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffset.value }
                .flamingoChrome(true),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = metadata.title,
                style = TextStyle(
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = LOCK_CREDIT_SIZE,
                    fontWeight = FontWeight.W700,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = artistText,
                style = TextStyle(
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = LOCK_CREDIT_SIZE,
                    fontWeight = FontWeight.W500,
                ),
                color = Color.White.copy(alpha = 0.60f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(10.dp))

        LockScrubber(positionMs = positionMs, durationMs = durationMs, onSeek = onSeek)

        Spacer(Modifier.height(6.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLike),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = null,
                    tint = if (liked) Color.White else VibrantChromeInk,
                    modifier = Modifier
                        .size(23.dp)
                        .vibrantChrome(!liked),
                )
            }

            Box(
                Modifier
                    .size(LOCK_TOUCH_SIZE)
                    .clip(CircleShape)
                    .clickable(onClick = onPrevious),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_previous),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(LOCK_SKIP_SIZE),
                )
            }

            if (isLoading && !isPlaying) {
                Box(Modifier.size(LOCK_TOUCH_SIZE), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            } else {
                Box(
                    Modifier
                        .size(LOCK_TOUCH_SIZE)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (isPlaying) R.drawable.flamingo_pause else R.drawable.flamingo_play),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(LOCK_PLAY_SIZE),
                    )
                }
            }

            Box(
                Modifier
                    .size(LOCK_TOUCH_SIZE)
                    .clip(CircleShape)
                    .clickable(enabled = hasNext, onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_next),
                    contentDescription = null,
                    tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(LOCK_SKIP_SIZE),
                )
            }

            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (lyricsOpen) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable(onClick = onToggleLyrics),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.lyrics),
                    contentDescription = null,
                    tint = if (lyricsOpen) Color.White else VibrantChromeInk,
                    modifier = Modifier
                        .size(22.dp)
                        .vibrantChrome(!lyricsOpen),
                )
            }
        }
    }
}

@Composable
private fun LockScrubber(positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    var scrub by remember { mutableStateOf<Float?>(null) }
    val duration = durationMs.coerceAtLeast(0L)
    val played = scrub?.let { (it * duration).toLong() } ?: positionMs.coerceIn(0L, duration)
    val fraction = (scrub ?: if (duration > 0L) played.toFloat() / duration else 0f).coerceIn(0f, 1f)
    val barHeight by animateDpAsState(
        targetValue = if (scrub != null) 11.dp else 6.dp,
        animationSpec = spring(stiffness = 460f),
        label = "lockScrubBar",
    )
    val timeStyle = TextStyle(
        fontFamily = SFProDisplayFontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.W600,
    )

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = lockTime(played),
            style = timeStyle,
            color = VibrantChromeInk,
            modifier = Modifier
                .widthIn(min = 38.dp)
                .vibrantChrome(true),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .padding(horizontal = 8.dp)
                .pointerInput(duration) {
                    if (duration <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeek((next * duration).toLong())
                    }
                }
                .pointerInput(duration) {
                    if (duration <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> scrub = (offset.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            scrub?.let { onSeek((it * duration).toLong()) }
                            scrub = null
                        },
                        onDragCancel = { scrub = null },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            scrub = (change.position.x / size.width).coerceIn(0f, 1f)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.26f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(barHeight)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f)),
                )
            }
        }
        Text(
            text = "-" + lockTime((duration - played).coerceAtLeast(0L)),
            style = timeStyle.copy(textAlign = TextAlign.End),
            color = VibrantChromeInk,
            modifier = Modifier
                .widthIn(min = 42.dp)
                .vibrantChrome(true),
        )
    }
}

private fun lockTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(Locale.ROOT, total / 60, total % 60)
}

@Composable
private fun LockScreenLyricsPanel(
    service: MusicService?,
    songId: String,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var entries by remember(songId) { mutableStateOf<List<LyricsEntry>>(emptyList()) }
    var loaded by remember(songId) { mutableStateOf(false) }

    LaunchedEffect(service, songId) {
        if (service == null) return@LaunchedEffect
        val entity = service.database.lyrics(songId).firstOrNull()
        val raw = entity?.lyrics
        entries = if (!raw.isNullOrBlank()) {
            LyricsUtils.parseLyrics(raw).filter { it.text.isNotBlank() }
        } else {
            emptyList()
        }
        loaded = true
    }

    val activeIndex = remember(entries, positionMs) {
        entries.indexOfLast { it.time <= positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex, entries.size) {
        if (entries.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(activeIndex.coerceIn(0, entries.lastIndex)) }
        }
    }

    if (!loaded || entries.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = if (!loaded) "Loading lyrics…" else "No lyrics available",
                style = TextStyle(
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.W600,
                ),
                color = Color.White.copy(alpha = 0.55f),
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = LYRICS_FADE_TOP + 8.dp, bottom = LYRICS_FADE_BOTTOM + 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier,
    ) {
        itemsIndexed(entries, key = { idx, item -> "${item.time}_$idx" }) { idx, entry ->
            val focused = idx == activeIndex
            val alpha by animateFloatAsState(
                targetValue = if (focused) 1f else 0.36f,
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                label = "lockLyricAlpha",
            )
            Text(
                text = entry.text,
                style = TextStyle(
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = if (focused) 30.sp else 26.sp,
                    lineHeight = if (focused) 36.sp else 32.sp,
                    fontWeight = FontWeight.W800,
                    letterSpacing = (-0.4).sp,
                ),
                color = Color.White.copy(alpha = alpha),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(entry.time) },
            )
        }
    }
}

@Composable
private fun LockScreenClock(large: Boolean, haze: HazeState?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay((60 - now.second) * 1000L - now.nano / 1_000_000L + 50L)
        }
    }
    val locale = Locale.getDefault()
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", locale)
    }
    val dateFormat = remember(locale, large) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    if (large) {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = now.format(dateFormat),
                style = TextStyle(
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 0.sp,
                ),
                color = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.flamingoChrome(true),
            )
            val timeStyle = TextStyle(
                fontFamily = SFProDisplayFontFamily,
                fontSize = 104.sp,
                lineHeight = 104.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-2).sp,
                fontFeatureSettings = CLOCK_FEATURES,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            )
            if (haze != null) {
                GlassText(now.format(timeFormat), timeStyle, haze, Modifier.padding(top = LARGE_CLOCK_GAP))
            } else {
                Text(now.format(timeFormat), style = timeStyle, color = Color.White)
            }
        }
        return
    }
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = now.format(timeFormat),
            style = TextStyle(
                fontFamily = SFProDisplayFontFamily,
                fontSize = 25.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-0.2).sp,
                fontFeatureSettings = CLOCK_FEATURES,
            ),
            color = Color.White.copy(alpha = 0.86f),
            modifier = Modifier.flamingoChrome(true),
        )
        Spacer(Modifier.width(22.dp))
        Text(
            text = now.format(dateFormat),
            style = TextStyle(
                fontFamily = SFProDisplayFontFamily,
                fontSize = 25.sp,
                fontWeight = FontWeight.W700,
                letterSpacing = (-0.2).sp,
            ),
            color = VibrantChromeInk,
            modifier = Modifier.vibrantChrome(true),
        )
    }
}

/**
 * Exact copy of BitChord's iOS 26 Liquid Glass `GlassText` clock: each glyph is a pane
 * of the sleeve behind it, blurred and frosted, with light caught just inside its edges.
 */
@Composable
private fun GlassText(text: String, style: TextStyle, haze: HazeState, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val fonts = LocalFontFamilyResolver.current
    val typeface = remember(style.fontFamily, style.fontWeight, fonts) {
        fonts.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal).value as? Typeface
    }
    val glyphs = remember(text, style, typeface, density) {
        val fontSizePx = with(density) { style.fontSize.toPx() }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            if (style.letterSpacing.isSp && style.fontSize.isSp) {
                letterSpacing = style.letterSpacing.value / style.fontSize.value
            }
            fontFeatureSettings = style.fontFeatureSettings
        }
        val outline = android.graphics.Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, outline)
        val ink = RectF()
        outline.computeBounds(ink, true)
        outline.offset(-ink.left, -ink.top)
        GlassGlyphs(
            outline.asComposePath(),
            IntSize(ceil(ink.width()).toInt().coerceAtLeast(1), ceil(ink.height()).toInt().coerceAtLeast(1)),
        )
    }
    val shape = remember(glyphs) { GenericShape { _, _ -> addPath(glyphs.path) } }
    val size = with(density) { DpSize(glyphs.size.width.toDp(), glyphs.size.height.toDp()) }
    Box(modifier.size(size)) {
        Canvas(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationY = 2.dp.toPx()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val radius = 10.dp.toPx()
                        renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                    }
                },
        ) { drawPath(glyphs.path, Color.Black.copy(alpha = 0.18f)) }
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .lockGlass(haze, lockClockGlassStyle),
        )
        Box(
            Modifier
                .matchParentSize()
                .flamingoChrome(true)
                .clip(shape),
        ) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val radius = 3.dp.toPx()
                            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                        }
                    },
            ) {
                drawPath(
                    glyphs.path,
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.45f),
                        0.5f to Color.White.copy(alpha = 0.1f),
                        1f to Color.White.copy(alpha = 0.26f),
                    ),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

private class GlassGlyphs(val path: Path, val size: IntSize)

@Composable
private fun QuickAction(
    icon: Painter,
    iconSize: DpSize,
    contentDescription: String,
    active: Boolean,
    haze: HazeState,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(QUICK_ACTION_SIZE)
            .clip(CircleShape)
            .then(
                if (active) Modifier.background(Color.White)
                else Modifier.lockGlass(haze, lockButtonGlassStyle),
            )
            .border(0.8.dp, Color.White.copy(alpha = if (active) 0f else 0.18f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (active) Color.Black else Color.White),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.Black else VibrantChromeInk,
            modifier = Modifier
                .size(iconSize)
                .vibrantChrome(!active),
        )
    }
}

@Composable
private fun LockFadeSlot(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320)),
        exit = fadeOut(tween(200)),
        modifier = modifier,
    ) {
        content()
    }
}

@Composable
private fun HomeIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(140.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(Color.White),
    )
}
