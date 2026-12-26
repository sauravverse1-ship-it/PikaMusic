/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | Lyrics presentation adapted from TeamBitChord/BitChord (GPL-3.0)
 */

package com.nexamusic.music.ui.component

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.nexamusic.music.lyrics.LyricsEntry
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import com.nexamusic.music.ui.theme.VazirmatnFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

// ── BitChord exact motion, typography & falloff constants ──────────────────────────────────────
private val BC_LYRIC_EASING = CubicBezierEasing(0.41f, 0f, 0.12f, 0.99f)
private const val BC_SETTLE_MS = 400
private const val BC_UNSUNG_ALPHA = 0.45f
private const val BC_GLOW_ALPHA = 0.62f
private val BC_GLOW_RADIUS = 6.dp
private val BC_GLOW_ROOM = 10.dp
private val BC_WIPE_FEATHER = 30.dp
private val BC_WORD_RISE = 2.dp
private val BC_DUET_LANE = 44.dp
private val BC_BACKING_FONT_SIZE = 23.sp
private val BC_BACKING_LINE_HEIGHT = 29.sp
private const val BC_BACKING_ALPHA = 0.72f
private val BC_SUB_FONT_SIZE = 20.sp
private val BC_SUB_LINE_HEIGHT = 25.sp
private const val BC_SUB_ALPHA = 0.85f
private val BC_SUB_TUCK = 6.dp

private val BC_LINE_FALLOFF_ALPHA_PHONE = floatArrayOf(1f, 0.74f, 0.6f, 0.48f, 0.4f, 0.34f)
private val BC_LINE_FALLOFF_BLUR = arrayOf(0.dp, 1.dp, 1.dp, 1.7.dp, 2.4.dp)
private const val BC_BROWSING_ALPHA = 0.8f
private const val BC_INACTIVE_SCALE = 0.98f
private const val BC_PRESSED_SCALE = 0.96f

private const val BC_GAP_DOTS = 3
private val BC_GAP_DOT_SIZE = 13.dp
private val BC_GAP_DOT_GAP = 5.dp
private const val BC_GAP_DOT_REST = 0.25f
private const val BC_GAP_REST_SCALE = 0.76f
private val BC_GAP_ROW_HEIGHT = 40.dp
private val BC_GAP_ROW_SPACING = 16.dp

private const val BC_SCROLL_LEAD_MIN_MS = 350L
private const val BC_SCROLL_LEAD_MAX_MS = 500L
private const val BC_STAGGER_STEPS = 3
private const val BC_STAGGER_FRACTION = 0.06f

private const val BC_PHASE_BEFORE = 0
private const val BC_PHASE_MOVING = 1
private const val BC_PHASE_AFTER = 2
private const val BC_GAP_RUNNING = -1f

private class BcScrollRun(val id: Int, val delta: Float, val durationMs: Int) {
    val spanMs: Float get() = durationMs * (1f + BC_STAGGER_FRACTION * BC_STAGGER_STEPS)
}

private fun bcIsRtl(text: String): Boolean {
    var rtl = 0
    var ltr = 0
    for (ch in text) {
        val code = ch.code
        if (code in 0xFB1D..0xFB4F) return true
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtl++
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltr++
        }
    }
    return rtl > ltr
}

private fun bcUsesArabicScript(text: String): Boolean = text.any { ch ->
    val code = ch.code
    code in 0x0600..0x06FF || code in 0x0750..0x077F ||
        code in 0x08A0..0x08FF || code in 0xFB50..0xFDFF ||
        code in 0xFE70..0xFEFF
}

private fun bcScrollLead(lines: List<LyricsEntry>, positionMs: Long): Long {
    val current = lines.indexOfLast { it.time <= positionMs }
    if (current < 0) return BC_SCROLL_LEAD_MIN_MS
    val next = lines.getOrNull(current + 1) ?: return BC_SCROLL_LEAD_MIN_MS
    val curEnd = lines[current].words?.lastOrNull()?.endTime?.let { (it * 1000.0).toLong() }
        ?: (lines[current].time + 2_200L)
    return (next.time - curEnd).coerceIn(BC_SCROLL_LEAD_MIN_MS, BC_SCROLL_LEAD_MAX_MS)
}

private fun bcSmootherstep(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * c * (c * (c * 6f - 15f) + 10f)
}

private fun Modifier.bcLyricsEdgeMask(topFade: Dp = 120.dp, bottomFade: Dp = 80.dp): Modifier =
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithCache {
            val topPx = topFade.toPx().coerceAtMost(size.height * 0.35f)
            val bottomPx = bottomFade.toPx().coerceAtMost(size.height * 0.30f)
            val steps = 8
            val stops = ArrayList<Pair<Float, Color>>(steps * 2 + 2)
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                stops.add((topPx * frac / size.height.coerceAtLeast(1f)) to Color.Black.copy(alpha = bcSmootherstep(frac)))
            }
            for (i in 0..steps) {
                val frac = i / steps.toFloat()
                val yFrac = 1f - (bottomPx * (1f - frac) / size.height.coerceAtLeast(1f))
                stops.add(yFrac to Color.Black.copy(alpha = bcSmootherstep(1f - frac)))
            }
            val maskBrush = Brush.verticalGradient(*stops.toTypedArray())
            onDrawWithContent {
                drawContent()
                drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
            }
        }

/**
 * Pixel-faithful BitChord lyrics presentation powered by SF Pro Display (and Vazirmatn for
 * Arabic/Persian/Urdu RTL), draw-phase frame clock (zero recompositions per frame), feathered
 * word-by-word sweep, soft bloom glow, staggered handover curve, and smootherstep edge fades.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BitChordLyricsPanel(
    lines: List<LyricsEntry>,
    positionMs: () -> Long,
    isPlaying: Boolean,
    isSynced: Boolean,
    autoScrollEnabled: Boolean,
    useBlur: Boolean,
    glow: Boolean,
    showTranslation: Boolean,
    showRomanized: Boolean,
    textColor: Color = Color.White,
    onSeek: (Long) -> Unit,
    onLineLongPress: ((Int) -> Unit)? = null,
    selectedIndices: Set<Int> = emptySet(),
    isSelectionModeActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) return

    val lifecycleOwner = LocalLifecycleOwner.current
    val clock = remember { mutableLongStateOf(positionMs()) }
    LaunchedEffect(lifecycleOwner, isPlaying, isSynced) {
        if (!isSynced) return@LaunchedEffect
        clock.longValue = positionMs()
        if (!isPlaying) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            clock.longValue = positionMs()
            while (true) {
                withFrameNanos {
                    clock.longValue = positionMs()
                }
            }
        }
    }

    val listState = rememberLazyListState()
    var browsing by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isDragging = true
                    browsing = true
                }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    isDragging = false
                }
            }
        }
    }
    LaunchedEffect(browsing, isDragging) {
        if (browsing && !isDragging) {
            delay(3_200L)
            browsing = false
        }
    }

    val duet = remember(lines) {
        val agents = lines.mapNotNull { it.agent?.takeIf(String::isNotBlank) }.toSet()
        agents.size >= 2
    }
    val secondaryAgent = remember(lines) {
        val ordered = lines.mapNotNull { it.agent?.takeIf(String::isNotBlank) }.distinct()
        ordered.getOrNull(1)
    }

    val focusLine by remember(lines, isSynced) {
        derivedStateOf(structuralEqualityPolicy()) {
            if (!isSynced) -1 else lines.indexOfLast { it.time <= clock.longValue }.coerceAtLeast(0)
        }
    }

    var run by remember(lines) { mutableStateOf(BcScrollRun(0, 0f, BC_SETTLE_MS)) }
    val since = remember(lines) { mutableFloatStateOf(0f) }
    LaunchedEffect(run.id) {
        if (run.id == 0) return@LaunchedEffect
        animate(
            initialValue = 0f,
            targetValue = run.spanMs,
            animationSpec = tween(run.spanMs.toInt().coerceAtLeast(16), easing = LinearEasing),
        ) { value, _ -> since.floatValue = value }
    }

    var placed by remember(lines) { mutableStateOf(false) }
    LaunchedEffect(focusLine, browsing, autoScrollEnabled, isSynced) {
        if (!isSynced || !autoScrollEnabled || browsing || focusLine !in lines.indices) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo }.first { it.viewportSize.height > 0 }
        val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == focusLine }
        val targetOffset = { itemSize: Int ->
            val info = listState.layoutInfo
            (info.viewportStartOffset + info.viewportEndOffset) / 3 - itemSize / 2
        }
        when {
            !placed -> {
                listState.scrollToItem(focusLine, scrollOffset = -targetOffset(0).coerceAtLeast(0))
                placed = true
            }
            visible != null -> {
                val span = bcScrollLead(lines, clock.longValue).toInt()
                val distance = (visible.offset - targetOffset(visible.size)).toFloat()
                if (abs(distance) > 2f) {
                    run = BcScrollRun(run.id + 1, distance, span)
                    listState.animateScrollBy(
                        value = distance,
                        animationSpec = tween(durationMillis = span, easing = BC_LYRIC_EASING),
                    )
                }
            }
            else -> {
                listState.animateScrollToItem(focusLine, scrollOffset = -targetOffset(0).coerceAtLeast(0))
            }
        }
    }

    // Dynamic API guard so Android 10 (API 29) tablets stay silky smooth without RenderEffect blur.
    val canBlurLines = useBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = 24.dp - BC_GLOW_ROOM,
            end = 24.dp - BC_GLOW_ROOM,
            top = 72.dp,
            bottom = 180.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp - BC_GLOW_ROOM),
        modifier = modifier
            .fillMaxSize()
            .bcLyricsEdgeMask(topFade = 120.dp, bottomFade = 80.dp),
    ) {
        itemsIndexed(
            items = lines,
            key = { index, entry -> "$index-${entry.time}" },
        ) { index, entry ->
            val isGap = entry.text.isBlank() && isSynced
            val offset = if (focusLine < 0) 0 else index - focusLine
            val distance = abs(offset)
            val isActive = isSynced && index == focusLine
            val step = distance.coerceAtMost(BC_LINE_FALLOFF_ALPHA_PHONE.lastIndex)

            val blurDp by animateDpAsState(
                targetValue = when {
                    !isSynced || !canBlurLines || browsing || isActive -> 0.dp
                    else -> BC_LINE_FALLOFF_BLUR[step.coerceAtMost(BC_LINE_FALLOFF_BLUR.lastIndex)]
                },
                animationSpec = tween(BC_SETTLE_MS, easing = BC_LYRIC_EASING),
                label = "bcBlur",
            )
            val lineAlpha by animateFloatAsState(
                targetValue = when {
                    !isSynced -> 0.95f
                    isActive -> 1f
                    browsing -> BC_BROWSING_ALPHA
                    else -> BC_LINE_FALLOFF_ALPHA_PHONE[step]
                },
                animationSpec = tween(BC_SETTLE_MS, easing = BC_LYRIC_EASING),
                label = "bcAlpha",
            )

            if (isGap) {
                val until = lines.getOrNull(index + 1)?.time ?: (entry.time + 3_500L)
                val gapFill = remember(entry, until) {
                    derivedStateOf(structuralEqualityPolicy()) {
                        val now = clock.longValue
                        when {
                            now <= entry.time -> 0f
                            now >= until -> 1f
                            else -> BC_GAP_RUNNING
                        }
                    }
                }
                val swell by animateFloatAsState(
                    targetValue = if (isActive) 1f else 0f,
                    animationSpec = tween(durationMillis = if (isActive) 400 else 350, easing = BC_LYRIC_EASING),
                    label = "bcGapSwell",
                )
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .height((BC_GAP_ROW_HEIGHT + BC_GAP_ROW_SPACING) * swell)
                        .clipToBounds(),
                ) {
                    Box(
                        modifier = Modifier
                            .then(if (blurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurDp, BlurredEdgeTreatment.Unbounded) else Modifier)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = isSynced && !isSelectionModeActive) { onSeek(entry.time) }
                            .padding(BC_GLOW_ROOM)
                            .size(width = BC_GAP_DOT_SIZE * BC_GAP_DOTS + BC_GAP_DOT_GAP * (BC_GAP_DOTS - 1), height = BC_GAP_DOT_SIZE)
                            .graphicsLayer {
                                val grow = BC_GAP_REST_SCALE + (1f - BC_GAP_REST_SCALE) * swell
                                scaleX = grow
                                scaleY = grow
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                alpha = lineAlpha * swell
                            }
                            .drawBehind {
                                val span = (until - entry.time).coerceAtLeast(1L)
                                val through = gapFill.value.takeUnless { it == BC_GAP_RUNNING }
                                    ?: ((clock.longValue - entry.time).toFloat() / span).coerceIn(0f, 1f)
                                val radius = BC_GAP_DOT_SIZE.toPx() / 2f
                                val stride = (BC_GAP_DOT_SIZE + BC_GAP_DOT_GAP).toPx()
                                repeat(BC_GAP_DOTS) { dot ->
                                    val lit = (through * BC_GAP_DOTS - dot).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = textColor.copy(alpha = BC_GAP_DOT_REST + (1f - BC_GAP_DOT_REST) * lit),
                                        radius = radius,
                                        center = Offset(radius + dot * stride, size.height / 2f),
                                    )
                                }
                            },
                    )
                }
            } else {
                val alignEnd = duet && entry.agent == secondaryAgent
                val isRtlLine = remember(entry.text) { bcIsRtl(entry.text) }
                val lineFontFamily: FontFamily = remember(entry.text) {
                    if (bcUsesArabicScript(entry.text)) VazirmatnFontFamily else SFProDisplayFontFamily
                }
                val isBacking = entry.isBackground
                val baseStyle = TextStyle(
                    fontFamily = lineFontFamily,
                    fontSize = when {
                        isBacking -> BC_BACKING_FONT_SIZE
                        isSynced -> 34.sp
                        else -> 30.sp
                    },
                    lineHeight = when {
                        isBacking -> BC_BACKING_LINE_HEIGHT
                        isSynced -> 41.sp
                        else -> 38.sp
                    },
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = when {
                        alignEnd -> TextAlign.End
                        isRtlLine -> TextAlign.Right
                        else -> TextAlign.Start
                    },
                    textDirection = if (isRtlLine) TextDirection.Rtl else TextDirection.Ltr,
                )

                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = when {
                        pressed -> BC_PRESSED_SCALE
                        isActive -> 1f
                        else -> BC_INACTIVE_SCALE
                    },
                    animationSpec = tween(
                        durationMillis = if (pressed) 120 else BC_SETTLE_MS,
                        easing = BC_LYRIC_EASING,
                    ),
                    label = "bcScale",
                )
                val glowAlpha by animateFloatAsState(
                    targetValue = if (isActive && glow) BC_GLOW_ALPHA else 0f,
                    animationSpec = tween(durationMillis = 420),
                    label = "bcGlow",
                )

                val behind = if (run.delta >= 0f) index - focusLine else focusLine - index
                val staggerDelay = behind.coerceIn(0, BC_STAGGER_STEPS) * BC_STAGGER_FRACTION * run.durationMs
                val endMs = remember(entry, lines, index) {
                    entry.words?.lastOrNull()?.endTime?.let { (it * 1000.0).toLong() }
                        ?: lines.getOrNull(index + 1)?.time
                        ?: (entry.time + 3_500L)
                }

                val isSelected = index in selectedIndices
                val romanized by entry.romanizedTextFlow.collectAsStateWithLifecycle()
                val translated by entry.translatedTextFlow.collectAsStateWithLifecycle()

                Column(
                    horizontalAlignment = if (alignEnd || isRtlLine) Alignment.End else Alignment.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (duet && alignEnd) BC_DUET_LANE else 0.dp,
                            end = if (duet && !alignEnd) BC_DUET_LANE else 0.dp,
                        )
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(if (alignEnd || isRtlLine) 1f else 0f, 0.5f)
                            alpha = if (isBacking) lineAlpha * BC_BACKING_ALPHA else lineAlpha
                            translationY = if (staggerDelay <= 0f) {
                                0f
                            } else {
                                val elapsed = since.floatValue
                                run.delta * (
                                    BC_LYRIC_EASING.transform((elapsed / run.durationMs).coerceIn(0f, 1f)) -
                                        BC_LYRIC_EASING.transform(((elapsed - staggerDelay) / run.durationMs).coerceIn(0f, 1f))
                                    )
                            }
                        }
                        .then(if (blurDp > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurDp, BlurredEdgeTreatment.Unbounded) else Modifier)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                isSelected -> textColor.copy(alpha = 0.16f)
                                isSelectionModeActive -> textColor.copy(alpha = 0.05f)
                                else -> Color.Transparent
                            },
                        )
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            enabled = isSynced || onLineLongPress != null,
                            onClick = {
                                if (isSelectionModeActive) {
                                    onLineLongPress?.invoke(index)
                                } else if (isSynced) {
                                    onSeek(entry.time)
                                }
                            },
                            onLongClick = { onLineLongPress?.invoke(index) },
                        ),
                ) {
                    BitChordSweptLine(
                        entry = entry,
                        endMs = endMs,
                        clock = clock,
                        style = baseStyle,
                        isSynced = isSynced,
                        isRtl = isRtlLine,
                        color = textColor,
                        glowAlpha = glowAlpha,
                    )

                    if (showRomanized && !romanized.isNullOrBlank()) {
                        Text(
                            text = romanized.orEmpty(),
                            style = TextStyle(
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = BC_SUB_FONT_SIZE,
                                lineHeight = BC_SUB_LINE_HEIGHT,
                                fontWeight = FontWeight.Bold,
                                textAlign = baseStyle.textAlign,
                            ),
                            color = textColor.copy(alpha = BC_SUB_ALPHA * 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = BC_GLOW_ROOM)
                                .padding(bottom = 2.dp),
                        )
                    }
                    if (showTranslation && !translated.isNullOrBlank()) {
                        Text(
                            text = translated.orEmpty(),
                            style = TextStyle(
                                fontFamily = if (bcUsesArabicScript(translated.orEmpty())) VazirmatnFontFamily else SFProDisplayFontFamily,
                                fontSize = BC_SUB_FONT_SIZE,
                                lineHeight = BC_SUB_LINE_HEIGHT,
                                fontWeight = FontWeight.Bold,
                                textAlign = baseStyle.textAlign,
                            ),
                            color = textColor.copy(alpha = BC_SUB_ALPHA),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = BC_GLOW_ROOM)
                                .padding(top = 0.dp, bottom = BC_SUB_TUCK * 0.5f),
                        )
                    }
                }
            }
        }
        item(key = "bc_footer_spacer") {
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}

@Composable
private fun BitChordSweptLine(
    entry: LyricsEntry,
    endMs: Long,
    clock: MutableLongState,
    style: TextStyle,
    isSynced: Boolean,
    isRtl: Boolean,
    color: Color,
    glowAlpha: Float,
) {
    var layout by remember(entry) { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    val featherPx = remember(density) { with(density) { BC_WIPE_FEATHER.toPx() } }
    val risePx = remember(density) { with(density) { BC_WORD_RISE.toPx() } }

    // Inactive lines settle cleanly to BEFORE/AFTER and never trigger redundant draw-phase sweeps.
    val phase = remember(entry, endMs, isSynced) {
        derivedStateOf(structuralEqualityPolicy()) {
            if (!isSynced) return@derivedStateOf BC_PHASE_AFTER
            val now = clock.longValue
            when {
                now < entry.time -> BC_PHASE_BEFORE
                now > endMs -> BC_PHASE_AFTER
                else -> BC_PHASE_MOVING
            }
        }
    }
    val paint = remember { Paint() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(BC_GLOW_ROOM),
    ) {
        // Optional soft Apple-style bloom halo behind actively sung lines (API 31+ safe).
        if (glowAlpha > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Text(
                text = entry.text,
                style = style,
                color = color.copy(alpha = glowAlpha),
                modifier = Modifier
                    .fillMaxWidth()
                    .blur(BC_GLOW_RADIUS, BlurredEdgeTreatment.Unbounded),
            )
        }

        // Base dim copy (45% unsung opacity, matching BitChord UNSUNG_ALPHA).
        Text(
            text = entry.text,
            style = style,
            color = color.copy(alpha = if (!isSynced) 0.95f else BC_UNSUNG_ALPHA),
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth(),
        )

        // Bright lit copy clipped & feathered horizontally across each wrapped visual line.
        Text(
            text = entry.text,
            style = style,
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    val measured = layout
                    if (measured == null) return@drawWithContent
                    val currentPhase = phase.value
                    if (currentPhase == BC_PHASE_BEFORE) return@drawWithContent
                    if (currentPhase == BC_PHASE_AFTER) {
                        drawContent()
                        return@drawWithContent
                    }
                    val now = clock.longValue
                    val words = entry.words
                    val totalLineProgress = if (!words.isNullOrEmpty()) {
                        computeWordProgressFraction(words, entry.time, endMs, now)
                    } else {
                        ((now - entry.time).toFloat() / (endMs - entry.time).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    }

                    val lineCount = measured.lineCount
                    if (lineCount <= 0) return@drawWithContent
                    val progressByLine = totalLineProgress * lineCount
                    val canvas = drawContext.canvas

                    // Draw each visual line with its own feathered wipe edge + subtle word lift.
                    for (lineIdx in 0 until lineCount) {
                        val lineProg = (progressByLine - lineIdx).coerceIn(0f, 1f)
                        if (lineProg <= 0f) continue
                        val top = measured.getLineTop(lineIdx)
                        val bottom = measured.getLineBottom(lineIdx)
                        val leftEdge = measured.getLineLeft(lineIdx)
                        val rightEdge = measured.getLineRight(lineIdx)
                        val lineW = (rightEdge - leftEdge).coerceAtLeast(1f)
                        val riseY = if (lineProg in 0.01f..0.99f) -risePx * (1f - abs(lineProg - 0.5f) * 2f) else 0f

                        if (lineProg >= 1f) {
                            clipRect(left = -featherPx, top = top - risePx, right = size.width + featherPx, bottom = bottom + risePx) {
                                translate(top = riseY) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        } else {
                            val wipeWidth = lineW * lineProg
                            val clipLeft = if (isRtl) rightEdge - wipeWidth - featherPx else leftEdge - 2f
                            val clipRight = if (isRtl) rightEdge + 2f else leftEdge + wipeWidth + featherPx
                            val fadeStart = if (isRtl) clipLeft + featherPx else clipRight - featherPx
                            val bounds = Rect(clipLeft, top - risePx - 2f, clipRight, bottom + risePx + 2f)
                            canvas.withSaveLayer(bounds, paint) {
                                clipRect(left = clipLeft, top = top - risePx, right = clipRight, bottom = bottom + risePx) {
                                    translate(top = riseY) {
                                        this@drawWithContent.drawContent()
                                    }
                                }
                                val brush = if (isRtl) {
                                    Brush.horizontalGradient(
                                        0f to Color.Transparent,
                                        1f to Color.Black,
                                        startX = clipLeft,
                                        endX = fadeStart,
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        0f to Color.Black,
                                        1f to Color.Transparent,
                                        startX = fadeStart,
                                        endX = clipRight,
                                    )
                                }
                                drawRect(
                                    brush = brush,
                                    topLeft = Offset(bounds.left, bounds.top),
                                    size = androidx.compose.ui.geometry.Size(bounds.width, bounds.height),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                    }
                },
        )
    }
}

private fun computeWordProgressFraction(
    words: List<com.nexamusic.music.lyrics.WordTimestamp>,
    lineStartMs: Long,
    lineEndMs: Long,
    nowMs: Long,
): Float {
    val firstStart = (words.first().startTime * 1000.0).toLong().coerceAtLeast(lineStartMs)
    val lastEnd = (words.last().endTime * 1000.0).toLong().coerceAtLeast(lineEndMs.coerceAtLeast(firstStart + 1L))
    if (nowMs <= firstStart) return 0f
    if (nowMs >= lastEnd) return 1f
    val n = words.size
    for (i in 0 until n) {
        val wStart = (words[i].startTime * 1000.0).toLong()
        val wEnd = (words[i].endTime * 1000.0).toLong().coerceAtLeast(wStart + 1L)
        if (nowMs < wStart) return i.toFloat() / n
        if (nowMs <= wEnd) {
            val within = (nowMs - wStart).toFloat() / (wEnd - wStart).toFloat()
            return (i + within) / n
        }
    }
    return 1f
}
