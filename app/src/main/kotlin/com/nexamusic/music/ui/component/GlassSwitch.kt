/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SwitchColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * iOS-style toggle switch with liquid glass track when glass is enabled.
 * Falls back to solid green/grey track on unsupported devices.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    // Nullable, and it has to stay that way down the whole chain: null means "this
    // switch is a read-out, the row around it owns the click". Wrapping a null in a
    // non-null lambda still installs a clickable, which eats the touch and calls
    // nothing — the switch looks live and does nothing when tapped.
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val glassConfig = LocalGlassEffectConfig.current
    val useGlass = glassConfig.globalEnabled && isGlassAllowed()
    val decorationSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current
    val isPaper = decorationSpec?.usesPaperSurface == true

    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(if (isPaper) 160 else 200),
        label = "glassSwitchThumb",
    )

    val trackShape = RoundedCornerShape(if (isPaper) 10.dp else 16.dp)
    val trackWidth = 51.dp
    val trackHeight = 31.dp
    val thumbSize = if (isPaper) 23.dp else 27.dp
    val thumbPadding = if (isPaper) 4.dp else 2.dp
    val maxTravel = trackWidth - thumbSize - thumbPadding * 2

    val trackFill = when {
        isPaper && decorationSpec != null -> when {
            !enabled -> decorationSpec.fillColor.copy(alpha = 0.45f)
            checked -> decorationSpec.accentColor
            else -> decorationSpec.cardSecondaryBackground
        }
        decorationSpec != null -> when {
            !enabled -> decorationSpec.fillColor.copy(alpha = 0.4f)
            checked -> decorationSpec.accentColor
            else -> decorationSpec.fillColor
        }
        !enabled -> Color(0xFF39393D).copy(alpha = 0.4f)
        checked -> Color(0xFF34C759)
        else -> Color(0xFF39393D)
    }

    val thumbShape = if (isPaper) RoundedCornerShape(7.dp) else CircleShape
    val thumbFill = if (isPaper && decorationSpec != null) {
        if (checked) Color(0xFFFFFDF8) else decorationSpec.cardBackground
    } else {
        Color.White
    }

    // This switch has no attached backdrop to sample, so a solid fill and border
    // provide the same state feedback without allocating a glass effect chain.
    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(trackShape)
            .background(trackFill)
            .then(
                when {
                    isPaper && decorationSpec != null -> Modifier.border(
                        width = 1.25.dp,
                        color = if (checked) decorationSpec.primaryText else decorationSpec.borderColor,
                        shape = trackShape,
                    )
                    useGlass && checked && enabled -> Modifier.border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.35f),
                        shape = trackShape,
                    )
                    decorationSpec != null && enabled -> Modifier.border(
                        width = 0.9.dp,
                        color = decorationSpec.borderColor.copy(alpha = 0.6f),
                        shape = trackShape,
                    )
                    else -> Modifier
                }
            )
            .then(
                if (onCheckedChange != null) {
                    Modifier.clickable(enabled = enabled) { onCheckedChange(!checked) }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset((thumbPadding + maxTravel * thumbProgress).roundToPx(), 0) }
                .size(thumbSize)
                .then(
                    if (isPaper && decorationSpec != null) {
                        Modifier
                            .clip(thumbShape)
                            .background(thumbFill)
                            .border(1.2.dp, decorationSpec.primaryText, thumbShape)
                    } else {
                        Modifier
                            .shadow(3.dp, thumbShape)
                            .clip(thumbShape)
                            .background(thumbFill)
                    }
                ),
        )
    }
}

/**
 * Signature-compatible stand-in for Material3's `Switch`, so a screen can adopt
 * [GlassSwitch] by aliasing its import rather than rewriting every call site:
 *
 * ```
 * import com.nexamusic.music.ui.component.GlassSwitchCompat as Switch
 * ```
 *
 * [thumbContent] and [colors] are accepted and deliberately ignored — the glass
 * switch draws its own thumb and takes its track from the glass config, so the
 * check/close icons and Material color roles the call sites pass have nothing to
 * apply to.
 */
@Composable
fun GlassSwitchCompat(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors? = null,
) {
    // Avoid a separate backdrop refraction pipeline for every preference switch.
    // This keeps the toggle's shape and motion, but the thumb no longer refracts the track.
    GlassSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
    )
}
