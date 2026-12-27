/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch

// ── Easily editable celebration links & developer details ──────────────────────────────────────
const val CELEBRATION_DEVELOPER_NAME = "Saurav Verse"
const val CELEBRATION_TELEGRAM_URL = "https://t.me/pikamusicgit"
const val CELEBRATION_GITHUB_URL = "https://github.com/sauravverse1-ship-it/PikaMusic"
const val CELEBRATION_UPI_ID = "Sauravverse@fam"
const val CELEBRATION_UPI_URI = "upi://pay?pa=Sauravverse%40fam&pn=Saurav%20Verse&cu=INR"

private class ConfettiPool(val count: Int) {
    private val rng = Random(2027)
    val x = FloatArray(count) { rng.nextFloat() }
    val y = FloatArray(count) { rng.nextFloat() }
    val speed = FloatArray(count) { 0.08f + rng.nextFloat() * 0.14f }
    val drift = FloatArray(count) { 0.6f + rng.nextFloat() * 1.4f }
    val phase = FloatArray(count) { rng.nextFloat() * 6.28318f }
    val sizeDp = FloatArray(count) { 4f + rng.nextFloat() * 5f }
    val colorIdx = IntArray(count) { rng.nextInt(5) }
}

private val ConfettiColors = arrayOf(
    Color(0xFFF5C542), // champagne gold
    Color(0xFFFB7185), // firework rose
    Color(0xFFFF375F), // crimson
    Color(0xFFA78BFA), // lavender spark
    Color(0xFF67E8F9), // ice cyan
)

/**
 * Unskippable full-screen 3-slide glassmorphism celebration shown once on January 1:
 *  - Slide 1: Happy New Year 2027 from Saurav Verse
 *  - Slide 2: Saurav Verse's Birthday Celebration
 *  - Slide 3: Support buttons (Telegram, GitHub Star, UPI) + Enter Pika Music
 *
 * Also previewable on any date via hidden long-press on the version pill in AboutScreen.
 */
@Composable
fun NewYearGlassBannerDialog(
    year: Int,
    themeAlreadyActive: Boolean,
    onApplyTheme: () -> Unit,
    onDismiss: () -> Unit,
    isPreview: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val confetti = remember { ConfettiPool(42) }
    val clock = remember { mutableFloatStateOf(0f) }
    var sparkleBoost by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        var origin = 0L
        while (true) {
            withFrameNanos { ns ->
                if (origin == 0L) origin = ns
                clock.floatValue = ((ns - origin) / 1_000_000_000.0).mod(600.0).toFloat()
            }
        }
    }

    val gold = Color(0xFFF5C542)
    val paleGold = Color(0xFFFDE68A)
    val rose = Color(0xFFFB7185)
    val crimson = Color(0xFFFF375F)
    val ivory = Color(0xFFFFFCF2)

    Dialog(
        onDismissRequest = { if (isPreview) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = isPreview,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Hard-block back button during the actual Jan 1 celebration so users experience all 3 slides.
        BackHandler(enabled = !isPreview) {
            if (pagerState.currentPage > 0) {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1A050D),
                            Color(0xFF0A0618),
                            Color(0xFF050309),
                        ),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { sparkleBoost++ },
        ) {
            // Live full-screen fireworks + confetti + gradient nebula backdrop (zero allocations).
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = clock.floatValue
                val w = size.width
                val h = size.height
                val d = density
                val page = pagerState.currentPage

                // Ambient glowing radial washes tinted per slide.
                val wash1 = when (page) {
                    1 -> rose
                    2 -> Color(0xFF60A5FA)
                    else -> gold
                }
                val wash2 = when (page) {
                    1 -> gold
                    2 -> crimson
                    else -> crimson
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(wash1.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.22f),
                        radius = w * 0.65f,
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.22f, h * 0.22f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(wash2.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(w * 0.80f, h * 0.72f),
                        radius = w * 0.70f,
                    ),
                    radius = w * 0.70f,
                    center = Offset(w * 0.80f, h * 0.72f),
                )

                // Twin rhythmic firework starbursts in the upper sky.
                for (b in 0..2) {
                    val p = ((t * (0.28f + b * 0.04f)) + b * 0.34f) % 1f
                    val cx = w * when (b) { 0 -> 0.18f; 1 -> 0.82f; else -> 0.52f }
                    val cy = h * when (b) { 0 -> 0.18f; 1 -> 0.16f; else -> 0.12f }
                    val r = (14f + p * 68f) * d
                    val a = (1f - p).coerceIn(0f, 1f) * 0.68f
                    val c1 = if (b == 1) rose else paleGold
                    val c2 = if (b == 0) crimson else gold
                    for (k in 0 until 12) {
                        val ang = k * (2f * PI.toFloat() / 12f) + t * 0.12f
                        val ex = cx + cos(ang) * r
                        val ey = cy + sin(ang) * r + p * p * 18f * d
                        drawLine(
                            color = (if (k % 2 == 0) c1 else c2).copy(alpha = a),
                            start = Offset(cx + cos(ang) * r * 0.30f, cy + sin(ang) * r * 0.30f),
                            end = Offset(ex, ey),
                            strokeWidth = 1.7f * d,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(Color.White.copy(alpha = a * 0.92f), 1.6f * d, Offset(ex, ey))
                    }
                }

                // Drifting celebratory confetti ribbons.
                for (i in 0 until confetti.count) {
                    val py = ((confetti.y[i] + t * confetti.speed[i]) % 1.08f) * h - 18f * d
                    val px = ((confetti.x[i] + sin(t * confetti.drift[i] + confetti.phase[i]) * 0.035f) * w)
                        .let { ((it % w) + w) % w }
                    val cw = confetti.sizeDp[i] * d
                    val ch = cw * 0.45f
                    val angle = (t * 60f * confetti.drift[i] + confetti.phase[i] * 57f) % 360f
                    rotate(angle, pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = ConfettiColors[confetti.colorIdx[i]].copy(alpha = 0.72f),
                            topLeft = Offset(px - cw * 0.5f, py - ch * 0.5f),
                            size = Size(cw, ch),
                            cornerRadius = CornerRadius(1.5f * d, 1.5f * d),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top bar (preview close button ONLY when previewing from Settings/About).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, paleGold.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (isPreview) "PREVIEW • JAN 1" else "✦  1 JANUARY $year  ✦",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = paleGold,
                            letterSpacing = 1.2.sp,
                        )
                    }
                    if (isPreview) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                .clickable { onDismiss() }
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "Close",
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ivory,
                            )
                        }
                    }
                }

                // Smooth 3-slide HorizontalPager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val scale = (1f - kotlin.math.abs(pageOffset) * 0.08f).coerceIn(0.88f, 1f)
                    val alpha = (1f - kotlin.math.abs(pageOffset) * 0.45f).coerceIn(0.45f, 1f)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            },
                    ) {
                        when (page) {
                            0 -> CelebrationSlideCard(
                                badge = "NEW YEAR SPECIAL",
                                title = "Happy New Year $year!",
                                body = "Wishing you crisp lossless music, unforgettable nights, and endless good vibes all year long.\n\n— With love from $CELEBRATION_DEVELOPER_NAME",
                                accentA = gold,
                                accentB = crimson,
                                artwork = {
                                    NewYearCrestCanvas(clock = clock.floatValue, year = year)
                                },
                            )
                            1 -> CelebrationSlideCard(
                                badge = "DOUBLE CELEBRATION",
                                title = "It's My Birthday!",
                                body = "Today isn't just New Year — it's also $CELEBRATION_DEVELOPER_NAME's birthday! Thank you for streaming, sharing feedback, and helping Pika Music grow every single day.",
                                accentA = rose,
                                accentB = gold,
                                artwork = {
                                    BirthdayCakeCanvas(clock = clock.floatValue)
                                },
                            )
                            else -> SupportSlideCard(
                                accentA = Color(0xFF2AABEE),
                                accentB = gold,
                                onTelegram = {
                                    openExternalUrl(context, CELEBRATION_TELEGRAM_URL)
                                },
                                onGitHub = {
                                    openExternalUrl(context, CELEBRATION_GITHUB_URL)
                                },
                                onUpi = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cb?.setPrimaryClip(ClipData.newPlainText("UPI ID", CELEBRATION_UPI_ID))
                                    Toast.makeText(context, "UPI ID copied: $CELEBRATION_UPI_ID", Toast.LENGTH_SHORT).show()
                                    openExternalUrl(context, CELEBRATION_UPI_URI)
                                },
                            )
                        }
                    }
                }

                // Animated page indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    repeat(3) { i ->
                        val selected = pagerState.currentPage == i
                        val dotW by animateDpAsState(
                            targetValue = if (selected) 26.dp else 8.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                            label = "celebDotW",
                        )
                        val dotCol by animateColorAsState(
                            targetValue = if (selected) paleGold else Color.White.copy(alpha = 0.30f),
                            animationSpec = tween(250),
                            label = "celebDotCol",
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotW)
                                .clip(CircleShape)
                                .background(dotCol),
                        )
                    }
                }

                // Bottom CTA — unskippable progression through Slides 1 → 2 → 3 → Enter App
                val isLast = pagerState.currentPage == 2
                val ctaScale by animateFloatAsState(
                    targetValue = if (sparkleBoost % 2 == 1) 1.02f else 1f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                    label = "celebCtaPop",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isLast) listOf(gold, rose, crimson) else listOf(crimson, gold),
                            ),
                        )
                        .clickable {
                            sparkleBoost++
                            if (!isLast) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            } else {
                                if (!themeAlreadyActive) onApplyTheme()
                                onDismiss()
                            }
                        },
                ) {
                    Text(
                        text = when (pagerState.currentPage) {
                            0 -> "Next: Surprise! →"
                            1 -> "Next: Support Pika Music →"
                            else -> if (isPreview) "Finish Preview" else "Enter Pika Music ✨"
                        },
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF14040A),
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isLast) "Swipe back to replay or tap above to enter" else "Swipe left or tap Next (${pagerState.currentPage + 1}/3)",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.52f),
                )
            }
        }
    }
}

@Composable
private fun CelebrationSlideCard(
    badge: String,
    title: String,
    body: String,
    accentA: Color,
    accentB: Color,
    artwork: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                ),
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(accentA.copy(alpha = 0.72f), Color.White.copy(alpha = 0.18f), accentB.copy(alpha = 0.62f))),
                shape = RoundedCornerShape(30.dp),
            )
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        artwork()
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(accentA.copy(alpha = 0.18f))
                .border(1.dp, accentA.copy(alpha = 0.55f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            Text(
                text = badge,
                fontFamily = SFProDisplayFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accentA,
                letterSpacing = 1.2.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            fontFamily = SFProDisplayFontFamily,
            fontSize = 28.sp,
            lineHeight = 33.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFFFCF2),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            fontFamily = SFProDisplayFontFamily,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = Color.White.copy(alpha = 0.82f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SupportSlideCard(
    accentA: Color,
    accentB: Color,
    onTelegram: () -> Unit,
    onGitHub: () -> Unit,
    onUpi: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.05f),
                    ),
                ),
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(accentA.copy(alpha = 0.65f), Color.White.copy(alpha = 0.18f), accentB.copy(alpha = 0.65f))),
                shape = RoundedCornerShape(30.dp),
            )
            .padding(horizontal = 22.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Support the Journey",
            fontFamily = SFProDisplayFontFamily,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFFFCF2),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your support keeps Pika Music free, ad-free, and constantly evolving!",
            fontFamily = SFProDisplayFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        SupportActionTile(
            title = "Join Telegram Channel",
            subtitle = "Latest updates, early builds & themes",
            badge = "TG",
            color = Color(0xFF2AABEE),
            onClick = onTelegram,
        )
        Spacer(Modifier.height(12.dp))
        SupportActionTile(
            title = "Star on GitHub",
            subtitle = "Help others discover Pika Music",
            badge = "★",
            color = Color(0xFFF5C542),
            onClick = onGitHub,
        )
        Spacer(Modifier.height(12.dp))
        SupportActionTile(
            title = "Support via UPI",
            subtitle = CELEBRATION_UPI_ID,
            badge = "₹",
            color = Color(0xFFFB7185),
            onClick = onUpi,
        )
    }
}

@Composable
private fun SupportActionTile(
    title: String,
    subtitle: String,
    badge: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.28f))
                .border(1.dp, color.copy(alpha = 0.65f), CircleShape),
        ) {
            Text(
                text = badge,
                fontFamily = SFProDisplayFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = SFProDisplayFontFamily,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                fontFamily = SFProDisplayFontFamily,
                fontSize = 12.5.sp,
                color = Color.White.copy(alpha = 0.74f),
            )
        }
        Text(
            text = "→",
            fontFamily = SFProDisplayFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun NewYearCrestCanvas(clock: Float, year: Int) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(140.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val d = density
            val pulse = 0.92f + 0.08f * sin(clock * 3.0f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF5C542).copy(alpha = 0.36f), Color.Transparent),
                    center = c,
                    radius = 66f * d * pulse,
                ),
                radius = 66f * d * pulse,
                center = c,
            )
            rotate(clock * 18f, pivot = c) {
                for (i in 0 until 8) {
                    val ang = i * (PI.toFloat() / 4f)
                    val r1 = 44f * d
                    val r2 = (if (i % 2 == 0) 60f else 53f) * d
                    drawLine(
                        color = (if (i % 2 == 0) Color(0xFFFDE68A) else Color(0xFFFB7185)).copy(alpha = 0.78f),
                        start = Offset(c.x + cos(ang) * r1, c.y + sin(ang) * r1),
                        end = Offset(c.x + cos(ang) * r2, c.y + sin(ang) * r2),
                        strokeWidth = 2.4f * d,
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(Color(0xFF2B0B14).copy(alpha = 0.85f), 40f * d, c)
            drawCircle(Color(0xFFF5C542).copy(alpha = 0.70f), 40f * d, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f * d))
        }
        Text(
            text = "$year",
            fontFamily = SFProDisplayFontFamily,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFFDE68A),
        )
    }
}

@Composable
private fun BirthdayCakeCanvas(clock: Float) {
    Canvas(modifier = Modifier.size(140.dp)) {
        val cx = size.width / 2f
        val baseY = size.height * 0.78f
        val d = density
        val flicker = 0.88f + 0.12f * sin(clock * 11f)
        // Warm birthday aura glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF5C542).copy(alpha = 0.30f * flicker), Color.Transparent),
                center = Offset(cx, size.height * 0.42f),
                radius = 66f * d,
            ),
            radius = 66f * d,
            center = Offset(cx, size.height * 0.42f),
        )
        // Plate
        drawRoundRect(Color(0xFFFDE68A).copy(alpha = 0.85f), Offset(cx - 50f * d, baseY), Size(100f * d, 7f * d), CornerRadius(3.5f * d, 3.5f * d))
        // Bottom tier
        drawRoundRect(Color(0xFFFB7185), Offset(cx - 42f * d, baseY - 28f * d), Size(84f * d, 28f * d), CornerRadius(7f * d, 7f * d))
        drawRoundRect(Color(0xFFFFFCF2), Offset(cx - 42f * d, baseY - 28f * d), Size(84f * d, 8f * d), CornerRadius(4f * d, 4f * d))
        // Top tier
        drawRoundRect(Color(0xFFC084FC), Offset(cx - 30f * d, baseY - 52f * d), Size(60f * d, 24f * d), CornerRadius(6f * d, 6f * d))
        drawRoundRect(Color(0xFFFFFCF2), Offset(cx - 30f * d, baseY - 52f * d), Size(60f * d, 7f * d), CornerRadius(3.5f * d, 3.5f * d))
        // Three flickering glowing candles
        val xs = floatArrayOf(-15f, 0f, 15f)
        xs.forEachIndexed { idx, xOff ->
            val x = cx + xOff * d
            val topY = baseY - 68f * d
            drawRoundRect(Color(0xFFFDE68A), Offset(x - 2.6f * d, topY), Size(5.2f * d, 16f * d), CornerRadius(2f * d, 2f * d))
            val fy = topY - 5f * d + sin(clock * 8f + idx) * 1.4f * d
            drawCircle(Color(0xFFF5C542), 7.5f * d * flicker, Offset(x, fy), alpha = 0.35f)
            drawOval(Color(0xFFFFD54F), Offset(x - 3.5f * d, fy - 6f * d), Size(7f * d, 11f * d * flicker))
            drawCircle(Color.White, 2f * d, Offset(x, fy))
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
