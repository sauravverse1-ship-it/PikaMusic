/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nexamusic.music.R
import com.nexamusic.music.constants.AppleMusicLyricsBlurKey
import com.nexamusic.music.constants.LyricsAnimationStyle
import com.nexamusic.music.constants.LyricsGlowEffectKey
import com.nexamusic.music.constants.LyricsStandardBlurKey
import com.nexamusic.music.ui.component.IosSettingsGroup
import com.nexamusic.music.ui.component.IosSettingsItem
import com.nexamusic.music.ui.component.lyricsStyleLabel
import com.nexamusic.music.ui.ios.compat.AlertDialog
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.compat.TextButton
import com.nexamusic.music.utils.rememberEnumPreference
import com.nexamusic.music.utils.rememberPreference

/** Lyrics look: glow and the two blur modes. Kept apart from the animation style and text layout. */
@Composable
fun LyricsSettingsScreen(navController: NavController) {
    val (animationStyle, _) = rememberEnumPreference(com.nexamusic.music.constants.LyricsAnimationStyleKey, LyricsAnimationStyle.BITCHORD)
    val context = androidx.compose.ui.platform.LocalContext.current
    val credentials = remember(context) { context.getSharedPreferences("lyrics_credentials", android.content.Context.MODE_PRIVATE) }
    var paxKey by remember { mutableStateOf(credentials.getString("paxsenix_api_key", "").orEmpty()) }
    val (glow, onGlowChange) = rememberPreference(LyricsGlowEffectKey, defaultValue = true)
    val (appleBlur, onAppleBlurChange) = rememberPreference(AppleMusicLyricsBlurKey, defaultValue = true)
    val (standardBlur, onStandardBlurChange) = rememberPreference(LyricsStandardBlurKey, defaultValue = false)
    val (liveNotifLyrics, onLiveNotifLyricsChange) = rememberPreference(
        com.nexamusic.music.constants.LiveLyricsInNotificationKey,
        defaultValue = false,
    )
    var showRestartDialog by remember { mutableStateOf(false) }

    fun setLiveNotifLyrics(enabled: Boolean) {
        val turningOn = enabled && !liveNotifLyrics
        onLiveNotifLyricsChange(enabled)
        if (turningOn) {
            showRestartDialog = true
        }
    }

    SettingsPage(navController = navController, title = stringResource(R.string.lyrics), horizontalPadding = 16.dp) {
        IosSettingsGroup(title = stringResource(R.string.lyrics_animation_style), items = listOf(
            IosSettingsItem(
                icon = painterResource(R.drawable.lyrics),
                title = { Text(lyricsStyleLabel(animationStyle)) },
                description = { Text(stringResource(R.string.lyrics_centered_scroll_description)) },
                onClick = { SettingsSheets.open = SettingsAction.LyricsStyle },
            ),
        ))
        LyricsFontSettings()
        IosSettingsGroup(title = "Lyrics sources", items = listOf(
            IosSettingsItem(
                icon = painterResource(R.drawable.lyrics),
                title = { Text("Provider order and availability") },
                description = { Text("Drag to reorder sources and enable or disable each provider.") },
                onClick = { navController.navigate("settings/content/advanced") },
            ),
        ))
        com.nexamusic.music.ui.ios.compat.OutlinedTextField(
            value = paxKey,
            onValueChange = {
                paxKey = it
                credentials.edit().putString("paxsenix_api_key", it.trim()).apply()
            },
            label = { Text("PaxSenix API key") },
            supportingText = { Text("Used by PaxSenix Spotify and Musixmatch sources") },
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
        )
        IosSettingsGroup(
            title = "Lyrics effects",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.lyrics_glow_effect)) },
                    description = { Text(stringResource(R.string.lyrics_glow_effect_desc)) },
                    trailingContent = { Switch(checked = glow, onCheckedChange = onGlowChange) },
                    onClick = { onGlowChange(!glow) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.apple_music_lyrics_blur)) },
                    description = { Text(stringResource(R.string.apple_music_lyrics_blur_desc)) },
                    trailingContent = { Switch(checked = appleBlur, onCheckedChange = onAppleBlurChange) },
                    onClick = { onAppleBlurChange(!appleBlur) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.lyrics),
                    title = { Text(stringResource(R.string.standard_lyrics_blur)) },
                    description = { Text(stringResource(R.string.apple_music_lyrics_blur_desc)) },
                    trailingContent = { Switch(checked = standardBlur, onCheckedChange = onStandardBlurChange) },
                    onClick = { onStandardBlurChange(!standardBlur) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.notification),
                    title = { Text("Live lyrics in notification") },
                    description = { Text("Show synced live lyrics with timeline in notification & lock screen (restart app after enabling)") },
                    trailingContent = { Switch(checked = liveNotifLyrics, onCheckedChange = ::setLiveNotifLyrics) },
                    onClick = { setLiveNotifLyrics(!liveNotifLyrics) },
                ),
            ),
        )
        Spacer(Modifier.height(32.dp))
    }

    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("Restart Required") },
            text = {
                Text("Live lyrics with timeline has been enabled. Please restart Pika Music so the notification and lock screen service applies it properly.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartDialog = false
                        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        if (intent != null) {
                            context.startActivity(intent)
                        }
                        Runtime.getRuntime().exit(0)
                    },
                ) {
                    Text("Restart Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartDialog = false }) {
                    Text("Later")
                }
            },
        )
    }
}
