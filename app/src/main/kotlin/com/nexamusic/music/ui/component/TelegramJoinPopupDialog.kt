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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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

const val PIKA_TELEGRAM_CHANNEL_URL = CELEBRATION_TELEGRAM_URL
const val TELEGRAM_POPUP_INTERVAL_MS = 7L * 24L * 60L * 60L * 1000L

/**
 * BitChord-style iOS Liquid Glass alert popup shown every 7 days until the user
 * joins the official Telegram channel. Includes quick actions to star on GitHub
 * and support the developer via UPI.
 */
@Composable
fun TelegramJoinPopupDialog(
    onJoin: () -> Unit,
    onLater: () -> Unit,
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val surfaceColor = if (dark) Color(0xD91E1E22) else Color(0xE6F7F7FA)
    val rimColor = if (dark) {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.08f)),
        )
    }
    val separatorColor = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.11f)
    val primaryText = if (dark) Color.White else Color.Black
    val secondaryText = if (dark) Color.White.copy(alpha = 0.68f) else Color.Black.copy(alpha = 0.62f)
    val accent = Color(0xFF0A84FF)
    val starAccent = Color(0xFFFFB340)
    val upiAccent = Color(0xFF30D158)
    val shape = RoundedCornerShape(16.dp)

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(onClick = onLater)
                .padding(horizontal = 32.dp),
        ) {
            Column(
                modifier = Modifier
                    .width(282.dp)
                    .clip(shape)
                    .background(surfaceColor)
                    .border(0.6.dp, rimColor, shape)
                    .clickable(enabled = false) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Stay Connected",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Join @pikamusicgit for updates and preview builds, star us on GitHub, or support development via UPI.",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 17.5.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }

                AlertRule(separatorColor)
                AlertActionRow(
                    label = "Join Telegram",
                    color = accent,
                    fontWeight = FontWeight.SemiBold,
                ) {
                    openLink(context, PIKA_TELEGRAM_CHANNEL_URL)
                    onJoin()
                }

                AlertRule(separatorColor)
                AlertActionRow(
                    label = "Star on GitHub",
                    color = starAccent,
                    fontWeight = FontWeight.Medium,
                ) {
                    openLink(context, CELEBRATION_GITHUB_URL)
                }

                AlertRule(separatorColor)
                AlertActionRow(
                    label = "Support via UPI",
                    color = upiAccent,
                    fontWeight = FontWeight.Medium,
                ) {
                    openUpi(context)
                }

                AlertRule(separatorColor)
                AlertActionRow(
                    label = "Later",
                    color = secondaryText,
                    fontWeight = FontWeight.Normal,
                    onClick = onLater,
                )
            }
        }
    }
}

@Composable
private fun AlertRule(color: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(color),
    )
}

@Composable
private fun AlertActionRow(
    label: String,
    color: Color,
    fontWeight: FontWeight,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontFamily = SFProDisplayFontFamily,
            fontSize = 16.sp,
            fontWeight = fontWeight,
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

private fun openLink(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

private fun openUpi(context: Context) {
    val launched = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(CELEBRATION_UPI_URI)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.isSuccess
    if (!launched) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", CELEBRATION_UPI_ID))
            Toast.makeText(context, "UPI ID copied: $CELEBRATION_UPI_ID", Toast.LENGTH_LONG).show()
        }
    }
}
