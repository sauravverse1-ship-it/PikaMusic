/**
 * Pika Music updater popup modeled directly after BitChord's UpdateAvailableDialog.kt:
 * iOS system alert metrics (270.dp width, 14.dp corners, 0.5.dp hairline rules, stacked 44.dp
 * full-width actions), frosted dark glass surface, scrollable changelog, never interrupts playback.
 */
package com.nexamusic.music.ui.component

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.nexamusic.music.ui.utils.Motion

private val ALERT_WIDTH = 270.dp
private val ALERT_CORNER = 14.dp
private val ACTION_HEIGHT = 44.dp
private val NOTES_MAX_HEIGHT = 220.dp
private val SCRIM_COLOR = Color.Black.copy(alpha = 0.28f)
private val ALERT_SURFACE = Color(0xEE1F1016)
private val ALERT_HAIRLINE = Color.White.copy(alpha = 0.14f)
private val ALERT_ACCENT = Color(0xFFFF375F)

@Composable
fun AppUpdatePopupDialog(
    update: StoredUpdateInfo,
    onLater: () -> Unit,
    onStartUpdate: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(ALERT_CORNER)
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, Motion.dialogEnter())
    }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SCRIM_COLOR)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onLater,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(ALERT_WIDTH)
                    .graphicsLayer {
                        val p = enterProgress.value
                        alpha = p.coerceIn(0f, 1f)
                        scaleX = 0.94f + 0.06f * p
                        scaleY = 0.94f + 0.06f * p
                    }
                    .clip(shape)
                    .background(ALERT_SURFACE)
                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), shape)
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 19.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Software Update",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.W600,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = buildString {
                            append("Pika Music ${update.tag} is available.")
                            if (update.size.isNotBlank()) append(" (${update.size} MB)")
                        },
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )

                    if (update.changelog.isNotBlank()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 12.dp),
                            thickness = 0.5.dp,
                            color = ALERT_HAIRLINE,
                        )
                        Text(
                            text = "What's New",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.W600,
                            color = Color.White.copy(alpha = 0.60f),
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .heightIn(max = NOTES_MAX_HEIGHT)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = update.changelog,
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 17.5.sp,
                                color = Color.White.copy(alpha = 0.84f),
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = ALERT_HAIRLINE)
                BitChordAlertAction(
                    label = "Update Now",
                    emphasised = true,
                    onClick = {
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
                )
                HorizontalDivider(thickness = 0.5.dp, color = ALERT_HAIRLINE)
                BitChordAlertAction(
                    label = "Later",
                    emphasised = false,
                    onClick = onLater,
                )
            }
        }
    }
}

@Composable
private fun BitChordAlertAction(
    label: String,
    emphasised: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_HEIGHT)
            .background(if (pressed) Color.White.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Text(
            text = label,
            fontFamily = SFProDisplayFontFamily,
            fontSize = 16.sp,
            fontWeight = if (emphasised) FontWeight.W600 else FontWeight.W400,
            color = if (emphasised) ALERT_ACCENT else Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
    }
}
