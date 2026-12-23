package com.nexamusic.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared design tokens and zero-shader modifiers for the Pinterest Paper theme and
 * theme-aware stationery/accent styling across icons, tiles, chips, cards, and switches.
 */
object PaperTokens {
    /** Muted editorial stationery fills for settings/preset icon stamps in light paper mode. */
    private val lightStampSwatches = listOf(
        Color(0xFFF6E3DC), // muted terracotta blush
        Color(0xFFE7EDE4), // soft sage paper
        Color(0xFFF4ECDA), // warm ochre parchment
        Color(0xFFE5EAF0), // dusty slate note
        Color(0xFFF0E4EA), // antique rose slip
        Color(0xFFECE6DC), // linen cream
    )

    /** Muted warm craft fills for settings/preset icon stamps in dark kraft paper mode. */
    private val darkStampSwatches = listOf(
        Color(0xFF3E2F29), // roasted clay
        Color(0xFF2D362E), // deep sage kraft
        Color(0xFF3A3327), // muted ochre kraft
        Color(0xFF2D333B), // charcoal slate paper
        Color(0xFF3B2E36), // plum parchment
        Color(0xFF352F28), // warm kraft
    )

    fun stampFillFor(key: String, isDark: Boolean): Color {
        val list = if (isDark) darkStampSwatches else lightStampSwatches
        val idx = (key.hashCode() and 0x7FFFFFFF) % list.size
        return list[idx]
    }

    fun inkColor(spec: DecorationPaletteSpec): Color = spec.primaryText

    fun borderColor(spec: DecorationPaletteSpec): Color = spec.borderColor

    fun shadowOffsetColor(spec: DecorationPaletteSpec): Color =
        if (spec.isDark) Color(0xFF0A0806).copy(alpha = 0.65f) else Color(0xFF2F261C).copy(alpha = 0.16f)
}

@Composable
fun isPaperDecorationTheme(): Boolean =
    LocalAppDecorationTheme.current == AppDecorationTheme.PINTEREST_PAPER &&
        LocalDecorationPaletteSpec.current != null

/**
 * Tactile matte paper card modifier: zero blur, crisp ink outline, and a flat bottom-right
 * offset cardstock edge that reads like stacked stationery on a pinboard.
 */
fun Modifier.paperCardChrome(
    spec: DecorationPaletteSpec,
    shape: Shape,
    cornerRadiusDp: Dp = 14.dp,
    borderWidth: Dp = 1.2.dp,
    offsetEdge: Dp = 2.dp,
): Modifier = drawBehind {
    val px = offsetEdge.toPx()
    val r = cornerRadiusDp.toPx()
    if (px > 0f) {
        drawRoundRect(
            color = PaperTokens.shadowOffsetColor(spec),
            topLeft = Offset(px, px),
            size = size,
            cornerRadius = CornerRadius(r, r),
        )
    }
}
    .clip(shape)
    .background(spec.cardBackground)
    .border(borderWidth, spec.borderColor, shape)

/**
 * Transforms an icon tile into a flat paper postage-stamp / cutout badge with a delicate
 * inner ink ring and muted stationery paper fill.
 */
fun Modifier.paperStampTile(
    spec: DecorationPaletteSpec,
    key: String,
    shape: Shape,
    cornerRadiusDp: Dp = 9.dp,
): Modifier = clip(shape)
    .background(PaperTokens.stampFillFor(key, spec.isDark))
    .border(1.1.dp, spec.borderColor, shape)
    .drawBehind {
        val inset = 2.6.dp.toPx()
        val r = (cornerRadiusDp - 2.dp).coerceAtLeast(2.dp).toPx()
        drawRoundRect(
            color = spec.borderColor.copy(alpha = 0.55f),
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(
                (size.width - inset * 2f).coerceAtLeast(0f),
                (size.height - inset * 2f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 0.7.dp.toPx()),
        )
    }

/**
 * Tactile stamp-press indent for Paper mode buttons and cards: when [pressed] is true,
 * the element settles into its flat offset shadow edge (`offsetEdge -> 0.dp`).
 */
fun Modifier.paperPressIndent(
    spec: DecorationPaletteSpec,
    shape: Shape,
    fill: Color,
    cornerRadiusDp: Dp = 12.dp,
    borderWidth: Dp = 1.2.dp,
    offsetEdge: Dp = 2.dp,
    pressed: Boolean = false,
): Modifier {
    val activeOffset = if (pressed) 0.dp else offsetEdge
    val shift = if (pressed) offsetEdge else 0.dp
    return graphicsLayer {
        val s = shift.toPx()
        translationX = s
        translationY = s
    }
        .drawBehind {
            val px = activeOffset.toPx()
            val r = cornerRadiusDp.toPx()
            if (px > 0f) {
                drawRoundRect(
                    color = PaperTokens.shadowOffsetColor(spec),
                    topLeft = Offset(px, px),
                    size = size,
                    cornerRadius = CornerRadius(r, r),
                )
            }
        }
        .clip(shape)
        .background(fill)
        .border(borderWidth, spec.borderColor, shape)
}
