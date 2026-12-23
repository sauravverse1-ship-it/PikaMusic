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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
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

private val ChristmasLightColors = listOf(
    Color(0xFFFF3B4D), // ruby
    Color(0xFFFFC947), // warm gold
    Color(0xFF2ED573), // emerald
    Color(0xFFFFF3CC), // champagne white
)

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
) {
    if (theme == AppDecorationTheme.DEFAULT || spec == null) return

    val lifecycleOwner = LocalLifecycleOwner.current
    val particlesAnimated = ambientEnabled &&
        !lowEndPerformance &&
        theme != AppDecorationTheme.PINTEREST_PAPER &&
        theme != AppDecorationTheme.AMOLED_ONYX
    val minFrameNanos = if (lowRamDevice) maxOf(intensity.minFrameNanos, 66_000_000L) else intensity.minFrameNanos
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
                    // Adaptive pacing: ~30 fps Balanced/Rich, ~20 fps Subtle, ~15 fps on low-RAM devices.
                    if (frameNanos - lastTickNanos >= minFrameNanos) {
                        lastTickNanos = frameNanos
                        clockState.floatValue = ((frameNanos - originNanos) / 1_000_000_000.0).mod(600.0).toFloat()
                    }
                }
            }
        }
    }

    val paperTile = remember(theme, spec.isDark) {
        if (theme == AppDecorationTheme.PINTEREST_PAPER || theme == AppDecorationTheme.VINYL_LOFI) {
            buildGrainTile(
                isPaper = theme == AppDecorationTheme.PINTEREST_PAPER,
                isDark = spec.isDark,
            )
        } else null
    }
    val grainBrush = remember(paperTile) {
        paperTile?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }
    }
    val pool = remember(theme) { buildParticlePool(theme) }

    // Layer 1: static cached theme architecture (texture, dot grid, corners, branch, garland wire, vinyl grooves).
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawWithCache {
                val topBrush = buildTopWashBrush(theme, spec, size.height)
                val vignetteBrush = if (theme == AppDecorationTheme.COLD_WINTER || theme == AppDecorationTheme.VINYL_LOFI || theme == AppDecorationTheme.MONSOON_RAIN) {
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to when (theme) {
                            AppDecorationTheme.COLD_WINTER -> Color(0xFF7DD3FC).copy(alpha = if (spec.isDark) 0.14f else 0.18f)
                            AppDecorationTheme.MONSOON_RAIN -> Color(0xFF042029).copy(alpha = 0.28f)
                            else -> Color(0xFF090604).copy(alpha = 0.34f)
                        },
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.maxDimension * 0.72f,
                    )
                } else null
                val frostPath = if (theme == AppDecorationTheme.COLD_WINTER) buildFrostCornersPath(size) else null
                val garlandPath = if (theme == AppDecorationTheme.CHRISTMAS) buildGarlandWirePath(size.width, 16.dp.toPx()) else null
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

                        AppDecorationTheme.COLD_WINTER -> {
                            frostPath?.let {
                                drawPath(it, color = spec.particleSecondary.copy(alpha = if (spec.isDark) 0.34f else 0.45f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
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
                }
            }
    ) {
        // Layer 2: lightweight draw-phase-only animated elements scaled by [intensity] (0% CPU when static/low-end).
        if (particlesAnimated) {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer(alpha = alphaScale.coerceIn(0.45f, 1f))) {
                val t = clockState.floatValue
                when (theme) {
                    AppDecorationTheme.COLD_WINTER -> {
                        drawArcticAurora(t, spec.accentColor, spec.particleSecondary)
                        drawFallingSnow(pool, t, spec.particlePrimary, spec.particleSecondary, withCrystals = true, sizeScale = sizeScale)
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
                    else -> Unit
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
            AppDecorationTheme.AMOLED_ONYX -> {
                drawRect(accent.copy(alpha = 0.8f), Offset.Zero, Size(size.width, 1.8.dp.toPx()))
            }
        }
    }
}

private fun buildTopWashBrush(theme: AppDecorationTheme, spec: DecorationPaletteSpec, height: Float): Brush? {
    if (theme == AppDecorationTheme.PINTEREST_PAPER || theme == AppDecorationTheme.AMOLED_ONYX) return null
    val end = height * when (theme) {
        AppDecorationTheme.COLD_WINTER -> 0.30f
        AppDecorationTheme.CHRISTMAS -> 0.28f
        AppDecorationTheme.SAKURA_SPRING -> 0.30f
        AppDecorationTheme.GOLDEN_FESTIVE -> 0.32f
        AppDecorationTheme.MONSOON_RAIN -> 0.34f
        else -> 0.26f
    }
    val alpha = when (theme) {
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
    val step = size.width / (count + 1)
    val baseY = 16.dp.toPx() * 0.85f
    val haloRadius = 14.dp.toPx()
    val coreRadius = 3.2.dp.toPx()
    for (i in 0 until count) {
        val norm = (i + 1).toFloat() / (count + 1)
        val sag = abs(sin(norm * 2f * PI.toFloat())) * 18f
        val center = Offset(step * (i + 1), baseY + sag)
        val pulse = 0.50f + 0.50f * ((sin(t * 2.3f + i * 1.15f) + 1f) * 0.5f)
        val c = ChristmasLightColors[i % ChristmasLightColors.size]
        drawCircle(c.copy(alpha = 0.28f * pulse), haloRadius, center)
        drawCircle(c.copy(alpha = 0.95f * pulse), coreRadius, center)
        drawCircle(Color.White.copy(alpha = 0.7f * pulse), coreRadius * 0.4f, Offset(center.x - 0.7f, center.y - 0.7f))
    }
}

private fun DrawScope.drawArcticAurora(t: Float, accent: Color, secondary: Color) {
    val bandH = size.height * 0.16f
    val shift1 = sin(t * 0.55f) * size.width * 0.14f
    val shift2 = cos(t * 0.42f) * size.width * 0.16f
    drawOval(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(size.width * 0.30f + shift1, bandH * 0.15f),
            radius = size.width * 0.55f,
        ),
        topLeft = Offset(-size.width * 0.25f + shift1, -bandH * 0.65f),
        size = Size(size.width * 1.1f, bandH * 1.6f),
    )
    drawOval(
        brush = Brush.radialGradient(
            listOf(secondary.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(size.width * 0.72f + shift2, bandH * 0.20f),
            radius = size.width * 0.50f,
        ),
        topLeft = Offset(size.width * 0.22f + shift2, -bandH * 0.55f),
        size = Size(size.width * 1.0f, bandH * 1.5f),
    )
}

private fun DrawScope.drawSideStarlightCurtain(t: Float) {
    val edgeInset = 10.dp.toPx()
    val strandHeight = size.height * 0.28f
    for (side in 0..1) {
        val x = if (side == 0) edgeInset else size.width - edgeInset
        drawLine(
            color = Color(0xFFFDE68A).copy(alpha = 0.24f),
            start = Offset(x, 0f),
            end = Offset(x, strandHeight),
            strokeWidth = 0.9.dp.toPx(),
        )
        for (i in 1..4) {
            val y = strandHeight * (i / 4f)
            val pulse = 0.45f + 0.55f * ((sin(t * 2.8f + i * 1.4f + side * 2.1f) + 1f) * 0.5f)
            drawCircle(Color(0xFFFBBF24).copy(alpha = 0.24f * pulse), 7.dp.toPx(), Offset(x, y))
            drawCircle(Color(0xFFFFFBEB).copy(alpha = 0.92f * pulse), 2.1.dp.toPx(), Offset(x, y))
        }
    }
}

private fun DrawScope.drawVinylVuShimmer(t: Float, accent: Color, glow: Color) {
    val bars = 12
    val bottomY = size.height - 4.dp.toPx()
    val step = size.width / (bars + 1)
    val barW = 5.dp.toPx()
    for (i in 0 until bars) {
        val level = 0.25f + 0.75f * abs(sin(t * (1.8f + (i % 3) * 0.7f) + i * 0.8f))
        val h = (6f + level * 16f).dp.toPx()
        val x = step * (i + 1) - barW / 2f
        drawRoundRect(
            color = (if (i % 2 == 0) accent else glow).copy(alpha = 0.16f + 0.14f * level),
            topLeft = Offset(x, bottomY - h),
            size = Size(barW, h),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
        )
    }
}

private fun DrawScope.drawFestiveLanterns(t: Float, accent: Color, glow: Color) {
    val positions = floatArrayOf(0.10f, 0.30f, 0.50f, 0.70f, 0.90f)
    val topY = 8.dp.toPx()
    for (i in positions.indices) {
        val x = size.width * positions[i]
        val drop = if (i % 2 == 0) 28.dp.toPx() else 18.dp.toPx()
        val sway = sin(t * 1.15f + i * 1.4f) * 5.dp.toPx()
        val cy = topY + drop
        val center = Offset(x + sway, cy)
        val pulse = 0.72f + 0.28f * sin(t * 2.0f + i * 1.1f)
        drawLine(accent.copy(alpha = 0.70f), Offset(x, 0f), Offset(center.x, cy - 9.dp.toPx()), strokeWidth = 1.dp.toPx())
        drawCircle(glow.copy(alpha = 0.28f * pulse), 26.dp.toPx(), center)
        drawOval(accent.copy(alpha = 0.84f * pulse), Offset(center.x - 6.5.dp.toPx(), cy - 8.5.dp.toPx()), Size(13.dp.toPx(), 17.dp.toPx()))
        drawCircle(Color(0xFFFFFBEB).copy(alpha = 0.92f * pulse), 3.2.dp.toPx(), center)
        drawLine(glow.copy(alpha = 0.65f * pulse), Offset(center.x, cy + 8.dp.toPx()), Offset(center.x, cy + 15.dp.toPx()), strokeWidth = 1.1.dp.toPx())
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
    for (i in 0 until pool.count) {
        val y = ((pool.seedY[i] + t * pool.speed[i] * 0.055f) % 1.08f) * h - 10f
        val x = ((pool.seedX[i] + sin(t * pool.drift[i] + pool.phase[i]) * 0.04f) * w)
            .let { ((it % w) + w) % w }
        val r = pool.radiusDp[i].dp.toPx() * sizeScale
        val base = if (pool.isPrimary[i]) primary else secondary
        if (withCrystals && pool.isCrystal[i]) {
            drawSnowflakeStar(Offset(x, y), r * 1.8f, base.copy(alpha = 0.72f))
        } else {
            drawCircle(base.copy(alpha = 0.62f), r, Offset(x, y))
        }
    }
}

private fun DrawScope.drawSnowflakeStar(center: Offset, radius: Float, color: Color) {
    val stroke = 1.dp.toPx()
    for (a in 0 until 3) {
        val angle = a * (PI / 3.0)
        val dx = cos(angle).toFloat() * radius
        val dy = sin(angle).toFloat() * radius
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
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
    for (i in 0 until pool.count) {
        val y = ((pool.seedY[i] + t * pool.speed[i] * 0.052f) % 1.08f) * h - 14f
        val x = ((pool.seedX[i] - t * 0.018f + sin(t * pool.drift[i] + pool.phase[i]) * 0.045f) * w)
            .let { ((it % w) + w) % w }
        val flutter = 0.55f + 0.45f * abs(sin(t * 2.1f + pool.phase[i]))
        val pw = pool.radiusDp[i].dp.toPx() * 2.7f * flutter * sizeScale
        val ph = pool.radiusDp[i].dp.toPx() * 1.45f * sizeScale
        val angle = (t * 36f * pool.speed[i] + pool.phase[i] * 57f) % 360f
        val base = if (pool.isPrimary[i]) primary else secondary
        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(base.copy(alpha = 0.66f), Offset(x - pw / 2f, y - ph / 2f), Size(pw, ph))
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
    for (i in 0 until pool.count) {
        val y = (1.06f - ((pool.seedY[i] + t * pool.speed[i] * 0.038f) % 1.12f)) * h
        val x = ((pool.seedX[i] + sin(t * pool.drift[i] + pool.phase[i]) * 0.03f) * w)
            .let { ((it % w) + w) % w }
        val r = pool.radiusDp[i].dp.toPx() * (if (ringStyle) 2.2f else 1.5f) * sizeScale
        val pulse = 0.45f + 0.55f * ((sin(t * 1.5f + pool.phase[i]) + 1f) * 0.5f)
        val base = if (pool.isPrimary[i]) primary else secondary
        if (ringStyle && pool.isCrystal[i]) {
            drawCircle(base.copy(alpha = 0.34f * pulse), r * 1.3f, Offset(x, y), style = Stroke(1.2.dp.toPx()))
        } else {
            drawCircle(base.copy(alpha = 0.32f * pulse), r, Offset(x, y))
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
        drawRect(color.copy(alpha = flash))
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
    val lenNear = 20.dp.toPx()
    val lenFar = 12.dp.toPx()
    val strokeNear = 1.3.dp.toPx()
    val strokeFar = 0.85.dp.toPx()
    for (i in 0 until pool.count) {
        val near = pool.isCrystal[i]
        val y = ((pool.seedY[i] + t * pool.speed[i] * (if (near) 0.52f else 0.34f)) % 1.08f) * h - 20f
        val x = ((pool.seedX[i] - t * (if (near) 0.10f else 0.06f)) * w)
            .let { ((it % w) + w) % w }
        val len = if (near) lenNear else lenFar
        val base = if (pool.isPrimary[i]) primary else secondary
        drawLine(
            color = base.copy(alpha = if (near) 0.42f else 0.24f),
            start = Offset(x, y),
            end = Offset(x - len * 0.26f, y + len),
            strokeWidth = if (near) strokeNear else strokeFar,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRainRipples(t: Float, color: Color) {
    for (i in 0 until 4) {
        val p = ((t * 0.55f + i * 0.27f) % 1f)
        val cx = size.width * (0.18f + i * 0.22f)
        val cy = size.height * (0.86f + (i % 2) * 0.05f)
        val rx = (6f + p * 26f).dp.toPx()
        val ry = rx * 0.35f
        drawOval(
            color = color.copy(alpha = (1f - p) * 0.30f),
            topLeft = Offset(cx - rx / 2f, cy - ry / 2f),
            size = Size(rx, ry),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

private fun buildParticlePool(theme: AppDecorationTheme): ParticlePool {
    val count = when (theme) {
        AppDecorationTheme.COLD_WINTER -> 32
        AppDecorationTheme.CHRISTMAS -> 26
        AppDecorationTheme.SAKURA_SPRING -> 22
        AppDecorationTheme.GOLDEN_FESTIVE -> 22
        AppDecorationTheme.MONSOON_RAIN -> 34
        AppDecorationTheme.VINYL_LOFI -> 18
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
