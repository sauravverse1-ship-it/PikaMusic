/**
 * NexaMusic cold-start intro.
 * Uses the existing NexaMusic vector mark and exact original animation on a deep maroon glass background.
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import android.view.HapticFeedbackConstants
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import kotlin.math.pow

private val MaroonTop = Color(0xFF340914)
private val MaroonMid = Color(0xFF19040A)
private val MaroonBottom = Color(0xFF0A0204)
private val MaroonGlassGlow = Color(0xFFFF375F)
private val LogoInk = Color(0xFFFFF5F7)
private val NexaInk = Color(0xFFFF5C7F)
private val MusicInk = Color(0xFFFFF5F7)
private val TaglineInk = Color(0xFFFFC7D3)

@Composable
fun NexaMusicIntro(onFinished: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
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
            // Reduced motion: show the finished composition, hold briefly, then fade.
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
        var pulsedLogo = false
        var pulsedRing1 = false
        var pulsedWord = false
        var pulsedSettle = false
        while (clock.floatValue < TOTAL_MS) {
            val now = withFrameNanos { it }
            val delta = ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_STEP_MS)
            last = now
            val next = (clock.floatValue + delta).coerceAtMost(TOTAL_MS)
            clock.floatValue = next
            if (!reducedMotion) {
                if (!pulsedLogo && next >= LOGO_START_MS) {
                    pulsedLogo = true
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                }
                if (!pulsedRing1 && next >= RING_ONE_START_MS) {
                    pulsedRing1 = true
                    runCatching { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                }
                if (!pulsedWord && next >= WORD_START_MS) {
                    pulsedWord = true
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
                }
                if (!pulsedSettle && next >= TAGLINE_START_MS) {
                    pulsedSettle = true
                    runCatching {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        } else {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                    }
                }
            }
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

    val wordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        }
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
        // Deep maroon glass background with subtle crimson ambient bloom and diagonal glass sheen.
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(MaroonTop, MaroonMid, MaroonBottom),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    MaroonGlassGlow.copy(alpha = 0.24f),
                    MaroonTop.copy(alpha = 0.12f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = minOf(size.width, size.height) * 0.72f,
            ),
            radius = minOf(size.width, size.height) * 0.72f,
            center = Offset(size.width * 0.5f, size.height * 0.44f),
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.03f),
                    Color.Transparent,
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
        )

        val t = if (reducedMotion) TOTAL_MS - EXIT_MS else clock.floatValue
        val logoWidth = minOf(size.width * 0.48f, 200.dp.toPx())
        val logoHeight = logoWidth * (logoViewportHeight / logoViewportWidth)
        val wordSize = 46.sp.toPx()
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
            // Logo reveal: a clean bottom-to-top wipe with a gentle scale settle.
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
            listOf(RING_ONE_START_MS, RING_TWO_START_MS).forEach { start ->
                val p = phase(t, start, start + RING_DURATION_MS)
                if (p in 0f..1f && t >= start) {
                    drawCircle(
                        color = LogoInk.copy(alpha = 0.45f * (1f - p) * exitAlpha),
                        radius = logoWidth * (0.7f + 1.6f * easeOut(p)),
                        center = Offset(centerX, logoTop + logoHeight / 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }

            // Wordmark letters rise into their own clipped reveal windows.
            val letters = "Pika Music"
            val letterGap = (-2).dp.toPx()
            wordPaint.textSize = wordSize
            val widths = letters.map { wordPaint.measureText(it.toString()) }
            val fullWidth = widths.sum() + letterGap * (letters.length - 1)
            var x = centerX - fullWidth / 2f
            letters.forEachIndexed { index, char ->
                val start = WORD_START_MS + index * LETTER_STAGGER_MS
                val p = phase(t, start, start + LETTER_DURATION_MS)
                val charWidth = widths[index]
                if (p > 0f) {
                    val rise = (1f - easeOut(p)) * wordSize * 1.15f
                    wordPaint.color = (if (index < 4) NexaInk else MusicInk).toArgb()
                    val canvas = drawContext.canvas.nativeCanvas
                    val save = canvas.save()
                    canvas.clipRect(
                        x - 1f,
                        wordBaseline - wordSize * 1.05f,
                        x + charWidth + 1f,
                        wordBaseline + wordSize * 0.22f,
                    )
                    canvas.drawText(char.toString(), x, wordBaseline + rise, wordPaint)
                    canvas.restoreToCount(save)
                }
                x += charWidth + letterGap
            }

            // Tagline fades in and settles upward after the wordmark.
            val taglineP = phase(t, TAGLINE_START_MS, TAGLINE_START_MS + TAGLINE_DURATION_MS)
            if (taglineP > 0f) {
                taglinePaint.textSize = taglineSize
                taglinePaint.color = TaglineInk.toArgb()
                taglinePaint.alpha = (255f * easeOut(taglineP) * exitAlpha).toInt().coerceIn(0, 255)
                drawContext.canvas.nativeCanvas.drawText(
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

// Original animation choreography, paced briskly so cold startup stays fast (~1.85s total).
private const val LOGO_START_MS = 120f
private const val LOGO_WIPE_MS = 560f
private const val LOGO_SCALE_END_MS = 920f
private const val RING_ONE_START_MS = 520f
private const val RING_TWO_START_MS = 690f
private const val RING_DURATION_MS = 900f
private const val WORD_START_MS = 560f
private const val LETTER_DURATION_MS = 420f
private const val LETTER_STAGGER_MS = 32f
private const val TAGLINE_START_MS = 960f
private const val TAGLINE_DURATION_MS = 420f
private const val MIN_HOLD_MS = 1_500f
private const val EXIT_MS = 350f
private const val TOTAL_MS = MIN_HOLD_MS + EXIT_MS
private const val REDUCED_HOLD_MS = 550f
private const val MAX_FRAME_STEP_MS = 34f
