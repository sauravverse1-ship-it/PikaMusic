package com.nexamusic.music.ui.theme.comic

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * GPU-cached print texture engine for **PIKA MUSIC — COMIC UNIVERSE 2.0**.
 * Every texture is synthesized ONCE inside [drawWithCache] as a tiny repeating
 * [ImageShader] tile or cached [Path] so scrolling stays locked at 60/120 FPS.
 */

/** Vintage paper grain + micro ink stippling noise (single GPU draw call). */
fun Modifier.comicPaperGrain(
    inkColor: Color = PikaComicTokens.InkBlack,
    intensity: Float = 0.045f,
    tilePx: Int = 96,
): Modifier = drawWithCache {
    val alpha = intensity.coerceIn(0f, 0.25f)
    if (alpha <= 0.002f) {
        return@drawWithCache onDrawBehind { }
    }
    val bmp = Bitmap.createBitmap(tilePx, tilePx, Bitmap.Config.ARGB_8888)
    val rng = Random(4207)
    val baseRgb = inkColor.toArgb() and 0x00FFFFFF
    val pixels = IntArray(tilePx * tilePx)
    for (i in pixels.indices) {
        val roll = rng.nextFloat()
        if (roll < 0.22f) {
            val a = (roll / 0.22f * alpha * 255f).toInt().coerceIn(0, 64)
            pixels[i] = (a shl 24) or baseRgb
        } else if (roll > 0.94f) {
            // Tiny warm highlight fleck for authentic cotton rag stock
            val a = (((roll - 0.94f) / 0.06f) * alpha * 190f).toInt().coerceIn(0, 48)
            pixels[i] = (a shl 24) or 0x00FFFDF2
        }
    }
    bmp.setPixels(pixels, 0, tilePx, 0, 0, tilePx, tilePx)
    val brush = ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    onDrawBehind {
        drawRect(brush = brush)
    }
}

/** Classic 45° Japanese manga diagonal screentone line pattern (single GPU draw call). */
fun Modifier.comicScreentonePattern(
    lineColor: Color = PikaComicTokens.InkBlack.copy(alpha = 0.08f),
    spacingDp: Dp = 6.dp,
    strokeDp: Dp = 0.9.dp,
): Modifier = drawWithCache {
    val step = spacingDp.toPx().roundToInt().coerceAtLeast(5)
    val stroke = strokeDp.toPx().coerceAtLeast(0.8f)
    val bmp = Bitmap.createBitmap(step, step, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = lineColor.toArgb()
        strokeWidth = stroke
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.SQUARE
    }
    c.drawLine(-step.toFloat(), step.toFloat(), step.toFloat() * 2f, -step.toFloat() * 2f, p)
    c.drawLine(0f, step.toFloat(), step.toFloat(), 0f, p)
    c.drawLine(-step.toFloat(), 0f, 0f, -step.toFloat(), p)
    c.drawLine(0f, step.toFloat() * 2f, step.toFloat() * 2f, 0f, p)
    val brush = ShaderBrush(ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    onDrawBehind {
        drawRect(brush = brush)
    }
}

/**
 * Delicate organic topographic contour isolines drawn along the canvas background.
 * Pre-computed once per size change into a single [Path] — restrained editorial depth.
 */
fun Modifier.comicTopographicContours(
    lineColor: Color = PikaComicTokens.InkBlack.copy(alpha = 0.055f),
    lineCount: Int = 7,
    strokeDp: Dp = 0.9.dp,
    topOffsetFraction: Float = 0.06f,
    seed: Int = 11,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || lineCount <= 0) {
        return@drawWithCache onDrawBehind { }
    }
    val strokeWidth = strokeDp.toPx().coerceAtLeast(0.6f)
    val path = Path()
    val segs = 28
    val baseY = h * topOffsetFraction
    val spanY = h * 0.88f
    for (line in 0 until lineCount) {
        val t = line.toFloat() / lineCount.coerceAtLeast(1)
        val y0 = baseY + t * spanY
        val amp1 = (10f + (line % 3) * 8f) * density
        val amp2 = (5f + ((line + seed) % 4) * 4f) * density
        val phase1 = line * 0.85f + seed * 0.37f
        val phase2 = line * 1.45f
        for (i in 0..segs) {
            val u = i.toFloat() / segs
            val x = u * w
            val wave = sin((u * 2.1 * PI + phase1).toDouble()).toFloat() * amp1 +
                sin((u * 4.2 * PI + phase2).toDouble()).toFloat() * amp2
            val y = y0 + wave
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
    }
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    onDrawBehind {
        drawPath(path = path, color = lineColor, style = style)
    }
}

/** Print-press crop / registration marks placed delicately inside the four corners of a panel. */
fun Modifier.comicRegistrationTicks(
    color: Color = PikaComicTokens.InkBlack.copy(alpha = 0.48f),
    tickLengthDp: Dp = 8.dp,
    insetDp: Dp = 5.dp,
    strokeDp: Dp = 1.dp,
): Modifier = drawWithCache {
    val len = tickLengthDp.toPx()
    val inset = insetDp.toPx()
    val stroke = strokeDp.toPx().coerceAtLeast(1f)
    onDrawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        // Top-left
        drawLine(color, Offset(inset, inset), Offset(inset + len, inset), stroke)
        drawLine(color, Offset(inset, inset), Offset(inset, inset + len), stroke)
        // Top-right
        drawLine(color, Offset(w - inset - len, inset), Offset(w - inset, inset), stroke)
        drawLine(color, Offset(w - inset, inset), Offset(w - inset, inset + len), stroke)
        // Bottom-left
        drawLine(color, Offset(inset, h - inset), Offset(inset + len, h - inset), stroke)
        drawLine(color, Offset(inset, h - inset - len), Offset(inset, h - inset), stroke)
        // Bottom-right
        drawLine(color, Offset(w - inset - len, h - inset), Offset(w - inset, h - inset), stroke)
        drawLine(color, Offset(w - inset, h - inset - len), Offset(w - inset, h - inset), stroke)
    }
}

/** Vintage editorial double-hairline horizontal divider rule. */
fun Modifier.comicNewsprintRule(
    color: Color = PikaComicTokens.InkBlack.copy(alpha = 0.72f),
    gapDp: Dp = 2.5.dp,
): Modifier = drawWithCache {
    val gap = gapDp.toPx()
    val thick = 1.6.dp.toPx()
    val thin = 0.8.dp.toPx()
    onDrawBehind {
        drawLine(color, Offset(0f, thick * 0.5f), Offset(size.width, thick * 0.5f), thick)
        drawLine(color.copy(alpha = color.alpha * 0.65f), Offset(0f, thick + gap), Offset(size.width, thick + gap), thin)
    }
}

/**
 * Reusable comic cardstock texture for menus, sheets, settings groups, dialogs, and mini-player.
 * Combines GPU-cached cotton-paper grain with subtle 45° manga screentone line shading.
 */
fun Modifier.comicCardTexture(
    palette: PikaComicPalette,
    config: ComicUniverseConfig,
    scale: Float = 1f,
): Modifier {
    val grainAlpha = (0.04f + config.paperGrainIntensity * 0.08f) * scale * config.textureIntensity.coerceIn(0.15f, 1f) * 2.2f
    val toneAlpha = (0.025f + config.halftoneDensity * 0.045f) * scale * config.textureIntensity.coerceIn(0.15f, 1f) * 2.0f
    return this
        .comicPaperGrain(
            inkColor = palette.ink,
            intensity = grainAlpha.coerceIn(0.02f, 0.14f),
        )
        .comicScreentonePattern(
            lineColor = palette.ink.copy(alpha = toneAlpha.coerceIn(0.015f, 0.08f)),
            spacingDp = 7.dp,
            strokeDp = 0.75.dp,
        )
}

/**
 * Full-screen non-interactive **Comic & Manga Print Texture Overlay** rendered across the
 * entire app (Home, Library, Search, Explore, Settings, Album, Artist, Playlist) when
 * Pika Comic is enabled. All tiles are GPU-cached once via [drawWithCache].
 */
@androidx.compose.runtime.Composable
fun ComicAppTextureOverlay(
    modifier: Modifier = Modifier,
) {
    val palette = LocalPikaComicPalette.current
    val config = LocalComicConfig.current
    val libScale = config.libraryTextureScale.coerceIn(0.2f, 1.5f)
    val texBoost = config.textureIntensity.coerceIn(0.15f, 1.0f)
    val grainStrength = ((0.038f + config.paperGrainIntensity * 0.085f) * libScale * (0.65f + texBoost * 0.6f))
        .coerceIn(0.028f, 0.12f)
    val toneAlpha = ((0.035f + config.halftoneDensity * 0.06f) * libScale * (0.6f + texBoost * 0.6f))
        .coerceIn(0.025f, 0.09f)

    Box(
        modifier = modifier
            .fillMaxSize()
            // 1. Whole-screen vintage newsprint grain
            .comicPaperGrain(
                inkColor = palette.ink,
                intensity = grainStrength,
                tilePx = 112,
            )
            // 2. Optional subtle topographic print isolines
            .then(
                if (config.topographicVisible) {
                    Modifier.comicTopographicContours(
                        lineColor = palette.ink.copy(alpha = 0.045f * libScale),
                        lineCount = 6,
                    )
                } else {
                    Modifier
                }
            )
            // 3. Manga diagonal screentone corner wedges + Ben-Day edge fade (leaves center text crisp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val hatchColor = palette.ink.copy(alpha = toneAlpha)
                val accentDot = palette.red.copy(alpha = (toneAlpha * 0.65f).coerceAtMost(0.055f))
                val hatchPath = Path()
                val step = 11.dp.toPx()
                val wedge = (minOf(w, h) * 0.34f).coerceAtLeast(120f)
                // Top-right corner manga hatch wedge
                var d = 0f
                while (d < wedge) {
                    hatchPath.moveTo(w - d, 0f)
                    hatchPath.lineTo(w, d)
                    d += step
                }
                // Bottom-left corner manga hatch wedge
                d = 0f
                while (d < wedge) {
                    hatchPath.moveTo(0f, h - d)
                    hatchPath.lineTo(d, h)
                    d += step
                }
                // Tiny Ben-Day dots along top & bottom margins
                val dotStep = 14.dp.toPx()
                val dotRadius = (1.15.dp.toPx() * (0.7f + config.halftoneDensity)).coerceIn(0.8f, 2.2f)
                val topBand = h * 0.09f
                val bottomBand = h * 0.91f
                onDrawBehind {
                    drawPath(hatchPath, color = hatchColor, style = Stroke(width = 0.9.dp.toPx()))
                    // Subtle accent halftone dot band at very top & bottom edges
                    var y = dotStep * 0.5f
                    var row = 0
                    while (y < topBand) {
                        val fade = (1f - y / topBand).coerceIn(0f, 1f)
                        var x = if (row % 2 == 0) dotStep * 0.5f else dotStep
                        while (x < w) {
                            drawCircle(accentDot.copy(alpha = accentDot.alpha * fade), dotRadius * (0.55f + 0.45f * fade), Offset(x, y))
                            x += dotStep
                        }
                        y += dotStep
                        row++
                    }
                    y = bottomBand
                    row = 0
                    while (y < h) {
                        val fade = ((y - bottomBand) / (h - bottomBand).coerceAtLeast(1f)).coerceIn(0f, 1f)
                        var x = if (row % 2 == 0) dotStep * 0.5f else dotStep
                        while (x < w) {
                            drawCircle(hatchColor.copy(alpha = hatchColor.alpha * fade), dotRadius * (0.5f + 0.5f * fade), Offset(x, y))
                            x += dotStep
                        }
                        y += dotStep
                        row++
                    }
                }
            }
            // 4. Crisp print-press crop/registration marks inside outer screen corners
            .comicRegistrationTicks(
                color = palette.ink.copy(alpha = (0.20f + texBoost * 0.14f).coerceAtMost(0.36f)),
                tickLengthDp = 9.dp,
                insetDp = 8.dp,
                strokeDp = 1.dp,
            ),
    )
}
