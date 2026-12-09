/**
 * NexaMusic cold-start intro.
 * Uses the existing NexaMusic vector mark; no replacement artwork is generated.
 */
package com.nexamusic.music.ui.component

import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import kotlin.math.pow

internal val IntroBackgroundColor = Color(0xFFC9E4C8)
private val LogoInk = Color(0xFF222222)
private val NexaInk = Color(0xFF12382A)
private val MusicInk = Color(0xFF1A1A1A)
private val TaglineInk = Color(0xFF3D5A48)

private data class IntroLetterGlyph(
    val text: String,
    val width: Float,
    val argb: Int,
)

@Composable
fun NexaMusicIntro(onFinished: () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val clock = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            // Reduced motion: show the finished composition, hold for one second, then fade.
            var elapsed = 0f
            var last = withFrameNanos { it }
            while (elapsed < REDUCED_HOLD_MS) {
                val now = withFrameNanos { it }
                elapsed += ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_STEP_MS)
                last = now
            }
            clock.floatValue = MIN_HOLD_MS
        }
        var last = withFrameNanos { it }
        while (clock.floatValue < TOTAL_MS) {
            val now = withFrameNanos { it }
            val delta = ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_STEP_MS)
            last = now
            clock.floatValue = (clock.floatValue + delta).coerceAtMost(TOTAL_MS)
        }
        onFinished()
    }

    val logoVector = ImageVector.vectorResource(R.drawable.nexamusic_logo_mark)
    val logoPath = remember(logoVector) {
        Path().apply {
            logoVector.root.filterIsInstance<VectorPath>().forEach {
                addPath(it.pathData.toPath())
            }
        }
    }
    val logoViewportWidth = logoVector.viewportWidth
    val logoViewportHeight = logoVector.viewportHeight

    val density = LocalDensity.current
    val wordSizePx = with(density) { 46.sp.toPx() }
    val letterGapPx = with(density) { (-2).dp.toPx() }

    val wordPaint = remember(wordSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = wordSizePx
        }
    }
    val letterGlyphs = remember(wordPaint, wordSizePx) {
        val text = "Pika Music"
        val primaryArgb = NexaInk.toArgb()
        val secondaryArgb = MusicInk.toArgb()
        Array(text.length) { idx ->
            val glyph = text[idx].toString()
            IntroLetterGlyph(
                text = glyph,
                width = wordPaint.measureText(glyph),
                argb = if (idx < 4) primaryArgb else secondaryArgb,
            )
        }
    }
    val fullWordWidth = remember(letterGlyphs, letterGapPx) {
        var total = 0f
        for (i in letterGlyphs.indices) {
            total += letterGlyphs[i].width
        }
        total + letterGapPx * (letterGlyphs.size - 1)
    }
    val taglinePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
    }

    Canvas(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = 1f - easeIn(phase(clock.floatValue, MIN_HOLD_MS, TOTAL_MS))
        },
    ) {
        drawRect(IntroBackgroundColor)

        val t = if (reducedMotion) TOTAL_MS - EXIT_MS else clock.floatValue
        val logoWidth = minOf(size.width * 0.48f, 200.dp.toPx())
        val logoHeight = logoWidth * (logoViewportHeight / logoViewportWidth)
        val wordSize = wordSizePx
        val taglineSize = 16.sp.toPx()
        val logoGap = 40.dp.toPx()
        val taglineGap = 6.dp.toPx()
        val totalHeight = logoHeight + logoGap + wordSize + taglineGap + taglineSize
        val centerX = size.width / 2f
        val logoTop = (size.height - totalHeight) / 2f
        val logoLeft = centerX - logoWidth / 2f
        val logoBottom = logoTop + logoHeight
        val wordTop = logoBottom + logoGap
        val wordBaseline = wordTop + wordSize * 0.88f
        val taglineBaseline = wordTop + wordSize + taglineGap + taglineSize * 0.82f

        val exit = phase(t, MIN_HOLD_MS, TOTAL_MS)
        val exitScale = 1f + 0.18f * easeIn(exit)
        val exitAlpha = 1f - easeIn(exit)

        withTransform({
            scale(exitScale, exitScale, Offset(centerX, size.height / 2f))
        }) {
            // Logo reveal: immediate bottom-to-top wipe with a gentle scale settle.
            val wipe = phase(t, LOGO_START_MS, LOGO_START_MS + LOGO_WIPE_MS)
            val logoScale = 0.94f + 0.06f * easeOut(phase(t, LOGO_START_MS, LOGO_SCALE_END_MS))
            val visibleTop = logoBottom - logoHeight * wipe
            if (wipe > 0f) {
                clipRect(
                    left = logoLeft,
                    top = visibleTop,
                    right = logoLeft + logoWidth,
                    bottom = logoBottom,
                ) {
                    withTransform({
                        scale(logoScale, logoScale, Offset(centerX, logoTop + logoHeight / 2f))
                    }) {
                        withTransform({
                            // Place the viewport first, then scale its contents.
                            // Reversing these operations scales the translation too,
                            // shifting the visible mark toward the left edge.
                            translate(logoLeft, logoTop)
                            scale(
                                logoWidth / logoViewportWidth,
                                logoHeight / logoViewportHeight,
                                Offset.Zero,
                            )
                        }) {
                            drawPath(logoPath, SolidColor(LogoInk))
                        }
                    }
                }
            }

            // Two fine outline rings radiate from the logo's centre.
            if (t >= RING_ONE_START_MS) {
                val p1 = phase(t, RING_ONE_START_MS, RING_ONE_START_MS + RING_DURATION_MS)
                if (p1 in 0f..1f) {
                    drawCircle(
                        color = LogoInk.copy(alpha = 0.55f * (1f - p1) * exitAlpha),
                        radius = logoWidth * (0.7f + 1.6f * easeOut(p1)),
                        center = Offset(centerX, logoTop + logoHeight / 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
            if (t >= RING_TWO_START_MS) {
                val p2 = phase(t, RING_TWO_START_MS, RING_TWO_START_MS + RING_DURATION_MS)
                if (p2 in 0f..1f) {
                    drawCircle(
                        color = LogoInk.copy(alpha = 0.55f * (1f - p2) * exitAlpha),
                        radius = logoWidth * (0.7f + 1.6f * easeOut(p2)),
                        center = Offset(centerX, logoTop + logoHeight / 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }

            // Wordmark letters rise into their own clipped reveal windows without per-frame allocations.
            var x = centerX - fullWordWidth / 2f
            val nativeCanvas = drawContext.canvas.nativeCanvas
            val clipTop = wordBaseline - wordSize * 1.05f
            val clipBottom = wordBaseline + wordSize * 0.22f
            for (index in letterGlyphs.indices) {
                val glyph = letterGlyphs[index]
                val start = WORD_START_MS + index * LETTER_STAGGER_MS
                val p = phase(t, start, start + LETTER_DURATION_MS)
                if (p > 0f) {
                    val rise = (1f - easeOut(p)) * wordSize * 1.15f
                    wordPaint.color = glyph.argb
                    val save = nativeCanvas.save()
                    nativeCanvas.clipRect(
                        x - 1f,
                        clipTop,
                        x + glyph.width + 1f,
                        clipBottom,
                    )
                    nativeCanvas.drawText(glyph.text, x, wordBaseline + rise, wordPaint)
                    nativeCanvas.restoreToCount(save)
                }
                x += glyph.width + letterGapPx
            }

            // Tagline fades in and settles upward after the wordmark.
            val taglineP = phase(t, TAGLINE_START_MS, TAGLINE_START_MS + TAGLINE_DURATION_MS)
            if (taglineP > 0f) {
                taglinePaint.textSize = taglineSize
                taglinePaint.color = TaglineInk.toArgb()
                taglinePaint.alpha = (255f * easeOut(taglineP) * exitAlpha).toInt().coerceIn(0, 255)
                nativeCanvas.drawText(
                    "Music that moves with you.",
                    centerX,
                    taglineBaseline + 8.dp.toPx() * (1f - easeOut(taglineP)),
                    taglinePaint,
                )
            }

        }

    }
}

private fun phase(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOut(x: Float): Float = 1f - (1f - x).pow(3)
private fun easeIn(x: Float): Float = x * x * x

private const val LOGO_START_MS = 0f
private const val LOGO_WIPE_MS = 480f
private const val LOGO_SCALE_END_MS = 650f
private const val RING_ONE_START_MS = 260f
private const val RING_TWO_START_MS = 400f
private const val RING_DURATION_MS = 750f
private const val WORD_START_MS = 280f
private const val LETTER_DURATION_MS = 380f
private const val LETTER_STAGGER_MS = 22f
private const val TAGLINE_START_MS = 560f
private const val TAGLINE_DURATION_MS = 360f
private const val MIN_HOLD_MS = 1_050f
private const val EXIT_MS = 280f
private const val TOTAL_MS = MIN_HOLD_MS + EXIT_MS
private const val REDUCED_HOLD_MS = 450f
private const val MAX_FRAME_STEP_MS = 64f
