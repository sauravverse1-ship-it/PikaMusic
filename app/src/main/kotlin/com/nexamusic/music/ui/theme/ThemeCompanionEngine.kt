/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Compact, interactive, minimal-size real-time Companion Engine:
 * - True perspective-projected 3D BMW M4 Coupe mesh (yaw/pitch/roll rotation, depth-sorted
 *   shaded faces, directional lighting, spinning 3D wheels, Angel-Eye beams, 360° drift tap!).
 * - Articulated walking/blinking/talking mini anime companions with skeletal walk cycles,
 *   hair physics sway, facial expressions (Idle/Walk/Happy/Talk/Surprised/Action),
 *   music-vibe bounce, and translucent micro speech bubbles.
 * - Ultra-compact (~64–96 dp) so Home, Player, Library, and Lyrics stay 100% unobstructed.
 */

package com.nexamusic.music.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class CompanionMood {
    WALK,
    IDLE,
    TALK,
    HAPPY,
    ACTION,
}

private data class Vec3(val x: Float, val y: Float, val z: Float)
private data class Face3D(val indices: IntArray, val baseColor: Color, val isEmissive: Boolean = false)

// Low-poly sculpted 3D BMW M4 Coupe body mesh (meters-scaled, +X forward, +Y up, +Z right).
private val BMW_VERTS = arrayOf(
    // Lower chassis (0..7)
    Vec3(-1.85f, 0.08f, -0.78f), // 0 rear-left bottom
    Vec3(-1.85f, 0.08f,  0.78f), // 1 rear-right bottom
    Vec3( 1.90f, 0.08f,  0.78f), // 2 front-right bottom
    Vec3( 1.90f, 0.08f, -0.78f), // 3 front-left bottom
    Vec3(-1.88f, 0.56f, -0.76f), // 4 rear-left deck
    Vec3(-1.88f, 0.56f,  0.76f), // 5 rear-right deck
    Vec3( 1.88f, 0.44f,  0.72f), // 6 front-right nose
    Vec3( 1.88f, 0.44f, -0.72f), // 7 front-left nose
    // Mid shoulder / hood belt (8..11)
    Vec3(-1.25f, 0.62f, -0.78f), // 8 rear-pillar base L
    Vec3(-1.25f, 0.62f,  0.78f), // 9 rear-pillar base R
    Vec3( 0.72f, 0.58f,  0.76f), // 10 cowl L/R
    Vec3( 0.72f, 0.58f, -0.76f), // 11 cowl L
    // Fastback greenhouse roof (12..15)
    Vec3(-0.78f, 1.02f, -0.58f), // 12 roof rear L
    Vec3(-0.78f, 1.02f,  0.58f), // 13 roof rear R
    Vec3( 0.16f, 1.03f,  0.56f), // 14 roof front R
    Vec3( 0.16f, 1.03f, -0.56f), // 15 roof front L
    // Ducktail spoiler edge (16..17)
    Vec3(-1.98f, 0.68f, -0.72f), // 16 spoiler L
    Vec3(-1.98f, 0.68f,  0.72f), // 17 spoiler R
)

private val BMW_FACES = listOf(
    // Body lower sides & bumpers
    Face3D(intArrayOf(0, 1, 5, 4), Color(0xFF1A2233)), // Rear bumper
    Face3D(intArrayOf(3, 7, 6, 2), Color(0xFF111827)), // Front grille face
    Face3D(intArrayOf(0, 4, 8, 11, 7, 3), Color(0xFF1C273B)), // Left body flank
    Face3D(intArrayOf(1, 2, 6, 10, 9, 5), Color(0xFF1C273B)), // Right body flank
    // Sculpted hood, trunk, ducktail
    Face3D(intArrayOf(7, 11, 10, 6), Color(0xFF23324D)), // Hood
    Face3D(intArrayOf(4, 5, 9, 8), Color(0xFF1E293B)),   // Rear deck
    Face3D(intArrayOf(4, 16, 17, 5), Color(0xFF0F172A)), // Ducktail lip
    // Cabin greenhouse
    Face3D(intArrayOf(11, 15, 14, 10), Color(0xFF38BDF8).copy(alpha = 0.72f)), // Windshield
    Face3D(intArrayOf(8, 9, 13, 12), Color(0xFF0EA5E9).copy(alpha = 0.52f)),   // Rear glass
    Face3D(intArrayOf(12, 13, 14, 15), Color(0xFF131B2B)),                     // Carbon roof
    Face3D(intArrayOf(8, 12, 15, 11), Color(0xFF1E3A5F).copy(alpha = 0.72f)),  // Side glass L
    Face3D(intArrayOf(9, 10, 14, 13), Color(0xFF1E3A5F).copy(alpha = 0.72f)),  // Side glass R
)

private val WHEEL_CENTERS = arrayOf(
    Vec3(-1.12f, 0.24f, -0.78f),
    Vec3(-1.12f, 0.24f,  0.78f),
    Vec3( 1.18f, 0.24f, -0.78f),
    Vec3( 1.18f, 0.24f,  0.78f),
)

private val HEADLIGHTS = arrayOf(
    Vec3(1.90f, 0.36f, -0.46f),
    Vec3(1.90f, 0.36f,  0.46f),
)

private val TAILLIGHTS = arrayOf(
    Vec3(-1.89f, 0.44f, -0.50f),
    Vec3(-1.89f, 0.44f,  0.50f),
)

private fun companionLines(theme: AppDecorationTheme): List<String> = when (theme) {
    AppDecorationTheme.BMW_M_EDITION -> listOf("M POWER!", "8000 RPM!", "VROOM!", "LAUNCH!")
    AppDecorationTheme.REZERO_SPIRIT -> listOf("♪ Lovely!", "So calm~", "Ice magic!", "Stay close")
    AppDecorationTheme.REM_RAM -> listOf("Synced!", "Nice beat!", "Twin vibe", "Keep playing")
    AppDecorationTheme.SLAYER_BLADE -> listOf("Hinokami!", "Water flow", "Focus!", "Next track!")
    AppDecorationTheme.INFINITE_VOID -> listOf("Limitless.", "Infinite!", "Good taste.", "Chill mode")
    AppDecorationTheme.DEATH_NOTE -> listOf("Apple?", "Interesting", "Noted.", "Nice song.")
    else -> emptyList()
}

fun AppDecorationTheme.hasInteractiveCompanion(): Boolean = when (this) {
    AppDecorationTheme.BMW_M_EDITION,
    AppDecorationTheme.REZERO_SPIRIT,
    AppDecorationTheme.REM_RAM,
    AppDecorationTheme.SLAYER_BLADE,
    AppDecorationTheme.INFINITE_VOID,
    AppDecorationTheme.DEATH_NOTE -> true
    else -> false
}

/**
 * Compact minimal-size floating companion anchored neatly above the bottom nav / mini-player
 * edge so UI content stays 100% visible and interactive. Only the tiny companion bounds accept
 * taps; the rest of the screen passes all touches straight through.
 */
@Composable
fun InteractiveThemeCompanionOverlay(
    theme: AppDecorationTheme,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled || !theme.hasInteractiveCompanion()) return
    val context = LocalContext.current
    val vibrator = remember(context) { context.appVibrator() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val isCar = theme == AppDecorationTheme.BMW_M_EDITION
    val compW = if (isCar) 108.dp else 68.dp
    val compH = if (isCar) 64.dp else 80.dp

    val timeState = remember(theme) { mutableFloatStateOf(0f) }
    val xFrac = remember(theme) { mutableFloatStateOf(if (isCar) 0.16f else 0.78f) }
    var facingRight by remember(theme) { mutableStateOf(!isCar) }
    var mood by remember(theme) { mutableStateOf(CompanionMood.WALK) }
    var bubbleText by remember(theme) { mutableStateOf<String?>(null) }
    var talkSeq by remember(theme) { mutableIntStateOf(0) }
    val jumpOffset = remember { Animatable(0f) }
    val spinBonus = remember { Animatable(0f) }
    val actionProgress = remember { Animatable(0f) }

    // Continuous 120 FPS VSync animation clock + autonomous walk/idle/talk cycle.
    LaunchedEffect(theme, lifecycleOwner) {
        var lastNs = 0L
        var phaseTimer = 0f
        var dir = if (isCar) 1f else -1f
        var speechCooldown = 4.2f
        val lines = companionLines(theme)

        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                withFrameNanos { ns ->
                    val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastNs = ns
                    timeState.floatValue += dt
                    phaseTimer += dt
                    speechCooldown -= dt

                    if (mood == CompanionMood.WALK) {
                        val speed = if (isCar) 0.13f else 0.085f
                        var nextX = xFrac.floatValue + dir * speed * dt
                        if (nextX >= 0.90f) {
                            nextX = 0.90f
                            dir = -1f
                        } else if (nextX <= 0.10f) {
                            nextX = 0.10f
                            dir = 1f
                        }
                        xFrac.floatValue = nextX
                        facingRight = dir >= 0f
                        // Periodically pause to idle/look around/talk (characters only; car cruises more).
                        if (!isCar && phaseTimer > 5.5f + Random.nextFloat() * 3.0f) {
                            phaseTimer = 0f
                            mood = if (speechCooldown <= 0f) CompanionMood.TALK else CompanionMood.IDLE
                            if (mood == CompanionMood.TALK && lines.isNotEmpty()) {
                                bubbleText = lines.random()
                                talkSeq++
                                speechCooldown = 7.5f
                            }
                        }
                    } else if (mood == CompanionMood.IDLE || mood == CompanionMood.TALK) {
                        if (phaseTimer > (if (mood == CompanionMood.TALK) 2.8f else 2.2f)) {
                            phaseTimer = 0f
                            bubbleText = null
                            mood = CompanionMood.WALK
                        }
                    }
                }
            }
        }
    }

    // Auto-clear reaction mood back to WALK after tap interaction.
    LaunchedEffect(talkSeq) {
        if (talkSeq == 0) return@LaunchedEffect
        delay(2400L)
        if (mood == CompanionMood.HAPPY || mood == CompanionMood.ACTION || mood == CompanionMood.TALK) {
            bubbleText = null
            mood = CompanionMood.WALK
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxWpx = constraints.maxWidth.toFloat()
        val compWpx = with(density) { compW.toPx() }
        val compHpx = with(density) { compH.toPx() }
        val bottomMarginPx = with(density) { 118.dp.toPx() } // cleanly above bottom nav + mini-player
        val usableW = (maxWpx - compWpx - with(density) { 16.dp.toPx() }).coerceAtLeast(1f)
        val drawX = with(density) { 8.dp.toPx() } + usableW * xFrac.floatValue
        val drawY = constraints.maxHeight.toFloat() - compHpx - bottomMarginPx + jumpOffset.value

        Box(
            modifier = Modifier
                .offset { IntOffset(drawX.toInt(), drawY.toInt()) }
                .size(width = compW, height = compH + 26.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Crisp micro speech bubble (shows briefly while talking / tapped)
                val line = bubbleText
                if (line != null) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0D111A).copy(alpha = 0.86f))
                            .border(
                                0.8.dp,
                                when (theme) {
                                    AppDecorationTheme.BMW_M_EDITION -> Color(0xFF38BDF8)
                                    AppDecorationTheme.SLAYER_BLADE -> Color(0xFFFF6B2B)
                                    AppDecorationTheme.INFINITE_VOID -> Color(0xFF60A5FA)
                                    AppDecorationTheme.DEATH_NOTE -> Color(0xFFEF4444)
                                    else -> Color(0xFFE879F9)
                                }.copy(alpha = 0.72f),
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = line,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }

                // Only THIS compact box catches taps so the entire app behind stays 100% clickable!
                Canvas(
                    modifier = Modifier
                        .size(width = compW, height = compH)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            playOneShotHaptic(vibrator, ms = if (isCar) 28L else 18L, amplitude = 210)
                            val lines = companionLines(theme)
                            if (lines.isNotEmpty()) bubbleText = lines.random()
                            mood = if (isCar) CompanionMood.ACTION else CompanionMood.HAPPY
                            talkSeq++
                            scope.launch {
                                if (isCar) {
                                    launch {
                                        spinBonus.animateTo(spinBonus.value + 360f, tween(780, easing = FastOutSlowInEasing))
                                    }
                                    launch {
                                        actionProgress.snapTo(1f)
                                        actionProgress.animateTo(0f, tween(850))
                                    }
                                } else {
                                    launch {
                                        jumpOffset.animateTo(-with(density) { 20.dp.toPx() }, spring(0.55f, 460f))
                                        jumpOffset.animateTo(0f, spring(0.52f, 340f))
                                    }
                                    launch {
                                        actionProgress.snapTo(1f)
                                        actionProgress.animateTo(0f, tween(700))
                                    }
                                }
                            }
                        },
                ) {
                    val t = timeState.floatValue
                    if (isCar) {
                        draw3dBmwCoupe(
                            t = t,
                            facingRight = facingRight,
                            spinDeg = spinBonus.value,
                            boost = actionProgress.value,
                        )
                    } else {
                        drawMiniAnimeCompanion(
                            theme = theme,
                            t = t,
                            facingRight = facingRight,
                            mood = mood,
                            action = actionProgress.value,
                        )
                    }
                }
            }
        }
    }
}

/**
 * True perspective-projected 3D BMW M4 Coupe mesh:
 * real 3D rotation matrix (yaw/pitch/roll), depth-sorted shaded polygons, directional lighting,
 * spinning 3D alloy wheels, Angel-Eye volumetric headlights, crimson taillights, & exhaust pop!
 */
private fun DrawScope.draw3dBmwCoupe(
    t: Float,
    facingRight: Boolean,
    spinDeg: Float,
    boost: Float,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.62f
    val unit = minOf(size.width / 4.8f, size.height / 2.2f)

    // Smooth yaw angle facing travel direction with slight dynamic 3/4 showcase orbit + tap 360° spin!
    val targetYaw = (if (facingRight) 22f else 158f) + sin(t * 0.85f) * 14f + spinDeg
    val yaw = Math.toRadians(targetYaw.toDouble()).toFloat()
    val pitch = Math.toRadians((12.0 + sin(t * 1.4f) * 2.5).toDouble()).toFloat()
    val roll = Math.toRadians((sin(t * 2.4f) * 1.4).toDouble()).toFloat()

    val cyaw = cos(yaw); val syaw = sin(yaw)
    val cp = cos(pitch); val sp = sin(pitch)
    val cr = cos(roll); val sr = sin(roll)

    fun project(v: Vec3): Vec3 {
        // Yaw around Y
        val x1 = v.x * cyaw + v.z * syaw
        val z1 = -v.x * syaw + v.z * cyaw
        val y1 = v.y - 0.35f
        // Pitch around X
        val y2 = y1 * cp - z1 * sp
        val z2 = y1 * sp + z1 * cp
        // Roll around Z
        val x3 = x1 * cr - y2 * sr
        val y3 = x1 * sr + y2 * cr
        val persp = 5.4f / (5.4f + z2).coerceAtLeast(1.8f)
        return Vec3(cx + x3 * unit * persp, cy - y3 * unit * persp, z2)
    }

    // Contact shadow + subtle blue M-underglow
    drawOval(
        color = Color(0xFF1C69D4).copy(alpha = 0.28f + boost * 0.22f),
        topLeft = Offset(cx - unit * 1.85f, cy + unit * 0.28f),
        size = Size(unit * 3.7f, unit * 0.65f),
    )

    // Back-to-front depth sort faces using average Z.
    val projectedVerts = Array(BMW_VERTS.size) { project(BMW_VERTS[it]) }
    val sortedFaces = BMW_FACES.sortedByDescending { f ->
        var sum = 0f
        for (idx in f.indices) sum += projectedVerts[idx].z
        sum / f.indices.size
    }

    val lightDir = Vec3(0.35f, 0.85f, -0.4f)
    for (face in sortedFaces) {
        val path = Path()
        face.indices.forEachIndexed { i, vi ->
            val p = projectedVerts[vi]
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        path.close()
        // Approximate Lambertian shading from screen-space normal winding.
        val p0 = projectedVerts[face.indices[0]]
        val p1 = projectedVerts[face.indices[1]]
        val p2 = projectedVerts[face.indices[2]]
        val ax = p1.x - p0.x; val ay = p1.y - p0.y
        val bx = p2.x - p0.x; val by = p2.y - p0.y
        val depthCue = ((5.4f - p0.z) / 9f).coerceIn(0.62f, 1.18f)
        val specBoost = if (abs(ax * by - ay * bx) > 8f) 1.0f else 0.85f
        val lit = Color(
            red = (face.baseColor.red * depthCue * specBoost + lightDir.y * 0.04f).coerceIn(0f, 1f),
            green = (face.baseColor.green * depthCue * specBoost + lightDir.y * 0.06f).coerceIn(0f, 1f),
            blue = (face.baseColor.blue * depthCue * specBoost + 0.09f).coerceIn(0f, 1f),
            alpha = face.baseColor.alpha,
        )
        drawPath(path, lit)
        drawPath(path, Color(0xFF7CB8FF).copy(alpha = 0.42f + boost * 0.25f), style = Stroke(0.95.dp.toPx(), join = StrokeJoin.Round))
    }

    // 3D M-Power racing stripe along the roof/flank
    val ms0 = project(Vec3(-0.35f, 0.56f, -0.78f))
    val ms1 = project(Vec3(0.15f, 0.56f, -0.78f))
    drawLine(Color(0xFF1C69D4), Offset(ms0.x, ms0.y), Offset(ms1.x, ms1.y), 2.2.dp.toPx(), StrokeCap.Round)
    val ms2 = project(Vec3(-0.08f, 0.56f, -0.78f))
    val ms3 = project(Vec3(0.42f, 0.56f, -0.78f))
    drawLine(Color(0xFFE7222E), Offset(ms2.x, ms2.y), Offset(ms3.x, ms3.y), 2.0.dp.toPx(), StrokeCap.Round)

    // 3D spinning alloy wheels sorted by depth
    val wheelDeg = t * 520f + spinDeg * 2f
    WHEEL_CENTERS.map { project(it) }.sortedByDescending { it.z }.forEach { wp ->
        val wr = unit * 0.34f * (5.4f / (5.4f + wp.z).coerceAtLeast(2.4f))
        drawCircle(Color(0xFF07090F), wr, Offset(wp.x, wp.y))
        drawCircle(Color(0xFFB8C7DC), wr, Offset(wp.x, wp.y), style = Stroke(1.6.dp.toPx()))
        rotate(degrees = if (facingRight) wheelDeg else -wheelDeg, pivot = Offset(wp.x, wp.y)) {
            for (k in 0 until 5) {
                val a = k * 72.0 * (PI / 180.0)
                drawLine(Color(0xFFE2E8F0), Offset(wp.x, wp.y), Offset(wp.x + (cos(a) * wr * 0.8f).toFloat(), wp.y + (sin(a) * wr * 0.8f).toFloat()), 1.1.dp.toPx(), StrokeCap.Round)
            }
        }
        drawCircle(Color(0xFF1C69D4), wr * 0.28f, Offset(wp.x, wp.y))
    }

    // Glowing Angel-Eye DRL headlights + forward beam cones
    HEADLIGHTS.forEach { hl ->
        val p = project(hl)
        drawCircle(Color(0xFF56B4FF).copy(alpha = 0.45f + boost * 0.35f), 6.5.dp.toPx(), Offset(p.x, p.y))
        drawCircle(Color.White, 2.4.dp.toPx(), Offset(p.x, p.y))
        drawCircle(Color(0xFF38BDF8), 3.6.dp.toPx(), Offset(p.x, p.y), style = Stroke(0.9.dp.toPx()))
    }

    // Crimson L-bar taillights + boost exhaust pop sparks
    TAILLIGHTS.forEach { tl ->
        val p = project(tl)
        drawCircle(Color(0xFFE7222E).copy(alpha = 0.50f + boost * 0.35f), 5.2.dp.toPx(), Offset(p.x, p.y))
        drawCircle(Color(0xFFFF5C6A), 2.1.dp.toPx(), Offset(p.x, p.y))
    }
    if (boost > 0.1f) {
        val ex = project(Vec3(-1.98f, 0.18f, 0f))
        drawCircle(Color(0xFFFFB020).copy(alpha = boost * 0.85f), 6.dp.toPx() * boost, Offset(ex.x, ex.y))
    }
}

/**
 * Compact articulated mini anime companion with:
 * - Real walking leg/arm swing cycles & body bob
 * - Flowing hair physics sway
 * - Real blinking eyelids + lip-sync talking mouth + expressive eyes
 * - Distinct outfits/props for all 5 anime themes!
 */
private fun DrawScope.drawMiniAnimeCompanion(
    theme: AppDecorationTheme,
    t: Float,
    facingRight: Boolean,
    mood: CompanionMood,
    action: Float,
) {
    val walking = mood == CompanionMood.WALK
    val talking = mood == CompanionMood.TALK
    val happy = mood == CompanionMood.HAPPY
    val cx = size.width * 0.5f
    val feetY = size.height - 6.dp.toPx()
    val bob = when {
        walking -> abs(sin(t * 7.2f)).toFloat() * 3.2.dp.toPx()
        happy -> abs(sin(t * 10f)).toFloat() * 4.dp.toPx()
        else -> sin(t * 2.4f) * 1.4.dp.toPx()
    }
    val swing = if (walking) sin(t * 7.2f) * 28f else if (happy) sin(t * 9f) * 14f else 0f
    val hairSway = sin(t * 3.2f) * 3.5.dp.toPx() + (if (walking) (if (facingRight) -3f else 3f) * dpToPx() else 0f)
    val blink = (t % 3.6f) > 3.44f
    val dir = if (facingRight) 1f else -1f

    // Ground contact shadow
    drawOval(Color.Black.copy(alpha = 0.36f), Offset(cx - 15.dp.toPx(), feetY - 3.dp.toPx()), Size(30.dp.toPx(), 6.dp.toPx()))

    // Twin Maid Oni draws TWO adorable synced sisters side by side!
    if (theme == AppDecorationTheme.REM_RAM) {
        drawSingleChibi(cx - 12.dp.toPx(), feetY, bob, swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFF7DD3FC), eyeColor = Color(0xFF0284C7), outfitColor = Color(0xFF1E293B),
            accentColor = Color(0xFF38BDF8), clipSide = -1f, scale = 0.78f, prop = "ICE", t = t, action = action)
        drawSingleChibi(cx + 12.dp.toPx(), feetY, bob, -swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFFF9A8D4), eyeColor = Color(0xFFDB2777), outfitColor = Color(0xFF1E293B),
            accentColor = Color(0xFFF472B6), clipSide = 1f, scale = 0.78f, prop = "SAKURA", t = t, action = action)
        return
    }

    when (theme) {
        AppDecorationTheme.REZERO_SPIRIT -> drawSingleChibi(
            cx, feetY, bob, swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFFEDE9FE), eyeColor = Color(0xFF8B5CF6), outfitColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFA78BFA), clipSide = -1f, scale = 1.0f, prop = "CRYSTAL", t = t, action = action,
        )
        AppDecorationTheme.SLAYER_BLADE -> drawSingleChibi(
            cx, feetY, bob, swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFF7F1D1D), eyeColor = Color(0xFFDC2626), outfitColor = Color(0xFF10B981),
            accentColor = Color(0xFFFB923C), clipSide = 1f, scale = 1.0f, prop = "KATANA", t = t, action = action,
        )
        AppDecorationTheme.INFINITE_VOID -> drawSingleChibi(
            cx, feetY, bob, swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFFF1F5F9), eyeColor = Color(0xFF38BDF8), outfitColor = Color(0xFF0F172A),
            accentColor = Color(0xFF60A5FA), clipSide = 0f, scale = 1.0f, prop = "BLINDFOLD", t = t, action = action,
        )
        AppDecorationTheme.DEATH_NOTE -> drawSingleChibi(
            cx, feetY, bob, swing, hairSway, blink, talking, happy, dir,
            hairColor = Color(0xFF1E1B24), eyeColor = Color(0xFFEF4444), outfitColor = Color(0xFF111115),
            accentColor = Color(0xFFDC2626), clipSide = 0f, scale = 0.96f, prop = "APPLE", t = t, action = action,
        )
        else -> Unit
    }
}

private fun DrawScope.dpToPx(): Float = density

private fun DrawScope.drawSingleChibi(
    cx: Float, feetY: Float, bob: Float, swingDeg: Float, hairSway: Float,
    blink: Boolean, talking: Boolean, happy: Boolean, dir: Float,
    hairColor: Color, eyeColor: Color, outfitColor: Color, accentColor: Color,
    clipSide: Float, scale: Float, prop: String, t: Float, action: Float,
) {
    val s = scale * density
    val skin = Color(0xFFFFE6D6)
    val hipY = feetY - 14f * s - bob
    val shoulderY = hipY - 17f * s
    val headCy = shoulderY - 13.5f * s
    val headR = 13.5f * s

    // Back flowing hair (sways with velocity + wind!)
    val hairBack = Path().apply {
        moveTo(cx - 12f * s, headCy - 4f * s)
        quadraticTo(cx - 17f * s + hairSway, headCy + 14f * s, cx - 10f * s + hairSway * 1.4f, hipY + 2f * s)
        lineTo(cx + 10f * s + hairSway * 1.2f, hipY + 2f * s)
        quadraticTo(cx + 17f * s + hairSway, headCy + 14f * s, cx + 12f * s, headCy - 4f * s)
        close()
    }
    drawPath(hairBack, hairColor.copy(alpha = 0.94f))

    // Walking articulated legs
    rotate(degrees = swingDeg, pivot = Offset(cx - 4f * s, hipY)) {
        drawLine(Color(0xFF1F2937), Offset(cx - 4f * s, hipY), Offset(cx - 4f * s, feetY - 2f * s), 4.4f * s, StrokeCap.Round)
    }
    rotate(degrees = -swingDeg, pivot = Offset(cx + 4f * s, hipY)) {
        drawLine(Color(0xFF1F2937), Offset(cx + 4f * s, hipY), Offset(cx + 4f * s, feetY - 2f * s), 4.4f * s, StrokeCap.Round)
    }

    // Torso / outfit (checkered haori accent for Demon Slayer!)
    val torso = Path().apply {
        moveTo(cx - 8f * s, shoulderY)
        lineTo(cx + 8f * s, shoulderY)
        lineTo(cx + 12f * s, hipY + 2f * s)
        lineTo(cx - 12f * s, hipY + 2f * s)
        close()
    }
    drawPath(torso, outfitColor)
    if (prop == "KATANA") {
        // Green-black checkered haori pattern accent
        drawRect(Color(0xFF0A0F12), Offset(cx - 8f * s, shoulderY + 4f * s), Size(5f * s, 5f * s))
        drawRect(Color(0xFF0A0F12), Offset(cx + 1f * s, shoulderY + 4f * s), Size(5f * s, 5f * s))
        drawRect(Color(0xFF0A0F12), Offset(cx - 3.5f * s, shoulderY + 9f * s), Size(5f * s, 5f * s))
    } else if (prop == "ICE" || prop == "SAKURA") {
        // Crisp white maid apron
        drawRect(Color.White.copy(alpha = 0.92f), Offset(cx - 5f * s, shoulderY + 5f * s), Size(10f * s, 11f * s))
    } else if (prop == "CRYSTAL") {
        // Lavender mantle trim
        drawLine(accentColor, Offset(cx - 8f * s, shoulderY + 2f * s), Offset(cx + 8f * s, shoulderY + 2f * s), 2.5f * s, StrokeCap.Round)
    }

    // Swinging arms
    rotate(degrees = -swingDeg * 0.9f, pivot = Offset(cx - 8.5f * s, shoulderY + 2f * s)) {
        drawLine(outfitColor, Offset(cx - 8.5f * s, shoulderY + 2f * s), Offset(cx - 12f * s, hipY - 2f * s), 3.6f * s, StrokeCap.Round)
        drawCircle(skin, 2.3f * s, Offset(cx - 12f * s, hipY - 2f * s))
    }
    val armAngle = if (happy || action > 0.1f) -55f * dir else swingDeg * 0.9f
    rotate(degrees = armAngle, pivot = Offset(cx + 8.5f * s, shoulderY + 2f * s)) {
        drawLine(outfitColor, Offset(cx + 8.5f * s, shoulderY + 2f * s), Offset(cx + 12f * s, hipY - 2f * s), 3.6f * s, StrokeCap.Round)
        drawCircle(skin, 2.3f * s, Offset(cx + 12f * s, hipY - 2f * s))
        // Signature props!
        if (prop == "KATANA") {
            drawLine(Color(0xFFE2E8F0), Offset(cx + 12f * s, hipY - 2f * s), Offset(cx + 26f * s * dir, shoulderY - 12f * s), 2.2f * s, StrokeCap.Round)
            if (action > 0.08f) {
                drawArc(accentColor.copy(alpha = action * 0.85f), -60f, 130f, false, Offset(cx - 2f * s, shoulderY - 22f * s), Size(32f * s, 32f * s), style = Stroke(3.2f * s, cap = StrokeCap.Round))
            }
        } else if (prop == "APPLE") {
            val toss = abs(sin(t * 3.8f)).toFloat() * (6f * s + action * 10f * s)
            drawCircle(Color(0xFFDC2626), 4.0f * s, Offset(cx + 14f * s, hipY - 6f * s - toss))
        }
    }

    // Head + subtle outline
    drawCircle(skin, headR, Offset(cx, headCy))
    // Cute blush cheeks
    drawCircle(Color(0xFFFF9BB0).copy(alpha = if (happy) 0.58f else 0.32f), 2.6f * s, Offset(cx - 6.8f * s, headCy + 4f * s))
    drawCircle(Color(0xFFFF9BB0).copy(alpha = if (happy) 0.58f else 0.32f), 2.6f * s, Offset(cx + 6.8f * s, headCy + 4f * s))

    // Expressive eyes (real blinking, happy arcs, Gojo blindfold reveal!)
    val eyeY = headCy + 1f * s
    val eyeOffset = 4.6f * s
    if (prop == "BLINDFOLD" && action < 0.15f) {
        drawRoundRect(Color(0xFF0A0A0D), Offset(cx - headR * 0.92f, eyeY - 4.2f * s), Size(headR * 1.84f, 6.8f * s), CornerRadius(2f * s))
    } else if (happy) {
        drawArc(Color(0xFF1E293B), 180f, 180f, false, Offset(cx - eyeOffset - 2.6f * s, eyeY - 2f * s), Size(5.2f * s, 4f * s), style = Stroke(1.6f * s, cap = StrokeCap.Round))
        drawArc(Color(0xFF1E293B), 180f, 180f, false, Offset(cx + eyeOffset - 2.6f * s, eyeY - 2f * s), Size(5.2f * s, 4f * s), style = Stroke(1.6f * s, cap = StrokeCap.Round))
    } else if (blink) {
        drawLine(Color(0xFF1E293B), Offset(cx - eyeOffset - 2.6f * s, eyeY), Offset(cx - eyeOffset + 2.6f * s, eyeY), 1.5f * s, StrokeCap.Round)
        drawLine(Color(0xFF1E293B), Offset(cx + eyeOffset - 2.6f * s, eyeY), Offset(cx + eyeOffset + 2.6f * s, eyeY), 1.5f * s, StrokeCap.Round)
    } else {
        drawCircle(eyeColor, 3.0f * s, Offset(cx - eyeOffset, eyeY))
        drawCircle(eyeColor, 3.0f * s, Offset(cx + eyeOffset, eyeY))
        drawCircle(Color.White, 1.1f * s, Offset(cx - eyeOffset - 0.9f * s, eyeY - 1.0f * s))
        drawCircle(Color.White, 1.1f * s, Offset(cx + eyeOffset - 0.9f * s, eyeY - 1.0f * s))
        if (prop == "BLINDFOLD") {
            drawCircle(Color(0xFF38BDF8).copy(alpha = action * 0.65f), 6.2f * s, Offset(cx + eyeOffset, eyeY))
        }
    }

    // Animated lip-sync talking / smiling mouth
    val mouthY = headCy + 7.2f * s
    if (talking) {
        val openH = (1.5f + abs(sin(t * 16f)).toFloat() * 3.0f) * s
        drawOval(Color(0xFFE11D48), Offset(cx - 2.2f * s, mouthY - openH * 0.5f), Size(4.4f * s, openH))
    } else if (happy) {
        drawArc(Color(0xFFB45309), 0f, 180f, false, Offset(cx - 3.2f * s, mouthY - 1.8f * s), Size(6.4f * s, 3.8f * s), style = Stroke(1.3f * s, cap = StrokeCap.Round))
    } else {
        drawLine(Color(0xFFB45309).copy(alpha = 0.72f), Offset(cx - 2.2f * s, mouthY), Offset(cx + 2.2f * s, mouthY), 1.1f * s, StrokeCap.Round)
    }

    // Front hair bangs + signature hair clip
    val bangs = Path().apply {
        moveTo(cx - headR * 1.02f, headCy + 1f * s)
        quadraticTo(cx - headR * 0.8f, headCy - headR * 1.15f, cx, headCy - headR * 1.05f)
        quadraticTo(cx + headR * 0.8f, headCy - headR * 1.15f, cx + headR * 1.02f, headCy + 1f * s)
        quadraticTo(cx + 6f * s, headCy - 4f * s, cx, headCy - 1f * s)
        quadraticTo(cx - 6f * s, headCy - 4f * s, cx - headR * 1.02f, headCy + 1f * s)
        close()
    }
    drawPath(bangs, hairColor)
    if (clipSide != 0f) {
        drawCircle(accentColor, 2.9f * s, Offset(cx + clipSide * 8.5f * s, headCy - 7.5f * s))
        drawCircle(Color.White.copy(alpha = 0.85f), 1.1f * s, Offset(cx + clipSide * 8.5f * s, headCy - 7.5f * s))
    }

    // Orbiting magic crystal / spirit orb for Silver Astral & Limitless Void
    if (prop == "CRYSTAL" || prop == "BLINDFOLD") {
        val ox = cx + cos(t * 2.1f) * 18f * s
        val oy = headCy - 2f * s + sin(t * 3.1f) * 8f * s
        drawCircle(accentColor.copy(alpha = 0.38f), 5.2f * s, Offset(ox, oy))
        drawCircle(Color.White, 2.1f * s, Offset(ox, oy))
    }
}
