package com.nexamusic.music.ui.screens.settings

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.nexamusic.music.LocalPlayerConnection
import com.nexamusic.music.constants.AudioEffectStyleKey
import com.nexamusic.music.constants.BitPerfectKey
import com.nexamusic.music.constants.LowEndPerformanceModeKey
import com.nexamusic.music.constants.SpatialAudioKey
import com.nexamusic.music.constants.ThermalGuardEnabledKey
import com.nexamusic.music.constants.VocalSuppressionKey
import com.nexamusic.music.ui.component.shapes.ContinuousRoundedRectangle
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.foundation.IosTheme
import com.nexamusic.music.ui.player.audioQualityDetail
import com.nexamusic.music.ui.player.rememberLiveAudioFormat
import com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec
import com.nexamusic.music.ui.theme.paperCardChrome
import com.nexamusic.music.utils.ThermalGuard
import com.nexamusic.music.utils.rememberPreference

/**
 * Pure verdict helper for the Live Audio Pipeline Inspector.
 * Adapted from Music Paglu (GPL-3.0, https://github.com/sudhanshu632008-hash/Musicpaglu).
 */
internal fun computeBitExactVerdict(
    bitPerfectEnabled: Boolean,
    audioEffectStyle: String,
    spatialAudio: Boolean,
    vocalSuppression: Float,
): Pair<Boolean, String> = when {
    bitPerfectEnabled -> true to "Yes — Bit-Perfect bypasses all DSP"
    audioEffectStyle.isNotBlank() && audioEffectStyle != "NONE" -> false to "No — Sound Effect active ($audioEffectStyle)"
    spatialAudio -> false to "No — Spatial Audio widener active"
    vocalSuppression > 0.01f -> false to "No — Vocal Suppression active (${(vocalSuppression * 100).toInt()}%)"
    else -> true to "Clean — No PCM DSP stages active"
}

@Composable
fun AudioPipelineScreen(navController: NavController) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val mediaMetadata by (playerConnection?.mediaMetadata?.collectAsStateWithLifecycle()
        ?: remember { androidx.compose.runtime.mutableStateOf(null) })
    val thermalLevel by ThermalGuard.level.collectAsStateWithLifecycle()
    val liveFormat = rememberLiveAudioFormat(playerConnection)
    val dbFormat by (playerConnection?.currentFormat?.collectAsState(initial = null)
        ?: remember { androidx.compose.runtime.mutableStateOf(null) })
    val streamMime = dbFormat?.mimeType ?: liveFormat?.sampleMimeType
    val streamCodecs = dbFormat?.codecs ?: liveFormat?.codecs
    val streamBitrate = dbFormat?.bitrate?.takeIf { it > 0 } ?: liveFormat?.bitrate?.takeIf { it > 0 }
    val streamSampleRate = dbFormat?.sampleRate?.takeIf { it > 0 } ?: liveFormat?.sampleRate?.takeIf { it > 0 }
    val streamChannels = liveFormat?.channelCount?.takeIf { it > 0 }
    val formatSummary = remember(streamMime, streamCodecs, streamBitrate, streamSampleRate, streamChannels) {
        val base = if (!streamMime.isNullOrBlank() || !streamCodecs.isNullOrBlank() || streamSampleRate != null) {
            audioQualityDetail(streamMime, streamCodecs, streamBitrate, streamSampleRate)
        } else {
            null
        }
        val ch = when (streamChannels) {
            1 -> "Mono"
            2 -> "Stereo"
            null -> null
            else -> "${streamChannels}ch"
        }
        listOfNotNull(base?.takeIf { it.isNotBlank() }, ch).joinToString(" · ")
    }

    val (bitPerfect) = rememberPreference(BitPerfectKey, defaultValue = false)
    val (effectStyle) = rememberPreference(AudioEffectStyleKey, defaultValue = "NONE")
    val (spatialAudio) = rememberPreference(SpatialAudioKey, defaultValue = false)
    val (vocalSuppression) = rememberPreference(VocalSuppressionKey, defaultValue = 0f)
    val (lowEndMode) = rememberPreference(LowEndPerformanceModeKey, defaultValue = false)
    val (thermalGuardEnabled, setThermalGuardEnabled) = rememberPreference(ThermalGuardEnabledKey, defaultValue = true)

    val powerSave = remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    val outputRoute = remember(context) { resolveActiveOutputRoute(context) }
    val dacCaps = remember(context) { resolveOutputCapabilities(context) }
    val (isExact, verdictText) = remember(bitPerfect, effectStyle, spatialAudio, vocalSuppression) {
        computeBitExactVerdict(bitPerfect, effectStyle, spatialAudio, vocalSuppression)
    }

    val paperSpec = LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
    val cardShape = ContinuousRoundedRectangle(if (paperSpec != null) 14.dp else 20.dp)

    SettingsPage(
        navController = navController,
        title = "Audio Pipeline",
        pageColor = IosTheme.colors.systemGroupedBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PipelineCard(
                stage = "VERDICT",
                title = "Bit-Exact Signal Path",
                detail = verdictText,
                badgeColor = if (isExact) Color(0xFF39D353) else Color(0xFFF5D547),
                paperSpec = paperSpec,
                shape = cardShape,
            )

            PipelineCard(
                stage = "01 · SOURCE",
                title = mediaMetadata?.title ?: "No track playing",
                detail = buildString {
                    val artistLine = mediaMetadata?.artists?.joinToString(", ") { it.name }.orEmpty()
                        .ifBlank { "Start playback to inspect live track details" }
                    append(artistLine)
                    if (formatSummary.isNotBlank()) {
                        append("\nDecoder: ").append(formatSummary)
                    }
                },
                badgeColor = Color(0xFF3155E7),
                paperSpec = paperSpec,
                shape = cardShape,
            )

            PipelineCard(
                stage = "02 · DSP CHAIN",
                title = when {
                    bitPerfect -> "Bypassed (Bit-Perfect ON)"
                    effectStyle != "NONE" -> "Effect: $effectStyle"
                    else -> "Studio Clean"
                },
                detail = buildString {
                    append("Spatial Audio: ").append(if (spatialAudio && !bitPerfect) "ON" else "OFF")
                    append("  •  Vocal Suppression: ").append(if (vocalSuppression > 0.01f && !bitPerfect) "${(vocalSuppression * 100).toInt()}%" else "OFF")
                },
                badgeColor = Color(0xFFFF705F),
                paperSpec = paperSpec,
                shape = cardShape,
            )

            PipelineCard(
                stage = "03 · OUTPUT",
                title = outputRoute,
                detail = dacCaps,
                badgeColor = Color(0xFF70C98B),
                paperSpec = paperSpec,
                shape = cardShape,
            )

            PipelineCard(
                stage = "04 · THERMALGUARD",
                title = if (thermalGuardEnabled) "Thermal State: ${thermalLevel.name}" else "Thermal Detection: OFF",
                detail = buildString {
                    append("Battery Saver: ").append(if (powerSave) "ON" else "OFF")
                    append("  •  Low-End Mode: ").append(if (lowEndMode) "ON" else "OFF")
                    append("\n").append(
                        if (!thermalGuardEnabled) {
                            "Disabled manually — native 60–120 FPS & full effects stay active even when warm."
                        } else when (thermalLevel) {
                            ThermalGuard.Level.NORMAL -> "Unlocked native 60–120 FPS VSync & full effects."
                            ThermalGuard.Level.WARM -> "Softly paced at ~30 FPS to keep device cool."
                            ThermalGuard.Level.HOT -> "Idle overlays paused automatically to prevent heating."
                        },
                    )
                },
                badgeColor = if (!thermalGuardEnabled) {
                    Color(0xFF8E8E93)
                } else when (thermalLevel) {
                    ThermalGuard.Level.NORMAL -> Color(0xFF39D353)
                    ThermalGuard.Level.WARM -> Color(0xFFF5D547)
                    ThermalGuard.Level.HOT -> Color(0xFFFF4D5A)
                },
                paperSpec = paperSpec,
                shape = cardShape,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (paperSpec != null) {
                            Modifier.paperCardChrome(paperSpec, cardShape, cornerRadiusDp = 14.dp)
                        } else {
                            Modifier
                                .clip(cardShape)
                                .background(IosTheme.colors.secondarySystemGroupedBackground)
                                .border(1.dp, SettingsDesign.cardBorder(), cardShape)
                        }
                    )
                    .clickable {
                        val next = !thermalGuardEnabled
                        setThermalGuardEnabled(next)
                        ThermalGuard.setEnabled(context, next)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Auto Thermal Detection",
                        style = IosTheme.typography.body,
                        fontWeight = FontWeight.SemiBold,
                        color = IosTheme.colors.label,
                    )
                    Text(
                        text = "Automatically slow animations & glass blur when the phone heats up or enters Battery Saver.",
                        style = IosTheme.typography.footnote,
                        color = IosTheme.colors.secondaryLabel,
                    )
                }
                Switch(
                    checked = thermalGuardEnabled,
                    onCheckedChange = { next ->
                        setThermalGuardEnabled(next)
                        ThermalGuard.setEnabled(context, next)
                    },
                )
            }

            Spacer(Modifier.height(96.dp))
        }
    }
}

@Composable
private fun PipelineCard(
    stage: String,
    title: String,
    detail: String,
    badgeColor: Color,
    paperSpec: com.nexamusic.music.ui.theme.DecorationPaletteSpec?,
    shape: androidx.compose.ui.graphics.Shape,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (paperSpec != null) {
                    Modifier.paperCardChrome(paperSpec, shape, cornerRadiusDp = 14.dp)
                } else {
                    Modifier
                        .clip(shape)
                        .background(IosTheme.colors.secondarySystemGroupedBackground)
                        .border(1.dp, SettingsDesign.cardBorder(), shape)
                }
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stage,
                style = AppTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = IosTheme.colors.secondaryLabel,
            )
        }
        Text(
            text = title,
            style = AppTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = IosTheme.colors.label,
        )
        Text(
            text = detail,
            style = AppTheme.typography.bodySmall,
            color = IosTheme.colors.secondaryLabel,
        )
    }
}

private fun resolveActiveOutputRoute(context: Context): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Device Audio"
    val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val preferred = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
    } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
    val devName = preferred?.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    return when (preferred?.type) {
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET ->
            if (devName != null) "USB Audio DAC ($devName)" else "USB Audio DAC"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ->
            if (devName != null) "Bluetooth A2DP ($devName)" else "Bluetooth A2DP"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET ->
            "Wired Headphones"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && preferred?.type == AudioDeviceInfo.TYPE_BLE_HEADSET) {
            if (devName != null) "LE Audio Headset ($devName)" else "LE Audio Headset"
        } else {
            "System Audio Output"
        }
    }
}

private fun resolveOutputCapabilities(context: Context): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        ?: return "Active Android audio output route (Media3 AudioSink)"
    val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val preferred = devices.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
    } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        ?: return "Active Android audio output route (Media3 AudioSink)"

    val maxRate = preferred.sampleRates.maxOrNull()
    val rateLabel = if (maxRate != null && maxRate > 0) "${maxRate / 1000.0}".removeSuffix(".0") + " kHz" else null
    val hiRes = maxRate != null && maxRate > 48_000
    val losslessReady = preferred.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
        preferred.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
        preferred.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
        preferred.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
    val parts = buildList {
        add(if (losslessReady) "Lossless-capable output" else "Wireless / speaker output")
        if (rateLabel != null) add("Max $rateLabel")
        if (hiRes) add("Hi-Res ready")
    }
    return parts.joinToString(" · ")
}
