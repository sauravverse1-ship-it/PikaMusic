/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 */

package com.nexamusic.music.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.nexamusic.music.R
import com.nexamusic.music.constants.LockScreenAnimatedArtworkKey
import com.nexamusic.music.constants.LockScreenKeepAwakeKey
import com.nexamusic.music.constants.LockScreenLargeClockKey
import com.nexamusic.music.constants.LockScreenPlayerKey
import com.nexamusic.music.constants.LockScreenQuickActionsKey
import com.nexamusic.music.constants.LockScreenTallArtworkKey
import com.nexamusic.music.constants.LockScreenWhenPausedKey
import com.nexamusic.music.ui.component.IosSettingsGroup
import com.nexamusic.music.ui.component.IosSettingsItem
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.foundation.IosTheme
import com.nexamusic.music.ui.lockscreen.LockScreenAccess
import com.nexamusic.music.ui.lockscreen.LockScreenController
import com.nexamusic.music.utils.rememberPreference

@Composable
fun LockScreenSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasAccess by remember { mutableStateOf(LockScreenAccess.granted(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAccess = LockScreenAccess.granted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val (enabled, onEnabledChange) = rememberPreference(LockScreenPlayerKey, defaultValue = false)
    val (whenPaused, onWhenPausedChange) = rememberPreference(LockScreenWhenPausedKey, defaultValue = false)
    val (largeClock, onLargeClockChange) = rememberPreference(LockScreenLargeClockKey, defaultValue = true)
    val (animatedArtwork, onAnimatedArtworkChange) = rememberPreference(LockScreenAnimatedArtworkKey, defaultValue = true)
    val (tallArtwork, onTallArtworkChange) = rememberPreference(LockScreenTallArtworkKey, defaultValue = false)
    val (quickActions, onQuickActionsChange) = rememberPreference(LockScreenQuickActionsKey, defaultValue = true)
    val (keepAwake, onKeepAwakeChange) = rememberPreference(LockScreenKeepAwakeKey, defaultValue = false)

    val setEnabled: (Boolean) -> Unit = { next ->
        onEnabledChange(next)
        LockScreenController.enabled = next
        if (next && !LockScreenAccess.granted(context)) {
            LockScreenAccess.openNextMissing(context)
        }
    }
    val setWhenPaused: (Boolean) -> Unit = { next ->
        onWhenPausedChange(next)
        LockScreenController.showWhenPaused = next
    }

    SettingsPage(
        navController = navController,
        title = stringResource(R.string.lock_screen),
        horizontalPadding = 16.dp,
    ) {
        IosSettingsGroup(
            title = stringResource(R.string.lock_screen),
            items = buildList {
                add(
                    IosSettingsItem(
                        icon = painterResource(R.drawable.lock),
                        title = { Text(stringResource(R.string.lock_screen_player)) },
                        description = { Text(stringResource(R.string.lock_screen_player_subtitle)) },
                        trailingContent = {
                            Switch(checked = enabled, onCheckedChange = setEnabled)
                        },
                        onClick = { setEnabled(!enabled) },
                    ),
                )
                if (!hasAccess) {
                    add(
                        IosSettingsItem(
                            icon = painterResource(R.drawable.security),
                            title = { Text(stringResource(R.string.lock_screen_player_permission)) },
                            description = { Text(stringResource(R.string.lock_screen_player_permission_subtitle)) },
                            onClick = { LockScreenAccess.openNextMissing(context) },
                        ),
                    )
                }
                add(
                    IosSettingsItem(
                        icon = painterResource(R.drawable.pause),
                        title = { Text(stringResource(R.string.lock_screen_when_paused)) },
                        description = { Text(stringResource(R.string.lock_screen_when_paused_subtitle)) },
                        trailingContent = {
                            Switch(checked = whenPaused, onCheckedChange = setWhenPaused)
                        },
                        onClick = { setWhenPaused(!whenPaused) },
                    ),
                )
            },
        )

        Spacer(Modifier.height(24.dp))

        IosSettingsGroup(
            title = "Appearance",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.history),
                    title = { Text(stringResource(R.string.lock_screen_clock)) },
                    description = {
                        Text(
                            if (largeClock) stringResource(R.string.lock_screen_clock_large)
                            else stringResource(R.string.lock_screen_clock_compact),
                        )
                    },
                    trailingContent = {
                        Switch(checked = largeClock, onCheckedChange = onLargeClockChange)
                    },
                    onClick = { onLargeClockChange(!largeClock) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.canvas_art),
                    title = { Text(stringResource(R.string.lock_screen_animated_artwork)) },
                    description = { Text(stringResource(R.string.lock_screen_animated_artwork_subtitle)) },
                    trailingContent = {
                        Switch(checked = animatedArtwork, onCheckedChange = onAnimatedArtworkChange)
                    },
                    onClick = { onAnimatedArtworkChange(!animatedArtwork) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.crop),
                    title = { Text(stringResource(R.string.lock_screen_tall_artwork)) },
                    description = { Text(stringResource(R.string.lock_screen_tall_artwork_subtitle)) },
                    trailingContent = {
                        Switch(checked = tallArtwork, onCheckedChange = onTallArtworkChange)
                    },
                    onClick = { onTallArtworkChange(!tallArtwork) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.tune),
                    title = { Text(stringResource(R.string.lock_screen_quick_actions)) },
                    description = { Text(stringResource(R.string.lock_screen_quick_actions_subtitle)) },
                    trailingContent = {
                        Switch(checked = quickActions, onCheckedChange = onQuickActionsChange)
                    },
                    onClick = { onQuickActionsChange(!quickActions) },
                ),
                IosSettingsItem(
                    icon = painterResource(R.drawable.palette),
                    title = { Text(stringResource(R.string.lock_screen_keep_awake)) },
                    description = { Text(stringResource(R.string.lock_screen_keep_awake_subtitle)) },
                    trailingContent = {
                        Switch(checked = keepAwake, onCheckedChange = onKeepAwakeChange)
                    },
                    onClick = { onKeepAwakeChange(!keepAwake) },
                ),
            ),
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.lock_screen_footer),
            style = IosTheme.typography.footnote,
            color = IosTheme.colors.secondaryLabel,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}
