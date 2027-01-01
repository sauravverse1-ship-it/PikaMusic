package com.nexamusic.music.ui.theme.comic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.nexamusic.music.constants.AudioEffectStyleKey
import com.nexamusic.music.db.entities.LyricsEntity
import com.nexamusic.music.extensions.togglePlayPause
import com.nexamusic.music.extensions.toggleRepeatMode
import com.nexamusic.music.lyrics.LyricsEntry
import com.nexamusic.music.lyrics.LyricsUtils
import com.nexamusic.music.models.MediaMetadata
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.audio.AudioEffectStyle
import com.nexamusic.music.playback.dj.DeckId
import com.nexamusic.music.ui.component.BottomSheetState
import com.nexamusic.music.ui.component.SoundEffectsDialog
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * **2nd Exclusive Special Theme: RONIN BLADE — UNIVERSAL EDITION**
 * Contains **100% of Comic Universe 4.0 features** (live Canvas video, LP-sleeve swipe-to-skip,
 * double-tap Like + crimson flash, long-press Vinyl Turntable Overlay, Quick-Mix DJ Drawer,
 * 12 DSP Sound Effects, Share Issue Cover / Lyric Strip / 9:16 Story Card, Custom Volume HUD,
 * Auto-Mix Harmonic Queue, and Studio customization) inside a dramatic
 * **Obsidian Lacquer, Blood Crimson & Antique Gold** visual language (100% English).
 */
@Composable
fun PikaRoninPlayer(
    mediaMetadata: MediaMetadata,
    playerConnection: PlayerConnection,
    state: BottomSheetState,
    navController: NavController,
    isLiked: Boolean,
    isPlaying: Boolean,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    lyricsEntity: LyricsEntity? = null,
    canvasController: com.nexamusic.music.ui.player.CanvasVideoController? = null,
    hasCanvasVideo: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val config = LocalComicConfig.current
    val palette = RoninBladeColors.toComicPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val menuState = com.nexamusic.music.ui.component.LocalMenuState.current
    val bottomSheetPageState = com.nexamusic.music.ui.component.LocalBottomSheetPageState.current
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val djState by playerConnection.djRemixController.state.collectAsState()
    val (effectStyleId) = rememberPreference(AudioEffectStyleKey, AudioEffectStyle.NONE.id)
    val activeEffect = remember(effectStyleId) { AudioEffectStyle.fromId(effectStyleId) }

    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(playerConnection.player.duration.takeIf { it > 0 } ?: (mediaMetadata.duration * 1000L)) }
    var showMenu by remember { mutableStateOf(false) }
    var showSoundEffects by remember { mutableStateOf(false) }
    var showQuickMix by remember { mutableStateOf(false) }
    var showVinylDeck by remember { mutableStateOf(false) }

    LaunchedEffect(mediaMetadata.id, isPlaying) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            val d = playerConnection.player.duration
            if (d > 0) durationMs = d
            delay(200L)
        }
    }

    val syncedLines = remember(lyricsEntity) {
        val raw = lyricsEntity?.lyrics?.trim().orEmpty()
        if (raw.contains('[') && raw.contains(':')) LyricsUtils.parseLyrics(raw) else emptyList()
    }
    val activeLyricIndex = remember(syncedLines, positionMs) {
        var idx = -1
        for (i in syncedLines.indices) {
            if (positionMs + 140L >= syncedLines[i].time) idx = i else break
        }
        idx
    }
    val activeLyricEntry = syncedLines.getOrNull(activeLyricIndex)
    val activeLyricProgress = remember(activeLyricEntry, activeLyricIndex, positionMs) {
        if (activeLyricEntry == null) 0f
        else {
            val nextT = syncedLines.getOrNull(activeLyricIndex + 1)?.time ?: (activeLyricEntry.time + 3600L)
            val span = (nextT - activeLyricEntry.time).coerceAtLeast(700L).toFloat()
            ((positionMs - activeLyricEntry.time).toFloat() / span).coerceIn(0f, 1f)
        }
    }

    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val animActive = config.animationMode != ComicAnimationMode.OFF
    val sleeveDragX = remember { Animatable(0f) }
    val crimsonFlash = remember { Animatable(0f) }
    val heartPop = remember { Animatable(1f) }
    val emberPhase = if (animActive) {
        rememberInfiniteTransition(label = "roninEmber").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6400, easing = LinearEasing), RepeatMode.Restart),
            label = "emberP",
        ).value
    } else 0.3f

    LaunchedEffect(mediaMetadata.id) {
        if (animActive && config.cmykFlashEnabled) {
            crimsonFlash.snapTo(0.8f)
            crimsonFlash.animateTo(0f, tween(260))
        }
    }
    LaunchedEffect(isLiked) {
        if (animActive && isLiked) {
            heartPop.snapTo(0.74f)
            heartPop.animateTo(1f, ComicMotion.PopSpring)
        }
    }

    val statusPill = when {
        activeEffect != AudioEffectStyle.NONE -> activeEffect.title.uppercase().take(8)
        djState.deckA.bpm > 40f -> "${djState.deckA.bpm.roundToInt()} BPM"
        hasCanvasVideo -> "LIVE"
        else -> "AUDIO"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RoninBladeColors.Obsidian),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. FULL-BLEED ARTWORK HERO WITH PAGODA, RONIN & JAGGED GRASS RIDGE (~56%)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.56f)
                    .comicCmykFlash(crimsonFlash.value, cyanColor = RoninBladeColors.AntiqueGold, redColor = RoninBladeColors.BloodCrimson)
                    .pointerInput(mediaMetadata.id) {
                        detectTapGestures(
                            onLongPress = { showVinylDeck = !showVinylDeck },
                            onDoubleTap = {
                                playerConnection.toggleLike()
                                if (animActive && config.cmykFlashEnabled) {
                                    scope.launch {
                                        crimsonFlash.snapTo(0.65f)
                                        crimsonFlash.animateTo(0f, tween(220))
                                    }
                                }
                            },
                        )
                    }
                    .pointerInput(mediaMetadata.id) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragCancel = { scope.launch { sleeveDragX.animateTo(0f, ComicMotion.SleeveSpring) } },
                            onDragEnd = {
                                val th = 110.dp.toPx()
                                if (total <= -th) playerConnection.seekToNext()
                                else if (total >= th) playerConnection.seekToPrevious()
                                scope.launch { sleeveDragX.animateTo(0f, ComicMotion.SleeveSpring) }
                            },
                            onHorizontalDrag = { ch, dx ->
                                ch.consume()
                                total += dx
                                scope.launch { sleeveDragX.snapTo(total.coerceIn(-180f, 180f) * 0.4f) }
                            },
                        )
                    },
            ) {
                AsyncImage(
                    model = mediaMetadata.thumbnailUrl,
                    contentDescription = mediaMetadata.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = sleeveDragX.value
                            scaleX = 1.02f
                            scaleY = 1.02f
                        },
                )

                // Mount CanvasVideoSurface as soon as Canvas media is loaded so animated art plays.
                if (canvasController != null && (canvasController.hasCanvasMedia || hasCanvasVideo)) {
                    com.nexamusic.music.ui.player.CanvasVideoSurface(
                        controller = canvasController,
                        crop = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Atmospheric crimson dusk vignette melting into obsidian lacquer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to RoninBladeColors.Obsidian.copy(alpha = 0.56f),
                                0.22f to Color.Transparent,
                                0.62f to RoninBladeColors.BloodCrimson.copy(alpha = 0.22f),
                                0.88f to RoninBladeColors.Obsidian.copy(alpha = 0.88f),
                                1.00f to RoninBladeColors.Obsidian,
                            )
                        )
                )

                // Subtle edge silhouettes: pagoda spire (left) + ronin blade (right) + dark grass ridge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .roninSilhouetteArt()
                )

                // Floating crimson ember sparks
                if (animActive) {
                    RoninEmberSparks(phase = emberPhase, modifier = Modifier.fillMaxSize())
                }

                // Long-press interactive Vinyl Turntable Overlay (full Comic 4.0 feature parity!)
                if (showVinylDeck) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(RoninBladeColors.Obsidian.copy(alpha = 0.88f))
                            .clickable { showVinylDeck = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .graphicsLayer { rotationZ = if (isPlaying) emberPhase * 360f else 0f }
                                    .clip(CircleShape)
                                    .background(Color(0xFF140C0D))
                                    .border(2.5.dp, RoninBladeColors.AntiqueGold, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = mediaMetadata.thumbnailUrl,
                                    contentDescription = mediaMetadata.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, RoninBladeColors.BloodCrimson, CircleShape),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RoninChip("-4 BEAT") { playerConnection.djRemixController.beatJump(DeckId.A, -4f) }
                                RoninChip("SPINBACK", filled = true) { playerConnection.djRemixController.triggerBackspin(DeckId.A) }
                                RoninChip("+4 BEAT") { playerConnection.djRemixController.beatJump(DeckId.A, 4f) }
                            }
                            Text(
                                text = "TAP TO EXIT TURNTABLE",
                                fontFamily = PikaComicTokens.BodyFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.2.sp,
                                color = RoninBladeColors.MutedAsh,
                            )
                        }
                    }
                }

                // Top Chrome: [⌄] [I seal]   ...   [AUDIO gold pill] [⋮]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Collapse",
                            tint = RoninBladeColors.BoneIvory,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { state.collapseSoft() },
                        )
                        Box(
                            modifier = Modifier
                                .border(1.2.dp, RoninBladeColors.BloodCrimson, RoundedCornerShape(3.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "I",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = RoninBladeColors.SoftCrimson,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(RoninBladeColors.Obsidian.copy(alpha = 0.72f))
                                .border(1.2.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(4.dp))
                                .clickable { showSoundEffects = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = statusPill,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = RoninBladeColors.AntiqueGold,
                            )
                        }
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = RoninBladeColors.BoneIvory,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable {
                                        menuState.show {
                                            com.nexamusic.music.ui.menu.PlayerMenu(
                                                mediaMetadata = mediaMetadata,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                onShowDetailsDialog = {
                                                    bottomSheetPageState.showFloating {
                                                        com.nexamusic.music.ui.utils.ShowMediaInfo(mediaMetadata.id)
                                                    }
                                                },
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                            )
                        }
                    }
                }
            }

            // 2. MODERN SAMURAI LACQUER LOWER DECK: GLASS LYRIC CAPSULE, KATANA SEEK BAR, WAX SEAL & FLOATING ACTION DOCK
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.45f)
                    .padding(horizontal = 18.dp)
                    .padding(top = 6.dp, bottom = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Frosted obsidian-crimson lyric spotlight capsule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF1A0D10).copy(alpha = 0.78f),
                                    Color(0xFF281016).copy(alpha = 0.65f),
                                    Color(0xFF1A0D10).copy(alpha = 0.78f),
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    RoninBladeColors.BloodCrimson.copy(alpha = 0.45f),
                                    RoninBladeColors.AntiqueGold.copy(alpha = 0.38f),
                                    RoninBladeColors.BloodCrimson.copy(alpha = 0.45f),
                                )
                            ),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .clickable { onOpenLyrics() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val lyricText = activeLyricEntry?.text ?: "Tap for full lyrics & blood-moon view"
                    val words = lyricText.split(" ")
                    val litCount = if (activeLyricEntry != null) (words.size * activeLyricProgress).toInt().coerceIn(1, words.size) else 0
                    Text(
                        text = buildAnnotatedString {
                            words.forEachIndexed { idx, w ->
                                withStyle(
                                    SpanStyle(
                                        color = if (idx < litCount) RoninBladeColors.SoftCrimson else RoninBladeColors.MutedAsh,
                                        fontWeight = if (idx < litCount) FontWeight.Bold else FontWeight.Normal,
                                    )
                                ) {
                                    append(w)
                                    if (idx < words.lastIndex) append(" ")
                                }
                            }
                        },
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.5.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Song Title & Serif Artist with floating glowing Heart Orb
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = mediaMetadata.title,
                            fontWeight = FontWeight.Black,
                            fontSize = 23.sp,
                            color = RoninBladeColors.BoneIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artistLine,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            color = RoninBladeColors.MutedAsh,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .scale(heartPop.value)
                            .clip(CircleShape)
                            .background(
                                if (isLiked) RoninBladeColors.BloodCrimson.copy(alpha = 0.24f)
                                else Color(0xFF1A1215).copy(alpha = 0.85f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isLiked) RoninBladeColors.BloodCrimson else RoninBladeColors.AntiqueGold.copy(alpha = 0.32f),
                                shape = CircleShape,
                            )
                            .clickable { playerConnection.toggleLike() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) RoninBladeColors.SoftCrimson else RoninBladeColors.BoneIvory,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Signature KATANA BLADE Seek Bar + live Audio Quality Badge
                KatanaBladeSeekBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    onSeek = { target ->
                        playerConnection.player.seekTo(target)
                        positionMs = target
                    },
                    centerBadge = {
                        com.nexamusic.music.ui.player.AudioQualityBadge(
                            playerConnection = playerConnection,
                            tint = RoninBladeColors.BoneIvory,
                            chrome = false,
                            onOpenQualitySettings = {
                                state.collapseSoft()
                                navController.navigate("settings/player")
                            },
                            onOpenPipeline = {
                                state.collapseSoft()
                                navController.navigate("settings/audio_pipeline")
                            },
                        )
                    },
                )

                // Modern Luxury Transport Deck: micro mode pills + brushed circular skips + Wax-Seal Play
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (shuffleModeEnabled) RoninBladeColors.AntiqueGold.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (shuffleModeEnabled) RoninBladeColors.AntiqueGold else RoninBladeColors.MutedAsh,
                            modifier = Modifier.size(21.dp),
                        )
                        if (shuffleModeEnabled) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).background(RoninBladeColors.AntiqueGold, CircleShape))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF191114).copy(alpha = 0.85f))
                            .border(0.9.dp, RoninBladeColors.AntiqueGold.copy(alpha = 0.24f), CircleShape)
                            .clickable { playerConnection.seekToPrevious() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = RoninBladeColors.BoneIvory,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    CrimsonWaxSealPlayButton(
                        isPlaying = isPlaying,
                        onClick = { playerConnection.player.togglePlayPause() },
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF191114).copy(alpha = 0.85f))
                            .border(0.9.dp, RoninBladeColors.AntiqueGold.copy(alpha = 0.24f), CircleShape)
                            .clickable { playerConnection.seekToNext() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = RoninBladeColors.BoneIvory,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (repeatMode != Player.REPEAT_MODE_OFF) RoninBladeColors.AntiqueGold.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { playerConnection.player.toggleRepeatMode() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatMode != Player.REPEAT_MODE_OFF) RoninBladeColors.AntiqueGold else RoninBladeColors.MutedAsh,
                            modifier = Modifier.size(21.dp),
                        )
                        if (repeatMode != Player.REPEAT_MODE_OFF) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(4.dp).background(RoninBladeColors.AntiqueGold, CircleShape))
                        }
                    }
                }

                // Ultra-minimal frosted obsidian-glass bottom dock (matches normal player simplicity + Ronin luxury)
                val dockShape = RoundedCornerShape(24.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(dockShape)
                        .background(Color(0xFF140B0E).copy(alpha = 0.72f))
                        .border(
                            width = 0.7.dp,
                            color = RoninBladeColors.AntiqueGold.copy(alpha = 0.22f),
                            shape = dockShape,
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoninDockAction(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = "Like",
                        active = isLiked,
                        activeColor = RoninBladeColors.SoftCrimson,
                        onClick = { playerConnection.toggleLike() },
                        modifier = Modifier.weight(1f),
                    )
                    RoninDockAction(
                        icon = Icons.Rounded.Lyrics,
                        label = "Lyrics",
                        active = activeLyricEntry != null,
                        activeColor = RoninBladeColors.BoneIvory,
                        onClick = onOpenLyrics,
                        modifier = Modifier.weight(1f),
                    )
                    RoninDockAction(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Queue",
                        active = false,
                        activeColor = RoninBladeColors.AntiqueGold,
                        onClick = onOpenQueue,
                        modifier = Modifier.weight(1f),
                    )
                    RoninDockAction(
                        icon = Icons.Rounded.Equalizer,
                        label = "Equalizer",
                        active = activeEffect != AudioEffectStyle.NONE,
                        activeColor = RoninBladeColors.SoftCrimson,
                        onClick = {
                            navController.navigate("settings/equalizer")
                            state.collapseSoft()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    RoninDockAction(
                        icon = Icons.Rounded.Tune,
                        label = "Quick-Mix DJ",
                        active = true,
                        activeColor = RoninBladeColors.AntiqueGold,
                        onClick = { showQuickMix = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Custom matching Volume HUD pill
        PikaComicVolumeHud(modifier = Modifier.align(Alignment.CenterEnd))
    }

    if (showSoundEffects) {
        SoundEffectsDialog(onDismiss = { showSoundEffects = false })
    }
    if (showQuickMix) {
        PikaComicQuickMixSheet(
            djController = playerConnection.djRemixController,
            accentColor = RoninBladeColors.BloodCrimson,
            onDismiss = { showQuickMix = false },
            onOpenFullConsole = {
                showQuickMix = false
                navController.navigate("dj_console")
                state.collapseSoft()
            },
        )
    }
}

@Composable
private fun RoninDockAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) activeColor.copy(alpha = 0.14f) else Color.Transparent)
            .clickable {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else RoninBladeColors.BoneIvory.copy(alpha = 0.78f),
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(width = if (active) 10.dp else 0.dp, height = 2.dp)
                .background(if (active) activeColor else Color.Transparent, CircleShape),
        )
    }
}

/**
 * Signature **KATANA BLADE Seek Bar**:
 * Diamond-wrapped hilt + gold guard (`tsuba`) + glowing white-crimson blade fill + obsidian scabbard + gold end cap.
 */
@Composable
fun KatanaBladeSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    timeColor: Color = RoninBladeColors.MutedAsh,
    centerBadge: (@Composable () -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val safeDuration = durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }
    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val targetFraction = if (dragging) dragFraction else liveFraction
    val animatedFrac by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (dragging) {
            spring(dampingRatio = 1f, stiffness = 2400f)
        } else {
            tween(durationMillis = 220, easing = androidx.compose.animation.core.LinearEasing)
        },
        label = "katanaFrac",
    )
    val dragLift by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "katanaDragLift",
    )

    val sheenTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "katanaSheen")
    val sheenProgress by sheenTransition.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
        ),
        label = "katanaSheenPos",
    )
    val glowPulse by sheenTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.62f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "katanaGlowPulse",
    )

    val effectiveSheen = if (isPlaying || dragging) sheenProgress else -1f
    val effectiveGlow = if (isPlaying || dragging) (glowPulse + dragLift * 0.25f).coerceAtMost(0.9f) else 0.20f

    val displayPos = if (dragging) (dragFraction * safeDuration).toLong() else positionMs
    val remMs = (safeDuration - displayPos).coerceAtLeast(0L)

    fun maybeHaptic(frac: Float) {
        val step = (frac * 20f).toInt()
        if (step != lastHapticStep) {
            lastHapticStep = step
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { off ->
                        val next = (off.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeek((next * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { off ->
                            dragging = true
                            val next = (off.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            dragFraction = next
                            lastHapticStep = (next * 20f).toInt()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragEnd = {
                            onSeek((dragFraction * safeDuration).toLong())
                            dragging = false
                            lastHapticStep = -1
                        },
                        onDragCancel = {
                            dragging = false
                            lastHapticStep = -1
                        },
                        onHorizontalDrag = { ch, _ ->
                            ch.consume()
                            val next = (ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            dragFraction = next
                            maybeHaptic(next)
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val totalW = maxWidth
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height / 2f + 4.dp.toPx()
                val kashiraW = 5.dp.toPx()
                val hiltW = 52.dp.toPx()
                val tsubaW = 7.dp.toPx()
                val habakiW = 7.dp.toPx()
                val bladeStart = kashiraW + hiltW + tsubaW
                val bladeEnd = size.width - 9.dp.toPx()
                val bladeW = (bladeEnd - bladeStart).coerceAtLeast(1f)
                val splitX = bladeStart + bladeW * animatedFrac
                val liftPx = dragLift * 2.0.dp.toPx()
                val exposedW = (splitX - bladeStart).coerceAtLeast(0f)

                // Soft grounded contact shadow beneath the whole Nichirin katana
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.24f + dragLift * 0.14f),
                    topLeft = Offset(0f, cy + 5.dp.toPx() + liftPx * 0.5f),
                    size = Size(size.width - 2.dp.toPx(), 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )

                // 1. KASHIRA (pommel cap) — aged bronze-gold with metallic top sheen
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE7C87D), Color(0xFF9E772E), Color(0xFF563D12)),
                        startY = cy - 6.dp.toPx(),
                        endY = cy + 6.dp.toPx(),
                    ),
                    topLeft = Offset(0f, cy - 5.8.dp.toPx()),
                    size = Size(kashiraW + 1.dp.toPx(), 11.6.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )

                // 2. TSUKA (hilt) — cream ray-skin (samegawa) + diamond-wrapped black/crimson tsuka-ito
                val tsukaH = 10.6.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFEDE6D6), Color(0xFFC5B9A3), Color(0xFF8B806C)),
                        startY = cy - tsukaH / 2f,
                        endY = cy + tsukaH / 2f,
                    ),
                    topLeft = Offset(kashiraW, cy - tsukaH / 2f),
                    size = Size(hiltW, tsukaH),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                )
                // Fine pebbly ray-skin texture dots along center
                var pX = kashiraW + 3.dp.toPx()
                while (pX < kashiraW + hiltW - 2.dp.toPx()) {
                    drawCircle(Color(0xFF6F6452).copy(alpha = 0.35f), 0.75.dp.toPx(), Offset(pX, cy))
                    pX += 3.2.dp.toPx()
                }
                // Classic Demon Slayer criss-cross silk braid (tsuka-ito) leaving diamond windows
                val wrapStep = 8.5.dp.toPx()
                val braidColor = Color(0xFF140D0E)
                val accentBraid = RoninBladeColors.BloodCrimson.copy(alpha = 0.92f)
                var wx = kashiraW + 4.dp.toPx()
                while (wx < kashiraW + hiltW - 2.dp.toPx()) {
                    drawLine(
                        color = braidColor,
                        start = Offset(wx - 3.dp.toPx(), cy - tsukaH / 2f),
                        end = Offset(wx + 3.dp.toPx(), cy + tsukaH / 2f),
                        strokeWidth = 2.6.dp.toPx(),
                    )
                    drawLine(
                        color = accentBraid,
                        start = Offset(wx + 3.dp.toPx(), cy - tsukaH / 2f),
                        end = Offset(wx - 3.dp.toPx(), cy + tsukaH / 2f),
                        strokeWidth = 2.0.dp.toPx(),
                    )
                    wx += wrapStep
                }
                // Subtle gold collar (fuchi) meeting the handguard
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFE7C87D), Color(0xFF9C762F), Color(0xFF5A4014)),
                        startY = cy - 6.dp.toPx(),
                        endY = cy + 6.dp.toPx(),
                    ),
                    topLeft = Offset(kashiraW + hiltW - 3.5.dp.toPx(), cy - 5.9.dp.toPx()),
                    size = Size(3.8.dp.toPx(), 11.8.dp.toPx()),
                )

                // 3. SAYA (obsidian lacquered scabbard) for unplayed segment
                val sayaH = 10.6.dp.toPx()
                val sayaW = (bladeEnd - splitX).coerceAtLeast(0f)
                if (sayaW > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF2B2224), Color(0xFF120D0F), Color(0xFF060405)),
                            startY = cy - sayaH / 2f,
                            endY = cy + sayaH / 2f,
                        ),
                        topLeft = Offset(splitX, cy - sayaH / 2f),
                        size = Size(sayaW, sayaH),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                    // Glossy lacquer specular reflection line along top ridge
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(splitX + 2.dp.toPx(), cy - sayaH / 2f + 1.6.dp.toPx()),
                        end = Offset((bladeEnd - 2.dp.toPx()).coerceAtLeast(splitX + 2.dp.toPx()), cy - sayaH / 2f + 1.6.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                    // Crimson braided sageo cord bands wrapped around scabbard mouth
                    if (sayaW > 14.dp.toPx()) {
                        val cordX = splitX + 6.dp.toPx()
                        drawRect(RoninBladeColors.BloodCrimson, Offset(cordX, cy - sayaH / 2f), Size(2.4.dp.toPx(), sayaH))
                        drawRect(RoninBladeColors.DeepCrimson, Offset(cordX + 3.4.dp.toPx(), cy - sayaH / 2f), Size(2.0.dp.toPx(), sayaH))
                    }
                    // Gold/brass mouth ring (koiguchi) where the blade slides into the scabbard
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFEDD087), Color(0xFFA07830), Color(0xFF563B10)),
                            startY = cy - 6.dp.toPx(),
                            endY = cy + 6.dp.toPx(),
                        ),
                        topLeft = Offset(splitX - 0.5.dp.toPx(), cy - 5.9.dp.toPx()),
                        size = Size(3.6.dp.toPx(), 11.8.dp.toPx()),
                    )
                }

                // 4. KOJIRI (gold scabbard tip cap)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFEDD087), Color(0xFFA07830), Color(0xFF563B10)),
                        startY = cy - 5.6.dp.toPx(),
                        endY = cy + 5.6.dp.toPx(),
                    ),
                    topLeft = Offset(bladeEnd - 0.5.dp.toPx(), cy - 5.4.dp.toPx()),
                    size = Size(8.5.dp.toPx(), 10.8.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )

                // 5. EXPOSED NICHIRIN STEEL BLADE (mune spine + brushed silver body + flame hamon + razor ha)
                if (exposedW > 0f) {
                    val bladeHalfH = 3.9.dp.toPx() + liftPx * 0.5f
                    val auraHalfH = 7.5.dp.toPx() + liftPx * 1.1f

                    // Sun/Flame Breathing ambient glow around drawn blade
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                RoninBladeColors.BloodCrimson.copy(alpha = effectiveGlow * 0.50f),
                                Color(0xFFFF7A30).copy(alpha = effectiveGlow * 0.36f),
                                Color.Transparent,
                            ),
                            startY = cy - auraHalfH,
                            endY = cy + auraHalfH,
                        ),
                        topLeft = Offset(bladeStart, cy - auraHalfH),
                        size = Size(exposedW, auraHalfH * 2f),
                    )

                    // Dark gunmetal upper spine (mune) — signature black Nichirin steel top half
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF15171A), Color(0xFF393E46), Color(0xFF23272C)),
                            startY = cy - bladeHalfH,
                            endY = cy + 0.1.dp.toPx(),
                        ),
                        topLeft = Offset(bladeStart, cy - bladeHalfH),
                        size = Size(exposedW, bladeHalfH + 0.1.dp.toPx()),
                    )

                    // Bright brushed-silver cutting bevel (ha) along lower half
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFC2C9D2), Color(0xFFF6F9FC), Color(0xFFE4E9EF)),
                            startY = cy,
                            endY = cy + bladeHalfH,
                        ),
                        topLeft = Offset(bladeStart, cy),
                        size = Size(exposedW, bladeHalfH),
                    )

                    // Razor specular ridge separating spine (mune) & edge (shinogi)
                    drawLine(
                        color = Color.White.copy(alpha = 0.72f),
                        start = Offset(bladeStart, cy),
                        end = Offset(splitX, cy),
                        strokeWidth = 0.9.dp.toPx(),
                    )

                    // Authentic Demon Slayer wavy flame HAMON temper pattern along the steel
                    if (exposedW > 10.dp.toPx()) {
                        val hamonPath = Path()
                        val waveStart = (bladeStart + habakiW).coerceAtMost(splitX)
                        val stepPx = 4.dp.toPx()
                        var hx = waveStart
                        var idx = 0
                        val phaseShift = if (isPlaying || dragging) sheenProgress * 6.28f else 0f
                        while (hx <= splitX) {
                            val wave = sin(idx * 0.85f - phaseShift).toFloat()
                            val hy = cy + bladeHalfH * 0.42f + wave * 1.35.dp.toPx()
                            if (idx == 0) hamonPath.moveTo(hx, hy) else hamonPath.lineTo(hx, hy)
                            hx += stepPx
                            idx++
                        }
                        drawPath(
                            path = hamonPath,
                            color = Color(0xFFFF5A2A).copy(alpha = (0.48f + effectiveGlow * 0.48f).coerceAtMost(0.95f)),
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                        drawPath(
                            path = hamonPath,
                            color = Color(0xFFFFE59E).copy(alpha = (0.35f + effectiveGlow * 0.4f).coerceAtMost(0.85f)),
                            style = Stroke(width = 0.65.dp.toPx()),
                        )
                    }

                    // Animated metallic light glint sweeping from guard toward the scabbard mouth
                    if (effectiveSheen in -0.25f..1.25f) {
                        val sheenCenter = bladeStart + exposedW * effectiveSheen
                        val sheenW = (exposedW * 0.30f).coerceIn(12.dp.toPx(), 46.dp.toPx())
                        val left = (sheenCenter - sheenW).coerceAtLeast(bladeStart)
                        val right = (sheenCenter + sheenW).coerceAtMost(splitX)
                        if (right > left) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.90f),
                                        Color(0xFFFFD885).copy(alpha = 0.65f),
                                        Color.Transparent,
                                    ),
                                    startX = sheenCenter - sheenW,
                                    endX = sheenCenter + sheenW,
                                ),
                                topLeft = Offset(left, cy - bladeHalfH),
                                size = Size(right - left, bladeHalfH * 2f),
                            )
                        }
                    }

                    // Brushed brass HABAKI collar hugging the blade base next to the tsuba
                    if (exposedW > 3.dp.toPx()) {
                        val actualHabakiW = habakiW.coerceAtMost(exposedW)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color(0xFFF3D792), Color(0xFFB38632), Color(0xFF6B4C18)),
                                startY = cy - bladeHalfH - 1.dp.toPx(),
                                endY = cy + bladeHalfH + 1.dp.toPx(),
                            ),
                            topLeft = Offset(bladeStart, cy - bladeHalfH - 0.8.dp.toPx()),
                            size = Size(actualHabakiW, (bladeHalfH + 0.8.dp.toPx()) * 2f),
                            cornerRadius = CornerRadius(1.2.dp.toPx()),
                        )
                    }

                    // Ember sparks & Sun Breathing flare right where the blade unsheathes from the saya
                    if (isPlaying || dragging) {
                        val sparkX = splitX.coerceAtLeast(bladeStart)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFE59E).copy(alpha = effectiveGlow * 0.95f),
                                    Color(0xFFFF4D26).copy(alpha = effectiveGlow * 0.50f),
                                    Color.Transparent,
                                ),
                                center = Offset(sparkX, cy),
                                radius = (11f + dragLift * 7f).dp.toPx(),
                            ),
                            radius = (11f + dragLift * 7f).dp.toPx(),
                            center = Offset(sparkX, cy),
                        )
                        val t1 = ((sheenProgress * 3.1f) % 1f)
                        val t2 = ((sheenProgress * 2.3f + 0.45f) % 1f)
                        drawCircle(
                            color = Color(0xFFFFD166).copy(alpha = (1f - t1) * 0.92f),
                            radius = (1.8f + dragLift * 0.9f).dp.toPx(),
                            center = Offset(sparkX - t1 * 12.dp.toPx(), cy - (4f + t1 * 10f).dp.toPx()),
                        )
                        drawCircle(
                            color = Color(0xFFFF5A2A).copy(alpha = (1f - t2) * 0.86f),
                            radius = (1.5f + dragLift * 0.7f).dp.toPx(),
                            center = Offset(sparkX - t2 * 16.dp.toPx(), cy + (4f + t2 * 9f).dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - t1) * 0.78f),
                            radius = 1.1.dp.toPx(),
                            center = Offset(sparkX + t1 * 7.dp.toPx(), cy - (6f + t1 * 6f).dp.toPx()),
                        )
                    }
                }

                // 6. TSUBA (sculpted flame-edge Demon Slayer handguard) drawn crisp on top
                val guardHalfH = 11.5.dp.toPx() + liftPx * 0.9f
                val guardLeft = kashiraW + hiltW - 1.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFF3D792), Color(0xFF9F7429), Color(0xFF3E290A)),
                        startY = cy - guardHalfH,
                        endY = cy + guardHalfH,
                    ),
                    topLeft = Offset(guardLeft, cy - guardHalfH),
                    size = Size(tsubaW, guardHalfH * 2f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                // Inner crimson-lacquered core slot inside the tsuba guard
                drawRoundRect(
                    color = RoninBladeColors.BloodCrimson,
                    topLeft = Offset(guardLeft + 1.8.dp.toPx(), cy - guardHalfH + 3.dp.toPx()),
                    size = Size((tsubaW - 3.6.dp.toPx()).coerceAtLeast(1f), (guardHalfH - 3.dp.toPx()) * 2f),
                    cornerRadius = CornerRadius(1.5.dp.toPx()),
                )
            }

            // Floating scrub time tooltip pill above the gold collar while dragging
            if (dragLift > 0.05f) {
                val bubbleX = (totalW * animatedFrac - 24.dp).coerceIn(0.dp, (totalW - 52.dp).coerceAtLeast(0.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = bubbleX, y = (-4).dp)
                        .graphicsLayer {
                            alpha = dragLift
                            scaleX = 0.85f + 0.15f * dragLift
                            scaleY = 0.85f + 0.15f * dragLift
                        }
                        .background(RoninBladeColors.DeepLacquer, RoundedCornerShape(6.dp))
                        .border(1.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = fmtTime(displayPos),
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = RoninBladeColors.BoneIvory,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(fmtTime(displayPos), fontFamily = FontFamily.Serif, fontSize = 12.sp, color = timeColor)
            if (centerBadge != null) {
                centerBadge()
            }
            Text("-${fmtTime(remMs)}", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = timeColor)
        }
    }
}

private fun fmtTime(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(s / 60L, s % 60L)
}

/** Imperial scalloped crimson wax-seal Hero Play/Pause button with double antique-gold rim. */
@Composable
fun CrimsonWaxSealPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = ComicMotion.StampSpring,
        label = "waxPop",
    )
    Box(
        modifier = modifier
            .size(72.dp)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val lobes = 10
            val p = Path()
            val steps = 120
            for (i in 0..steps) {
                val a = i * (2.0 * Math.PI / steps)
                val r = size.minDimension * (0.44f + 0.055f * cos(lobes * a).toFloat())
                val x = cx + r * cos(a).toFloat()
                val y = cy + r * sin(a).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, color = RoninBladeColors.DeepCrimson)
            drawPath(p, color = RoninBladeColors.AntiqueGold, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
            drawCircle(
                color = RoninBladeColors.BloodCrimson,
                radius = size.minDimension * 0.36f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = RoninBladeColors.AntiqueGold.copy(alpha = 0.65f),
                radius = size.minDimension * 0.36f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = RoninBladeColors.BoneIvory,
            modifier = Modifier.size(30.dp),
        )
    }
}

/**
 * **RONIN BLADE — Blood-Moon Serif Lyrics Screen** (full feature parity with Comic 4.0 lyrics:
 * tap-to-seek, translation toggle, comic bubble mode, Share Lyric Strip PNG & font scaling).
 */
@Composable
fun PikaRoninLyricsScreen(
    mediaMetadata: MediaMetadata,
    lyricsEntity: LyricsEntity?,
    playerConnection: PlayerConnection,
    isPlaying: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val menuState = com.nexamusic.music.ui.component.LocalMenuState.current
    val bottomSheetPageState = com.nexamusic.music.ui.component.LocalBottomSheetPageState.current
    val raw = remember(lyricsEntity) { lyricsEntity?.lyrics?.trim().orEmpty() }
    val isMissing = raw.isBlank() || raw == LyricsEntity.LYRICS_NOT_FOUND
    val isSynced = remember(raw) { raw.contains('[') && raw.contains(':') }
    val parsedLines: List<LyricsEntry> = remember(raw, isSynced) {
        if (isMissing) emptyList()
        else if (isSynced) LyricsUtils.parseLyrics(raw)
        else raw.lines().filter { it.isNotBlank() }.map { LyricsEntry(-1L, it.trim()) }
    }
    val translatedLines: List<String> = remember(lyricsEntity) {
        lyricsEntity?.translatedLyrics?.takeIf { it.isNotBlank() }?.let { tr ->
            if (tr.contains('[') && tr.contains(':')) LyricsUtils.parseLyrics(tr).map { it.text }
            else tr.lines().filter { it.isNotBlank() }
        }.orEmpty()
    }
    var positionMs by remember { mutableLongStateOf(playerConnection.player.currentPosition.coerceAtLeast(0L)) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var autoScroll by remember { mutableStateOf(true) }
    var showMenu by remember { mutableStateOf(false) }
    var showTranslation by remember { mutableStateOf(translatedLines.isNotEmpty()) }
    var fontScale by remember { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val artistLine = remember(mediaMetadata.artists) {
        mediaMetadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }

    LaunchedEffect(mediaMetadata.id, isPlaying, parsedLines) {
        while (isActive) {
            positionMs = playerConnection.player.currentPosition.coerceAtLeast(0L)
            if (isSynced && parsedLines.isNotEmpty()) {
                var idx = -1
                for (i in parsedLines.indices) {
                    if (positionMs + 140L >= parsedLines[i].time) idx = i else break
                }
                if (idx != activeIndex) activeIndex = idx
            }
            delay(180L)
        }
    }
    LaunchedEffect(activeIndex, autoScroll) {
        if (autoScroll && isSynced && activeIndex in parsedLines.indices) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RoninBladeColors.Obsidian),
    ) {
        // Giant atmospheric Blood Moon disc behind serif lyrics
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moonR = size.width * 0.42f
            val center = Offset(size.width * 0.62f, size.height * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoninBladeColors.BloodCrimson.copy(alpha = 0.28f),
                        RoninBladeColors.DeepCrimson.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = moonR * 1.45f,
                ),
                radius = moonR * 1.45f,
                center = center,
            )
            drawCircle(
                color = RoninBladeColors.BloodCrimson.copy(alpha = 0.22f),
                radius = moonR * 0.72f,
                center = center,
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Back", tint = RoninBladeColors.BoneIvory, modifier = Modifier.size(30.dp).clickable { onClose() })
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (translatedLines.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Translate,
                            "Translation",
                            tint = if (showTranslation) RoninBladeColors.SoftCrimson else RoninBladeColors.BoneIvory,
                            modifier = Modifier.size(22.dp).clickable { showTranslation = !showTranslation },
                        )
                    }
                    Icon(
                        Icons.Rounded.Share,
                        "Share Lyric Strip",
                        tint = RoninBladeColors.BoneIvory,
                        modifier = Modifier.size(22.dp).clickable {
                            val start = activeIndex.coerceAtLeast(0)
                            val slice = parsedLines.drop(start).take(4).map { it.text }
                            scope.launch {
                                shareComicLyricPanel(
                                    context,
                                    mediaMetadata.title,
                                    artistLine,
                                    if (slice.isNotEmpty()) slice else parsedLines.take(4).map { it.text },
                                    mediaMetadata.thumbnailUrl,
                                    RoninBladeColors.toComicPalette(),
                                )
                            }
                        },
                    )
                    Box {
                        Icon(Icons.Rounded.MoreVert, "Menu", tint = RoninBladeColors.BoneIvory, modifier = Modifier.size(24.dp).clickable { showMenu = true })
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(RoninBladeColors.DeepLacquer).border(1.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(8.dp)),
                        ) {
                            DropdownMenuItem(text = { Text("Larger Text", color = RoninBladeColors.BoneIvory) }, leadingIcon = { Icon(Icons.Rounded.TextIncrease, null, tint = RoninBladeColors.AntiqueGold) }, onClick = { fontScale = (fontScale + 0.12f).coerceAtMost(1.45f); showMenu = false })
                            DropdownMenuItem(text = { Text("Smaller Text", color = RoninBladeColors.BoneIvory) }, leadingIcon = { Icon(Icons.Rounded.TextDecrease, null, tint = RoninBladeColors.AntiqueGold) }, onClick = { fontScale = (fontScale - 0.12f).coerceAtLeast(0.8f); showMenu = false })
                            DropdownMenuItem(text = { Text("Copy Lyrics", color = RoninBladeColors.BoneIvory) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, tint = RoninBladeColors.AntiqueGold) }, onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Lyrics", parsedLines.joinToString("\n") { it.text }))
                                Toast.makeText(context, "Lyrics copied", Toast.LENGTH_SHORT).show()
                                showMenu = false
                            })
                        }
                    }
                }
            }

            if (parsedLines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text("No lyrics available", fontFamily = FontFamily.Serif, fontSize = 20.sp, color = RoninBladeColors.MutedAsh)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(isSynced) {
                            if (isSynced) detectDragGestures(onDragStart = { autoScroll = false }, onDrag = { _, _ -> })
                        },
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    itemsIndexed(parsedLines) { idx, entry ->
                        val isActiveLine = isSynced && idx == activeIndex
                        val color by animateColorAsState(
                            targetValue = if (isActiveLine) RoninBladeColors.SoftCrimson else RoninBladeColors.MutedAsh.copy(alpha = if (idx < activeIndex) 0.42f else 0.72f),
                            animationSpec = tween(200),
                            label = "roninLyricColor",
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = entry.time >= 0L) {
                                    playerConnection.player.seekTo(entry.time)
                                    positionMs = entry.time
                                    activeIndex = idx
                                    autoScroll = true
                                },
                        ) {
                            if (isActiveLine) {
                                val nextT = parsedLines.getOrNull(idx + 1)?.time ?: (entry.time + 3600L)
                                val frac = ((positionMs - entry.time).toFloat() / (nextT - entry.time).coerceAtLeast(700L)).coerceIn(0f, 1f)
                                val words = entry.text.split(" ")
                                val lit = (words.size * frac).toInt().coerceIn(1, words.size)
                                Text(
                                    text = buildAnnotatedString {
                                        words.forEachIndexed { wi, w ->
                                            withStyle(SpanStyle(color = if (wi < lit) RoninBladeColors.SoftCrimson else RoninBladeColors.BoneIvory)) {
                                                append(w); if (wi < words.lastIndex) append(" ")
                                            }
                                        }
                                    },
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = (28f * fontScale).sp,
                                    lineHeight = (35f * fontScale).sp,
                                )
                            } else {
                                Text(
                                    text = entry.text,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = (24f * fontScale).sp,
                                    lineHeight = (31f * fontScale).sp,
                                    color = color,
                                )
                            }
                            if (showTranslation && idx < translatedLines.size) {
                                Text(
                                    text = translatedLines[idx],
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = (15f * fontScale).sp,
                                    color = RoninBladeColors.AntiqueGold.copy(alpha = 0.78f),
                                )
                            }
                        }
                    }
                }
            }

            if (isSynced && !autoScroll) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(RoninBladeColors.BloodCrimson)
                            .border(1.2.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(99.dp))
                            .clickable { autoScroll = true }
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Sync, null, tint = RoninBladeColors.BoneIvory, modifier = Modifier.size(16.dp))
                        Text("SYNC", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = RoninBladeColors.BoneIvory)
                    }
                }
            }
        }
    }
}

/** Dedicated 2nd Special Theme Card shown in Settings → Appearance → Themes. */
@Composable
fun PikaRoninThemeCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenStudio: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(RoninBladeColors.Obsidian)
            .border(
                width = if (enabled) 2.2.dp else 1.4.dp,
                color = if (enabled) RoninBladeColors.AntiqueGold else RoninBladeColors.Divider,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .background(RoninBladeColors.BloodCrimson, RoundedCornerShape(4.dp))
                    .border(1.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "RONIN BLADE",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = RoninBladeColors.BoneIvory,
                )
            }
            Text(
                text = if (enabled) "ACTIVE" else "SPECIAL EDITION #2",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = RoninBladeColors.AntiqueGold,
            )
        }

        // Mini obsidian + blood moon + katana preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(RoninBladeColors.DeepLacquer)
                .border(1.dp, RoninBladeColors.AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = RoninBladeColors.BloodCrimson.copy(alpha = 0.28f),
                    radius = size.height * 0.48f,
                    center = Offset(size.width * 0.78f, size.height * 0.5f),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Obsidian • Crimson • Antique Gold",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = RoninBladeColors.BoneIvory,
                )
                KatanaBladeSeekBar(positionMs = 106_000L, durationMs = 215_000L, onSeek = {})
            }
        }

        Text(
            text = "Includes all Comic 4.0 features (Canvas, Quick-Mix DJ, Turntable, Lyric Strip, 9:16 Story Card, Auto-Mix Queue & 12 DSP FX) with Katana seek bar, Wax-Seal play button & Blood-Moon serif lyrics.",
            fontFamily = PikaComicTokens.BodyFont,
            fontSize = 11.5.sp,
            color = RoninBladeColors.MutedAsh,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onOpenStudio != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RoninBladeColors.EmberCard)
                        .border(1.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(6.dp))
                        .clickable { onOpenStudio() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "STUDIO",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = RoninBladeColors.AntiqueGold,
                    )
                }
            } else Spacer(Modifier.width(1.dp))
            ComicSwitch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun RoninChip(text: String, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (filled) RoninBladeColors.BloodCrimson else RoninBladeColors.Obsidian.copy(alpha = 0.8f))
            .border(1.2.dp, RoninBladeColors.AntiqueGold, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = RoninBladeColors.BoneIvory)
    }
}

/** Subtle pagoda spire (left), ronin silhouette (right) & dark jagged ink-brush grass ridge. */
private fun Modifier.roninSilhouetteArt(): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val ridge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.87f)
        val spikes = 26
        val step = w / spikes
        for (i in 0 until spikes) {
            val sx = i * step
            val tipH = if (i % 3 == 0) 28.dp.toPx() else if (i % 2 == 0) 18.dp.toPx() else 12.dp.toPx()
            lineTo(sx + step * 0.5f, h * 0.87f - tipH)
            lineTo(sx + step, h * 0.87f + 2.dp.toPx())
        }
        lineTo(w, h)
        close()
    }

    // Minimalist pagoda silhouette tucked cleanly on lower-left edge
    val pagoda = Path().apply {
        val px = w * 0.14f
        var py = h * 0.84f
        for (tier in 0 until 4) {
            val tw = (36f - tier * 6f).dp.toPx()
            val th = 14.dp.toPx()
            moveTo(px - tw, py)
            lineTo(px - tw * 0.55f, py - th)
            lineTo(px + tw * 0.55f, py - th)
            lineTo(px + tw, py)
            close()
            py -= th * 1.15f
        }
        moveTo(px - 1.5.dp.toPx(), py)
        lineTo(px, py - 18.dp.toPx())
        lineTo(px + 1.5.dp.toPx(), py)
        close()
    }

    onDrawBehind {
        drawPath(ridge, color = RoninBladeColors.Obsidian)
        drawPath(pagoda, color = RoninBladeColors.Obsidian.copy(alpha = 0.85f))
        drawPath(pagoda, color = RoninBladeColors.BloodCrimson.copy(alpha = 0.45f), style = Stroke(width = 1.dp.toPx()))
    }
}

/** Floating crimson embers rising smoothly near the jagged grass ridge. */
@Composable
private fun RoninEmberSparks(phase: Float, modifier: Modifier = Modifier) {
    val seeds = remember {
        val rng = Random(4410)
        List(14) { Triple(rng.nextFloat(), rng.nextFloat(), 1.6f + rng.nextFloat() * 2.4f) }
    }
    Canvas(modifier = modifier) {
        seeds.forEachIndexed { idx, (xf, yf, rdp) ->
            val prog = (yf - phase + 2f) % 1f
            val x = xf * size.width
            val y = size.height * (0.48f + prog * 0.42f)
            val a = sin(prog * Math.PI).toFloat().coerceIn(0f, 1f) * 0.72f
            val c = if (idx % 4 == 0) RoninBladeColors.AntiqueGold.copy(alpha = a) else RoninBladeColors.SoftCrimson.copy(alpha = a)
            drawCircle(c, radius = rdp.dp.toPx(), center = Offset(x, y))
        }
    }
}
