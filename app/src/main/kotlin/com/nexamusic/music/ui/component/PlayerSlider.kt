/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.nexamusic.music.ui.utils.Motion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Slider
import com.nexamusic.music.constants.SliderStyle
import com.nexamusic.music.data.settings.AppSettings
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.utils.makeTimeString
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSliderTrack(
    sliderState: SliderState,
    modifier: Modifier = Modifier,
    colors: SliderColors = SliderDefaults.colors(),
    trackHeight: Dp = 10.dp,
    /**
     * Draws the Automix overlap the planner has lined up as a brighter stretch of the unplayed
     * bar, and sweeps a sheen along the bar while a mix is actually running. The planner has
     * published both facts since Automix landed; nothing read them, so the one part of the
     * feature the listener could have seen was the part that was missing.
     */
    showAutomix: Boolean = true,
) {
    val inactiveTrackColor = colors.inactiveTrackColor
    val activeTrackColor = colors.activeTrackColor
    val inactiveTickColor = colors.inactiveTickColor
    val activeTickColor = colors.activeTickColor
    val valueRange = sliderState.valueRange
    val mixing = showAutomix && AppSettings.smartMixInProgress.value

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(trackHeight)
        ) {
            drawTrack(
                stepsToTickFractions(sliderState.steps),
                0f,
                calcFraction(
                    valueRange.start,
                    valueRange.endInclusive,
                    sliderState.value.coerceIn(valueRange.start, valueRange.endInclusive)
                ),
                inactiveTrackColor,
                activeTrackColor,
                inactiveTickColor,
                activeTickColor,
                trackHeight,
                // Read inside the draw lambda on purpose: the planner republishes this every
                // 250 ms tick, and reading it here invalidates the draw phase only rather than
                // recomposing the player chrome around it.
                automixWindow = if (showAutomix) {
                    AppSettings.smartTransitionWindow.value?.fractionRange
                } else {
                    null
                },
                hookWindow = if (showAutomix) {
                    AppSettings.hookPlayWindow.value?.fractionRange
                } else {
                    null
                },
            )
        }
        // Composed only while a mix runs, not drawn conditionally: an infinite transition keeps
        // asking for frames for as long as it exists, so the cheap way to stop it costing
        // anything is for it not to exist. AnimatedVisibility keeps it alive through the exit
        // fade, so the sheen dies away with the mix instead of vanishing on its last frame.
        AnimatedVisibility(
            visible = mixing,
            enter = fadeIn(Motion.appear()),
            exit = fadeOut(Motion.appearExit()),
        ) {
            MixSheen(trackHeight = trackHeight)
        }
    }
}

/**
 * One soft highlight travelling the length of the bar, over and over, while two tracks are
 * being mixed.
 *
 * A travelling gradient rather than an opacity pulse: a pulse is what every loading shimmer in
 * every app means, and this is the opposite claim — not that the app is waiting, but that it is
 * doing something. It sweeps the whole bar rather than the played portion, because a mix
 * happens in the opening seconds of the incoming track, where the played portion is a few
 * percent of the width and a highlight crossing it is a flicker at the far left.
 */
@Composable
private fun MixSheen(trackHeight: Dp) {
    val transition = rememberInfiniteTransition(label = "mixSheen")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            // Long enough to read as a sweep rather than a flicker, slow enough not to compete
            // with the music for attention.
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "mixSheenPhase",
    )
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(trackHeight)
    ) {
        val band = size.width * SheenBandFraction
        // Enters fully off the left edge and leaves fully off the right, so the highlight
        // arrives and departs instead of materialising mid-bar.
        val centre = -band + (size.width + band * 2f) * phase
        drawRoundRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.5f to Color.White.copy(alpha = 0.6f),
                    1f to Color.Transparent,
                ),
                start = Offset(centre - band / 2f, 0f),
                end = Offset(centre + band / 2f, 0f),
            ),
            cornerRadius = CornerRadius(size.height / 2f),
        )
    }
}

/** Width of the travelling highlight, as a fraction of the whole bar. */
private const val SheenBandFraction = 0.7f

private fun DrawScope.drawTrack(
    tickFractions: FloatArray,
    activeRangeStart: Float,
    activeRangeEnd: Float,
    inactiveTrackColor: Color,
    activeTrackColor: Color,
    inactiveTickColor: Color,
    activeTickColor: Color,
    trackHeight: Dp = 2.dp,
    automixWindow: ClosedFloatingPointRange<Float>? = null,
    hookWindow: ClosedFloatingPointRange<Float>? = null,
) {
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val tickSize = 2.0.dp.toPx()
    val trackStrokeWidth = trackHeight.toPx()
    // Round caps bulge half the stroke width past each endpoint. Inset the line so the caps
    // land inside [0, size.width] instead of overshooting it — additiveChrome's saveLayer
    // clips to exactly that rect, which was cutting the caps off at both ends.
    val capInset = trackStrokeWidth / 2f
    val sliderLeft = Offset(capInset, center.y)
    val sliderRight = Offset(size.width - capInset, center.y)
    val sliderStart = if (isRtl) sliderRight else sliderLeft
    val sliderEnd = if (isRtl) sliderLeft else sliderRight
    drawLine(
        inactiveTrackColor,
        sliderStart,
        sliderEnd,
        trackStrokeWidth,
        StrokeCap.Round
    )
    val sliderValueEnd = Offset(
        sliderStart.x +
                (sliderEnd.x - sliderStart.x) * activeRangeEnd,
        center.y
    )
    val sliderValueStart = Offset(
        sliderStart.x +
                (sliderEnd.x - sliderStart.x) * activeRangeStart,
        center.y
    )
    // Highlight the full Hook-First playback window so listeners can see which part
    // and how much of the track will play before the next mix transition.
    hookWindow?.let { window ->
        val from = lerp(sliderStart, sliderEnd, window.start.coerceIn(0f, 1f))
        val to = lerp(sliderStart, sliderEnd, window.endInclusive.coerceIn(0f, 1f))
        if (abs(to.x - from.x) > 0.5f) {
            drawLine(
                activeTrackColor.copy(alpha = 0.30f),
                Offset(from.x, center.y),
                Offset(to.x, center.y),
                trackStrokeWidth * 1.65f,
                StrokeCap.Round,
            )
            drawLine(
                lerpColor(inactiveTrackColor, activeTrackColor, 0.72f),
                Offset(from.x, center.y),
                Offset(to.x, center.y),
                trackStrokeWidth,
                StrokeCap.Round,
            )
        }
    }
    // Under the played fill, and halfway between the two track colours: once the playhead
    // reaches the window the mix is no longer upcoming, and the ordinary progress colour
    // taking it over is what says so.
    automixWindow?.let { window ->
        val from = lerp(sliderStart, sliderEnd, window.start.coerceIn(0f, 1f))
        val to = lerp(sliderStart, sliderEnd, window.endInclusive.coerceIn(0f, 1f))
        if (abs(to.x - from.x) > 0.5f) {
            drawLine(
                lerpColor(inactiveTrackColor, activeTrackColor, 0.55f),
                Offset(from.x, center.y),
                Offset(to.x, center.y),
                trackStrokeWidth,
                StrokeCap.Round
            )
        }
    }
    drawLine(
        activeTrackColor,
        sliderValueStart,
        sliderValueEnd,
        trackStrokeWidth,
        StrokeCap.Round
    )
    // Keep start/end boundary ticks visible over the played fill so the hook span
    // remains clearly bracketed while playing inside it.
    hookWindow?.let { window ->
        val from = lerp(sliderStart, sliderEnd, window.start.coerceIn(0f, 1f))
        val to = lerp(sliderStart, sliderEnd, window.endInclusive.coerceIn(0f, 1f))
        if (abs(to.x - from.x) > 0.5f) {
            val tickHalf = maxOf(trackStrokeWidth * 0.85f, 5.dp.toPx())
            val tickWidth = 2.dp.toPx()
            drawLine(
                activeTrackColor,
                Offset(from.x, center.y - tickHalf),
                Offset(from.x, center.y + tickHalf),
                tickWidth,
                StrokeCap.Round,
            )
            drawLine(
                activeTrackColor,
                Offset(to.x, center.y - tickHalf),
                Offset(to.x, center.y + tickHalf),
                tickWidth,
                StrokeCap.Round,
            )
        }
    }
    for (tick in tickFractions) {
        val outsideFraction = tick > activeRangeEnd || tick < activeRangeStart
        drawCircle(
            color = if (outsideFraction) inactiveTickColor else activeTickColor,
            center = Offset(lerp(sliderStart, sliderEnd, tick).x, center.y),
            radius = tickSize / 2f
        )
    }
}

/**
 * Highlights the active DJ Hook playback segment on sliders that do not use [PlayerSliderTrack]
 * (such as the default Material 3 slider).
 */
@Composable
fun HookWindowRailOverlay(
    color: Color,
    horizontalInset: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp),
    ) {
        val window = AppSettings.hookPlayWindow.value?.fractionRange ?: return@Canvas
        val insetPx = horizontalInset.toPx()
        val usable = (size.width - insetPx * 2f).coerceAtLeast(1f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val startFrac = window.start.coerceIn(0f, 1f)
        val endFrac = window.endInclusive.coerceIn(0f, 1f)
        val fromX = if (isRtl) size.width - insetPx - usable * endFrac else insetPx + usable * startFrac
        val toX = if (isRtl) size.width - insetPx - usable * startFrac else insetPx + usable * endFrac
        if (toX <= fromX) return@Canvas

        val midY = size.height / 2f
        drawLine(
            color = color.copy(alpha = 0.28f),
            start = Offset(fromX, midY),
            end = Offset(toX, midY),
            strokeWidth = 9.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color.copy(alpha = 0.65f),
            start = Offset(fromX, midY),
            end = Offset(toX, midY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        val tickHalf = 6.dp.toPx()
        val tickStroke = 2.dp.toPx()
        drawLine(color, Offset(fromX, midY - tickHalf), Offset(fromX, midY + tickHalf), tickStroke, StrokeCap.Round)
        drawLine(color, Offset(toX, midY - tickHalf), Offset(toX, midY + tickHalf), tickStroke, StrokeCap.Round)
    }
}

/**
 * Compact pill rendered in the seek section showing the active remix window bounds,
 * total playback duration, and live countdown until the next hook transition.
 */
@Composable
fun HookPlaySummaryPill(
    positionMs: Long,
    accentColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val window = AppSettings.hookPlayWindow.value
    val visible = window != null && window.fractionRange != null
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(Motion.appear()),
        exit = fadeOut(Motion.appearExit()),
        modifier = modifier,
    ) {
        window?.let { hook ->
            val remSec = hook.remainingSecFrom(positionMs)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .background(textColor.copy(alpha = 0.08f), RoundedCornerShape(999.dp))
                    .border(0.5.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(accentColor, CircleShape),
                )
                Text(
                    text = "HOOK ${makeTimeString(hook.startMs)}–${makeTimeString(hook.endMs)} · ${hook.durationSec}s (-${remSec}s)",
                    style = AppTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = textColor.copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun stepsToTickFractions(steps: Int): FloatArray {
    return if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }
}

private fun calcFraction(a: Float, b: Float, pos: Float) =
    (if (b - a == 0f) 0f else (pos - a) / (b - a)).coerceIn(0f, 1f)

/**
 * Renders the styled custom seek bars (`REZERO_CLOCK`, `SLAYER_BLADE`, `LIQUID_GLASS`,
 * `NEO_PAPER`, `NEON_PULSE`, `VINYL_NEEDLE`) with interactive Material 3 scrubbing and
 * optional DJ Hook / Automix window awareness.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedPlayerSlider(
    style: SliderStyle,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    enabled: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    showAutomix: Boolean = true,
) {
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive.coerceAtLeast(valueRange.start)),
        valueRange = valueRange.start..valueRange.endInclusive.coerceAtLeast(valueRange.start + 0.001f),
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        thumb = { SpacerThumb() },
        track = { sliderState ->
            val range = sliderState.valueRange
            val fraction = calcFraction(range.start, range.endInclusive, sliderState.value)
            val hookWindow = if (showAutomix) AppSettings.hookPlayWindow.value?.fractionRange else null
            ThemedSeekBarCanvas(
                style = style,
                fraction = fraction,
                activeColor = activeColor,
                inactiveColor = inactiveColor,
                hookWindow = hookWindow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun SpacerThumb() {
    Box(Modifier.size(0.dp))
}

/** Draw-only canvas shared by the live player and the Player Theme preview cards. */
@Composable
fun ThemedSeekBarCanvas(
    style: SliderStyle,
    fraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    hookWindow: ClosedFloatingPointRange<Float>? = null,
) {
    val p = fraction.coerceIn(0f, 1f)
    val overrideControls = com.nexamusic.music.ui.theme.LocalThemeOverrideControls.current
    val decorSpec = if (overrideControls) com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current else null
    val themeActive = when (decorSpec?.theme) {
        com.nexamusic.music.ui.theme.AppDecorationTheme.REM_RAM -> Color(0xFF38BDF8)
        com.nexamusic.music.ui.theme.AppDecorationTheme.REZERO_SPIRIT -> Color(0xFFC4B5FD)
        com.nexamusic.music.ui.theme.AppDecorationTheme.INFINITE_VOID -> Color(0xFF60A5FA)
        com.nexamusic.music.ui.theme.AppDecorationTheme.COMET_TWILIGHT -> Color(0xFFFB7185)
        com.nexamusic.music.ui.theme.AppDecorationTheme.WINTER_CAROL -> Color(0xFFFDE68A)
        com.nexamusic.music.ui.theme.AppDecorationTheme.CHRISTMAS -> Color(0xFFFF3B30)
        com.nexamusic.music.ui.theme.AppDecorationTheme.DEATH_NOTE -> Color(0xFFDC2626)
        com.nexamusic.music.ui.theme.AppDecorationTheme.ATTACK_ON_TITAN -> Color(0xFFD97706)
        com.nexamusic.music.ui.theme.AppDecorationTheme.SLAYER_BLADE -> Color(0xFFFF6B2C)
        null -> activeColor
        else -> decorSpec.accentColor
    }
    val themeSecondary = when (decorSpec?.theme) {
        com.nexamusic.music.ui.theme.AppDecorationTheme.REM_RAM -> Color(0xFFF472B6)
        com.nexamusic.music.ui.theme.AppDecorationTheme.INFINITE_VOID -> Color(0xFFA78BFA)
        com.nexamusic.music.ui.theme.AppDecorationTheme.COMET_TWILIGHT -> Color(0xFF67E8F9)
        com.nexamusic.music.ui.theme.AppDecorationTheme.WINTER_CAROL -> Color(0xFF7DD3FC)
        com.nexamusic.music.ui.theme.AppDecorationTheme.CHRISTMAS -> Color(0xFFFDE68A)
        com.nexamusic.music.ui.theme.AppDecorationTheme.DEATH_NOTE -> Color(0xFFA8A29E)
        com.nexamusic.music.ui.theme.AppDecorationTheme.ATTACK_ON_TITAN -> Color(0xFF86EFAC)
        com.nexamusic.music.ui.theme.AppDecorationTheme.SLAYER_BLADE -> Color(0xFF10B981)
        null -> activeColor
        else -> decorSpec.particleSecondary.takeIf { it != Color.Transparent } ?: themeActive
    }
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val pad = 8.dp.toPx().coerceAtMost(size.width * 0.08f)
        val left = pad
        val right = (size.width - pad).coerceAtLeast(left + 1f)
        val usable = right - left
        val headX = left + usable * p

        // Draw subtle hook range underline if active.
        hookWindow?.let { w ->
            val hs = left + usable * w.start.coerceIn(0f, 1f)
            val he = left + usable * w.endInclusive.coerceIn(0f, 1f)
            if (he - hs > 1f) {
                drawLine(
                    color = themeActive.copy(alpha = 0.28f),
                    start = Offset(hs, midY),
                    end = Offset(he, midY),
                    strokeWidth = 10.dp.toPx().coerceAtMost(size.height * 0.72f),
                    cap = StrokeCap.Round,
                )
            }
        }
        if (decorSpec != null && headX - left > 1f) {
            // Subtle themed dual-color sheen rail so every theme tints its seekbar immediately.
            drawLine(
                brush = Brush.horizontalGradient(listOf(themeActive, themeSecondary), startX = left, endX = headX),
                start = Offset(left, midY),
                end = Offset(headX, midY),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                alpha = 0.65f,
            )
        }

        when (style) {
            SliderStyle.REZERO_CLOCK -> {
                val silver = lerpColor(activeColor, Color(0xFFBBD7FF), 0.55f)
                val violet = Color(0xFFB388FF)
                // Clockwork tick rail
                drawLine(inactiveColor, Offset(left, midY), Offset(right, midY), 2.dp.toPx(), StrokeCap.Round)
                val ticks = 12
                for (i in 0..ticks) {
                    val tx = left + usable * (i / ticks.toFloat())
                    val major = i % 3 == 0
                    val h = (if (major) 5.5.dp else 3.dp).toPx().coerceAtMost(size.height * 0.42f)
                    drawLine(
                        color = if (tx <= headX) silver.copy(alpha = 0.9f) else inactiveColor.copy(alpha = 0.7f),
                        start = Offset(tx, midY - h),
                        end = Offset(tx, midY + h),
                        strokeWidth = if (major) 1.6.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Icy astral mana glow trail
                if (headX > left) {
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(violet, silver, Color.White), left, headX),
                        start = Offset(left, midY),
                        end = Offset(headX, midY),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // Rotating frost-clock astrolabe thumb
                val r = 6.5.dp.toPx().coerceAtMost(size.height * 0.42f)
                drawCircle(violet.copy(alpha = 0.35f), r * 1.45f, Offset(headX, midY))
                drawCircle(Color(0xFF1A1530), r, Offset(headX, midY))
                drawCircle(silver, r, Offset(headX, midY), style = Stroke(1.6.dp.toPx()))
                rotate(degrees = p * 360f, pivot = Offset(headX, midY)) {
                    for (k in 0 until 4) {
                        val a = Math.toRadians(k * 90.0)
                        drawLine(
                            Color.White,
                            Offset(headX, midY),
                            Offset(headX + (cos(a) * r * 0.75f).toFloat(), midY + (sin(a) * r * 0.75f).toFloat()),
                            1.3.dp.toPx(),
                            StrokeCap.Round,
                        )
                    }
                }
            }

            SliderStyle.SLAYER_BLADE -> {
                val emerald = Color(0xFF10B981)
                val flame = Color(0xFFFF6B2B)
                val gold = Color(0xFFFFD166)
                val h = 4.5.dp.toPx().coerceAtMost(size.height * 0.38f)
                // Forged dark scabbard rail
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(left, midY - h / 2f),
                    size = Size(usable, h),
                    cornerRadius = CornerRadius(h / 2f),
                )
                // Flame / emerald katana blade fill
                if (headX > left) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(emerald, flame, gold), left, headX),
                        topLeft = Offset(left, midY - h / 2f),
                        size = Size(headX - left, h),
                        cornerRadius = CornerRadius(h / 2f),
                    )
                }
                // Angled katana slash diamond guard thumb
                val r = 6.dp.toPx().coerceAtMost(size.height * 0.40f)
                val bladeTip = Path().apply {
                    moveTo(headX + r * 1.15f, midY)
                    lineTo(headX, midY - r)
                    lineTo(headX - r * 0.75f, midY)
                    lineTo(headX, midY + r)
                    close()
                }
                drawCircle(flame.copy(alpha = 0.38f), r * 1.55f, Offset(headX, midY))
                drawPath(bladeTip, gold)
                drawPath(bladeTip, Color(0xFF0B0B0D), style = Stroke(1.3.dp.toPx(), join = StrokeJoin.Miter))
            }

            SliderStyle.LIQUID_GLASS -> {
                val h = 10.dp.toPx().coerceAtMost(size.height * 0.62f)
                drawRoundRect(
                    color = inactiveColor.copy(alpha = 0.45f),
                    topLeft = Offset(left, midY - h / 2f),
                    size = Size(usable, h),
                    cornerRadius = CornerRadius(h / 2f),
                )
                if (headX > left) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.72f), activeColor.copy(alpha = 0.85f)),
                            startY = midY - h / 2f,
                            endY = midY + h / 2f,
                        ),
                        topLeft = Offset(left, midY - h / 2f),
                        size = Size(headX - left, h),
                        cornerRadius = CornerRadius(h / 2f),
                    )
                }
                // Top specular glass ridge
                drawLine(
                    Color.White.copy(alpha = 0.48f),
                    Offset(left + h / 2f, midY - h * 0.28f),
                    Offset(right - h / 2f, midY - h * 0.28f),
                    1.2.dp.toPx(),
                    StrokeCap.Round,
                )
                // Glass pill thumb
                val tw = 14.dp.toPx().coerceAtMost(size.height * 0.78f)
                val th = 12.dp.toPx().coerceAtMost(size.height * 0.72f)
                drawRoundRect(
                    Color.White.copy(alpha = 0.90f),
                    topLeft = Offset(headX - tw / 2f, midY - th / 2f),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(th / 2f),
                )
                drawRoundRect(
                    Color.White.copy(alpha = 0.95f),
                    topLeft = Offset(headX - tw / 2f, midY - th / 2f),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(th / 2f),
                    style = Stroke(1.2.dp.toPx()),
                )
            }

            SliderStyle.NEO_PAPER -> {
                val h = 9.dp.toPx().coerceAtMost(size.height * 0.56f)
                val off = 2.dp.toPx()
                val ink = Color(0xFF141210)
                // Hard offset ink shadow
                drawRect(
                    color = ink,
                    topLeft = Offset(left + off, midY - h / 2f + off),
                    size = Size(usable, h),
                )
                // Cream paper slot
                drawRect(
                    color = Color(0xFFF6F1E7),
                    topLeft = Offset(left, midY - h / 2f),
                    size = Size(usable, h),
                )
                // Acid-yellow / active fill block
                if (headX > left) {
                    drawRect(
                        color = lerpColor(activeColor, Color(0xFFF5D547), 0.5f),
                        topLeft = Offset(left, midY - h / 2f),
                        size = Size(headX - left, h),
                    )
                }
                drawRect(
                    color = ink,
                    topLeft = Offset(left, midY - h / 2f),
                    size = Size(usable, h),
                    style = Stroke(1.6.dp.toPx()),
                )
                // Hard-bordered tilted stamp thumb
                val s = 11.dp.toPx().coerceAtMost(size.height * 0.68f)
                rotate(degrees = 10f, pivot = Offset(headX, midY)) {
                    drawRect(ink, Offset(headX - s / 2f + 1.5.dp.toPx(), midY - s / 2f + 1.5.dp.toPx()), Size(s, s))
                    drawRect(Color(0xFFFF705F), Offset(headX - s / 2f, midY - s / 2f), Size(s, s))
                    drawRect(ink, Offset(headX - s / 2f, midY - s / 2f), Size(s, s), style = Stroke(1.6.dp.toPx()))
                }
            }

            SliderStyle.NEON_PULSE -> {
                val dots = 22
                val dotGap = usable / (dots - 1).coerceAtLeast(1)
                for (i in 0 until dots) {
                    val x = left + i * dotGap
                    val lit = x <= headX
                    val nearHead = abs(x - headX) < dotGap * 1.1f
                    val baseR = (if (lit) 3.dp else 2.2.dp).toPx().coerceAtMost(size.height * 0.28f)
                    val r = if (nearHead) baseR * 1.45f else baseR
                    if (nearHead) {
                        drawCircle(activeColor.copy(alpha = 0.35f), r * 1.65f, Offset(x, midY))
                    }
                    drawCircle(
                        color = if (lit) activeColor else inactiveColor,
                        radius = r,
                        center = Offset(x, midY),
                    )
                }
            }

            SliderStyle.VINYL_NEEDLE -> {
                // Ultra-minimal hairline track + turntable tonearm vertical needle
                drawLine(inactiveColor.copy(alpha = 0.55f), Offset(left, midY), Offset(right, midY), 1.8.dp.toPx(), StrokeCap.Round)
                if (headX > left) {
                    drawLine(activeColor, Offset(left, midY), Offset(headX, midY), 2.4.dp.toPx(), StrokeCap.Round)
                }
                val needleH = 14.dp.toPx().coerceAtMost(size.height * 0.85f)
                drawLine(activeColor, Offset(headX, midY - needleH / 2f), Offset(headX, midY + needleH / 2f), 3.dp.toPx(), StrokeCap.Round)
                drawCircle(Color.White, 2.dp.toPx(), Offset(headX, midY - needleH / 2f))
            }

            else -> {
                drawLine(inactiveColor, Offset(left, midY), Offset(right, midY), 4.dp.toPx(), StrokeCap.Round)
                drawLine(activeColor, Offset(left, midY), Offset(headX, midY), 4.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
