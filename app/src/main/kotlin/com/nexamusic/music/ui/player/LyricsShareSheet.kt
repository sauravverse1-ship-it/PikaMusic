/**
 * Ported from TeamBitChord/BitChord AndroidLyricsShareSheet.kt for Pika Music.
 * Full-featured Liquid Glass Lyrics Share sheet:
 * - Video / Image spring-animated segmented control
 * - Gradient / Apple / Spotify / Canvas animated video background switcher
 * - Live animated preview driven per frame by LyricsCardPainter (word sweep, lift, bloom glow)
 * - Story (1080x1920 frosted panel) <-> Card (compact auto-height poster) toggle
 * - Persisted "Show Pika Music logo" switch (LyricsCardLogoKey)
 * - Save to Gallery (Pictures/PikaMusic PNG or Movies/PikaMusic MP4) with Saving.../Saved! feedback
 * - Share sheet via FileProvider (PNG or MP4)
 * - Interactive line picker (up to 5 lines / 250 chars) with automatic "(...)" omission markers
 */

package com.nexamusic.music.ui.player

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.applecanvas.AppleMusicCanvasProvider
import com.nexamusic.music.canvas.CanvasArtwork
import com.nexamusic.music.canvas.TidalCanvasProvider
import com.nexamusic.music.constants.LyricsCardLogoKey
import com.nexamusic.music.nexamusiccanvas.NexaMusicCanvasProvider
import com.nexamusic.music.ui.ios.component.IosToggle
import com.nexamusic.music.ui.replay.ShareAction
import com.nexamusic.music.ui.replay.cacheForSharing
import com.nexamusic.music.ui.replay.saveToGallery
import com.nexamusic.music.ui.replay.sendIntent
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import com.nexamusic.music.utils.SpotifyCanvasLookup
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private enum class ShareCanvasSource(val label: String) {
    APPLE("Apple"),
    SPOTIFY("Spotify"),
    OTHER("Canvas"),
}

private enum class ShareBackgroundOption(val label: String, val source: ShareCanvasSource?) {
    GRADIENT("Gradient", null),
    APPLE("Apple", ShareCanvasSource.APPLE),
    SPOTIFY("Spotify", ShareCanvasSource.SPOTIFY),
    OTHER("Canvas", ShareCanvasSource.OTHER),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsShareSheet(
    title: String,
    artist: String,
    artworkUrl: String?,
    rawLyrics: String,
    onDismiss: () -> Unit,
    songId: String = "",
    durationMs: Long = 0L,
    activePositionMs: Long = 0L,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val palette = rememberArtworkMeshPalette(artworkUrl)
    val accentTop = palette.colors.firstOrNull() ?: Color(0xFF4A1024)
    val accentBottom = palette.colors.lastOrNull() ?: Color(0xFF14060B)

    val allEntries = remember(rawLyrics, durationMs) {
        parseRawLyricsToShareEntries(rawLyrics, durationMs)
    }

    // Auto-select up to 4 lines centred on the current playback position.
    var pickedIndices by remember(allEntries) {
        val startIdx = if (allEntries.isEmpty()) 0 else {
            val active = allEntries.indexOfLast { (it.startMs ?: Long.MAX_VALUE) <= activePositionMs }
            (if (active >= 0) active else 0).coerceIn(0, (allEntries.size - 1).coerceAtLeast(0))
        }
        val initial = LinkedHashSet<Int>()
        var taken = 0
        for (i in startIdx until allEntries.size) {
            if (initial.size >= 4) break
            val t = allEntries[i].text
            if (initial.isNotEmpty() && !fitsOnCard(taken, t)) break
            initial.add(i)
            taken += t.length
        }
        mutableStateOf<Set<Int>>(initial)
    }
    var overBudget by remember { mutableStateOf(false) }
    var editingLines by remember { mutableStateOf(false) }

    val selectedLines = remember(allEntries, pickedIndices) {
        buildSelectedShareLines(allEntries, pickedIndices)
    }

    val songInfo = remember(songId, title, artist, durationMs) {
        LyricsShareSongInfo(
            videoId = songId.ifBlank { "${title}_${artist}" },
            title = title,
            artist = artist,
            durationMs = durationMs,
        )
    }

    val request = remember(songInfo, artworkUrl, selectedLines) {
        LyricsShareRequest(
            song = songInfo,
            artworkUrl = artworkUrl,
            lines = selectedLines.ifEmpty {
                listOf(LyricsShareLine(text = "Select lyrics to share"))
            },
        )
    }

    var image by remember(request) { mutableStateOf<Bitmap?>(null) }
    var painter by remember(request) { mutableStateOf<LyricsCardPainter?>(null) }
    var failed by remember(request) { mutableStateOf(false) }
    var saved by remember(request) { mutableStateOf(false) }
    var saving by remember(request) { mutableStateOf(false) }
    var exporting by remember(request) { mutableStateOf(false) }
    var exported by remember(request) { mutableStateOf<Pair<Any, File>?>(null) }

    var story by remember { mutableStateOf(true) }
    val (showLogo, setShowLogo) = rememberPreference(LyricsCardLogoKey, defaultValue = true)
    var background by remember { mutableStateOf(ShareBackgroundOption.GRADIENT) }
    var asVideo by remember { mutableStateOf(true) }

    // Fetch Apple, Spotify, and fallback Canvas animated artwork clips concurrently.
    var clips by remember(songInfo.videoId) { mutableStateOf<Map<ShareCanvasSource, CanvasArtwork>>(emptyMap()) }
    LaunchedEffect(songInfo.videoId, title, artist) {
        if (title.isBlank()) return@LaunchedEffect
        val storefront = Locale.getDefault().country.lowercase(Locale.ROOT).takeIf { it.length == 2 } ?: "us"
        val cleanTitle = normalizeCanvasSongTitle(title)
        val cleanArtist = normalizeCanvasArtistName(artist)
        val found = withContext(Dispatchers.IO) {
            coroutineScope {
                val appleDef = async {
                    runCatching { AppleMusicCanvasProvider.getBySongArtist(cleanTitle, cleanArtist, "", storefront) }
                        .getOrNull()?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                }
                val spotifyDef = async {
                    runCatching { SpotifyCanvasLookup.getBySongArtist(context, title, artist) }
                        .getOrNull()?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                }
                val otherDef = async {
                    runCatching { TidalCanvasProvider.getBySongArtist(cleanTitle, cleanArtist, "") }
                        .getOrNull()?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                        ?: runCatching { NexaMusicCanvasProvider.getBySongArtist(cleanTitle, cleanArtist) }
                            .getOrNull()?.takeIf { !it.preferredAnimationUrl.isNullOrBlank() }
                }
                buildMap {
                    appleDef.await()?.let { put(ShareCanvasSource.APPLE, it) }
                    spotifyDef.await()?.let { put(ShareCanvasSource.SPOTIFY, it) }
                    otherDef.await()?.let { put(ShareCanvasSource.OTHER, it) }
                }
            }
        }
        clips = found
    }

    val timeline = remember(request) { shareTimeline(request.lines) }
    val videoPossible = timeline != null || clips.isNotEmpty()
    val clip = background.source?.takeIf { asVideo }?.let(clips::get)
    val isVideo = asVideo && (clip != null || timeline != null)

    LaunchedEffect(request, story, showLogo, background, asVideo, accentTop, accentBottom) {
        image = null
        painter = null
        failed = false
        saved = false
        runCatching {
            val paint = lyricsCardPainter(
                context = context,
                card = request,
                story = story,
                showLogo = showLogo,
                transparent = clip != null,
                fallbackTopColor = accentTop.toArgb(),
                fallbackBottomColor = accentBottom.toArgb(),
            )
            image = withContext(Dispatchers.Default) { paint.render(null) }
            painter = paint
        }.onFailure { failed = true }
    }

    suspend fun videoFile(): File? {
        val look = listOf(clip?.preferredAnimationUrl, story, showLogo)
        exported?.takeIf { it.first == look && it.second.exists() }?.let { return it.second }
        exporting = true
        return try {
            val overlay = lyricsCardPainter(
                context = context,
                card = request,
                story = story,
                showLogo = showLogo,
                transparent = true,
                fallbackTopColor = accentTop.toArgb(),
                fallbackBottomColor = accentBottom.toArgb(),
            )
            exportLyricsVideo(
                context = context,
                request = request,
                clip = clip,
                painter = overlay,
                topColor = accentTop.toArgb(),
                bottomColor = accentBottom.toArgb(),
            )?.also { exported = look to it }
        } finally {
            exporting = false
        }
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val previewHeight = (screenHeightDp * PREVIEW_SCREEN_SHARE).dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF16161A).copy(alpha = 0.96f),
        scrimColor = Color.Black.copy(alpha = 0.58f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (screenHeightDp * DRAWER_SCREEN_SHARE).dp)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Grab handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.28f)),
            )

            // Header: title + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Share lyrics",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "The lines you picked, laid out on a card with the cover.",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onDismiss),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Edit lines / Preview switcher (only when lines exist)
            if (allEntries.isNotEmpty()) {
                GlassSegmentedControl(
                    options = listOf("Preview", "Select lines (${pickedIndices.size})"),
                    selectedIndex = if (editingLines) 1 else 0,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        editingLines = it == 1
                        overBudget = false
                    },
                )
            }

            AnimatedContent(
                targetState = editingLines,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "shareModeSwitch",
            ) { picking ->
                if (picking) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val charCount = remember(allEntries, pickedIndices) {
                            pickedIndices.sumOf { allEntries.getOrNull(it)?.text?.length ?: 0 }
                        }
                        Text(
                            text = if (overBudget) "Card is full ($charCount/$SHARE_CARD_CHAR_BUDGET chars)"
                            else "Tap up to $SHARE_CARD_MAX_LINES lines ($charCount/$SHARE_CARD_CHAR_BUDGET chars)",
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 12.5.sp,
                            color = if (overBudget) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.65f),
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = (screenHeightDp * 0.50f).dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(allEntries, key = { idx, _ -> idx }) { idx, entry ->
                                val isPicked = idx in pickedIndices
                                val rowShape = RoundedCornerShape(14.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(
                                            if (isPicked) Color.White.copy(alpha = 0.20f)
                                            else Color.White.copy(alpha = 0.06f),
                                        )
                                        .border(
                                            width = 0.7.dp,
                                            color = if (isPicked) Color.White.copy(alpha = 0.44f)
                                            else Color.White.copy(alpha = 0.10f),
                                            shape = rowShape,
                                        )
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (isPicked) {
                                                pickedIndices = pickedIndices - idx
                                                overBudget = false
                                            } else {
                                                val taken = pickedIndices.sumOf { allEntries.getOrNull(it)?.text?.length ?: 0 }
                                                if (pickedIndices.size < SHARE_CARD_MAX_LINES && fitsOnCard(taken, entry.text)) {
                                                    pickedIndices = pickedIndices + idx
                                                    overBudget = false
                                                } else {
                                                    overBudget = true
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isPicked) Icons.Rounded.Check else Icons.Rounded.FormatQuote,
                                        contentDescription = null,
                                        tint = if (isPicked) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = entry.text,
                                        fontFamily = SFProDisplayFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isPicked) Color.White else Color.White.copy(alpha = 0.78f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        ShareAction(
                            label = "Done (${pickedIndices.size} selected)",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = true,
                            enabled = pickedIndices.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { editingLines = false },
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Video / Image toggle
                        GlassSegmentedControl(
                            options = listOf("Video", "Image"),
                            selectedIndex = if (asVideo && videoPossible) 0 else 1,
                            onSelect = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                asVideo = it == 0
                            },
                            disabled = if (videoPossible) emptySet() else setOf(0),
                        )

                        // Background choices when Video mode is selected
                        if (asVideo && videoPossible) {
                            val choices = ShareBackgroundOption.entries.filter {
                                it != ShareBackgroundOption.OTHER || ShareCanvasSource.OTHER in clips
                            }
                            GlassSegmentedControl(
                                options = choices.map { it.label },
                                selectedIndex = choices.indexOf(background).coerceAtLeast(0),
                                onSelect = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    background = choices[it]
                                },
                                disabled = choices.withIndex()
                                    .filter { (_, c) -> c.source != null && c.source !in clips }
                                    .mapTo(HashSet()) { it.index },
                            )
                        }

                        // Live preview card (animated per VSync frame when synced!)
                        val bitmap = image
                        val ratio = bitmap?.let { it.width.toFloat() / it.height } ?: (9f / 16f)
                        val previewMod = Modifier
                            .fillMaxWidth(0.92f)
                            .wrapContentWidth()
                            .height(previewHeight)
                            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(18.dp))
                            .border(0.7.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(18.dp))

                        if (bitmap == null) {
                            Box(
                                modifier = previewMod.background(Color.White.copy(alpha = 0.06f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color.White.copy(alpha = 0.78f),
                                )
                            }
                        } else if (clip != null) {
                            Box(modifier = previewMod, contentAlignment = Alignment.Center) {
                                CanvasArtworkPlayer(
                                    primaryUrl = clip.preferredAnimationUrl,
                                    fallbackUrl = clip.videoUrl ?: clip.animated,
                                    isPlaying = true,
                                    modifier = Modifier.matchParentSize().blur(PREVIEW_BLUR),
                                )
                                Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = CLIP_SCRIM)))
                                ShareCardPreview(
                                    painter = painter,
                                    card = bitmap,
                                    timeline = timeline.takeIf { isVideo },
                                    modifier = Modifier.matchParentSize(),
                                )
                                if (exporting) ExportSpinnerOverlay()
                            }
                        } else {
                            Box(modifier = previewMod, contentAlignment = Alignment.Center) {
                                ShareCardPreview(
                                    painter = painter,
                                    card = bitmap,
                                    timeline = timeline.takeIf { isVideo },
                                    modifier = Modifier.matchParentSize(),
                                )
                                if (exporting) ExportSpinnerOverlay()
                            }
                        }

                        // Convert to story / Convert to card toggle
                        ShareAction(
                            label = if (story) "Convert to card" else "Convert to story",
                            icon = if (story) Icons.Rounded.Image else Icons.Rounded.ViewAgenda,
                            accent = false,
                            enabled = image != null,
                            plainFill = PlainFill,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                story = !story
                            },
                        )

                        // Show Pika Music logo persisted toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PlainFill)
                                .toggleable(
                                    value = showLogo,
                                    role = Role.Switch,
                                    onValueChange = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        setShowLogo(it)
                                    },
                                )
                                .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Show Pika Music logo",
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            IosToggle(checked = showLogo, onCheckedChange = { setShowLogo(it) })
                        }

                        if (failed) {
                            Text(
                                text = "Could not create the lyrics card",
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 13.5.sp,
                                color = Color(0xFFFF6B6B),
                                textAlign = TextAlign.Center,
                            )
                        }

                        // Save & Share action row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ShareAction(
                                label = "Save",
                                icon = Icons.Rounded.Download,
                                accent = false,
                                enabled = image != null && !exporting && !saving,
                                plainFill = PlainFill,
                                saved = saved,
                                savedLabel = "Saved!",
                                busy = saving,
                                busyLabel = "Saving…",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val drawn = image ?: return@ShareAction
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    saved = false
                                    saving = true
                                    scope.launch {
                                        val done = try {
                                            if (isVideo) {
                                                val video = videoFile()
                                                video != null && saveVideoToGallery(context, video, songInfo.title)
                                            } else {
                                                saveToGallery(context, drawn, songInfo.title, LYRICS_FILE_PREFIX)
                                            }
                                        } finally {
                                            saving = false
                                        }
                                        if (!done) failed = true
                                        saved = done
                                    }
                                },
                            )
                            ShareAction(
                                label = "Share",
                                icon = Icons.Rounded.IosShare,
                                accent = true,
                                enabled = image != null && !exporting && !saving,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val drawn = image ?: return@ShareAction
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        val send = if (isVideo) {
                                            videoFile()?.let { shareVideoIntent(context, it) }
                                        } else {
                                            cacheForSharing(context, drawn, LYRICS_FILE_NAME)
                                                ?.let(::sendIntent)
                                                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        if (send == null) {
                                            failed = true
                                            saved = false
                                        } else {
                                            context.startActivity(
                                                Intent.createChooser(send, "Send your lyrics card")
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    disabled: Set<Int> = emptySet(),
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val density = LocalDensity.current
    val selected = selectedIndex.takeIf { it in options.indices } ?: 0
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(3.dp),
    ) {
        val totalPx = with(density) { maxWidth.toPx() }
        val itemWidthPx = totalPx / options.size.coerceAtLeast(1)
        val motion = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        val pillX by animateFloatAsState(selected * itemWidthPx, motion, label = "segPillX")
        Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val w = itemWidthPx.roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(w, constraints.maxHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(pillX.roundToInt(), 0)
                        }
                    }
                    .clip(RoundedCornerShape(9.5.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
            )
            Row(Modifier.fillMaxWidth()) {
                options.forEachIndexed { idx, label ->
                    val isDisabled = idx in disabled
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.5.dp))
                            .clickable(enabled = !isDisabled) { if (idx != selected) onSelect(idx) }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = if (idx == selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isDisabled) Color.White.copy(alpha = 0.30f) else Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportSpinnerOverlay() {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(26.dp),
            strokeWidth = 2.5.dp,
            color = Color.White.copy(alpha = 0.88f),
        )
    }
}

@Composable
private fun ShareCardPreview(
    painter: LyricsCardPainter?,
    card: Bitmap,
    timeline: ShareTimeline?,
    modifier: Modifier,
) {
    if (painter == null || timeline == null) {
        Image(
            bitmap = card.asImageBitmap(),
            contentDescription = "Your lyrics card",
            modifier = modifier,
        )
        return
    }
    var elapsedMs by remember(painter, timeline) { mutableLongStateOf(0L) }
    LaunchedEffect(painter, timeline) {
        val start = withFrameMillis { it }
        val length = (timeline.durationMs + PREVIEW_REST_MS).coerceAtLeast(1L)
        while (true) withFrameMillis { elapsedMs = (it - start) % length }
    }
    Canvas(modifier.semantics { contentDescription = "Your lyrics card" }) {
        val at = timeline.trackMsAt(elapsedMs * 1000L)
        val scale = size.width / painter.width
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(scale, scale)
            painter.drawOn(native, at)
            native.restore()
        }
    }
}

private const val LYRICS_FILE_NAME = "lyrics.png"
private const val LYRICS_FILE_PREFIX = "pika-lyrics"
private const val DRAWER_SCREEN_SHARE = 0.92f
private const val PREVIEW_SCREEN_SHARE = 0.30f
private const val PREVIEW_REST_MS = 1_200L
private const val CLIP_SCRIM = 0.40f
private val PREVIEW_BLUR = 10.dp
private val PlainFill = Color.White.copy(alpha = 0.10f)
