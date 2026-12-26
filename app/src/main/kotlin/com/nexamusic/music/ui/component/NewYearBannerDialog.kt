/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import com.nexamusic.music.ui.theme.ThemeTouchBurstBridge
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Interactive Liquid Glass "Happy New Year" banner shown automatically on January 1 each year
 * (and previewable anytime from Settings → Appearance → Themes). Tapping the card or Celebrate
 * launches sparkling firework bursts directly across the overlay bridge.
 */
@Composable
fun NewYearGlassBannerDialog(
    year: Int,
    themeAlreadyActive: Boolean,
    onApplyTheme: () -> Unit,
    onDismiss: () -> Unit,
) {
    val gold = Color(0xFFF5C542)
    val paleGold = Color(0xFFFDE68A)
    val rose = Color(0xFFFB7185)
    val ivory = Color(0xFFFFFCF2)
    val view = LocalView.current

    var clock by remember { mutableFloatStateOf(0f) }
    var popCount by remember { mutableIntStateOf(0) }
    val cardScale by animateFloatAsState(
        targetValue = if (popCount % 2 == 1) 1.025f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "newYearCardPop",
    )

    LaunchedEffect(Unit) {
        var origin = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (origin == 0L) origin = frameNanos
                clock = ((frameNanos - origin) / 1_000_000_000.0).mod(600.0).toFloat()
            }
        }
    }

    LaunchedEffect(popCount) {
        if (popCount == 0) return@LaunchedEffect
        val w = view.width.coerceAtLeast(1).toFloat()
        val h = view.height.coerceAtLeast(1).toFloat()
        ThemeTouchBurstBridge.emit(w * 0.25f, h * 0.26f)
        delay(110)
        ThemeTouchBurstBridge.emit(w * 0.76f, h * 0.24f)
        delay(110)
        ThemeTouchBurstBridge.emit(w * 0.50f, h * 0.18f)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF151936).copy(alpha = 0.90f),
                            Color(0xFF0A0C1D).copy(alpha = 0.94f),
                        ),
                    ),
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            paleGold.copy(alpha = 0.65f),
                            rose.copy(alpha = 0.45f),
                            gold.copy(alpha = 0.55f),
                        ),
                    ),
                    shape = RoundedCornerShape(28.dp),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { popCount++ },
        ) {
            // Animated mini-firework bursts inside the glass header (zero allocations).
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            ) {
                val d = density
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(gold.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(w * 0.24f, h * 0.34f),
                        radius = w * 0.38f,
                    ),
                    radius = w * 0.38f,
                    center = Offset(w * 0.24f, h * 0.34f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(rose.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.30f),
                        radius = w * 0.34f,
                    ),
                    radius = w * 0.34f,
                    center = Offset(w * 0.78f, h * 0.30f),
                )
                val bursts = 2
                for (b in 0 until bursts) {
                    val p = ((clock * 0.32f) + b * 0.48f) % 1f
                    val cx = if (b == 0) w * 0.22f else w * 0.78f
                    val cy = if (b == 0) h * 0.40f else h * 0.34f
                    val r = (10f + p * 38f) * d
                    val a = (1f - p).coerceIn(0f, 1f) * 0.78f
                    val c1 = if (b == 0) paleGold else rose
                    val c2 = if (b == 0) rose else paleGold
                    for (k in 0 until 10) {
                        val ang = k * (2f * PI.toFloat() / 10f) + clock * 0.08f
                        val sx = cx + cos(ang) * r * 0.30f
                        val sy = cy + sin(ang) * r * 0.30f
                        val ex = cx + cos(ang) * r
                        val ey = cy + sin(ang) * r
                        drawLine(
                            color = (if (k % 2 == 0) c1 else c2).copy(alpha = a),
                            start = Offset(sx, sy),
                            end = Offset(ex, ey),
                            strokeWidth = 1.6f * d,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = a),
                            radius = 1.5f * d,
                            center = Offset(ex, ey),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(gold.copy(alpha = 0.16f))
                        .border(1.dp, paleGold.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "✦  $year EDITION  ✦",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = paleGold,
                        letterSpacing = 1.4.sp,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Happy New Year $year!",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ivory,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Tap anywhere to pop celebratory fireworks, and enjoy your golden midnight theme all season long.",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Color(0xFFE6D6A8).copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .clickable { popCount++ },
                    ) {
                        Text(
                            text = "Pop Sparks",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ivory,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(listOf(gold, rose)),
                            )
                            .clickable {
                                popCount++
                                onApplyTheme()
                                onDismiss()
                            },
                    ) {
                        Text(
                            text = if (themeAlreadyActive) "Let's Celebrate" else "Apply Theme",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A0C1D),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Dismiss",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.62f),
                    )
                }
            }
        }
    }
}
