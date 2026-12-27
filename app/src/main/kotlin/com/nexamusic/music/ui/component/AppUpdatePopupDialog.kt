/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.nexamusic.music.ui.utils.Motion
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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.nexamusic.music.core.updater.StoredUpdateInfo
import com.nexamusic.music.core.updater.downloadmanager.UpdateDownloadWorker
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily

/**
 * Glassmorphism app-open update dialog showing new version, changelog, size, and a prominent
 * "Update Now" button that starts downloading/opening the latest APK without interrupting music.
 */
@Composable
fun AppUpdatePopupDialog(
    update: StoredUpdateInfo,
    onLater: () -> Unit,
    onStartUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val crimson = Color(0xFFFF375F)
    val gold = Color(0xFFF5C542)

    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, Motion.dialogEnter())
    }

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
                    scaleX = 0.90f + 0.10f * p
                    scaleY = 0.90f + 0.10f * p
                    translationY = (1f - p) * 28.dp.toPx()
                }
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF2B0A13).copy(alpha = 0.94f),
                            Color(0xFF0E050B).copy(alpha = 0.97f),
                        ),
                    ),
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            crimson.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.16f),
                            gold.copy(alpha = 0.55f),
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
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(crimson, gold))),
                ) {
                    Text(
                        text = "↑",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF14040A),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Update Available",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(crimson.copy(alpha = 0.22f))
                            .border(1.dp, crimson.copy(alpha = 0.55f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = update.tag,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD0DA),
                        )
                    }
                    if (update.size.isNotBlank()) {
                        Text(
                            text = "${update.size} MB",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.65f),
                        )
                    }
                }

                if (update.changelog.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        Text(
                            text = update.changelog,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color.White.copy(alpha = 0.84f),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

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
                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                            .clickable { onLater() },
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
                            .clickable {
                                if (update.apkUrl.isNotBlank()) {
                                    val req = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
                                        .setInputData(
                                            workDataOf(
                                                "apk_url" to update.apkUrl,
                                                "version" to update.tag,
                                                "file_size" to update.size,
                                                "automatic" to false,
                                            ),
                                        )
                                        .addTag("update_download")
                                        .build()
                                    WorkManager.getInstance(context).enqueueUniqueWork(
                                        "update_download",
                                        ExistingWorkPolicy.REPLACE,
                                        req,
                                    )
                                    Toast.makeText(
                                        context,
                                        "Downloading ${update.tag} in background…",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://github.com/sauravverse1-ship-it/PikaMusic/releases/latest"),
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }
                                onStartUpdate()
                            },
                    ) {
                        Text(
                            text = "Update Now",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF14040A),
                        )
                    }
                }
            }
        }
    }
}
