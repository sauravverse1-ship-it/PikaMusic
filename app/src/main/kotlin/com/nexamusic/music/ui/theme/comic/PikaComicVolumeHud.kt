package com.nexamusic.music.ui.theme.comic

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Sleek **Comic Universe 4.0 Vertical Volume HUD Pill** rendered inside the app
 * whenever the user adjusts media volume via hardware buttons.
 */
@Composable
fun PikaComicVolumeHud(modifier: Modifier = Modifier) {
    val palette = LocalPikaComicPalette.current
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var volume by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    var visible by remember { mutableStateOf(false) }
    var triggerTick by remember { mutableLongStateOf(0L) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                if (now != volume) {
                    volume = now
                    visible = true
                    triggerTick++
                }
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    LaunchedEffect(triggerTick) {
        if (visible) {
            delay(1300L)
            visible = false
        }
    }

    val frac = (volume.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
    val pct = (frac * 100f).toInt()

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .padding(end = 14.dp)
                .width(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(palette.paper)
                .border(2.dp, palette.deepInk, RoundedCornerShape(22.dp))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$pct",
                fontFamily = PikaComicTokens.BodyFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = palette.deepInk,
            )
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.cream)
                    .border(1.2.dp, palette.deepInk, RoundedCornerShape(5.dp)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(frac)
                        .background(palette.red)
                )
            }
            Icon(
                imageVector = if (volume == 0) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = if (volume == 0) palette.inkGrey else palette.deepInk,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
