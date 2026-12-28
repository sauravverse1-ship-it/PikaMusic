/**
 * Ported from TeamBitChord/BitChord TopPicksShelf.kt / TopPicks.kt for Pika Music.
 * Licensed under GPL-3.0 | Adapted cleanly to Pika Music branding & YouTube Music API.
 */

package com.nexamusic.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.music.innertube.YouTube
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.WatchEndpoint
import com.nexamusic.music.LocalPlayerAwareWindowInsets
import com.nexamusic.music.LocalPlayerConnection
import com.nexamusic.music.R
import com.nexamusic.music.models.toMediaMetadata
import com.nexamusic.music.extensions.toMediaItem
import com.nexamusic.music.playback.PlayerConnection
import com.nexamusic.music.playback.queues.ListQueue
import com.nexamusic.music.ui.component.IconButton
import com.nexamusic.music.ui.component.NavigationTitle
import com.nexamusic.music.ui.utils.backToMain
import com.nexamusic.music.ui.utils.bleedStart
import com.nexamusic.music.ui.utils.plusStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.platform.LocalLayoutDirection

enum class PikaMood(
    val title: String,
    val params: String,
    val background: Color,
    val stroke: Color,
    val shelfWords: List<String> = emptyList(),
    val isCoreMood: Boolean = false,
) {
    // 7 core Find Your Mood tiles shown on Home
    ENERGY("Energy", ENERGIZE, Color(0xFF1EBD38), Color(0xFFE2F6A2), isCoreMood = true),
    RELAX("Relax", CHILL_CATEGORY, Color(0xFF31AFF3), Color(0xFFB4E9FF), listOf("unwind", "peaceful", "relaxing", "laidback"), isCoreMood = true),
    FEELING_BLUE("Feeling Blue", SAD, Color(0xFF253AB2), Color(0xFF6CC4FF), listOf("sad", "melanchol", "lonely"), isCoreMood = true),
    FEEL_GOOD("Feel Good", FEEL_GOOD_CATEGORY, Color(0xFFF2A900), Color(0xFFFFE8A0), isCoreMood = true),
    FOCUS("Focus", FOCUS_CATEGORY, Color(0xFFF28400), Color(0xFFFFD6A4), isCoreMood = true),
    HEARTBREAK("Heartbreak", SAD, Color(0xFFEA3520), Color(0xFFFFA690), listOf("heartbreak", "breakup", "break-up", "broken", "heartache"), isCoreMood = true),
    LOVE("Love", ROMANCE, Color(0xFFF34CA0), Color(0xFFFFB8DC), isCoreMood = true),

    // Extended moods & activities shown in Show All grid
    AFTER_HOURS("After Hours", CHILL_CATEGORY, Color(0xFF3A1F78), Color(0xFFC9B6FF), listOf("deep grooves", "electronic", "jazz", "r&b")),
    ALONE_TIME("Alone Time", CHILL_CATEGORY, Color(0xFF2C6E8C), Color(0xFFA9E2F5), listOf("mellow", "acoustic", "laidback")),
    CHILL("Chill", CHILL_CATEGORY, Color(0xFF138A86), Color(0xFFA6F0E6), listOf("chill", "chilled")),
    COMMUTING("Commuting", COMMUTE, Color(0xFF17855F), Color(0xFFA8EFD0)),
    EATING_COOKING("Eating & Cooking", CHILL_CATEGORY, Color(0xFFD9621A), Color(0xFFFFD3A8), listOf("coffee", "soul", "jazz", "r&b")),
    EVENING("Evening", CHILL_CATEGORY, Color(0xFF2A3A8C), Color(0xFFB8C6FF), listOf("unwind", "acoustic", "laidback", "jazz")),
    FITNESS("Fitness", WORKOUT, Color(0xFF8DB014), Color(0xFFEFFFA8), listOf("gym", "cardio", "essentials")),
    GAMING("Gaming", GAMING_CATEGORY, Color(0xFF239A2A), Color(0xFFB8FFB0)),
    HOME("Home", CHILL_CATEGORY, Color(0xFF0E8A6C), Color(0xFFA8F2DB), listOf("coffee shop", "chill pop", "laidback")),
    MORNING("Morning", FEEL_GOOD_CATEGORY, Color(0xFFF08C1A), Color(0xFFFFE2A6), listOf("happy", "confident", "pop")),
    MOTIVATION("Motivation", ENERGIZE, Color(0xFFC01E4A), Color(0xFFFFB3C6), listOf("motivation", "power", "beast")),
    OUTDOORS("Outdoors", WORKOUT, Color(0xFF4C8A1E), Color(0xFFD4F5A8), listOf("outdoor", "running")),
    PARTY("Party", PARTY_CATEGORY, Color(0xFFC2287A), Color(0xFFFFC0E0)),
    SLEEP("Sleep", SLEEP_CATEGORY, Color(0xFF26266E), Color(0xFFC2C6FF)),
    SOCIAL("Social", PARTY_CATEGORY, Color(0xFFE0507A), Color(0xFFFFD0DE), listOf("party today", "chill party", "throwback")),
    SPORTS("Sports", ENERGIZE, Color(0xFF1C6CD0), Color(0xFFB8D8FF), listOf("beast", "power", "hip-hop")),
    SUMMERTIME("Summertime", FEEL_GOOD_CATEGORY, Color(0xFFFF8C00), Color(0xFFFFE6A8), listOf("dance", "kicking back", "feel-good pop")),
    HOLIDAY("Holiday", FEEL_GOOD_CATEGORY, Color(0xFFC62828), Color(0xFFFFC8C8), listOf("throwback", "happy")),
    WEEKEND("Weekend", PARTY_CATEGORY, Color(0xFF7A3CC2), Color(0xFFE2CCFF), listOf("party today", "dance")),
    WELLBEING("Wellbeing", CHILL_CATEGORY, Color(0xFF36A98A), Color(0xFFC6F7E6), listOf("mindfulness", "meditation", "yoga")),
    WORK("Work", FOCUS_CATEGORY, Color(0xFF3E63C9), Color(0xFFC4D2FF), listOf("flow", "instrumental", "reading")),
    ;

    companion object {
        const val CATEGORY_BROWSE_ID = "FEmusic_moods_and_genres_category"
    }
}

private const val CHILL_CATEGORY = "ggMPOg1uX1JOQWZFeDByc2Jm"
private const val COMMUTE = "ggMPOg1uX044Z2o5WERLckpU"
private const val ENERGIZE = "ggMPOg1uX2lRZUZiMnNrQnJW"
private const val FEEL_GOOD_CATEGORY = "ggMPOg1uXzZQbDB5eThLRTQ3"
private const val FOCUS_CATEGORY = "ggMPOg1uX0NvNGNhWThMYWRh"
private const val GAMING_CATEGORY = "ggMPOg1uX3NmUVV4Vzl3WGQ0"
private const val PARTY_CATEGORY = "ggMPOg1uX0pmQ0s2V0JRclZs"
private const val ROMANCE = "ggMPOg1uX0FzQ2FhZWtUY211"
private const val SAD = "ggMPOg1uX0JLQ0gySWZKZVY1"
private const val SLEEP_CATEGORY = "ggMPOg1uX1MxaFQ3Z0JMZkN4"
private const val WORKOUT = "ggMPOg1uX09LWkhnTjRGRUJh"

private fun regionHints(): List<String> = when (Locale.getDefault().country) {
    "IN" -> listOf("bollywood", "indian", "hindi", "punjabi", "desi")
    "PK" -> listOf("pakistani", "urdu", "punjabi")
    "KR" -> listOf("k-pop", "korean")
    "JP" -> listOf("j-pop", "japanese")
    "BR" -> listOf("brazil", "sertanejo", "funk")
    "MX", "ES", "AR", "CO", "CL", "PE" -> listOf("latin", "latino", "reggaeton")
    else -> emptyList()
}

private suspend fun playMoodStation(mood: PikaMood, playerConnection: PlayerConnection) {
    val hints = regionHints()
    val items = withContext(Dispatchers.IO) {
        runCatching {
            val browse = YouTube.browse(PikaMood.CATEGORY_BROWSE_ID, mood.params).getOrNull() ?: return@runCatching emptyList()
            val candidates = browse.items.filter { section ->
                section.items.any { it is PlaylistItem }
            }
            if (candidates.isEmpty()) return@runCatching emptyList()
            val score = { section: com.music.innertube.pages.BrowseResult.Item ->
                val title = section.title.orEmpty().lowercase(Locale.ROOT)
                2 * mood.shelfWords.count { it in title } + hints.count { it.isNotBlank() && it in title }
            }
            val best = candidates.maxOf(score)
            val chosenShelf = candidates.filter { score(it) == best }.random()
            val chosenPlaylists = chosenShelf.items
                .filterIsInstance<PlaylistItem>()
                .take(6)
                .shuffled()
                .take(3)
            coroutineScope {
                chosenPlaylists.map { pl ->
                    async {
                        val pid = pl.id.removePrefix("VL")
                        YouTube.next(WatchEndpoint(playlistId = pid)).getOrNull()?.items.orEmpty()
                    }
                }.awaitAll().flatten().distinctBy { it.id }.shuffled().take(50)
            }
        }.getOrDefault(emptyList())
    }
    if (items.isNotEmpty()) {
        withContext(Dispatchers.Main) {
            playerConnection.playQueue(
                ListQueue(
                    title = mood.title,
                    items = items.map { it.toMediaMetadata().toMediaItem() },
                ),
            )
        }
    }
}

/**
 * Horizontal "Find Your Mood" shelf on Home showing the 7 core moods with still Canvas emblems
 * (keeping Home scrolling buttery smooth at 60/120fps) and a "Show all" action for all 28 moods.
 */
@Composable
fun FindYourMoodShelf(
    onMoodClick: (PikaMood) -> Unit,
    onShowAll: () -> Unit,
    sideInset: androidx.compose.ui.unit.Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val rowState = rememberLazyListState()
    val coreMoods = remember { PikaMood.entries.filter { it.isCoreMood } }
    Column(modifier = modifier.fillMaxWidth()) {
        NavigationTitle(
            title = "Find Your Mood",
            onClick = onShowAll,
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(
            state = rowState,
            modifier = Modifier.fillMaxWidth().bleedStart(sideInset),
            contentPadding = PaddingValues(horizontal = 16.dp).plusStart(sideInset),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(coreMoods, key = { it.name }) { mood ->
                MoodTile(
                    mood = mood,
                    onClick = { onMoodClick(mood) },
                    modifier = Modifier.width(136.dp),
                )
            }
        }
    }
}

/**
 * Full-screen grid displaying all 28 moods and activities, matching BitChord's Show all view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodsGridScreen(
    navController: NavController,
) {
    val playerConnection = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val layoutDir = LocalLayoutDirection.current
    val insets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Find Your Mood", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back),
                        contentDescription = null,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            state = gridState,
            contentPadding = PaddingValues(
                start = 16.dp + insets.calculateStartPadding(layoutDir),
                end = 16.dp + insets.calculateEndPadding(layoutDir),
                top = 8.dp,
                bottom = 24.dp + insets.calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            gridItems(PikaMood.entries, key = { it.name }) { mood ->
                MoodTile(
                    mood = mood,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val conn = playerConnection ?: return@MoodTile
                        scope.launch { playMoodStation(mood, conn) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MoodTile(
    mood: PikaMood,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier.clickable {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .border(
                    width = 0.7.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f)),
                    ),
                    shape = shape,
                ),
        ) {
            MoodArtCanvas(mood = mood, modifier = Modifier.fillMaxSize())
            // Pika Music mark in the top-right corner (never BitChord's logo)
            Icon(
                painter = painterResource(R.drawable.nexamusic_logo_mark),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(14.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = mood.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Plays a YouTube Music mood station directly from Home's Find Your Mood shelf. */
fun launchMoodStation(
    scope: kotlinx.coroutines.CoroutineScope,
    playerConnection: PlayerConnection?,
    mood: PikaMood,
) {
    val conn = playerConnection ?: return
    scope.launch { playMoodStation(mood, conn) }
}

private class MoodFrame(val left: Float, val top: Float, val side: Float) {
    fun x(f: Float) = left + side * f
    fun y(f: Float) = top + side * f
    fun at(x: Float, y: Float) = Offset(x(x), y(y))
    val center get() = Offset(x(0.5f), y(0.5f))
}

@Composable
private fun MoodArtCanvas(mood: PikaMood, modifier: Modifier) {
    val path = remember { Path() }
    val segment = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(modifier) {
        drawRect(mood.background)
        // Soft radial highlight for depth matching liquid glass aesthetic
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.2f),
                radius = size.width * 0.8f,
            ),
            radius = size.width * 0.8f,
            center = Offset(size.width * 0.25f, size.height * 0.2f),
        )
        val side = minOf(size.width, size.height) * 0.68f
        val f = MoodFrame(
            left = (size.width - side) / 2f,
            top = (size.height - side) / 2f,
            side = side,
        )
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawMoodEmblem(mood, f, mood.stroke, stroke, path, segment, measure)
    }
}

private fun DrawScope.drawMoodEmblem(
    mood: PikaMood,
    f: MoodFrame,
    color: Color,
    stroke: Stroke,
    path: Path,
    segment: Path,
    measure: PathMeasure,
) {
    val side = f.side
    when (mood) {
        PikaMood.ENERGY -> {
            val pts = listOf(
                0.486f to 0.123f, 0.886f to 0.123f, 0.532f to 0.509f, 0.877f to 0.509f,
                0.114f to 0.895f, 0.409f to 0.614f, 0.105f to 0.614f,
            )
            path.reset()
            pts.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(f.x(x), f.y(y)) else path.lineTo(f.x(x), f.y(y)) }
            path.close()
            drawPath(path, color, style = stroke)
        }
        PikaMood.RELAX -> {
            listOf(Triple(0.17f, 0.44f, 0.18f), Triple(0.38f, 0.68f, 0.28f), Triple(0.66f, 0.84f, 0.36f)).forEach { (cy, w, h) ->
                val c = Offset(f.x(0.5f), f.y(cy))
                drawOval(color, Offset(c.x - side * w / 2f, c.y - side * h / 2f), Size(side * w, side * h), style = stroke)
            }
        }
        PikaMood.FEELING_BLUE -> {
            path.reset()
            val turns = 5.5f
            for (k in 0..240) {
                val t = k / 240f
                val angle = PI.toFloat() + t * turns * 2f * PI.toFloat()
                val rx = 0.38f * (1f - 0.72f * t)
                val ry = 0.075f * (1f - 0.55f * t)
                val x = f.x(0.5f + rx * cos(angle))
                val y = f.y(0.10f + 0.78f * t + ry * sin(angle))
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = stroke)
        }
        PikaMood.FEEL_GOOD -> {
            path.reset()
            path.moveTo(f.x(0.5f), f.y(0.06f))
            path.quadraticTo(f.x(0.56f), f.y(0.44f), f.x(0.94f), f.y(0.5f))
            path.quadraticTo(f.x(0.56f), f.y(0.56f), f.x(0.5f), f.y(0.94f))
            path.quadraticTo(f.x(0.44f), f.y(0.56f), f.x(0.06f), f.y(0.5f))
            path.quadraticTo(f.x(0.44f), f.y(0.44f), f.x(0.5f), f.y(0.06f))
            path.close()
            drawPath(path, color, style = stroke)
        }
        PikaMood.FOCUS -> {
            for (i in 1..4) {
                val share = i / 4f
                drawCircle(color, radius = side * 0.48f * share, center = f.center, style = stroke)
            }
        }
        PikaMood.HEARTBREAK -> {
            drawHeart(path, f)
            drawPath(
                path,
                color,
                style = Stroke(
                    width = stroke.width,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(side * 0.075f, side * 0.055f), 0f),
                ),
            )
        }
        PikaMood.LOVE -> {
            drawHeart(path, f)
            drawPath(path, color, style = stroke)
        }
        PikaMood.AFTER_HOURS -> {
            val disc = Path().apply { addOval(Rect(f.at(0.42f, 0.52f), side * 0.34f)) }
            val bite = Path().apply { addOval(Rect(f.at(0.59f, 0.418f), side * 0.30f)) }
            path.reset()
            path.op(disc, bite, PathOperation.Difference)
            drawPath(path, color, style = stroke)
            listOf(Triple(0.80f, 0.22f, 0.07f), Triple(0.86f, 0.58f, 0.05f), Triple(0.68f, 0.82f, 0.04f)).forEach { (x, y, r) ->
                drawSparkle(path, f.at(x, y), side * r)
                drawPath(path, color, style = stroke)
            }
        }
        PikaMood.ALONE_TIME -> {
            val c = f.at(0.5f, 0.55f)
            for (i in 1..4) {
                val rx = side * 0.48f * (i / 4f)
                drawOval(color, Offset(c.x - rx, c.y - rx * 0.42f), Size(rx * 2f, rx * 0.84f), style = stroke)
            }
        }
        PikaMood.CHILL -> {
            clipRect(f.left, f.top, f.x(1f), f.y(1f)) {
                listOf(0.32f, 0.5f, 0.68f).forEachIndexed { row, y ->
                    path.reset()
                    for (k in 0..64) {
                        val u = k / 64f
                        val py = y + 0.05f * sin(2f * PI.toFloat() * (u / 0.33f - row * 0.15f))
                        if (k == 0) path.moveTo(f.x(u), f.y(py)) else path.lineTo(f.x(u), f.y(py))
                    }
                    drawPath(path, color, style = stroke)
                }
            }
        }
        PikaMood.COMMUTING -> {
            drawLine(color, f.at(0.06f, 0.95f), f.at(0.44f, 0.14f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.94f, 0.95f), f.at(0.56f, 0.14f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.15f, 0.14f), f.at(0.85f, 0.14f), stroke.width, StrokeCap.Round)
            for (k in 0 until 4) {
                val u = (k + 0.3f) / 4f
                val y0 = 0.2f + 0.7f * u * u
                drawLine(color, f.at(0.5f, y0), f.at(0.5f, (y0 + 0.09f * u).coerceAtMost(0.94f)), stroke.width, StrokeCap.Round)
            }
        }
        PikaMood.EATING_COOKING -> {
            path.reset()
            path.arcTo(Rect(f.x(0.12f), f.y(0.25f), f.x(0.88f), f.y(0.95f)), 0f, 180f, true)
            drawPath(path, color, style = stroke)
            drawLine(color, f.at(0.05f, 0.6f), f.at(0.95f, 0.6f), stroke.width, StrokeCap.Round)
            listOf(0.36f, 0.5f, 0.64f).forEach { x ->
                drawLine(color, f.at(x, 0.48f), f.at(x, 0.24f), stroke.width, StrokeCap.Round)
            }
        }
        PikaMood.EVENING -> {
            val horizon = 0.62f
            clipRect(f.left - side, f.top - side, f.x(2f), f.y(horizon)) {
                drawCircle(color, radius = side * 0.26f, center = f.at(0.5f, horizon - 0.02f), style = stroke)
            }
            drawLine(color, f.at(0.04f, horizon), f.at(0.96f, horizon), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.2f, horizon + 0.11f), f.at(0.8f, horizon + 0.11f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.36f, horizon + 0.22f), f.at(0.64f, horizon + 0.22f), stroke.width, StrokeCap.Round)
        }
        PikaMood.FITNESS -> {
            path.reset()
            listOf(0f to 0.55f, 0.28f to 0.55f, 0.36f to 0.42f, 0.44f to 0.76f, 0.52f to 0.18f, 0.6f to 0.84f, 0.67f to 0.55f, 1f to 0.55f)
                .forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(f.x(x), f.y(y)) else path.lineTo(f.x(x), f.y(y)) }
            drawPath(path, color.copy(alpha = 0.35f), style = stroke)
            measure.setPath(path, false)
            segment.reset()
            measure.getSegment(measure.length * 0.18f, measure.length * 0.78f, segment, true)
            drawPath(segment, color, style = stroke)
        }
        PikaMood.GAMING -> {
            listOf(0.88f, 0.60f, 0.32f).forEachIndexed { i, s ->
                rotate(if (i % 2 == 0) 0f else 22f, f.center) {
                    drawRect(color, f.at(0.5f - s / 2f, 0.5f - s / 2f), Size(side * s, side * s), style = stroke)
                }
            }
        }
        PikaMood.HOME -> {
            path.reset()
            listOf(0.5f to 0.1f, 0.94f to 0.5f, 0.82f to 0.5f, 0.82f to 0.92f, 0.18f to 0.92f, 0.18f to 0.5f, 0.06f to 0.5f)
                .forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(f.x(x), f.y(y)) else path.lineTo(f.x(x), f.y(y)) }
            path.close()
            drawPath(path, color, style = stroke)
            drawRect(color, f.at(0.41f, 0.66f), Size(side * 0.18f, side * 0.26f), style = stroke)
            drawRect(color.copy(alpha = 0.35f), f.at(0.27f, 0.56f), Size(side * 0.1f, side * 0.1f))
            drawRect(color, f.at(0.27f, 0.56f), Size(side * 0.1f, side * 0.1f), style = stroke)
        }
        PikaMood.MORNING -> {
            val h = 0.72f
            val sun = f.at(0.5f, h - 0.06f)
            clipRect(f.left - side, f.top - side, f.x(2f), f.y(h)) {
                drawCircle(color, side * 0.2f, sun, style = stroke)
                for (k in 0 until 9) {
                    val a = PI.toFloat() + (k + 0.5f) * PI.toFloat() / 9f
                    drawLine(
                        color,
                        Offset(sun.x + side * 0.28f * cos(a), sun.y + side * 0.28f * sin(a)),
                        Offset(sun.x + side * 0.38f * cos(a), sun.y + side * 0.38f * sin(a)),
                        stroke.width,
                        StrokeCap.Round,
                    )
                }
            }
            drawLine(color, f.at(0.04f, h), f.at(0.96f, h), stroke.width, StrokeCap.Round)
        }
        PikaMood.MOTIVATION -> {
            listOf(0.28f, 0.50f, 0.72f).forEach { y ->
                path.reset()
                path.moveTo(f.x(0.22f), f.y(y + 0.17f))
                path.lineTo(f.x(0.5f), f.y(y))
                path.lineTo(f.x(0.78f), f.y(y + 0.17f))
                drawPath(path, color, style = stroke)
            }
        }
        PikaMood.OUTDOORS -> {
            path.reset()
            listOf(0.02f to 0.86f, 0.36f to 0.36f, 0.55f to 0.62f, 0.7f to 0.44f, 0.98f to 0.86f)
                .forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(f.x(x), f.y(y)) else path.lineTo(f.x(x), f.y(y)) }
            drawPath(path, color, style = stroke)
            drawLine(color, f.at(0.02f, 0.86f), f.at(0.98f, 0.86f), stroke.width, StrokeCap.Round)
            drawCircle(color, side * 0.09f, f.at(0.78f, 0.2f), style = stroke)
        }
        PikaMood.PARTY -> {
            listOf(
                Triple(0.24f, 0.24f, 0.14f), Triple(0.72f, 0.18f, 0.11f), Triple(0.52f, 0.5f, 0.17f),
                Triple(0.2f, 0.72f, 0.1f), Triple(0.8f, 0.66f, 0.13f),
            ).forEach { (x, y, r) ->
                drawFivePointStar(path, f.at(x, y), side * r)
                drawPath(path, color, style = stroke)
            }
        }
        PikaMood.SLEEP -> {
            path.reset()
            path.arcTo(Rect(f.x(0.12f), f.y(0.2f), f.x(0.88f), f.y(0.66f)), 10f, 160f, true)
            drawPath(path, color, style = stroke)
            for (k in 0 until 5) {
                val a = (30f + k * 30f) * PI.toFloat() / 180f
                val base = Offset(f.x(0.5f + 0.38f * cos(a)), f.y(0.43f + 0.23f * sin(a)))
                drawLine(color, base, Offset(base.x + side * 0.08f * cos(a), base.y + side * 0.1f * sin(a)), stroke.width, StrokeCap.Round)
            }
        }
        PikaMood.SOCIAL -> {
            drawCircle(color, side * 0.27f, f.at(0.36f, 0.5f), style = stroke)
            drawCircle(color, side * 0.27f, f.at(0.64f, 0.5f), style = stroke)
        }
        PikaMood.SPORTS -> {
            val r = side * 0.44f
            drawCircle(color, r, f.center, style = stroke)
            path.reset()
            path.addOval(Rect(f.center, r))
            clipPath(path) {
                drawCircle(color, r * 0.95f, Offset(f.center.x - r * 1.25f, f.center.y), style = stroke)
                drawCircle(color, r * 0.95f, Offset(f.center.x + r * 1.25f, f.center.y), style = stroke)
            }
        }
        PikaMood.SUMMERTIME -> {
            drawCircle(color, side * 0.22f, f.center, style = stroke)
            for (k in 0 until 12) {
                val a = k * 2f * PI.toFloat() / 12f
                drawLine(
                    color,
                    Offset(f.center.x + side * 0.31f * cos(a), f.center.y + side * 0.31f * sin(a)),
                    Offset(f.center.x + side * 0.46f * cos(a), f.center.y + side * 0.46f * sin(a)),
                    stroke.width,
                    StrokeCap.Round,
                )
            }
        }
        PikaMood.HOLIDAY -> {
            for (k in 0 until 6) {
                val a = k * 2f * PI.toFloat() / 6f
                val tip = Offset(f.center.x + side * 0.46f * cos(a), f.center.y + side * 0.46f * sin(a))
                drawLine(color, f.center, tip, stroke.width, StrokeCap.Round)
                listOf(0.22f, 0.34f).forEach { d ->
                    val b = Offset(f.center.x + side * d * cos(a), f.center.y + side * d * sin(a))
                    listOf(-0.785f, 0.785f).forEach { t ->
                        val sa = a + t
                        drawLine(color, b, Offset(b.x + side * 0.1f * cos(sa), b.y + side * 0.1f * sin(sa)), stroke.width, StrokeCap.Round)
                    }
                }
            }
        }
        PikaMood.WEEKEND -> {
            drawCircle(color, side * 0.46f, f.center, style = stroke)
            drawCircle(color, side * 0.16f, f.center, style = stroke)
            drawCircle(color, side * 0.025f, f.center)
            listOf(0.36f, 0.27f).forEach { r ->
                val box = Rect(f.center, side * r)
                drawArc(color, 200f, 70f, false, box.topLeft, box.size, style = stroke)
                drawArc(color, 20f, 70f, false, box.topLeft, box.size, style = stroke)
            }
        }
        PikaMood.WELLBEING -> {
            val base = f.at(0.5f, 0.84f)
            listOf(-62f, -31f, 0f, 31f, 62f).forEach { angle ->
                rotate(angle, base) {
                    path.reset()
                    path.moveTo(base.x, base.y)
                    path.quadraticTo(f.x(0.66f), f.y(0.52f), f.x(0.5f), f.y(0.14f))
                    path.quadraticTo(f.x(0.34f), f.y(0.52f), base.x, base.y)
                    drawPath(path, color, style = stroke)
                }
            }
        }
        PikaMood.WORK -> {
            drawRoundRect(
                color,
                f.at(0.16f, 0.18f),
                Size(side * 0.68f, side * 0.48f),
                CornerRadius(side * 0.03f),
                style = stroke,
            )
            drawLine(color, f.at(0.04f, 0.78f), f.at(0.96f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.16f, 0.66f), f.at(0.04f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.84f, 0.66f), f.at(0.96f, 0.78f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.28f, 0.36f), f.at(0.64f, 0.36f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.28f, 0.48f), f.at(0.54f, 0.48f), stroke.width, StrokeCap.Round)
            drawLine(color, f.at(0.58f, 0.43f), f.at(0.58f, 0.53f), stroke.width, StrokeCap.Round)
        }
    }
}

private fun drawHeart(path: Path, f: MoodFrame) {
    val r = 0.24f
    path.reset()
    path.moveTo(f.x(0.5f), f.y(0.92f))
    path.lineTo(f.x(0.28f - r * 0.707f), f.y(0.30f + r * 0.707f))
    path.arcTo(Rect(f.x(0.28f - r), f.y(0.30f - r), f.x(0.28f + r), f.y(0.30f + r)), 135f, 195f, false)
    path.arcTo(Rect(f.x(0.72f - r), f.y(0.30f - r), f.x(0.72f + r), f.y(0.30f + r)), 210f, 195f, false)
    path.close()
}

private fun drawSparkle(path: Path, center: Offset, r: Float) {
    path.reset()
    path.moveTo(center.x, center.y - r)
    path.quadraticTo(center.x + r * 0.12f, center.y - r * 0.12f, center.x + r, center.y)
    path.quadraticTo(center.x + r * 0.12f, center.y + r * 0.12f, center.x, center.y + r)
    path.quadraticTo(center.x - r * 0.12f, center.y + r * 0.12f, center.x - r, center.y)
    path.quadraticTo(center.x - r * 0.12f, center.y - r * 0.12f, center.x, center.y - r)
    path.close()
}

private fun drawFivePointStar(path: Path, center: Offset, r: Float) {
    path.reset()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.45f
        val angle = i * PI.toFloat() / 5f - PI.toFloat() / 2f
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}
