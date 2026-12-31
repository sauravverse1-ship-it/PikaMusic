package com.nexamusic.music.ui.theme.comic

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import com.nexamusic.music.db.entities.LyricsEntity
import com.nexamusic.music.lyrics.LyricsUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.nexamusic.music.constants.AudioEffectStyleKey
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.extensions.toggleRepeatMode
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.audio.AudioEffectStyle
import com.nexamusic.music.ui.component.BottomSheetState
import com.nexamusic.music.ui.component.SoundEffectsDialog
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.random.Random

/** Razor-sleek cinematic diagonal panel shape (~5.5° Japanese artbook cut). */
private class AnimeFrameShape(
    private val leftBottomFrac: Float = 0.96f,
    private val rightBottomFrac: Float = 0.85f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * rightBottomFrac)
            lineTo(0f, size.height * leftBottomFrac)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * **PIKA MUSIC — ANIME PREMIUM EDITION** (Collector's Japanese Editorial Player).
 * - Crystal-clear ~58% cinematic hero artwork + live Canvas video (zero muddy dots on focal art)
 * - Floating sakura/starlight bokeh particles + diagonal prism light beams
 * - Crisp `PIKA MUSIC ◆ ON AIR` pill, vertical edition margin stamp, sleek diamond status badge
 * - Razor-thin double-hairline slanted sash + subtle edge-only screentone fade
 * - High-contrast editorial display title with accent-tinted offset shadow & `ARTIST ◆` rule
 * - Sleek cinema-reel seek bar + counter-rotating celestial Hero Play button
 * - Uncluttered frosted-paper Obi Dock (`Lyrics · Queue · DJ · FX · Sound`)
 */
@Composable
fun PikaComicPlayer(
    mediaMetadata: MediaMetadata,
    playerConnection: PlayerConnection,
    state: BottomSheetState,
    navController: NavController,
    isLiked: Boolean,
    isPlaying: Boolean,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    lyricsEntity: LyricsEntity? = null,
    canvasController: com.nexamusic.music.ui.player.CanvasVideoController? = null,
    hasCanvasVideo: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val menuState = com.nexamusic.music.ui.component.LocalMenuState.current
    val bottomSheetPageState = com.nexamusic.music.ui.component.LocalBottomSheetPageState.current
    val canvasVideoActive = hasCanvasVideo || (canvasController?.hasRenderedCanvasFrame == true)
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val djState by playerConnection.djRemixController.state.collectAsState()
    val (effectStyleId) = rememberPreference(AudioEffectStyleKey, AudioEffectStyle.NONE.id)
    val activeEffect = remember(effectStyleId) { AudioEffectStyle.fromId(effectStyleId) }

    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(playerConnection.player.duration.takeIf { it > 0 } ?: (mediaMetadata.duration * 1000L)) }
    var showMenu by remember { mutableStateOf(false) }
    var showSoundEffects by remember { mutableStateOf(false) }
    var showQuickMix by remember { mutableStateOf(false) }
    var showVinylDeck by remember { mutableStateOf(false) }
    var adaptiveAccent by remember(mediaMetadata.id) { mutableStateOf<Color?>(null) }

    val syncedLines = remember(lyricsEntity) {
        val raw = lyricsEntity?.lyrics?.trim().orEmpty()
        if (raw.contains('[') && raw.contains(':')) LyricsUtils.parseLyrics(raw) else emptyList()
    }
    val liveLyricLine = remember(syncedLines, positionMs) {
        if (syncedLines.isEmpty()) null
        else syncedLines.lastOrNull { positionMs + 140L >= it.time }?.text?.takeIf { it.isNotBlank() }
    }

    // Sample vibrant anime-poster dominant accent from the cover art when enabled
    LaunchedEffect(mediaMetadata.id, mediaMetadata.thumbnailUrl, config.artworkAdaptiveAccent) {
        if (!config.artworkAdaptiveAccent || mediaMetadata.thumbnailUrl.isNullOrBlank()) {
            adaptiveAccent = null
            return@LaunchedEffect
        }
        val sampled = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(mediaMetadata.thumbnailUrl)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val bmp = loader.execute(req).image?.toBitmap() ?: return@runCatching null
                val p = Palette.from(bmp).generate()
                val argb = p.getVibrantColor(p.getLightVibrantColor(p.getMutedColor(p.getDominantColor(0))))
                if (argb != 0) Color(argb) else null
            }.getOrNull()
        }
        adaptiveAccent = sampled
    }

    LaunchedEffect(mediaMetadata.id, isPlaying) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val d = playerConnection.player.duration
            if (d > 0) durationMs = d
            delay(250L)
        }
    }

    val isSecondaryPlate = remember(mediaMetadata.id) { (mediaMetadata.id.hashCode() and 1) != 0 }
    val heroTint = remember(adaptiveAccent, isSecondaryPlate, palette, config.preset.isDark) {
        val raw = adaptiveAccent ?: if (isSecondaryPlate) palette.blue else palette.red
        clampAccentContrast(raw, config.preset.isDark)
    }
    val duotoneFilter = remember(config.artworkTreatment) { createComicDuotoneFilter(config.artworkTreatment * 0.65f) }
    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val subtleGrain = (0.02f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.045f)
    val leftCut = 0.96f
    val rightCut = 0.85f
    val panelShape = remember { AnimeFrameShape(leftCut, rightCut) }

    // --- Fluid 120 FPS Anime Animations (strictly graphicsLayer) ---
    val animActive = config.animationMode != ComicAnimationMode.OFF
    val isFullAnim = config.animationMode == ComicAnimationMode.FULL
    val titleEnter = remember { Animatable(0f) }
    val artSettle = remember { Animatable(1f) }
    val katanaSweep = remember { Animatable(0f) }
    val cmykFlash = remember { Animatable(0f) }
    val sleeveDragX = remember { Animatable(0f) }
    LaunchedEffect(mediaMetadata.id) {
        if (animActive) {
            titleEnter.snapTo(22f)
            launch { titleEnter.animateTo(0f, ComicMotion.SleeveSpring) }
            katanaSweep.snapTo(0f)
            launch { katanaSweep.animateTo(1f, tween(durationMillis = 680, easing = LinearEasing)) }
            if (config.cmykFlashEnabled) {
                cmykFlash.snapTo(0.85f)
                launch { cmykFlash.animateTo(0f, tween(220)) }
            }
            artSettle.snapTo(1.07f)
            artSettle.animateTo(1f, ComicMotion.SleeveSpring)
        } else {
            titleEnter.snapTo(0f)
            artSettle.snapTo(1f)
            katanaSweep.snapTo(0f)
            cmykFlash.snapTo(0f)
        }
    }

    val heartPop = remember { Animatable(1f) }
    val heartBloom = remember { Animatable(0f) }
    LaunchedEffect(isLiked) {
        if (animActive && isLiked) {
            heartPop.snapTo(0.75f)
            launch { heartPop.animateTo(1f, spring(dampingRatio = 0.40f, stiffness = 500f)) }
            heartBloom.snapTo(0f)
            heartBloom.animateTo(1f, tween(520))
        }
    }

    val animValues = if (animActive) {
        val tr = rememberInfiniteTransition(label = "animeMotion")
        val glow = tr.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "glow",
        ).value
        val drift = tr.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(if (isFullAnim) 7000 else 11000, easing = LinearEasing), RepeatMode.Restart),
            label = "drift",
        ).value
        val kenBurns = if (isPlaying) {
            tr.animateFloat(
                initialValue = 1f,
                targetValue = if (isFullAnim) 1.07f else 1.035f,
                animationSpec = infiniteRepeatable(tween(if (isFullAnim) 6500 else 11000, easing = LinearEasing), RepeatMode.Reverse),
                label = "kb",
            ).value
        } else 1f
        val beatPulse = if (isPlaying) {
            val beatMs = (60_000f / (djState.deckA.bpm.takeIf { it > 40f } ?: 116f).coerceIn(50f, 200f)).toInt()
            tr.animateFloat(
                initialValue = 1f,
                targetValue = if (isFullAnim) 1.06f else 1.025f,
                animationSpec = infiniteRepeatable(tween(beatMs, easing = LinearEasing), RepeatMode.Reverse),
                label = "beat",
            ).value
        } else 1f
        listOf(glow, drift, kenBurns, beatPulse)
    } else listOf(1f, 0.25f, 1f, 1f)

    val liveGlow = animValues[0]
    val driftPhase = animValues[1]
    val artZoom = animValues[2] * artSettle.value
    val beatScale = animValues[3]

    // Sleek anime banner toast on user action
    var toastText by remember { mutableStateOf<String?>(null) }
    var toastTick by remember { mutableLongStateOf(0L) }
    val toastAnim = remember { Animatable(0f) }
    LaunchedEffect(toastTick) {
        if (toastText != null) {
            toastAnim.snapTo(0f)
            toastAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 480f))
            delay(560L)
            toastAnim.animateTo(0f, tween(240))
            toastText = null
        }
    }
    fun fireBanner(word: String) {
        toastText = word
        toastTick++
    }

    val liveTag = when {
        activeEffect != AudioEffectStyle.NONE -> activeEffect.title.uppercase().take(10)
        djState.deckA.bpm > 40f -> buildString {
            append("${djState.deckA.bpm.roundToInt()} BPM")
            djState.deckA.camelotKey?.let { append(" • $it") }
        }
        canvasVideoActive -> "CANVAS"
        else -> "HI-FI"
    }
    val diamondLabel = when {
        !isPlaying -> "PAUSE"
        activeEffect != AudioEffectStyle.NONE -> "FX"
        canvasVideoActive -> "LIVE"
        djState.deckA.bpm > 40f -> "${djState.deckA.bpm.roundToInt()}"
        else -> "OP"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = subtleGrain),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. CRYSTAL-CLEAR CINEMATIC ANIME HERO (~58% height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.58f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(panelShape)
                        .background(palette.deepInk)
                        .comicCmykFlash(cmykFlash.value, redColor = heroTint)
                        .pointerInput(mediaMetadata.id) {
                            detectTapGestures(
                                onLongPress = { showVinylDeck = !showVinylDeck },
                                onDoubleTap = {
                                    if (!isLiked) fireBanner("SAVED ◆ FAVORITES")
                                    playerConnection.toggleLike()
                                    if (animActive && config.cmykFlashEnabled) {
                                        scope.launch {
                                            cmykFlash.snapTo(0.7f)
                                            cmykFlash.animateTo(0f, tween(200))
                                        }
                                    }
                                },
                            )
                        }
                        .pointerInput(mediaMetadata.id) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDrag = 0f },
                                onDragCancel = {
                                    scope.launch { sleeveDragX.animateTo(0f, ComicMotion.SleeveSpring) }
                                },
                                onDragEnd = {
                                    val threshold = 110.dp.toPx()
                                    when {
                                        totalDrag <= -threshold -> {
                                            fireBanner("NEXT ▶")
                                            playerConnection.seekToNext()
                                        }
                                        totalDrag >= threshold -> {
                                            fireBanner("◀ PREV")
                                            playerConnection.seekToPrevious()
                                        }
                                    }
                                    scope.launch { sleeveDragX.animateTo(0f, ComicMotion.SleeveSpring) }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalDrag += dragAmount
                                    scope.launch {
                                        sleeveDragX.snapTo(totalDrag.coerceIn(-180f, 180f) * 0.42f)
                                    }
                                },
                            )
                        },
                ) {
                    AsyncImage(
                        model = mediaMetadata.thumbnailUrl,
                        contentDescription = mediaMetadata.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = duotoneFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = artZoom
                                scaleY = artZoom
                                translationX = sleeveDragX.value
                                rotationZ = sleeveDragX.value * 0.025f
                            },
                    )

                    // Mount CanvasVideoSurface as soon as Canvas media is loaded (not only after
                    // the first frame renders) so animated album art actually starts playing.
                    if (canvasController != null && (canvasController.hasCanvasMedia || hasCanvasVideo)) {
                        com.nexamusic.music.ui.player.CanvasVideoSurface(
                            controller = canvasController,
                            crop = true,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Diagonal Shinkai-style prism light beams + silky cinematic top/bottom scrim
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    0f to heroTint.copy(alpha = 0.20f),
                                    0.42f to Color.Transparent,
                                    0.65f to palette.paper.copy(alpha = 0.08f),
                                    1f to palette.deepInk.copy(alpha = 0.42f),
                                )
                            )
                            .background(
                                Brush.verticalGradient(
                                    0f to palette.deepInk.copy(alpha = 0.44f),
                                    0.22f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    1f to palette.deepInk.copy(alpha = 0.50f),
                                )
                            )
                            .animeLightBeams(accentColor = heroTint.copy(alpha = 0.14f))
                    )

                    // Floating anime starlight / sakura bokeh particles (gentle upward drift)
                    if (animActive) {
                        AnimeStarlightParticles(
                            phase = driftPhase,
                            tint = palette.paper,
                            accent = heroTint,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Manga edge speed-lines + 45° corner screentone + crop framing brackets
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .mangaPanelOverlays(
                                inkColor = palette.deepInk.copy(alpha = 0.24f),
                                lightColor = palette.paper.copy(alpha = 0.28f),
                                accentColor = heroTint.copy(alpha = 0.42f),
                                pulse = liveGlow,
                            )
                    )

                    // Live Spectrum Visualizer bars along bottom seam when Canvas video is off
                    if (config.showSpectrumVisualizer && !canvasVideoActive && isPlaying) {
                        ComicSpectrumBars(
                            phase = driftPhase,
                            barColor = heroTint,
                            inkColor = palette.paper.copy(alpha = 0.86f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(46.dp)
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                        )
                    }

                    // Interactive Vinyl Turntable Overlay on long-press of hero artwork
                    if (showVinylDeck) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(palette.deepInk.copy(alpha = 0.86f))
                                .clickable { showVinylDeck = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(168.dp)
                                        .graphicsLayer { rotationZ = if (isPlaying) driftPhase * 360f else 0f }
                                        .clip(CircleShape)
                                        .background(Color(0xFF141414))
                                        .border(3.dp, heroTint, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(134.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AsyncImage(
                                            model = mediaMetadata.thumbnailUrl,
                                            contentDescription = mediaMetadata.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, palette.paper, CircleShape),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    ComicLabel(
                                        text = "-4 BEAT",
                                        backgroundColor = palette.paper,
                                        textColor = palette.deepInk,
                                        modifier = Modifier.clickable {
                                            playerConnection.djRemixController.beatJump(com.nexamusic.music.playback.dj.DeckId.A, -4f)
                                        },
                                    )
                                    ComicLabel(
                                        text = "SPINBACK",
                                        backgroundColor = heroTint,
                                        modifier = Modifier.clickable {
                                            playerConnection.djRemixController.triggerBackspin(com.nexamusic.music.playback.dj.DeckId.A)
                                        },
                                    )
                                    ComicLabel(
                                        text = "+4 BEAT",
                                        backgroundColor = palette.paper,
                                        textColor = palette.deepInk,
                                        modifier = Modifier.clickable {
                                            playerConnection.djRemixController.beatJump(com.nexamusic.music.playback.dj.DeckId.A, 4f)
                                        },
                                    )
                                }
                                Text(
                                    text = "TAP TO EXIT TURNTABLE",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.2.sp,
                                    color = palette.paper.copy(alpha = 0.72f),
                                )
                            }
                        }
                    }

                    // Diagonal katana-flash shimmer sweep across artwork on track change
                    if (katanaSweep.value in 0.01f..0.99f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = -size.width * 0.35f + katanaSweep.value * size.width * 1.75f
                            val slash = Path().apply {
                                moveTo(cx, 0f)
                                lineTo(cx + 58.dp.toPx(), 0f)
                                lineTo(cx - 86.dp.toPx(), size.height)
                                lineTo(cx - 144.dp.toPx(), size.height)
                                close()
                            }
                            drawPath(slash, color = Color.White.copy(alpha = (1f - katanaSweep.value) * 0.34f))
                        }
                    }
                }

                // Authentic Manga vertical narration box on upper-left of artwork (clean English)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 16.dp, top = 62.dp)
                        .graphicsLayer { rotationZ = -2f + (liveGlow - 0.7f) * 1.4f }
                        .background(palette.paper.copy(alpha = 0.94f), RoundedCornerShape(3.dp))
                        .border(1.8.dp, palette.deepInk, RoundedCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (isPlaying) "L\nI\nV\nE" else "O\nF\nF",
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.deepInk,
                    )
                }

                // Razor-thin double-hairline angled sash + subtle edge screentone fade
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .animeDiagonalSash(
                            paperColor = palette.paper,
                            inkColor = palette.deepInk,
                            accentColor = heroTint,
                            leftCutFrac = leftCut,
                            rightCutFrac = rightCut,
                        )
                )

                // Top Editorial Overlay Bar: [⌄]  [PIKA MUSIC ◆ LIVE]  [⋯]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        AnimeGlassControl(
                            icon = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            onClick = { state.collapseSoft() },
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            // Bilingual Japanese-editorial live capsule
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(palette.deepInk.copy(alpha = 0.78f))
                                    .border(1.dp, palette.paper.copy(alpha = 0.36f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(
                                    text = "PIKA MUSIC",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.6.sp,
                                    color = palette.paper,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .graphicsLayer {
                                            rotationZ = 45f
                                            alpha = liveGlow
                                            scaleX = 0.85f + 0.3f * liveGlow
                                            scaleY = 0.85f + 0.3f * liveGlow
                                        }
                                        .background(heroTint)
                                )
                                Text(
                                    text = liveTag,
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp,
                                    color = palette.paper.copy(alpha = 0.92f),
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isPlaying) "ON AIR" else "PAUSED",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    color = palette.paper.copy(alpha = 0.85f),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(palette.paper.copy(alpha = 0.45f))
                                            .clickable { onOpenLyrics() }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(palette.paper)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(palette.paper.copy(alpha = 0.45f))
                                            .clickable { onOpenQueue() }
                                    )
                                }
                            }
                        }

                        Box {
                            AnimeGlassControl(
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                onClick = {
                                    menuState.show {
                                        com.nexamusic.music.ui.menu.PlayerMenu(
                                            mediaMetadata = mediaMetadata,
                                            navController = navController,
                                            playerBottomSheetState = state,
                                            onShowDetailsDialog = {
                                                bottomSheetPageState.showFloating {
                                                    com.nexamusic.music.ui.utils.ShowMediaInfo(mediaMetadata.id)
                                                }
                                            },
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                // Sleek angled anime diamond badge floating cleanly on the diagonal seam
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 22.dp)
                        .graphicsLayer {
                            scaleX = beatScale
                            scaleY = beatScale
                            rotationZ = 45f
                        }
                        .size(46.dp)
                        .background(palette.deepInk, RoundedCornerShape(6.dp))
                        .border(1.5.dp, heroTint, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = diamondLabel,
                        fontFamily = PikaComicTokens.BodyFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.paper,
                        modifier = Modifier.rotate(-45f),
                    )
                }

                // Subtle Japanese edition stamp bottom-left of hero seam
                if (isPlaying) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 20.dp, bottom = 32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ComicEqualizerBars(color = palette.paper)
                        Text(
                            text = if (activeEffect != AudioEffectStyle.NONE) activeEffect.title.uppercase() else "NOW PLAYING",
                            fontFamily = PikaComicTokens.BodyFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp,
                            color = palette.paper.copy(alpha = 0.9f),
                        )
                    }
                }
            }

            // 2. REFINED ANIME EDITORIAL LOWER DECK (clean, breathable, luxury contrast)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.42f)
                    .padding(horizontal = 22.dp)
                    .padding(top = 12.dp, bottom = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // High-contrast Title + Artist + Hairline rule + Elastic Heart
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                                .graphicsLayer {
                                    translationY = titleEnter.value * density * 0.45f
                                    rotationZ = -0.5f
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box {
                                Text(
                                    text = mediaMetadata.title.uppercase(),
                                    fontFamily = config.displayFont.toFontFamily(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    lineHeight = 27.sp,
                                    letterSpacing = (-0.2).sp,
                                    color = heroTint.copy(alpha = 0.22f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.offset(x = 2.dp, y = 2.dp),
                                )
                                Text(
                                    text = mediaMetadata.title.uppercase(),
                                    fontFamily = config.displayFont.toFontFamily(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    lineHeight = 27.sp,
                                    letterSpacing = (-0.2).sp,
                                    color = palette.deepInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(heroTint, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "ARTIST",
                                        fontFamily = PikaComicTokens.BodyFont,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 8.sp,
                                        letterSpacing = 1.sp,
                                        color = palette.paper,
                                    )
                                }
                                Text(
                                    text = artistLine,
                                    fontFamily = config.secondaryFont.toFontFamily(),
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 17.sp,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Box(contentAlignment = Alignment.Center) {
                            if (heartBloom.value in 0.01f..0.99f) {
                                Canvas(modifier = Modifier.size(62.dp)) {
                                    drawCircle(
                                        color = heroTint.copy(alpha = (1f - heartBloom.value) * 0.75f),
                                        radius = (20f + heartBloom.value * 24f) * density,
                                        style = Stroke(width = 1.8.dp.toPx()),
                                    )
                                }
                            }
                            ComicCircularControl(
                                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favourite",
                                onClick = {
                                    if (!isLiked) fireBanner("SAVED ◆ FAVORITES")
                                    playerConnection.toggleLike()
                                },
                                size = 44.dp,
                                iconSize = 21.dp,
                                backgroundColor = palette.paper,
                                iconTint = if (isLiked) heroTint else palette.deepInk,
                                borderWidth = 1.7.dp,
                                shadowOffset = 2.dp,
                                modifier = Modifier.scale(heartPop.value),
                            )
                        }
                    }

                    // Minimal anime editorial hairline divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.width(26.dp).height(2.dp).background(heroTint))
                        Box(modifier = Modifier.weight(1f).height(0.8.dp).background(palette.ink.copy(alpha = 0.22f)))
                        Text(
                            text = "✧",
                            fontSize = 9.sp,
                            color = heroTint,
                        )
                    }
                }

                // Ronin Blade Katana Seek Bar with centered live Audio Quality Badge (like normal Player)
                KatanaBladeSeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    timeColor = palette.ink.copy(alpha = 0.78f),
                    onSeek = { target ->
                        playerConnection.player.seekTo(target)
                        positionMs = target
                    },
                    centerBadge = {
                        com.nexamusic.music.ui.player.AudioQualityBadge(
                            playerConnection = playerConnection,
                            tint = palette.deepInk,
                            chrome = false,
                            onOpenQualitySettings = {
                                state.collapseSoft()
                                navController.navigate("settings/player")
                            },
                            onOpenPipeline = {
                                state.collapseSoft()
                                navController.navigate("settings/audio_pipeline")
                            },
                        )
                    },
                )

                // Precision transport controls with celestial counter-rotating hero play button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicCircularControl(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled },
                        size = 40.dp,
                        iconSize = 18.dp,
                        borderWidth = 1.5.dp,
                        shadowOffset = 1.5.dp,
                        active = shuffleModeEnabled,
                    )
                    ComicCircularControl(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = {
                            fireBanner("◀ PREV")
                            playerConnection.seekToPrevious()
                        },
                        size = 48.dp,
                        iconSize = 24.dp,
                        borderWidth = 1.7.dp,
                        shadowOffset = 2.dp,
                    )
                    ComicHeroPlayButton(
                        isPlaying = isPlaying,
                        playIcon = Icons.Rounded.PlayArrow,
                        pauseIcon = Icons.Rounded.Pause,
                        bpm = djState.deckA.bpm.takeIf { it > 40f },
                        onClick = {
                            fireBanner(if (isPlaying) "PAUSE ‖ HOLD" else "PLAY ▶ LIVE")
                            playerConnection.player.togglePlayPause()
                        },
                    )
                    ComicCircularControl(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        onClick = {
                            fireBanner("NEXT ▶")
                            playerConnection.seekToNext()
                        },
                        size = 48.dp,
                        iconSize = 24.dp,
                        borderWidth = 1.7.dp,
                        shadowOffset = 2.dp,
                    )
                    ComicCircularControl(
                        icon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        onClick = { playerConnection.player.toggleRepeatMode() },
                        size = 40.dp,
                        iconSize = 18.dp,
                        borderWidth = 1.5.dp,
                        shadowOffset = 1.5.dp,
                        active = repeatMode != Player.REPEAT_MODE_OFF,
                    )
                }

                // Optional one-line live synced lyric caption ribbon right above the command dock
                if (config.showLyricRibbon && liveLyricLine != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.vintagePaper.copy(alpha = 0.92f))
                            .border(1.2.dp, palette.deepInk.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenLyrics)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.width(3.dp).height(13.dp).background(heroTint, RoundedCornerShape(1.5.dp)))
                        Text(
                            text = liveLyricLine,
                            fontFamily = config.secondaryFont.toFontFamily(),
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.5.sp,
                            color = palette.deepInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "LYRICS ›",
                            fontFamily = PikaComicTokens.BodyFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 8.sp,
                            letterSpacing = 0.7.sp,
                            color = heroTint,
                        )
                    }
                }

                // Upgraded Anime Comic Manga Collector's Command Deck (Lyrics · Queue · DJ · FX · Sound)
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Sleek hard ink offset shadow
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 2.5.dp, y = 4.dp)
                            .background(palette.deepInk, RoundedCornerShape(24.dp))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(palette.paper)
                            .comicHalftoneBackground(
                                dotColor = palette.ink.copy(alpha = 0.06f),
                                spacingDp = 8.dp,
                                dotRadiusDp = 1.dp,
                                gradientDensity = true,
                            )
                            .border(2.dp, palette.deepInk, RoundedCornerShape(24.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Top hardware latch accent strip
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .width(32.dp)
                                .height(2.6.dp)
                                .clip(CircleShape)
                                .background(heroTint)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AnimeDockAction(
                                icon = Icons.Rounded.Lyrics,
                                label = "Lyrics",
                                subLabel = "TEXT",
                                accent = heroTint,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenLyrics,
                            )
                            AnimeDockDivider()
                            AnimeDockAction(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                label = "Queue",
                                subLabel = "NEXT",
                                accent = heroTint,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenQueue,
                            )
                            AnimeDockDivider()
                            AnimeDockAction(
                                icon = Icons.Rounded.Tune,
                                label = "DJ",
                                subLabel = "MIX",
                                accent = heroTint,
                                active = showQuickMix,
                                modifier = Modifier.weight(1f),
                                onClick = { showQuickMix = true },
                            )
                            AnimeDockDivider()
                            AnimeDockAction(
                                icon = Icons.Rounded.AutoAwesome,
                                label = if (activeEffect != AudioEffectStyle.NONE) activeEffect.title.take(5) else "FX",
                                subLabel = if (activeEffect != AudioEffectStyle.NONE) "ON" else "DSP",
                                accent = heroTint,
                                active = activeEffect != AudioEffectStyle.NONE,
                                modifier = Modifier.weight(1f),
                                onClick = { showSoundEffects = true },
                            )
                            AnimeDockDivider()
                            AnimeDockAction(
                                icon = Icons.Rounded.Equalizer,
                                label = "Sound",
                                subLabel = "EQ",
                                accent = heroTint,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    navController.navigate("settings/equalizer")
                                    state.collapseSoft()
                                },
                            )
                        }
                    }
                }
            }
        }

        // Crisp vertical English edition margin stamp
        Text(
            text = "SIDE A  •  PIKA MUSIC  •  PREMIUM",
            fontFamily = PikaComicTokens.BodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            letterSpacing = 1.6.sp,
            color = palette.inkGrey.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 48.dp, y = 92.dp)
                .rotate(90f),
        )

        // Custom Comic Universe 4.0 vertical Volume HUD overlay
        PikaComicVolumeHud(
            modifier = Modifier.align(Alignment.CenterEnd)
        )

        // Sleek katana-style banner toast on interaction
        val banner = toastText
        if (banner != null && toastAnim.value > 0.02f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-44).dp)
                    .graphicsLayer {
                        scaleX = 0.85f + 0.15f * toastAnim.value
                        scaleY = 0.85f + 0.15f * toastAnim.value
                        alpha = toastAnim.value.coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.deepInk.copy(alpha = 0.92f))
                    .border(1.2.dp, heroTint, RoundedCornerShape(4.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = banner,
                    fontFamily = PikaComicTokens.BodyFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = palette.paper,
                )
            }
        }
    }

    if (showSoundEffects) {
        SoundEffectsDialog(onDismiss = { showSoundEffects = false })
    }
    if (showQuickMix) {
        PikaComicQuickMixSheet(
            djController = playerConnection.djRemixController,
            accentColor = heroTint,
            onDismiss = { showQuickMix = false },
            onOpenFullConsole = {
                showQuickMix = false
                navController.navigate("dj_console")
                state.collapseSoft()
            },
        )
    }
}

@Composable
private fun AnimeGlassControl(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && config.animationMode != ComicAnimationMode.OFF) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "glassPop",
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(palette.deepInk.copy(alpha = 0.56f))
            .border(1.dp, palette.paper.copy(alpha = 0.42f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = palette.paper, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun AnimeDockDivider() {
    val palette = LocalPikaComicPalette.current
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .height(28.dp)
            .background(palette.ink.copy(alpha = 0.16f))
    )
}

@Composable
private fun AnimeDockAction(
    icon: ImageVector,
    label: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && config.animationMode != ComicAnimationMode.OFF) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f),
        label = "animeDockPop",
    )
    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent else Color.Transparent)
            .then(
                if (active) Modifier.border(1.2.dp, palette.deepInk, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.paper else palette.deepInk,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            fontFamily = PikaComicTokens.BodyFont,
            fontWeight = if (active) FontWeight.Black else FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.2.sp,
            color = if (active) palette.paper else palette.deepInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subLabel,
            fontFamily = PikaComicTokens.BodyFont,
            fontSize = 6.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = if (active) palette.paper.copy(alpha = 0.88f) else palette.inkGrey.copy(alpha = 0.68f),
            maxLines = 1,
        )
    }
}

/** Crisp diagonal Shinkai-style prism light beams sweeping across the artwork panel. */
private fun Modifier.animeLightBeams(accentColor: Color): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val beam1 = Path().apply {
        moveTo(w * 0.58f, 0f)
        lineTo(w * 0.82f, 0f)
        lineTo(w * 0.40f, h)
        lineTo(w * 0.22f, h)
        close()
    }
    val beam2 = Path().apply {
        moveTo(w * 0.88f, 0f)
        lineTo(w * 0.98f, 0f)
        lineTo(w * 0.68f, h)
        lineTo(w * 0.60f, h)
        close()
    }
    onDrawBehind {
        drawPath(beam1, color = accentColor)
        drawPath(beam2, color = Color.White.copy(alpha = 0.08f))
    }
}

/** Soft floating starlight/bokeh diamond particles drifting smoothly upward over the hero art. */
@Composable
private fun AnimeStarlightParticles(
    phase: Float,
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val seeds = remember {
        val rng = Random(2026)
        List(10) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                2.5f + rng.nextFloat() * 4.5f,
            )
        }
    }
    Canvas(modifier = modifier) {
        seeds.forEachIndexed { idx, (xF, yF, rDp) ->
            val yProg = (yF - phase + 2f) % 1f
            val x = xF * size.width
            val y = yProg * size.height * 0.88f
            val alpha = (kotlin.math.sin(yProg * Math.PI).toFloat()).coerceIn(0f, 1f) * 0.68f
            val r = rDp.dp.toPx()
            val c = if (idx % 3 == 0) accent.copy(alpha = alpha) else tint.copy(alpha = alpha)
            val p = Path().apply {
                moveTo(x, y - r)
                lineTo(x + r * 0.35f, y - r * 0.35f)
                lineTo(x + r, y)
                lineTo(x + r * 0.35f, y + r * 0.35f)
                lineTo(x, y + r)
                lineTo(x - r * 0.35f, y + r * 0.35f)
                lineTo(x - r, y)
                lineTo(x - r * 0.35f, y - r * 0.35f)
                close()
            }
            drawPath(p, color = c)
        }
    }
}

/** Razor-thin double-hairline angled sash with silky micro-halftone edge fade. */
private fun Modifier.animeDiagonalSash(
    paperColor: Color,
    inkColor: Color,
    accentColor: Color,
    leftCutFrac: Float,
    rightCutFrac: Float,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val yL = h * leftCutFrac
    val yR = h * rightCutFrac
    val fadeH = 44.dp.toPx()
    val step = 8.dp.toPx().roundToInt().coerceAtLeast(8)
    val bmpH = fadeH.roundToInt().coerceAtLeast(16)
    val bmpW = (w * 1.15f).roundToInt().coerceAtLeast(16)
    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val dp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = inkColor.copy(alpha = 0.14f).toArgb() }
    var row = 0
    var y = step * 0.5f
    while (y < bmpH) {
        val t = (y / bmpH).coerceIn(0f, 1f)
        val r = step * 0.28f * (1f - t * 0.9f)
        if (r >= 0.7f) {
            var x = if (row % 2 == 0) step * 0.5f else step.toFloat()
            while (x < bmpW) {
                c.drawCircle(x, y, r, dp)
                x += step
            }
        }
        y += step * 0.9f
        row++
    }
    val imgBmp = bmp.asImageBitmap()
    val belowFill = Path().apply {
        moveTo(-4f, yL)
        lineTo(w + 4f, yR)
        lineTo(w + 4f, h + 120f)
        lineTo(-4f, h + 120f)
        close()
    }
    val mainLine = Path().apply { moveTo(-4f, yL); lineTo(w + 4f, yR) }
    val subLine = Path().apply { moveTo(-4f, yL + 6.dp.toPx()); lineTo(w + 4f, yR + 6.dp.toPx()) }
    val accentLine = Path().apply { moveTo(-4f, yL - 4.dp.toPx()); lineTo(w * 0.55f, yL - 4.dp.toPx() + (yR - yL) * 0.55f) }
    val angleDeg = Math.toDegrees(atan2((yR - yL).toDouble(), w.toDouble())).toFloat()

    onDrawBehind {
        drawPath(belowFill, color = paperColor)
        drawContext.canvas.save()
        drawContext.canvas.translate(0f, yL + 6.dp.toPx())
        drawContext.canvas.rotate(angleDeg)
        drawImage(imgBmp, topLeft = Offset(-20f, 0f))
        drawContext.canvas.restore()
        drawPath(accentLine, color = accentColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        drawPath(mainLine, color = inkColor, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(subLine, color = inkColor.copy(alpha = 0.45f), style = Stroke(width = 0.9.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))))
    }
}

/** GPU-cached Manga comic panel overlays: 45° edge screentone, action speed-lines & crop brackets. */
private fun Modifier.mangaPanelOverlays(
    inkColor: Color,
    lightColor: Color,
    accentColor: Color,
    pulse: Float,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val speedPath = Path()
    val tonePath = Path()
    val rng = Random(8802)

    // Radial manga focus lines confined to outer corners so artwork center stays crystal clear
    for (i in 0 until 18) {
        val a = Math.toRadians(i * 5.0 + 4.0)
        val lenTR = (26f + rng.nextFloat() * 52f) * density
        speedPath.moveTo(w, 0f)
        speedPath.lineTo(w - (kotlin.math.cos(a) * lenTR).toFloat(), (kotlin.math.sin(a) * lenTR).toFloat())
        val lenTL = (22f + rng.nextFloat() * 46f) * density
        speedPath.moveTo(0f, 0f)
        speedPath.lineTo((kotlin.math.cos(a) * lenTL).toFloat(), (kotlin.math.sin(a) * lenTL).toFloat())
    }

    // Subtle 45° manga screentone corner wedge (bottom-left)
    val step = 9.dp.toPx()
    var k = 0f
    while (k < w * 0.34f) {
        tonePath.moveTo(k, h * 0.95f)
        tonePath.lineTo(k + 26.dp.toPx(), h * 0.95f - 26.dp.toPx())
        k += step
    }

    // Hand-inked manga corner framing brackets
    val bLen = 18.dp.toPx()
    val inset = 12.dp.toPx()
    val brackets = Path().apply {
        moveTo(inset, inset + bLen); lineTo(inset, inset); lineTo(inset + bLen, inset)
        moveTo(w - inset - bLen, inset); lineTo(w - inset, inset); lineTo(w - inset, inset + bLen)
        moveTo(inset, h * 0.89f - bLen); lineTo(inset, h * 0.89f); lineTo(inset + bLen, h * 0.89f)
    }

    val sw = 1.2.dp.toPx()
    onDrawBehind {
        drawPath(speedPath, color = lightColor.copy(alpha = 0.16f + 0.12f * pulse), style = Stroke(width = sw, cap = StrokeCap.Round))
        drawPath(tonePath, color = inkColor, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
        drawPath(brackets, color = accentColor, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Square))
    }
}

/** Lightweight 12-bar Comic Spectrum Visualizer synced smoothly to playback phase. */
@Composable
private fun ComicSpectrumBars(
    phase: Float,
    barColor: Color,
    inkColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val count = 12
        val slot = size.width / count
        val bw = slot * 0.56f
        for (i in 0 until count) {
            val wave = kotlin.math.abs(kotlin.math.sin((phase * Math.PI * 6.0) + i * 0.72)).toFloat()
            val env = 0.35f + 0.65f * kotlin.math.sin((i.toDouble() / (count - 1)) * Math.PI).toFloat()
            val h = (size.height * (0.20f + 0.80f * wave * env)).coerceAtLeast(4.dp.toPx())
            val x = i * slot + (slot - bw) / 2f
            val top = size.height - h
            drawRoundRect(
                color = barColor.copy(alpha = 0.82f),
                topLeft = Offset(x, top),
                size = Size(bw, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            // Crisp peak cap bar
            drawRect(
                color = inkColor,
                topLeft = Offset(x, (top - 3.dp.toPx()).coerceAtLeast(0f)),
                size = Size(bw, 2.dp.toPx()),
            )
        }
    }
}
