/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily

const val PIKA_TELEGRAM_CHANNEL_URL = "https://t.me/pikamusicgit"
const val TELEGRAM_POPUP_INTERVAL_MS = 7L * 24L * 60L * 60L * 1000L

/**
 * Recurring Liquid Glass popup prompting users every 7 days to join the official
 * Pika Music Telegram channel for updates, previews, and support.
 */
@Composable
fun TelegramJoinPopupDialog(
    onJoin: () -> Unit,
    onLater: () -> Unit,
) {
    val context = LocalContext.current
    val tgBlue = Color(0xFF2AABEE)
    val tgDeep = Color(0xFF229ED9)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF102033).copy(alpha = 0.92f),
                            Color(0xFF0A111D).copy(alpha = 0.95f),
                        ),
                    ),
                )
                .border(
                    width = 1.1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            tgBlue.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.18f),
                            tgDeep.copy(alpha = 0.45f),
                        ),
                    ),
                    shape = RoundedCornerShape(28.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(tgBlue, tgDeep)),
                        ),
                ) {
                    SymbolIcon(
                        symbol = sf("SFPaperplane"),
                        contentDescription = "Telegram",
                        size = 26.dp,
                        tint = Color.White,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Join our Telegram",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Get the latest Pika Music updates, early preview builds, themes, and quick community help on @pikamusicgit.",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Color.White.copy(alpha = 0.76f),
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
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                            .clickable { onLater() },
                    ) {
                        Text(
                            text = "Later",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.90f),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.35f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(listOf(tgBlue, tgDeep)),
                            )
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(PIKA_TELEGRAM_CHANNEL_URL)),
                                    )
                                }
                                onJoin()
                            },
                    ) {
                        Text(
                            text = "Join Channel",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
