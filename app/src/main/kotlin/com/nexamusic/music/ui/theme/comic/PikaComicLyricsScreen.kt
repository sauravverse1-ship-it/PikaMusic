package com.nexamusic.music.ui.theme.comic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nexamusic.music.db.entities.LyricsEntity
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.lyrics.LyricsEntry
import com.nexamusic.music.lyrics.LyricsUtils
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * **PIKA MUSIC — COMIC UNIVERSE 2.0** Priority Japanese Music Magazine Lyrics Screen.
 * Warm ivory paper stock, ultra-restrained print grain & edge topographic lines,
 * bold active line highlighting, tap-to-seek sync, manual scroll with SYNC resume,
 * translation display, copy/share, and live font-size controls.
 */
@Composable
fun PikaComicLyricsScreen(
    mediaMetadata: MediaMetadata,
    lyricsEntity: LyricsEntity?,
    playerConnection: PlayerConnection,
    isPlaying: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val rawLyrics = remember(lyricsEntity) { lyricsEntity?.lyrics?.trim().orEmpty() }
    val isMissing = rawLyrics.isBlank() || rawLyrics == LyricsEntity.LYRICS_NOT_FOUND
    val isSynced = remember(rawLyrics) { rawLyrics.contains('[') && rawLyrics.contains(':') }

    val parsedLines: List<LyricsEntry> = remember(rawLyrics, isSynced) {
        if (isMissing) emptyList()
        else if (isSynced) LyricsUtils.parseLyrics(rawLyrics)
        else rawLyrics.lines().filter { it.isNotBlank() }.map { LyricsEntry(time = -1L, text = it.trim()) }
    }
    val translatedLines: List<String> = remember(lyricsEntity) {
        lyricsEntity?.translatedLyrics
            ?.takeIf { it.isNotBlank() }
            ?.let { tr ->
                if (tr.contains('[') && tr.contains(':')) LyricsUtils.parseLyrics(tr).map { it.text }
                else tr.lines().filter { it.isNotBlank() }
            }
            .orEmpty()
    }

    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(playerConnection.player.duration.takeIf { it > 0 } ?: (mediaMetadata.duration * 1000L)) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var autoScroll by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(translatedLines.isNotEmpty()) }
    var bubbleMode by remember { mutableStateOf(false) }
    var fontScale by remember { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()

    LaunchedEffect(mediaMetadata.id, isPlaying, parsedLines) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val d = playerConnection.player.duration
            if (d > 0) durationMs = d
            if (isSynced && parsedLines.isNotEmpty()) {
                var idx = -1
                for (i in parsedLines.indices) {
                    if (positionMs + 120L >= parsedLines[i].time) idx = i else break
                }
                if (idx != activeIndex) activeIndex = idx
            }
            delay(180L)
        }
    }

    LaunchedEffect(activeIndex, autoScroll) {
        if (autoScroll && isSynced && activeIndex >= 0 && activeIndex < parsedLines.size) {
            listState.animateScrollToItem(index = (activeIndex - 2).coerceAtLeast(0))
        }
    }

    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val stroke = config.inkThicknessDp.coerceIn(1.5f, 3f).dp
    val subtleGrain = (0.028f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.07f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = (0.04f + config.paperGrainIntensity * 0.08f) * config.lyricsTextureScale.coerceIn(0.3f, 1.4f))
            .comicScreentonePattern(lineColor = palette.ink.copy(alpha = 0.03f * config.lyricsTextureScale.coerceIn(0.3f, 1.4f)), spacingDp = 8.dp)
            .comicPaperGrain(inkColor = palette.ink, intensity = subtleGrain)
            .then(
                if (config.topographicVisible) {
                    Modifier.comicTopographicContours(
                        lineColor = palette.ink.copy(alpha = 0.032f),
                        lineCount = 6,
                        topOffsetFraction = 0.04f,
                        seed = 19,
                    )
                } else Modifier
            ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editorial magazine header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.vintagePaper.copy(alpha = 0.92f))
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
                    AsyncImage(
                        model = mediaMetadata.thumbnailUrl,
                        contentDescription = mediaMetadata.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .border(2.dp, palette.deepInk, RoundedCornerShape(5.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaMetadata.title.uppercase(),
                            fontFamily = config.displayFont.toFontFamily(),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artistLine,
                            fontFamily = config.secondaryFont.toFontFamily(),
                            fontStyle = config.secondaryFont.defaultStyle(),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = palette.red,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box {
                        ComicCircularControl(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "Lyrics options",
                            onClick = { showMenu = true },
                            size = 40.dp,
                            iconSize = 20.dp,
                        )
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier
                                .background(palette.paper)
            .comicPaperGrain(inkColor = palette.ink, intensity = (0.04f + config.paperGrainIntensity * 0.08f) * config.lyricsTextureScale.coerceIn(0.3f, 1.4f))
            .comicScreentonePattern(lineColor = palette.ink.copy(alpha = 0.03f * config.lyricsTextureScale.coerceIn(0.3f, 1.4f)), spacingDp = 8.dp)
                                .border(stroke, palette.deepInk, RoundedCornerShape(6.dp)),
                        ) {
                            DropdownMenuItem(
                                text = { Text("Larger Text", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.TextIncrease, null, tint = palette.ink) },
                                onClick = { fontScale = (fontScale + 0.12f).coerceAtMost(1.48f); showMenu = false },
                            )
                            DropdownMenuItem(
                                text = { Text("Smaller Text", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.TextDecrease, null, tint = palette.ink) },
                                onClick = { fontScale = (fontScale - 0.12f).coerceAtLeast(0.80f); showMenu = false },
                            )
                            if (translatedLines.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(if (showTranslation) "Hide Translation" else "Show Translation", fontWeight = FontWeight.Bold, color = palette.ink) },
                                    leadingIcon = { Icon(Icons.Rounded.Translate, null, tint = palette.blue) },
                                    onClick = { showTranslation = !showTranslation; showMenu = false },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Copy Lyrics", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = palette.ink) },
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val plain = parsedLines.joinToString("\n") { it.text }
                                    cm.setPrimaryClip(ClipData.newPlainText("Lyrics", plain))
                                    Toast.makeText(context, "Lyrics copied", Toast.LENGTH_SHORT).show()
                                    showMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (bubbleMode) "Magazine Sheet Mode" else "Comic Panel Bubble Mode", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.Sync, null, tint = palette.blue) },
                                onClick = { bubbleMode = !bubbleMode; showMenu = false },
                            )
                            DropdownMenuItem(
                                text = { Text("Share Lyric Panel PNG", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = palette.red) },
                                onClick = {
                                    showMenu = false
                                    val start = activeIndex.coerceAtLeast(0)
                                    val slice = parsedLines.drop(start).take(4).map { it.text }
                                    scope.launch {
                                        shareComicLyricPanel(
                                            context = context,
                                            title = mediaMetadata.title,
                                            artist = artistLine,
                                            lines = if (slice.isNotEmpty()) slice else parsedLines.take(4).map { it.text },
                                            artworkUrl = mediaMetadata.thumbnailUrl,
                                            palette = palette,
                                        )
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Share Lyrics", fontWeight = FontWeight.Bold, color = palette.ink) },
                                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = palette.red) },
                                onClick = {
                                    val share = "${mediaMetadata.title} — $artistLine\n\n" + parsedLines.take(20).joinToString("\n") { it.text }
                                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, share)
                                    }, "Share lyrics"))
                                    showMenu = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).comicNewsprintRule(color = palette.ink))
            }

            // Editorial magazine metadata ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicLabel(text = if (isSynced) "SYNCED LYRICS" else "LYRICS SHEET", rotationDegrees = -1f)
                val provider = lyricsEntity?.provider?.takeIf { it.isNotBlank() && it != "Unknown" } ?: "PIKA MUSIC PRINT"
                Text(
                    text = provider.uppercase(),
                    fontFamily = PikaComicTokens.BodyFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = palette.inkGrey,
                )
            }

            // Lyrics body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (parsedLines.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        ComicPaperSurface(shadowOffset = 4.dp, cornerRadius = 10.dp, showRegistrationTicks = true) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ComicLabel(text = "NO PRINT FOUND", backgroundColor = palette.red)
                                ComicDisplayText(text = "NO LYRICS AVAILABLE", fontSize = 18f)
                                Text(
                                    text = "Instrumental track or lyrics are not indexed yet.",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontSize = 13.sp,
                                    color = palette.inkGrey,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isSynced) {
                                if (isSynced) {
                                    detectDragGestures(
                                        onDragStart = { autoScroll = false },
                                        onDrag = { _, _ -> },
                                    )
                                }
                            },
                        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        itemsIndexed(parsedLines) { index, entry ->
                            val isActiveLine = !isSynced || index == activeIndex
                            val isPast = isSynced && activeIndex >= 0 && index < activeIndex
                            val scale by animateFloatAsState(
                                targetValue = when {
                                    config.animationMode == ComicAnimationMode.OFF -> 1f
                                    isSynced && index == activeIndex -> 1.03f
                                    else -> 1f
                                },
                                animationSpec = tween(220),
                                label = "lyricScale",
                            )
                            val lineAlpha by animateFloatAsState(
                                targetValue = when {
                                    !isSynced -> 0.92f
                                    index == activeIndex -> 1f
                                    isPast -> 0.38f
                                    else -> 0.56f
                                },
                                animationSpec = tween(220),
                                label = "lyricAlpha",
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (isSynced && index == activeIndex) palette.deepInk else palette.ink,
                                animationSpec = tween(180),
                                label = "lyricColor",
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        alpha = lineAlpha
                                    }
                                    .clip(RoundedCornerShape(if (bubbleMode) 12.dp else 4.dp))
                                    .then(
                                        if (bubbleMode) {
                                            Modifier
                                                .background(if (isSynced && index == activeIndex) palette.red else palette.vintagePaper)
                                                .border(if (isSynced && index == activeIndex) 2.dp else 1.2.dp, palette.deepInk, RoundedCornerShape(12.dp))
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        } else Modifier.padding(vertical = 3.dp)
                                    )
                                    .clickable(enabled = entry.time >= 0L) {
                                        playerConnection.player.seekTo(entry.time)
                                        positionMs = entry.time
                                        activeIndex = index
                                        autoScroll = true
                                    },
                                verticalAlignment = Alignment.Top,
                            ) {
                                if (!bubbleMode && isSynced && index == activeIndex) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp, end = 10.dp)
                                            .width(4.dp)
                                            .height((22f * fontScale).dp)
                                            .background(palette.red, RoundedCornerShape(2.dp))
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    // Smooth karaoke ink-wipe highlight behind the active synced line
                                    if (isSynced && index == activeIndex) {
                                        val nextTime = parsedLines.getOrNull(index + 1)?.time ?: (entry.time + 4000L)
                                        val span = (nextTime - entry.time).coerceAtLeast(800L).toFloat()
                                        val wipe = ((positionMs - entry.time).toFloat() / span).coerceIn(0f, 1f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(wipe.coerceAtLeast(0.08f))
                                                .height(2.4.dp)
                                                .background(
                                                    if (bubbleMode) palette.paper.copy(alpha = 0.85f) else palette.red.copy(alpha = 0.72f),
                                                    RoundedCornerShape(1.5.dp),
                                                )
                                        )
                                    }
                                    Text(
                                        text = entry.text,
                                        fontFamily = if (isActiveLine) config.displayFont.toFontFamily() else PikaComicTokens.BodyFont,
                                        fontWeight = if (isActiveLine) FontWeight.Black else FontWeight.SemiBold,
                                        fontSize = ((if (isActiveLine) 21f else 17f) * fontScale).sp,
                                        lineHeight = ((if (isActiveLine) 29f else 24f) * fontScale).sp,
                                        color = if (bubbleMode && isSynced && index == activeIndex) palette.paper else textColor,
                                    )
                                    if (showTranslation && index < translatedLines.size) {
                                        Text(
                                            text = translatedLines[index],
                                            fontFamily = config.secondaryFont.toFontFamily(),
                                            fontStyle = config.secondaryFont.defaultStyle(),
                                            fontSize = (14.5f * fontScale).sp,
                                            color = palette.blue.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating SYNC resume pill when user scrolled manually
                if (isSynced && !autoScroll) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.red)
                            .border(2.dp, palette.deepInk, RoundedCornerShape(6.dp))
                            .clickable {
                                autoScroll = true
                                scope.launch {
                                    if (activeIndex >= 0) {
                                        listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Sync, null, tint = palette.paper, modifier = Modifier.size(16.dp))
                            Text(
                                text = "SYNC",
                                fontFamily = config.displayFont.toFontFamily(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.paper,
                            )
                        }
                    }
                }
            }

            // Compact editorial bottom transport bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.vintagePaper)
                    .border(width = stroke, color = palette.deepInk)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(palette.paperGrey)
                ) {
                    val f = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    Box(modifier = Modifier.fillMaxWidth(f).height(3.dp).background(palette.red))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComicCircularControl(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        onClick = { playerConnection.seekToPrevious() },
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                    ComicCircularControl(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        onClick = { playerConnection.player.togglePlayPause() },
                        size = 48.dp,
                        iconSize = 26.dp,
                        active = true,
                    )
                    ComicCircularControl(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        onClick = { playerConnection.seekToNext() },
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                }
            }
        }
    }
}
