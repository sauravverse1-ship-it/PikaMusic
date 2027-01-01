/**
 * Pika Music cold-start splash intro — BMW M-Series Ignition Edition.
 * Zero-allocation 120 FPS cockpit rendering: carbon-fiber weave, START/STOP ignition
 * pulse, twin Angel-Eye LED halos, sweeping M-stripes, live RPM tachometer rev sweep
 * with shift-light LEDs, and OEM-proof synchronized tactile engine-start waveforms.
 */
package com.nexamusic.music.ui.component

import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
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
import com.nexamusic.music.ui.theme.appVibrator
import com.nexamusic.music.ui.theme.drawRacingBmwCoupe
import com.nexamusic.music.ui.theme.playOneShotHaptic
import com.nexamusic.music.ui.theme.playWaveformHaptic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val CockpitObsidian = Color(0xFF07090F)
private val CockpitDeep = Color(0xFF0C111C)
private val CockpitFloor = Color(0xFF04060A)
private val BmwBlue = Color(0xFF1C69D4)
private val BmwCyan = Color(0xFF56B4FF)
private val BmwViolet = Color(0xFF2D2B88)
private val BmwRed = Color(0xFFE7222E)
private val BmwAmber = Color(0xFFFFB020)
private val LedWhite = Color(0xFFF4F7FC)
private val SilverInk = Color(0xFF9FB2CE)
private val TickDim = Color(0xFF2A3548)
private val ShiftLedColors = arrayOf(
    Color(0xFF3892FF),
    Color(0xFF56B4FF),
    Color(0xFFFFD166),
    Color(0xFFFF7A29),
    Color(0xFFE7222E),
)

private const val WORDMARK = "Pika Music"
private const val TAGLINE = "SHEER LISTENING PLEASURE"
private const val START_LABEL = "ENGINE START"

// Extra-strong tactile BMW engine-start waveform segments (delay/on ms, amplitude 0..255).
private val START_CLICK_TIMINGS = longArrayOf(0L, 26L, 28L, 30L)
private val START_CLICK_AMPS = intArrayOf(0, 255, 0, 215)

private val CRANK_TIMINGS = longArrayOf(0L, 52L, 30L, 58L, 28L, 64L, 24L, 78L)
private val CRANK_AMPS = intArrayOf(0, 210, 0, 235, 0, 250, 0, 255)

private val IGNITION_REV_TIMINGS = longArrayOf(
    0L, 110L, 18L, 68L, 16L, 62L, 14L, 58L, 14L, 56L, 12L, 58L, 12L, 66L, 10L, 84L,
)
private val IGNITION_REV_AMPS = intArrayOf(
    0, 255, 80, 240, 100, 248, 120, 255, 130, 255, 145, 255, 160, 255, 140, 255,
)

private val REDLINE_SHIFT_TIMINGS = longArrayOf(0L, 42L, 28L, 64L)
private val REDLINE_SHIFT_AMPS = intArrayOf(0, 255, 0, 255)

private val IDLE_SETTLE_TIMINGS = longArrayOf(0L, 38L, 42L, 30L, 48L, 22L)
private val IDLE_SETTLE_AMPS = intArrayOf(0, 185, 0, 140, 0, 95)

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
    val vibrator = remember(context) { context.appVibrator() }
    val clock = remember { mutableFloatStateOf(0f) }

    DisposableEffect(vibrator) {
        onDispose { runCatching { vibrator?.cancel() } }
    }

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
        var firedStart = false
        var firedCrank = false
        var firedIgnition = false
        var firedRedline = false
        var firedSettle = false
        while (clock.floatValue < TOTAL_MS) {
            val now = withFrameNanos { it }
            val delta = ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_STEP_MS)
            last = now
            val next = (clock.floatValue + delta).coerceAtMost(TOTAL_MS)
            clock.floatValue = next
            if (!reducedMotion) {
                if (!firedStart && next >= START_BUTTON_MS) {
                    firedStart = true
                    if (!playWaveformHaptic(vibrator, START_CLICK_TIMINGS, START_CLICK_AMPS)) {
                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
                    }
                }
                if (!firedCrank && next >= CRANK_MS) {
                    firedCrank = true
                    if (!playWaveformHaptic(vibrator, CRANK_TIMINGS, CRANK_AMPS)) {
                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
                    }
                }
                if (!firedIgnition && next >= IGNITION_MS) {
                    firedIgnition = true
                    if (!playWaveformHaptic(vibrator, IGNITION_REV_TIMINGS, IGNITION_REV_AMPS)) {
                        playOneShotHaptic(vibrator, 65L, 255)
                    }
                }
                if (!firedRedline && next >= REDLINE_MS) {
                    firedRedline = true
                    if (!playWaveformHaptic(vibrator, REDLINE_SHIFT_TIMINGS, REDLINE_SHIFT_AMPS)) {
                        runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
                    }
                }
                if (!firedSettle && next >= IDLE_MS) {
                    firedSettle = true
                    playWaveformHaptic(vibrator, IDLE_SETTLE_TIMINGS, IDLE_SETTLE_AMPS)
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
    val carbonBrush = remember {
        ShaderBrush(ImageShader(buildCarbonFiberTile(), TileMode.Repeated, TileMode.Repeated))
    }
    val bmwCarBitmap = remember(context) {
        runCatching {
            android.graphics.BitmapFactory.decodeResource(
                context.resources,
                R.drawable.bmw_m_overlay_car,
            )?.asImageBitmap()
        }.getOrNull()
    }

    val wordPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif-black", Typeface.ITALIC)
        }
    }
    val taglinePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            letterSpacing = 0.24f
        }
    }
    val microPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
            letterSpacing = 0.16f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                runCatching { vibrator?.cancel() }
                onFinished()
            }
            .graphicsLayer {
                alpha = 1f - easeIn(phase(clock.floatValue, MIN_HOLD_MS, TOTAL_MS))
            }
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(CockpitObsidian, CockpitDeep, CockpitFloor),
                )
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val dialCy = h * 0.43f
                val dialRadius = minOf(w * 0.36f, 152.dp.toPx())
                val coronaGlowRadius = dialRadius * 1.95f
                val coronaBrush = Brush.radialGradient(
                    colors = listOf(
                        BmwBlue.copy(alpha = 0.26f),
                        BmwViolet.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, dialCy),
                    radius = coronaGlowRadius,
                )
                val redlineFlashBrush = Brush.radialGradient(
                    colors = listOf(
                        BmwRed.copy(alpha = 0.32f),
                        BmwRed.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, dialCy),
                    radius = dialRadius * 1.85f,
                )
                val tachBrush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.0f to BmwBlue,
                        0.45f to BmwCyan,
                        0.72f to BmwAmber,
                        1.0f to BmwRed,
                    ),
                    center = Offset(cx, dialCy),
                )
                val dialStroke = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                val trackStroke = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                val angelStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                val haloStroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                val startRingStroke = Stroke(width = 2.dp.toPx())
                val needleStroke = 3.2.dp.toPx()

                val arcTopLeft = Offset(cx - dialRadius, dialCy - dialRadius)
                val arcSize = Size(dialRadius * 2f, dialRadius * 2f)

                // Precompute 25 tachometer tick endpoints (zero allocation in draw loop).
                val tickCount = 24
                val tickInnerX = FloatArray(tickCount + 1)
                val tickInnerY = FloatArray(tickCount + 1)
                val tickOuterX = FloatArray(tickCount + 1)
                val tickOuterY = FloatArray(tickCount + 1)
                val outerR = dialRadius - 11.dp.toPx()
                val majorInnerR = dialRadius - 23.dp.toPx()
                val minorInnerR = dialRadius - 18.dp.toPx()
                for (i in 0..tickCount) {
                    val deg = 145f + (250f * i / tickCount)
                    val rad = deg * (PI.toFloat() / 180f)
                    val innerR = if (i % 4 == 0) majorInnerR else minorInnerR
                    val c = cos(rad)
                    val s = sin(rad)
                    tickInnerX[i] = cx + c * innerR
                    tickInnerY[i] = dialCy + s * innerR
                    tickOuterX[i] = cx + c * outerR
                    tickOuterY[i] = dialCy + s * outerR
                }

                // Twin Angel-Eye DRL hexagon arc paths positioned flanking the center crest.
                val eyeRadius = dialRadius * 0.25f
                val eyeOffsetX = dialRadius * 0.56f
                val eyeCy = dialCy + dialRadius * 0.03f
                val leftEyePath = buildAngelEyeArcPath(cx - eyeOffsetX, eyeCy, eyeRadius)
                val rightEyePath = buildAngelEyeArcPath(cx + eyeOffsetX, eyeCy, eyeRadius)

                // Slanted BMW M-Power tri-stripe geometry.
                val stripeW = 14.dp.toPx()
                val stripeGap = 4.dp.toPx()
                val stripeSkew = 24.dp.toPx()
                val stripeH = 88.dp.toPx()
                val stripeCenterY = dialCy + dialRadius * 0.80f
                val mBluePath = buildSlantedStripe(cx - (stripeW + stripeGap) * 1.5f, stripeCenterY, stripeW, stripeH, stripeSkew)
                val mVioletPath = buildSlantedStripe(cx - stripeW * 0.5f, stripeCenterY, stripeW, stripeH, stripeSkew)
                val mRedPath = buildSlantedStripe(cx + stripeW * 0.5f + stripeGap, stripeCenterY, stripeW, stripeH, stripeSkew)

                // Pika Music logo mark inside center dial.
                val logoW = dialRadius * 0.62f
                val logoH = logoW * (logoViewportHeight / logoViewportWidth)
                val logoLeft = cx - logoW / 2f
                val logoTop = dialCy - logoH * 0.56f
                val logoScaleX = logoW / logoViewportWidth
                val logoScaleY = logoH / logoViewportHeight

                // Wordmark & tagline metrics.
                val wordSize = 40.sp.toPx()
                val taglineSize = 11.5.sp.toPx()
                val microSize = 9.5.sp.toPx()
                val wordBaseline = dialCy + dialRadius * 1.16f
                val taglineBaseline = wordBaseline + 26.dp.toPx()
                val startLabelBaseline = dialCy + dialRadius * 0.56f
                val letterGap = (-1.5).dp.toPx()
                wordPaint.textSize = wordSize
                taglinePaint.textSize = taglineSize
                microPaint.textSize = microSize

                val charWidths = FloatArray(WORDMARK.length)
                var fullWidth = 0f
                for (i in WORDMARK.indices) {
                    val cw = wordPaint.measureText(WORDMARK, i, i + 1)
                    charWidths[i] = cw
                    fullWidth += cw
                }
                fullWidth += letterGap * (WORDMARK.length - 1)
                val charX = FloatArray(WORDMARK.length)
                var cursorX = cx - fullWidth / 2f
                for (i in WORDMARK.indices) {
                    charX[i] = cursorX
                    cursorX += charWidths[i] + letterGap
                }
                val clipTopY = wordBaseline - wordSize * 1.05f
                val clipBottomY = wordBaseline + wordSize * 0.25f

                val blueInt = BmwCyan.toArgb()
                val whiteInt = LedWhite.toArgb()
                val silverInt = SilverInk.toArgb()
                val redInt = BmwRed.toArgb()

                onDrawBehind {
                    // Static obsidian + GPU carbon fiber twill weave backdrop.
                    drawRect(brush = bgBrush)
                    drawRect(brush = carbonBrush, alpha = 0.22f)
                    drawCircle(brush = coronaBrush, radius = coronaGlowRadius, center = Offset(cx, dialCy))

                    val t = if (reducedMotion) IDLE_MS else clock.floatValue
                    val exit = phase(t, MIN_HOLD_MS, TOTAL_MS)
                    val exitScale = 1f + 0.12f * easeIn(exit)
                    val exitAlpha = 1f - easeIn(exit)

                    // Compute smooth RPM needle fraction: 0 -> redline 0.96 -> slight bounce -> idle 0.16.
                    val revUp = easeOutCubic(phase(t, IGNITION_MS - 120f, REDLINE_MS))
                    val revSettle = easeOutCubic(phase(t, REDLINE_MS + 90f, IDLE_MS + 260f))
                    val idleJitter = if (t > IDLE_MS) sin(t * 0.032f) * 0.008f else 0f
                    val rpmFraction = (revUp * 0.97f - revSettle * 0.81f + idleJitter).coerceIn(0f, 1f)

                    // Redline shift glow flash when hitting peak RPM.
                    val redFlash = sin(phase(t, REDLINE_MS - 90f, REDLINE_MS + 240f) * PI).toFloat().coerceAtLeast(0f)
                    if (redFlash > 0.01f) {
                        drawCircle(
                            brush = redlineFlashBrush,
                            radius = dialRadius * (1.2f + 0.5f * redFlash),
                            center = Offset(cx, dialCy),
                            alpha = redFlash * exitAlpha,
                        )
                    }

                    withTransform({
                        scale(exitScale, exitScale, Offset(cx, h * 0.5f))
                    }) {
                        // Phase 1: Expanding ignition START/STOP ring pulse.
                        val btnP = phase(t, START_BUTTON_MS, IGNITION_MS + 220f)
                        if (btnP > 0f && btnP < 1f) {
                            val r = dialRadius * (0.28f + 0.92f * easeOutCubic(btnP))
                            drawCircle(
                                color = BmwRed.copy(alpha = 0.65f * (1f - btnP) * exitAlpha),
                                radius = r,
                                center = Offset(cx, dialCy),
                                style = startRingStroke,
                            )
                            drawCircle(
                                color = BmwCyan.copy(alpha = 0.35f * (1f - btnP) * exitAlpha),
                                radius = r * 0.84f,
                                center = Offset(cx, dialCy),
                                style = startRingStroke,
                            )
                        }

                        // Tachometer arc track.
                        val dialAlpha = easeOutCubic(phase(t, CRANK_MS - 80f, CRANK_MS + 260f)) * exitAlpha
                        if (dialAlpha > 0.01f) {
                            drawArc(
                                color = TickDim.copy(alpha = 0.72f * dialAlpha),
                                startAngle = 145f,
                                sweepAngle = 250f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = trackStroke,
                            )
                            // Redline arc warning strip (last 22%).
                            drawArc(
                                color = BmwRed.copy(alpha = (0.36f + redFlash * 0.55f) * dialAlpha),
                                startAngle = 340f,
                                sweepAngle = 55f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                            // Active revving sweep arc.
                            val sweep = (250f * rpmFraction).coerceAtLeast(0f)
                            if (sweep > 1f) {
                                drawArc(
                                    brush = tachBrush,
                                    startAngle = 145f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    alpha = dialAlpha,
                                    style = dialStroke,
                                )
                            }

                            // Precomputed RPM graduation ticks.
                            for (i in 0..tickCount) {
                                val frac = i / tickCount.toFloat()
                                val lit = frac <= rpmFraction + 0.02f
                                val major = i % 4 == 0
                                val color = when {
                                    frac >= 0.78f -> if (lit) BmwRed else BmwRed.copy(alpha = 0.35f)
                                    lit -> if (major) LedWhite else BmwCyan
                                    else -> TickDim
                                }
                                drawLine(
                                    color = color.copy(alpha = dialAlpha * if (lit) 0.96f else 0.55f),
                                    start = Offset(tickInnerX[i], tickInnerY[i]),
                                    end = Offset(tickOuterX[i], tickOuterY[i]),
                                    strokeWidth = if (major) 2.2.dp.toPx() else 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }

                            // 5 Sequential M Shift-Light LEDs crowning the dial.
                            val ledSpacing = 13.dp.toPx()
                            val ledY = dialCy - dialRadius - 14.dp.toPx()
                            val ledStartX = cx - ledSpacing * 2f
                            for (i in 0..4) {
                                val threshold = 0.35f + i * 0.13f
                                val on = rpmFraction >= threshold
                                val ledX = ledStartX + i * ledSpacing
                                val ledColor = ShiftLedColors[i]
                                if (on) {
                                    drawCircle(
                                        color = ledColor.copy(alpha = 0.38f * dialAlpha),
                                        radius = 6.5.dp.toPx(),
                                        center = Offset(ledX, ledY),
                                    )
                                }
                                drawRoundRect(
                                    color = if (on) ledColor.copy(alpha = dialAlpha) else TickDim.copy(alpha = 0.55f * dialAlpha),
                                    topLeft = Offset(ledX - 3.5.dp.toPx(), ledY - 2.2.dp.toPx()),
                                    size = Size(7.dp.toPx(), 4.4.dp.toPx()),
                                    cornerRadius = CornerRadius(2.dp.toPx()),
                                )
                            }

                            // Glowing animated tachometer needle.
                            val needleDeg = 145f + 250f * rpmFraction
                            val needleRad = needleDeg * (PI.toFloat() / 180f)
                            val nx = cx + cos(needleRad) * (dialRadius - 6.dp.toPx())
                            val ny = dialCy + sin(needleRad) * (dialRadius - 6.dp.toPx())
                            val bx = cx + cos(needleRad) * (dialRadius * 0.44f)
                            val by = dialCy + sin(needleRad) * (dialRadius * 0.44f)
                            drawLine(
                                color = (if (rpmFraction > 0.78f) BmwRed else BmwCyan).copy(alpha = 0.45f * dialAlpha),
                                start = Offset(bx, by),
                                end = Offset(nx, ny),
                                strokeWidth = needleStroke * 2.5f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = BmwRed.copy(alpha = dialAlpha),
                                start = Offset(bx, by),
                                end = Offset(nx, ny),
                                strokeWidth = needleStroke,
                                cap = StrokeCap.Round,
                            )
                        }

                        // Twin Angel-Eye DRL Corona Halos powering on around the center emblem.
                        val eyeAlpha = easeOutCubic(phase(t, CRANK_MS, IGNITION_MS + 180f)) * exitAlpha
                        if (eyeAlpha > 0.01f) {
                            val haloAlpha = (0.24f + 0.14f * redFlash) * eyeAlpha
                            drawPath(leftEyePath, BmwCyan.copy(alpha = haloAlpha), style = haloStroke)
                            drawPath(rightEyePath, BmwCyan.copy(alpha = haloAlpha), style = haloStroke)
                            drawPath(leftEyePath, LedWhite.copy(alpha = 0.92f * eyeAlpha), style = angelStroke)
                            drawPath(rightEyePath, LedWhite.copy(alpha = 0.92f * eyeAlpha), style = angelStroke)
                        }

                        // Center Pika Music logo mark with spring settle.
                        val logoP = easeOutBack(phase(t, START_BUTTON_MS, IGNITION_MS + 160f))
                        if (logoP > 0f) {
                            val s = (0.82f + 0.18f * logoP)
                            withTransform({
                                scale(s, s, Offset(cx, dialCy))
                                translate(logoLeft, logoTop)
                                scale(logoScaleX, logoScaleY, Offset.Zero)
                            }) {
                                drawPath(logoPath, color = LedWhite.copy(alpha = logoP.coerceIn(0f, 1f) * exitAlpha))
                            }
                        }

                        // Subtle slanted BMW M-Power Tri-Stripe slash beneath dial.
                        val stripeP = easeOutCubic(phase(t, IGNITION_MS - 60f, IDLE_MS + 60f))
                        if (stripeP > 0f) {
                            clipRect(
                                left = cx - 90.dp.toPx(),
                                top = stripeCenterY - stripeH * 0.5f,
                                right = cx - 90.dp.toPx() + 180.dp.toPx() * stripeP,
                                bottom = stripeCenterY + stripeH * 0.5f,
                            ) {
                                val sa = 0.95f * exitAlpha
                                drawPath(mBluePath, BmwBlue.copy(alpha = sa))
                                drawPath(mVioletPath, BmwViolet.copy(alpha = sa))
                                drawPath(mRedPath, BmwRed.copy(alpha = sa))
                            }
                        }

                        val nativeCanvas = drawContext.canvas.nativeCanvas
                        // Brief "ENGINE START" ignition indicator inside lower dial arc.
                        val labelFadeIn = easeOutCubic(phase(t, START_BUTTON_MS, CRANK_MS + 80f))
                        val labelFadeOut = 1f - phase(t, IDLE_MS - 120f, IDLE_MS + 180f)
                        val startAlpha = (labelFadeIn * labelFadeOut * exitAlpha).coerceIn(0f, 1f)
                        if (startAlpha > 0.01f) {
                            microPaint.color = if (t < IGNITION_MS) redInt else blueInt
                            microPaint.alpha = (startAlpha * 230f).toInt()
                            nativeCanvas.drawText(START_LABEL, cx, startLabelBaseline, microPaint)
                        }

                        // Wordmark reveal: Motorsport Italic finish.
                        for (i in WORDMARK.indices) {
                            val start = WORD_START_MS + i * LETTER_STAGGER_MS
                            val p = phase(t, start, start + LETTER_DURATION_MS)
                            if (p > 0f) {
                                val rise = (1f - easeOutCubic(p)) * wordSize * 0.9f
                                val x = charX[i]
                                wordPaint.color = if (i < 4) blueInt else whiteInt
                                wordPaint.alpha = (255f * p.coerceAtMost(1f) * exitAlpha).toInt().coerceIn(0, 255)
                                val save = nativeCanvas.save()
                                nativeCanvas.clipRect(x - 4f, clipTopY, x + charWidths[i] + 10f, clipBottomY)
                                nativeCanvas.drawText(WORDMARK, i, i + 1, x, wordBaseline + rise, wordPaint)
                                nativeCanvas.restoreToCount(save)
                            }
                        }

                        // Tagline glides upward cleanly.
                        val tagP = phase(t, TAGLINE_START_MS, TAGLINE_START_MS + 360f)
                        if (tagP > 0f) {
                            val eased = easeOutCubic(tagP)
                            taglinePaint.color = silverInt
                            taglinePaint.alpha = (220f * eased * exitAlpha).toInt().coerceIn(0, 255)
                            nativeCanvas.drawText(
                                TAGLINE,
                                cx,
                                taglineBaseline + 6.dp.toPx() * (1f - eased),
                                taglinePaint,
                            )
                        }

                        // Sleek racing BMW M coupe launching across a lit highway strip below the tagline!
                        val driveP = phase(t, CRANK_MS, TOTAL_MS - 60f)
                        if (driveP > 0f) {
                            val roadY = taglineBaseline + 56.dp.toPx()
                            val roadAlpha = easeOutCubic(phase(t, CRANK_MS, IGNITION_MS)) * exitAlpha
                            // Dark asphalt sheen line + streaking dashed highway marks
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, BmwBlue.copy(alpha = 0.55f * roadAlpha), Color.Transparent),
                                ),
                                start = Offset(0f, roadY),
                                end = Offset(w, roadY),
                                strokeWidth = 1.6.dp.toPx(),
                            )
                            val dashStep = 34.dp.toPx()
                            val dashScroll = (t * 0.45f) % dashStep
                            var dx = -dashScroll
                            while (dx < w + dashStep) {
                                drawLine(
                                    color = LedWhite.copy(alpha = 0.24f * roadAlpha),
                                    start = Offset(dx, roadY + 4.dp.toPx()),
                                    end = Offset(dx + 14.dp.toPx(), roadY + 4.dp.toPx()),
                                    strokeWidth = 1.1.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                dx += dashStep
                            }
                            // Photorealistic BMW M4 Competition launching across the lit highway strip!
                            val accel = driveP * driveP * (3f - 2f * driveP)
                            val bmp = bmwCarBitmap
                            if (bmp != null) {
                                val drawW = (w * 0.90f).toInt().coerceAtLeast(1)
                                val drawH = (drawW * (bmp.height.toFloat() / bmp.width.toFloat())).toInt().coerceAtLeast(1)
                                val carLeft = -drawW * 0.92f + (w + drawW * 1.12f) * accel
                                val carTop = roadY - drawH * 0.84f
                                // Subtle road reflection glow beneath the tires.
                                drawOval(
                                    color = BmwBlue.copy(alpha = 0.24f * roadAlpha),
                                    topLeft = Offset(carLeft + drawW * 0.14f, roadY - 6.dp.toPx()),
                                    size = Size(drawW * 0.72f, 12.dp.toPx()),
                                )
                                drawImage(
                                    image = bmp,
                                    dstOffset = IntOffset(carLeft.toInt(), carTop.toInt()),
                                    dstSize = IntSize(drawW, drawH),
                                    alpha = (roadAlpha * (0.85f + 0.15f * redFlash)).coerceIn(0f, 1f),
                                    blendMode = BlendMode.Screen,
                                )
                            } else {
                                val carX = -95.dp.toPx() + (w + 190.dp.toPx()) * accel
                                drawRacingBmwCoupe(
                                    centerX = carX,
                                    roadY = roadY,
                                    scale = 1.05.dp.toPx(),
                                    wheelDeg = driveP * 2520f,
                                    alpha = roadAlpha,
                                    flipX = false,
                                    exhaustBoost = (0.35f + rpmFraction * 0.9f).coerceIn(0f, 1.2f),
                                )
                            }
                        }
                    }
                }
            },
    )
}

private fun buildAngelEyeArcPath(cx: Float, cy: Float, r: Float): Path = Path().apply {
    // Crisp iconic BMW hexagonal lower-U DRL signature.
    moveTo(cx - r * 0.95f, cy - r * 0.25f)
    lineTo(cx - r * 0.62f, cy + r * 0.68f)
    lineTo(cx + r * 0.62f, cy + r * 0.68f)
    lineTo(cx + r * 0.95f, cy - r * 0.25f)
}

private fun buildSlantedStripe(x: Float, centerY: Float, w: Float, h: Float, skew: Float): Path = Path().apply {
    val halfH = h * 0.16f
    moveTo(x + skew * 0.5f, centerY - halfH)
    lineTo(x + w + skew * 0.5f, centerY - halfH)
    lineTo(x + w - skew * 0.5f, centerY + halfH)
    lineTo(x - skew * 0.5f, centerY + halfH)
    close()
}

private fun buildCarbonFiberTile(): ImageBitmap {
    val size = 16
    val pixels = IntArray(size * size)
    val dark = Color(0xFF0A0D14).toArgb()
    val mid = Color(0xFF1A2232).toArgb()
    val glint = Color(0xFF2B364B).toArgb()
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

// Exhilarating ~2.0s BMW engine-start sequence (tap anywhere to skip).
private const val START_BUTTON_MS = 70f
private const val CRANK_MS = 230f
private const val IGNITION_MS = 510f
private const val WORD_START_MS = 720f
private const val LETTER_DURATION_MS = 320f
private const val LETTER_STAGGER_MS = 26f
private const val REDLINE_MS = 1_120f
private const val IDLE_MS = 1_360f
private const val TAGLINE_START_MS = 1_040f
private const val MIN_HOLD_MS = 1_720f
private const val EXIT_MS = 320f
private const val TOTAL_MS = MIN_HOLD_MS + EXIT_MS
private const val REDUCED_HOLD_MS = 500f
private const val MAX_FRAME_STEP_MS = 32f
