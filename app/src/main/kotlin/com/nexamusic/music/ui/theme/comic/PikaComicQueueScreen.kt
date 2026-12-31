package com.nexamusic.music.ui.theme.comic

import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.playback.PlayerConnection

/**
 * **PIKA MUSIC — COMIC UNIVERSE 2.0** Manga Editorial Queue Screen.
 * Numbered tracklist (`01`, `02`, `03`...), hairline dividers, animated ink equalizer
 * bars on the active track, instant jump-to-track, remove action & shuffle control.
 */
@Composable
fun PikaComicQueueScreen(
    playerConnection: PlayerConnection,
    isPlaying: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val context = LocalContext.current
    val player = playerConnection.player

    var version by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(player.currentMediaItemIndex) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                version++
                currentIndex = player.currentMediaItemIndex
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentIndex = player.currentMediaItemIndex
                version++
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val queueItems = remember(version, player.mediaItemCount) {
        (0 until player.mediaItemCount).map { i -> player.getMediaItemAt(i) }
    }
    val stroke = config.inkThicknessDp.coerceIn(1.4f, 2.6f).dp
    val subtleGrain = (0.028f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.06f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = (0.04f + config.paperGrainIntensity * 0.08f) * config.libraryTextureScale.coerceIn(0.3f, 1.4f))
            .comicScreentonePattern(lineColor = palette.ink.copy(alpha = 0.03f * config.libraryTextureScale.coerceIn(0.3f, 1.4f)), spacingDp = 8.dp)
            .comicPaperGrain(inkColor = palette.ink, intensity = subtleGrain),
    ) {
        // Editorial header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.vintagePaper)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ComicCircularControl(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Back to player",
                    onClick = onClose,
                    size = 40.dp,
                    iconSize = 22.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UP NEXT QUEUE",
                        fontFamily = config.displayFont.toFontFamily(),
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = palette.ink,
                    )
                    Text(
                        text = "${queueItems.size} tracks queued",
                        fontFamily = config.secondaryFont.toFontFamily(),
                        fontStyle = config.secondaryFont.defaultStyle(),
                        fontSize = 13.5.sp,
                        color = palette.inkGrey,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.red)
                        .border(1.5.dp, palette.deepInk, RoundedCornerShape(6.dp))
                        .clickable {
                            val moved = playerConnection.djRemixController.sortQueueHarmonically()
                            Toast.makeText(
                                context,
                                if (moved > 0) "Harmonic order applied ($moved reordered)" else "Queue already sorted or analyzing BPM",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "AUTO-MIX",
                        fontFamily = PikaComicTokens.BodyFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.paper,
                    )
                }
                ComicCircularControl(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    onClick = { player.shuffleModeEnabled = !player.shuffleModeEnabled },
                    size = 38.dp,
                    iconSize = 18.dp,
                    active = player.shuffleModeEnabled,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(5.dp).comicNewsprintRule(color = palette.ink))
        }

        if (queueItems.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                ComicEmptyStatePanel(badge = "EMPTY TAPE", title = "NO TRACKS QUEUED", subtitle = "Add songs or play a playlist to populate your deck.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                itemsIndexed(queueItems) { index, item ->
                    val isActive = index == currentIndex
                    val md = item.mediaMetadata
                    val title = md.title?.toString().orEmpty().ifBlank { "Untitled Track" }
                    val artist = md.artist?.toString().orEmpty().ifBlank { "Unknown Artist" }
                    val art = md.artworkUri

                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isActive) palette.vintagePaper else Color.Transparent)
                                .then(
                                    if (isActive) Modifier.border(stroke, palette.deepInk, RoundedCornerShape(7.dp))
                                    else Modifier
                                )
                                .clickable {
                                    player.seekTo(index, 0L)
                                    if (!player.playWhenReady) player.playWhenReady = true
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                                if (isActive && isPlaying) {
                                    ComicEqualizerBars(color = palette.red)
                                } else {
                                    Text(
                                        text = "%02d".format(index + 1),
                                        fontFamily = config.displayFont.toFontFamily(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.5.sp,
                                        color = if (isActive) palette.red else palette.inkGrey,
                                    )
                                }
                            }
                            AsyncImage(
                                model = art,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(palette.blue)
                                    .border(1.5.dp, palette.deepInk, RoundedCornerShape(5.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontFamily = if (isActive) config.displayFont.toFontFamily() else PikaComicTokens.BodyFont,
                                    fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                                    fontSize = if (isActive) 13.sp else 14.sp,
                                    color = if (isActive) palette.red else palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = artist,
                                    fontFamily = config.secondaryFont.toFontFamily(),
                                    fontStyle = config.secondaryFont.defaultStyle(),
                                    fontSize = 13.sp,
                                    color = palette.inkGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from queue",
                                    tint = palette.inkGrey,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            runCatching { player.removeMediaItem(index) }
                                        },
                                )
                            }
                        }
                        if (isActive) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.ink.copy(alpha = 0.28f)))
                                ComicLabel(text = "UP NEXT MIX", backgroundColor = palette.deepInk, rotationDegrees = -0.8f)
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(palette.ink.copy(alpha = 0.28f)))
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 46.dp)
                                    .height(1.dp)
                                    .background(palette.ink.copy(alpha = 0.14f))
                            )
                        }
                    }
                }
            }
        }

        // Compact bottom transport bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.vintagePaper)
                .border(stroke, palette.deepInk)
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ComicCircularControl(Icons.Rounded.SkipPrevious, "Previous", onClick = { playerConnection.seekToPrevious() }, size = 40.dp, iconSize = 20.dp)
            ComicCircularControl(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                onClick = { player.togglePlayPause() },
                size = 48.dp,
                iconSize = 26.dp,
                active = true,
            )
            ComicCircularControl(Icons.Rounded.SkipNext, "Next", onClick = { playerConnection.seekToNext() }, size = 40.dp, iconSize = 20.dp)
        }
    }
}

/** Tiny animated 3-bar ink equalizer indicator for the active queue row. */
@Composable
fun ComicEqualizerBars(color: Color, modifier: Modifier = Modifier) {
    val config = LocalComicConfig.current
    val animate = config.animationMode != ComicAnimationMode.OFF
    val h1: Float
    val h2: Float
    val h3: Float
    if (animate) {
        val tr = rememberInfiniteTransition(label = "eqBars")
        h1 = tr.animateFloat(0.28f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1").value
        h2 = tr.animateFloat(1f, 0.35f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b2").value
        h3 = tr.animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse), label = "b3").value
    } else {
        h1 = 0.6f; h2 = 1f; h3 = 0.7f
    }
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((15f * frac).dp)
                    .background(color, RoundedCornerShape(1.5.dp))
            )
        }
    }
}
