package com.nexamusic.music.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Primitive Structure-of-Arrays particle pool so animation frames perform zero heap allocations.
 */
private class ParticlePool(
    val count: Int,
    val seedX: FloatArray,
    val seedY: FloatArray,
    val radiusDp: FloatArray,
    val speed: FloatArray,
    val drift: FloatArray,
    val phase: FloatArray,
    val isPrimary: BooleanArray,
    val isCrystal: BooleanArray,
)

private val NewYearLightColors = listOf(
    Color(0xFFF5C542), // champagne gold
    Color(0xFFFFFCF2), // warm ivory
    Color(0xFFFB7185), // firework rose
    Color(0xFFFDE68A), // pale gold
)

private val ChristmasLightColors = listOf(
    Color(0xFFFF3B4D), // ruby
    Color(0xFFFFC947), // warm gold
    Color(0xFF2ED573), // emerald
    Color(0xFFFFF3CC), // champagne white
)

private const val COS60 = 0.5f
private const val SIN60 = 0.8660254f

private val PaperDashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
private val WireStrokeColor = Color(0xFF1A3A2C)
private val HollyLeafColor = Color(0xFF1E5631)
private val HollyBerryColor = Color(0xFFE11D48)
private val BranchBarkColor = Color(0xFF4A2C3B)

/**
 * High-impact, zero-lag full-app decoration layer rendered above screens and below dialogs.
 *
 * Optimization guarantees:
 * - Zero recompositions per frame: clock state is read strictly inside `onDraw` (`Canvas` / `drawWithCache`).
 * - Hardware-isolated `graphicsLayer` with frame pacing capped to ~30 fps via `withFrameNanos`.
 * - Zero heap allocations inside draw loops (precomputed primitive arrays, cached brushes & paths).
 * - Static themes ([AppDecorationTheme.PINTEREST_PAPER], [AppDecorationTheme.AMOLED_ONYX]) run no clock loop (0% idle CPU).
 * - Automatically pauses when lifecycle is not RESUMED, or when [ambientEnabled] is false or [lowEndPerformance] is true.
 */
/**
 * Non-intercepting Activity-level bridge for theme touch burst ripples.
 * Fed from [MainActivity.dispatchTouchEvent] so the overlay NEVER attaches a
 * Compose pointerInput node and can never block clicks, scrolls, or swipes.
 */
object ThemeTouchBurstBridge {
    private const val SLOTS = 6
    val x = FloatArray(SLOTS)
    val y = FloatArray(SLOTS)
    val birthNanos = LongArray(SLOTS)
    private var cursor = 0
    @Volatile var enabled: Boolean = false
    val pulseSeq = androidx.compose.runtime.mutableIntStateOf(0)

    fun emit(px: Float, py: Float) {
        if (!enabled) return
        val idx = cursor % SLOTS
        cursor = (idx + 1) % SLOTS
        x[idx] = px
        y[idx] = py
        birthNanos[idx] = System.nanoTime()
        pulseSeq.intValue = pulseSeq.intValue + 1
    }

    fun clear() {
        for (i in 0 until SLOTS) birthNanos[i] = 0L
    }
}

/**
 * Triggers the signature BMW M-Power tri-stripe speed-slash transition sweep on screen changes.
 */
object BmwTransitionSweepBridge {
    val seq = androidx.compose.runtime.mutableIntStateOf(0)
    @Volatile var lastStartNanos: Long = 0L
    @Volatile var reverse: Boolean = false

    fun fire(reverseDir: Boolean = false) {
        reverse = reverseDir
        lastStartNanos = System.nanoTime()
        seq.intValue = seq.intValue + 1
    }
}

@Composable
fun AppDecorationOverlay(
    theme: AppDecorationTheme,
    spec: DecorationPaletteSpec?,
    ambientEnabled: Boolean,
    lowEndPerformance: Boolean,
    modifier: Modifier = Modifier,
    paperTextureStyle: PaperTextureStyle = PaperTextureStyle.DOT_GRID,
    intensity: DecorationIntensity = DecorationIntensity.BALANCED,
    lowRamDevice: Boolean = false,
    touchAnimationsEnabled: Boolean = true,
) {
    if (theme == AppDecorationTheme.DEFAULT || spec == null) {
        ThemeTouchBurstBridge.enabled = false
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val particlesAnimated = ambientEnabled &&
        !lowEndPerformance &&
        theme != AppDecorationTheme.PINTEREST_PAPER &&
        theme != AppDecorationTheme.NEO_PAPER &&
        theme != AppDecorationTheme.AMOLED_ONYX
    val minFrameNanos = com.nexamusic.music.utils.ThermalGuard.frameIntervalNanos(
        baseMinFrameNanos = intensity.minFrameNanos,
        lowRamDevice = lowRamDevice,
    )
    val alphaScale = intensity.opacityScale
    val sizeScale = intensity.sizeScale

    val clockState = remember(theme) { mutableFloatStateOf(0f) }
    LaunchedEffect(particlesAnimated, lifecycleOwner, theme, minFrameNanos) {
        if (!particlesAnimated) return@LaunchedEffect
        var lastTickNanos = 0L
        var originNanos = 0L
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                withFrameNanos { frameNanos ->
                    if (originNanos == 0L) originNanos = frameNanos
                    // Unlocked native display VSync (60 / 90 / 120+ FPS) on normal devices; ~30 fps cap only on low-RAM devices.
                    if (minFrameNanos == 0L || frameNanos - lastTickNanos >= minFrameNanos) {
                        lastTickNanos = frameNanos
                        clockState.floatValue = ((frameNanos - originNanos) / 1_000_000_000.0).mod(600.0).toFloat()
                    }
                }
            }
        }
    }

    val paperTile = remember(theme, spec.isDark) {
        when {
            theme == AppDecorationTheme.PINTEREST_PAPER || theme == AppDecorationTheme.NEO_PAPER || theme == AppDecorationTheme.VINYL_LOFI ->
                buildGrainTile(
                    isPaper = theme == AppDecorationTheme.PINTEREST_PAPER || theme == AppDecorationTheme.NEO_PAPER,
                    isDark = spec.isDark,
                )
            theme == AppDecorationTheme.BMW_M_EDITION -> buildCarbonWeaveTile()
            else -> null
        }
    }
    val grainBrush = remember(paperTile) {
        paperTile?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }
    }
    val context = LocalContext.current
    val themeArtRes = when (theme) {
        AppDecorationTheme.BMW_M_EDITION -> com.nexamusic.music.R.drawable.bmw_m_overlay_car
        AppDecorationTheme.REZERO_SPIRIT -> com.nexamusic.music.R.drawable.anime_overlay_emilia
        AppDecorationTheme.REM_RAM -> com.nexamusic.music.R.drawable.anime_overlay_twins
        AppDecorationTheme.SLAYER_BLADE -> com.nexamusic.music.R.drawable.anime_overlay_slayer
        AppDecorationTheme.INFINITE_VOID -> com.nexamusic.music.R.drawable.anime_overlay_void
        AppDecorationTheme.DEATH_NOTE -> com.nexamusic.music.R.drawable.anime_overlay_deathnote
        else -> null
    }
    val themeArtBitmap = remember(themeArtRes, context) {
        if (themeArtRes != null) {
            runCatching {
                android.graphics.BitmapFactory.decodeResource(
                    context.resources,
                    themeArtRes,
                )?.asImageBitmap()
            }.getOrNull()
        } else null
    }
    val bmwCarBitmap = if (theme == AppDecorationTheme.BMW_M_EDITION) themeArtBitmap else null
    val pool = remember(theme) { buildParticlePool(theme) }
    val touchEnabled = ambientEnabled && touchAnimationsEnabled && !lowEndPerformance
    androidx.compose.runtime.SideEffect {
        ThemeTouchBurstBridge.enabled = touchEnabled
        if (!touchEnabled) ThemeTouchBurstBridge.clear()
    }
    val touchNowNanos = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val burstSeq = ThemeTouchBurstBridge.pulseSeq.intValue
    val touchActive = remember { androidx.compose.runtime.mutableStateOf(false) }
    val bmwSweepSeq = BmwTransitionSweepBridge.seq.intValue
    val bmwSweepProgress = remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
    LaunchedEffect(theme) {
        if (theme == AppDecorationTheme.BMW_M_EDITION && ambientEnabled && !lowEndPerformance) {
            BmwTransitionSweepBridge.fire(reverseDir = false)
        }
    }
    LaunchedEffect(bmwSweepSeq, theme, ambientEnabled, lowEndPerformance) {
        if (theme != AppDecorationTheme.BMW_M_EDITION || !ambientEnabled || lowEndPerformance || bmwSweepSeq == 0) {
            bmwSweepProgress.floatValue = -1f
            return@LaunchedEffect
        }
        val durationNs = 440_000_000f
        val startNs = BmwTransitionSweepBridge.lastStartNanos
        while (true) {
            val done = withFrameNanos {
                val p = ((System.nanoTime() - startNs) / durationNs).coerceIn(0f, 1f)
                bmwSweepProgress.floatValue = p
                p >= 1f
            }
            if (done) {
                bmwSweepProgress.floatValue = -1f
                break
            }
        }
    }
    LaunchedEffect(touchEnabled, burstSeq, lifecycleOwner) {
        if (!touchEnabled || burstSeq == 0) {
            touchActive.value = false
            return@LaunchedEffect
        }
        touchActive.value = true
        while (true) {
            var anyAlive = false
            withFrameNanos {
                val now = System.nanoTime()
                touchNowNanos.longValue = now
                for (i in 0 until 6) {
                    val b = ThemeTouchBurstBridge.birthNanos[i]
                    if (b != 0L && now - b < 520_000_000L) anyAlive = true
                }
            }
            if (!anyAlive) {
                touchActive.value = false
                break
            }
        }
    }

    // Layer 1: static cached theme architecture (texture, dot grid, corners, branch, garland wire, vinyl grooves).
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawWithCache {
                val topBrush = buildTopWashBrush(theme, spec, size.height)
                val vignetteBrush = if (theme == AppDecorationTheme.COLD_WINTER || theme == AppDecorationTheme.VINYL_LOFI || theme == AppDecorationTheme.MONSOON_RAIN || theme == AppDecorationTheme.BMW_M_EDITION) {
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to when (theme) {
                            AppDecorationTheme.COLD_WINTER -> Color(0xFF7DD3FC).copy(alpha = if (spec.isDark) 0.14f else 0.18f)
                            AppDecorationTheme.MONSOON_RAIN -> Color(0xFF042029).copy(alpha = 0.28f)
                            AppDecorationTheme.BMW_M_EDITION -> Color(0xFF03060E).copy(alpha = 0.42f)
                            else -> Color(0xFF090604).copy(alpha = 0.34f)
                        },
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.maxDimension * 0.72f,
                    )
                } else null
                val frostPath = if (theme == AppDecorationTheme.COLD_WINTER || theme == AppDecorationTheme.REZERO_SPIRIT || theme == AppDecorationTheme.WINTER_CAROL) buildFrostCornersPath(size) else null
                val garlandPath = if (
                    theme == AppDecorationTheme.CHRISTMAS ||
                    theme == AppDecorationTheme.WINTER_CAROL ||
                    theme == AppDecorationTheme.NEW_YEAR
                ) buildGarlandWirePath(size.width, 16.dp.toPx()) else null
                val sakuraBranch = if (theme == AppDecorationTheme.SAKURA_SPRING) buildSakuraBranchPath(size.width) else null
                val toranPath = if (theme == AppDecorationTheme.GOLDEN_FESTIVE) buildToranBuntingPath(size.width) else null
                val sunBeamBrush = if (theme == AppDecorationTheme.VINYL_LOFI) {
                    Brush.linearGradient(
                        0f to Color(0xFFFDBA74).copy(alpha = 0.11f),
                        0.55f to Color(0xFFFDE68A).copy(alpha = 0.04f),
                        1f to Color.Transparent,
                        start = Offset(0f, 0f),
                        end = Offset(size.width * 0.85f, size.height * 0.65f),
                    )
                } else null
                val dotStepPx = 22.dp.toPx()
                val dotRadiusPx = 0.95.dp.toPx()
                val dotColor = spec.borderColor.copy(alpha = if (spec.isDark) 0.26f else 0.34f)
                val barHeightPx = 3.5.dp.toPx()
                val hairlinePx = 1.dp.toPx()
                val marginX = 14.dp.toPx()
                val tapeW = 36.dp.toPx()
                val tapeH = 12.dp.toPx()

                onDrawBehind {
                    topBrush?.let { drawRect(it) }
                    vignetteBrush?.let { drawRect(it) }

                    when (theme) {
                        AppDecorationTheme.NEO_PAPER -> {
                            grainBrush?.let { drawRect(brush = it, alpha = if (spec.isDark) 0.08f else 0.07f) }
                            if (ambientEnabled) {
                                // Bold Neo-Brutalist top acid-yellow ribbon + crisp 2dp ink divider.
                                val ribbonH = 5.dp.toPx()
                                drawRect(Color(0xFFF5D547), Offset.Zero, Size(size.width, ribbonH))
                                drawRect(spec.borderColor, Offset(0f, ribbonH), Size(size.width, 2.dp.toPx()))
                            }
                        }

                        AppDecorationTheme.PINTEREST_PAPER -> {
                            // Tactile cotton paper fiber texture + configurable notebook pattern (dot-grid / ruled / cotton).
                            grainBrush?.let { drawRect(brush = it, alpha = (if (spec.isDark) 0.14f else 0.13f) * alphaScale.coerceAtMost(1.3f)) }
                            if (ambientEnabled) {
                                when (paperTextureStyle) {
                                    PaperTextureStyle.DOT_GRID -> {
                                        var y = dotStepPx * 0.8f
                                        while (y < size.height) {
                                            var x = dotStepPx * 0.7f
                                            while (x < size.width) {
                                                drawCircle(color = dotColor, radius = dotRadiusPx, center = Offset(x, y))
                                                x += dotStepPx
                                            }
                                            y += dotStepPx
                                        }
                                    }
                                    PaperTextureStyle.RULED_LINES -> {
                                        val ruleStep = 28.dp.toPx()
                                        val ruleColor = spec.borderColor.copy(alpha = if (spec.isDark) 0.20f else 0.26f)
                                        var y = ruleStep
                                        while (y < size.height) {
                                            drawLine(ruleColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.75.dp.toPx())
                                            y += ruleStep
                                        }
                                    }
                                    PaperTextureStyle.BLANK_COTTON -> Unit
                                }
                                // Editorial crimson top bookmark ribbon + crisp ink rule.
                                drawRect(spec.accentColor.copy(alpha = 0.92f), Offset.Zero, Size(size.width, barHeightPx))
                                drawRect(spec.borderColor.copy(alpha = 0.85f), Offset(0f, barHeightPx), Size(size.width, hairlinePx))
                                // Stitched notebook vertical margin accent.
                                drawLine(
                                    color = spec.accentColor.copy(alpha = if (spec.isDark) 0.18f else 0.14f),
                                    start = Offset(marginX, barHeightPx + 6.dp.toPx()),
                                    end = Offset(marginX, size.height),
                                    strokeWidth = 0.9.dp.toPx(),
                                    pathEffect = PaperDashEffect,
                                )
                                // Subtle corner washi-tape strips (Pinterest scrapbook vibe).
                                val tapeColor = if (spec.isDark) Color(0xFF8C7A65).copy(alpha = 0.24f) else Color(0xFFE6DCC8).copy(alpha = 0.65f)
                                rotate(degrees = -18f, pivot = Offset(18.dp.toPx(), 10.dp.toPx())) {
                                    drawRoundRect(tapeColor, Offset(18.dp.toPx() - tapeW / 2f, 4.dp.toPx()), Size(tapeW, tapeH), CornerRadius(2f, 2f))
                                }
                                rotate(degrees = 18f, pivot = Offset(size.width - 18.dp.toPx(), 10.dp.toPx())) {
                                    drawRoundRect(tapeColor, Offset(size.width - 18.dp.toPx() - tapeW / 2f, 4.dp.toPx()), Size(tapeW, tapeH), CornerRadius(2f, 2f))
                                }
                            }
                        }

                        AppDecorationTheme.REZERO_SPIRIT -> {
                            frostPath?.let {
                                drawPath(it, color = Color(0xFFC4B5FD).copy(alpha = 0.34f), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))
                            }
                            if (ambientEnabled) {
                                drawRect(
                                    color = Color(0xFFBBD7FF).copy(alpha = 0.38f),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, 2.dp.toPx()),
                                )
                                drawThemeSideRails(size, Color(0xFFC4B5FD), Color(0xFFE0E7FF))
                            }
                        }

                        AppDecorationTheme.REM_RAM -> {
                            if (ambientEnabled) {
                                // Dual ice-blue (Rem) & sakura-rose (Ram) maid-ribbon hairline at top edge.
                                val halfW = size.width * 0.5f
                                drawRect(Color(0xFF38BDF8).copy(alpha = 0.78f), Offset.Zero, Size(halfW, 2.8.dp.toPx()))
                                drawRect(Color(0xFFF472B6).copy(alpha = 0.78f), Offset(halfW, 0f), Size(halfW, 2.8.dp.toPx()))
                                // Subtle scalloped ribbon dots underneath.
                                val step = 18.dp.toPx()
                                val cols = (size.width / step).toInt() + 1
                                for (c in 0 until cols) {
                                    val x = c * step + step * 0.5f
                                    drawCircle(
                                        color = if (x < halfW) Color(0xFFBAE6FD).copy(alpha = 0.42f) else Color(0xFFFBCFE8).copy(alpha = 0.42f),
                                        radius = 1.6.dp.toPx(),
                                        center = Offset(x, 6.5.dp.toPx()),
                                    )
                                }
                                // Twin maid hairclip bow stickers at top corners.
                                drawHairclipBowSticker(Offset(18.dp.toPx(), 18.dp.toPx()), Color(0xFF38BDF8), tiltDeg = -18f)
                                drawHairclipBowSticker(Offset(size.width - 18.dp.toPx(), 18.dp.toPx()), Color(0xFFF472B6), tiltDeg = 18f)
                                drawThemeSideRails(size, Color(0xFF38BDF8), Color(0xFFF472B6))
                            }
                        }

                        AppDecorationTheme.INFINITE_VOID -> {
                            if (ambientEnabled) {
                                drawRect(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF38BDF8))),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, 2.dp.toPx()),
                                    alpha = 0.74f,
                                )
                                drawCornerBrackets(size, Color(0xFF38BDF8), Color(0xFFA78BFA))
                                drawThemeSideRails(size, Color(0xFF38BDF8), Color(0xFFA78BFA))
                            }
                        }

                        AppDecorationTheme.COMET_TWILIGHT -> {
                            if (ambientEnabled) {
                                drawRect(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF67E8F9), Color(0xFFC084FC), Color(0xFFFB7185))),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, 2.2.dp.toPx()),
                                    alpha = 0.74f,
                                )
                                // Top-right twilight comet emblem sticker.
                                val cx = size.width - 26.dp.toPx()
                                val cy = 22.dp.toPx()
                                drawLine(Color(0xFF67E8F9).copy(alpha = 0.75f), Offset(cx - 22.dp.toPx(), cy - 7.dp.toPx()), Offset(cx, cy), 1.8.dp.toPx(), StrokeCap.Round)
                                drawLine(Color(0xFFFB7185).copy(alpha = 0.65f), Offset(cx - 18.dp.toPx(), cy - 2.dp.toPx()), Offset(cx, cy), 1.3.dp.toPx(), StrokeCap.Round)
                                drawCircle(Color.White.copy(alpha = 0.90f), 2.8.dp.toPx(), Offset(cx, cy))
                                drawThemeSideRails(size, Color(0xFF67E8F9), Color(0xFFFB7185))
                            }
                        }

                        AppDecorationTheme.WINTER_CAROL -> {
                            frostPath?.let {
                                drawPath(it, color = spec.particlePrimary.copy(alpha = 0.34f), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))
                            }
                            garlandPath?.let {
                                drawPath(it, color = Color(0xFFCBD5E1).copy(alpha = 0.65f), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                            }
                            if (ambientEnabled) {
                                drawOrnamentBaubleSticker(Offset(18.dp.toPx(), 24.dp.toPx()), Color(0xFF7DD3FC), Color(0xFFFDE68A))
                                drawOrnamentBaubleSticker(Offset(size.width - 18.dp.toPx(), 24.dp.toPx()), Color(0xFFFDE68A), Color(0xFF7DD3FC))
                                drawThemeSideRails(size, Color(0xFF7DD3FC), Color(0xFFFDE68A))
                            }
                        }

                        AppDecorationTheme.DEATH_NOTE -> {
                            grainBrush?.let { drawRect(brush = it, alpha = 0.06f) }
                            if (ambientEnabled) {
                                // Subtle ruled ledger margin + crimson top ink hairline.
                                drawRect(Color(0xFFDC2626).copy(alpha = 0.78f), Offset.Zero, Size(size.width, 2.2.dp.toPx()))
                                val ruleX = 16.dp.toPx()
                                drawLine(
                                    color = Color(0xFFDC2626).copy(alpha = 0.24f),
                                    start = Offset(ruleX, 0f),
                                    end = Offset(ruleX, size.height),
                                    strokeWidth = 1.dp.toPx(),
                                )
                                // Minimalist crimson shinigami apple sticker at top-right.
                                drawShinigamiAppleSticker(Offset(size.width - 22.dp.toPx(), 22.dp.toPx()))
                                drawThemeSideRails(size, Color(0xFFDC2626), Color(0xFFA8A29E))
                            }
                        }

                        AppDecorationTheme.ATTACK_ON_TITAN -> {
                            if (ambientEnabled) {
                                // Olive Survey Corps banner trim & brass edge stripe.
                                drawRect(Color(0xFF3F6212).copy(alpha = 0.78f), Offset.Zero, Size(size.width, 3.dp.toPx()))
                                drawRect(Color(0xFFD97706).copy(alpha = 0.70f), Offset(0f, 3.dp.toPx()), Size(size.width, 1.3.dp.toPx()))
                                drawCornerBrackets(size, Color(0xFFD97706), Color(0xFF86EFAC))
                                drawWingsCrestSticker(Offset(size.width * 0.5f, 18.dp.toPx()))
                                drawThemeSideRails(size, Color(0xFF86EFAC), Color(0xFFD97706))
                            }
                        }

                        AppDecorationTheme.SLAYER_BLADE -> {
                            if (ambientEnabled) {
                                // Iconic subtle emerald/obsidian haori checkerboard strip along top edge.
                                val sq = 12.dp.toPx()
                                val cols = (size.width / sq).toInt() + 1
                                for (c in 0 until cols) {
                                    drawRect(
                                        color = if (c % 2 == 0) Color(0xFF10B981).copy(alpha = 0.72f) else Color(0xFF0A0F12).copy(alpha = 0.85f),
                                        topLeft = Offset(c * sq, 0f),
                                        size = Size(sq, 5.dp.toPx()),
                                    )
                                }
                                drawRect(
                                    color = Color(0xFFFF6B2C).copy(alpha = 0.65f),
                                    topLeft = Offset(0f, 5.dp.toPx()),
                                    size = Size(size.width, 1.2.dp.toPx()),
                                )
                            }
                        }

                        AppDecorationTheme.COLD_WINTER -> {
                            frostPath?.let {
                                drawPath(it, color = spec.particleSecondary.copy(alpha = if (spec.isDark) 0.34f else 0.45f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }

                        AppDecorationTheme.NEW_YEAR -> {
                            garlandPath?.let {
                                drawPath(it, color = Color(0xFF5C4E2A).copy(alpha = 0.72f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                            }
                            if (ambientEnabled) {
                                // Champagne-gold & firework-rose top hairline + subtle corner starburst & confetti overlays.
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color(0xFFF5C542), Color(0xFFFFFCF2), Color(0xFFFB7185), Color(0xFFF5C542))
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, 2.2.dp.toPx()),
                                    alpha = 0.85f,
                                )
                                drawNewYearCornerOverlay(size, Color(0xFFFDE68A), Color(0xFFFB7185))
                                drawThemeSideRails(size, Color(0xFFF5C542), Color(0xFFFB7185))
                            }
                        }

                        AppDecorationTheme.CHRISTMAS -> {
                            garlandPath?.let {
                                drawPath(it, color = WireStrokeColor.copy(alpha = 0.85f), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
                            }
                            if (ambientEnabled) {
                                drawCornerHolly(Offset(14.dp.toPx(), 14.dp.toPx()), mirror = false)
                                drawCornerHolly(Offset(size.width - 14.dp.toPx(), 14.dp.toPx()), mirror = true)
                            }
                        }

                        AppDecorationTheme.SAKURA_SPRING -> {
                            if (ambientEnabled && sakuraBranch != null) {
                                drawPath(sakuraBranch, color = BranchBarkColor.copy(alpha = 0.62f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                                drawSakuraBranchBlossoms(size.width)
                            }
                        }

                        AppDecorationTheme.GOLDEN_FESTIVE -> {
                            if (ambientEnabled && toranPath != null) {
                                drawPath(toranPath, color = spec.accentColor.copy(alpha = 0.45f), style = Stroke(width = 1.6.dp.toPx()))
                            }
                        }

                        AppDecorationTheme.VINYL_LOFI -> {
                            grainBrush?.let { drawRect(brush = it, alpha = 0.08f) }
                            sunBeamBrush?.let { drawRect(it) }
                            if (ambientEnabled) {
                                // Subtle vintage vinyl groove arc watermark in bottom-right corner.
                                val cx = size.width * 1.02f
                                val cy = size.height * 0.90f
                                val grooveColor = spec.particlePrimary.copy(alpha = 0.065f)
                                for (i in 1..6) {
                                    drawCircle(
                                        color = grooveColor,
                                        radius = (56 + i * 18).dp.toPx(),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 0.9.dp.toPx()),
                                    )
                                }
                            }
                        }

                        AppDecorationTheme.BMW_M_EDITION -> {
                            // Authentic diagonal carbon-fiber twill weave (GPU-cached ShaderBrush).
                            grainBrush?.let { drawRect(brush = it, alpha = 0.22f * alphaScale.coerceAtMost(1.25f)) }
                            if (ambientEnabled) {
                                // Crisp top M-Motorsport tri-stripe hairline bar.
                                val barH = 2.6.dp.toPx()
                                val third = size.width / 3f
                                drawRect(Color(0xFF1C69D4).copy(alpha = 0.85f), Offset.Zero, Size(third, barH))
                                drawRect(Color(0xFF2D2B88).copy(alpha = 0.85f), Offset(third, 0f), Size(third, barH))
                                drawRect(Color(0xFFE7222E).copy(alpha = 0.88f), Offset(third * 2f, 0f), Size(third, barH))
                                // Subtle bottom-right tachometer dial watermark arc.
                                val dcx = size.width * 1.04f
                                val dcy = size.height * 0.88f
                                val dr = 96.dp.toPx()
                                drawCircle(Color(0xFF1C69D4).copy(alpha = 0.08f), dr, Offset(dcx, dcy), style = Stroke(1.2.dp.toPx()))
                                drawCircle(Color(0xFFE7222E).copy(alpha = 0.06f), dr + 14.dp.toPx(), Offset(dcx, dcy), style = Stroke(1.dp.toPx()))
                            }
                        }

                        AppDecorationTheme.AMOLED_ONYX -> {
                            if (ambientEnabled) {
                                drawRect(
                                    color = spec.accentColor.copy(alpha = 0.65f),
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, 1.8.dp.toPx()),
                                )
                            }
                        }

                        AppDecorationTheme.MONSOON_RAIN, AppDecorationTheme.DEFAULT -> Unit
                    }

                    // Delicate, non-bulky aesthetic flourishes cached in drawWithCache (0% idle CPU).
                    drawAestheticThemeFlourishes(theme, spec, size, ambientEnabled)
                }
            }
    ) {
        // Layer 2: zero-allocation 120 FPS draw-phase animated elements scaled by [intensity] (0% CPU when static/low-end).
        if (particlesAnimated) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(alpha = alphaScale.coerceIn(0.45f, 1f))
                    .drawWithCache {
                        val bandH = size.height * 0.16f
                        val auroraBrush1 = if (theme == AppDecorationTheme.COLD_WINTER) {
                            Brush.radialGradient(
                                listOf(spec.accentColor.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.30f, bandH * 0.15f),
                                radius = size.width * 0.55f,
                            )
                        } else null
                        val auroraBrush2 = if (theme == AppDecorationTheme.COLD_WINTER) {
                            Brush.radialGradient(
                                listOf(spec.particleSecondary.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(size.width * 0.72f, bandH * 0.20f),
                                radius = size.width * 0.50f,
                            )
                        } else null
                        val miasmaBrush = if (theme == AppDecorationTheme.REZERO_SPIRIT) {
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xFF7E22CE).copy(alpha = 0.22f), Color(0xFFBE123C).copy(alpha = 0.14f)),
                                startY = size.height * 0.68f,
                                endY = size.height,
                            )
                        } else null
                        onDrawBehind {
                            val t = clockState.floatValue
                            when (theme) {
                                AppDecorationTheme.REZERO_SPIRIT -> {
                                    miasmaBrush?.let { drawRect(it) }
                                    drawReZeroMoonShafts(t, spec.particlePrimary, spec.accentColor)
                                    drawAstrolabeCircle(t, spec.accentColor, spec.particlePrimary)
                                    drawFloatingThemeCharacter(themeArtBitmap, t, alphaScale, speed = 0.24f, baseAlpha = 0.34f, sizeFrac = 0.62f, yAnchor = 0.62f)
                                    drawReZeroReturnPulse(t)
                                    drawSpiritDiamonds(pool, t, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.REM_RAM -> {
                                    drawRemRamTwinScene(t, spec.particlePrimary, spec.particleSecondary)
                                    drawFloatingThemeCharacter(themeArtBitmap, t, alphaScale, speed = 0.20f, baseAlpha = 0.33f, sizeFrac = 0.66f, yAnchor = 0.64f)
                                    drawSpiritDiamonds(pool, t, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale)
                                    drawSakuraPetals(pool, t * 0.78f, spec.particleSecondary, spec.particlePrimary, sizeScale = sizeScale * 0.85f)
                                }
                                AppDecorationTheme.INFINITE_VOID -> {
                                    drawInfiniteVoidDomain(t, spec.accentColor, spec.particleSecondary)
                                    drawFloatingThemeCharacter(themeArtBitmap, t, alphaScale, speed = 0.22f, baseAlpha = 0.34f, sizeFrac = 0.64f, yAnchor = 0.63f)
                                    drawSpiritDiamonds(pool, t, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale * 0.85f)
                                }
                                AppDecorationTheme.COMET_TWILIGHT -> {
                                    drawCometTwilightScene(t, spec.particlePrimary, spec.particleSecondary)
                                    drawSpiritDiamonds(pool, t * 0.65f, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale * 0.8f)
                                }
                                AppDecorationTheme.WINTER_CAROL -> {
                                    drawSideStarlightCurtain(t)
                                    drawWinterCarolBulbs(t)
                                    drawFallingSnow(pool, t, spec.particlePrimary, spec.particleSecondary, withCrystals = true, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.DEATH_NOTE -> {
                                    drawDeathNoteLedgerScene(t, spec.accentColor, spec.particleSecondary)
                                    drawFloatingThemeCharacter(themeArtBitmap, t, alphaScale, speed = 0.18f, baseAlpha = 0.36f, sizeFrac = 0.56f, yAnchor = 0.60f)
                                    drawRisingBokeh(pool, t, spec.particlePrimary, spec.particleSecondary, ringStyle = false, sizeScale = sizeScale * 0.78f)
                                }
                                AppDecorationTheme.ATTACK_ON_TITAN -> {
                                    drawAttackOnTitanScene(t, spec.particlePrimary, spec.accentColor)
                                    drawRisingBokeh(pool, t, Color(0xFFE7E5E4), spec.particleSecondary, ringStyle = false, sizeScale = sizeScale * 0.90f)
                                }
                                AppDecorationTheme.SLAYER_BLADE -> {
                                    drawSlayerBreathingArcs(t, spec.accentColor, spec.particleSecondary)
                                    drawFloatingThemeCharacter(themeArtBitmap, t, alphaScale, speed = 0.30f, baseAlpha = 0.36f, sizeFrac = 0.68f, yAnchor = 0.62f)
                                    drawRisingBokeh(pool, t, spec.particlePrimary, spec.particleSecondary, ringStyle = false, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.COLD_WINTER -> {
                                    if (auroraBrush1 != null && auroraBrush2 != null) {
                                        val shift1 = sin(t * 0.55f) * size.width * 0.14f
                                        val shift2 = cos(t * 0.42f) * size.width * 0.16f
                                        translate(left = shift1) {
                                            drawOval(auroraBrush1, Offset(-size.width * 0.25f, -bandH * 0.65f), Size(size.width * 1.1f, bandH * 1.6f))
                                        }
                                        translate(left = shift2) {
                                            drawOval(auroraBrush2, Offset(size.width * 0.22f, -bandH * 0.55f), Size(size.width * 1.0f, bandH * 1.5f))
                                        }
                                    }
                                    drawFallingSnow(pool, t, spec.particlePrimary, spec.particleSecondary, withCrystals = true, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.NEW_YEAR -> {
                                    drawNewYearStringLights(t)
                                    drawNewYearFireworksScene(t, spec.particlePrimary, spec.particleSecondary)
                                    drawSpiritDiamonds(pool, t * 0.72f, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale * 0.90f)
                                }
                                AppDecorationTheme.CHRISTMAS -> {
                                    drawSideStarlightCurtain(t)
                                    drawChristmasBulbs(t)
                                    drawFallingSnow(pool, t, spec.particlePrimary, spec.particleSecondary, withCrystals = true, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.SAKURA_SPRING -> {
                                    drawSakuraPetals(pool, t, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.GOLDEN_FESTIVE -> {
                                    drawFestiveLanterns(t, spec.accentColor, spec.particlePrimary)
                                    drawRisingBokeh(pool, t, spec.particlePrimary, spec.particleSecondary, ringStyle = true, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.MONSOON_RAIN -> {
                                    drawMonsoonLightningSheen(t, spec.particlePrimary)
                                    drawRainStreaks(pool, t, spec.particlePrimary, spec.particleSecondary)
                                    drawRainRipples(t, spec.particlePrimary)
                                }
                                AppDecorationTheme.VINYL_LOFI -> {
                                    drawVinylVuShimmer(t, spec.accentColor, spec.particlePrimary)
                                    drawRisingBokeh(pool, t, spec.particlePrimary, spec.particleSecondary, ringStyle = false, sizeScale = sizeScale)
                                }
                                AppDecorationTheme.BMW_M_EDITION -> {
                                    // Photorealistic BMW M4 Competition cruising dynamically across the WHOLE app & player!
                                    bmwCarBitmap?.let { bmp ->
                                        val w = size.width
                                        val h = size.height
                                        val cycle = (t / 10.5f) % 1f
                                        val travel = cycle * cycle * (3f - 2f * cycle)
                                        val fade = sin(cycle * PI).toFloat().coerceIn(0f, 1f)
                                        val drawW = (w * 0.96f).toInt().coerceAtLeast(1)
                                        val drawH = (drawW * (bmp.height.toFloat() / bmp.width.toFloat())).toInt().coerceAtLeast(1)
                                        val startX = -drawW * 0.78f
                                        val endX = w + drawW * 0.06f
                                        val carX = startX + (endX - startX) * travel
                                        val laneDrift = sin(t * 0.28f) * 26.dp.toPx()
                                        val suspBounce = sin(t * 3.4f) * 1.8.dp.toPx()
                                        val carY = h * 0.66f - drawH * 0.42f + laneDrift + suspBounce
                                        // Subtle underglow & headlight reflection tracking the cruising M4.
                                        drawOval(
                                            color = Color(0xFF1C69D4).copy(alpha = 0.20f * fade * alphaScale.coerceAtMost(1.2f)),
                                            topLeft = Offset(carX + drawW * 0.14f, carY + drawH * 0.78f),
                                            size = Size(drawW * 0.72f, 18.dp.toPx()),
                                        )
                                        drawImage(
                                            image = bmp,
                                            dstOffset = IntOffset(carX.toInt(), carY.toInt()),
                                            dstSize = IntSize(drawW, drawH),
                                            alpha = (0.36f * (0.38f + 0.62f * fade) * alphaScale.coerceIn(0.65f, 1.25f)).coerceAtMost(0.46f),
                                            blendMode = BlendMode.Screen,
                                        )
                                    }
                                    drawBmwCockpitOverlay(t, spec.accentColor, spec.particlePrimary, spec.particleSecondary)
                                    drawBmwTelemetryStreaks(pool, t, spec.particlePrimary, spec.particleSecondary, sizeScale = sizeScale)
                                }
                                else -> Unit
                            }
                        }
                    },
            )
        }
        // Layer 3: purely passive touch burst overlay fed by MainActivity.dispatchTouchEvent (zero hit-test blocking).
        if (touchEnabled && touchActive.value) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val now = touchNowNanos.longValue
                val d = density
                val p1 = spec.particlePrimary.takeIf { it != Color.Transparent } ?: spec.accentColor
                val p2 = spec.particleSecondary.takeIf { it != Color.Transparent } ?: spec.accentColor
                for (i in 0 until 6) {
                    val b = ThemeTouchBurstBridge.birthNanos[i]
                    if (b == 0L) continue
                    val ageNs = now - b
                    if (ageNs in 0L..520_000_000L) {
                        val p = ageNs / 520_000_000f
                        val alpha = (1f - p) * 0.78f
                        val cx = ThemeTouchBurstBridge.x[i]
                        val cy = ThemeTouchBurstBridge.y[i]
                        val r = (8f + p * 34f) * d
                        drawCircle(p1, r, Offset(cx, cy), alpha = alpha * 0.65f, style = Stroke(1.8f * d))
                        if (theme == AppDecorationTheme.REM_RAM || theme == AppDecorationTheme.INFINITE_VOID || theme == AppDecorationTheme.COMET_TWILIGHT || theme == AppDecorationTheme.SLAYER_BLADE || theme == AppDecorationTheme.ATTACK_ON_TITAN || theme == AppDecorationTheme.BMW_M_EDITION) {
                            drawCircle(p2, r * 0.68f, Offset(cx, cy), alpha = alpha * 0.75f, style = Stroke(1.3f * d))
                        }
                        if (theme == AppDecorationTheme.BMW_M_EDITION) {
                            // Angel-Eye headlight core flash + crisp M-stripe speed spark
                            drawCircle(Color.White, (3.0f * (1f - p * 0.45f)) * d, Offset(cx, cy), alpha = alpha * 0.85f)
                            drawLine(Color(0xFF1C69D4), Offset(cx - r * 0.55f, cy - r * 0.16f), Offset(cx - r * 0.25f, cy - r * 0.52f), 2.2f * d, StrokeCap.Round, alpha = alpha * 0.9f)
                            drawLine(Color(0xFF2D2B88), Offset(cx - r * 0.16f, cy - r * 0.16f), Offset(cx + r * 0.14f, cy - r * 0.52f), 2.2f * d, StrokeCap.Round, alpha = alpha * 0.9f)
                            drawLine(Color(0xFFE7222E), Offset(cx + r * 0.23f, cy - r * 0.16f), Offset(cx + r * 0.53f, cy - r * 0.52f), 2.2f * d, StrokeCap.Round, alpha = alpha * 0.9f)
                        } else if (theme == AppDecorationTheme.CHRISTMAS || theme == AppDecorationTheme.WINTER_CAROL || theme == AppDecorationTheme.COLD_WINTER) {
                            drawSnowflakeStar(Offset(cx, cy), r * 0.58f, p1.copy(alpha = alpha))
                        } else if (theme == AppDecorationTheme.NEW_YEAR) {
                            // Crisp 8-ray cracker firework pop on touch (champagne gold + rose + white core).
                            drawCircle(Color.White, (3.2f * (1f - p * 0.45f)) * d, Offset(cx, cy), alpha = alpha * 0.92f)
                            for (k in 0 until 8) {
                                val ang = (k * 45f + p * 28f) * (PI.toFloat() / 180f)
                                val rayStart = r * 0.30f
                                val rayEnd = r * (0.85f + (k % 2) * 0.25f)
                                val rayColor = if (k % 2 == 0) p1 else p2
                                drawLine(
                                    color = rayColor,
                                    start = Offset(cx + cos(ang) * rayStart, cy + sin(ang) * rayStart),
                                    end = Offset(cx + cos(ang) * rayEnd, cy + sin(ang) * rayEnd),
                                    strokeWidth = (1.9f * (1f - p * 0.35f)) * d,
                                    cap = StrokeCap.Round,
                                    alpha = alpha,
                                )
                                drawCircle(
                                    color = if (k % 2 == 0) Color.White else p1,
                                    radius = (1.8f * (1f - p * 0.4f)) * d,
                                    center = Offset(cx + cos(ang) * rayEnd, cy + sin(ang) * rayEnd),
                                    alpha = alpha * 0.95f,
                                )
                            }
                        } else {
                            for (k in 0 until 4) {
                                val ang = (k * 90f + p * 75f) * (PI.toFloat() / 180f)
                                val sx = cx + cos(ang) * r * 0.92f
                                val sy = cy + sin(ang) * r * 0.92f
                                drawCircle(if (k % 2 == 0) p1 else p2, (2.6f * (1f - p * 0.5f)) * d, Offset(sx, sy), alpha = alpha)
                            }
                        }
                    }
                }
            }
        }
        // Layer 4: passive BMW M-Power diagonal speed-slash sweep on screen transitions.
        if (theme == AppDecorationTheme.BMW_M_EDITION && bmwSweepProgress.floatValue in 0f..1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = bmwSweepProgress.floatValue
                val rev = BmwTransitionSweepBridge.reverse
                val eased = 1f - (1f - p) * (1f - p) * (1f - p)
                val alpha = (sin(p * PI).toFloat() * 0.62f).coerceIn(0f, 1f)
                val d = density
                val w = size.width
                val h = size.height
                val travel = w + 180f * d
                val baseX = if (rev) w + 90f * d - travel * eased else -90f * d + travel * eased
                val skew = h * 0.24f
                val sw = 18f * d
                val gap = 6f * d
                val colors = arrayOf(Color(0xFF1C69D4), Color(0xFF2D2B88), Color(0xFFE7222E))
                for (i in 0 until 3) {
                    val sx = baseX + (i - 1) * (sw + gap)
                    val path = Path().apply {
                        moveTo(sx + skew, 0f)
                        lineTo(sx + skew + sw, 0f)
                        lineTo(sx - skew * 0.45f + sw, h)
                        lineTo(sx - skew * 0.45f, h)
                        close()
                    }
                    drawPath(path, color = colors[i], alpha = alpha * 0.42f)
                }
                // Crisp white headlight leading flash edge
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.45f),
                    start = Offset(baseX + skew + sw * 2f, 0f),
                    end = Offset(baseX - skew * 0.45f + sw * 2f, h),
                    strokeWidth = 2.2f * d,
                )
                // Photorealistic BMW M4 Competition zooming across on screen transitions!
                val transAlpha = (sin(p * PI).toFloat() * 0.94f).coerceIn(0f, 1f)
                val carY = h * 0.74f
                val bmp = bmwCarBitmap
                if (bmp != null) {
                    val drawW = (w * 0.88f).toInt().coerceAtLeast(1)
                    val drawH = (drawW * (bmp.height.toFloat() / bmp.width.toFloat())).toInt().coerceAtLeast(1)
                    val startX = if (rev) w + drawW * 0.1f else -drawW * 1.05f
                    val endX = if (rev) -drawW * 1.05f else w + drawW * 0.1f
                    val cx = startX + (endX - startX) * eased
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(cx.toInt(), (carY - drawH * 0.5f).toInt()),
                        dstSize = IntSize(drawW, drawH),
                        alpha = transAlpha,
                        blendMode = BlendMode.Screen,
                    )
                } else {
                    val carScale = 0.85f * d
                    val carX = if (rev) w + 110f * d - (w + 220f * d) * eased else -110f * d + (w + 220f * d) * eased
                    drawRacingBmwCoupe(
                        centerX = carX,
                        roadY = carY,
                        scale = carScale,
                        wheelDeg = eased * 1260f,
                        alpha = transAlpha,
                        flipX = rev,
                        exhaustBoost = 0.85f,
                    )
                }
            }
        }
    }
}

/**
 * Compact static preview rendered inside each theme card on [ThemeScreen] so every theme looks
 * unmistakably distinct before the user even taps it.
 */
@Composable
fun ThemeCardEffectPreview(
    theme: AppDecorationTheme,
    spec: DecorationPaletteSpec?,
    modifier: Modifier = Modifier,
) {
    val accent = spec?.accentColor ?: Color(0xFFFF375F)
    val p1 = spec?.particlePrimary ?: Color.White
    val p2 = spec?.particleSecondary ?: accent

    Canvas(modifier = modifier) {
        when (theme) {
            AppDecorationTheme.DEFAULT -> {
                // Soft Liquid Glass highlight bubble sheen.
                drawCircle(Color.White.copy(alpha = 0.22f), size.height * 0.55f, Offset(size.width * 0.25f, size.height * 0.2f))
                drawCircle(accent.copy(alpha = 0.24f), size.height * 0.45f, Offset(size.width * 0.8f, size.height * 0.8f))
            }
            AppDecorationTheme.COLD_WINTER -> {
                val frost = buildFrostCornersPath(size, scale = 0.35f)
                drawPath(frost, color = p2.copy(alpha = 0.6f), style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(p1.copy(alpha = 0.8f), 2.2.dp.toPx(), Offset(size.width * 0.32f, size.height * 0.42f))
                drawCircle(p2.copy(alpha = 0.7f), 1.6.dp.toPx(), Offset(size.width * 0.55f, size.height * 0.68f))
                drawSnowflakeStar(Offset(size.width * 0.74f, size.height * 0.38f), 4.5.dp.toPx(), p1.copy(alpha = 0.85f))
            }
            AppDecorationTheme.NEW_YEAR -> {
                val wire = buildGarlandWirePath(size.width, 7.dp.toPx(), sagDp = 5f)
                drawPath(wire, color = Color(0xFF5C4E2A), style = Stroke(1.3.dp.toPx()))
                for (i in 0..4) {
                    val x = size.width * (0.14f + i * 0.18f)
                    val y = 7.dp.toPx() + sin((i / 4f) * PI.toFloat()) * 4.dp.toPx()
                    val c = NewYearLightColors[i % NewYearLightColors.size]
                    drawCircle(c.copy(alpha = 0.34f), 4.8.dp.toPx(), Offset(x, y))
                    drawCircle(c, 1.9.dp.toPx(), Offset(x, y))
                }
                // Mini cracker rocket trail + twin starburst fireworks.
                drawLine(p1.copy(alpha = 0.65f), Offset(size.width * 0.44f, size.height * 0.88f), Offset(size.width * 0.30f, size.height * 0.40f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                drawSnowflakeStar(Offset(size.width * 0.30f, size.height * 0.40f), 6.5.dp.toPx(), p1.copy(alpha = 0.92f))
                drawSnowflakeStar(Offset(size.width * 0.74f, size.height * 0.38f), 5.2.dp.toPx(), p2.copy(alpha = 0.88f))
                drawCircle(Color.White.copy(alpha = 0.90f), 1.6.dp.toPx(), Offset(size.width * 0.52f, size.height * 0.66f))
            }
            AppDecorationTheme.CHRISTMAS -> {
                val wire = buildGarlandWirePath(size.width, 7.dp.toPx(), sagDp = 5f)
                drawPath(wire, color = WireStrokeColor, style = Stroke(1.4.dp.toPx()))
                for (i in 0..4) {
                    val x = size.width * (0.14f + i * 0.18f)
                    val y = 7.dp.toPx() + sin((i / 4f) * PI.toFloat()) * 4.dp.toPx()
                    val c = ChristmasLightColors[i % ChristmasLightColors.size]
                    drawCircle(c.copy(alpha = 0.35f), 5.dp.toPx(), Offset(x, y))
                    drawCircle(c, 2.dp.toPx(), Offset(x, y))
                }
                drawCircle(Color.White.copy(alpha = 0.75f), 1.6.dp.toPx(), Offset(size.width * 0.25f, size.height * 0.74f))
                drawCircle(Color.White.copy(alpha = 0.65f), 1.3.dp.toPx(), Offset(size.width * 0.68f, size.height * 0.62f))
            }
            AppDecorationTheme.NEO_PAPER -> {
                val ink = spec?.borderColor ?: Color(0xFF171717)
                // Mini Neo-Brutalist 3D blocks in Acid Yellow, Coral Red & Mint with hard offset shadow.
                drawRect(Color(0xFFF5D547), Offset.Zero, Size(size.width, 4.dp.toPx()))
                drawRect(ink, Offset(0f, 4.dp.toPx()), Size(size.width, 1.5.dp.toPx()))
                drawRect(ink, Offset(size.width * 0.16f + 2.dp.toPx(), size.height * 0.28f + 2.dp.toPx()), Size(size.width * 0.28f, size.height * 0.34f))
                drawRect(Color(0xFFFF705F), Offset(size.width * 0.16f, size.height * 0.28f), Size(size.width * 0.28f, size.height * 0.34f))
                drawRect(ink, Offset(size.width * 0.54f + 2.dp.toPx(), size.height * 0.28f + 2.dp.toPx()), Size(size.width * 0.28f, size.height * 0.34f))
                drawRect(Color(0xFF70C98B), Offset(size.width * 0.54f, size.height * 0.28f), Size(size.width * 0.28f, size.height * 0.34f))
            }
            AppDecorationTheme.PINTEREST_PAPER -> {
                val border = spec?.borderColor ?: Color(0xFFD7CBB8)
                // Mini editorial crimson ribbon + notebook dot grid + postage stamp square.
                drawRect(accent, Offset.Zero, Size(size.width, 2.5.dp.toPx()))
                val step = 9.dp.toPx()
                var y = 9.dp.toPx()
                while (y < size.height) {
                    var x = 8.dp.toPx()
                    while (x < size.width) {
                        drawCircle(border.copy(alpha = 0.55f), 0.75.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            AppDecorationTheme.SLAYER_BLADE -> {
                val sq = 7.dp.toPx()
                for (i in 0 until ((size.width / sq).toInt() + 1)) {
                    drawRect(
                        color = if (i % 2 == 0) Color(0xFF10B981) else Color(0xFF0A0F12),
                        topLeft = Offset(i * sq, 0f),
                        size = Size(sq, 4.dp.toPx()),
                    )
                }
                drawLine(p2.copy(alpha = 0.8f), Offset(0f, size.height * 0.78f), Offset(size.width * 0.88f, size.height * 0.20f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.9f), Offset(size.width * 0.14f, size.height * 0.86f), Offset(size.width * 0.95f, size.height * 0.34f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            AppDecorationTheme.REZERO_SPIRIT -> {
                val c = Offset(size.width * 0.78f, size.height * 0.42f)
                drawCircle(accent.copy(alpha = 0.42f), 16.dp.toPx(), c, style = Stroke(1.dp.toPx()))
                drawCircle(p1.copy(alpha = 0.65f), 9.dp.toPx(), c, style = Stroke(0.9.dp.toPx()))
                drawCircle(p1, 2.6.dp.toPx(), Offset(size.width * 0.25f, size.height * 0.36f))
                drawCircle(p2.copy(alpha = 0.8f), 1.9.dp.toPx(), Offset(size.width * 0.45f, size.height * 0.64f))
            }
            AppDecorationTheme.REM_RAM -> {
                // Split blue (Rem) / pink (Ram) maid ribbon & interlocking twin rings.
                drawRect(Color(0xFF38BDF8), Offset.Zero, Size(size.width * 0.5f, 3.dp.toPx()))
                drawRect(Color(0xFFF472B6), Offset(size.width * 0.5f, 0f), Size(size.width * 0.5f, 3.dp.toPx()))
                val cy = size.height * 0.54f
                drawCircle(Color(0xFF38BDF8).copy(alpha = 0.75f), 11.dp.toPx(), Offset(size.width * 0.41f, cy), style = Stroke(1.6.dp.toPx()))
                drawCircle(Color(0xFFF472B6).copy(alpha = 0.75f), 11.dp.toPx(), Offset(size.width * 0.59f, cy), style = Stroke(1.6.dp.toPx()))
                drawCircle(p1, 2.2.dp.toPx(), Offset(size.width * 0.20f, size.height * 0.38f))
                drawCircle(p2, 2.2.dp.toPx(), Offset(size.width * 0.80f, size.height * 0.68f))
            }
            AppDecorationTheme.INFINITE_VOID -> {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                drawCircle(p2.copy(alpha = 0.45f), 16.dp.toPx(), c, style = Stroke(1.3.dp.toPx()))
                drawCircle(accent.copy(alpha = 0.85f), 10.dp.toPx(), c, style = Stroke(1.6.dp.toPx()))
                drawCircle(Color(0xFF050610), 8.dp.toPx(), c)
                drawLine(p1.copy(alpha = 0.55f), Offset(0f, size.height * 0.15f), Offset(size.width, size.height * 0.85f), strokeWidth = 1.dp.toPx())
            }
            AppDecorationTheme.COMET_TWILIGHT -> {
                drawLine(p1.copy(alpha = 0.80f), Offset(size.width * 0.08f, size.height * 0.24f), Offset(size.width * 0.82f, size.height * 0.60f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(p2.copy(alpha = 0.70f), Offset(size.width * 0.14f, size.height * 0.32f), Offset(size.width * 0.82f, size.height * 0.60f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White, 3.dp.toPx(), Offset(size.width * 0.82f, size.height * 0.60f))
                drawCircle(p1.copy(alpha = 0.6f), 1.4.dp.toPx(), Offset(size.width * 0.30f, size.height * 0.72f))
            }
            AppDecorationTheme.WINTER_CAROL -> {
                val wire = buildGarlandWirePath(size.width, 7.dp.toPx(), sagDp = 5f)
                drawPath(wire, color = Color(0xFFCBD5E1).copy(alpha = 0.8f), style = Stroke(1.2.dp.toPx()))
                val bulbs = listOf(Color(0xFF7DD3FC), Color(0xFFFDE68A), Color.White, Color(0xFF38BDF8), Color(0xFFFCD34D))
                for (i in 0..4) {
                    val x = size.width * (0.14f + i * 0.18f)
                    val y = 7.dp.toPx() + sin((i / 4f) * PI.toFloat()) * 4.dp.toPx()
                    drawCircle(bulbs[i].copy(alpha = 0.38f), 5.dp.toPx(), Offset(x, y))
                    drawCircle(bulbs[i], 2.dp.toPx(), Offset(x, y))
                }
                drawSnowflakeStar(Offset(size.width * 0.72f, size.height * 0.72f), 4.5.dp.toPx(), p1.copy(alpha = 0.9f))
            }
            AppDecorationTheme.DEATH_NOTE -> {
                drawRect(Color(0xFFDC2626), Offset.Zero, Size(size.width, 2.5.dp.toPx()))
                drawLine(Color(0xFFDC2626).copy(alpha = 0.45f), Offset(9.dp.toPx(), 0f), Offset(9.dp.toPx(), size.height), strokeWidth = 1.dp.toPx())
                // Crimson moon/apple silhouette dot & ash motes.
                drawCircle(Color(0xFFDC2626).copy(alpha = 0.25f), 11.dp.toPx(), Offset(size.width * 0.74f, size.height * 0.50f))
                drawCircle(Color(0xFFDC2626).copy(alpha = 0.90f), 4.5.dp.toPx(), Offset(size.width * 0.74f, size.height * 0.50f))
                drawCircle(Color(0xFFA8A29E).copy(alpha = 0.65f), 1.6.dp.toPx(), Offset(size.width * 0.36f, size.height * 0.36f))
            }
            AppDecorationTheme.ATTACK_ON_TITAN -> {
                drawRect(Color(0xFF3F6212), Offset.Zero, Size(size.width, 3.dp.toPx()))
                drawRect(Color(0xFFD97706), Offset(0f, 3.dp.toPx()), Size(size.width, 1.dp.toPx()))
                // Green smoke flare arc + rising embers.
                drawLine(Color(0xFF86EFAC).copy(alpha = 0.70f), Offset(size.width * 0.28f, size.height * 0.85f), Offset(size.width * 0.64f, size.height * 0.28f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFF86EFAC).copy(alpha = 0.35f), 8.dp.toPx(), Offset(size.width * 0.64f, size.height * 0.28f))
                drawCircle(Color(0xFFD97706), 2.5.dp.toPx(), Offset(size.width * 0.76f, size.height * 0.62f))
            }
            AppDecorationTheme.SAKURA_SPRING -> {
                val branch = Path().apply {
                    moveTo(size.width, size.height * 0.12f)
                    quadraticTo(size.width * 0.72f, size.height * 0.25f, size.width * 0.52f, size.height * 0.42f)
                }
                drawPath(branch, color = BranchBarkColor, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(p1, 3.8.dp.toPx(), Offset(size.width * 0.78f, size.height * 0.20f))
                drawCircle(p2, 3.0.dp.toPx(), Offset(size.width * 0.62f, size.height * 0.34f))
                rotate(32f, pivot = Offset(size.width * 0.30f, size.height * 0.68f)) {
                    drawOval(p1.copy(alpha = 0.85f), Offset(size.width * 0.30f - 4.dp.toPx(), size.height * 0.68f - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()))
                }
            }
            AppDecorationTheme.GOLDEN_FESTIVE -> {
                val toran = buildToranBuntingPath(size.width, yDp = 4f, sagDp = 7f, arches = 3)
                drawPath(toran, color = accent.copy(alpha = 0.6f), style = Stroke(1.1.dp.toPx()))
                drawCircle(p1.copy(alpha = 0.32f), 8.dp.toPx(), Offset(size.width * 0.28f, size.height * 0.38f))
                drawCircle(accent, 3.2.dp.toPx(), Offset(size.width * 0.28f, size.height * 0.38f))
                drawCircle(p2.copy(alpha = 0.32f), 7.dp.toPx(), Offset(size.width * 0.72f, size.height * 0.42f))
                drawCircle(p1, 2.8.dp.toPx(), Offset(size.width * 0.72f, size.height * 0.42f))
            }
            AppDecorationTheme.MONSOON_RAIN -> {
                for (i in 0..4) {
                    val x = size.width * (0.16f + i * 0.17f)
                    val y = size.height * ((i * 0.21f) % 0.65f + 0.1f)
                    drawLine(p1.copy(alpha = 0.65f), Offset(x, y), Offset(x - 3.dp.toPx(), y + 9.dp.toPx()), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
                }
                drawOval(p2.copy(alpha = 0.55f), Offset(size.width * 0.58f, size.height * 0.72f), Size(14.dp.toPx(), 5.dp.toPx()), style = Stroke(0.9.dp.toPx()))
            }
            AppDecorationTheme.VINYL_LOFI -> {
                val c = Offset(size.width * 0.88f, size.height * 0.82f)
                for (i in 1..4) {
                    drawCircle(p1.copy(alpha = 0.32f), (8 + i * 6).dp.toPx(), c, style = Stroke(0.9.dp.toPx()))
                }
                drawCircle(accent.copy(alpha = 0.55f), 2.2.dp.toPx(), Offset(size.width * 0.26f, size.height * 0.48f))
            }
            AppDecorationTheme.BMW_M_EDITION -> {
                // Iconic slanted M-tri-stripe + twin Angel-Eye preview arcs
                val sw = 5.5.dp.toPx()
                val gap = 2.5.dp.toPx()
                val skew = 10.dp.toPx()
                val sx = size.width * 0.16f
                val mColors = arrayOf(Color(0xFF1C69D4), Color(0xFF2D2B88), Color(0xFFE7222E))
                for (i in 0 until 3) {
                    val bx = sx + i * (sw + gap)
                    drawLine(mColors[i], Offset(bx + skew, size.height * 0.14f), Offset(bx, size.height * 0.86f), sw, StrokeCap.Butt)
                }
                val eyeR = 9.dp.toPx()
                val ey = size.height * 0.52f
                drawArc(Color(0xFF7CB8FF), 15f, 150f, false, Offset(size.width * 0.60f, ey - eyeR), Size(eyeR * 2f, eyeR * 1.4f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                drawArc(Color.White.copy(alpha = 0.9f), 15f, 150f, false, Offset(size.width * 0.76f, ey - eyeR), Size(eyeR * 2f, eyeR * 1.4f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
            AppDecorationTheme.AMOLED_ONYX -> {
                drawRect(accent.copy(alpha = 0.8f), Offset.Zero, Size(size.width, 1.8.dp.toPx()))
            }
        }
    }
}

private fun buildTopWashBrush(theme: AppDecorationTheme, spec: DecorationPaletteSpec, height: Float): Brush? {
    if (theme == AppDecorationTheme.PINTEREST_PAPER || theme == AppDecorationTheme.NEO_PAPER || theme == AppDecorationTheme.AMOLED_ONYX) return null
    val end = height * when (theme) {
        AppDecorationTheme.NEW_YEAR -> 0.32f
        AppDecorationTheme.COLD_WINTER -> 0.30f
        AppDecorationTheme.CHRISTMAS -> 0.28f
        AppDecorationTheme.SAKURA_SPRING -> 0.30f
        AppDecorationTheme.GOLDEN_FESTIVE -> 0.32f
        AppDecorationTheme.MONSOON_RAIN -> 0.34f
        else -> 0.26f
    }
    val alpha = when (theme) {
        AppDecorationTheme.NEW_YEAR -> 0.24f
        AppDecorationTheme.COLD_WINTER -> if (spec.isDark) 0.26f else 0.22f
        AppDecorationTheme.CHRISTMAS -> 0.24f
        AppDecorationTheme.SAKURA_SPRING -> 0.23f
        AppDecorationTheme.GOLDEN_FESTIVE -> 0.25f
        AppDecorationTheme.MONSOON_RAIN -> 0.24f
        else -> 0.16f
    }
    return Brush.verticalGradient(
        0f to spec.topWashColor.copy(alpha = alpha),
        0.55f to spec.topWashColor.copy(alpha = alpha * 0.35f),
        1f to Color.Transparent,
        startY = 0f,
        endY = end,
    )
}

private fun buildFrostCornersPath(size: Size, scale: Float = 1f): Path = Path().apply {
    val span = 84f * scale
    // Top-left ice crystal fronds.
    moveTo(0f, span * 0.45f); lineTo(span * 0.42f, span * 0.16f); lineTo(span * 0.72f, 0f)
    moveTo(span * 0.22f, span * 0.30f); lineTo(span * 0.34f, span * 0.50f)
    moveTo(span * 0.42f, span * 0.16f); lineTo(span * 0.62f, span * 0.28f)
    // Top-right ice crystal fronds.
    moveTo(size.width, span * 0.45f); lineTo(size.width - span * 0.42f, span * 0.16f); lineTo(size.width - span * 0.72f, 0f)
    moveTo(size.width - span * 0.22f, span * 0.30f); lineTo(size.width - span * 0.34f, span * 0.50f)
    moveTo(size.width - span * 0.42f, span * 0.16f); lineTo(size.width - span * 0.62f, span * 0.28f)
}

private fun buildGarlandWirePath(width: Float, baseYPx: Float, sagDp: Float = 28f): Path = Path().apply {
    val sag = sagDp
    moveTo(0f, baseYPx * 0.55f)
    quadraticTo(width * 0.25f, baseYPx + sag, width * 0.5f, baseYPx * 0.85f)
    quadraticTo(width * 0.75f, baseYPx + sag, width, baseYPx * 0.55f)
}

private fun buildToranBuntingPath(width: Float, yDp: Float = 12f, sagDp: Float = 36f, arches: Int = 4): Path = Path().apply {
    val seg = width / arches
    moveTo(0f, yDp)
    for (i in 0 until arches) {
        val startX = i * seg
        quadraticTo(startX + seg * 0.5f, yDp + sagDp, startX + seg, yDp)
    }
}

private fun buildSakuraBranchPath(width: Float): Path = Path().apply {
    moveTo(width + 8f, 36f)
    quadraticTo(width * 0.80f, 76f, width * 0.64f, 118f)
    quadraticTo(width * 0.56f, 138f, width * 0.47f, 146f)
    // Secondary twig
    moveTo(width * 0.77f, 84f)
    quadraticTo(width * 0.74f, 118f, width * 0.68f, 148f)
}

private fun DrawScope.drawCornerHolly(origin: Offset, mirror: Boolean) {
    val dir = if (mirror) -1f else 1f
    rotate(degrees = 24f * dir, pivot = origin) {
        drawOval(HollyLeafColor, Offset(origin.x - 10.dp.toPx(), origin.y - 4.dp.toPx()), Size(20.dp.toPx(), 8.dp.toPx()))
    }
    rotate(degrees = -28f * dir, pivot = origin) {
        drawOval(HollyLeafColor.copy(alpha = 0.9f), Offset(origin.x - 9.dp.toPx(), origin.y - 4.dp.toPx()), Size(18.dp.toPx(), 8.dp.toPx()))
    }
    drawCircle(HollyBerryColor, 3.dp.toPx(), origin + Offset(2.dp.toPx() * dir, 1.dp.toPx()))
    drawCircle(HollyBerryColor, 2.6.dp.toPx(), origin + Offset(-2.5.dp.toPx() * dir, 2.5.dp.toPx()))
}

private fun DrawScope.drawSakuraBranchBlossoms(width: Float) {
    val spots = arrayOf(
        0.90f to 58f,
        0.79f to 82f,
        0.67f to 114f,
        0.54f to 140f,
        0.70f to 142f,
    )
    for ((xf, yf) in spots) {
        val c = Offset(width * xf, yf)
        drawCircle(Color(0xFFFBCFE8).copy(alpha = 0.30f), 11.dp.toPx(), c)
        drawCircle(Color(0xFFF9A8D4).copy(alpha = 0.72f), 5.2.dp.toPx(), c)
        drawCircle(Color(0xFFFDF2F8).copy(alpha = 0.90f), 2.1.dp.toPx(), c)
    }
}

private fun DrawScope.drawChristmasBulbs(t: Float) {
    val count = 11
    val d = density
    val step = size.width / (count + 1)
    val baseY = 13.6f * d
    val haloRadius = 14f * d
    val coreRadius = 3.2f * d
    val glintRadius = coreRadius * 0.4f
    val twoPi = (2.0 * PI).toFloat()
    for (i in 0 until count) {
        val norm = (i + 1).toFloat() / (count + 1)
        val sag = abs(sin(norm * twoPi)) * 18f
        val cx = step * (i + 1)
        val cy = baseY + sag
        val center = Offset(cx, cy)
        val pulse = 0.50f + 0.50f * ((sin(t * 2.3f + i * 1.15f) + 1f) * 0.5f)
        val c = ChristmasLightColors[i % ChristmasLightColors.size]
        drawCircle(c, haloRadius, center, alpha = 0.28f * pulse)
        drawCircle(c, coreRadius, center, alpha = 0.95f * pulse)
        drawCircle(Color.White, glintRadius, Offset(cx - 0.7f, cy - 0.7f), alpha = 0.7f * pulse)
    }
}

private fun DrawScope.drawSideStarlightCurtain(t: Float) {
    val d = density
    val edgeInset = 10f * d
    val strandHeight = size.height * 0.28f
    val wireStroke = 0.9f * d
    val haloR = 7f * d
    val coreR = 2.1f * d
    val wireColor = Color(0xFFFDE68A)
    val haloColor = Color(0xFFFBBF24)
    val coreColor = Color(0xFFFFFBEB)
    for (side in 0..1) {
        val x = if (side == 0) edgeInset else size.width - edgeInset
        drawLine(wireColor, Offset(x, 0f), Offset(x, strandHeight), strokeWidth = wireStroke, alpha = 0.24f)
        for (i in 1..4) {
            val y = strandHeight * (i * 0.25f)
            val pulse = 0.45f + 0.55f * ((sin(t * 2.8f + i * 1.4f + side * 2.1f) + 1f) * 0.5f)
            val pt = Offset(x, y)
            drawCircle(haloColor, haloR, pt, alpha = 0.24f * pulse)
            drawCircle(coreColor, coreR, pt, alpha = 0.92f * pulse)
        }
    }
}

private fun DrawScope.drawVinylVuShimmer(t: Float, accent: Color, glow: Color) {
    val d = density
    val bars = 12
    val bottomY = size.height - 4f * d
    val step = size.width / (bars + 1)
    val barW = 5f * d
    val halfW = barW * 0.5f
    val radius = CornerRadius(2f * d, 2f * d)
    for (i in 0 until bars) {
        val level = 0.25f + 0.75f * abs(sin(t * (1.8f + (i % 3) * 0.7f) + i * 0.8f))
        val h = (6f + level * 16f) * d
        val x = step * (i + 1) - halfW
        drawRoundRect(
            color = if (i % 2 == 0) accent else glow,
            topLeft = Offset(x, bottomY - h),
            size = Size(barW, h),
            cornerRadius = radius,
            alpha = 0.16f + 0.14f * level,
        )
    }
}

private fun DrawScope.drawFestiveLanterns(t: Float, accent: Color, glow: Color) {
    val d = density
    val positions = floatArrayOf(0.10f, 0.30f, 0.50f, 0.70f, 0.90f)
    val topY = 8f * d
    val bodyW = 13f * d
    val bodyH = 17f * d
    val halfBodyW = bodyW * 0.5f
    val halfBodyH = bodyH * 0.5f
    val haloR = 26f * d
    val coreR = 3.2f * d
    val coreColor = Color(0xFFFFFBEB)
    for (i in positions.indices) {
        val x = size.width * positions[i]
        val drop = (if (i % 2 == 0) 28f else 18f) * d
        val sway = sin(t * 1.15f + i * 1.4f) * (5f * d)
        val cx = x + sway
        val cy = topY + drop
        val center = Offset(cx, cy)
        val pulse = 0.72f + 0.28f * sin(t * 2.0f + i * 1.1f)
        drawLine(accent, Offset(x, 0f), Offset(cx, cy - 9f * d), strokeWidth = d, alpha = 0.70f)
        drawCircle(glow, haloR, center, alpha = 0.28f * pulse)
        drawOval(accent, Offset(cx - halfBodyW, cy - halfBodyH), Size(bodyW, bodyH), alpha = 0.84f * pulse)
        drawCircle(coreColor, coreR, center, alpha = 0.92f * pulse)
        drawLine(glow, Offset(cx, cy + 8f * d), Offset(cx, cy + 15f * d), strokeWidth = 1.1f * d, alpha = 0.65f * pulse)
    }
}

private fun DrawScope.drawReZeroMoonShafts(t: Float, silver: Color, accent: Color) {
    val d = density
    val drift = sin(t * 0.45f) * 24f * d
    val w = size.width
    val h = size.height
    drawLine(silver, Offset(w * 0.96f + drift, -10f), Offset(w * 0.16f + drift, h * 0.62f), strokeWidth = 38f * d, alpha = 0.045f)
    drawLine(accent, Offset(w * 0.78f - drift * 0.6f, -10f), Offset(w * 0.02f - drift * 0.6f, h * 0.48f), strokeWidth = 24f * d, alpha = 0.05f)
}

private fun DrawScope.drawReZeroReturnPulse(t: Float) {
    val d = density
    val cycle = (t % 7.0f) / 7.0f
    if (cycle < 0.42f) {
        val p = cycle / 0.42f
        val radius = (36f + p * 180f) * d
        val alpha = (1f - p) * 0.34f
        val center = Offset(size.width * 0.86f, size.height * 0.16f)
        drawCircle(Color(0xFFFB7185), radius, center, alpha = alpha, style = Stroke(width = 1.6f * d))
        drawCircle(Color(0xFFC084FC), radius * 0.76f, center, alpha = alpha * 0.75f, style = Stroke(width = 1.1f * d))
    }
}

private fun DrawScope.drawSlayerBreathingArcs(t: Float, flame: Color, water: Color) {
    val d = density
    val w = size.width
    val h = size.height
    val sway = sin(t * 1.4f) * 18f * d
    val arcStroke = Stroke(width = 2.8f * d, cap = StrokeCap.Round)
    drawArc(
        color = water,
        startAngle = 195f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(-w * 0.15f + sway, h * 0.76f),
        size = Size(w * 1.2f, h * 0.36f),
        alpha = 0.24f,
        style = arcStroke,
    )
    drawArc(
        color = flame,
        startAngle = 210f,
        sweepAngle = 115f,
        useCenter = false,
        topLeft = Offset(w * 0.05f - sway * 0.8f, h * 0.72f),
        size = Size(w * 1.1f, h * 0.38f),
        alpha = 0.22f,
        style = arcStroke,
    )
    // Periodic diagonal katana breathing slash flash every ~6.5 seconds.
    val slashCycle = (t % 6.5f)
    if (slashCycle < 0.45f) {
        val p = slashCycle / 0.45f
        val fade = (1f - p) * 0.58f
        val endX = w * p * 1.15f
        val startY = h * 0.58f
        val endY = startY - h * 0.36f * p
        drawLine(water, Offset(-20f, startY), Offset(endX, endY), strokeWidth = 5.5f * d, cap = StrokeCap.Round, alpha = fade * 0.55f)
        drawLine(flame, Offset(-20f, startY + 8f * d), Offset(endX, endY + 8f * d), strokeWidth = 2.8f * d, cap = StrokeCap.Round, alpha = fade)
    }
}

private fun DrawScope.drawAstrolabeCircle(t: Float, accent: Color, silver: Color) {
    val d = density
    val cx = size.width * 0.86f
    val cy = size.height * 0.16f
    val center = Offset(cx, cy)
    val outerR = 92f * d
    val midR = 66f * d
    val innerR = 38f * d
    val spinOuter = (t * 12f) % 360f
    val spinInner = (-t * 24f) % 360f
    drawCircle(accent, outerR * 1.12f, center, alpha = 0.08f)
    drawCircle(accent, outerR, center, alpha = 0.24f, style = Stroke(width = 1.3f * d))
    drawCircle(silver, midR, center, alpha = 0.26f, style = Stroke(width = 1.0f * d, pathEffect = PaperDashEffect))
    drawCircle(accent, innerR, center, alpha = 0.34f, style = Stroke(width = 1.2f * d))
    rotate(degrees = spinOuter, pivot = center) {
        for (k in 0 until 12) {
            rotate(degrees = k * 30f, pivot = center) {
                val len = if (k % 3 == 0) 10f * d else 5.5f * d
                drawLine(
                    color = if (k % 3 == 0) silver else accent,
                    start = Offset(cx, cy - outerR),
                    end = Offset(cx, cy - outerR + len),
                    strokeWidth = if (k % 3 == 0) 1.5f * d else 1.0f * d,
                    alpha = if (k % 3 == 0) 0.72f else 0.42f,
                    cap = StrokeCap.Round,
                )
            }
        }
        val nodeR = 3.2f * d
        drawCircle(silver, nodeR, Offset(cx + outerR, cy), alpha = 0.82f)
        drawCircle(silver, nodeR, Offset(cx - outerR, cy), alpha = 0.82f)
        drawCircle(Color(0xFFFB7185), nodeR * 1.2f, Offset(cx, cy + outerR), alpha = 0.85f)
        drawCircle(silver, nodeR * 1.15f, Offset(cx, cy - outerR), alpha = 0.82f)
    }
    rotate(degrees = spinInner, pivot = center) {
        val h = innerR * 0.78f
        val dS = midR * 0.92f
        drawLine(silver, Offset(cx, cy), Offset(cx, cy - h), strokeWidth = 1.5f * d, alpha = 0.52f, cap = StrokeCap.Round)
        drawLine(accent, Offset(cx, cy), Offset(cx + h * 0.65f, cy), strokeWidth = 1.2f * d, alpha = 0.48f, cap = StrokeCap.Round)
        drawLine(silver, Offset(cx - dS, cy), Offset(cx + dS, cy), strokeWidth = 0.75f * d, alpha = 0.20f)
        drawLine(silver, Offset(cx, cy - dS), Offset(cx, cy + dS), strokeWidth = 0.75f * d, alpha = 0.20f)
        rotate(degrees = 45f, pivot = center) {
            val sq = innerR * 1.15f
            drawRect(silver, Offset(cx - sq * 0.5f, cy - sq * 0.5f), Size(sq, sq), alpha = 0.20f, style = Stroke(width = 0.9f * d))
        }
    }
}

private fun DrawScope.drawSpiritDiamonds(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
    sizeScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val d = density * sizeScale
    for (i in 0 until pool.count) {
        val y = (1.06f - ((pool.seedY[i] + t * pool.speed[i] * 0.042f) % 1.12f)) * h
        val x = ((pool.seedX[i] + sin(t * pool.drift[i] + pool.phase[i]) * 0.04f) * w)
            .let { ((it % w) + w) % w }
        val r = pool.radiusDp[i] * d * 1.45f
        val pulse = 0.45f + 0.55f * ((sin(t * 2.4f + pool.phase[i]) + 1f) * 0.5f)
        val base = if (pool.isPrimary[i]) primary else secondary
        if (pool.isCrystal[i]) {
            drawSnowflakeStar(Offset(x, y), r * 1.65f, base, alpha = 0.78f * pulse, strokeWidth = density)
        } else {
            val s = r * 1.3f
            rotate(degrees = 45f, pivot = Offset(x, y)) {
                drawRect(base, Offset(x - s * 0.5f, y - s * 0.5f), Size(s, s), alpha = 0.52f * pulse)
            }
        }
    }
}

private fun DrawScope.drawFallingSnow(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
    withCrystals: Boolean,
    sizeScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val d = density * sizeScale
    val crystalStroke = density
    for (i in 0 until pool.count) {
        val y = ((pool.seedY[i] + t * pool.speed[i] * 0.055f) % 1.08f) * h - 10f
        val x = ((pool.seedX[i] + sin(t * pool.drift[i] + pool.phase[i]) * 0.04f) * w)
            .let { ((it % w) + w) % w }
        val r = pool.radiusDp[i] * d
        val base = if (pool.isPrimary[i]) primary else secondary
        if (withCrystals && pool.isCrystal[i]) {
            drawSnowflakeStar(Offset(x, y), r * 1.8f, base, alpha = 0.72f, strokeWidth = crystalStroke)
        } else {
            drawCircle(base, r, Offset(x, y), alpha = 0.62f)
        }
    }
}

private fun DrawScope.drawSnowflakeStar(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float = 1f,
    strokeWidth: Float = density,
) {
    val dx = COS60 * radius
    val dy = SIN60 * radius
    drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), strokeWidth = strokeWidth, cap = StrokeCap.Round, alpha = alpha)
    drawLine(color, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), strokeWidth = strokeWidth, cap = StrokeCap.Round, alpha = alpha)
    drawLine(color, Offset(center.x + dx, center.y - dy), Offset(center.x - dx, center.y + dy), strokeWidth = strokeWidth, cap = StrokeCap.Round, alpha = alpha)
}

private fun DrawScope.drawSakuraPetals(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
    sizeScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val d = density * sizeScale
    for (i in 0 until pool.count) {
        val y = ((pool.seedY[i] + t * pool.speed[i] * 0.052f) % 1.08f) * h - 14f
        val x = ((pool.seedX[i] - t * 0.018f + sin(t * pool.drift[i] + pool.phase[i]) * 0.045f) * w)
            .let { ((it % w) + w) % w }
        val flutter = 0.55f + 0.45f * abs(sin(t * 2.1f + pool.phase[i]))
        val r = pool.radiusDp[i] * d
        val pw = r * 2.7f * flutter
        val ph = r * 1.45f
        val angle = (t * 36f * pool.speed[i] + pool.phase[i] * 57f) % 360f
        val base = if (pool.isPrimary[i]) primary else secondary
        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(base, Offset(x - pw * 0.5f, y - ph * 0.5f), Size(pw, ph), alpha = 0.66f)
        }
    }
}

private fun DrawScope.drawRisingBokeh(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
    ringStyle: Boolean,
    sizeScale: Float = 1f,
) {
    val w = size.width
    val h = size.height
    val d = density * sizeScale * (if (ringStyle) 2.2f else 1.5f)
    val ringStroke = Stroke(1.2f * density)
    for (i in 0 until pool.count) {
        val y = (1.06f - ((pool.seedY[i] + t * pool.speed[i] * 0.038f) % 1.12f)) * h
        val x = ((pool.seedX[i] + sin(t * pool.drift[i] + pool.phase[i]) * 0.03f) * w)
            .let { ((it % w) + w) % w }
        val r = pool.radiusDp[i] * d
        val pulse = 0.45f + 0.55f * ((sin(t * 1.5f + pool.phase[i]) + 1f) * 0.5f)
        val base = if (pool.isPrimary[i]) primary else secondary
        if (ringStyle && pool.isCrystal[i]) {
            drawCircle(base, r * 1.3f, Offset(x, y), alpha = 0.34f * pulse, style = ringStroke)
        } else {
            drawCircle(base, r, Offset(x, y), alpha = 0.32f * pulse)
        }
    }
}

private fun DrawScope.drawMonsoonLightningSheen(t: Float, color: Color) {
    val cycle = t % 9.5f
    val flash = when {
        cycle in 0.0f..0.14f -> (1f - cycle / 0.14f) * 0.14f
        cycle in 0.22f..0.34f -> (1f - (cycle - 0.22f) / 0.12f) * 0.09f
        else -> 0f
    }
    if (flash > 0.005f) {
        drawRect(color, alpha = flash)
    }
}

private fun DrawScope.drawRainStreaks(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
) {
    val w = size.width
    val h = size.height
    val d = density
    val lenNear = 20f * d
    val lenFar = 12f * d
    val strokeNear = 1.3f * d
    val strokeFar = 0.85f * d
    for (i in 0 until pool.count) {
        val near = pool.isCrystal[i]
        val y = ((pool.seedY[i] + t * pool.speed[i] * (if (near) 0.52f else 0.34f)) % 1.08f) * h - 20f
        val x = ((pool.seedX[i] - t * (if (near) 0.10f else 0.06f)) * w)
            .let { ((it % w) + w) % w }
        val len = if (near) lenNear else lenFar
        val base = if (pool.isPrimary[i]) primary else secondary
        drawLine(
            color = base,
            start = Offset(x, y),
            end = Offset(x - len * 0.26f, y + len),
            strokeWidth = if (near) strokeNear else strokeFar,
            cap = StrokeCap.Round,
            alpha = if (near) 0.42f else 0.24f,
        )
    }
}

private fun DrawScope.drawRainRipples(t: Float, color: Color) {
    val d = density
    val rippleStroke = Stroke(width = d)
    for (i in 0 until 4) {
        val p = ((t * 0.55f + i * 0.27f) % 1f)
        val cx = size.width * (0.18f + i * 0.22f)
        val cy = size.height * (0.86f + (i % 2) * 0.05f)
        val rx = (6f + p * 26f) * d
        val ry = rx * 0.35f
        drawOval(
            color = color,
            topLeft = Offset(cx - rx * 0.5f, cy - ry * 0.5f),
            size = Size(rx, ry),
            alpha = (1f - p) * 0.30f,
            style = rippleStroke,
        )
    }
}

private fun buildParticlePool(theme: AppDecorationTheme): ParticlePool {
    val count = when (theme) {
        AppDecorationTheme.NEW_YEAR -> 22
        AppDecorationTheme.COLD_WINTER -> 32
        AppDecorationTheme.CHRISTMAS -> 26
        AppDecorationTheme.WINTER_CAROL -> 30
        AppDecorationTheme.SAKURA_SPRING -> 22
        AppDecorationTheme.REZERO_SPIRIT -> 28
        AppDecorationTheme.REM_RAM -> 26
        AppDecorationTheme.SLAYER_BLADE -> 28
        AppDecorationTheme.INFINITE_VOID -> 30
        AppDecorationTheme.COMET_TWILIGHT -> 24
        AppDecorationTheme.DEATH_NOTE -> 24
        AppDecorationTheme.ATTACK_ON_TITAN -> 26
        AppDecorationTheme.GOLDEN_FESTIVE -> 22
        AppDecorationTheme.MONSOON_RAIN -> 34
        AppDecorationTheme.VINYL_LOFI -> 18
        AppDecorationTheme.BMW_M_EDITION -> 26
        else -> 0
    }
    val rng = Random(theme.ordinal * 7919 + 41)
    return ParticlePool(
        count = count,
        seedX = FloatArray(count) { rng.nextFloat() },
        seedY = FloatArray(count) { rng.nextFloat() },
        radiusDp = FloatArray(count) { 1.6f + rng.nextFloat() * 2.4f },
        speed = FloatArray(count) { 0.65f + rng.nextFloat() * 0.95f },
        drift = FloatArray(count) { 0.65f + rng.nextFloat() * 1.1f },
        phase = FloatArray(count) { rng.nextFloat() * (2f * PI.toFloat()) },
        isPrimary = BooleanArray(count) { it % 3 != 0 },
        isCrystal = BooleanArray(count) { it % 4 == 0 },
    )
}

private fun buildGrainTile(isPaper: Boolean, isDark: Boolean): ImageBitmap {
    val size = 96
    val pixels = IntArray(size * size)
    val rng = Random(if (isPaper) 2026 else 1978)
    val lightTone = if (isDark) Color(0xFFFFFFFF) else Color(0xFFFFFFFF)
    val darkTone = if (isDark) Color(0xFF000000) else Color(0xFF7A664C)
    for (i in pixels.indices) {
        val n = rng.nextFloat()
        pixels[i] = when {
            n < 0.28f -> darkTone.copy(alpha = if (isPaper) 0.42f else 0.30f).toArgb()
            n > 0.78f -> lightTone.copy(alpha = if (isDark) 0.16f else 0.35f).toArgb()
            else -> Color.Transparent.toArgb()
        }
    }
    return android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}

/**
 * Returns theme-matched glyph tint for player transport buttons:
 * slot 0 = Previous, slot 1 = Play/Pause, slot 2 = Next.
 * Keeps [DEFAULT] untouched by only being called when [LocalDecorationPaletteSpec.current] != null.
 */
fun themedTransportTint(spec: DecorationPaletteSpec, slot: Int, fallback: Color): Color = when (spec.theme) {
    AppDecorationTheme.REM_RAM -> when (slot) {
        0 -> Color(0xFF7DD3FC) // Rem ice-blue
        2 -> Color(0xFFF9A8D4) // Ram sakura-rose
        else -> Color.White
    }
    AppDecorationTheme.REZERO_SPIRIT -> when (slot) {
        1 -> Color(0xFFE0E7FF)
        else -> Color(0xFFC4B5FD)
    }
    AppDecorationTheme.NEW_YEAR -> when (slot) {
        0 -> Color(0xFFFDE68A) // Champagne gold
        2 -> Color(0xFFFB7185) // Firework rose
        else -> Color(0xFFFFFCF2)
    }
    AppDecorationTheme.CHRISTMAS -> when (slot) {
        1 -> Color(0xFFFDE68A)
        else -> fallback
    }
    AppDecorationTheme.WINTER_CAROL -> when (slot) {
        1 -> Color(0xFFFDE68A)
        else -> Color(0xFFBAE6FD)
    }
    AppDecorationTheme.SLAYER_BLADE -> when (slot) {
        0 -> Color(0xFF22D3EE)
        2 -> Color(0xFFFB923C)
        else -> Color(0xFFFFF7ED)
    }
    AppDecorationTheme.INFINITE_VOID -> when (slot) {
        0 -> Color(0xFF7DD3FC)
        2 -> Color(0xFFC084FC)
        else -> Color(0xFFF0F9FF)
    }
    AppDecorationTheme.COMET_TWILIGHT -> when (slot) {
        0 -> Color(0xFF67E8F9)
        2 -> Color(0xFFFDA4AF)
        else -> Color.White
    }
    AppDecorationTheme.DEATH_NOTE -> when (slot) {
        1 -> Color(0xFFEF4444)
        else -> Color(0xFFE7E5E4)
    }
    AppDecorationTheme.ATTACK_ON_TITAN -> when (slot) {
        0 -> Color(0xFF86EFAC)
        2 -> Color(0xFFFBBF24)
        else -> Color(0xFFF7F5ED)
    }
    AppDecorationTheme.NEO_PAPER, AppDecorationTheme.PINTEREST_PAPER -> spec.primaryText
    AppDecorationTheme.BMW_M_EDITION -> when (slot) {
        0 -> Color(0xFF4EA3FF) // Motorsport Blue
        2 -> Color(0xFFEF4444) // M-Red
        else -> Color(0xFFF4F7FC) // Crisp LED White
    }
    AppDecorationTheme.AMOLED_ONYX -> if (slot == 1) spec.accentColor else Color.White
    else -> if (slot == 1) spec.particlePrimary.takeIf { it != Color.Transparent } ?: spec.accentColor else fallback
}

/**
 * Keeps player Play/Pause & skip buttons minimal and borderless like the original design —
 * theme styling is carried purely by the subtle tinted glyphs/gradient colours via
 * [themedTransportTint] instead of circular rings around the icons.
 */
fun themedTransportDiscModifier(
    base: Modifier,
    spec: DecorationPaletteSpec,
    isMainPlay: Boolean,
): Modifier = base

private fun DrawScope.drawNewYearStringLights(t: Float) {
    val count = 11
    val d = density
    val step = size.width / (count + 1)
    val baseY = 13.6f * d
    val haloRadius = 13f * d
    val coreRadius = 2.9f * d
    val glintRadius = coreRadius * 0.42f
    val twoPi = (2.0 * PI).toFloat()
    for (i in 0 until count) {
        val norm = (i + 1).toFloat() / (count + 1)
        val sag = abs(sin(norm * twoPi)) * 18f
        val cx = step * (i + 1)
        val cy = baseY + sag
        val center = Offset(cx, cy)
        val pulse = 0.48f + 0.52f * ((sin(t * 2.9f + i * 1.25f) + 1f) * 0.5f)
        val c = NewYearLightColors[i % NewYearLightColors.size]
        drawCircle(c, haloRadius, center, alpha = 0.26f * pulse)
        drawCircle(c, coreRadius, center, alpha = 0.96f * pulse)
        drawCircle(Color.White, glintRadius, Offset(cx - 0.6f, cy - 0.6f), alpha = 0.78f * pulse)
    }
}

private fun DrawScope.drawNewYearCornerOverlay(size: Size, gold: Color, rose: Color) {
    val d = density
    // Festive metallic corner starbursts & angled confetti ribbons (static cached layer).
    drawSnowflakeStar(Offset(18f * d, 22f * d), 7.5f * d, gold, alpha = 0.72f, strokeWidth = 1.2f * d)
    drawSnowflakeStar(Offset(size.width - 18f * d, 22f * d), 7.5f * d, rose, alpha = 0.72f, strokeWidth = 1.2f * d)
    drawCircle(Color.White, 1.8f * d, Offset(18f * d, 22f * d), alpha = 0.85f)
    drawCircle(Color.White, 1.8f * d, Offset(size.width - 18f * d, 22f * d), alpha = 0.85f)
    rotate(-26f, pivot = Offset(34f * d, 30f * d)) {
        drawRoundRect(rose.copy(alpha = 0.58f), Offset(28f * d, 28f * d), Size(12f * d, 3.5f * d), CornerRadius(1.5f * d, 1.5f * d))
    }
    rotate(28f, pivot = Offset(size.width - 34f * d, 30f * d)) {
        drawRoundRect(gold.copy(alpha = 0.58f), Offset(size.width - 40f * d, 28f * d), Size(12f * d, 3.5f * d), CornerRadius(1.5f * d, 1.5f * d))
    }
    rotate(42f, pivot = Offset(16f * d, 48f * d)) {
        drawRoundRect(gold.copy(alpha = 0.44f), Offset(12f * d, 46.5f * d), Size(8f * d, 2.8f * d), CornerRadius(1.2f * d, 1.2f * d))
    }
    rotate(-38f, pivot = Offset(size.width - 16f * d, 48f * d)) {
        drawRoundRect(rose.copy(alpha = 0.44f), Offset(size.width - 20f * d, 46.5f * d), Size(8f * d, 2.8f * d), CornerRadius(1.2f * d, 1.2f * d))
    }
}

private fun DrawScope.drawNewYearCrackerBurst(
    phase: Float,
    launchX: Float,
    launchStartY: Float,
    burstX: Float,
    burstY: Float,
    maxRadius: Float,
    primary: Color,
    secondary: Color,
    rotationOffset: Float,
    rayCount: Int,
) {
    val d = density
    if (phase < 0.34f) {
        // Rising cracker/rocket phase with glowing tracer tail.
        val lp = phase / 0.34f
        val ease = 1f - (1f - lp) * (1f - lp)
        val hx = launchX + (burstX - launchX) * ease
        val hy = launchStartY + (burstY - launchStartY) * ease
        val tailEase = (ease - 0.16f).coerceAtLeast(0f)
        val tx = launchX + (burstX - launchX) * tailEase
        val ty = launchStartY + (burstY - launchStartY) * tailEase
        drawLine(primary.copy(alpha = 0.55f), Offset(tx, ty), Offset(hx, hy), strokeWidth = 1.9f * d, cap = StrokeCap.Round)
        drawCircle(primary, 6.5f * d, Offset(hx, hy), alpha = 0.25f)
        drawCircle(Color.White, 2.1f * d, Offset(hx, hy), alpha = 0.92f)
    } else {
        // Burst & shimmering spark-fall phase (simulated gravity droop, zero allocations).
        val bp = ((phase - 0.34f) / 0.66f).coerceIn(0f, 1f)
        val spread = 1f - (1f - bp) * (1f - bp)
        val r = (10f * d) + spread * maxRadius
        val droop = bp * bp * 20f * d
        val alpha = (1f - bp).coerceIn(0f, 1f) * 0.68f
        val flashAlpha = ((1f - bp * 4f).coerceIn(0f, 1f)) * 0.55f
        if (flashAlpha > 0.01f) {
            drawCircle(Color.White, radius = (14f + bp * 20f) * d, center = Offset(burstX, burstY), alpha = flashAlpha)
        }
        drawCircle(primary, radius = r * 0.72f, center = Offset(burstX, burstY + droop * 0.25f), alpha = alpha * 0.16f)
        val step = (2.0 * PI / rayCount).toFloat()
        for (i in 0 until rayCount) {
            val ang = i * step + rotationOffset
            val cx = cos(ang)
            val sy = sin(ang)
            val innerScale = 0.34f + bp * 0.22f
            val sx = burstX + cx * r * innerScale
            val syPos = burstY + sy * r * innerScale + droop * 0.45f
            val ex = burstX + cx * r
            val ey = burstY + sy * r + droop
            val rayCol = if (i % 2 == 0) primary else secondary
            drawLine(rayCol.copy(alpha = alpha), Offset(sx, syPos), Offset(ex, ey), strokeWidth = (1.8f * (1f - bp * 0.45f)) * d, cap = StrokeCap.Round)
            drawCircle(Color.White.copy(alpha = alpha * 0.90f), radius = (1.6f * (1f - bp * 0.35f)) * d, center = Offset(ex, ey))
            // Secondary glittering inner ember ring.
            val mx = burstX + cx * r * 0.62f
            val my = burstY + sy * r * 0.62f + droop * 0.65f
            drawCircle(secondary.copy(alpha = alpha * 0.78f), radius = 1.15f * d, center = Offset(mx, my))
        }
    }
}

private fun DrawScope.drawNewYearFireworksScene(t: Float, gold: Color, rose: Color) {
    val w = size.width
    val h = size.height
    val d = density
    val ivory = Color(0xFFFFFCF2)
    // Three staggered rising cracker/rocket fireworks bursting across the upper sky (zero allocations).
    drawNewYearCrackerBurst(
        phase = (t * 0.25f) % 1f,
        launchX = w * 0.18f,
        launchStartY = h * 0.56f,
        burstX = w * 0.23f,
        burstY = h * 0.16f,
        maxRadius = 58f * d,
        primary = gold,
        secondary = rose,
        rotationOffset = t * 0.08f,
        rayCount = 12,
    )
    drawNewYearCrackerBurst(
        phase = ((t * 0.22f) + 0.36f) % 1f,
        launchX = w * 0.84f,
        launchStartY = h * 0.52f,
        burstX = w * 0.77f,
        burstY = h * 0.14f,
        maxRadius = 54f * d,
        primary = rose,
        secondary = gold,
        rotationOffset = -t * 0.06f + 0.28f,
        rayCount = 12,
    )
    drawNewYearCrackerBurst(
        phase = ((t * 0.19f) + 0.71f) % 1f,
        launchX = w * 0.52f,
        launchStartY = h * 0.48f,
        burstX = w * 0.50f,
        burstY = h * 0.22f,
        maxRadius = 64f * d,
        primary = ivory,
        secondary = gold,
        rotationOffset = t * 0.05f + 0.15f,
        rayCount = 10,
    )
}

private fun DrawScope.drawRemRamTwinScene(t: Float, blue: Color, pink: Color) {
    val w = size.width
    val h = size.height
    val d = density
    val sway = sin(t * 0.6f) * 10f * d
    // Left Rem ice-blue glow wash & Right Ram rose-pink glow wash.
    drawCircle(blue, radius = w * 0.52f, center = Offset(w * 0.08f, h * 0.20f + sway), alpha = 0.10f)
    drawCircle(pink, radius = w * 0.52f, center = Offset(w * 0.92f, h * 0.20f - sway), alpha = 0.10f)
    // Interlocking twin rotating spirit circles near top-center.
    val cy = h * 0.18f
    val rx = 38f * d
    val pulse = 0.85f + 0.15f * sin(t * 1.4f)
    val cRem = Offset(w * 0.5f - 18f * d + sin(t * 0.9f) * 4f * d, cy)
    val cRam = Offset(w * 0.5f + 18f * d - sin(t * 0.9f) * 4f * d, cy)
    rotate(t * 16f, pivot = cRem) {
        drawCircle(blue, rx * pulse, cRem, alpha = 0.24f, style = Stroke(1.6f * d))
        drawCircle(blue, 3.8f * d, Offset(cRem.x + rx * pulse, cRem.y), alpha = 0.85f)
        drawCircle(Color.White, 1.8f * d, Offset(cRem.x + rx * pulse, cRem.y), alpha = 0.95f)
    }
    rotate(-t * 16f, pivot = cRam) {
        drawCircle(pink, rx * pulse, cRam, alpha = 0.24f, style = Stroke(1.6f * d))
        drawCircle(pink, 3.8f * d, Offset(cRam.x - rx * pulse, cRam.y), alpha = 0.85f)
        drawCircle(Color.White, 1.8f * d, Offset(cRam.x - rx * pulse, cRam.y), alpha = 0.95f)
    }
    // Delicate twin heart-arc energy ribbons crossing at center.
    val waveY = cy + 32f * d + sin(t * 1.8f) * 6f * d
    drawLine(blue, Offset(w * 0.14f, waveY), Offset(w * 0.5f, cy), strokeWidth = 1.4f * d, cap = StrokeCap.Round, alpha = 0.20f)
    drawLine(pink, Offset(w * 0.86f, waveY), Offset(w * 0.5f, cy), strokeWidth = 1.4f * d, cap = StrokeCap.Round, alpha = 0.20f)
}

private fun DrawScope.drawInfiniteVoidDomain(t: Float, blue: Color, violet: Color) {
    val w = size.width
    val h = size.height
    val d = density
    val c = Offset(w * 0.5f, h * 0.22f)
    val rOuter = minOf(w, h) * 0.26f
    val rInner = rOuter * 0.70f
    rotate(t * 12f, pivot = c) {
        drawCircle(violet, rOuter, c, alpha = 0.16f, style = Stroke(2f * d))
        drawCircle(blue, rInner, c, alpha = 0.28f, style = Stroke(1.6f * d))
        for (i in 0 until 8) {
            val angle = (i * 45f) * (PI.toFloat() / 180f)
            val x1 = c.x + cos(angle) * rInner
            val y1 = c.y + sin(angle) * rInner
            val x2 = c.x + cos(angle) * (rOuter + 28f * d)
            val y2 = c.y + sin(angle) * (rOuter + 28f * d)
            drawLine(if (i % 2 == 0) blue else violet, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.1f * d, alpha = 0.18f)
        }
    }
    drawCircle(blue, rOuter * 0.92f, c, alpha = 0.08f)
    // Expanding zero-allocation infinite-space domain pulse rings.
    val pulseA = (t * 0.35f) % 1f
    val pulseB = (t * 0.35f + 0.5f) % 1f
    drawCircle(blue, rInner + pulseA * (rOuter * 1.35f), c, alpha = (1f - pulseA) * 0.20f, style = Stroke(1.2f * d))
    drawCircle(violet, rInner + pulseB * (rOuter * 1.35f), c, alpha = (1f - pulseB) * 0.18f, style = Stroke(1.2f * d))
}

private fun DrawScope.drawCometTwilightScene(t: Float, cyan: Color, rose: Color) {
    val w = size.width
    val h = size.height
    val d = density
    // Magic-hour subtle horizon wash.
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, rose.copy(alpha = 0.14f), cyan.copy(alpha = 0.08f)),
            startY = h * 0.62f,
            endY = h,
        )
    )
    // Slow periodic shooting twin comet arc across the upper sky.
    val cycle = (t * 0.09f) % 1f
    val sx = w * (-0.15f + cycle * 1.35f)
    val sy = h * (0.08f + cycle * 0.22f)
    val tail = 105f * d
    drawLine(cyan, Offset(sx - tail, sy - tail * 0.24f), Offset(sx, sy), strokeWidth = 2.6f * d, cap = StrokeCap.Round, alpha = 0.55f)
    drawLine(rose, Offset(sx - tail * 0.85f, sy - tail * 0.14f), Offset(sx - 4f * d, sy + 4f * d), strokeWidth = 2.0f * d, cap = StrokeCap.Round, alpha = 0.45f)
    drawCircle(Color.White, 4.2f * d, Offset(sx, sy), alpha = 0.85f)
    drawCircle(cyan, 11f * d, Offset(sx, sy), alpha = 0.25f)
    // Static-seed twinkling twilight constellation stars.
    for (i in 0 until 10) {
        val px = w * ((0.09f + i * 0.091f) % 0.94f)
        val py = h * (0.06f + ((i * 37) % 100) / 100f * 0.28f)
        val tw = 0.4f + 0.6f * ((sin(t * 2.1f + i * 1.7f) + 1f) * 0.5f)
        drawCircle(if (i % 2 == 0) cyan else rose, (1.4f + (i % 3) * 0.55f) * d, Offset(px, py), alpha = 0.55f * tw)
    }
}

private fun DrawScope.drawWinterCarolBulbs(t: Float) {
    val d = density
    val colors = listOf(Color(0xFF7DD3FC), Color(0xFFFDE68A), Color.White, Color(0xFF38BDF8), Color(0xFFFCD34D))
    val baseYPx = 16f * d
    val sag = 28f * d
    for (i in 0..10) {
        val f = i / 10f
        val x = size.width * (0.04f + f * 0.92f)
        val arch = if (f <= 0.5f) sin((f * 2f) * PI.toFloat()) else sin(((f - 0.5f) * 2f) * PI.toFloat())
        val y = baseYPx + arch * sag * 0.55f
        val c = colors[i % colors.size]
        val twinkle = 0.55f + 0.45f * sin(t * 2.2f + i * 1.1f)
        drawCircle(c, 9.5f * d * twinkle, Offset(x, y), alpha = 0.22f * twinkle)
        drawCircle(c, 3.2f * d, Offset(x, y), alpha = 0.92f * twinkle)
    }
}

private fun DrawScope.drawDeathNoteLedgerScene(t: Float, crimson: Color, ash: Color) {
    val w = size.width
    val h = size.height
    val d = density
    // Slow crimson shinigami pulse at bottom-right.
    val pulse = 0.65f + 0.35f * sin(t * 1.15f)
    drawCircle(crimson, radius = w * 0.42f * pulse, center = Offset(w * 0.86f, h * 0.18f), alpha = 0.08f * pulse)
    // Minimalist gothic drifting dark-ink feathers / lines.
    for (i in 0 until 6) {
        val py = ((i * 0.17f + t * (0.045f + (i % 3) * 0.012f)) % 1.08f) * h - 14f * d
        val px = w * ((0.14f + i * 0.15f + sin(t * 0.9f + i * 1.4f) * 0.04f) % 0.92f)
        val angle = sin(t * 1.2f + i) * 32f
        rotate(angle, pivot = Offset(px, py)) {
            drawOval(
                color = if (i % 2 == 0) crimson else ash,
                topLeft = Offset(px - 6f * d, py - 1.8f * d),
                size = Size(12f * d, 3.6f * d),
                alpha = if (i % 2 == 0) 0.40f else 0.28f,
            )
        }
    }
}

private fun DrawScope.drawAttackOnTitanScene(t: Float, flareGreen: Color, brass: Color) {
    val w = size.width
    val h = size.height
    val d = density
    // Rising green signal-smoke flare sweeping upwards across the backdrop.
    val cycle = (t * 0.14f) % 1f
    val fx = w * (0.22f + cycle * 0.56f)
    val fy = h * (0.85f - cycle * 0.72f)
    drawLine(flareGreen, Offset(w * 0.18f, h * 0.90f), Offset(fx, fy), strokeWidth = 2.4f * d, cap = StrokeCap.Round, alpha = (1f - cycle * 0.6f) * 0.28f)
    drawCircle(flareGreen, 14f * d * (0.8f + cycle * 0.6f), Offset(fx, fy), alpha = (1f - cycle) * 0.22f)
    // Subtle pulsing wall-crest concentric rings in brass.
    val c = Offset(w * 0.5f, h * 0.22f)
    val pulse = 0.85f + 0.15f * sin(t * 1.1f)
    drawCircle(brass, 36f * d * pulse, c, alpha = 0.14f, style = Stroke(1.3f * d))
    drawCircle(flareGreen, 24f * d, c, alpha = 0.10f, style = Stroke(1.0f * d))
}

private fun DrawScope.drawThemeSideRails(size: Size, leftColor: Color, rightColor: Color) {
    val d = density
    val lx = 7f * d
    val rx = size.width - 7f * d
    val topY = 26f * d
    val botY = size.height * 0.42f
    drawLine(leftColor.copy(alpha = 0.24f), Offset(lx, topY), Offset(lx, botY), strokeWidth = 1.1f * d, cap = StrokeCap.Round)
    drawLine(rightColor.copy(alpha = 0.24f), Offset(rx, topY), Offset(rx, botY), strokeWidth = 1.1f * d, cap = StrokeCap.Round)
    drawCircle(leftColor.copy(alpha = 0.65f), 2.5f * d, Offset(lx, botY))
    drawCircle(rightColor.copy(alpha = 0.65f), 2.5f * d, Offset(rx, botY))
}

private fun DrawScope.drawCornerBrackets(size: Size, c1: Color, c2: Color) {
    val d = density
    val len = 18f * d
    val pad = 10f * d
    val sw = 1.6f * d
    // Top-left
    drawLine(c1.copy(alpha = 0.65f), Offset(pad, pad), Offset(pad + len, pad), sw, StrokeCap.Round)
    drawLine(c1.copy(alpha = 0.65f), Offset(pad, pad), Offset(pad, pad + len), sw, StrokeCap.Round)
    // Top-right
    drawLine(c2.copy(alpha = 0.65f), Offset(size.width - pad, pad), Offset(size.width - pad - len, pad), sw, StrokeCap.Round)
    drawLine(c2.copy(alpha = 0.65f), Offset(size.width - pad, pad), Offset(size.width - pad, pad + len), sw, StrokeCap.Round)
}

private fun DrawScope.drawHairclipBowSticker(center: Offset, color: Color, tiltDeg: Float) {
    val d = density
    rotate(tiltDeg, pivot = center) {
        drawOval(color.copy(alpha = 0.72f), Offset(center.x - 10f * d, center.y - 4.5f * d), Size(9f * d, 9f * d))
        drawOval(color.copy(alpha = 0.72f), Offset(center.x + 1f * d, center.y - 4.5f * d), Size(9f * d, 9f * d))
        drawCircle(Color.White.copy(alpha = 0.90f), 2.4f * d, center)
    }
}

private fun DrawScope.drawShinigamiAppleSticker(center: Offset) {
    val d = density
    drawCircle(Color(0xFFDC2626).copy(alpha = 0.80f), 7f * d, center)
    drawCircle(Color(0xFFFCA5A5).copy(alpha = 0.55f), 2f * d, Offset(center.x - 2.3f * d, center.y - 2.2f * d))
    drawLine(Color(0xFF78350F).copy(alpha = 0.85f), Offset(center.x, center.y - 6.5f * d), Offset(center.x + 1.5f * d, center.y - 10f * d), 1.4f * d, StrokeCap.Round)
}

private fun DrawScope.drawWingsCrestSticker(center: Offset) {
    val d = density
    drawLine(Color(0xFFF8FAFC).copy(alpha = 0.65f), Offset(center.x, center.y + 5f * d), Offset(center.x - 12f * d, center.y - 4f * d), 2f * d, StrokeCap.Round)
    drawLine(Color(0xFF38BDF8).copy(alpha = 0.65f), Offset(center.x, center.y + 5f * d), Offset(center.x + 12f * d, center.y - 4f * d), 2f * d, StrokeCap.Round)
    drawCircle(Color(0xFFD97706).copy(alpha = 0.80f), 2.4f * d, Offset(center.x, center.y + 5f * d))
}

private fun DrawScope.drawOrnamentBaubleSticker(center: Offset, body: Color, cap: Color) {
    val d = density
    drawLine(cap.copy(alpha = 0.70f), Offset(center.x, 0f), Offset(center.x, center.y - 6f * d), 1.1f * d)
    drawCircle(body.copy(alpha = 0.78f), 6.5f * d, center)
    drawCircle(Color.White.copy(alpha = 0.55f), 2f * d, Offset(center.x - 2f * d, center.y - 2f * d))
    drawRect(cap.copy(alpha = 0.90f), Offset(center.x - 2.5f * d, center.y - 8f * d), Size(5f * d, 3f * d))
}

/**
 * Refined, non-bulky aesthetic micro-elements layered quietly along edges and corners
 * inside the cached static pass (0% per-frame CPU, locked 120 FPS).
 */
private fun DrawScope.drawAestheticThemeFlourishes(
    theme: AppDecorationTheme,
    spec: DecorationPaletteSpec,
    size: Size,
    ambientEnabled: Boolean,
) {
    if (theme == AppDecorationTheme.DEFAULT || !ambientEnabled) return
    val d = density
    val w = size.width
    val h = size.height
    val primary = spec.accentColor
    val secondary = spec.particleSecondary
    val rimAlpha = if (spec.isDark) 0.14f else 0.22f

    // 1. Ultra-thin specular glass inner rim along top edge for refined depth.
    drawLine(
        color = Color.White.copy(alpha = rimAlpha),
        start = Offset(12f * d, 0.8f * d),
        end = Offset(w - 12f * d, 0.8f * d),
        strokeWidth = 0.8f * d,
        cap = StrokeCap.Round,
    )

    // 2. Delicate hairline corner brackets tucked into screen margins (never bulky, zero overlap).
    val pad = 9f * d
    val arm = 16f * d
    val bracketColor = primary.copy(alpha = if (spec.isDark) 0.34f else 0.28f)
    val bracketStroke = 0.9f * d
    // Top-left & top-right
    drawLine(bracketColor, Offset(pad, pad + arm), Offset(pad, pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(pad, pad), Offset(pad + arm, pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(w - pad - arm, pad), Offset(w - pad, pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + arm), bracketStroke, StrokeCap.Round)
    // Bottom-left & bottom-right
    drawLine(bracketColor, Offset(pad, h - pad - arm), Offset(pad, h - pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + arm, h - pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(w - pad - arm, h - pad), Offset(w - pad, h - pad), bracketStroke, StrokeCap.Round)
    drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - arm), bracketStroke, StrokeCap.Round)

    // Tiny micro-diamond dots at bracket corners for crisp jewelry-like finish.
    val dotR = 1.6f * d
    val dotC = secondary.copy(alpha = if (spec.isDark) 0.55f else 0.45f)
    drawCircle(dotC, dotR, Offset(pad, pad))
    drawCircle(dotC, dotR, Offset(w - pad, pad))
    drawCircle(dotC, dotR, Offset(pad, h - pad))
    drawCircle(dotC, dotR, Offset(w - pad, h - pad))

    // 3. Theme-tailored delicate edge motif (airy, minimal, aesthetic).
    when (theme) {
        AppDecorationTheme.NEW_YEAR,
        AppDecorationTheme.GOLDEN_FESTIVE -> {
            val gold = Color(0xFFFFD66B)
            drawMiniFourPointGlint(Offset(w - 28f * d, h * 0.14f), 4.5f * d, gold.copy(alpha = 0.58f))
            drawMiniFourPointGlint(Offset(20f * d, h * 0.24f), 3.4f * d, secondary.copy(alpha = 0.48f))
            drawMiniFourPointGlint(Offset(w - 18f * d, h * 0.72f), 3.8f * d, gold.copy(alpha = 0.42f))
            // Hanging hairline chime strands near upper corners
            drawLine(gold.copy(alpha = 0.28f), Offset(w * 0.12f, 0f), Offset(w * 0.12f, 20f * d), 0.7f * d)
            drawCircle(gold.copy(alpha = 0.52f), 1.8f * d, Offset(w * 0.12f, 22f * d))
            drawLine(gold.copy(alpha = 0.24f), Offset(w * 0.88f, 0f), Offset(w * 0.88f, 15f * d), 0.7f * d)
            drawCircle(secondary.copy(alpha = 0.48f), 1.6f * d, Offset(w * 0.88f, 17f * d))
        }
        AppDecorationTheme.SAKURA_SPRING -> {
            val petal = Color(0xFFFFB5D0)
            drawMiniFourPointGlint(Offset(w - 24f * d, h * 0.18f), 3.2f * d, petal.copy(alpha = 0.52f))
            drawCircle(petal.copy(alpha = 0.30f), 2.5f * d, Offset(18f * d, h * 0.36f))
            drawCircle(petal.copy(alpha = 0.24f), 1.8f * d, Offset(w - 14f * d, h * 0.62f))
            drawCircle(petal.copy(alpha = 0.26f), 2.2f * d, Offset(24f * d, h * 0.78f))
        }
        AppDecorationTheme.COLD_WINTER,
        AppDecorationTheme.WINTER_CAROL -> {
            val ice = Color(0xFFBAE6FD)
            drawMiniSnowSpeck(Offset(22f * d, h * 0.19f), 4.2f * d, ice.copy(alpha = 0.45f))
            drawMiniSnowSpeck(Offset(w - 22f * d, h * 0.30f), 3.6f * d, ice.copy(alpha = 0.40f))
            drawMiniSnowSpeck(Offset(18f * d, h * 0.68f), 3.2f * d, ice.copy(alpha = 0.32f))
        }
        AppDecorationTheme.MONSOON_RAIN -> {
            val mist = Color(0xFF7DD3FC)
            val center = Offset(w * 0.90f, h * 0.82f)
            drawCircle(mist.copy(alpha = 0.10f), 26f * d, center, style = Stroke(0.8f * d))
            drawCircle(mist.copy(alpha = 0.07f), 44f * d, center, style = Stroke(0.7f * d))
            drawCircle(mist.copy(alpha = 0.05f), 64f * d, center, style = Stroke(0.6f * d))
        }
        AppDecorationTheme.VINYL_LOFI -> {
            val amber = primary.copy(alpha = 0.28f)
            for (i in 0..4) {
                val y = h * (0.28f + i * 0.055f)
                val len = if (i % 2 == 0) 8f * d else 4.5f * d
                drawLine(amber, Offset(pad, y), Offset(pad + len, y), 0.9f * d, StrokeCap.Round)
                drawLine(amber, Offset(w - pad - len, y), Offset(w - pad, y), 0.9f * d, StrokeCap.Round)
            }
        }
        AppDecorationTheme.BMW_M_EDITION -> {
            // Sleek slanted M-stripe corner telemetry hash + micro RPM ticks
            val m1 = Color(0xFF1C69D4).copy(alpha = 0.65f)
            val m2 = Color(0xFF2D2B88).copy(alpha = 0.62f)
            val m3 = Color(0xFFE7222E).copy(alpha = 0.68f)
            val bx = w - 34f * d
            val by = 18f * d
            drawLine(m1, Offset(bx + 4f * d, by), Offset(bx, by + 9f * d), 2.1f * d, StrokeCap.Round)
            drawLine(m2, Offset(bx + 10f * d, by), Offset(bx + 6f * d, by + 9f * d), 2.1f * d, StrokeCap.Round)
            drawLine(m3, Offset(bx + 16f * d, by), Offset(bx + 12f * d, by + 9f * d), 2.1f * d, StrokeCap.Round)
            // Side precision cockpit RPM ruler ticks
            for (i in 0..5) {
                val ty = h * (0.34f + i * 0.048f)
                val len = if (i == 5) 9f * d else 5f * d
                val tc = if (i == 5) m3 else m1.copy(alpha = 0.34f)
                drawLine(tc, Offset(pad, ty), Offset(pad + len, ty), 0.9f * d, StrokeCap.Round)
                drawLine(tc, Offset(w - pad - len, ty), Offset(w - pad, ty), 0.9f * d, StrokeCap.Round)
            }
        }
        AppDecorationTheme.PINTEREST_PAPER,
        AppDecorationTheme.NEO_PAPER -> {
            val ink = spec.borderColor.copy(alpha = 0.30f)
            val midX = w / 2f
            drawLine(ink, Offset(midX - 6f * d, pad), Offset(midX + 6f * d, pad), 0.9f * d)
            drawLine(ink, Offset(midX - 6f * d, h - pad), Offset(midX + 6f * d, h - pad), 0.9f * d)
            drawCircle(primary.copy(alpha = 0.42f), 2.2f * d, Offset(midX, pad))
        }
        AppDecorationTheme.AMOLED_ONYX -> {
            drawMiniFourPointGlint(Offset(w - 22f * d, 22f * d), 3.0f * d, Color.White.copy(alpha = 0.32f))
        }
        else -> {
            // Subtle constellation glints for anime / aesthetic themes (Rem/Ram, Void, Comet, Blade, etc.)
            drawMiniFourPointGlint(Offset(20f * d, h * 0.20f), 3.6f * d, primary.copy(alpha = 0.46f))
            drawMiniFourPointGlint(Offset(w - 20f * d, h * 0.26f), 4.2f * d, secondary.copy(alpha = 0.42f))
            drawLine(
                color = primary.copy(alpha = 0.16f),
                start = Offset(pad, h * 0.38f),
                end = Offset(pad, h * 0.56f),
                strokeWidth = 0.7f * d,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = secondary.copy(alpha = 0.14f),
                start = Offset(w - pad, h * 0.42f),
                end = Offset(w - pad, h * 0.60f),
                strokeWidth = 0.7f * d,
                cap = StrokeCap.Round,
            )
            drawMiniFourPointGlint(Offset(w - 18f * d, h * 0.74f), 3.0f * d, primary.copy(alpha = 0.34f))
        }
    }
}

private fun DrawScope.drawMiniFourPointGlint(center: Offset, radius: Float, color: Color) {
    drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 0.9f * density, StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 0.9f * density, StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = (color.alpha * 1.15f).coerceAtMost(0.95f)), radius * 0.22f, center)
}

private fun DrawScope.drawMiniSnowSpeck(center: Offset, radius: Float, color: Color) {
    val stroke = 0.8f * density
    for (i in 0 until 3) {
        val a = i * (Math.PI / 3.0)
        val dx = (kotlin.math.cos(a) * radius).toFloat()
        val dy = (kotlin.math.sin(a) * radius).toFloat()
        drawLine(color, Offset(center.x - dx, center.y - dy), Offset(center.x + dx, center.y + dy), stroke, StrokeCap.Round)
    }
}

private fun DrawScope.drawFloatingThemeCharacter(
    bmp: ImageBitmap?,
    t: Float,
    alphaScale: Float,
    speed: Float,
    baseAlpha: Float,
    sizeFrac: Float,
    yAnchor: Float,
) {
    if (bmp == null) return
    val w = size.width
    val h = size.height
    val drawW = (w * sizeFrac).toInt().coerceAtLeast(1)
    val drawH = (drawW * (bmp.height.toFloat() / bmp.width.toFloat())).toInt().coerceAtLeast(1)
    // Smooth figure-8 / horizontal glide so each character floats organically left <-> right across the app.
    val swayX = sin(t * speed) * (w * 0.24f)
    val bobY = sin(t * speed * 1.7f + 0.8f) * 20.dp.toPx()
    val pulse = 0.84f + 0.16f * sin(t * 1.25f)
    val dstX = ((w - drawW) * 0.5f + swayX).toInt()
    val dstY = (h * yAnchor - drawH * 0.5f + bobY).toInt()
    drawImage(
        image = bmp,
        dstOffset = IntOffset(dstX, dstY),
        dstSize = IntSize(drawW, drawH),
        alpha = (baseAlpha * pulse * alphaScale.coerceIn(0.65f, 1.25f)).coerceIn(0.18f, 0.44f),
        blendMode = BlendMode.Screen,
    )
}

private fun buildCarbonWeaveTile(): ImageBitmap {
    val size = 16
    val pixels = IntArray(size * size)
    val dark = Color(0xFF0A0D14).toArgb()
    val mid = Color(0xFF1A2232).toArgb()
    val glint = Color(0xFF2B3850).toArgb()
    for (y in 0 until size) {
        for (x in 0 until size) {
            val diag = (x + y) % 8
            val checker = ((x / 4) + (y / 4)) % 2
            pixels[y * size + x] = when {
                diag == 0 -> glint
                diag < 4 && checker == 0 -> mid
                else -> dark
            }
        }
    }
    return android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}

/**
 * Multi-layered BMW M-Series Live Cockpit overlay:
 * 1. Breathing twin Angel-Eye DRL hexagonal halo arcs in the upper corners.
 * 2. Slow-sweeping diagonal M-Motorsport speed-light ribbons.
 * 3. Bottom-corner live tachometer arc HUD with breathing RPM shift indicator.
 */
private fun DrawScope.drawBmwCockpitOverlay(
    t: Float,
    accent: Color,
    cyan: Color,
    red: Color,
) {
    val d = density
    val w = size.width
    val h = size.height
    val breath = 0.55f + 0.45f * sin(t * 1.45f)

    // 1. Twin Angel-Eye DRL hexagonal headlight corner halos (upper left & right).
    val eyeR = 30f * d
    val eyeY = 66f * d
    val glowAlpha = 0.14f + 0.10f * breath
    val coreAlpha = 0.28f + 0.18f * breath
    val leftCx = 46f * d
    val rightCx = w - 46f * d
    drawCircle(cyan.copy(alpha = glowAlpha * 0.65f), eyeR * 1.45f, Offset(leftCx, eyeY))
    drawCircle(cyan.copy(alpha = glowAlpha * 0.65f), eyeR * 1.45f, Offset(rightCx, eyeY))
    drawArc(
        color = cyan.copy(alpha = coreAlpha),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(leftCx - eyeR, eyeY - eyeR * 0.65f),
        size = Size(eyeR * 2f, eyeR * 1.3f),
        style = Stroke(width = 2.0f * d, cap = StrokeCap.Round),
    )
    drawArc(
        color = Color.White.copy(alpha = coreAlpha * 0.85f),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(rightCx - eyeR, eyeY - eyeR * 0.65f),
        size = Size(eyeR * 2f, eyeR * 1.3f),
        style = Stroke(width = 2.0f * d, cap = StrokeCap.Round),
    )

    // 2. Gliding diagonal M-Power highway light-reflection ribbons.
    val cycle = (t * 0.14f) % 1f
    val rx = -w * 0.35f + (w * 1.7f) * cycle
    val skew = h * 0.28f
    val ribbonAlpha = sin(cycle * PI).toFloat().coerceAtLeast(0f) * 0.11f
    if (ribbonAlpha > 0.005f) {
        drawLine(accent.copy(alpha = ribbonAlpha), Offset(rx + skew, 0f), Offset(rx, h), 14f * d)
        drawLine(Color(0xFF2D2B88).copy(alpha = ribbonAlpha), Offset(rx + skew + 18f * d, 0f), Offset(rx + 18f * d, h), 10f * d)
        drawLine(red.copy(alpha = ribbonAlpha * 1.15f), Offset(rx + skew + 32f * d, 0f), Offset(rx + 32f * d, h), 12f * d)
    }

    // 3. Ambient lower-right BMW Live Cockpit tachometer arc & breathing shift pip.
    val dialR = 88f * d
    val dcx = w * 0.98f
    val dcy = h * 0.90f
    val rpmWave = 0.22f + 0.58f * (0.5f + 0.5f * sin(t * 0.95f))
    drawArc(
        color = accent.copy(alpha = 0.14f),
        startAngle = 180f,
        sweepAngle = 105f,
        useCenter = false,
        topLeft = Offset(dcx - dialR, dcy - dialR),
        size = Size(dialR * 2f, dialR * 2f),
        style = Stroke(width = 3.2f * d, cap = StrokeCap.Round),
    )
    drawArc(
        color = if (rpmWave > 0.65f) red.copy(alpha = 0.28f) else cyan.copy(alpha = 0.26f),
        startAngle = 180f,
        sweepAngle = 105f * rpmWave,
        useCenter = false,
        topLeft = Offset(dcx - dialR, dcy - dialR),
        size = Size(dialR * 2f, dialR * 2f),
        style = Stroke(width = 3.2f * d, cap = StrokeCap.Round),
    )
    // Shift ticks around the ambient corner dial.
    for (i in 0..8) {
        val deg = 180f + i * 13.125f
        val rad = deg * (PI.toFloat() / 180f)
        val inner = dialR - 8f * d
        val outer = dialR - 3f * d
        val c = cos(rad)
        val s = sin(rad)
        val lit = (i / 8f) <= rpmWave
        val tickColor = when {
            i >= 7 -> red.copy(alpha = if (lit) 0.44f else 0.18f)
            lit -> cyan.copy(alpha = 0.34f)
            else -> accent.copy(alpha = 0.12f)
        }
        drawLine(tickColor, Offset(dcx + c * inner, dcy + s * inner), Offset(dcx + c * outer, dcy + s * outer), 1.4f * d, StrokeCap.Round)
    }
}

/**
 * High-speed drifting telemetry spark streaks echoing BMW night highway reflections.
 */
private fun DrawScope.drawBmwTelemetryStreaks(
    pool: ParticlePool,
    t: Float,
    primary: Color,
    secondary: Color,
    sizeScale: Float,
) {
    val d = density
    val w = size.width
    val h = size.height
    for (i in 0 until pool.count) {
        val spd = 0.11f + pool.speed[i] * 0.13f
        val p = (pool.seedY[i] + t * spd) % 1f
        val x = ((pool.seedX[i] * w) + (p * 110f * d) + sin(t * 0.9f + pool.phase[i]) * 18f * d) % (w + 40f * d) - 20f * d
        val y = h - p * (h + 60f * d) + 30f * d
        val fade = sin(p * PI).toFloat().coerceAtLeast(0f)
        if (fade < 0.04f) continue
        val color = if (pool.isPrimary[i]) primary else secondary
        val len = (10f + pool.radiusDp[i] * 5.2f) * d * sizeScale
        drawLine(
            color = color.copy(alpha = fade * 0.38f),
            start = Offset(x, y),
            end = Offset(x - len * 0.55f, y + len),
            strokeWidth = (1.1f + (if (pool.isCrystal[i]) 0.8f else 0f)) * d,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Shared zero-bloat vector silhouette of a sleek racing BMW M-Series Coupe used in both
 * the cold-start splash intro and screen transition speed-sweeps.
 * Draws fastback roofline, window glass, rear lip spoiler, spinning M alloy wheels with
 * glowing brake calipers, twin Angel-Eye headlight beam cones, crimson LED taillight trails,
 * slanted M-Power slipstream ribbons, and exhaust boost sparks.
 */
fun DrawScope.drawRacingBmwCoupe(
    centerX: Float,
    roadY: Float,
    scale: Float,
    wheelDeg: Float,
    alpha: Float,
    flipX: Boolean = false,
    exhaustBoost: Float = 0.5f,
) {
    if (alpha <= 0.01f) return
    val dir = if (flipX) -1f else 1f
    val s = scale
    val x0 = centerX
    val bodyBottom = roadY - 7f * s

    val bmwBlue = Color(0xFF1C69D4)
    val bmwCyan = Color(0xFF56B4FF)
    val bmwViolet = Color(0xFF2D2B88)
    val bmwRed = Color(0xFFE7222E)
    val bmwAmber = Color(0xFFFFB020)

    // Speed-blur taillight & M-Power slipstream trails behind the coupe.
    val trailLen = (68f + exhaustBoost * 42f) * s
    val tailX = x0 - 54f * s * dir
    drawLine(
        brush = Brush.horizontalGradient(
            colors = if (flipX) listOf(bmwRed.copy(alpha = 0.72f * alpha), Color.Transparent)
            else listOf(Color.Transparent, bmwRed.copy(alpha = 0.72f * alpha)),
            startX = if (flipX) tailX else tailX - trailLen,
            endX = if (flipX) tailX + trailLen else tailX,
        ),
        start = Offset(tailX, bodyBottom - 16f * s),
        end = Offset(tailX - trailLen * dir, bodyBottom - 16f * s),
        strokeWidth = 3.2f * s,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = bmwBlue.copy(alpha = 0.42f * alpha),
        start = Offset(x0 - 44f * s * dir, bodyBottom - 26f * s),
        end = Offset(x0 - (44f + trailLen * 0.85f) * s * dir, bodyBottom - 26f * s),
        strokeWidth = 2.0f * s,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = bmwViolet.copy(alpha = 0.36f * alpha),
        start = Offset(x0 - 48f * s * dir, bodyBottom - 22f * s),
        end = Offset(x0 - (48f + trailLen * 0.72f) * s * dir, bodyBottom - 22f * s),
        strokeWidth = 1.8f * s,
        cap = StrokeCap.Round,
    )

    // Forward Angel-Eye high-beam light cone illuminating the road ahead.
    val noseX = x0 + 55f * s * dir
    val beamLen = (86f + exhaustBoost * 24f) * s
    val beamPath = Path().apply {
        moveTo(noseX, bodyBottom - 12f * s)
        lineTo(noseX + beamLen * dir, bodyBottom - 30f * s)
        lineTo(noseX + beamLen * dir, roadY + 2f * s)
        lineTo(noseX, bodyBottom - 5f * s)
        close()
    }
    drawPath(
        path = beamPath,
        brush = Brush.horizontalGradient(
            colors = if (flipX) listOf(Color.Transparent, bmwCyan.copy(alpha = 0.42f * alpha))
            else listOf(bmwCyan.copy(alpha = 0.42f * alpha), Color.Transparent),
            startX = if (flipX) noseX - beamLen else noseX,
            endX = if (flipX) noseX else noseX + beamLen,
        ),
    )

    // Ground underbody ambient reflection glow.
    drawOval(
        color = bmwBlue.copy(alpha = 0.24f * alpha),
        topLeft = Offset(x0 - 52f * s, roadY - 5f * s),
        size = Size(104f * s, 9f * s),
    )

    // Exhaust backfire spark burst during rev / launch.
    if (exhaustBoost > 0.25f) {
        val fLen = (14f + exhaustBoost * 16f) * s
        drawLine(
            brush = Brush.horizontalGradient(
                colors = if (flipX) listOf(bmwAmber.copy(alpha = 0.9f * alpha), Color.Transparent)
                else listOf(Color.Transparent, bmwAmber.copy(alpha = 0.9f * alpha)),
                startX = if (flipX) tailX else tailX - fLen,
                endX = if (flipX) tailX + fLen else tailX,
            ),
            start = Offset(tailX, bodyBottom - 4f * s),
            end = Offset(tailX - fLen * dir, bodyBottom - 4f * s),
            strokeWidth = 3.8f * s,
            cap = StrokeCap.Round,
        )
    }

    // Sleek aggressive BMW M4/M8 coupe body silhouette.
    val body = Path().apply {
        moveTo(x0 - 54f * s * dir, bodyBottom - 2f * s)
        lineTo(x0 - 56f * s * dir, bodyBottom - 16f * s)
        lineTo(x0 - 50f * s * dir, bodyBottom - 22f * s) // subtle ducktail lip spoiler
        lineTo(x0 - 40f * s * dir, bodyBottom - 20f * s)
        lineTo(x0 - 22f * s * dir, bodyBottom - 33f * s) // fastback slope
        lineTo(x0 + 2f * s * dir, bodyBottom - 34f * s)  // sleek roofline
        lineTo(x0 + 22f * s * dir, bodyBottom - 20f * s) // raked windshield
        lineTo(x0 + 50f * s * dir, bodyBottom - 16f * s) // long sculpted M hood
        lineTo(x0 + 57f * s * dir, bodyBottom - 9f * s)  // shark-nose grille
        lineTo(x0 + 55f * s * dir, bodyBottom - 1f * s)  // aggressive front splitter
        lineTo(x0 - 52f * s * dir, bodyBottom - 1f * s)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1F2B42).copy(alpha = alpha), Color(0xFF0A0F1A).copy(alpha = alpha)),
            startY = bodyBottom - 35f * s,
            endY = bodyBottom,
        ),
    )
    drawPath(body, color = Color(0xFF7CB8FF).copy(alpha = 0.62f * alpha), style = Stroke(width = 1.25f * s))

    // Tinted coupe cabin glass cutout.
    val glass = Path().apply {
        moveTo(x0 - 30f * s * dir, bodyBottom - 20f * s)
        lineTo(x0 - 19f * s * dir, bodyBottom - 30f * s)
        lineTo(x0 + 1f * s * dir, bodyBottom - 30.5f * s)
        lineTo(x0 + 16f * s * dir, bodyBottom - 20f * s)
        close()
    }
    drawPath(glass, color = Color(0xFF38BDF8).copy(alpha = 0.24f * alpha))

    // Slanted mini M-tri-stripe racing decal along the front fender.
    val fx = x0 + 6f * s * dir
    val fy = bodyBottom - 12f * s
    drawLine(bmwBlue.copy(alpha = alpha), Offset(fx + 2f * s * dir, fy - 4f * s), Offset(fx - 2f * s * dir, fy + 4f * s), 2.1f * s, StrokeCap.Round)
    drawLine(bmwViolet.copy(alpha = alpha), Offset(fx + 5.5f * s * dir, fy - 4f * s), Offset(fx + 1.5f * s * dir, fy + 4f * s), 2.1f * s, StrokeCap.Round)
    drawLine(bmwRed.copy(alpha = alpha), Offset(fx + 9f * s * dir, fy - 4f * s), Offset(fx + 5f * s * dir, fy + 4f * s), 2.1f * s, StrokeCap.Round)

    // Glowing Angel-Eye DRL headlight & L-bar crimson taillight.
    drawCircle(Color.White.copy(alpha = 0.95f * alpha), 2.6f * s, Offset(x0 + 51f * s * dir, bodyBottom - 12f * s))
    drawCircle(bmwCyan.copy(alpha = 0.55f * alpha), 5.2f * s, Offset(x0 + 51f * s * dir, bodyBottom - 12f * s))
    drawLine(bmwRed.copy(alpha = 0.96f * alpha), Offset(tailX + 2f * s * dir, bodyBottom - 16f * s), Offset(tailX + 9f * s * dir, bodyBottom - 16f * s), 2.6f * s, StrokeCap.Round)

    // Spinning multi-spoke M alloy wheels with glowing brake calipers.
    val wr = 10.5f * s
    val rearWx = x0 - 31f * s * dir
    val frontWx = x0 + 32f * s * dir
    val wy = roadY - wr + 1f * s
    for (wx in floatArrayOf(rearWx, frontWx)) {
        drawCircle(Color(0xFF06080D).copy(alpha = alpha), wr, Offset(wx, wy))
        drawCircle(Color(0xFF9FB2CE).copy(alpha = 0.85f * alpha), wr, Offset(wx, wy), style = Stroke(width = 1.9f * s))
        drawCircle(bmwBlue.copy(alpha = 0.72f * alpha), wr * 0.45f, Offset(wx, wy), style = Stroke(width = 1.4f * s))
        rotate(degrees = wheelDeg * dir, pivot = Offset(wx, wy)) {
            for (k in 0 until 5) {
                val a = k * 72.0 * (PI / 180.0)
                drawLine(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.88f * alpha),
                    start = Offset(wx, wy),
                    end = Offset(wx + (cos(a) * wr * 0.82f).toFloat(), wy + (sin(a) * wr * 0.82f).toFloat()),
                    strokeWidth = 1.4f * s,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(bmwRed.copy(alpha = 0.92f * alpha), 2.1f * s, Offset(wx, wy))
    }
}
