/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glowing frosted liquid-glass "Your Pika Recap" entry card used on Home and Library screens.
 */
@Composable
fun PikaRecapCard(
    title: String = "Your Pika Recap",
    subtitle: String = "Monthly, Yearly & All-Time wrapped story",
    badge: String = "READY",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    val inf = rememberInfiniteTransition(label = "recapCardGlow")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "recapPhase",
    )

    val crimson = Color(0xFFFF375F)
    val gold = Color(0xFFF5C542)
    val violet = Color(0xFFA855F7)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF3A0A17),
                        Color(0xFF1D0610),
                        Color(0xFF12040B),
                    ),
                ),
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        crimson.copy(alpha = 0.80f),
                        gold.copy(alpha = 0.65f),
                        violet.copy(alpha = 0.55f),
                    ),
                ),
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        // Animated ambient orbs behind the glass card content.
        Canvas(modifier = Modifier.matchParentSize()) {
            val ox = size.width * (0.20f + 0.14f * cos(phase))
            val oy = size.height * (0.28f + 0.22f * sin(phase))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(crimson.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(ox, oy),
                    radius = size.width * 0.52f,
                ),
                radius = size.width * 0.55f,
                center = Offset(ox, oy),
            )
            val gx = size.width * (0.85f - 0.10f * sin(phase))
            val gy = size.height * (0.76f - 0.16f * cos(phase))
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(gold.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(gx, gy),
                    radius = size.width * 0.42f,
                ),
                radius = size.width * 0.44f,
                center = Offset(gx, gy),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(crimson, gold))),
            ) {
                Text(
                    text = "✦",
                    fontSize = 24.sp,
                    color = Color(0xFF1A040A),
                    fontWeight = FontWeight.Black,
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        fontFamily = SFProDisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = Color.White,
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(gold.copy(alpha = 0.22f))
                            .border(0.8.dp, gold.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = badge,
                            fontFamily = SFProDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            color = gold,
                        )
                    }
                }
                Text(
                    text = subtitle,
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.74f),
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Text(
                    text = "Open",
                    fontFamily = SFProDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color.White,
                )
            }
        }
    }
}
