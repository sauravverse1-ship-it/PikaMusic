/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 *
 * Verbatim port of BitChord's fullscreen Spotify Canvas presentation:
 * - OptimizedHaze.kt (`optimizedHazeEffect`, `liveMenuFrost`, `MENU_FROST_ALPHA`, `MenuFrostDark`)
 * - LyricsControlsGesture.kt (`toggleSpotifyCanvasControlsOnTap`)
 * - NowPlayingScreen.kt (`SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS`, `SPOTIFY_DECK_TOP_FADE_FRACTION`,
 *   `playerDeckSlideIn`, `playerDeckSlideOut`, `SlidingPlayerDeck`, bottom glass blur deck)
 * - ArtworkMeshBackdrop.kt (`FullArtworkBlurBackdrop`, `FullArtworkScrim`, `boxBlurred`)
 * - PlayerPlatformUi.android.kt (`renderEffectBlurSupported`)
 */

package com.nexamusic.music.ui.player

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeEffectScope
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** One shared travel time keeps the deck, blur glass, dim, and credits moving as a unit. */
internal const val SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS = 420

/** Default Spotify Canvas delay before its optional automatic collapse. */
internal const val SPOTIFY_CANVAS_CONTROLS_IDLE_MS = 5_000L

/** The deck's fade back in on returning from lyrics or the queue. */
internal const val PLAYER_DECK_FADE_IN_MS = 700

/** Shared top-only scrim transition for the Canvas lower deck. */
internal const val SPOTIFY_DECK_TOP_FADE_FRACTION = 0.28f

/** BitChord's flat dim above the glass deck so buttons/text stay crisp over any video. */
internal const val SPOTIFY_CANVAS_DIM_ALPHA = 0.5f

/** BitChord's live Haze sampling scale for continuously changing Canvas video. */
internal const val SPOTIFY_DECK_BLUR_INPUT_SCALE = 0.18f

/** Exact copy of BitChord's `LYRICS_BLUR_RADIUS` for live Canvas / artwork blur behind Lyrics. */
internal val BIT_CHORD_LYRICS_BLUR_RADIUS = 56.dp

/** Exact copy of BitChord's `lyricsBlurStyle` (`LockScreenPlayer.kt` lines 589–595). */
private val bitChordLyricsBlurStyle = HazeStyle(
    backgroundColor = Color.Transparent,
    tints = emptyList(),
    blurRadius = BIT_CHORD_LYRICS_BLUR_RADIUS,
    noiseFactor = 0f,
    fallbackTint = HazeTint(Color.Black.copy(alpha = 0.55f)),
)

/**
 * Exact copy of BitChord's full-screen live blur layer drawn over a playing Canvas video
 * (or album artwork) when Lyrics open (`LockScreenPlayer.kt` lines 526–539).
 * Samples at `0.18f` fixed scale on API 31+ for smooth 60fps real-time video blur.
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun BitChordLyricsLiveBlurLayer(
    alpha: Float,
    hazeState: HazeState,
    canvasLive: Boolean,
    reduced: Boolean,
    modifier: Modifier = Modifier,
) {
    if (alpha <= 0f) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .then(
                if (reduced || !renderEffectBlurSupported) {
                    Modifier.background(Color.Black.copy(alpha = 0.58f))
                } else {
                    Modifier.optimizedHazeEffect(
                        state = hazeState,
                        style = bitChordLyricsBlurStyle,
                    ) {
                        inputScale = HazeInputScale.Fixed(if (canvasLive) SPOTIFY_DECK_BLUR_INPUT_SCALE else 0.33f)
                        canDrawArea = { true }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurEnabled = true
                    }
                },
            )
            .background(Color.Black.copy(alpha = 0.22f)),
    )
}

/** RenderEffect, API 31+; `Modifier.blur` and live Haze blur are no-ops below it. */
internal val renderEffectBlurSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** How far a finger may wander inside a Canvas tap and still count as a tap. */
private const val CANVAS_TAP_SLOP_FACTOR = 2.5f

/** How much of the slab covers the frost on the player's drawers and popups. */
internal const val MENU_FROST_ALPHA = 0.80f

/** The menu panel's charcoal, and the player's — which is dark whatever the theme. */
internal val MenuFrostDark = Color(0xFF1C1C1E)

internal const val LIVE_FROST_INPUT_SCALE = 0.10f

/**
 * Exact copy of BitChord's `optimizedHazeEffect`.
 * Keeps Haze's visual style while sampling at 33% resolution (or overridden per call site).
 */
@OptIn(ExperimentalHazeApi::class)
internal fun Modifier.optimizedHazeEffect(
    state: HazeState,
    style: HazeStyle = HazeStyle.Unspecified,
    block: (HazeEffectScope.() -> Unit)? = null,
): Modifier = hazeEffect(state, style) {
    inputScale = HazeInputScale.Fixed(0.33f)
    block?.invoke(this)
}

internal fun menuFrost(fill: Color, alpha: Float = MENU_FROST_ALPHA): HazeStyle = HazeStyle(
    backgroundColor = fill,
    tints = listOf(HazeTint(fill.copy(alpha = alpha))),
    blurRadius = 24.dp,
    noiseFactor = 0f,
    fallbackTint = HazeTint(fill),
)

@OptIn(ExperimentalHazeApi::class)
internal fun Modifier.liveMenuFrost(
    state: HazeState,
    fill: Color,
    alpha: Float = MENU_FROST_ALPHA,
): Modifier =
    optimizedHazeEffect(state = state, style = menuFrost(fill, alpha)) {
        inputScale = HazeInputScale.Fixed(LIVE_FROST_INPUT_SCALE)
        canDrawArea = { true }
    }

/**
 * Exact copy of BitChord's `playerDeckSlideIn` / `playerDeckSlideOut`.
 */
internal fun playerDeckSlideIn() = slideInVertically(
    animationSpec = tween(
        SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS,
        easing = FastOutSlowInEasing,
    ),
    initialOffsetY = { it },
)

internal fun playerDeckSlideOut() = slideOutVertically(
    animationSpec = tween(
        SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS,
        easing = FastOutSlowInEasing,
    ),
    targetOffsetY = { it },
)

/**
 * Exact copy of BitChord's lower glass blur layer over a fullscreen Canvas video
 * (NowPlayingScreen.kt lines 3314–3381).
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
internal fun BitChordCanvasBottomBlurLayer(
    visible: Boolean,
    hazeState: HazeState,
    reduced: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.56f),
        enter = fadeIn(tween(SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS)) + playerDeckSlideIn(),
        exit = fadeOut(tween(SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS)) + playerDeckSlideOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (reduced || !renderEffectBlurSupported) {
                        Modifier.background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                SPOTIFY_DECK_TOP_FADE_FRACTION to Color.Black.copy(alpha = 0.40f),
                                1.00f to Color.Black.copy(alpha = 0.40f),
                            ),
                        )
                    } else {
                        Modifier.optimizedHazeEffect(
                            state = hazeState,
                            // Do not use HazeMaterials with Transparent: that preset treats
                            // transparent RGB as black and replaces its alpha with a dark 0.8 tint.
                            style = HazeStyle(
                                backgroundColor = Color.Transparent,
                                tints = emptyList(),
                                // Canvas stays sharp above the deck; the lower glass needs
                                // stronger separation from a moving video than static artwork.
                                blurRadius = 48.dp,
                                noiseFactor = 0f,
                                // Never leave a transparent hole if a GPU/TextureView frame drops blur.
                                fallbackTint = HazeTint(Color.Black.copy(alpha = 0.42f)),
                            ),
                        ) {
                            // Continuously changing video: 18% processes ~30% of the pixels
                            // of the 33% path with identical visual softness under a 48dp blur.
                            inputScale = HazeInputScale.Fixed(SPOTIFY_DECK_BLUR_INPUT_SCALE)
                            canDrawArea = { true }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurEnabled = true
                            mask = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                SPOTIFY_DECK_TOP_FADE_FRACTION to Color.Black,
                                1.00f to Color.Black,
                            )
                        }.background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                SPOTIFY_DECK_TOP_FADE_FRACTION to Color.Black.copy(alpha = 0.20f),
                                1.00f to Color.Black.copy(alpha = 0.46f),
                            ),
                        )
                    },
                ),
        )
    }
}

/**
 * Exact copy of BitChord's `SlidingPlayerDeck` (NowPlayingScreen.kt lines 817–905).
 * One animation value owns both the deck's pixels and the space it occupies so the
 * weighted region above and the credits row move on the exact same clock.
 */
@Composable
internal fun SlidingPlayerDeck(
    visible: Boolean,
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier,
    fadeIn: () -> Boolean = { false },
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    val alpha = remember { Animatable(1f) }

    LaunchedEffect(visible) {
        if (visible) {
            if (fadeIn() && reveal.value < 1f) {
                alpha.snapTo(0f)
                reveal.snapTo(1f)
                mounted = true
                alpha.animateTo(
                    1f,
                    tween(PLAYER_DECK_FADE_IN_MS, easing = LinearEasing),
                )
            } else {
                alpha.snapTo(1f)
                mounted = true
                reveal.animateTo(
                    1f,
                    tween(
                        SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        } else {
            reveal.animateTo(
                0f,
                tween(
                    SPOTIFY_CANVAS_CONTROLS_ANIMATION_MS,
                    easing = FastOutSlowInEasing,
                ),
            )
            mounted = false
        }
    }

    if (mounted) {
        Box(
            modifier = modifier
                .graphicsLayer {
                    this.alpha = alpha.value
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val animatedHeight = (placeable.height * reveal.value)
                        .roundToInt()
                        .coerceIn(constraints.minHeight, constraints.maxHeight)
                    layout(placeable.width, animatedHeight) {
                        placeable.placeRelative(0, 0)
                    }
                }
                // Hit target across the whole deck without consuming child clicks.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent()
                    }
                },
        ) {
            content()
        }
    }
}

/**
 * Exact copy of BitChord's `toggleSpotifyCanvasControlsOnTap` (LyricsControlsGesture.kt lines 108–136).
 * Observes at PointerEventPass.Final and never consumes the gesture so buttons, links,
 * like, and overflow menu receive taps normally while empty Canvas space toggles controls.
 */
@Composable
internal fun Modifier.toggleSpotifyCanvasControlsOnTap(
    enabled: Boolean,
    onToggle: () -> Unit,
): Modifier {
    val currentOnToggle = rememberUpdatedState(onToggle)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        val tapSlop = viewConfiguration.touchSlop * CANVAS_TAP_SLOP_FACTOR
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var dragged = false
            var claimed = down.isConsumed
            do {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                claimed = claimed || change.isConsumed
                if ((change.position - down.position).getDistance() > tapSlop ||
                    event.changes.size > 1
                ) {
                    dragged = true
                }
                if (!change.pressed) {
                    if (!dragged && !claimed) currentOnToggle.value()
                    break
                }
            } while (true)
        }
    }
}

// ---------------------------------------------------------------------------
// Exact copy of BitChord's FullArtworkBlurBackdrop (ArtworkMeshBackdrop.kt)
// for the Lyrics screen background — 128px 3-pass box blur + FullArtworkScrim.
// ---------------------------------------------------------------------------

private const val FULL_BLUR_SOURCE_PX = 128
private const val FULL_BLUR_PASSES = 3

private val FallbackBackdrop = Color(0xFF121212)

/** BitChord's exact shade over the blurred artwork, deepening toward the controls at the foot. */
internal val FullArtworkScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.34f),
    0.55f to Color.Black.copy(alpha = 0.48f),
    1f to Color.Black.copy(alpha = 0.64f),
)

private val bitChordFullBlurCache = object : LinkedHashMap<String, ImageBitmap>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, ImageBitmap>) = size > 8
}

@Composable
internal fun rememberBitChordFullArtworkBlur(imageUrl: String?): ImageBitmap? {
    val context = LocalContext.current
    var loaded by remember { mutableStateOf(imageUrl to imageUrl?.let(bitChordFullBlurCache::get)) }

    LaunchedEffect(imageUrl) {
        val cached = imageUrl?.let(bitChordFullBlurCache::get)
        if (cached != null) {
            loaded = imageUrl to cached
            return@LaunchedEffect
        }
        if (imageUrl == null) {
            loaded = null to null
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .size(FULL_BLUR_SOURCE_PX)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val bitmap = (result as? SuccessResult)?.image?.toBitmap()
        if (bitmap == null) {
            loaded = imageUrl to null
            return@LaunchedEffect
        }
        val ready = withContext(Dispatchers.Default) {
            bitmap.asImageBitmap().bitChordBoxBlurred(FULL_BLUR_PASSES)
        }
        bitChordFullBlurCache[imageUrl] = ready
        loaded = imageUrl to ready
    }
    return loaded.second
}

/**
 * Exact copy of BitChord's `FullArtworkBlurBackdrop` for Pika Music's Lyrics background.
 * Uses the zero-RenderEffect `BitChordArtworkMeshBackdrop` automatically on API < 31
 * (e.g. Android 10 tablets) or when the bitmap decode hasn't landed yet.
 * Leaves `Lyrics.kt` layout/text completely untouched — only replaces the background behind it.
 */
@Composable
internal fun BitChordFullArtworkBlurBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    val bitmap = rememberBitChordFullArtworkBlur(imageUrl)
    Box(modifier = modifier.fillMaxSize().background(FallbackBackdrop)) {
        if (!renderEffectBlurSupported || bitmap == null) {
            BitChordArtworkMeshBackdrop(
                imageUrl = imageUrl,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val painter = remember(bitmap) { BitmapPainter(bitmap) }
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRect(brush = FullArtworkScrim)
        }
    }
}

private fun ImageBitmap.bitChordBoxBlurred(passes: Int): ImageBitmap {
    val w = width
    val h = height
    if (w < 2 || h < 2) return this
    val source = IntArray(w * h)
    readPixels(source, 0, 0, w, h)
    val target = IntArray(source.size)
    val radius = (minOf(w, h) / 12).coerceAtLeast(2)

    repeat(passes) {
        bitChordBoxBlurPass(source, target, w, h, radius, horizontal = true)
        bitChordBoxBlurPass(target, source, w, h, radius, horizontal = false)
    }
    return Bitmap.createBitmap(source, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun bitChordBoxBlurPass(
    source: IntArray,
    target: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
) {
    val major = if (horizontal) width else height
    val minor = if (horizontal) height else width
    val window = radius * 2 + 1
    repeat(minor) { fixed ->
        var red = 0
        var green = 0
        var blue = 0
        fun pixel(at: Int): Int {
            val position = at.coerceIn(0, major - 1)
            return if (horizontal) source[fixed * width + position]
            else source[position * width + fixed]
        }
        for (offset in -radius..radius) {
            val color = pixel(offset)
            red += color shr 16 and 0xFF
            green += color shr 8 and 0xFF
            blue += color and 0xFF
        }
        repeat(major) { moving ->
            val index = if (horizontal) fixed * width + moving else moving * width + fixed
            val r = ((red + window / 2) / window).coerceIn(0, 255)
            val g = ((green + window / 2) / window).coerceIn(0, 255)
            val b = ((blue + window / 2) / window).coerceIn(0, 255)
            target[index] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            val leaving = pixel(moving - radius)
            val entering = pixel(moving + radius + 1)
            red += (entering shr 16 and 0xFF) - (leaving shr 16 and 0xFF)
            green += (entering shr 8 and 0xFF) - (leaving shr 8 and 0xFF)
            blue += (entering and 0xFF) - (leaving and 0xFF)
        }
    }
}
