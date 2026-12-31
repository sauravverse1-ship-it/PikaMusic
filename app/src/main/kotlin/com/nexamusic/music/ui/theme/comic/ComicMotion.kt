package com.nexamusic.music.ui.theme.comic

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Centralized motion language & ink-craft modifiers for
 * **PIKA MUSIC — COMIC UNIVERSE 3.0** (Graphic Novel / Anime-Manga Edition).
 */
object ComicMotion {
    /** Crisp ink-stamp rebound for taps, toggles, and badges. */
    val StampSpring: SpringSpec<Float> = spring(dampingRatio = 0.44f, stiffness = 540f)

    /** Smooth damped spring for LP-sleeve cover swipes and panel slides. */
    val SleeveSpring: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 340f)

    /** Expressive pop spring for heart likes, active badges, and callouts. */
    val PopSpring: SpringSpec<Float> = spring(dampingRatio = 0.36f, stiffness = 480f)

    /** Clean page-turn easing for Cover / Lyrics / Queue transitions. */
    val PageEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    fun pageTween(durationMs: Int = 280): TweenSpec<Float> = tween(durationMs, easing = PageEasing)
}

/**
 * Variable-weight organic hand-inked border using [drawWithCache] (single cached [Path]).
 * At `irregularity = 0f` it renders a razor-crisp rectangle; higher values add subtle nib-pen wobble.
 */
fun Modifier.comicInkedBorder(
    color: Color,
    strokeWidth: Dp = 1.8.dp,
    cornerRadius: Dp = 12.dp,
    irregularity: Float = 0.2f,
    seed: Int = 31,
): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val r = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.45f)
    val sw = strokeWidth.toPx().coerceAtLeast(1f)
    val amp = (irregularity.coerceIn(0f, 1f) * 1.9f) * density
    val path = Path()

    fun wobble(t: Float, edgeId: Int): Float =
        if (amp <= 0.05f) 0f
        else (sin((t * 14.0 + seed * 0.7 + edgeId * 2.1)) * amp).toFloat()

    // Top edge
    path.moveTo(r, wobble(0f, 1))
    val segs = 10
    for (i in 1..segs) {
        val f = i.toFloat() / segs
        val x = r + (w - 2f * r) * f
        path.lineTo(x, wobble(f, 1))
    }
    path.quadraticTo(w, 0f, w, r)
    // Right edge
    for (i in 1..segs) {
        val f = i.toFloat() / segs
        val y = r + (h - 2f * r) * f
        path.lineTo(w + wobble(f, 2), y)
    }
    path.quadraticTo(w, h, w - r, h)
    // Bottom edge
    for (i in 1..segs) {
        val f = i.toFloat() / segs
        val x = w - r - (w - 2f * r) * f
        path.lineTo(x, h + wobble(f, 3))
    }
    path.quadraticTo(0f, h, 0f, h - r)
    // Left edge
    for (i in 1..segs) {
        val f = i.toFloat() / segs
        val y = h - r - (h - 2f * r) * f
        path.lineTo(wobble(f, 4), y)
    }
    path.quadraticTo(0f, 0f, r, wobble(0f, 1))
    path.close()

    onDrawWithContent {
        drawContent()
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Brief tastefully restrained CMYK chromatic misregistration flash on track skips / likes.
 * Pass [intensity] in `0f..1f`; zero cost when `<= 0.01f`.
 */
fun Modifier.comicCmykFlash(
    intensity: Float,
    cyanColor: Color = Color(0xFF00C2FF),
    redColor: Color = Color(0xFFE51E2A),
): Modifier = drawWithCache {
    val clamped = intensity.coerceIn(0f, 1f)
    onDrawWithContent {
        drawContent()
        if (clamped > 0.01f) {
            val shift = 3.5.dp.toPx() * clamped
            val alpha = clamped * 0.22f
            drawRect(
                color = redColor.copy(alpha = alpha),
                topLeft = Offset(-shift, 0f),
                size = size,
            )
            drawRect(
                color = cyanColor.copy(alpha = alpha),
                topLeft = Offset(shift, 0f),
                size = size,
            )
        }
    }
}
