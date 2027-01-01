/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Anime-inspired animated seek bars for Pika Music (120 FPS draw-phase animations,
 * zero recomposition overhead, reactive seek-burst VFX, and clean static preview mode).
 */

package com.nexamusic.music.ui.component

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.nexamusic.music.constants.SliderStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun SliderStyle.isAnimeSeekBar(): Boolean = when (this) {
    SliderStyle.RASENGAN,
    SliderStyle.BANKAI,
    SliderStyle.DRAGON_BALL,
    SliderStyle.SHARINGAN,
    SliderStyle.DEATH_NOTE,
    SliderStyle.JOJO_STAND,
    SliderStyle.BREATHING_WATER,
    SliderStyle.BREATHING_FLAME,
    SliderStyle.BREATHING_THUNDER,
    SliderStyle.DEVIL_FRUIT,
    SliderStyle.ODM_GEAR,
    SliderStyle.CHAINSAW,
    SliderStyle.NICHIRIN_KATANA -> true
    else -> false
}

/**
 * Animated draw-only canvas shared by live interactive players and Settings theme previews.
 */
@Composable
fun AnimeSeekBarCanvas(
    style: SliderStyle,
    fraction: Float,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    isScrubbing: Boolean = false,
    hookWindow: ClosedFloatingPointRange<Float>? = null,
) {
    val p = fraction.coerceIn(0f, 1f)
    val infinite = rememberInfiniteTransition(label = "animeSeek")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isScrubbing -> 750
                    style == SliderStyle.RASENGAN -> 1100
                    style == SliderStyle.CHAINSAW -> 680
                    style == SliderStyle.SHARINGAN -> 3400
                    else -> 2400
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "animeSpin",
    )
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isScrubbing) 560 else if (isPlaying) 1150 else 2800,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "animeWave",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.32f else 1.0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f),
        label = "animeThumbScale",
    )
    val burst by animateFloatAsState(
        targetValue = if (isScrubbing) 1.0f else 0.0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 300f),
        label = "animeBurst",
    )

    val oraPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-black", Typeface.ITALIC)
        }
    }

    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val pad = 12.dp.toPx().coerceAtMost(size.width * 0.08f)
        val left = pad
        val right = (size.width - pad).coerceAtLeast(left + 1f)
        val usable = right - left
        val headX = left + usable * p

        // Optional DJ Hook highlight underlay.
        hookWindow?.let { w ->
            val hs = left + usable * w.start.coerceIn(0f, 1f)
            val he = left + usable * w.endInclusive.coerceIn(0f, 1f)
            if (he - hs > 1f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(hs, midY),
                    end = Offset(he, midY),
                    strokeWidth = 12.dp.toPx().coerceAtMost(size.height * 0.72f),
                    cap = StrokeCap.Round,
                )
            }
        }

        when (style) {
            SliderStyle.RASENGAN -> drawRasengan(left, right, headX, midY, inactiveColor, spin, wave, thumbScale, burst)
            SliderStyle.BANKAI -> drawBankai(left, right, headX, midY, p, inactiveColor, wave, thumbScale, burst)
            SliderStyle.DRAGON_BALL -> drawDragonBall(left, right, headX, midY, p, inactiveColor, spin, wave, thumbScale, burst)
            SliderStyle.SHARINGAN -> drawSharingan(left, right, headX, midY, p, inactiveColor, spin, wave, thumbScale, burst)
            SliderStyle.DEATH_NOTE -> drawDeathNote(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.JOJO_STAND -> drawJoJoStand(left, right, headX, midY, inactiveColor, spin, wave, thumbScale, burst, oraPaint)
            SliderStyle.BREATHING_WATER -> drawWaterBreathing(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.BREATHING_FLAME -> drawFlameBreathing(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.BREATHING_THUNDER -> drawThunderBreathing(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.DEVIL_FRUIT -> drawDevilFruit(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.ODM_GEAR -> drawOdmGear(left, right, headX, midY, inactiveColor, wave, thumbScale, burst)
            SliderStyle.CHAINSAW -> drawChainsaw(left, right, headX, midY, inactiveColor, spin, wave, thumbScale, burst)
            SliderStyle.NICHIRIN_KATANA -> drawNichirinKatana(left, right, headX, midY, wave, thumbScale, burst)
            else -> Unit
        }
    }
}

// 1. RASENGAN — glowing blue chakra spiral + spinning orb + chakra burst
private fun DrawScope.drawRasengan(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, spin: Float, wave: Float, scale: Float, burst: Float,
) {
    val chakraDark = Color(0xFF0284C7)
    val chakraBright = Color(0xFF38BDF8)
    val chakraCore = Color(0xFFE0F2FE)
    val trackH = 4.dp.toPx()

    drawLine(inactive.copy(alpha = 0.45f), Offset(left, midY), Offset(right, midY), trackH, StrokeCap.Round)

    if (headX > left + 2f) {
        // Outer glow line
        drawLine(
            brush = Brush.horizontalGradient(listOf(chakraDark, chakraBright, chakraCore), left, headX),
            start = Offset(left, midY),
            end = Offset(headX, midY),
            strokeWidth = 6.5.dp.toPx(),
            cap = StrokeCap.Round,
            alpha = 0.42f,
        )
        // Twin intertwined chakra spiral ribbons
        val path1 = Path()
        val path2 = Path()
        val steps = 28
        val amp = 4.2.dp.toPx() * (0.85f + burst * 0.4f)
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = left + (headX - left) * t
            val ph = t * 14f - wave * 2f * PI.toFloat()
            val y1 = midY + sin(ph) * amp
            val y2 = midY - sin(ph) * amp
            if (i == 0) {
                path1.moveTo(x, y1)
                path2.moveTo(x, y2)
            } else {
                path1.lineTo(x, y1)
                path2.lineTo(x, y2)
            }
        }
        drawPath(path1, chakraBright, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path2, chakraCore.copy(alpha = 0.85f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
    }

    val r = (8.5.dp.toPx() * scale).coerceAtMost(size.height * 0.48f)
    // Seek chakra shockwave burst
    if (burst > 0.04f) {
        drawCircle(chakraBright.copy(alpha = 0.45f * burst), r * (1.3f + wave * 0.9f), Offset(headX, midY), style = Stroke(1.8.dp.toPx()))
        for (k in 0 until 6) {
            val ang = (k * 60f + spin * 1.4f) * (PI.toFloat() / 180f)
            val sR = r * 1.0f
            val eR = r * (1.55f + 0.35f * sin(wave * 2f * PI + k).toFloat())
            drawLine(
                chakraCore.copy(alpha = 0.8f * burst),
                Offset(headX + cos(ang) * sR, midY + sin(ang) * sR),
                Offset(headX + cos(ang) * eR, midY + sin(ang) * eR),
                1.4.dp.toPx(),
                StrokeCap.Round,
            )
        }
    }

    // Spinning Rasengan sphere
    drawCircle(chakraBright.copy(alpha = 0.36f), r * 1.45f, Offset(headX, midY))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White, chakraCore, chakraBright, chakraDark), Offset(headX, midY), r),
        radius = r,
        center = Offset(headX, midY),
    )
    rotate(degrees = spin, pivot = Offset(headX, midY)) {
        for (i in 0 until 3) {
            val sr = r * (0.48f + i * 0.22f)
            drawArc(
                color = if (i == 2) Color.White else chakraCore,
                startAngle = i * 115f,
                sweepAngle = 145f,
                useCenter = false,
                topLeft = Offset(headX - sr, midY - sr),
                size = Size(sr * 2f, sr * 2f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

// 2. BANKAI / ZANPAKUTO — black-red reiatsu flames, full blaze near end
private fun DrawScope.drawBankai(
    left: Float, right: Float, headX: Float, midY: Float, p: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val bankaiMode = p >= 0.75f
    val reiatsu = Color(0xFFDC2626)
    val ember = Color(0xFFFF6B4A)
    val steel = Color(0xFFE2E8F0)
    val abyss = Color(0xFF0A0A0D)
    val h = (if (bankaiMode) 6.dp else 4.8.dp).toPx().coerceAtMost(size.height * 0.38f)

    // Unlit blade scabbard
    drawRoundRect(inactive.copy(alpha = 0.4f), Offset(left, midY - h / 2f), Size(right - left, h), CornerRadius(h / 2f))

    if (headX > left + 2f) {
        // Bankai outer black-red aura
        if (bankaiMode || burst > 0.1f) {
            drawRoundRect(
                color = reiatsu.copy(alpha = (if (bankaiMode) 0.42f else 0.25f * burst) + 0.12f * sin(wave * 2f * PI).toFloat()),
                topLeft = Offset(left - 2.dp.toPx(), midY - h * 1.1f),
                size = Size((headX - left + 4.dp.toPx()), h * 2.2f),
                cornerRadius = CornerRadius(h),
            )
        }
        // Forged blade body
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(abyss, Color(0xFF7F1D1D), reiatsu, steel), left, headX),
            topLeft = Offset(left, midY - h / 2f),
            size = Size(headX - left, h),
            cornerRadius = CornerRadius(h / 2f),
        )
        // Animated flickering black-red reiatsu flame tongues
        val flameCount = ((headX - left) / 14.dp.toPx()).toInt().coerceIn(2, 24)
        for (i in 0..flameCount) {
            val fx = left + (headX - left) * (i / flameCount.toFloat())
            val flicker = abs(sin(wave * 2f * PI + i * 1.35f)).toFloat()
            val fh = (if (bankaiMode) 9.5f else 5.0f).dp.toPx() * (0.45f + flicker * 0.65f) * (1f + burst * 0.35f)
            drawLine(
                color = if (i % 3 == 0) abyss else if (bankaiMode && i % 2 == 0) ember else reiatsu,
                start = Offset(fx, midY - h * 0.2f),
                end = Offset(fx - 3.dp.toPx(), midY - h * 0.2f - fh),
                strokeWidth = (if (bankaiMode) 2.5.dp else 1.8.dp).toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

    // Zanpakuto tsuba diamond thumb
    val r = (7.dp.toPx() * scale).coerceAtMost(size.height * 0.44f)
    val guard = Path().apply {
        moveTo(headX + r * 1.15f, midY)
        lineTo(headX, midY - r)
        lineTo(headX - r * 0.9f, midY)
        lineTo(headX, midY + r)
        close()
    }
    drawCircle(reiatsu.copy(alpha = if (bankaiMode) 0.55f else 0.35f), r * 1.45f, Offset(headX, midY))
    drawPath(guard, abyss)
    drawPath(guard, if (bankaiMode) ember else reiatsu, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Miter))
    drawCircle(if (bankaiMode) Color.White else reiatsu, r * 0.32f, Offset(headX, midY))
}

// 3. DRAGON BALL — golden Ki aura + Dragon Ball stars (1★..7★) + 100% Kamehameha/Shenron glow
private fun DrawScope.drawDragonBall(
    left: Float, right: Float, headX: Float, midY: Float, p: Float,
    inactive: Color, spin: Float, wave: Float, scale: Float, burst: Float,
) {
    val kiGold = Color(0xFFFACC15)
    val kiAmber = Color(0xFFF97316)
    val shenronGreen = Color(0xFF22C55E)
    val kameBlue = Color(0xFF60A5FA)
    val maxPower = p >= 0.92f
    val h = 6.dp.toPx().coerceAtMost(size.height * 0.40f)

    drawRoundRect(inactive.copy(alpha = 0.4f), Offset(left, midY - h / 2f), Size(right - left, h), CornerRadius(h / 2f))

    if (headX > left + 2f) {
        val beamColor = if (maxPower) shenronGreen else kiGold
        drawRoundRect(
            color = beamColor.copy(alpha = 0.28f + burst * 0.20f + 0.10f * sin(wave * 2f * PI).toFloat()),
            topLeft = Offset(left, midY - h * 1.05f),
            size = Size(headX - left, h * 2.1f),
            cornerRadius = CornerRadius(h),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                if (maxPower) listOf(shenronGreen, kiGold, kameBlue, Color.White)
                else listOf(kiAmber, kiGold, Color(0xFFFFFBEB)),
                left, headX,
            ),
            topLeft = Offset(left, midY - h / 2f),
            size = Size(headX - left, h),
            cornerRadius = CornerRadius(h / 2f),
        )
    }

    // Kamehameha beam blast ahead when near 100%
    if (maxPower && right > headX - 2f) {
        drawCircle(kameBlue.copy(alpha = 0.42f), 14.dp.toPx(), Offset(headX, midY))
        drawCircle(Color.White.copy(alpha = 0.72f), 6.dp.toPx(), Offset(headX, midY))
    }

    // Dragon Ball orb thumb with crimson stars scaling 1..7 with progress
    val r = (8.8.dp.toPx() * scale).coerceAtMost(size.height * 0.48f)
    drawCircle(kiGold.copy(alpha = 0.40f + 0.2f * burst), r * 1.38f, Offset(headX, midY))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFEA580C)), Offset(headX - r * 0.25f, midY - r * 0.25f), r * 1.2f),
        radius = r,
        center = Offset(headX, midY),
    )
    drawCircle(Color(0xFFFFF7ED).copy(alpha = 0.65f), r * 0.24f, Offset(headX - r * 0.32f, midY - r * 0.32f))

    val stars = (1 + (p * 6.99f).toInt()).coerceIn(1, 7)
    val starColor = Color(0xFFDC2626)
    val starR = 1.65.dp.toPx()
    if (stars == 1) {
        drawCircle(starColor, starR * 1.2f, Offset(headX, midY))
    } else {
        rotate(degrees = spin * 0.2f, pivot = Offset(headX, midY)) {
            val ringR = r * 0.48f
            val ringCount = if (stars == 7) 6 else stars
            for (i in 0 until ringCount) {
                val a = i * (2.0 * PI / ringCount)
                drawCircle(starColor, starR, Offset(headX + (cos(a) * ringR).toFloat(), midY + (sin(a) * ringR).toFloat()))
            }
            if (stars == 7) {
                drawCircle(starColor, starR, Offset(headX, midY))
            }
        }
    }
}

// 4. SHARINGAN — evolves 1-tomoe -> 2-tomoe -> 3-tomoe -> Mangekyo + Genjutsu ripple
private fun DrawScope.drawSharingan(
    left: Float, right: Float, headX: Float, midY: Float, p: Float,
    inactive: Color, spin: Float, wave: Float, scale: Float, burst: Float,
) {
    val crimson = Color(0xFFDC2626)
    val deepRed = Color(0xFF7F1D1D)
    val black = Color(0xFF0A0A0C)
    val h = 4.2.dp.toPx()

    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY), Offset(right, midY), h, StrokeCap.Round)
    if (headX > left + 1f) {
        drawLine(
            brush = Brush.horizontalGradient(listOf(deepRed, crimson, Color(0xFFFF4D5A)), left, headX),
            start = Offset(left, midY),
            end = Offset(headX, midY),
            strokeWidth = h,
            cap = StrokeCap.Round,
        )
    }

    val r = (9.dp.toPx() * scale).coerceAtMost(size.height * 0.49f)
    // Genjutsu ripple on seek
    if (burst > 0.04f) {
        for (i in 0 until 2) {
            val rp = (wave + i * 0.5f) % 1f
            drawCircle(crimson.copy(alpha = (1f - rp) * 0.65f * burst), r * (1.1f + rp * 1.3f), Offset(headX, midY), style = Stroke(1.4.dp.toPx()))
        }
    }

    // Outer Sharingan iris
    drawCircle(crimson.copy(alpha = 0.36f), r * 1.35f, Offset(headX, midY))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFEF4444), crimson, deepRed), Offset(headX, midY), r),
        radius = r,
        center = Offset(headX, midY),
    )
    drawCircle(black, r, Offset(headX, midY), style = Stroke(1.5.dp.toPx()))
    drawCircle(black.copy(alpha = 0.85f), r * 0.58f, Offset(headX, midY), style = Stroke(1.0.dp.toPx()))

    val isMangekyo = p >= 0.78f
    val tomoeCount = when {
        p < 0.25f -> 1
        p < 0.50f -> 2
        else -> 3
    }

    rotate(degrees = spin, pivot = Offset(headX, midY)) {
        if (isMangekyo) {
            // 3 curved Mangekyo pinwheel blades
            for (k in 0 until 3) {
                val base = k * 120f * (PI.toFloat() / 180f)
                val tipA = base + 0.55f
                val blade = Path().apply {
                    moveTo(headX + cos(base) * r * 0.16f, midY + sin(base) * r * 0.16f)
                    quadraticTo(
                        headX + cos(base + 0.25f) * r * 0.92f,
                        midY + sin(base + 0.25f) * r * 0.92f,
                        headX + cos(tipA) * r * 0.82f,
                        midY + sin(tipA) * r * 0.82f,
                    )
                    quadraticTo(
                        headX + cos(tipA - 0.15f) * r * 0.45f,
                        midY + sin(tipA - 0.15f) * r * 0.45f,
                        headX + cos(base + 0.35f) * r * 0.16f,
                        midY + sin(base + 0.35f) * r * 0.16f,
                    )
                    close()
                }
                drawPath(blade, black)
            }
            drawCircle(crimson, r * 0.14f, Offset(headX, midY))
        } else {
            // Evolving 1 / 2 / 3 tomoe commas
            for (k in 0 until tomoeCount) {
                val a = k * (2.0 * PI / tomoeCount)
                val tx = headX + (cos(a) * r * 0.58f).toFloat()
                val ty = midY + (sin(a) * r * 0.58f).toFloat()
                drawCircle(black, r * 0.17f, Offset(tx, ty))
                val tailA = a + 0.42
                drawLine(
                    black,
                    Offset(tx, ty),
                    Offset(headX + (cos(tailA) * r * 0.62f).toFloat(), midY + (sin(tailA) * r * 0.62f).toFloat()),
                    r * 0.12f,
                    StrokeCap.Round,
                )
            }
            drawCircle(black, r * 0.23f, Offset(headX, midY))
        }
    }
}

// 5. DEATH NOTE — ruled notebook line + cursive ink stroke + apple/pen nib thumb
private fun DrawScope.drawDeathNote(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val lineCol = inactive.copy(alpha = 0.5f)
    val ink = Color(0xFFE7E5E4)
    val crimson = Color(0xFFD62839)
    // Notebook horizontal ruled lines
    drawLine(lineCol, Offset(left, midY + 4.dp.toPx()), Offset(right, midY + 4.dp.toPx()), 1.0.dp.toPx())
    drawLine(crimson.copy(alpha = 0.45f), Offset(left + 4.dp.toPx(), midY - 7.dp.toPx()), Offset(left + 4.dp.toPx(), midY + 7.dp.toPx()), 1.1.dp.toPx())

    // Cursive ink writing trail
    if (headX > left + 2f) {
        val inkPath = Path()
        val steps = 32
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = left + (headX - left) * t
            val script = sin(t * 26f) * 2.2.dp.toPx() + sin(t * 9f) * 1.1.dp.toPx()
            val y = midY + 1.5.dp.toPx() + script
            if (i == 0) inkPath.moveTo(x, y) else inkPath.lineTo(x, y)
        }
        drawPath(inkPath, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // Drifting dark ash specks while seeking
    if (burst > 0.05f) {
        for (k in 0 until 4) {
            val ap = (wave + k * 0.25f) % 1f
            drawCircle(crimson.copy(alpha = (1f - ap) * 0.65f * burst), 1.8.dp.toPx(), Offset(headX - ap * 18.dp.toPx(), midY - ap * 10.dp.toPx()))
        }
    }

    // Shinigami crimson apple thumb
    val r = (7.2.dp.toPx() * scale).coerceAtMost(size.height * 0.42f)
    drawCircle(crimson.copy(alpha = 0.34f), r * 1.4f, Offset(headX, midY))
    drawCircle(crimson, r, Offset(headX, midY))
    drawCircle(Color(0xFFFFB3BA).copy(alpha = 0.65f), r * 0.25f, Offset(headX - r * 0.3f, midY - r * 0.3f))
    drawLine(Color(0xFF78350F), Offset(headX, midY - r * 0.8f), Offset(headX + r * 0.32f, midY - r * 1.32f), 1.6.dp.toPx(), StrokeCap.Round)
}

// 6. JOJO STAND — purple-gold energy bar + golden star + "ORA!" burst & speed lines
private fun DrawScope.drawJoJoStand(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, spin: Float, wave: Float, scale: Float, burst: Float,
    oraPaint: Paint,
) {
    val purple = Color(0xFF9333EA)
    val deepPurple = Color(0xFF581C87)
    val gold = Color(0xFFFACC15)
    val h = 6.dp.toPx().coerceAtMost(size.height * 0.40f)

    drawRoundRect(inactive.copy(alpha = 0.42f), Offset(left, midY - h / 2f), Size(right - left, h), CornerRadius(h / 2f))
    if (headX > left + 1f) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(deepPurple, purple, gold), left, headX),
            topLeft = Offset(left, midY - h / 2f),
            size = Size(headX - left, h),
            cornerRadius = CornerRadius(h / 2f),
        )
        drawRoundRect(
            color = Color(0xFF1E1B4B),
            topLeft = Offset(left, midY - h / 2f),
            size = Size(headX - left, h),
            cornerRadius = CornerRadius(h / 2f),
            style = Stroke(1.0.dp.toPx()),
        )
    }

    // Manga speed lines + "ORA!" burst on seek
    if (burst > 0.05f) {
        for (k in 0 until 6) {
            val sx = (headX - 8.dp.toPx() - k * 7.dp.toPx()).coerceAtLeast(left)
            drawLine(gold.copy(alpha = 0.55f * burst), Offset(sx, midY - 7.dp.toPx()), Offset(sx - 6.dp.toPx(), midY - 7.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)
            drawLine(purple.copy(alpha = 0.55f * burst), Offset(sx, midY + 7.dp.toPx()), Offset(sx - 6.dp.toPx(), midY + 7.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)
        }
        oraPaint.textSize = 9.5.dp.toPx()
        oraPaint.color = gold.toArgb()
        oraPaint.alpha = (255f * burst).toInt().coerceIn(0, 255)
        val jitterY = sin(wave * 18f) * 2.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText("ORA!", headX, midY - 10.dp.toPx() + jitterY, oraPaint)
    }

    // Joestar 5-point golden star thumb
    val r = (8.8.dp.toPx() * scale).coerceAtMost(size.height * 0.48f)
    drawCircle(purple.copy(alpha = 0.40f), r * 1.38f, Offset(headX, midY))
    rotate(degrees = spin * 0.16f, pivot = Offset(headX, midY)) {
        val star = buildFivePointStar(headX, midY, r, r * 0.44f)
        drawPath(star, gold)
        drawPath(star, Color(0xFF4C1D95), style = Stroke(1.3.dp.toPx(), join = StrokeJoin.Miter))
    }
}

// 7A. DEMON SLAYER — Water Breathing
private fun DrawScope.drawWaterBreathing(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val deep = Color(0xFF0369A1)
    val mid = Color(0xFF0EA5E9)
    val foam = Color(0xFFE0F2FE)
    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY), Offset(right, midY), 3.5.dp.toPx(), StrokeCap.Round)
    if (headX > left + 2f) {
        val path = Path()
        val steps = 32
        val amp = 4.6.dp.toPx() * (0.9f + burst * 0.35f)
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = left + (headX - left) * t
            val y = midY + sin(t * 14f - wave * 2f * PI.toFloat()) * amp
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Brush.horizontalGradient(listOf(deep, mid, foam), left, headX), style = Stroke(4.2.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, foam.copy(alpha = 0.85f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
    }
    val r = (7.2.dp.toPx() * scale).coerceAtMost(size.height * 0.42f)
    drawCircle(mid.copy(alpha = 0.38f), r * 1.45f, Offset(headX, midY))
    drawCircle(mid, r, Offset(headX, midY))
    drawCircle(foam, r * 0.42f, Offset(headX - r * 0.2f, midY - r * 0.2f))
}

// 7B. DEMON SLAYER — Flame Breathing
private fun DrawScope.drawFlameBreathing(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val red = Color(0xFFDC2626)
    val orange = Color(0xFFF97316)
    val gold = Color(0xFFFDE047)
    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY), Offset(right, midY), 3.5.dp.toPx(), StrokeCap.Round)
    if (headX > left + 2f) {
        val path = Path()
        val steps = 30
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = left + (headX - left) * t
            val y = midY - abs(sin(t * 18f - wave * 2f * PI.toFloat())) * (5.2.dp.toPx() * (0.9f + burst * 0.4f)) + 1.5.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Brush.horizontalGradient(listOf(red, orange, gold), left, headX), style = Stroke(4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    val r = (7.8.dp.toPx() * scale).coerceAtMost(size.height * 0.44f)
    drawCircle(orange.copy(alpha = 0.45f), r * 1.45f, Offset(headX, midY))
    drawCircle(orange, r, Offset(headX, midY))
    drawCircle(gold, r * 0.52f, Offset(headX, midY))
}

// 7C. DEMON SLAYER — Thunder Breathing
private fun DrawScope.drawThunderBreathing(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val volt = Color(0xFFFACC15)
    val arcBlue = Color(0xFF38BDF8)
    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY), Offset(right, midY), 3.2.dp.toPx(), StrokeCap.Round)
    if (headX > left + 2f) {
        val path = Path()
        val segs = 14
        for (i in 0..segs) {
            val t = i / segs.toFloat()
            val x = left + (headX - left) * t
            val zig = if (i == 0 || i == segs) 0f else (if (i % 2 == 0) 1f else -1f) * (4.2.dp.toPx() + sin(wave * 16f + i).toFloat() * 1.8.dp.toPx())
            if (i == 0) path.moveTo(x, midY + zig) else path.lineTo(x, midY + zig)
        }
        drawPath(path, arcBlue.copy(alpha = 0.5f), style = Stroke(5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter))
        drawPath(path, volt, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter))
        drawPath(path, Color.White, style = Stroke(0.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter))
    }
    val r = (7.4.dp.toPx() * scale).coerceAtMost(size.height * 0.44f)
    drawCircle(volt.copy(alpha = 0.44f + 0.25f * burst), r * 1.45f, Offset(headX, midY))
    val bolt = Path().apply {
        moveTo(headX + r * 0.25f, midY - r)
        lineTo(headX - r * 0.45f, midY + r * 0.08f)
        lineTo(headX + r * 0.05f, midY + r * 0.08f)
        lineTo(headX - r * 0.25f, midY + r)
        lineTo(headX + r * 0.45f, midY - r * 0.08f)
        lineTo(headX - r * 0.05f, midY - r * 0.08f)
        close()
    }
    drawPath(bolt, volt)
    drawPath(bolt, Color.White, style = Stroke(0.9.dp.toPx()))
}

// 8. ONE PIECE DEVIL FRUIT — woven rope chain + purple swirl fruit + Gear 5 steam
private fun DrawScope.drawDevilFruit(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val rope = Color(0xFFD97706)
    val ropeLit = Color(0xFFFDE68A)
    val fruit = Color(0xFF9333EA)
    val fruitDark = Color(0xFF581C87)
    val step = 10.dp.toPx()
    var x = left
    while (x < right) {
        val lit = x <= headX
        val endX = (x + step * 0.72f).coerceAtMost(right)
        drawLine(
            color = if (lit) ropeLit else inactive.copy(alpha = 0.45f),
            start = Offset(x, midY),
            end = Offset(endX, midY),
            strokeWidth = 4.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        if (lit) {
            drawLine(rope, Offset(x, midY - 1.dp.toPx()), Offset(endX, midY + 1.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
        }
        x += step
    }

    // Gear 5 white steam puffs when seeking
    if (burst > 0.05f) {
        for (k in 0 until 4) {
            val sp = (wave + k * 0.25f) % 1f
            val sx = headX - 6.dp.toPx() + (k - 1.5f) * 6.dp.toPx()
            val sy = midY - sp * 11.dp.toPx()
            drawCircle(Color.White.copy(alpha = (1f - sp) * 0.65f * burst), (3.5.dp.toPx() + sp * 4.dp.toPx()), Offset(sx, sy))
        }
    }

    // Purple Devil Fruit thumb with spiral curls & stem
    val r = (8.2.dp.toPx() * scale).coerceAtMost(size.height * 0.46f)
    drawCircle(fruit.copy(alpha = 0.34f), r * 1.35f, Offset(headX, midY))
    drawCircle(fruit, r, Offset(headX, midY))
    drawCircle(fruitDark, r * 0.56f, Offset(headX, midY), style = Stroke(1.3.dp.toPx()))
    drawArc(Color(0xFFE9D5FF), 30f, 220f, false, Offset(headX - r * 0.4f, midY - r * 0.4f), Size(r * 0.8f, r * 0.8f), style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    drawLine(Color(0xFF4ADE80), Offset(headX, midY - r * 0.85f), Offset(headX + r * 0.36f, midY - r * 1.35f), 2.dp.toPx(), StrokeCap.Round)
}

// 9. ATTACK ON TITAN ODM GEAR — twin steel zip cables + blade thumb + gas burst
private fun DrawScope.drawOdmGear(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, wave: Float, scale: Float, burst: Float,
) {
    val cable = Color(0xFFCBD5E1)
    val gap = 3.2.dp.toPx()
    // Twin steel cables
    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY - gap), Offset(right, midY - gap), 1.5.dp.toPx())
    drawLine(inactive.copy(alpha = 0.4f), Offset(left, midY + gap), Offset(right, midY + gap), 1.5.dp.toPx())
    if (headX > left + 1f) {
        drawLine(cable, Offset(left, midY - gap), Offset(headX, midY - gap), 1.9.dp.toPx())
        drawLine(cable, Offset(left, midY + gap), Offset(headX, midY + gap), 1.9.dp.toPx())
    }
    // Pressurized gas burst behind snap blade
    if (burst > 0.04f) {
        val gLen = (18.dp.toPx() + sin(wave * 18f).toFloat() * 6.dp.toPx()) * burst
        val gasPath = Path().apply {
            moveTo(headX - 4.dp.toPx(), midY)
            lineTo(headX - gLen, midY - 7.dp.toPx())
            lineTo(headX - gLen, midY + 7.dp.toPx())
            close()
        }
        drawPath(gasPath, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.72f * burst)), headX - gLen, headX))
    }
    // ODM snap-blade wedge thumb
    val s = (8.2.dp.toPx() * scale).coerceAtMost(size.height * 0.44f)
    val blade = Path().apply {
        moveTo(headX + s * 1.15f, midY - s * 0.1f)
        lineTo(headX - s * 0.9f, midY - s * 0.65f)
        lineTo(headX - s * 0.6f, midY + s * 0.65f)
        close()
    }
    drawPath(blade, Color(0xFFF1F5F9))
    drawPath(blade, Color(0xFF334155), style = Stroke(1.2.dp.toPx(), join = StrokeJoin.Miter))
}

// 10. CHAINSAW MAN — animated chainsaw tooth chain + Pochita orange mini saw thumb
private fun DrawScope.drawChainsaw(
    left: Float, right: Float, headX: Float, midY: Float,
    inactive: Color, spin: Float, wave: Float, scale: Float, burst: Float,
) {
    val steel = Color(0xFF94A3B8)
    val orange = Color(0xFFF97316)
    val crimson = Color(0xFFDC2626)
    val h = 5.dp.toPx()
    drawRoundRect(inactive.copy(alpha = 0.45f), Offset(left, midY - h / 2f), Size(right - left, h), CornerRadius(h / 2f))
    if (headX > left + 1f) {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(crimson, orange, Color(0xFFFDE047)), left, headX),
            topLeft = Offset(left, midY - h / 2f),
            size = Size(headX - left, h),
            cornerRadius = CornerRadius(h / 2f),
        )
    }
    // Scrolling chainsaw blade teeth
    val toothStep = 10.dp.toPx()
    val shift = (wave * toothStep) % toothStep
    var tx = left + shift
    while (tx < right - 4.dp.toPx()) {
        val lit = tx <= headX
        val c = if (lit) steel else inactive.copy(alpha = 0.55f)
        drawLine(c, Offset(tx, midY - h * 0.5f), Offset(tx + 2.5.dp.toPx(), midY - h * 1.05f), 1.6.dp.toPx(), StrokeCap.Round)
        drawLine(c, Offset(tx + 4.dp.toPx(), midY + h * 0.5f), Offset(tx + 1.5.dp.toPx(), midY + h * 1.05f), 1.6.dp.toPx(), StrokeCap.Round)
        tx += toothStep
    }
    // Rev sparks on seek
    if (burst > 0.05f) {
        for (k in 0 until 4) {
            val sp = (wave + k * 0.25f) % 1f
            drawCircle(Color(0xFFFDE047).copy(alpha = (1f - sp) * 0.9f * burst), 1.8.dp.toPx(), Offset(headX - sp * 16.dp.toPx(), midY + (if (k % 2 == 0) -1 else 1) * sp * 9.dp.toPx()))
        }
    }
    // Cute-fierce Pochita / mini chainsaw pod thumb
    val jitter = if (burst > 0.1f) sin(spin * 0.6f) * 1.1.dp.toPx() else 0f
    val r = (8.0.dp.toPx() * scale).coerceAtMost(size.height * 0.46f)
    drawCircle(orange.copy(alpha = 0.36f), r * 1.38f, Offset(headX, midY + jitter))
    drawRoundRect(
        color = orange,
        topLeft = Offset(headX - r * 1.1f, midY - r * 0.8f + jitter),
        size = Size(r * 2.2f, r * 1.6f),
        cornerRadius = CornerRadius(r * 0.7f),
    )
    // Mini silver blade sticking out front
    drawLine(Color(0xFFE2E8F0), Offset(headX + r * 0.9f, midY + jitter), Offset(headX + r * 1.65f, midY + jitter), 2.8.dp.toPx(), StrokeCap.Round)
    drawCircle(Color(0xFF1E293B), r * 0.20f, Offset(headX + r * 0.35f, midY - r * 0.18f + jitter))
}

// 11. DEMON SLAYER NICHIRIN KATANA — ray-skin hilt, diamond wrap, gold tsuba, flame hamon & obsidian scabbard
private fun DrawScope.drawNichirinKatana(
    left: Float, right: Float, headX: Float, midY: Float,
    wave: Float, scale: Float, burst: Float,
) {
    val hiltW = 28.dp.toPx().coerceAtMost((right - left) * 0.20f)
    val bladeStart = (left + hiltW).coerceAtMost(right - 4.dp.toPx())
    val tipX = headX.coerceIn(bladeStart, right)
    val h = 5.4.dp.toPx()

    // Glossy obsidian saya (scabbard) for remaining track
    drawRoundRect(
        color = Color(0xFF0B0E14),
        topLeft = Offset(bladeStart, midY - h * 0.65f),
        size = Size((right - bladeStart).coerceAtLeast(1f), h * 1.3f),
        cornerRadius = CornerRadius(h * 0.6f),
    )
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(bladeStart, midY - h * 0.65f),
        size = Size((right - bladeStart).coerceAtLeast(1f), h * 1.3f),
        cornerRadius = CornerRadius(h * 0.6f),
        style = Stroke(0.9.dp.toPx()),
    )
    // Gold kojiri scabbard end cap
    drawRoundRect(
        color = Color(0xFFD4AF37),
        topLeft = Offset(right - 5.dp.toPx(), midY - h * 0.72f),
        size = Size(5.dp.toPx(), h * 1.44f),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )

    // Cream ray-skin (samegawa) hilt + crimson/black diamond tsuka-ito wrap
    drawRoundRect(
        color = Color(0xFFF3EAD8),
        topLeft = Offset(left, midY - h * 0.7f),
        size = Size(hiltW, h * 1.4f),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
    val wrapCount = 4
    val wrapStep = hiltW / wrapCount
    for (i in 0 until wrapCount) {
        val wx = left + i * wrapStep
        drawLine(Color(0xFF111114), Offset(wx, midY - h * 0.7f), Offset(wx + wrapStep, midY + h * 0.7f), 2.dp.toPx())
        drawLine(Color(0xFF991B1B), Offset(wx, midY + h * 0.7f), Offset(wx + wrapStep, midY - h * 0.7f), 1.4.dp.toPx())
    }
    // Gold kashira pommel
    drawRoundRect(
        color = Color(0xFFD4AF37),
        topLeft = Offset(left - 2.dp.toPx(), midY - h * 0.8f),
        size = Size(4.dp.toPx(), h * 1.6f),
        cornerRadius = CornerRadius(1.5.dp.toPx()),
    )

    // Forged steel Nichirin blade + animated wavy flame hamon edge
    if (tipX > bladeStart + 1f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1F2937), Color(0xFFE2E8F0), Color(0xFFF8FAFC)),
                startY = midY - h * 0.6f,
                endY = midY + h * 0.6f,
            ),
            topLeft = Offset(bladeStart, midY - h * 0.5f),
            size = Size(tipX - bladeStart, h),
            cornerRadius = CornerRadius(2.dp.toPx()),
        )
        // Wavy crimson-amber flame hamon temper line along the cutting edge
        val hamon = Path()
        val segs = 22
        for (i in 0..segs) {
            val t = i / segs.toFloat()
            val hx = bladeStart + (tipX - bladeStart) * t
            val hy = midY + h * 0.2f + sin(t * 20f - wave * 2f * PI.toFloat()) * (1.7.dp.toPx())
            if (i == 0) hamon.moveTo(hx, hy) else hamon.lineTo(hx, hy)
        }
        drawPath(hamon, Color(0xFFEF4444).copy(alpha = 0.85f + burst * 0.15f), style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        // Sweeping steel glint
        val glintX = bladeStart + (tipX - bladeStart) * wave
        drawLine(Color.White.copy(alpha = 0.88f), Offset(glintX - 4.dp.toPx(), midY - h * 0.45f), Offset(glintX + 4.dp.toPx(), midY + h * 0.45f), 2.dp.toPx(), StrokeCap.Round)
    }

    // Sculpted gold tsuba guard at hilt/blade junction
    drawRoundRect(
        color = Color(0xFFD4AF37),
        topLeft = Offset(bladeStart - 2.5.dp.toPx(), midY - h * 1.45f),
        size = Size(5.dp.toPx(), h * 2.9f),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )

    // Sharp glowing kissaki katana tip marker at current playback head
    val tipR = (5.2.dp.toPx() * scale).coerceAtMost(size.height * 0.42f)
    if (burst > 0.05f) {
        drawCircle(Color(0xFFFF6B2B).copy(alpha = 0.45f * burst), tipR * 1.9f, Offset(tipX, midY))
    }
    val kissaki = Path().apply {
        moveTo(tipX + tipR * 1.3f, midY)
        lineTo(tipX - tipR * 0.5f, midY - tipR * 0.72f)
        lineTo(tipX - tipR * 0.5f, midY + tipR * 0.72f)
        close()
    }
    drawPath(kissaki, Color(0xFFFFF7ED))
    drawPath(kissaki, Color(0xFFEF4444), style = Stroke(1.2.dp.toPx(), join = StrokeJoin.Miter))
}

private fun buildFivePointStar(cx: Float, cy: Float, outerR: Float, innerR: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i * 36.0 - 90.0) * (PI / 180.0)
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
