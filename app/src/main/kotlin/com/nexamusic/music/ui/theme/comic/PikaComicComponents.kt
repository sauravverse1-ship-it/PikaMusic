package com.nexamusic.music.ui.theme.comic

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Ultra-fast comic halftone dot pattern cached via [drawWithCache] + tiled [ImageShader].
 * Renders in a single GPU draw call for locked 60/120fps scrolling with zero lag.
 */
fun Modifier.comicHalftoneBackground(
    dotColor: Color = PikaComicTokens.InkBlack.copy(alpha = 0.08f),
    spacingDp: Dp = 8.dp,
    dotRadiusDp: Dp = 1.4.dp,
    gradientDensity: Boolean = false,
): Modifier = drawWithCache {
    val spacing = spacingDp.toPx().coerceAtLeast(6f)
    val baseRadius = dotRadiusDp.toPx().coerceAtLeast(0.8f)

    if (!gradientDensity) {
        val tileW = spacing.roundToInt().coerceAtLeast(6)
        val tileH = (spacing * 2f).roundToInt().coerceAtLeast(12)
        val bitmap = Bitmap.createBitmap(tileW, tileH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = dotColor.toArgb()
            style = AndroidPaint.Style.FILL
        }
        canvas.drawCircle(tileW * 0.25f, tileH * 0.25f, baseRadius, paint)
        canvas.drawCircle(tileW * 0.75f, tileH * 0.75f, baseRadius, paint)
        val brush = ShaderBrush(ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
        onDrawBehind {
            drawRect(brush = brush)
        }
    } else {
        val step = spacing.coerceAtLeast(11f)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val dotPositions = ArrayList<Float>(rows * cols * 3)
        val invH = 1f / size.height.coerceAtLeast(1f)
        for (r in 0 until rows) {
            val y = r * step
            val rowShift = if (r % 2 == 0) 0f else step * 0.5f
            val densityFactor = (y * invH).coerceIn(0.22f, 1.15f)
            val radius = baseRadius * densityFactor
            for (c in 0 until cols) {
                dotPositions.add(c * step + rowShift)
                dotPositions.add(y)
                dotPositions.add(radius)
            }
        }
        onDrawBehind {
            var i = 0
            while (i + 2 < dotPositions.size) {
                drawCircle(
                    color = dotColor,
                    radius = dotPositions[i + 2],
                    center = Offset(dotPositions[i], dotPositions[i + 1]),
                )
                i += 3
            }
        }
    }
}

/**
 * Editorial comic paper surface governed by [LocalComicConfig] & [LocalPikaComicPalette].
 * Combines warm stock, subtle paper grain, halftone dots, crisp ink border, and offset shadow.
 */
@Composable
fun ComicPaperSurface(
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    shadowOffset: Dp? = null,
    borderWidth: Dp? = null,
    cornerRadius: Dp? = null,
    halftoneAlpha: Float? = null,
    showRegistrationTicks: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current

    val resolvedBg = backgroundColor ?: palette.paper
    val resolvedBorder = borderColor ?: palette.deepInk
    val resolvedStroke = borderWidth ?: config.inkThicknessDp.dp
    val resolvedShadow = shadowOffset ?: (config.shadowIntensity * 4.5f).dp
    val cut = (1f - config.borderIrregularity * 0.45f).coerceIn(0.45f, 1f)
    val resolvedRadius = cornerRadius ?: (9f * cut).dp
    val shape = RoundedCornerShape(resolvedRadius)
    val htAlpha = (halftoneAlpha ?: (0.055f * config.textureIntensity * (0.5f + config.halftoneDensity))).coerceIn(0f, 0.16f)
    val grainAlpha = (0.045f * config.paperGrainIntensity * config.textureIntensity).coerceIn(0f, 0.12f)
    val spacingDp = (13f - config.halftoneDensity * 5f).coerceIn(7f, 13f).dp

    Box(modifier = modifier) {
        if (resolvedShadow > 0.2.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = resolvedShadow, y = resolvedShadow)
                    .clip(shape)
                    .background(resolvedBorder)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(resolvedBg)
                .comicPaperGrain(inkColor = palette.ink, intensity = grainAlpha)
                .then(
                    if (htAlpha > 0.004f) {
                        Modifier.comicHalftoneBackground(
                            dotColor = palette.ink.copy(alpha = htAlpha),
                            spacingDp = spacingDp,
                            dotRadiusDp = 1.05.dp,
                        )
                    } else Modifier
                )
                .then(
                    if (showRegistrationTicks && config.decorationsVisible) {
                        Modifier.comicRegistrationTicks(color = resolvedBorder.copy(alpha = 0.42f))
                    } else Modifier
                )
                .border(resolvedStroke, resolvedBorder, shape),
            content = content,
        )
    }
}

/** Custom illustrated ink-stamp Toggle Switch — replaces generic Material/iOS toggles app-wide. */
@Composable
fun ComicSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val haptics = LocalHapticFeedback.current
    val animate = config.animationMode != ComicAnimationMode.OFF

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.paperGrey.copy(alpha = 0.6f)
            checked -> palette.red
            else -> palette.cream
        },
        animationSpec = if (animate) tween(160) else tween(0),
        label = "comicSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = if (animate) spring(dampingRatio = 0.62f, stiffness = 520f) else tween(0),
        label = "comicSwitchThumb",
    )
    val borderW = (config.inkThicknessDp * 0.9f).coerceIn(1.5f, 2.6f).dp
    val trackShape = RoundedCornerShape((7f * (1f - config.borderIrregularity * 0.3f)).dp)
    val thumbShape = RoundedCornerShape((5f * (1f - config.borderIrregularity * 0.3f)).dp)

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(trackShape)
            .background(trackColor)
            .border(borderW, if (enabled) palette.deepInk else palette.inkGrey, trackShape)
            .then(
                if (onCheckedChange != null && enabled) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckedChange(!checked)
                        },
                    )
                } else Modifier
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Subtle editorial tick marker on the inactive side
        Box(
            modifier = Modifier
                .align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 7.dp)
                .size(width = 2.dp, height = 8.dp)
                .background(if (checked) palette.paper.copy(alpha = 0.85f) else palette.ink.copy(alpha = 0.35f))
        )
        // Crisp ink-stamped square thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(thumbShape)
                .background(palette.paper)
                .border(borderW, if (enabled) palette.deepInk else palette.inkGrey, thumbShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (checked) palette.red else palette.ink.copy(alpha = 0.4f))
            )
        }
    }
}

/** Custom editorial ink Slider — thin ruled track, crisp ivory thumb with red center dot. */
@Composable
fun ComicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun quantize(frac: Float): Float {
        val raw = valueRange.start + frac.coerceIn(0f, 1f) * span
        if (steps <= 0) return raw
        val stepSize = span / (steps + 1)
        return (Math.round((raw - valueRange.start) / stepSize) * stepSize + valueRange.start)
            .coerceIn(valueRange.start, valueRange.endInclusive)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(valueRange, steps) {
                            detectTapGestures { offset ->
                                val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onValueChange(quantize(f))
                                onValueChangeFinished?.invoke()
                            }
                        }
                        .pointerInput(valueRange, steps) {
                            detectHorizontalDragGestures(
                                onDragEnd = { onValueChangeFinished?.invoke() },
                                onDragCancel = { onValueChangeFinished?.invoke() },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onValueChange(quantize(f))
                                },
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val left = pad
            val right = size.width - pad
            val w = (right - left).coerceAtLeast(1f)
            val cy = size.height / 2f
            val thumbX = left + w * fraction
            val trackH = 5.dp.toPx()
            val borderW = (config.inkThicknessDp * 0.85f).coerceIn(1.5f, 2.5f).dp.toPx()

            // Outer ink track rail
            drawRoundRect(
                color = palette.deepInk,
                topLeft = Offset(left - 2.dp.toPx(), cy - trackH * 0.5f - 2.dp.toPx()),
                size = Size(w + 4.dp.toPx(), trackH + 4.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            // Unfilled paper-grey inner track
            drawRoundRect(
                color = palette.paperGrey,
                topLeft = Offset(left, cy - trackH * 0.5f),
                size = Size(w, trackH),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            // Filled accent bar
            if (fraction > 0.01f) {
                drawRoundRect(
                    color = if (enabled) palette.red else palette.inkGrey,
                    topLeft = Offset(left, cy - trackH * 0.5f),
                    size = Size((thumbX - left).coerceAtLeast(2f), trackH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
            // Optional step tick marks
            if (steps in 1..12) {
                for (i in 1..steps) {
                    val tx = left + w * (i.toFloat() / (steps + 1))
                    drawLine(
                        color = palette.deepInk.copy(alpha = 0.5f),
                        start = Offset(tx, cy - 6.dp.toPx()),
                        end = Offset(tx, cy + 6.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                }
            }
            // Thumb ink ring + ivory center + red stamp dot
            val r = 9.dp.toPx()
            drawCircle(color = palette.deepInk, radius = r + borderW * 0.9f, center = Offset(thumbX, cy))
            drawCircle(color = palette.paper, radius = r, center = Offset(thumbX, cy))
            drawCircle(color = if (enabled) palette.red else palette.inkGrey, radius = 3.2.dp.toPx(), center = Offset(thumbX, cy))
        }
    }
}

/** Tilted black rectangular editorial banner (`STARRING`, `SPECIAL EDITION`, `NOW PLAYING`). */
@Composable
fun ComicLabel(
    text: String,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = -2.0f,
    backgroundColor: Color? = null,
    textColor: Color? = null,
    dotColor: Color? = null,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val resolvedBg = backgroundColor ?: palette.deepInk
    val resolvedText = textColor ?: palette.paper
    val angle = if (config.decorationsVisible) rotationDegrees else 0f
    val borderW = (config.inkThicknessDp * 0.7f).coerceIn(1.2f, 2f).dp

    Row(
        modifier = modifier
            .rotate(angle)
            .background(resolvedBg, RoundedCornerShape(3.dp))
            .border(borderW, palette.deepInk, RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text.uppercase(),
            fontFamily = config.displayFont.toFontFamily(),
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = resolvedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Heavy uppercase display headline with subtle crisp editorial offset shadow. */
@Composable
fun ComicDisplayText(
    text: String,
    fontSize: Float = 24f,
    modifier: Modifier = Modifier,
    color: Color? = null,
    shadowColor: Color? = null,
    maxLines: Int = 2,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val resolvedColor = color ?: palette.ink
    val resolvedShadow = shadowColor ?: palette.paperGrey
    val disp = config.displayFont.toFontFamily()
    val shift = (config.shadowIntensity * 2.2f).dp

    Box(modifier = modifier) {
        if (shift > 0.3.dp) {
            Text(
                text = text.uppercase(),
                fontFamily = disp,
                fontWeight = FontWeight.Black,
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.1f).sp,
                letterSpacing = (-0.5).sp,
                color = resolvedShadow,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.offset(x = shift, y = shift),
            )
        }
        Text(
            text = text.uppercase(),
            fontFamily = disp,
            fontWeight = FontWeight.Black,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.1f).sp,
            letterSpacing = (-0.5).sp,
            color = resolvedColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Expressive secondary / calligraphic subtitle matching the active Studio font choice. */
@Composable
fun ComicScriptText(
    text: String,
    fontSize: Float = 18f,
    modifier: Modifier = Modifier,
    color: Color? = null,
    maxLines: Int = 1,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    Text(
        text = text,
        fontFamily = config.secondaryFont.toFontFamily(),
        fontWeight = FontWeight.Bold,
        fontStyle = config.secondaryFont.defaultStyle(),
        fontSize = fontSize.sp,
        color = color ?: palette.ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** Circular ink-outlined icon button with crisp stamp-press feedback. */
@Composable
fun ComicCircularControl(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    backgroundColor: Color? = null,
    iconTint: Color? = null,
    borderWidth: Dp? = null,
    shadowOffset: Dp? = null,
    active: Boolean = false,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && config.animationMode != ComicAnimationMode.OFF) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f),
        label = "comicPress",
    )
    val fill = when {
        backgroundColor != null -> backgroundColor
        active -> palette.red
        else -> palette.paper
    }
    val tint = when {
        iconTint != null -> iconTint
        active -> palette.paper
        else -> palette.deepInk
    }
    val stroke = borderWidth ?: config.inkThicknessDp.coerceIn(1.5f, 3f).dp
    val shadow = shadowOffset ?: (config.shadowIntensity * 2.5f).dp

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (shadow > 0.2.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shadow, y = shadow)
                    .clip(CircleShape)
                    .background(palette.deepInk)
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(fill)
                .border(stroke, palette.deepInk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

/**
 * Dual-mode **Comic Universe 3.0 Seek Bar**:
 * - [ComicSeekbarStyle.CINEMA_REEL]: sleek dark cinema frame with scrolling ticks & luminous thumb
 * - [ComicSeekbarStyle.MANGA_WAVEFORM]: stylized vertical ink bars reacting to track seed & playback
 * Shows a crisp floating timestamp bubble while dragging.
 */
@Composable
fun ComicFilmStripSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    trackSeed: Int = 7,
    accentColor: Color? = null,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val activeAccent = accentColor ?: palette.red
    val safeDuration = durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val displayFraction = if (dragging) dragFraction else liveFraction
    val displayPositionMs = if (dragging) (dragFraction * safeDuration).toLong() else positionMs

    val waveBars = remember(trackSeed) {
        val rng = kotlin.random.Random(trackSeed)
        FloatArray(36) { idx ->
            val env = kotlin.math.sin((idx / 35.0) * Math.PI).toFloat().coerceAtLeast(0.22f)
            (0.26f + rng.nextFloat() * 0.74f) * (0.55f + 0.45f * env)
        }
    }

    val holeScroll: Float = if (isPlaying && config.animationMode != ComicAnimationMode.OFF) {
        val tr = rememberInfiniteTransition(label = "filmScroll")
        tr.animateFloat(
            initialValue = 0f,
            targetValue = 12f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (config.animationMode == ComicAnimationMode.FULL) 720 else 1200,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sprocketOffset",
        ).value
    } else 0f

    Column(modifier = modifier.fillMaxWidth()) {
        if (dragging) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .background(palette.deepInk, RoundedCornerShape(4.dp))
                        .border(1.2.dp, activeAccent, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatComicTime(displayPositionMs),
                        fontFamily = PikaComicTokens.BodyFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.paper,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = formatComicTime(displayPositionMs),
                fontFamily = PikaComicTokens.BodyFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp,
                letterSpacing = 0.4.sp,
                color = palette.deepInk,
                modifier = Modifier.width(36.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pointerInput(safeDuration) {
                        detectTapGestures { offset ->
                            val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSeek((f * safeDuration).toLong())
                        }
                    }
                    .pointerInput(safeDuration) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                dragging = true
                                dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                onSeek((dragFraction * safeDuration).toLong())
                                dragging = false
                            },
                            onDragCancel = { dragging = false },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackLeft = 8.dp.toPx()
                    val trackRight = size.width - 8.dp.toPx()
                    val trackW = (trackRight - trackLeft).coerceAtLeast(1f)
                    val trackY = size.height / 2f
                    val thumbX = trackLeft + trackW * displayFraction

                    if (config.seekbarStyle == ComicSeekbarStyle.MANGA_WAVEFORM) {
                        val barCount = waveBars.size
                        val slot = trackW / barCount
                        val barW = (slot * 0.56f).coerceAtLeast(2.dp.toPx())
                        val maxBarH = 22.dp.toPx()
                        val breathe = if (isPlaying && config.animationMode != ComicAnimationMode.OFF) {
                            0.90f + 0.14f * kotlin.math.sin((holeScroll / 12f) * 2f * Math.PI).toFloat()
                        } else 1f
                        for (i in 0 until barCount) {
                            val cx = trackLeft + (i + 0.5f) * slot
                            val played = cx <= thumbX
                            val frac = waveBars[i] * (if (played && isPlaying) breathe else 1f)
                            val bh = (maxBarH * frac).coerceIn(4.dp.toPx(), maxBarH)
                            val barColor = if (played) activeAccent else palette.ink.copy(alpha = 0.24f)
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(cx - barW / 2f, trackY - bh / 2f),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                            // Thin crisp ink cap outline on played bars for graphic-novel punch
                            if (played && i % 4 == 0) {
                                drawRoundRect(
                                    color = palette.deepInk.copy(alpha = 0.55f),
                                    topLeft = Offset(cx - barW / 2f, trackY - bh / 2f),
                                    size = Size(barW, bh),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    style = Stroke(width = 0.9.dp.toPx()),
                                )
                            }
                        }
                        // Crisp vertical ink playhead needle + top/bottom caps
                        drawLine(
                            color = palette.deepInk,
                            start = Offset(thumbX, trackY - 14.dp.toPx()),
                            end = Offset(thumbX, trackY + 14.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(color = palette.paper, radius = 5.5.dp.toPx(), center = Offset(thumbX, trackY))
                        drawCircle(color = palette.deepInk, radius = 5.5.dp.toPx(), center = Offset(thumbX, trackY), style = Stroke(width = 1.6.dp.toPx()))
                        drawCircle(color = activeAccent, radius = 2.2.dp.toPx(), center = Offset(thumbX, trackY))
                    } else {
                        val stripHeight = 20.dp.toPx()
                        val stripTop = (size.height - stripHeight) / 2f
                        val corner = 10.dp.toPx()

                        drawRoundRect(
                            color = palette.deepInk,
                            topLeft = Offset(0f, stripTop),
                            size = Size(size.width, stripHeight),
                            cornerRadius = CornerRadius(corner, corner),
                        )

                        val tickGap = 12.dp.toPx()
                        val shift = holeScroll.dp.toPx()
                        var x = 10.dp.toPx() - shift
                        while (x < size.width - 10.dp.toPx()) {
                            if (x >= 8.dp.toPx()) {
                                drawLine(
                                    color = palette.paper.copy(alpha = 0.28f),
                                    start = Offset(x, stripTop + 2.5.dp.toPx()),
                                    end = Offset(x, stripTop + 5.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = palette.paper.copy(alpha = 0.28f),
                                    start = Offset(x, stripTop + stripHeight - 5.dp.toPx()),
                                    end = Offset(x, stripTop + stripHeight - 2.5.dp.toPx()),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                            x += tickGap
                        }

                        val trackH = 3.8.dp.toPx()
                        drawLine(
                            color = palette.paper.copy(alpha = 0.22f),
                            start = Offset(trackLeft, trackY),
                            end = Offset(trackRight, trackY),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = activeAccent,
                            start = Offset(trackLeft, trackY),
                            end = Offset(thumbX, trackY),
                            strokeWidth = trackH,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(color = activeAccent.copy(alpha = 0.30f), radius = 11.dp.toPx(), center = Offset(thumbX, trackY))
                        drawCircle(color = palette.paper, radius = 7.4.dp.toPx(), center = Offset(thumbX, trackY))
                        drawCircle(color = palette.deepInk, radius = 7.4.dp.toPx(), center = Offset(thumbX, trackY), style = Stroke(width = 1.6.dp.toPx()))
                        drawCircle(color = activeAccent, radius = 2.6.dp.toPx(), center = Offset(thumbX, trackY))
                    }
                }
            }
            Text(
                text = formatComicTime(safeDuration),
                fontFamily = PikaComicTokens.BodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.4.sp,
                color = palette.inkGrey,
                modifier = Modifier.width(36.dp),
            )
        }
    }
}

private fun formatComicTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

/** Central Play/Pause button with rotating dashed outer ink circle & subtle accent dots. */
@Composable
fun ComicHeroPlayButton(
    isPlaying: Boolean,
    playIcon: ImageVector,
    pauseIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bpm: Float? = null,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val haptics = LocalHapticFeedback.current
    val spin: Float
    val pulseScale: Float
    if (config.animationMode == ComicAnimationMode.OFF) {
        spin = 0f
        pulseScale = 1f
    } else {
        val dur = when (config.animationMode) {
            ComicAnimationMode.FULL -> if (isPlaying) 6500 else 28000
            ComicAnimationMode.SUBTLE -> if (isPlaying) 14000 else 42000
            ComicAnimationMode.OFF -> 60000
        }
        val transition = rememberInfiniteTransition(label = "dashedRing")
        spin = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = dur, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringAngle",
        ).value
        pulseScale = if (isPlaying) {
            val beatMs = (60_000f / (bpm?.takeIf { it > 40f } ?: 116f).coerceIn(50f, 200f)).toInt()
            transition.animateFloat(
                initialValue = 1f,
                targetValue = if (config.animationMode == ComicAnimationMode.FULL) 1.075f else 1.035f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = beatMs, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "beatPulse",
            ).value
        } else 1f
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && config.animationMode != ComicAnimationMode.OFF) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 500f),
        label = "heroScale",
    )
    val shadow = (config.shadowIntensity * 3.5f).dp
    val stroke = (config.inkThicknessDp * 1.1f).coerceIn(2f, 3.6f).dp

    Box(
        modifier = modifier
            .size(96.dp)
            .scale(scale * pulseScale)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        // Celestial counter-rotating dual rings with diamond star nodes (Anime Premium)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 3.dp.toPx()
            val innerR = outerR - 6.dp.toPx()
            rotate(degrees = spin, pivot = center) {
                drawCircle(
                    color = palette.deepInk.copy(alpha = 0.85f),
                    radius = outerR,
                    center = center,
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 9f), 0f),
                    ),
                )
                for (i in 0 until 4) {
                    val rad = Math.toRadians(i * 90.0)
                    val px = center.x + outerR * cos(rad).toFloat()
                    val py = center.y + outerR * sin(rad).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) palette.red else palette.deepInk,
                        radius = if (i % 2 == 0) 3.dp.toPx() else 2.dp.toPx(),
                        center = Offset(px, py),
                    )
                }
            }
            rotate(degrees = -spin * 0.7f, pivot = center) {
                drawCircle(
                    color = palette.red.copy(alpha = 0.35f),
                    radius = innerR,
                    center = center,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f), 0f),
                    ),
                )
            }
        }
        // Solid obsidian ink center button with subtle crisp crimson rim glow
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.deepInk)
                .border(1.8.dp, if (isPlaying) palette.red.copy(alpha = 0.75f) else palette.deepInk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) pauseIcon else playIcon,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = palette.paper,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

/** Minimalist editorial empty state panel with stamp badge & crisp ink typography. */
@Composable
fun ComicEmptyStatePanel(
    badge: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPikaComicPalette.current
    ComicPaperSurface(modifier = modifier, shadowOffset = 3.dp, cornerRadius = 10.dp, showRegistrationTicks = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ComicLabel(text = badge, backgroundColor = palette.red, rotationDegrees = -1f)
            ComicDisplayText(text = title, fontSize = 17f)
            Text(
                text = subtitle,
                fontFamily = PikaComicTokens.BodyFont,
                fontSize = 13.sp,
                color = palette.inkGrey,
            )
        }
    }
}

/** Animated diagonal screentone skeleton shimmer matching Comic Universe 2.0. */
@Composable
fun ComicScreentoneShimmer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 6.dp,
) {
    val palette = LocalPikaComicPalette.current
    val tr = rememberInfiniteTransition(label = "screentoneShimmer")
    val alpha by tr.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(palette.vintagePaper.copy(alpha = alpha))
            .comicScreentonePattern(lineColor = palette.ink.copy(alpha = 0.08f), spacingDp = 6.dp)
            .border(1.2.dp, palette.ink.copy(alpha = 0.2f), RoundedCornerShape(cornerRadius)),
    )
}

/**
 * Exclusive **PIKA MUSIC — COMIC UNIVERSE 2.0** studio card shown inside
 * **Settings → Appearance → Themes** with preset preview, Live Preview, Studio button & toggle.
 */
@Composable
fun PikaComicThemeCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onOpenStudio: (() -> Unit)? = null,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    var showPreview by remember { mutableStateOf(false) }

    ComicPaperSurface(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = palette.paper,
        shadowOffset = 5.dp,
        borderWidth = 2.6.dp,
        cornerRadius = 10.dp,
        showRegistrationTicks = true,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ComicLabel(
                    text = "COMIC UNIVERSE 2.0",
                    rotationDegrees = -1.8f,
                    backgroundColor = palette.red,
                    dotColor = palette.paper,
                )
                ComicLabel(
                    text = if (enabled) "ACTIVE • ${config.preset.tag}" else "SPECIAL EDITION",
                    rotationDegrees = 1.4f,
                    backgroundColor = if (enabled) palette.blue else palette.deepInk,
                )
            }

            // Editorial split plate preview: accent + secondary manga screentone panels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(114.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(2.2.dp, palette.deepInk, RoundedCornerShape(6.dp)),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(palette.red)
                            .comicScreentonePattern(lineColor = palette.deepInk.copy(alpha = 0.16f), spacingDp = 6.dp)
                            .comicHalftoneBackground(
                                dotColor = palette.crimson.copy(alpha = 0.45f),
                                spacingDp = 8.dp,
                                dotRadiusDp = 1.6.dp,
                                gradientDensity = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ComicLabel(text = "ISSUE #02", rotationDegrees = -3.5f)
                    }
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxSize()
                            .background(palette.deepInk)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(palette.blue)
                            .comicTopographicContours(lineColor = palette.paper.copy(alpha = 0.22f), lineCount = 5)
                            .comicHalftoneBackground(
                                dotColor = palette.deepInk.copy(alpha = 0.28f),
                                spacingDp = 8.dp,
                                dotRadiusDp = 1.5.dp,
                                gradientDensity = true,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        ComicLabel(text = "MANGA MODE", rotationDegrees = 2.5f, dotColor = palette.red)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(palette.paper)
                        .border(width = 2.dp, color = palette.deepInk)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = config.preset.displayName.uppercase(),
                            fontFamily = config.displayFont.toFontFamily(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.ink,
                        )
                        Text(
                            text = "Screentone • Topo • Ink",
                            fontFamily = config.secondaryFont.toFontFamily(),
                            fontStyle = config.secondaryFont.defaultStyle(),
                            fontSize = 12.sp,
                            color = palette.red,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ComicDisplayText(
                    text = "Pika Comic — Universal Edition",
                    fontSize = 16.5f,
                    color = palette.ink,
                )
                Text(
                    text = "Japanese manga editorial design system with 6 presets, custom textures, lyrics magazine view & studio controls.",
                    fontFamily = PikaComicTokens.BodyFont,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = palette.inkGrey,
                )
            }

            // Action row: Studio button + Live Preview + Comic Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onOpenStudio != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.deepInk)
                                .border(2.dp, palette.deepInk, RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenStudio)
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "STUDIO",
                                fontFamily = config.displayFont.toFontFamily(),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.paper,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.vintagePaper)
                            .border(2.dp, palette.deepInk, RoundedCornerShape(6.dp))
                            .clickable { showPreview = true }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "PREVIEW",
                            fontFamily = config.displayFont.toFontFamily(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = palette.ink,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (enabled) "ON" else "OFF",
                        fontFamily = config.displayFont.toFontFamily(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (enabled) palette.red else palette.inkGrey,
                    )
                    ComicSwitch(checked = enabled, onCheckedChange = onToggle)
                }
            }
        }
    }

    if (showPreview) {
        Dialog(onDismissRequest = { showPreview = false }) {
            ComicPaperSurface(
                modifier = Modifier.fillMaxWidth(),
                shadowOffset = 6.dp,
                borderWidth = 2.8.dp,
                cornerRadius = 12.dp,
                showRegistrationTicks = true,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ComicLabel(text = "LIVE PREVIEW", backgroundColor = palette.red, rotationDegrees = -2f)
                        ComicLabel(text = "NOW PLAYING", rotationDegrees = 1.8f, dotColor = palette.red)
                    }
                    ComicDisplayText(text = "MIDNIGHT ECHOES", fontSize = 21f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicLabel(text = "STARRING", rotationDegrees = -1f)
                        ComicScriptText(text = "Pika Music Editorial Ensemble", fontSize = 17f)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(6.dp).comicNewsprintRule(color = palette.ink))
                    ComicFilmStripSeekBar(positionMs = 74_000L, durationMs = 210_000L, onSeek = {})
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.vintagePaper)
                                .border(2.dp, palette.deepInk, RoundedCornerShape(6.dp))
                                .clickable { showPreview = false }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text("CLOSE", fontFamily = config.displayFont.toFontFamily(), fontSize = 11.sp, color = palette.ink)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (enabled) palette.deepInk else palette.red)
                                .border(2.dp, palette.deepInk, RoundedCornerShape(6.dp))
                                .clickable {
                                    onToggle(!enabled)
                                    showPreview = false
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (enabled) "DISABLE" else "ENABLE THEME",
                                fontFamily = config.displayFont.toFontFamily(),
                                fontSize = 11.sp,
                                color = palette.paper,
                            )
                        }
                    }
                }
            }
        }
    }
}
