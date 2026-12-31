package com.nexamusic.music.ui.theme.comic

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

/**
 * **Printed Bookmark Mini-Player** for **PIKA MUSIC — COMIC UNIVERSE 2.0**.
 * Lightweight paper strip floating cleanly above the rounded pill nav bar with
 * hairline ink border, tiny live-playing dot, and razor-thin progress edge.
 */
@Composable
fun PikaComicMiniPlayer(
    title: String,
    artist: String,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    progressFraction: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(shape)
            .background(palette.paper.copy(alpha = 0.97f))
            .comicCardTexture(palette = palette, config = config, scale = 0.75f)
            .border(config.inkThicknessDp.coerceIn(1.3f, 2.2f).dp, palette.deepInk.copy(alpha = 0.9f), shape)
            .clickable(onClick = onExpand),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Razor-thin top bookmark rule
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.ink.copy(alpha = 0.14f)))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.blue)
                        .border(1.4.dp, palette.deepInk, RoundedCornerShape(8.dp)),
                ) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isPlaying) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(palette.red))
                        }
                        Text(
                            text = title.uppercase(),
                            fontFamily = config.displayFont.toFontFamily(),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = artist,
                        fontFamily = config.secondaryFont.toFontFamily(),
                        fontStyle = config.secondaryFont.defaultStyle(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = palette.inkGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                ComicCircularControl(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    onClick = onTogglePlayPause,
                    size = 34.dp,
                    iconSize = 18.dp,
                    borderWidth = 1.4.dp,
                    shadowOffset = 0.dp,
                )
                Spacer(Modifier.width(6.dp))
                ComicCircularControl(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    onClick = onNext,
                    size = 34.dp,
                    iconSize = 18.dp,
                    borderWidth = 1.4.dp,
                    shadowOffset = 0.dp,
                )
            }
            // Hairline progress edge along bottom bookmark lip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(palette.paperGrey.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(palette.red)
                )
            }
        }
    }
}
