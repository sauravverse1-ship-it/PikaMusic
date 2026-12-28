/**
 * Pika Music cold-start splash intro.
 * Zero-allocation 120 FPS rendering on a deep maroon liquid-glass stage with
 * synchronized tactile VibrationEffect.Composition haptics.
 */
package com.nexamusic.music.ui.component

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import kotlin.math.pow

private val MaroonTop = Color(0xFF380915)
private val MaroonMid = Color(0xFF19040A)
private val MaroonBottom = Color(0xFF080204)
private val MaroonGlassGlow = Color(0xFFFF375F)
private val LogoInk = Color(0xFFFFF5F7)
private val PikaInk = Color(0xFFFF5C7F)
private val MusicInk = Color(0xFFFFF5F7)
private val TaglineInk = Color(0xFFFFC7D3)
private val WORDMARK = "Pika Music"
private val TAGLINE = "Music that moves with you."
private val RING_STARTS = floatArrayOf(460f, 620f)
private val LOGO_SOLID = SolidColor(LogoInk)

@Composable
fun NexaMusicIntro(onFinished: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
    val vibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()?.takeIf { it.hasVibrator() }
    }
    val clock = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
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
                    fireTactileBeat(vibrator, view, TactileBeat.MARK_RISE)
                }
                if (!pulsedRing1 && next >= RING_STARTS[0]) {
                    pulsedRing1 = true
                    fireTactileBeat(vibrator, view, TactileBeat.RING_PULSE)
                }
                if (!pulsedWord && next >= WORD_START_MS) {
                    pulsedWord = true
                    fireTactileBeat(vibrator, view, TactileBeat.WORD_SNAP)
                }
                if (!pulsedSettle && next >= TAGLINE_START_MS) {
                    pulsedSettle = true
                    fireTactileBeat(vibrator, view, TactileBeat.SETTLE_THUD)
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

    // Precompute cached brushes, layout metrics, and per-letter X positions whenever size changes
    // so every animation frame performs ZERO heap allocations for rock-solid 120 FPS pacing.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - easeIn(phase(clock.floatValue, MIN_HOLD_MS, TOTAL_MS))
            }
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(MaroonTop, MaroonMid, MaroonBottom),
                )
                val glowRadius = minOf(size.width, size.height) * 0.72f
                val glowCenter = Offset(size.width * 0.5f, size.height * 0.44f)
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        MaroonGlassGlow.copy(alpha = 0.28f),
                        MaroonTop.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = glowCenter,
                    radius = glowRadius,
                )
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent,
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val ringStroke = Stroke(width = 1.6.dp.toPx())
                val logoWidth = minOf(size.width * 0.46f, 196.dp.toPx())
                val logoHeight = logoWidth * (logoViewportHeight / logoViewportWidth)
                val wordSize = 46.sp.toPx()
                val taglineSize = 16.sp.toPx()
                val logoGap = 36.dp.toPx()
                val taglineGap = 6.dp.toPx()
                val totalHeight = logoHeight + logoGap + wordSize + taglineGap + taglineSize
                val centerX = size.width / 2f
                val logoTop = (size.height - totalHeight) / 2f
                val logoLeft = centerX - logoWidth / 2f
                val logoBottom = logoTop + logoHeight
                val logoCenterY = logoTop + logoHeight / 2f
                val wordTop = logoBottom + logoGap
                val wordBaseline = wordTop + wordSize * 0.88f
                val taglineBaseline = wordTop + wordSize + taglineGap + taglineSize * 0.82f
                val taglineRisePx = 8.dp.toPx()
                val letterGap = (-2).dp.toPx()
                val scaleX = logoWidth / logoViewportWidth
                val scaleY = logoHeight / logoViewportHeight
                val clipTopY = wordBaseline - wordSize * 1.05f
                val clipBottomY = wordBaseline + wordSize * 0.22f
                val pikaColorInt = PikaInk.toArgb()
                val musicColorInt = MusicInk.toArgb()
                val taglineColorInt = TaglineInk.toArgb()

                wordPaint.textSize = wordSize
                taglinePaint.textSize = taglineSize
                val charWidths = FloatArray(WORDMARK.length)
                var fullWidth = 0f
                for (i in WORDMARK.indices) {
                    val w = wordPaint.measureText(WORDMARK, i, i + 1)
                    charWidths[i] = w
                    fullWidth += w
                }
                fullWidth += letterGap * (WORDMARK.length - 1)
                val charX = FloatArray(WORDMARK.length)
                var cursorX = centerX - fullWidth / 2f
                for (i in WORDMARK.indices) {
                    charX[i] = cursorX
                    cursorX += charWidths[i] + letterGap
                }

                onDrawBehind {
                    // Static cached background layers (zero allocation per frame).
                    drawRect(brush = bgBrush)
                    drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                    drawRect(brush = sheenBrush)

                    val t = if (reducedMotion) TOTAL_MS - EXIT_MS else clock.floatValue
                    val exit = phase(t, MIN_HOLD_MS, TOTAL_MS)
                    val exitScale = 1f + 0.14f * easeIn(exit)
                    val exitAlpha = 1f - easeIn(exit)

                    // Subtle breathing ambient pulse synced with logo reveal.
                    val pulse = phase(t, LOGO_START_MS, TAGLINE_START_MS + 350f)
                    if (pulse > 0f) {
                        val pulseAlpha = (0.14f * kotlin.math.sin(pulse * Math.PI).toFloat() * exitAlpha).coerceAtLeast(0f)
                        if (pulseAlpha > 0.005f) {
                            drawCircle(
                                color = MaroonGlassGlow.copy(alpha = pulseAlpha),
                                radius = logoWidth * (0.55f + 0.35f * pulse),
                                center = Offset(centerX, logoCenterY),
                            )
                        }
                    }

                    withTransform({
                        scale(exitScale, exitScale, Offset(centerX, size.height / 2f))
                    }) {
                        // Crisp logo wipe + spring-like settle scale.
                        val wipe = easeOutCubic(phase(t, LOGO_START_MS, LOGO_START_MS + LOGO_WIPE_MS))
                        val logoScale = 0.90f + 0.10f * easeOutBack(phase(t, LOGO_START_MS, LOGO_SCALE_END_MS))
                        if (wipe > 0f) {
                            clipRect(
                                left = logoLeft,
                                top = logoBottom - logoHeight * wipe,
                                right = logoLeft + logoWidth,
                                bottom = logoBottom,
                            ) {
                                withTransform({
                                    scale(logoScale, logoScale, Offset(centerX, logoCenterY))
                                }) {
                                    withTransform({
                                        translate(logoLeft, logoTop)
                                        scale(scaleX, scaleY, Offset.Zero)
                                    }) {
                                        drawPath(logoPath, LOGO_SOLID)
                                    }
                                }
                            }
                        }

                        // Two fine expanding outline rings.
                        for (i in RING_STARTS.indices) {
                            val start = RING_STARTS[i]
                            if (t >= start) {
                                val p = phase(t, start, start + RING_DURATION_MS)
                                if (p < 1f) {
                                    val eased = easeOutCubic(p)
                                    drawCircle(
                                        color = LogoInk.copy(alpha = 0.42f * (1f - eased) * exitAlpha),
                                        radius = logoWidth * (0.65f + 1.55f * eased),
                                        center = Offset(centerX, logoCenterY),
                                        style = ringStroke,
                                    )
                                }
                            }
                        }

                        // Zero-allocation wordmark reveal via CharSequence slice drawText.
                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        for (i in WORDMARK.indices) {
                            val start = WORD_START_MS + i * LETTER_STAGGER_MS
                            val p = phase(t, start, start + LETTER_DURATION_MS)
                            if (p > 0f) {
                                val rise = (1f - easeOutCubic(p)) * wordSize * 1.1f
                                val x = charX[i]
                                wordPaint.color = if (i < 4) pikaColorInt else musicColorInt
                                wordPaint.alpha = (255f * p.coerceAtMost(1f) * exitAlpha).toInt().coerceIn(0, 255)
                                val save = nativeCanvas.save()
                                nativeCanvas.clipRect(x - 1f, clipTopY, x + charWidths[i] + 1f, clipBottomY)
                                nativeCanvas.drawText(WORDMARK, i, i + 1, x, wordBaseline + rise, wordPaint)
                                nativeCanvas.restoreToCount(save)
                            }
                        }

                        // Tagline glides upward cleanly.
                        val taglineP = phase(t, TAGLINE_START_MS, TAGLINE_START_MS + TAGLINE_DURATION_MS)
                        if (taglineP > 0f) {
                            val eased = easeOutCubic(taglineP)
                            taglinePaint.color = taglineColorInt
                            taglinePaint.alpha = (255f * eased * exitAlpha).toInt().coerceIn(0, 255)
                            nativeCanvas.drawText(
                                TAGLINE,
                                centerX,
                                taglineBaseline + taglineRisePx * (1f - eased),
                                taglinePaint,
                            )
                        }
                    }
                }
            },
    )
}

private enum class TactileBeat {
    MARK_RISE,
    RING_PULSE,
    WORD_SNAP,
    SETTLE_THUD,
}

private fun fireTactileBeat(vibrator: Vibrator?, view: View, beat: TactileBeat) {
    if (vibrator != null) {
        val played = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val comp = VibrationEffect.startComposition()
                when (beat) {
                    TactileBeat.MARK_RISE -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f)
                        } else {
                            comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.50f)
                        }
                    }
                    TactileBeat.RING_PULSE -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.45f)
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.70f, 55)
                    }
                    TactileBeat.WORD_SNAP -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                    }
                    TactileBeat.SETTLE_THUD -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.90f)
                        } else {
                            comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f)
                        }
                    }
                }
                vibrator.vibrate(comp.compose())
                true
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (ms, amp) = when (beat) {
                    TactileBeat.MARK_RISE -> 14L to 95
                    TactileBeat.RING_PULSE -> 18L to 135
                    TactileBeat.WORD_SNAP -> 22L to 180
                    TactileBeat.SETTLE_THUD -> 30L to 210
                }
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (played) return
    }
    runCatching {
        val code = when (beat) {
            TactileBeat.MARK_RISE -> HapticFeedbackConstants.CLOCK_TICK
            TactileBeat.RING_PULSE -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
            TactileBeat.WORD_SNAP -> HapticFeedbackConstants.CONTEXT_CLICK
            TactileBeat.SETTLE_THUD ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(code)
    }
}

private fun phase(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOutCubic(x: Float): Float = 1f - (1f - x).pow(3)
private fun easeIn(x: Float): Float = x * x * x
private fun easeOutBack(x: Float): Float {
    val c1 = 1.15f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}

// Brisk, responsive choreography (~1.65s total) so cold startup feels instant and silky.
private const val LOGO_START_MS = 90f
private const val LOGO_WIPE_MS = 500f
private const val LOGO_SCALE_END_MS = 820f
private const val RING_DURATION_MS = 820f
private const val WORD_START_MS = 520f
private const val LETTER_DURATION_MS = 380f
private const val LETTER_STAGGER_MS = 28f
private const val TAGLINE_START_MS = 880f
private const val TAGLINE_DURATION_MS = 380f
private const val MIN_HOLD_MS = 1_320f
private const val EXIT_MS = 320f
private const val TOTAL_MS = MIN_HOLD_MS + EXIT_MS
private const val REDUCED_HOLD_MS = 500f
private const val MAX_FRAME_STEP_MS = 32f
