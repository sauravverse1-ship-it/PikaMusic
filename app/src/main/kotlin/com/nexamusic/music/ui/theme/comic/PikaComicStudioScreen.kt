package com.nexamusic.music.ui.theme.comic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nexamusic.music.constants.PikaComicConfigKey
import com.nexamusic.music.constants.PikaComicThemeKey
import com.nexamusic.music.utils.rememberPreference

private enum class StudioPreviewTab(val label: String) {
    HOME("Home"),
    PLAYER("Player"),
    LYRICS("Lyrics"),
    SETTINGS("Settings"),
    ALBUM("Album"),
}

/**
 * Dedicated **PIKA MUSIC — COMIC UNIVERSE 2.0 Customization Studio**.
 * Houses all 6 editorial presets, interactive 5-tab live preview stage,
 * and all 14 live customization controls persisted to [PikaComicConfigKey].
 */
@Composable
fun PikaComicStudioScreen(navController: NavController) {
    val (enabled, onEnabledChange) = rememberPreference(PikaComicThemeKey, false)
    val (rawConfig, onRawConfigChange) = rememberPreference(PikaComicConfigKey, "")
    var draft by remember(rawConfig) { mutableStateOf(ComicUniverseConfig.decode(rawConfig)) }
    var previewTab by remember { mutableStateOf(StudioPreviewTab.PLAYER) }
    val context = LocalContext.current

    val draftPalette = remember(draft) { draft.resolvePalette() }
    val draftAccent = draft.effectiveAccent()

    CompositionLocalProvider(
        LocalComicConfig provides draft,
        LocalPikaComicPalette provides draftPalette,
        LocalPikaComicEnabled provides true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(draftPalette.paper)
                .comicPaperGrain(inkColor = draftPalette.ink, intensity = 0.035f * draft.paperGrainIntensity * draft.textureIntensity)
                .then(
                    if (draft.topographicVisible) {
                        Modifier.comicTopographicContours(lineColor = draftPalette.ink.copy(alpha = 0.035f), lineCount = 6)
                    } else Modifier
                ),
        ) {
            // Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(draftPalette.vintagePaper)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ComicCircularControl(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = { navController.navigateUp() },
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        ComicLabel(text = "COMIC UNIVERSE 4.0", backgroundColor = draftAccent, rotationDegrees = -1f)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "CUSTOMIZATION STUDIO",
                            fontFamily = draft.displayFont.toFontFamily(),
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = draftPalette.ink,
                            maxLines = 1,
                        )
                    }
                    ComicCircularControl(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset defaults",
                        onClick = { draft = ComicUniverseConfig.Default },
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(5.dp).comicNewsprintRule(color = draftPalette.ink))
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Master Universal Toggle
                item {
                    ComicPaperSurface(shadowOffset = 3.dp, showRegistrationTicks = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "UNIVERSAL THEME ACTIVE",
                                    fontFamily = draft.displayFont.toFontFamily(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = draftPalette.ink,
                                )
                                Text(
                                    text = "Applies typography, paper stock, toggles, nav bar, player & lyrics.",
                                    fontFamily = PikaComicTokens.BodyFont,
                                    fontSize = 12.sp,
                                    color = draftPalette.inkGrey,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            ComicSwitch(checked = enabled, onCheckedChange = onEnabledChange)
                        }
                    }
                }

                // Live 5-Tab Interactive Preview Stage
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StudioPreviewTab.entries.forEach { tab ->
                                val selected = tab == previewTab
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (selected) draftPalette.deepInk else draftPalette.cream)
                                        .border(1.8.dp, draftPalette.deepInk, RoundedCornerShape(5.dp))
                                        .clickable { previewTab = tab }
                                        .padding(horizontal = 11.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = tab.label.uppercase(),
                                        fontFamily = draft.displayFont.toFontFamily(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp,
                                        color = if (selected) draftPalette.paper else draftPalette.ink,
                                    )
                                }
                            }
                        }

                        ComicPaperSurface(shadowOffset = 5.dp, showRegistrationTicks = true) {
                            StudioPreviewContent(tab = previewTab, config = draft, palette = draftPalette)
                        }
                    }
                }

                // 6 Curated Editorial Presets
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ComicLabel(text = "EDITORIAL PRESETS", rotationDegrees = -0.8f)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ComicPreset.entries) { preset ->
                                val selected = draft.preset == preset
                                Column(
                                    modifier = Modifier
                                        .width(138.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(preset.paper)
                                        .border(
                                            width = if (selected) 3.dp else 1.8.dp,
                                            color = if (selected) preset.accent else preset.deepInk,
                                            shape = RoundedCornerShape(8.dp),
                                        )
                                        .clickable { draft = draft.applyPreset(preset) }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(Modifier.size(14.dp).clip(CircleShape).background(preset.accent).border(1.2.dp, preset.deepInk, CircleShape))
                                            Box(Modifier.size(14.dp).clip(CircleShape).background(preset.secondary).border(1.2.dp, preset.deepInk, CircleShape))
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = preset.accent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = preset.displayName.uppercase(),
                                        fontFamily = draft.displayFont.toFontFamily(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.5.sp,
                                        color = preset.ink,
                                        maxLines = 2,
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        fontFamily = PikaComicTokens.BodyFont,
                                        fontSize = 10.sp,
                                        color = preset.inkGrey,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 1: Textures & Print
                item {
                    StudioSection("TEXTURES & PRINT", draftPalette, draft) {
                        StudioSliderRow("Comic Texture Intensity", draft.textureIntensity) { draft = draft.copy(textureIntensity = it) }
                        StudioSliderRow("Halftone Density", draft.halftoneDensity) { draft = draft.copy(halftoneDensity = it) }
                        StudioSliderRow("Paper Grain Intensity", draft.paperGrainIntensity) { draft = draft.copy(paperGrainIntensity = it) }
                        StudioSliderRow("Artwork Treatment", draft.artworkTreatment) { draft = draft.copy(artworkTreatment = it) }
                        StudioToggleRow("Topographic Contour Lines", draft.topographicVisible) { draft = draft.copy(topographicVisible = it) }
                        StudioToggleRow("Artwork-Adaptive Accent Color", draft.artworkAdaptiveAccent) { draft = draft.copy(artworkAdaptiveAccent = it) }
                    }
                }

                // Section 2: Ink & Frame
                item {
                    StudioSection("INK & FRAME", draftPalette, draft) {
                        StudioSliderRow("Ink Outline Thickness", draft.inkThicknessDp, valueRange = 1f..4f, displaySuffix = "dp") {
                            draft = draft.copy(inkThicknessDp = it)
                        }
                        StudioSliderRow("Border Irregularity", draft.borderIrregularity) { draft = draft.copy(borderIrregularity = it) }
                        StudioSliderRow("Shadow Intensity", draft.shadowIntensity) { draft = draft.copy(shadowIntensity = it) }
                        StudioToggleRow("Decorative Stamps & Ticks", draft.decorationsVisible) { draft = draft.copy(decorationsVisible = it) }
                    }
                }

                // Section 3: Paper Stock & Accent Colour
                item {
                    StudioSection("PAPER & ACCENT COLOUR", draftPalette, draft) {
                        Text("Background Style", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComicBgStyle.entries.forEach { bg ->
                                StudioChip(bg.label, selected = draft.bgStyle == bg) { draft = draft.copy(bgStyle = bg) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Accent Colour", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComicAccentSwatches.forEach { swatch ->
                                val selected = draftAccent == swatch
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(if (selected) 3.dp else 1.5.dp, if (selected) draftPalette.paper else draftPalette.deepInk, CircleShape)
                                        .then(if (selected) Modifier.border(2.dp, draftPalette.deepInk, CircleShape) else Modifier)
                                        .clickable { draft = draft.copy(customAccentArgb = swatch.toArgb()) },
                                )
                            }
                        }
                    }
                }

                // Section 4: Typography & Motion
                item {
                    StudioSection("TYPOGRAPHY & MOTION", draftPalette, draft) {
                        Text("Display Font", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComicDisplayFont.entries.forEach { f ->
                                StudioChip(f.label, selected = draft.displayFont == f) { draft = draft.copy(displayFont = f) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Secondary Font", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComicSecondaryFont.entries.forEach { f ->
                                StudioChip(f.label, selected = draft.secondaryFont == f) { draft = draft.copy(secondaryFont = f) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Seekbar Style", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComicSeekbarStyle.entries.forEach { s ->
                                StudioChip(s.label, selected = draft.seekbarStyle == s) { draft = draft.copy(seekbarStyle = s) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        StudioToggleRow("Live Synced Lyric Ribbon", draft.showLyricRibbon) { draft = draft.copy(showLyricRibbon = it) }
                        StudioToggleRow("Comic Spectrum Visualizer", draft.showSpectrumVisualizer) { draft = draft.copy(showSpectrumVisualizer = it) }
                        StudioToggleRow("CMYK Flash on Skip / Like", draft.cmykFlashEnabled) { draft = draft.copy(cmykFlashEnabled = it) }
                        StudioToggleRow("Auto Day / Night Preset", draft.autoDayNight) { draft = draft.copy(autoDayNight = it) }
                        if (draft.autoDayNight) {
                            Spacer(Modifier.height(4.dp))
                            Text("Day Preset", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = draftPalette.ink)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ComicPreset.entries.filter { !it.isDark }.forEach { p ->
                                    StudioChip(p.displayName, selected = draft.dayPreset == p) { draft = draft.copy(dayPreset = p) }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Night Preset", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = draftPalette.ink)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ComicPreset.entries.filter { it.isDark }.forEach { p ->
                                    StudioChip(p.displayName, selected = draft.nightPreset == p) { draft = draft.copy(nightPreset = p) }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        StudioSliderRow("Player Texture Scale", draft.playerTextureScale) { draft = draft.copy(playerTextureScale = it) }
                        StudioSliderRow("Library Texture Scale", draft.libraryTextureScale) { draft = draft.copy(libraryTextureScale = it) }
                        StudioSliderRow("Lyrics Texture Scale", draft.lyricsTextureScale) { draft = draft.copy(lyricsTextureScale = it) }
                        Spacer(Modifier.height(4.dp))
                        Text("Animation Intensity", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = draftPalette.ink)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ComicAnimationMode.entries.forEach { m ->
                                StudioChip(m.label, selected = draft.animationMode == m) { draft = draft.copy(animationMode = m) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(draftPalette.cream)
                                    .border(1.5.dp, draftPalette.deepInk, RoundedCornerShape(6.dp))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Pika Music Theme Code", draft.exportCode()))
                                        Toast.makeText(context, "Theme code copied!", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("EXPORT CODE", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Black, fontSize = 10.sp, color = draftPalette.ink)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(draftPalette.cream)
                                    .border(1.5.dp, draftPalette.deepInk, RoundedCornerShape(6.dp))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                        val imported = ComicUniverseConfig.importCode(clip)
                                        if (imported != null) {
                                            draft = imported
                                            Toast.makeText(context, "Theme imported!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "No valid PIKA4 / PIKA3 code in clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("IMPORT CODE", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Black, fontSize = 10.sp, color = draftPalette.ink)
                            }
                        }
                    }
                }
            }

            // Bottom Apply / Reset Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(draftPalette.vintagePaper)
                    .border(draft.inkThicknessDp.dp, draftPalette.deepInk)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(draftPalette.paper)
                        .border(2.dp, draftPalette.deepInk, RoundedCornerShape(7.dp))
                        .clickable { draft = ComicUniverseConfig.Default }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("RESET", fontFamily = draft.displayFont.toFontFamily(), fontWeight = FontWeight.Black, fontSize = 12.sp, color = draftPalette.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1.6f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(draftAccent)
                        .border(2.dp, draftPalette.deepInk, RoundedCornerShape(7.dp))
                        .clickable {
                            onRawConfigChange(draft.encode())
                            onEnabledChange(true)
                            navController.navigateUp()
                        }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("APPLY & ENABLE", fontFamily = draft.displayFont.toFontFamily(), fontWeight = FontWeight.Black, fontSize = 12.sp, color = draftPalette.paper)
                }
            }
        }
    }
}

@Composable
private fun StudioPreviewContent(tab: StudioPreviewTab, config: ComicUniverseConfig, palette: PikaComicPalette) {
    val accent = config.effectiveAccent()
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (tab) {
            StudioPreviewTab.PLAYER -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .comicScreentonePattern(lineColor = palette.deepInk.copy(alpha = 0.14f * config.textureIntensity), spacingDp = 6.dp)
                        .border(config.inkThicknessDp.dp, palette.deepInk, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ComicLabel("NOW PLAYING", dotColor = palette.paper, backgroundColor = palette.deepInk)
                    Icon(Icons.Rounded.MusicNote, null, tint = palette.paper, modifier = Modifier.size(30.dp))
                }
                ComicDisplayText("TOKYO NOCTURNE", fontSize = 19f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComicLabel("ARTIST", backgroundColor = accent, rotationDegrees = -1f)
                    ComicScriptText("Midnight Brass", fontSize = 16f)
                }
                ComicFilmStripSeekBar(positionMs = 82_000L, durationMs = 215_000L, onSeek = {})
            }
            StudioPreviewTab.LYRICS -> {
                ComicLabel("SYNCED LYRICS", backgroundColor = palette.deepInk, rotationDegrees = -1f)
                Text("Walking beneath the neon signs", fontFamily = PikaComicTokens.BodyFont, fontSize = 13.sp, color = palette.inkGrey)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width(4.dp).height(24.dp).background(accent, RoundedCornerShape(2.dp)))
                    Text("Echoes spinning on vintage wax", fontFamily = config.displayFont.toFontFamily(), fontWeight = FontWeight.Black, fontSize = 16.sp, color = palette.deepInk)
                }
                Text("Every beat holds the midnight air", fontFamily = config.secondaryFont.toFontFamily(), fontStyle = config.secondaryFont.defaultStyle(), fontSize = 14.sp, color = palette.blue)
            }
            StudioPreviewTab.HOME -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ComicDisplayText("HOME ISSUE", fontSize = 17f)
                    ComicLabel("NEW", backgroundColor = accent)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DAILY MIX" to accent, "NIGHT RIDE" to palette.blue).forEach { (label, col) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(col)
                                .comicHalftoneBackground(dotColor = palette.deepInk.copy(alpha = 0.2f * config.halftoneDensity), spacingDp = 7.dp)
                                .border(config.inkThicknessDp.dp, palette.deepInk, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            ComicLabel(label, backgroundColor = palette.paper, textColor = palette.deepInk, rotationDegrees = 0f)
                        }
                    }
                }
            }
            StudioPreviewTab.SETTINGS -> {
                ComicLabel("AUDIO & PLAYBACK")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Full Bleed Player", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.ink)
                    ComicSwitch(checked = true, onCheckedChange = {})
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(palette.ink.copy(alpha = 0.2f)))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("8D Binaural FX", fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.ink)
                    ComicSwitch(checked = false, onCheckedChange = {})
                }
            }
            StudioPreviewTab.ALBUM -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.blue)
                            .comicScreentonePattern(lineColor = palette.paper.copy(alpha = 0.18f), spacingDp = 5.dp)
                            .border(config.inkThicknessDp.dp, palette.deepInk, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.MusicNote, null, tint = palette.paper, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        ComicDisplayText("VINYL EDITION", fontSize = 16f)
                        ComicScriptText("Issue No. 02 • 12 Tracks", fontSize = 14f, color = accent)
                    }
                    ComicCircularControl(Icons.Rounded.PlayArrow, null, onClick = {}, size = 38.dp, iconSize = 20.dp, active = true)
                }
            }
        }
    }
}

@Composable
private fun StudioSection(
    title: String,
    palette: PikaComicPalette,
    config: ComicUniverseConfig,
    content: @Composable () -> Unit,
) {
    ComicPaperSurface(backgroundColor = palette.vintagePaper, shadowOffset = 3.dp, cornerRadius = 9.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ComicLabel(title, rotationDegrees = -0.6f, backgroundColor = palette.deepInk)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    displaySuffix: String = "%",
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalPikaComicPalette.current
    val display = if (displaySuffix == "%") "${(value * 100).toInt()}%" else "%.1f%s".format(value, displaySuffix)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = palette.ink)
            Text(display, fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = palette.red)
        }
        ComicSlider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@Composable
private fun StudioToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalPikaComicPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = PikaComicTokens.BodyFont, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = palette.ink)
        ComicSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun StudioChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val config = LocalComicConfig.current
    val palette = LocalPikaComicPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) palette.red else palette.paper)
            .border(1.8.dp, palette.deepInk, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            fontFamily = PikaComicTokens.BodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            color = if (selected) palette.paper else palette.ink,
        )
    }
}
