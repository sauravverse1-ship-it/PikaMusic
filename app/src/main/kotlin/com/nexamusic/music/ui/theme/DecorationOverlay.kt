package com.nexamusic.music.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private data class AmbientParticle(
    val seedX: Float,
    val seedY: Float,
    val radiusDp: Float,
    val speed: Float,
    val drift: Float,
    val phase: Float,
    val primaryColor: Boolean,
)

/**
 * Lightweight, non-interactive full-app visual decoration layer rendered at the app root.
 *
 * - In [AppDecorationTheme.PINTEREST_PAPER], draws a static cached procedural cotton-paper grain
 *   overlay plus a crisp editorial bookmark accent strip (zero animation loop, 0% idle CPU).
 * - In seasonal themes ([AppDecorationTheme.COLD_WINTER], [AppDecorationTheme.CHRISTMAS], etc.),
 *   draws subtle particles and edge glows, automatically paused when backgrounded or when
 *   [lowEndPerformance] or ![ambientEnabled] is active.
 */
@Composable
fun AppDecorationOverlay(
    theme: AppDecorationTheme,
    spec: DecorationPaletteSpec?,
    ambientEnabled: Boolean,
    lowEndPerformance: Boolean,
    modifier: Modifier = Modifier,
) {
    if (theme == AppDecorationTheme.DEFAULT || spec == null) return

    val lifecycleOwner = LocalLifecycleOwner.current
    val particlesAnimated = ambientEnabled &&
        !lowEndPerformance &&
        theme != AppDecorationTheme.PINTEREST_PAPER &&
        theme != AppDecorationTheme.AMOLED_ONYX

    var clockMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(particlesAnimated, lifecycleOwner) {
        if (!particlesAnimated) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                delay(32L)
                clockMs = (clockMs + 32L) % 600_000L
            }
        }
    }

    val paperTile = remember(theme, spec.isDark) {
        if (theme == AppDecorationTheme.PINTEREST_PAPER) buildPaperGrainTile(spec.isDark) else null
    }
    val paperBrush = remember(paperTile) {
        paperTile?.let { ShaderBrush(ImageShader(it, TileMode.Repeated, TileMode.Repeated)) }
    }
    val particles = remember(theme) { buildParticles(theme) }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (theme) {
                AppDecorationTheme.PINTEREST_PAPER -> {
                    paperBrush?.let { brush ->
                        drawRect(brush = brush, alpha = if (spec.isDark) 0.06f else 0.055f)
                    }
                    // Editorial Pinterest pin-board top ink accent + subtle corner bookmark tick.
                    val barHeight = 3.dp.toPx()
                    drawRect(
                        color = spec.accentColor.copy(alpha = 0.85f),
                        topLeft = Offset.Zero,
                        size = Size(size.width, barHeight),
                    )
                    drawRect(
                        color = spec.borderColor.copy(alpha = 0.45f),
                        topLeft = Offset(0f, barHeight),
                        size = Size(size.width, 1.dp.toPx()),
                    )
                }

                AppDecorationTheme.COLD_WINTER -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.14f), heightFraction = 0.16f)
                    if (particlesAnimated) {
                        drawFallingSnow(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.CHRISTMAS -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.12f), heightFraction = 0.14f)
                    if (particlesAnimated) {
                        drawChristmasGarland(clockMs)
                        drawFallingSnow(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.SAKURA_SPRING -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.11f), heightFraction = 0.14f)
                    if (particlesAnimated) {
                        drawSakuraPetals(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.GOLDEN_FESTIVE -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.12f), heightFraction = 0.16f)
                    if (particlesAnimated) {
                        drawRisingBokeh(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.MONSOON_RAIN -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.12f), heightFraction = 0.16f)
                    if (particlesAnimated) {
                        drawRainStreaks(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.VINYL_LOFI -> {
                    drawTopMist(spec.topWashColor.copy(alpha = 0.09f), heightFraction = 0.15f)
                    if (particlesAnimated) {
                        drawRisingBokeh(particles, clockMs, spec.particlePrimary, spec.particleSecondary)
                    }
                }

                AppDecorationTheme.AMOLED_ONYX, AppDecorationTheme.DEFAULT -> Unit
            }
        }
    }
}

private fun DrawScope.drawTopMist(color: Color, heightFraction: Float) {
    val h = size.height * heightFraction
    drawRect(
        brush = Brush.verticalGradient(
            0f to color,
            1f to Color.Transparent,
            startY = 0f,
            endY = h,
        ),
        topLeft = Offset.Zero,
        size = Size(size.width, h),
    )
}

private fun DrawScope.drawChristmasGarland(clockMs: Long) {
    val colors = listOf(
        Color(0xFFEF4444),
        Color(0xFFFBBF24),
        Color(0xFF22C55E),
        Color(0xFFFDE68A),
    )
    val count = 10
    val step = size.width / (count + 1)
    val timeSec = clockMs / 1000f
    val wireY = 8.dp.toPx()
    for (i in 0 until count) {
        val x = step * (i + 1)
        val sag = sin((i.toFloat() / count) * PI.toFloat()) * 4.dp.toPx()
        val y = wireY + sag
        val pulse = 0.45f + 0.55f * ((sin(timeSec * 2.1f + i * 0.9f) + 1f) * 0.5f)
        val c = colors[i % colors.size]
        drawCircle(
            color = c.copy(alpha = 0.22f * pulse),
            radius = 10.dp.toPx(),
            center = Offset(x, y),
        )
        drawCircle(
            color = c.copy(alpha = 0.85f * pulse),
            radius = 2.6.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawFallingSnow(
    particles: List<AmbientParticle>,
    clockMs: Long,
    primary: Color,
    secondary: Color,
) {
    val t = clockMs / 1000f
    for (p in particles) {
        val y = ((p.seedY + t * p.speed * 0.045f) % 1.05f) * size.height
        val x = ((p.seedX + sin(t * p.drift + p.phase) * 0.03f) * size.width)
            .let { ((it % size.width) + size.width) % size.width }
        val r = p.radiusDp.dp.toPx()
        val color = (if (p.primaryColor) primary else secondary).copy(alpha = 0.48f)
        drawCircle(color = color, radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.drawSakuraPetals(
    particles: List<AmbientParticle>,
    clockMs: Long,
    primary: Color,
    secondary: Color,
) {
    val t = clockMs / 1000f
    for (p in particles) {
        val y = ((p.seedY + t * p.speed * 0.042f) % 1.05f) * size.height
        val x = ((p.seedX + t * 0.015f + sin(t * p.drift + p.phase) * 0.035f) * size.width)
            .let { ((it % size.width) + size.width) % size.width }
        val w = p.radiusDp.dp.toPx() * 2.1f
        val h = p.radiusDp.dp.toPx() * 1.15f
        val angle = (t * 28f * p.speed + p.phase * 57f) % 360f
        val color = (if (p.primaryColor) primary else secondary).copy(alpha = 0.45f)
        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(color = color, topLeft = Offset(x - w / 2f, y - h / 2f), size = Size(w, h))
        }
    }
}

private fun DrawScope.drawRisingBokeh(
    particles: List<AmbientParticle>,
    clockMs: Long,
    primary: Color,
    secondary: Color,
) {
    val t = clockMs / 1000f
    for (p in particles) {
        val y = (1.05f - ((p.seedY + t * p.speed * 0.03f) % 1.1f)) * size.height
        val x = ((p.seedX + sin(t * p.drift + p.phase) * 0.025f) * size.width)
            .let { ((it % size.width) + size.width) % size.width }
        val r = p.radiusDp.dp.toPx() * 1.4f
        val pulse = 0.55f + 0.45f * sin(t * 1.4f + p.phase)
        val color = (if (p.primaryColor) primary else secondary).copy(alpha = 0.25f * pulse)
        drawCircle(color = color, radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.drawRainStreaks(
    particles: List<AmbientParticle>,
    clockMs: Long,
    primary: Color,
    secondary: Color,
) {
    val t = clockMs / 1000f
    val len = 14.dp.toPx()
    for (p in particles) {
        val y = ((p.seedY + t * p.speed * 0.35f) % 1.05f) * size.height
        val x = ((p.seedX - t * 0.06f) * size.width)
            .let { ((it % size.width) + size.width) % size.width }
        val color = (if (p.primaryColor) primary else secondary).copy(alpha = 0.26f)
        drawLine(
            color = color,
            start = Offset(x, y),
            end = Offset(x - len * 0.28f, y + len),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun buildParticles(theme: AppDecorationTheme): List<AmbientParticle> {
    val count = when (theme) {
        AppDecorationTheme.COLD_WINTER -> 28
        AppDecorationTheme.CHRISTMAS -> 24
        AppDecorationTheme.SAKURA_SPRING -> 18
        AppDecorationTheme.GOLDEN_FESTIVE, AppDecorationTheme.VINYL_LOFI -> 18
        AppDecorationTheme.MONSOON_RAIN -> 24
        else -> 0
    }
    val rng = Random(theme.ordinal * 7919 + 17)
    return List(count) { idx ->
        AmbientParticle(
            seedX = rng.nextFloat(),
            seedY = rng.nextFloat(),
            radiusDp = 1.4f + rng.nextFloat() * 2.2f,
            speed = 0.65f + rng.nextFloat() * 0.9f,
            drift = 0.6f + rng.nextFloat() * 1.1f,
            phase = rng.nextFloat() * (2f * PI.toFloat()),
            primaryColor = idx % 3 != 0,
        )
    }
}

private fun buildPaperGrainTile(isDark: Boolean): ImageBitmap {
    val size = 96
    val pixels = IntArray(size * size)
    val rng = Random(2026)
    val lightTone = if (isDark) Color(0xFFFFFFFF) else Color(0xFF4A3D2C)
    val darkTone = if (isDark) Color(0xFF000000) else Color(0xFF8C7960)
    for (i in pixels.indices) {
        val n = rng.nextFloat()
        pixels[i] = when {
            n < 0.22f -> darkTone.copy(alpha = 0.35f).toArgb()
            n > 0.85f -> lightTone.copy(alpha = 0.25f).toArgb()
            else -> Color.Transparent.toArgb()
        }
    }
    val androidBitmap = android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
    return androidBitmap.asImageBitmap()
}
