/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.nexamusic.music.R
import com.nexamusic.music.constants.StopMusicOnTaskClearKey
import com.nexamusic.music.ui.component.IosSettingsGroup
import com.nexamusic.music.ui.component.IosSettingsItem
import com.nexamusic.music.ui.component.findOemAutoStartIntent
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.utils.rememberPreference

@SuppressLint("BatteryLife")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundOptimizationSettings(
    navController: NavController,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Inverted backing key: StopMusicOnTaskClearKey == false means "keep playing when swiped away".
    val (stopOnTaskClear, setStopOnTaskClear) = rememberPreference(
        key = StopMusicOnTaskClearKey,
        defaultValue = false,
    )
    val keepAliveOnRemove = !stopOnTaskClear

    var batteryAllowed by remember { mutableStateOf(isBatteryUnrestricted(context)) }
    var notifAllowed by remember { mutableStateOf(isNotificationAllowed(context)) }
    val oemAutoStartIntent = remember(context) { findOemAutoStartIntent(context) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted -> notifAllowed = granted }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryAllowed = isBatteryUnrestricted(context)
                notifAllowed = isNotificationAllowed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SettingsPage(
        navController = navController,
        title = "Don't Kill My App",
        pageColor = AppTheme.colorScheme.background,
        horizontalPadding = 16.dp,
    ) {
        IosSettingsGroup(
            title = "Keep Playing",
            items = listOf(
                IosSettingsItem(
                    icon = painterResource(R.drawable.notification),
                    title = { Text("Don't kill app when removed") },
                    description = {
                        Text("Keep music playing even if you swipe Pika Music away from recents")
                    },
                    trailingContent = {
                        Switch(
                            checked = keepAliveOnRemove,
                            onCheckedChange = { keepAlive -> setStopOnTaskClear(!keepAlive) },
                        )
                    },
                    onClick = { setStopOnTaskClear(keepAliveOnRemove) },
                ),
            ),
        )

        Spacer(Modifier.height(22.dp))

        val permissionItems = buildList {
            add(
                IosSettingsItem(
                    icon = painterResource(R.drawable.speed),
                    title = { Text("Allow background power usage") },
                    description = {
                        Text(
                            if (batteryAllowed) "Unrestricted battery access enabled"
                            else "Allow Pika Music to run without battery limits in the background",
                        )
                    },
                    trailingContent = {
                        Text(
                            text = if (batteryAllowed) "Granted" else "Not granted",
                            style = AppTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (batteryAllowed) AppTheme.colorScheme.primary else AppTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }
                        }
                    },
                ),
            )

            add(
                IosSettingsItem(
                    icon = painterResource(R.drawable.notification),
                    title = { Text("Media notification permission") },
                    description = {
                        Text(
                            if (notifAllowed) "Playback notifications allowed"
                            else "Required for lock-screen controls & keeping foreground playback alive",
                        )
                    },
                    trailingContent = {
                        Text(
                            text = if (notifAllowed) "Granted" else "Not granted",
                            style = AppTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (notifAllowed) AppTheme.colorScheme.primary else AppTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifAllowed) {
                            runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }
                        }
                    },
                ),
            )

            add(
                IosSettingsItem(
                    icon = painterResource(R.drawable.settings_outlined),
                    title = { Text("App battery usage settings") },
                    description = { Text("Open system App Info → Battery → set to Unrestricted") },
                    trailingContent = {
                        Text(
                            text = "Open",
                            style = AppTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.colorScheme.primary,
                        )
                    },
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                },
                            )
                        }
                    },
                ),
            )

            if (oemAutoStartIntent != null) {
                add(
                    IosSettingsItem(
                        icon = painterResource(R.drawable.settings_outlined),
                        title = { Text("Auto-start / background running") },
                        description = {
                            Text("Recommended for ${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} devices so playback never stops")
                        },
                        trailingContent = {
                            Text(
                                text = "Open",
                                style = AppTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTheme.colorScheme.primary,
                            )
                        },
                        onClick = {
                            runCatching { context.startActivity(oemAutoStartIntent) }
                                .onFailure {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    }
                                }
                        },
                    ),
                )
            }
        }

        IosSettingsGroup(
            title = "Permissions",
            items = permissionItems,
        )

        Spacer(Modifier.height(20.dp))
    }
}

private fun isBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun isNotificationAllowed(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
