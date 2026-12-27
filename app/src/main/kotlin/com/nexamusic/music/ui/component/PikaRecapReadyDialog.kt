/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import com.nexamusic.music.ui.utils.Motion

/**
 * Glassmorphism popup introducing Pika Recap (first launch after update, or when a new
 * Monthly / Yearly Recap is ready).
 */
@Composable
fun PikaRecapReadyDialog(
    title: String = "Introducing Pika Recap",
    subtitle: String = "Your personal Spotify Wrapped-style story — top songs, artist race, listening personality, age & shareable cards. 100% private on your device.",
    onOpenRecap: () -> Unit,
    onLater: () -> Unit,
) {
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, Motion.dialogEnter())
    }
    val crimson = Color(0xFFFF375F)
    val gold = Color(0xFFF5C542)
    val violet = Color(0xFFA855F7)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    val p = enterProgress.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = 0.88f + 0.12f * p
                    scaleY = 0.88f + 0.12f * p
                    translationY = (1f - p) * 28.dp.toPx()
                }
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF330A18).copy(alpha = 0.96f),
                            Color(0xFF0F040A).copy(alpha = 0.98f),
                        ),
                    ),
                )
                .border(
                    width = 1.3.dp,
                    brush = Brush.linearGradient(
                        listOf(crimson.copy(alpha = 0.82f), gold.copy(alpha = 0.65f), violet.copy(alpha = 0.58f)),
                    ),
                    shape = RoundedCornerShape(30.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(crimson, gold, violet))),
                ) {
                    Text(
                        text = "✦",
                        fontSize = 30.sp,
                        color = Color(0xFF1A040A),
                        fontWeight = FontWeight.Black,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(gold.copy(alpha = 0.20f))
                        .border(0.8.dp, gold.copy(alpha = 0.60f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "NEW • ON-DEVICE",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = gold,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = title,
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = subtitle,
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onLater),
                    ) {
                        Text(
                            text = "Later",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.horizontalGradient(listOf(crimson, gold)))
                            .clickable(onClick = onOpenRecap),
                    ) {
                        Text(
                            text = "Open Recap",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1A040A),
                        )
                    }
                }
            }
        }
    }
}
