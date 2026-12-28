/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import android.content.Intent
import android.provider.DocumentsContract
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nexamusic.music.R
import com.nexamusic.music.constants.AutoDownloadOnLikeKey
import com.nexamusic.music.constants.DownloadOverWifiOnlyKey
import com.nexamusic.music.constants.DownloadQualityKey
import com.nexamusic.music.constants.ExportCompatibleDownloadsKey
import com.nexamusic.music.constants.KeepPlaylistsUpdatedKey
import com.nexamusic.music.playback.DownloadExporter
import com.nexamusic.music.ui.component.IosSettingsGroup
import com.nexamusic.music.ui.component.IosSettingsItem
import com.nexamusic.music.ui.ios.compat.AlertDialog
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.compat.TextButton
import com.nexamusic.music.utils.rememberPreference

enum class DownloadQualityOption(val label: String, val subtitle: String) {
    LOSSLESS("Lossless (FLAC)", "Highest quality when available on your sources"),
    HIGH("High (320 kbps)", "Rich detail with balanced file sizes"),
    STANDARD("Standard (160 kbps)", "Saves space on smaller devices"),
    AUTO("Auto", "Matches your current network and source"),
}

/**
 * BitChord-inspired dedicated Downloads settings page.
 * Controls download quality, Wi-Fi-only gating, compatible export to Music/PikaMusic,
 * automatic liked-song downloads, and playlist syncing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSettingsScreen(
    navController: NavController,
) {
    val context = LocalContext.current
    val (qualityRaw, setQualityRaw) = rememberPreference(
        key = DownloadQualityKey,
        defaultValue = DownloadQualityOption.LOSSLESS.name,
    )
    val selectedQuality = remember(qualityRaw) {
        runCatching { DownloadQualityOption.valueOf(qualityRaw) }
            .getOrDefault(DownloadQualityOption.LOSSLESS)
    }
    val (wifiOnly, setWifiOnly) = rememberPreference(
        key = DownloadOverWifiOnlyKey,
        defaultValue = true,
    )
    val (exportCompatible, setExportCompatible) = rememberPreference(
        key = ExportCompatibleDownloadsKey,
        defaultValue = true,
    )
    val (downloadLiked, setDownloadLiked) = rememberPreference(
        key = AutoDownloadOnLikeKey,
        defaultValue = false,
    )
    val (keepPlaylistsUpdated, setKeepPlaylistsUpdated) = rememberPreference(
        key = KeepPlaylistsUpdatedKey,
        defaultValue = false,
    )

    var showQualityDialog by remember { mutableStateOf(false) }

    SettingsPage(
        navController = navController,
        title = "Downloads",
    ) {
        IosSettingsGroup(
            title = "QUALITY & NETWORK",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.download),
                    title = { Text("Download quality") },
                    description = { Text(selectedQuality.subtitle) },
                    trailingContent = {
                        Text(
                            text = selectedQuality.label,
                            color = AppTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    onClick = { showQualityDialog = true },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.network_update),
                    title = { Text("Download over Wi-Fi only") },
                    description = { Text("Wait for an unmetered Wi-Fi connection before auto-downloading") },
                    trailingContent = {
                        Switch(checked = wifiOnly, onCheckedChange = setWifiOnly)
                    },
                    onClick = { setWifiOnly(!wifiOnly) },
                ),
            ),
        )

        Spacer(Modifier.height(18.dp))

        IosSettingsGroup(
            title = "EXPORT & LOCATION",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.music_note),
                    title = { Text("Export compatible downloads") },
                    description = {
                        Text("Save playable copies & synced lyrics to ${DownloadExporter.FOLDER}")
                    },
                    trailingContent = {
                        Switch(checked = exportCompatible, onCheckedChange = setExportCompatible)
                    },
                    onClick = { setExportCompatible(!exportCompatible) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.library_music),
                    title = { Text("Saved folder") },
                    description = { Text("Internal storage/${DownloadExporter.FOLDER}") },
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(
                                    DocumentsContract.buildRootUri(
                                        "com.android.externalstorage.documents",
                                        "primary",
                                    ),
                                    DocumentsContract.Document.MIME_TYPE_DIR,
                                )
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }
                    },
                ),
            ),
        )

        Spacer(Modifier.height(18.dp))

        IosSettingsGroup(
            title = "AUTOMATIC DOWNLOADS",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.favorite),
                    title = { Text("Download liked songs") },
                    description = { Text("Automatically save songs for offline listening when you like them") },
                    trailingContent = {
                        Switch(checked = downloadLiked, onCheckedChange = setDownloadLiked)
                    },
                    onClick = { setDownloadLiked(!downloadLiked) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.playlist_play),
                    title = { Text("Keep playlists updated") },
                    description = { Text("Automatically fetch newly added tracks in downloaded playlists") },
                    trailingContent = {
                        Switch(
                            checked = keepPlaylistsUpdated,
                            onCheckedChange = setKeepPlaylistsUpdated,
                        )
                    },
                    onClick = { setKeepPlaylistsUpdated(!keepPlaylistsUpdated) },
                ),
            ),
        )

        Spacer(Modifier.height(18.dp))

        IosSettingsGroup(
            title = "STORAGE",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.storage),
                    title = { Text("Manage cache & storage") },
                    description = { Text("Inspect downloaded files, song cache, and artwork cache") },
                    onClick = { navController.navigate("settings/storage") },
                ),
            ),
        )
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Download quality") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DownloadQualityOption.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    setQualityRaw(option.name)
                                    showQualityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = option == selectedQuality,
                                onClick = {
                                    setQualityRaw(option.name)
                                    showQualityDialog = false
                                },
                            )
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(option.label, fontWeight = FontWeight.Medium)
                                Text(
                                    option.subtitle,
                                    color = AppTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Close")
                }
            },
        )
    }
}
