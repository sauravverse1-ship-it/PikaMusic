/**
 * Ported from TeamBitChord/BitChord DownloadManagerSheet.kt for Pika Music.
 * In-place Liquid Glass modal sheet displaying live progress for both active music
 * downloads and in-app APK updates without redirecting away to Settings.
 */
package com.nexamusic.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexamusic.music.core.updater.downloadmanager.UpdateDownloadProgress
import com.nexamusic.music.playback.DownloadExporter
import com.nexamusic.music.playback.DownloadProgress
import com.nexamusic.music.playback.DownloadSession
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadManagerSheet(
    onDismiss: () -> Unit,
    onOpenDownloadsSettings: () -> Unit = {},
) {
    val session by DownloadSession.state.collectAsStateWithLifecycle()
    val updateFraction by UpdateDownloadProgress.fraction.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dark = isSystemInDarkTheme()
    val cardFill = if (dark) Color(0xFF17171B).copy(alpha = 0.96f) else Color(0xFFF6F6FA).copy(alpha = 0.97f)
    val rimBrush = Brush.verticalGradient(
        if (dark) listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
        else listOf(Color.White.copy(alpha = 0.9f), Color.Black.copy(alpha = 0.08f)),
    )
    val primaryText = if (dark) Color.White else Color.Black
    val secondaryText = if (dark) Color.White.copy(alpha = 0.66f) else Color.Black.copy(alpha = 0.58f)

    LaunchedEffect(Unit) {
        DownloadSession.markSeen()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cardFill,
        scrimColor = Color.Black.copy(alpha = 0.52f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Downloads",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText,
                    )
                    Text(
                        text = "Saved to ${DownloadExporter.FOLDER}",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 12.5.sp,
                        color = secondaryText,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (session.items.any { it.progress.settled }) {
                        Text(
                            text = "Clear",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { DownloadSession.clearFinished() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f))
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = primaryText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (updateFraction != null) {
                val pct = ((updateFraction ?: 0f) * 100).toInt().coerceIn(0, 100)
                val smooth by animateFloatAsState(
                    targetValue = (updateFraction ?: 0f).coerceIn(0f, 1f),
                    animationSpec = tween(250),
                    label = "updateSheetProgress",
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                        .border(0.7.dp, rimBrush, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = AppTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "App Update",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$pct%",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { smooth.coerceAtLeast(0.02f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = AppTheme.colorScheme.primary,
                        trackColor = AppTheme.colorScheme.primary.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            if (session.items.isEmpty() && updateFraction == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                ) {
                    Text(
                        text = "No active downloads right now.",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 14.sp,
                        color = secondaryText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(session.items.sortedByDescending { it.sequence }, key = { it.id }) { item ->
                        DownloadSessionRow(item, dark, primaryText, secondaryText, rimBrush)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadSessionRow(
    item: DownloadSession.Item,
    dark: Boolean,
    primaryText: Color,
    secondaryText: Color,
    rimBrush: Brush,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.04f))
            .border(0.6.dp, rimBrush, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when (item.progress) {
                is DownloadProgress.Done -> Icons.Rounded.CheckCircle
                is DownloadProgress.Failed -> Icons.Rounded.ErrorOutline
                else -> Icons.Rounded.ArrowDownward
            }
            val tint = when (item.progress) {
                is DownloadProgress.Done -> Color(0xFF30D158)
                is DownloadProgress.Failed -> AppTheme.colorScheme.error
                else -> AppTheme.colorScheme.primary
            }
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val status = when (val p = item.progress) {
                    DownloadProgress.Queued -> "Queued"
                    is DownloadProgress.Running -> {
                        val pct = (p.fraction * 100).toInt()
                        if (pct <= 0) "Starting download…" else "$pct% downloading…"
                    }
                    DownloadProgress.Done -> "Saved to ${DownloadExporter.FOLDER}"
                    is DownloadProgress.Failed -> p.reason.ifBlank { "Download failed" }
                }
                Text(
                    text = status,
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 12.sp,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.progress is DownloadProgress.Running) {
                val pct = (item.progress.fraction * 100).toInt()
                if (pct > 0) {
                    Text(
                        text = "$pct%",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (item.progress is DownloadProgress.Running) {
            val frac = item.progress.fraction.coerceIn(0f, 1f)
            Spacer(Modifier.height(8.dp))
            if (frac <= 0.005f) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = AppTheme.colorScheme.primary,
                    trackColor = AppTheme.colorScheme.primary.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round,
                )
            } else {
                val smooth by animateFloatAsState(
                    targetValue = frac,
                    animationSpec = tween(250),
                    label = "trackDownloadProgress",
                )
                LinearProgressIndicator(
                    progress = { smooth.coerceAtLeast(0.02f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = AppTheme.colorScheme.primary,
                    trackColor = AppTheme.colorScheme.primary.copy(alpha = 0.2f),
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}
