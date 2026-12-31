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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nexamusic.music.playback.dj.DeckId
import com.nexamusic.music.playback.dj.DjRemixDeckController
import kotlin.math.roundToInt

/**
 * Compact **Quick-Mix Inline DJ Drawer** matching Comic Universe 3.0.
 * Lets users crossfade, beat-jump, sync BPM, toggle instrumental/vocal cut,
 * trigger hook jump or backspin right over the player without switching screens.
 */
@Composable
fun PikaComicQuickMixSheet(
    djController: DjRemixDeckController,
    accentColor: Color,
    onDismiss: () -> Unit,
    onOpenFullConsole: () -> Unit,
) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    val state by djController.state.collectAsState()
    val stroke = config.inkThicknessDp.coerceIn(1.5f, 2.6f).dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            ComicPaperSurface(
                shadowOffset = 5.dp,
                borderWidth = stroke,
                cornerRadius = 18.dp,
                showRegistrationTicks = true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ComicLabel(text = "QUICK-MIX DECK", backgroundColor = accentColor, rotationDegrees = -1f)
                            if (state.deckA.bpm > 40f) {
                                Text(
                                    text = "${state.deckA.bpm.roundToInt()} BPM",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = palette.ink,
                                )
                            }
                            state.deckA.camelotKey?.let { key ->
                                Text(
                                    text = "• $key",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = accentColor,
                                )
                            }
                        }
                        ComicCircularControl(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close quick mix",
                            onClick = onDismiss,
                            size = 34.dp,
                            iconSize = 18.dp,
                            borderWidth = 1.6.dp,
                            shadowOffset = 1.5.dp,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .comicNewsprintRule(color = palette.ink)
                    )

                    // Crossfader (-1f Deck A .. +1f Deck B)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("DECK A", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Black, fontSize = 10.sp, color = palette.ink)
                            Text("CROSSFADER", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = palette.inkGrey, letterSpacing = 1.sp)
                            Text("DECK B", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Black, fontSize = 10.sp, color = palette.ink)
                        }
                        ComicSlider(
                            value = (state.crossfader + 1f) / 2f,
                            onValueChange = { norm -> djController.setCrossfader(norm * 2f - 1f) },
                            valueRange = 0f..1f,
                        )
                    }

                    // Instant DJ Action Grid (Row 1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickMixPill(
                            icon = Icons.Rounded.FastRewind,
                            label = "-4 BEAT",
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.beatJump(DeckId.A, -4f) },
                        )
                        QuickMixPill(
                            icon = Icons.Rounded.Sync,
                            label = "SYNC",
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.syncBpm(DeckId.B) },
                        )
                        QuickMixPill(
                            icon = Icons.Rounded.FastForward,
                            label = "+4 BEAT",
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.beatJump(DeckId.A, 4f) },
                        )
                    }

                    // Row 2: Instrumental / Hook Jump / Backspin
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val instOn = state.deckA.vocalSuppression >= 0.7f
                        QuickMixPill(
                            icon = Icons.Rounded.VoiceOverOff,
                            label = if (instOn) "VOCAL CUT" else "VOCALS",
                            accent = accentColor,
                            active = instOn,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.toggleInstrumental(DeckId.A) },
                        )
                        QuickMixPill(
                            icon = Icons.Rounded.Tune,
                            label = "HOOK",
                            accent = accentColor,
                            active = state.hookTrimEnabled,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.jumpToHook(DeckId.A) },
                        )
                        QuickMixPill(
                            icon = Icons.Rounded.Replay,
                            label = "SPINBACK",
                            accent = accentColor,
                            modifier = Modifier.weight(1f),
                            onClick = { djController.triggerBackspin(DeckId.A) },
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    // Open Full DJ Console CTA
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.deepInk)
                            .border(1.8.dp, accentColor, RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenFullConsole)
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.OpenInFull, null, tint = palette.paper, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "OPEN FULL DJ CONSOLE",
                            fontFamily = config.displayFont.toFontFamily(),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.8.sp,
                            color = palette.paper,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMixPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPikaComicPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) accent else palette.vintagePaper)
            .border(1.5.dp, palette.deepInk, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) palette.paper else palette.deepInk,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            fontFamily = PikaComicTokens.BodyFont,
            fontWeight = FontWeight.Black,
            fontSize = 8.5.sp,
            letterSpacing = 0.5.sp,
            color = if (active) palette.paper else palette.ink,
            maxLines = 1,
        )
    }
}
