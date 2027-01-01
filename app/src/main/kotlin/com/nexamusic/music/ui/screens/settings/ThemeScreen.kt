package com.nexamusic.music.ui.screens.settings

import com.nexamusic.music.ui.component.sf
import com.nexamusic.music.ui.component.SymbolIcon
import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFMoonFill
import com.composables.sfsymbols.monochrome.SFMoonphaseFirstQuarterInverse
import com.composables.sfsymbols.monochrome.SFSunMinFill
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nexamusic.music.LocalPlayerAwareWindowInsets
import com.nexamusic.music.R
import com.nexamusic.music.constants.AmbientDecorationsEnabledKey
import com.nexamusic.music.constants.AppDecorationThemeKey
import com.nexamusic.music.constants.AppFont
import com.nexamusic.music.constants.DarkModeKey
import com.nexamusic.music.constants.DecorationIntensityKey
import com.nexamusic.music.constants.DynamicThemeKey
import com.nexamusic.music.constants.PaperLightModeKey
import com.nexamusic.music.constants.PaperTextureStyleKey
import com.nexamusic.music.constants.PikaComicPreviousDarkModeKey
import com.nexamusic.music.constants.PikaComicThemeKey
import com.nexamusic.music.constants.PikaRoninThemeKey
import com.nexamusic.music.constants.PureBlackKey
import com.nexamusic.music.ui.theme.comic.PikaComicThemeCard
import com.nexamusic.music.ui.theme.comic.PikaRoninThemeCard
import com.nexamusic.music.constants.SelectedFontKey
import com.nexamusic.music.constants.SelectedThemeColorKey
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Card
import com.nexamusic.music.ui.ios.compat.Icon
import com.nexamusic.music.ui.ios.compat.IconButton
import com.nexamusic.music.ui.ios.compat.Surface
import com.nexamusic.music.ui.ios.compat.Switch
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.compat.TextButton
import com.nexamusic.music.ui.ios.compat.ripple
import com.nexamusic.music.ui.component.ColorPickerDialog
import com.nexamusic.music.ui.theme.AppDecorationOverlay
import com.nexamusic.music.ui.theme.AppDecorationTheme
import com.nexamusic.music.ui.theme.AppleTokens
import com.nexamusic.music.ui.theme.DecorationIntensity
import com.nexamusic.music.ui.theme.DefaultThemeColor
import com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec
import com.nexamusic.music.ui.theme.NexaMusicTheme
import com.nexamusic.music.ui.theme.PaperTextureStyle
import com.nexamusic.music.ui.theme.ThemeCardEffectPreview
import com.nexamusic.music.ui.theme.paletteSpec
import com.nexamusic.music.ui.utils.bounceClick
import com.nexamusic.music.ui.utils.combinedBounceClick
import com.nexamusic.music.utils.rememberEnumPreference
import com.nexamusic.music.utils.rememberPreference
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    navController: NavController,
) {
    val (darkMode, onDarkModeChange) = rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
    // The preview needs this value even though its toggle lives in advanced settings.
    val (pureBlack) = rememberPreference(PureBlackKey, defaultValue = false)
    val (selectedThemeColorInt, onSelectedThemeColorChange) = rememberPreference(
        SelectedThemeColorKey,
        DefaultThemeColor.toArgb()
    )
    val (_, onDynamicThemeChange) = rememberPreference(DynamicThemeKey, defaultValue = true)
    val (decorationTheme, onDecorationThemeChange) = rememberEnumPreference(
        AppDecorationThemeKey,
        AppDecorationTheme.NEW_YEAR,
    )
    val (ambientDecorationsEnabled, onAmbientDecorationsChange) = rememberPreference(
        AmbientDecorationsEnabledKey,
        defaultValue = true,
    )
    val (paperLightMode, onPaperLightModeChange) = rememberPreference(
        PaperLightModeKey,
        defaultValue = true,
    )
    val (paperTextureStyle, onPaperTextureStyleChange) = rememberEnumPreference(
        PaperTextureStyleKey,
        PaperTextureStyle.DOT_GRID,
    )
    val (decorationIntensity, onDecorationIntensityChange) = rememberEnumPreference(
        DecorationIntensityKey,
        DecorationIntensity.BALANCED,
    )
    val (selectedFontValue) = rememberPreference(SelectedFontKey, defaultValue = AppFont.PLUS_JAKARTA_SANS.value)
    val fontLabel = when (AppFont.fromValue(selectedFontValue)) {
        AppFont.SYSTEM -> stringResource(R.string.font_system)
        AppFont.GOOGLE_SANS -> stringResource(R.string.font_google_sans)
        AppFont.SANS_FLEX -> stringResource(R.string.font_sans_flex)
        AppFont.OUTFIT -> stringResource(R.string.font_outfit)
        AppFont.PLUS_JAKARTA_SANS -> stringResource(R.string.font_plus_jakarta_sans)
        AppFont.SF_PRO_DISPLAY -> stringResource(R.string.font_sf_pro_display)
        AppFont.SF_PRO_DISPLAY_LEGACY -> stringResource(R.string.font_sf_pro_display_legacy)
        AppFont.VAZIRMATN -> stringResource(R.string.font_vazirmatn)
        AppFont.CHILLAX -> "Chillax Geometric"
        AppFont.BBH_BARTLE -> "Bartle Display"
        AppFont.EDITORIAL_SERIF -> "Editorial Serif"
        AppFont.CYBER_MONO -> "Cyber Mono"
        AppFont.LIQUID_CURSIVE -> "Liquid Script"
        AppFont.MANGA_CONDENSED -> "Poster Condensed"
        AppFont.GROTESK_BLACK -> "Brutalist Black"
        AppFont.MOTORSPORT_ITALIC -> "Motorsport Italic"
    }
    val onFontClick: () -> Unit = { navController.navigate("settings/appearance/font") }

    val selectedThemeColor = Color(selectedThemeColorInt)
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val handleColorSelection: (Color) -> Unit = { color ->
        onSelectedThemeColorChange(color.toArgb())
        // The default color follows the system's dynamic palette.
        val isDynamicColor = color == DefaultThemeColor
        onDynamicThemeChange(isDynamicColor)
    }

    // Reset theme colors without deleting the selected home background image.
    val onReset: () -> Unit = {
        onDarkModeChange(DarkMode.AUTO)
        onSelectedThemeColorChange(DefaultThemeColor.toArgb())
        onDynamicThemeChange(true)
        onDecorationThemeChange(AppDecorationTheme.DEFAULT)
        onAmbientDecorationsChange(true)
        onPaperLightModeChange(true)
        onPaperTextureStyleChange(PaperTextureStyle.DOT_GRID)
        onDecorationIntensityChange(DecorationIntensity.BALANCED)
    }

    SettingsPage(
        navController = navController,
        title = stringResource(R.string.theme_colors),
        pageColor = AppTheme.colorScheme.background,
    ) {
        if (isLandscape) {
            LandscapeThemeLayout(
                darkMode = darkMode,
                onDarkModeChange = onDarkModeChange,
                pureBlack = pureBlack,
                selectedThemeColor = selectedThemeColor,
                onSelectedThemeColorChange = handleColorSelection,
                onReset = onReset,
                fontLabel = fontLabel,
                onFontClick = onFontClick,
                decorationTheme = decorationTheme,
                onDecorationThemeChange = onDecorationThemeChange,
                ambientDecorationsEnabled = ambientDecorationsEnabled,
                onAmbientDecorationsChange = onAmbientDecorationsChange,
                paperLightMode = paperLightMode,
                onPaperLightModeChange = onPaperLightModeChange,
                onOpenComicStudio = { navController.navigate("settings/appearance/comic") },
            )
        } else {
            PortraitThemeLayout(
                darkMode = darkMode,
                onDarkModeChange = onDarkModeChange,
                pureBlack = pureBlack,
                selectedThemeColor = selectedThemeColor,
                onSelectedThemeColorChange = handleColorSelection,
                onReset = onReset,
                fontLabel = fontLabel,
                onFontClick = onFontClick,
                decorationTheme = decorationTheme,
                onDecorationThemeChange = onDecorationThemeChange,
                ambientDecorationsEnabled = ambientDecorationsEnabled,
                onAmbientDecorationsChange = onAmbientDecorationsChange,
                paperLightMode = paperLightMode,
                onPaperLightModeChange = onPaperLightModeChange,
                onOpenComicStudio = { navController.navigate("settings/appearance/comic") },
            )
        }
    }
}

@Composable
fun PortraitThemeLayout(
    darkMode: DarkMode,
    onDarkModeChange: (DarkMode) -> Unit,
    pureBlack: Boolean,
    selectedThemeColor: Color,
    onSelectedThemeColorChange: (Color) -> Unit,
    onReset: () -> Unit,
    fontLabel: String,
    onFontClick: () -> Unit,
    decorationTheme: AppDecorationTheme,
    onDecorationThemeChange: (AppDecorationTheme) -> Unit,
    ambientDecorationsEnabled: Boolean,
    onAmbientDecorationsChange: (Boolean) -> Unit,
    paperLightMode: Boolean,
    onPaperLightModeChange: (Boolean) -> Unit,
    onOpenComicStudio: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val (pikaComicEnabled, onPikaComicEnabledChange) = rememberPreference(PikaComicThemeKey, false)
        val (pikaRoninEnabled, onPikaRoninEnabledChange) = rememberPreference(PikaRoninThemeKey, false)
        val (prevDarkMode, onPrevDarkModeChange) = rememberPreference(PikaComicPreviousDarkModeKey, "")

        Spacer(modifier = Modifier.height(16.dp))

        PikaComicThemeCard(
            enabled = pikaComicEnabled,
            onToggle = { next ->
                if (next) {
                    onPrevDarkModeChange(darkMode.name)
                    onPikaRoninEnabledChange(false)
                    onPikaComicEnabledChange(true)
                } else {
                    onPikaComicEnabledChange(false)
                    runCatching { DarkMode.valueOf(prevDarkMode) }.getOrNull()?.let(onDarkModeChange)
                }
            },
            onOpenStudio = onOpenComicStudio,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        PikaRoninThemeCard(
            enabled = pikaRoninEnabled,
            onToggle = { next ->
                if (next) {
                    onPrevDarkModeChange(darkMode.name)
                    onPikaComicEnabledChange(false)
                    onPikaRoninEnabledChange(true)
                } else {
                    onPikaRoninEnabledChange(false)
                    runCatching { DarkMode.valueOf(prevDarkMode) }.getOrNull()?.let(onDarkModeChange)
                }
            },
            onOpenStudio = null,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .width(120.dp)
                .height(240.dp),
            contentAlignment = Alignment.Center
        ) {
            ThemeMockupPortrait(
                darkMode = darkMode,
                pureBlack = pureBlack,
                themeColor = selectedThemeColor,
                decorationTheme = decorationTheme,
                paperLightMode = paperLightMode,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        ThemeControls(
            darkMode = darkMode,
            onDarkModeChange = onDarkModeChange,
            pureBlack = pureBlack,
            onReset = onReset,
            selectedThemeColor = selectedThemeColor,
            onSelectedThemeColorChange = onSelectedThemeColorChange,
        )

        Spacer(modifier = Modifier.height(16.dp))

        DecorationThemeControls(
            darkMode = darkMode,
            pureBlack = pureBlack,
            selectedThemeColor = selectedThemeColor,
            decorationTheme = decorationTheme,
            onDecorationThemeChange = onDecorationThemeChange,
            ambientDecorationsEnabled = ambientDecorationsEnabled,
            onAmbientDecorationsChange = onAmbientDecorationsChange,
            paperLightMode = paperLightMode,
            onPaperLightModeChange = onPaperLightModeChange,
            modifier = Modifier.fillMaxWidth(0.9f),
        )

        Spacer(modifier = Modifier.height(16.dp))

        FontQuickLink(fontLabel = fontLabel, onClick = onFontClick)

        Spacer(modifier = Modifier.height(16.dp))

        HomeBackgroundControls()


        Spacer(modifier = Modifier.height(120.dp))
    }
}

/** Selector for full-app seasonal and paper decoration themes alongside Liquid Glass. */
@Composable
private fun DecorationThemeControls(
    darkMode: DarkMode,
    pureBlack: Boolean,
    selectedThemeColor: Color,
    decorationTheme: AppDecorationTheme,
    onDecorationThemeChange: (AppDecorationTheme) -> Unit,
    ambientDecorationsEnabled: Boolean,
    onAmbientDecorationsChange: (Boolean) -> Unit,
    paperLightMode: Boolean,
    onPaperLightModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSystemDark = isSystemInDarkTheme()
    val useDark = when (darkMode) {
        DarkMode.AUTO -> isSystemDark
        DarkMode.ON -> true
        DarkMode.OFF -> false
    }

    Surface(
        modifier = modifier,
        shape = AppTheme.shapes.large,
        color = AppTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_decoration_themes),
                        style = AppTheme.typography.titleMedium,
                        color = AppTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = decorationTheme.subtitle,
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AppTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(1.dp, AppTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = decorationTheme.badge,
                        style = AppTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colorScheme.primary,
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(AppDecorationTheme.entries, key = { it.name }) { candidate ->
                    val selected = candidate == decorationTheme
                    val spec = remember(candidate, useDark, pureBlack, paperLightMode, selectedThemeColor) {
                        candidate.paletteSpec(
                            darkTheme = useDark,
                            pureBlack = pureBlack,
                            paperLightMode = paperLightMode,
                            fallbackAccent = selectedThemeColor,
                        )
                    }
                    val cardBg = spec?.background ?: AppTheme.colorScheme.surfaceContainerHigh
                    val cardFg = spec?.primaryText ?: AppTheme.colorScheme.onSurface
                    val cardSub = spec?.secondaryText ?: AppTheme.colorScheme.onSurfaceVariant
                    val cardAccent = spec?.accentColor ?: selectedThemeColor
                    val cardSurface = spec?.cardBackground ?: AppTheme.colorScheme.surfaceContainerHighest
                    val cardBorder = if (selected) {
                        cardAccent
                    } else {
                        spec?.borderColor ?: AppTheme.colorScheme.outlineVariant
                    }

                    Column(
                        modifier = Modifier
                            .width(138.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = cardBorder,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onDecorationThemeChange(candidate) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(if (candidate == AppDecorationTheme.PINTEREST_PAPER) 8.dp else 10.dp))
                                .background(cardSurface)
                                .border(
                                    width = if (candidate == AppDecorationTheme.PINTEREST_PAPER) 1.2.dp else 0.75.dp,
                                    color = (spec?.borderColor ?: cardAccent).copy(alpha = if (candidate == AppDecorationTheme.PINTEREST_PAPER) 0.95f else 0.7f),
                                    shape = RoundedCornerShape(if (candidate == AppDecorationTheme.PINTEREST_PAPER) 8.dp else 10.dp),
                                ),
                        ) {
                            ThemeCardEffectPreview(
                                theme = candidate,
                                spec = spec,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 7.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cardAccent.copy(alpha = if (candidate == AppDecorationTheme.PINTEREST_PAPER) 0.16f else 0.24f))
                                        .border(
                                            width = if (candidate == AppDecorationTheme.PINTEREST_PAPER) 0.8.dp else 0.dp,
                                            color = if (candidate == AppDecorationTheme.PINTEREST_PAPER) cardAccent.copy(alpha = 0.7f) else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = candidate.badge,
                                        style = AppTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = cardAccent,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(cardAccent))
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(spec?.particleSecondary ?: cardFg.copy(alpha = 0.45f)),
                                    )
                                }
                            }
                        }

                        Text(
                            text = candidate.displayName,
                            style = AppTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cardFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = candidate.subtitle,
                            style = AppTheme.typography.bodySmall,
                            color = cardSub,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            AnimatedVisibility(visible = decorationTheme != AppDecorationTheme.DEFAULT) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colorScheme.surface)
                        .clickable { onAmbientDecorationsChange(!ambientDecorationsEnabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ambient_decorations),
                            style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.ambient_decorations_desc),
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = ambientDecorationsEnabled,
                        onCheckedChange = onAmbientDecorationsChange,
                    )
                }
            }

            AnimatedVisibility(visible = decorationTheme != AppDecorationTheme.DEFAULT) {
                val (overrideControls, setOverrideControls) = rememberPreference(
                    com.nexamusic.music.constants.ThemeOverrideControlsKey,
                    defaultValue = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colorScheme.surface)
                        .clickable { setOverrideControls(!overrideControls) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Override custom controls",
                            style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Theme styles seekbar & play/pause buttons temporarily. Turning this OFF or picking Default restores your exact saved choices.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = overrideControls,
                        onCheckedChange = setOverrideControls,
                    )
                }
            }

            AnimatedVisibility(visible = decorationTheme != AppDecorationTheme.DEFAULT) {
                val (showInPlayer, setShowInPlayer) = rememberPreference(
                    com.nexamusic.music.constants.ShowDecorationsInPlayerKey,
                    defaultValue = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colorScheme.surface)
                        .clickable { setShowInPlayer(!showInPlayer) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Show decorations in Player",
                            style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Display theme overlays, corner flourishes, and sparkles over the Now Playing screen.",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = showInPlayer,
                        onCheckedChange = setShowInPlayer,
                    )
                }
            }

            AnimatedVisibility(visible = decorationTheme != AppDecorationTheme.DEFAULT) {
                val (touchAnimsEnabled, setTouchAnimsEnabled) = rememberPreference(
                    com.nexamusic.music.constants.ThemeTouchAnimationsEnabledKey,
                    defaultValue = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppTheme.colorScheme.surface)
                        .clickable { setTouchAnimsEnabled(!touchAnimsEnabled) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Touch animations",
                            style = AppTheme.typography.bodyMedium,
                            color = AppTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Theme-matched ripple & sparkle bursts where you tap (never blocks touch).",
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = touchAnimsEnabled,
                        onCheckedChange = setTouchAnimsEnabled,
                    )
                }
            }

            AnimatedVisibility(visible = decorationTheme == AppDecorationTheme.PINTEREST_PAPER || decorationTheme == AppDecorationTheme.NEO_PAPER) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppTheme.colorScheme.surface)
                            .clickable { onPaperLightModeChange(!paperLightMode) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.paper_light_variant),
                                style = AppTheme.typography.bodyMedium,
                                color = AppTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.paper_light_variant_desc),
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = paperLightMode,
                            onCheckedChange = onPaperLightModeChange,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val (currentTexture, setTexture) = rememberEnumPreference(
                            PaperTextureStyleKey,
                            PaperTextureStyle.DOT_GRID,
                        )
                        PaperTextureStyle.entries.forEach { style ->
                            val selected = style == currentTexture
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable { setTexture(style) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = style.label,
                                    style = AppTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) AppTheme.colorScheme.onPrimary else AppTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = decorationTheme != AppDecorationTheme.DEFAULT && decorationTheme != AppDecorationTheme.AMOLED_ONYX && ambientDecorationsEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.decoration_intensity),
                        style = AppTheme.typography.labelMedium,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val (currentIntensity, setIntensity) = rememberEnumPreference(
                            DecorationIntensityKey,
                            DecorationIntensity.BALANCED,
                        )
                        DecorationIntensity.entries.forEach { level ->
                            val selected = level == currentIntensity
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(10.dp),
                                    )
                                    .clickable { setIntensity(level) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = level.label,
                                    style = AppTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) AppTheme.colorScheme.onPrimary else AppTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Opens the app font picker from Theme settings. */
@Composable
private fun FontQuickLink(
    fontLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(0.9f),
) {
    Surface(
        onClick = onClick,
        shape = AppTheme.shapes.large,
        color = AppTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.app_font), style = AppTheme.typography.bodyLarge)
            Text(
                fontLabel,
                style = AppTheme.typography.bodyMedium,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LandscapeThemeLayout(
    darkMode: DarkMode,
    onDarkModeChange: (DarkMode) -> Unit,
    pureBlack: Boolean,
    selectedThemeColor: Color,
    onSelectedThemeColorChange: (Color) -> Unit,
    onReset: () -> Unit,
    fontLabel: String,
    onFontClick: () -> Unit,
    decorationTheme: AppDecorationTheme,
    onDecorationThemeChange: (AppDecorationTheme) -> Unit,
    ambientDecorationsEnabled: Boolean,
    onAmbientDecorationsChange: (Boolean) -> Unit,
    paperLightMode: Boolean,
    onPaperLightModeChange: (Boolean) -> Unit,
    onOpenComicStudio: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(0.4f)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .heightIn(max = 300.dp),
                contentAlignment = Alignment.Center
            ) {
                ThemeMockup(
                    darkMode = darkMode,
                    pureBlack = pureBlack,
                    themeColor = selectedThemeColor,
                    decorationTheme = decorationTheme,
                    paperLightMode = paperLightMode,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(0.6f)
                .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
        ) {
            val (pikaComicEnabled, onPikaComicEnabledChange) = rememberPreference(PikaComicThemeKey, false)
            val (pikaRoninEnabled, onPikaRoninEnabledChange) = rememberPreference(PikaRoninThemeKey, false)
            val (prevDarkMode, onPrevDarkModeChange) = rememberPreference(PikaComicPreviousDarkModeKey, "")

            PikaComicThemeCard(
                enabled = pikaComicEnabled,
                onToggle = { next ->
                    if (next) {
                        onPrevDarkModeChange(darkMode.name)
                        onPikaRoninEnabledChange(false)
                        onPikaComicEnabledChange(true)
                    } else {
                        onPikaComicEnabledChange(false)
                        runCatching { DarkMode.valueOf(prevDarkMode) }.getOrNull()?.let(onDarkModeChange)
                    }
                },
                onOpenStudio = onOpenComicStudio,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            PikaRoninThemeCard(
                enabled = pikaRoninEnabled,
                onToggle = { next ->
                    if (next) {
                        onPrevDarkModeChange(darkMode.name)
                        onPikaComicEnabledChange(false)
                        onPikaRoninEnabledChange(true)
                    } else {
                        onPikaRoninEnabledChange(false)
                        runCatching { DarkMode.valueOf(prevDarkMode) }.getOrNull()?.let(onDarkModeChange)
                    }
                },
                onOpenStudio = null,
                modifier = Modifier.padding(bottom = 16.dp),
            )

            ThemeControls(
                darkMode = darkMode,
                onDarkModeChange = onDarkModeChange,
                pureBlack = pureBlack,
                onReset = onReset,
                selectedThemeColor = selectedThemeColor,
                onSelectedThemeColorChange = onSelectedThemeColorChange,
            )

            Spacer(modifier = Modifier.height(16.dp))

            DecorationThemeControls(
                darkMode = darkMode,
                pureBlack = pureBlack,
                selectedThemeColor = selectedThemeColor,
                decorationTheme = decorationTheme,
                onDecorationThemeChange = onDecorationThemeChange,
                ambientDecorationsEnabled = ambientDecorationsEnabled,
                onAmbientDecorationsChange = onAmbientDecorationsChange,
                paperLightMode = paperLightMode,
                onPaperLightModeChange = onPaperLightModeChange,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            FontQuickLink(
                fontLabel = fontLabel,
                onClick = onFontClick,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            HomeBackgroundControls()


            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun ThemeControls(
    darkMode: DarkMode,
    onDarkModeChange: (DarkMode) -> Unit,
    pureBlack: Boolean,
    onReset: () -> Unit,
    selectedThemeColor: Color = DefaultThemeColor,
    onSelectedThemeColorChange: (Color) -> Unit = {},
) {
    var showAccentPicker by remember { mutableStateOf(false) }
    if (showAccentPicker) {
        ColorPickerDialog(
            initialColor = selectedThemeColor,
            title = stringResource(R.string.theme_colors),
            onDismiss = { showAccentPicker = false },
            onConfirm = { onSelectedThemeColorChange(it); showAccentPicker = false },
            onReset = { onSelectedThemeColorChange(DefaultThemeColor); showAccentPicker = false },
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().bounceClick(onClick = { showAccentPicker = true }),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.theme_colors),
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(selectedThemeColor)
                        .border(1.dp, AppTheme.colorScheme.outline.copy(alpha = 0.4f), CircleShape)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.theme_mode),
                    style = AppTheme.typography.titleMedium,
                    color = AppTheme.colorScheme.onSurface
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // System mode (AUTO)
                    ModeCircle(
                        darkMode = darkMode,
                        pureBlack = pureBlack,
                        targetMode = DarkMode.AUTO,
                        targetPureBlack = pureBlack,
                        onClick = {
                            onDarkModeChange(DarkMode.AUTO)
                        },
                        icon = SfSymbols.Monochrome.SFMoonphaseFirstQuarterInverse
                    )
                    
                    // Vertical divider to separate System from manual modes
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(AppTheme.colorScheme.outlineVariant)
                    )
                    
                    // Manual light and dark modes.
                    ModeCircle(
                        darkMode = darkMode,
                        pureBlack = pureBlack,
                        targetMode = DarkMode.OFF,
                        targetPureBlack = false,
                        onClick = {
                            onDarkModeChange(DarkMode.OFF)
                        },
                        icon = SfSymbols.Monochrome.SFSunMinFill
                    )

                    ModeCircle(
                        darkMode = darkMode,
                        pureBlack = pureBlack,
                        targetMode = DarkMode.ON,
                        targetPureBlack = pureBlack,
                        onClick = {
                            onDarkModeChange(DarkMode.ON)
                        },
                        icon = SfSymbols.Monochrome.SFMoonFill
                    )
                }
            }

            TextButton(
                onClick = onReset,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(R.string.reset))
            }
        }
    }
}

@Composable
fun ModeCircle(
    darkMode: DarkMode,
    pureBlack: Boolean,
    targetMode: DarkMode,
    targetPureBlack: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isSystemDark = isSystemInDarkTheme()
    val isSelected = darkMode == targetMode && pureBlack == targetPureBlack
    
    val effectiveDark = when (targetMode) {
        DarkMode.AUTO -> isSystemDark
        DarkMode.ON -> true
        DarkMode.OFF -> false
    }
    
    // Use actual system colors for AUTO mode on Android 12+
    val modeColorScheme = if (targetMode == DarkMode.AUTO && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        rememberDynamicColorScheme(
            seedColor = DefaultThemeColor,
            isDark = effectiveDark,
            style = PaletteStyle.TonalSpot
        )
    }
    
    val fillColor = when {
        targetPureBlack -> Color.Black
        effectiveDark -> modeColorScheme.surface
        else -> modeColorScheme.surface
    }
    
    // Animated border width
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "borderWidth"
    )
    
    // Animated scale for the entire circle
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scale"
    )
    
    val interactionSource = remember { MutableInteractionSource() }
    
    val contentDesc = when {
        targetPureBlack -> stringResource(R.string.cd_pure_black_mode)
        targetMode == DarkMode.OFF -> stringResource(R.string.cd_light_mode)
        targetMode == DarkMode.ON -> stringResource(R.string.cd_dark_mode)
        else -> stringResource(R.string.cd_system_mode)
    }
    
    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(fillColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(
                        width = borderWidth,
                        color = AppTheme.colorScheme.inversePrimary,
                        shape = CircleShape
                    )
                } else {
                    Modifier
                }
            )
            .bounceClick(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .semantics {
                contentDescription = contentDesc
            },
        contentAlignment = Alignment.Center
    ) {
        when {
            isSelected -> {
                AnimatedVisibility(
                    visible = isSelected,
                    enter = fadeIn(animationSpec = tween(300)) + scaleIn(
                        initialScale = 0.3f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                    exit = fadeOut(animationSpec = tween(150)) + scaleOut(
                        targetScale = 0.3f,
                        animationSpec = tween(150)
                    )
                ) {
                    SymbolIcon(symbol = sf("checkmark"), contentDescription = null, size = 20.dp, tint = AppTheme.colorScheme.inversePrimary)
                }
            }
            else -> {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = modeColorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ThemeMockup(
    darkMode: DarkMode,
    pureBlack: Boolean,
    themeColor: Color,
    decorationTheme: AppDecorationTheme = AppDecorationTheme.DEFAULT,
    paperLightMode: Boolean = true,
) {
    val isSystemDark = isSystemInDarkTheme()
    val useDark = when (darkMode) {
        DarkMode.AUTO -> isSystemDark
        DarkMode.ON -> true
        DarkMode.OFF -> false
    }

    val (mockupTexture) = rememberEnumPreference(PaperTextureStyleKey, PaperTextureStyle.DOT_GRID)
    val (mockupIntensity) = rememberEnumPreference(DecorationIntensityKey, DecorationIntensity.BALANCED)
    NexaMusicTheme(
        darkTheme = useDark,
        pureBlack = pureBlack,
        themeColor = themeColor,
        decorationTheme = decorationTheme,
        paperLightMode = paperLightMode,
        paperTextureStyle = mockupTexture,
        decorationIntensity = mockupIntensity,
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(9f / 18f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, AppTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            val previewSpec = LocalDecorationPaletteSpec.current
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(AppTheme.colorScheme.surfaceContainer)
                            .padding(10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(AppTheme.colorScheme.primary, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(AppTheme.colorScheme.secondary, CircleShape)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(AppTheme.colorScheme.primary, RoundedCornerShape(6.dp))
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .background(AppTheme.colorScheme.secondary, RoundedCornerShape(6.dp))
                        )
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .background(AppTheme.colorScheme.tertiary, RoundedCornerShape(6.dp))
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(AppTheme.colorScheme.primaryContainer, CircleShape)
                    )
                }
                }
                AppDecorationOverlay(
                    theme = decorationTheme,
                    spec = previewSpec,
                    ambientEnabled = true,
                    lowEndPerformance = false,
                    paperTextureStyle = com.nexamusic.music.ui.theme.LocalPaperTextureStyle.current,
                    intensity = com.nexamusic.music.ui.theme.LocalDecorationIntensity.current,
                )
            }
        }
    }
}

@Composable
fun ThemeMockupPortrait(
    darkMode: DarkMode,
    pureBlack: Boolean,
    themeColor: Color,
    decorationTheme: AppDecorationTheme = AppDecorationTheme.DEFAULT,
    paperLightMode: Boolean = true,
) {
    val isSystemDark = isSystemInDarkTheme()
    val useDark = when (darkMode) {
        DarkMode.AUTO -> isSystemDark
        DarkMode.ON -> true
        DarkMode.OFF -> false
    }

    val (mockupTexture) = rememberEnumPreference(PaperTextureStyleKey, PaperTextureStyle.DOT_GRID)
    val (mockupIntensity) = rememberEnumPreference(DecorationIntensityKey, DecorationIntensity.BALANCED)
    NexaMusicTheme(
        darkTheme = useDark,
        pureBlack = pureBlack,
        themeColor = themeColor,
        decorationTheme = decorationTheme,
        paperLightMode = paperLightMode,
        paperTextureStyle = mockupTexture,
        decorationIntensity = mockupIntensity,
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = AppTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, AppTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            val previewSpec = LocalDecorationPaletteSpec.current
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.2f)
                            .background(AppTheme.colorScheme.surfaceContainer)
                            .padding(6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                .background(AppTheme.colorScheme.primary, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(AppTheme.colorScheme.secondary, CircleShape)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.6f)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(AppTheme.colorScheme.primary, RoundedCornerShape(4.dp))
                    )
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.2f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(AppTheme.colorScheme.secondary, RoundedCornerShape(4.dp))
                        )
                        
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(AppTheme.colorScheme.tertiary, RoundedCornerShape(4.dp))
                        )
                    }
                }

                // FAB Area (20% of height)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.2f)
                        .padding(6.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(AppTheme.colorScheme.primaryContainer, CircleShape)
                    )
                }
                }
                AppDecorationOverlay(
                    theme = decorationTheme,
                    spec = previewSpec,
                    ambientEnabled = true,
                    lowEndPerformance = false,
                    paperTextureStyle = com.nexamusic.music.ui.theme.LocalPaperTextureStyle.current,
                    intensity = com.nexamusic.music.ui.theme.LocalDecorationIntensity.current,
                )
            }
        }
    }
}
