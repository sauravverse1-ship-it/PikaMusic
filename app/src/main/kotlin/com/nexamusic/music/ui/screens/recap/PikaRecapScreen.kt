/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.recap

import android.app.Activity
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.nexamusic.music.LocalDatabase
import com.nexamusic.music.R
import com.nexamusic.music.recap.PikaRecapEngine
import com.nexamusic.music.recap.PikaRecapShareRenderer
import com.nexamusic.music.recap.RecapData
import com.nexamusic.music.recap.RecapPeriodType
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.screens.wrapped.WrappedAudioService
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val RECAP_SLIDE_COUNT = 12
private const val SLIDE_DURATION_MS = 5800L

private class RecapConfettiPool(val count: Int) {
    private val rng = Random(2026)
    val x = FloatArray(count) { rng.nextFloat() }
    val y = FloatArray(count) { rng.nextFloat() }
    val speed = FloatArray(count) { 0.08f + rng.nextFloat() * 0.16f }
    val sizeDp = FloatArray(count) { 4f + rng.nextFloat() * 5f }
    val drift = FloatArray(count) { 0.7f + rng.nextFloat() * 1.4f }
    val phase = FloatArray(count) { rng.nextFloat() * 6.283f }
    val cIdx = IntArray(count) { rng.nextInt(4) }
}

private class RecapGrainPool(val count: Int) {
    private val rng = Random(99)
    val x = FloatArray(count) { rng.nextFloat() }
    val y = FloatArray(count) { rng.nextFloat() }
}

/**
 * Full-screen 9:16 Spotify Wrapped-style Pika Recap story experience with 12 premium frosted
 * liquid-glass slides, dynamic artwork-tinted color worlds, interactive quiz, month-by-month
 * artist race, 3D album carousel, preview audio, and 1080×1920 / 1080×1080 image sharing.
 */
@Composable
fun PikaRecapScreen(
    navController: NavController,
    initialPeriod: RecapPeriodType = RecapPeriodType.YEARLY,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val database = LocalDatabase.current.get()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val reducedMotion = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }

    var selectedPeriod by remember { mutableStateOf(initialPeriod) }
    var recapData by remember(selectedPeriod) {
        mutableStateOf(PikaRecapEngine.loadCached(context, selectedPeriod))
    }
    var isLoading by remember(selectedPeriod) { mutableStateOf(recapData == null) }
    var currentSlide by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var slideProgress by remember { mutableFloatStateOf(0f) }
    var isSharing by remember { mutableStateOf(false) }

    val audioService = remember { WrappedAudioService(context) }
    val isMuted by audioService.isMuted.collectAsStateWithLifecycle()

    val onClose: () -> Unit = { navController.popBackStack() }
    BackHandler(onBack = onClose)

    // Immersive full-screen mode + lifecycle-safe preview audio management.
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioService.pause()
                Lifecycle.Event.ON_RESUME -> audioService.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioService.release()
        }
    }

    // Recompute Recap in background whenever period changes; UI renders cache instantly!
    LaunchedEffect(selectedPeriod) {
        val cached = PikaRecapEngine.loadCached(context, selectedPeriod)
        if (cached != null) {
            recapData = cached
            isLoading = false
        } else {
            isLoading = true
        }
        val fresh = runCatching {
            PikaRecapEngine.compute(context, database, selectedPeriod)
        }.getOrNull()
        if (fresh != null) {
            recapData = fresh
        }
        isLoading = false
        currentSlide = 0
        slideProgress = 0f
    }

    // Soft preview playback of the user's #1 song.
    LaunchedEffect(recapData?.topSongs?.firstOrNull()?.id) {
        val topId = recapData?.topSongs?.firstOrNull()?.id ?: return@LaunchedEffect
        audioService.playTrack(topId)
    }

    // Auto-advance timer (pauses on long-press, pauses on final summary card).
    LaunchedEffect(currentSlide, isPaused, recapData?.isEnoughData) {
        slideProgress = 0f
        if (recapData?.isEnoughData != true || currentSlide >= RECAP_SLIDE_COUNT - 1) return@LaunchedEffect
        var elapsed = 0f
        var lastNs = withFrameNanos { it }
        while (elapsed < SLIDE_DURATION_MS) {
            val nowNs = withFrameNanos { it }
            if (!isPaused) {
                elapsed += ((nowNs - lastNs) / 1_000_000f).coerceAtMost(50f)
                slideProgress = (elapsed / SLIDE_DURATION_MS).coerceIn(0f, 1f)
            }
            lastNs = nowNs
        }
        if (currentSlide < RECAP_SLIDE_COUNT - 1) {
            currentSlide++
        }
    }

    val palette = recapData?.palette
    val baseDark = Color(palette?.baseDarkHex ?: 0xFF1F050D)
    val accent1 = Color(palette?.primaryHex ?: 0xFFFF375F)
    val accent2 = Color(palette?.secondaryHex ?: 0xFFF5C542)
    val accent3 = Color(palette?.tertiaryHex ?: 0xFFA855F7)

    val meshPhase = if (reducedMotion) 0f else rememberInfiniteTransition(label = "recapMesh").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "meshAngle",
    ).value

    val grainPool = remember { RecapGrainPool(180) }
    val confettiPool = remember { RecapConfettiPool(40) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0205))
            .pointerInput(currentSlide, recapData?.isEnoughData) {
                if (recapData?.isEnoughData != true) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -90f && currentSlide < RECAP_SLIDE_COUNT - 1) {
                            currentSlide++
                        } else if (dragAccum > 90f && currentSlide > 0) {
                            currentSlide--
                        }
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, delta -> dragAccum += delta },
                )
            }
            .pointerInput(currentSlide, recapData?.isEnoughData) {
                if (recapData?.isEnoughData != true) return@pointerInput
                detectTapGestures(
                    onLongPress = { isPaused = true },
                    onPress = {
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        // Left 32% goes back, right 68% advances (except Quiz slide 2 & Summary slide 11 handle taps cleanly).
                        if (offset.x < size.width * 0.32f) {
                            if (currentSlide > 0) currentSlide--
                        } else if (currentSlide != 2 && currentSlide < RECAP_SLIDE_COUNT - 1) {
                            currentSlide++
                        }
                    },
                )
            },
    ) {
        // Layer 1: Dynamic artwork-tinted animated gradient mesh + grain texture.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val shift = currentSlide * 0.52f
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(baseDark, Color(0xFF14030A), Color(0xFF070204)),
                ),
            )
            val o1 = Offset(
                size.width * (0.22f + 0.25f * cos(meshPhase + shift)),
                size.height * (0.18f + 0.16f * sin(meshPhase + shift)),
            )
            val o2 = Offset(
                size.width * (0.78f - 0.22f * sin(meshPhase * 0.8f + shift)),
                size.height * (0.68f - 0.18f * cos(meshPhase + shift)),
            )
            val o3 = Offset(
                size.width * (0.50f + 0.24f * cos(meshPhase * 1.1f - shift)),
                size.height * (0.88f - 0.15f * sin(meshPhase * 0.9f)),
            )
            drawCircle(
                Brush.radialGradient(listOf(accent1.copy(alpha = 0.46f), Color.Transparent), o1, size.width * 0.88f),
                size.width * 0.90f,
                o1,
            )
            drawCircle(
                Brush.radialGradient(listOf(accent2.copy(alpha = 0.30f), Color.Transparent), o2, size.width * 0.82f),
                size.width * 0.84f,
                o2,
            )
            drawCircle(
                Brush.radialGradient(listOf(accent3.copy(alpha = 0.26f), Color.Transparent), o3, size.width * 0.72f),
                size.width * 0.74f,
                o3,
            )
            // Subtle film grain texture so gradients feel tactile and premium.
            for (i in 0 until grainPool.count) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.035f),
                    radius = 1.2f,
                    center = Offset(grainPool.x[i] * size.width, grainPool.y[i] * size.height),
                )
            }
        }

        val data = recapData
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Preparing your Pika Recap…",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        } else if (data == null || !data.isEnoughData) {
            // Required friendly empty state when listening history is empty or too small.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(text = "🎧", fontSize = 64.sp)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Your Recap is cooking 🎧",
                    fontFamily = SFProDisplayFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Listen more and come back! Every song played for 30+ seconds builds your private, on-device story.",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color.White.copy(alpha = 0.74f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(26.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(accent1, accent2)))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 28.dp, vertical = 13.dp),
                ) {
                    Text(
                        text = "Back to Music",
                        fontFamily = SFProDisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A040A),
                    )
                }
            }
        } else {
            // Active 12-slide story content.
            AnimatedContent(
                targetState = currentSlide,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f))) togetherWith
                        fadeOut(tween(180))
                },
                label = "recapSlide",
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 92.dp, bottom = 78.dp, start = 20.dp, end = 20.dp),
            ) { slide ->
                when (slide) {
                    0 -> SlideIntro(data, accent1, accent2, confettiPool, reducedMotion)
                    1 -> SlideMinutes(data, accent1, accent2, reducedMotion)
                    2 -> SlideTopSongQuiz(
                        data = data,
                        accent1 = accent1,
                        accent2 = accent2,
                        confettiPool = confettiPool,
                        onNext = { if (currentSlide < RECAP_SLIDE_COUNT - 1) currentSlide++ },
                    )
                    3 -> SlideTopSongs(data, accent1, accent2)
                    4 -> SlideTopArtistsAndRace(data, accent1, accent2, accent3, reducedMotion)
                    5 -> SlideTopAlbumsCarousel(data, accent1, accent2)
                    6 -> SlideTopGenres(data, accent1, accent2)
                    7 -> SlidePersonality(data)
                    8 -> SlideListeningAge(data, accent1, accent2, reducedMotion)
                    9 -> SlideBiggestDay(data, accent1, accent2)
                    10 -> SlideStreaksAndHabits(data, accent1, accent2, accent3)
                    else -> SlideSummaryCard(
                        data = data,
                        accent1 = accent1,
                        accent2 = accent2,
                        onShareStory = {
                            if (!isSharing) {
                                isSharing = true
                                scope.launch {
                                    runCatching { PikaRecapShareRenderer.shareSlide(context, data, 11, square = false) }
                                        .onFailure { Toast.makeText(context, "Could not share card", Toast.LENGTH_SHORT).show() }
                                    isSharing = false
                                }
                            }
                        },
                        onShareSquare = {
                            if (!isSharing) {
                                isSharing = true
                                scope.launch {
                                    runCatching { PikaRecapShareRenderer.shareSlide(context, data, 11, square = true) }
                                        .onFailure { Toast.makeText(context, "Could not share card", Toast.LENGTH_SHORT).show() }
                                    isSharing = false
                                }
                            }
                        },
                    )
                }
            }
        }

        // Top Story Chrome: progress bars + period pills + mute/close.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (data != null && data.isEnoughData) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (i in 0 until RECAP_SLIDE_COUNT) {
                        val fill = when {
                            i < currentSlide -> 1f
                            i == currentSlide -> slideProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .background(Color.White),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecapPeriodType.entries.forEach { period ->
                        val active = period == selectedPeriod
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                                .border(
                                    0.8.dp,
                                    if (active) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                                    CircleShape,
                                )
                                .clickable { selectedPeriod = period }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = period.shortLabel,
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecapChromeCircle(label = if (isMuted) "🔇" else "🔊") { audioService.toggleMute() }
                    RecapChromeCircle(label = "✕", onClick = onClose)
                }
            }
        }

        // Bottom bar: Share current slide as 1080×1920 image + watermark.
        if (data != null && data.isEnoughData) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Made with Pika Music",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.62f),
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable {
                            if (!isSharing) {
                                isSharing = true
                                scope.launch {
                                    runCatching {
                                        PikaRecapShareRenderer.shareSlide(context, data, currentSlide, square = false)
                                    }.onFailure {
                                        Toast.makeText(context, "Could not share slide", Toast.LENGTH_SHORT).show()
                                    }
                                    isSharing = false
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isSharing) "Rendering…" else "Share Story",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapChromeCircle(label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onClick),
    ) {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun GlassSurface(
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFFF375F),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), accent.copy(alpha = 0.35f), Color.White.copy(alpha = 0.10f))),
                shape,
            ),
    ) {
        content()
    }
}

// ── Slide 1: Intro ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SlideIntro(
    data: RecapData,
    accent1: Color,
    accent2: Color,
    confetti: RecapConfettiPool,
    reducedMotion: Boolean,
) {
    val t = if (reducedMotion) 1f else rememberInfiniteTransition(label = "introConfetti").animateFloat(
        0f, 10f, infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart), label = "ct",
    ).value

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val colors = arrayOf(accent1, accent2, Color.White, Color(0xFFA855F7))
            for (i in 0 until confetti.count) {
                val py = ((confetti.y[i] + t * confetti.speed[i]) % 1f) * size.height
                val px = (confetti.x[i] * size.width) + sin(t * confetti.drift[i] + confetti.phase[i]) * 22f
                drawCircle(colors[confetti.cIdx[i]].copy(alpha = 0.65f), confetti.sizeDp[i].dp.toPx(), Offset(px, py))
            }
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, Brush.linearGradient(listOf(Color.White.copy(0.6f), accent2)), RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pika_bg_crimson_default),
                    contentDescription = "Pika Music",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = data.yearLabel,
                fontFamily = SFProDisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 72.sp,
                color = accent2,
                letterSpacing = (-2).sp,
            )
            Text(
                text = data.displayTitle,
                fontFamily = SFProDisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Tap right to explore • Hold to pause",
                fontFamily = SFProDisplayFontFamily,
                fontSize = 13.5.sp,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

// ── Slide 2: Minutes Listened ──────────────────────────────────────────────────────────────────
@Composable
private fun SlideMinutes(data: RecapData, accent1: Color, accent2: Color, reducedMotion: Boolean) {
    val nf = remember { NumberFormat.getIntegerInstance() }
    val countAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(data.totalMinutes) {
        if (!reducedMotion) countAnim.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    val displayed = (data.totalMinutes * countAnim.value).roundToInt()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text("MINUTES LISTENED", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(12.dp))
        Text(
            text = nf.format(displayed),
            fontFamily = SFProDisplayFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 78.sp,
            lineHeight = 82.sp,
            color = Color.White,
        )
        Text("minutes", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = accent1)
        Spacer(Modifier.height(24.dp))
        GlassSurface(accent = accent2, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "That's ${String.format("%.1f", data.daysListened)} days of music.",
                    fontFamily = SFProDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = Color.White,
                )
                Text(
                    text = "${nf.format(data.totalPlays)} counted plays • ${nf.format(data.uniqueSongs)} songs • ${nf.format(data.uniqueArtists)} artists",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

// ── Slide 3: Interactive Top Song Quiz ─────────────────────────────────────────────────────────
@Composable
private fun SlideTopSongQuiz(
    data: RecapData,
    accent1: Color,
    accent2: Color,
    confetti: RecapConfettiPool,
    onNext: () -> Unit,
) {
    val answer = data.topSongs.firstOrNull() ?: return
    val options = if (data.quizOptions.isNotEmpty()) data.quizOptions else data.topSongs.take(4)
    var selectedId by remember { mutableStateOf<String?>(null) }
    val correct = selectedId == answer.id

    Box(Modifier.fillMaxSize()) {
        if (correct) {
            Canvas(Modifier.fillMaxSize()) {
                val cs = arrayOf(accent1, accent2, Color(0xFF34D399), Color.White)
                for (i in 0 until confetti.count) {
                    drawCircle(cs[confetti.cIdx[i]].copy(0.75f), confetti.sizeDp[i].dp.toPx(), Offset(confetti.x[i] * size.width, confetti.y[i] * size.height))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("POP QUIZ", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (selectedId == null) "Guess your #1 song" else if (correct) "Nailed it! 🎉" else "Almost! It was…",
                fontFamily = SFProDisplayFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 30.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            options.forEach { song ->
                val isPicked = selectedId == song.id
                val isAnswer = song.id == answer.id
                val border = when {
                    selectedId != null && isAnswer -> Color(0xFF34D399)
                    isPicked && !isAnswer -> Color(0xFFFB7185)
                    else -> Color.White.copy(alpha = 0.22f)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selectedId != null && isAnswer) Color(0xFF34D399).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f))
                        .border(1.3.dp, border, RoundedCornerShape(18.dp))
                        .clickable { if (selectedId == null) selectedId = song.id }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = song.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artistName, fontFamily = SFProDisplayFontFamily, fontSize = 12.5.sp, color = Color.White.copy(0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (selectedId != null) {
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(accent1, accent2)))
                        .clickable(onClick = onNext)
                        .padding(horizontal = 28.dp, vertical = 12.dp),
                ) {
                    Text("Reveal Top 5 →", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1A040A))
                }
            }
        }
    }
}

// ── Slide 4: Top 5 Songs (+ #1 Hero Artwork with Shine Sweep) ──────────────────────────────────
@Composable
private fun SlideTopSongs(data: RecapData, accent1: Color, accent2: Color) {
    val top = data.topSongs.firstOrNull()
    val shine = rememberInfiniteTransition(label = "artShine").animateFloat(
        -0.5f, 1.5f, infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart), label = "sx",
    ).value

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("YOUR TOP SONGS", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(12.dp))
        if (top != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = top.thumbnailUrl,
                    contentDescription = top.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(0.28f), Color.Transparent),
                                    start = Offset(size.width * (shine - 0.3f), 0f),
                                    end = Offset(size.width * (shine + 0.2f), size.height),
                                ),
                            )
                        }
                        .border(1.4.dp, accent2.copy(0.75f), RoundedCornerShape(22.dp)),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("#1 ANTHEM", fontFamily = SFProDisplayFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = accent2, letterSpacing = 1.4.sp)
                    Text(top.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 23.sp, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${top.artistName} • ${top.playCount} plays", fontFamily = SFProDisplayFontFamily, fontSize = 13.5.sp, color = Color.White.copy(0.78f))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        data.topSongs.take(5).forEachIndexed { i, song ->
            GlassSurface(accent = accent1, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 20.sp, color = if (i == 0) accent2 else Color.White.copy(0.7f), modifier = Modifier.width(26.dp))
                    AsyncImage(model = song.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)))
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artistName, fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, color = Color.White.copy(0.68f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${song.playCount}x", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = accent2)
                }
            }
        }
    }
}

// ── Slide 5: Top 5 Artists + Animated Month-by-Month Artist Race ───────────────────────────────
@Composable
private fun SlideTopArtistsAndRace(data: RecapData, accent1: Color, accent2: Color, accent3: Color, reducedMotion: Boolean) {
    val frames = data.artistRaceFrames
    var frameIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(frames.size, reducedMotion) {
        if (frames.size <= 1 || reducedMotion) {
            frameIdx = (frames.size - 1).coerceAtLeast(0)
            return@LaunchedEffect
        }
        while (true) {
            delay(950L)
            frameIdx = (frameIdx + 1) % frames.size
        }
    }
    val activeFrame = frames.getOrNull(frameIdx)
    val barColors = listOf(accent1, accent2, accent3, Color(0xFF38BDF8), Color(0xFF34D399))

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("TOP 5 ARTISTS", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(10.dp))
        data.topArtists.take(5).forEachIndexed { i, artist ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 19.sp, color = if (i == 0) accent2 else Color.White.copy(0.75f), modifier = Modifier.width(24.dp))
                AsyncImage(model = artist.imageUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(CircleShape).border(1.dp, barColors[i % barColors.size], CircleShape))
                Spacer(Modifier.width(12.dp))
                Text(artist.name, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("${artist.minutes}m", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White.copy(0.80f))
            }
        }
        if (activeFrame != null && activeFrame.artistMinutes.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            GlassSurface(accent = accent3, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ARTIST RACE", fontFamily = SFProDisplayFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = Color.White.copy(0.72f))
                        Text(activeFrame.monthLabel, fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Black, color = accent2)
                    }
                    val maxMin = (activeFrame.artistMinutes.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
                    activeFrame.artistMinutes.take(4).forEachIndexed { idx, (name, min) ->
                        val frac = (min.toFloat() / maxMin.toFloat()).coerceIn(0.06f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(name, fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${min}m", fontFamily = SFProDisplayFontFamily, fontSize = 11.5.sp, color = Color.White.copy(0.72f))
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(0.12f))) {
                                Box(Modifier.fillMaxHeight().fillMaxWidth(frac).clip(CircleShape).background(barColors[idx % barColors.size]))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Slide 6: Top Albums 3D Stacked Carousel ────────────────────────────────────────────────────
@Composable
private fun SlideTopAlbumsCarousel(data: RecapData, accent1: Color, accent2: Color) {
    val albums = data.topAlbums.take(5)
    var focus by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("TOP ALBUMS", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(22.dp))
        Box(modifier = Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            albums.forEachIndexed { i, album ->
                val delta = i - focus
                val absD = kotlin.math.abs(delta)
                if (absD <= 2) {
                    AsyncImage(
                        model = album.coverUrl,
                        contentDescription = album.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(196.dp)
                            .graphicsLayer {
                                translationX = delta * 58.dp.toPx()
                                scaleX = (1f - absD * 0.14f).coerceAtLeast(0.65f)
                                scaleY = (1f - absD * 0.14f).coerceAtLeast(0.65f)
                                rotationY = (-delta * 18f)
                                alpha = (1f - absD * 0.30f).coerceAtLeast(0.25f)
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.4.dp, if (delta == 0) accent2 else Color.White.copy(0.25f), RoundedCornerShape(24.dp))
                            .clickable { focus = i },
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        albums.getOrNull(focus)?.let { alb ->
            Text("#${focus + 1} • ${alb.title}", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color.White, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${alb.artistName} • ${alb.minutes} min", fontFamily = SFProDisplayFontFamily, fontSize = 14.sp, color = accent1)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            albums.forEachIndexed { i, _ ->
                Box(
                    Modifier
                        .size(if (i == focus) 20.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(if (i == focus) accent2 else Color.White.copy(0.32f))
                        .clickable { focus = i },
                )
            }
        }
    }
}

// ── Slide 7: Top Genres & Moods ────────────────────────────────────────────────────────────────
@Composable
private fun SlideTopGenres(data: RecapData, accent1: Color, accent2: Color) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("YOUR SOUND PALETTE", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(8.dp))
        Text("Top Genres & Moods", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 32.sp, color = Color.White)
        Spacer(Modifier.height(22.dp))
        data.topGenres.forEach { g ->
            val col = Color(g.colorHex)
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.name, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("${g.percentage.roundToInt()}%", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 16.sp, color = col)
                }
                Box(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).background(Color.White.copy(0.12f))) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth((g.percentage / 100f).coerceIn(0.08f, 1f)).clip(CircleShape).background(Brush.horizontalGradient(listOf(col, accent1))))
                }
            }
        }
    }
}

// ── Slide 8: Listening Personality ─────────────────────────────────────────────────────────────
@Composable
private fun SlidePersonality(data: RecapData) {
    val accent = Color(data.personality.accentHex)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("LISTENING PERSONALITY", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent)
        Spacer(Modifier.height(22.dp))
        GlassSurface(accent = accent, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(data.personality.emoji, fontSize = 72.sp)
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(accent.copy(0.24f))
                        .border(1.dp, accent, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(data.personality.badge, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 1.5.sp, color = accent)
                }
                Spacer(Modifier.height(14.dp))
                Text(data.personality.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 28.sp, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(data.personality.subtitle, fontFamily = SFProDisplayFontFamily, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White.copy(0.80f), textAlign = TextAlign.Center)
            }
        }
    }
}

// ── Slide 9: Listening Age ─────────────────────────────────────────────────────────────────────
@Composable
private fun SlideListeningAge(data: RecapData, accent1: Color, accent2: Color, reducedMotion: Boolean) {
    val ageAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(data.listeningAge) {
        if (!reducedMotion) ageAnim.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val shown = (data.listeningAge * ageAnim.value).roundToInt()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("LISTENING AGE", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(18.dp))
        Text("$shown", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 120.sp, color = accent1)
        Text("years young", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Based on the average release year (${data.avgReleaseYear}) of your most-played tracks.",
            fontFamily = SFProDisplayFontFamily,
            fontSize = 14.5.sp,
            color = Color.White.copy(0.75f),
            textAlign = TextAlign.Center,
        )
    }
}

// ── Slide 10: Your Biggest Day ─────────────────────────────────────────────────────────────────
@Composable
private fun SlideBiggestDay(data: RecapData, accent1: Color, accent2: Color) {
    val bd = data.biggestDay
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("YOUR BIGGEST DAY", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(16.dp))
        Text(bd?.dateLabel ?: "Today", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 36.sp, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("${bd?.minutes ?: data.totalMinutes} minutes", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 44.sp, color = accent1)
        Spacer(Modifier.height(22.dp))
        if (bd != null && bd.topSongTitle.isNotBlank()) {
            GlassSurface(accent = accent2, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = bd.topSongArt, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(14.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ON REPEAT THAT DAY", fontFamily = SFProDisplayFontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = accent2, letterSpacing = 1.2.sp)
                        Text(bd.topSongTitle, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${bd.topSongArtist} • ${bd.topSongRepeats} plays", fontFamily = SFProDisplayFontFamily, fontSize = 13.sp, color = Color.White.copy(0.74f))
                    }
                }
            }
        }
    }
}

// ── Slide 11: Streaks & Habits ─────────────────────────────────────────────────────────────────
@Composable
private fun SlideStreaksAndHabits(data: RecapData, accent1: Color, accent2: Color, accent3: Color) {
    val h = data.habits
    val labels = listOf("Morning", "Afternoon", "Evening", "Night")
    val maxTod = (h.timeOfDayMinutes.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.Start) {
        Text("STREAKS & HABITS", fontFamily = SFProDisplayFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = accent2)
        Spacer(Modifier.height(10.dp))
        Text("🔥 ${h.longestStreakDays}-day streak", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 36.sp, color = Color.White)
        Spacer(Modifier.height(18.dp))
        GlassSurface(accent = accent3, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("WHEN YOU LISTEN", fontFamily = SFProDisplayFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.70f), letterSpacing = 1.2.sp)
                Row(Modifier.fillMaxWidth().height(92.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                    labels.forEachIndexed { idx, lbl ->
                        val min = h.timeOfDayMinutes.getOrElse(idx) { 0L }
                        val frac = (min.toFloat() / maxTod.toFloat()).coerceIn(0.10f, 1f)
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                            Box(
                                Modifier
                                    .width(34.dp)
                                    .fillMaxHeight(frac * 0.78f)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                    .background(Brush.verticalGradient(listOf(if (idx == 3) accent3 else accent1, accent2.copy(0.7f)))),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(lbl.take(4), fontFamily = SFProDisplayFontFamily, fontSize = 11.sp, color = Color.White.copy(0.76f))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        h.mostReplayedInDaySong?.let { s ->
            GlassSurface(accent = accent1, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("MOST REPLAYED IN A DAY", fontFamily = SFProDisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent2)
                        Text(s.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${h.mostReplayedInDayCount}×", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 18.sp, color = accent1)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        h.mostSkippedSong?.let { s ->
            GlassSurface(accent = accent3, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("MOST SKIPPED", fontFamily = SFProDisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(0.70f))
                        Text(s.title, fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${s.playCount} skips", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White.copy(0.76f))
                }
            }
        }
    }
}

// ── Slide 12: Summary Share Card (1080×1920 & 1080×1080) ───────────────────────────────────────
@Composable
private fun SlideSummaryCard(
    data: RecapData,
    accent1: Color,
    accent2: Color,
    onShareStory: () -> Unit,
    onShareSquare: () -> Unit,
) {
    val nf = remember { NumberFormat.getIntegerInstance() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(accent = accent2, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = data.topArtists.firstOrNull()?.imageUrl ?: data.topSongs.firstOrNull()?.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).border(1.2.dp, accent2, RoundedCornerShape(18.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PIKA RECAP • ${data.yearLabel}", fontFamily = SFProDisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp, color = accent2)
                        Text("${nf.format(data.totalMinutes)} min", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Black, fontSize = 28.sp, color = Color.White)
                        Text("${data.personality.emoji} ${data.personality.badge} • ${data.topGenres.firstOrNull()?.name ?: "Mix"}", fontFamily = SFProDisplayFontFamily, fontSize = 11.5.sp, color = Color.White.copy(0.80f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TOP SONGS", fontFamily = SFProDisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Black, color = accent1)
                        data.topSongs.take(5).forEachIndexed { i, s ->
                            Text("${i + 1}. ${s.title}", fontFamily = SFProDisplayFontFamily, fontSize = 11.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("TOP ARTISTS", fontFamily = SFProDisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Black, color = accent2)
                        data.topArtists.take(5).forEachIndexed { i, a ->
                            Text("${i + 1}. ${a.name}", fontFamily = SFProDisplayFontFamily, fontSize = 11.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(accent1, accent2)))
                    .clickable(onClick = onShareStory),
            ) {
                Text("Share 9:16 Story", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, color = Color(0xFF1A040A))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onShareSquare),
            ) {
                Text("Share 1:1 Post", fontFamily = SFProDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
            }
        }
    }
}
