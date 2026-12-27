/**
 * Pika Music / NexaMusic cold-start splash intro.
 * Deep maroon liquid-glass reveal with the Crimson default icon, diagonal glass shine sweep,
 * anime-style radial speed lines, and pooled ruby/gold sparks. Designed to stay fast (~1.35s).
 */
package com.nexamusic.music.ui.component

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private val DeepMaroonTop = Color(0xFF310812)
private val DeepMaroonMid = Color(0xFF170409)
private val DeepMaroonBottom = Color(0xFF090204)
private val CrimsonGlow = Color(0xFFFF375F)
private val RubyAccent = Color(0xFFE11D48)
private val ChampagneGold = Color(0xFFF5C542)
private val WarmIvory = Color(0xFFFFF5F7)

private class SplashParticlePool(val count: Int) {
    private val rng = Random(727)
    val angles = FloatArray(count) { (rng.nextFloat() * 2f * PI).toFloat() }
    val baseRadius = FloatArray(count) { 0.16f + rng.nextFloat() * 0.34f }
    val speed = FloatArray(count) { 0.25f + rng.nextFloat() * 0.55f }
    val sizeDp = FloatArray(count) { 1.6f + rng.nextFloat() * 2.8f }
    val isGold = BooleanArray(count) { rng.nextFloat() > 0.58f }
}

private class SplashSpeedLines(val count: Int) {
    private val rng = Random(2027)
    val angles = FloatArray(count) { (it.toFloat() / count) * 2f * PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.12f }
    val innerFrac = FloatArray(count) { 0.26f + rng.nextFloat() * 0.16f }
    val lengthFrac = FloatArray(count) { 0.18f + rng.nextFloat() * 0.38f }
    val strokeDp = FloatArray(count) { 0.9f + rng.nextFloat() * 1.4f }
    val alphaScale = FloatArray(count) { 0.25f + rng.nextFloat() * 0.55f }
}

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
    val particles = remember { SplashParticlePool(28) }
    val speedLines = remember { SplashSpeedLines(22) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            var elapsed = 0f
            var last = withFrameNanos { it }
            while (elapsed < REDUCED_HOLD_MS) {
                val now = withFrameNanos { it }
                elapsed += ((now - last) / 1_000_000f).coerceAtMost(MAX_FRAME_STEP_MS)
                last = now
            }
            clock.floatValue = HOLD_MS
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

    val rawT = if (reducedMotion) HOLD_MS else clock.floatValue
    val exit = phase(clock.floatValue, HOLD_MS, TOTAL_MS)
    val exitEased = easeIn(exit)
    val rootAlpha = 1f - exitEased
    val rootScale = 1f + 0.08f * exitEased

    val iconEnter = easeOutBack(phase(rawT, 40f, 520f))
    val iconAlpha = easeOut(phase(rawT, 20f, 260f))
    val shineProgress = phase(rawT, 320f, 860f)
    val titleProgress = easeOut(phase(rawT, 240f, 640f))
    val taglineProgress = easeOut(phase(rawT, 420f, 780f))

    val iconShape = remember { RoundedCornerShape(28.dp) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = rootAlpha
                scaleX = rootScale
                scaleY = rootScale
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepMaroonTop, DeepMaroonMid, DeepMaroonBottom),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Layer 1: Ambient radial glow, anime speed-lines, shockwave rings, and spark particles.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.455f
            val minDim = minOf(size.width, size.height)
            val maxDim = maxOf(size.width, size.height)
            val center = Offset(cx, cy)

            val glowPulse = easeOut(phase(rawT, 0f, 500f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonGlow.copy(alpha = 0.34f * glowPulse),
                        RubyAccent.copy(alpha = 0.14f * glowPulse),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * (0.48f + 0.12f * glowPulse),
                ),
                radius = minDim * 0.65f,
                center = center,
            )

            // Anime-style burst speed lines radiating from behind the icon.
            val linesPhase = phase(rawT, 80f, 760f)
            val linesFade = if (linesPhase < 0.35f) linesPhase / 0.35f else (1f - linesPhase) / 0.65f
            if (linesFade > 0.01f) {
                for (i in 0 until speedLines.count) {
                    val angle = speedLines.angles[i]
                    val cosA = cos(angle)
                    val sinA = sin(angle)
                    val r0 = minDim * (speedLines.innerFrac[i] + 0.08f * linesPhase)
                    val r1 = r0 + maxDim * speedLines.lengthFrac[i] * (0.45f + 0.55f * easeOut(linesPhase))
                    drawLine(
                        color = (if (i % 4 == 0) ChampagneGold else CrimsonGlow)
                            .copy(alpha = speedLines.alphaScale[i] * linesFade * 0.55f),
                        start = Offset(cx + cosA * r0, cy + sinA * r0),
                        end = Offset(cx + cosA * r1, cy + sinA * r1),
                        strokeWidth = speedLines.strokeDp[i].dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Two crisp shockwave glass rings expanding outward.
            val ring1 = phase(rawT, 120f, 780f)
            if (ring1 > 0f && ring1 < 1f) {
                val e1 = easeOut(ring1)
                drawCircle(
                    color = CrimsonGlow.copy(alpha = 0.55f * (1f - ring1)),
                    radius = minDim * (0.14f + 0.42f * e1),
                    center = center,
                    style = Stroke(width = (2.2f * (1f - e1 * 0.6f)).dp.toPx()),
                )
            }
            val ring2 = phase(rawT, 240f, 940f)
            if (ring2 > 0f && ring2 < 1f) {
                val e2 = easeOut(ring2)
                drawCircle(
                    color = ChampagneGold.copy(alpha = 0.42f * (1f - ring2)),
                    radius = minDim * (0.12f + 0.50f * e2),
                    center = center,
                    style = Stroke(width = (1.5f * (1f - e2 * 0.5f)).dp.toPx()),
                )
            }

            // Diagonal anime katana-style highlight arcs.
            val arcP = phase(rawT, 160f, 720f)
            if (arcP > 0f && arcP < 1f) {
                val arcAlpha = sin(arcP * PI).toFloat() * 0.55f
                rotate(degrees = -28f, pivot = center) {
                    val r = minDim * (0.24f + 0.14f * easeOut(arcP))
                    drawArc(
                        color = ChampagneGold.copy(alpha = arcAlpha),
                        startAngle = -50f,
                        sweepAngle = 100f * easeOut(arcP),
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = CrimsonGlow.copy(alpha = arcAlpha * 0.85f),
                        startAngle = 130f,
                        sweepAngle = 95f * easeOut(arcP),
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.12f, cy - r * 1.12f),
                        size = androidx.compose.ui.geometry.Size(r * 2.24f, r * 2.24f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Zero-allocation pooled ruby & champagne-gold spark particles.
            val pTime = phase(rawT, 60f, TOTAL_MS)
            if (pTime > 0f) {
                val pFade = (if (pTime < 0.2f) pTime / 0.2f else 1f - (pTime - 0.2f) * 0.65f).coerceIn(0f, 1f)
                for (i in 0 until particles.count) {
                    val r = minDim * (particles.baseRadius[i] + particles.speed[i] * 0.26f * easeOut(pTime))
                    val a = particles.angles[i]
                    val px = cx + cos(a) * r
                    val py = cy + sin(a) * r
                    val dotColor = if (particles.isGold[i]) ChampagneGold else CrimsonGlow
                    drawCircle(
                        color = dotColor.copy(alpha = 0.72f * pFade),
                        radius = particles.sizeDp[i].dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
        }

        // Layer 2: Glass-framed Crimson default icon with diagonal shine sweep + wordmark.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .graphicsLayer {
                        alpha = iconAlpha
                        scaleX = 0.72f + 0.28f * iconEnter
                        scaleY = 0.72f + 0.28f * iconEnter
                    }
                    .clip(iconShape)
                    .drawWithContent {
                        drawContent()
                        if (shineProgress in 0.01f..0.99f) {
                            val sweepX = size.width * (-0.8f + 2.6f * easeOut(shineProgress))
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.42f),
                                        ChampagneGold.copy(alpha = 0.22f),
                                        Color.Transparent,
                                    ),
                                    start = Offset(sweepX - size.width * 0.35f, 0f),
                                    end = Offset(sweepX + size.width * 0.25f, size.height),
                                ),
                            )
                        }
                    }
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.55f),
                                CrimsonGlow.copy(alpha = 0.65f),
                                ChampagneGold.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.14f),
                            ),
                        ),
                        shape = iconShape,
                    ),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_pika_bg_crimson_default),
                    contentDescription = "Pika Music",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Pika Music",
                fontFamily = SFProDisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                letterSpacing = (-0.5).sp,
                color = WarmIvory,
                modifier = Modifier.graphicsLayer {
                    alpha = titleProgress
                    translationY = (1f - titleProgress) * 20.dp.toPx()
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Music that moves with you.",
                fontFamily = SFProDisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                letterSpacing = 0.3.sp,
                color = Color(0xFFFFC2CE).copy(alpha = 0.78f),
                modifier = Modifier.graphicsLayer {
                    alpha = taglineProgress
                    translationY = (1f - taglineProgress) * 14.dp.toPx()
                },
            )
        }
    }
}

private fun phase(time: Float, start: Float, end: Float): Float =
    ((time - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOut(x: Float): Float = 1f - (1f - x).pow(3)
private fun easeIn(x: Float): Float = x * x * x
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val p = x - 1f
    return 1f + c3 * p * p * p + c1 * p * p
}

private const val HOLD_MS = 1_000f
private const val EXIT_MS = 350f
private const val TOTAL_MS = HOLD_MS + EXIT_MS
private const val REDUCED_HOLD_MS = 550f
private const val MAX_FRAME_STEP_MS = 34f
