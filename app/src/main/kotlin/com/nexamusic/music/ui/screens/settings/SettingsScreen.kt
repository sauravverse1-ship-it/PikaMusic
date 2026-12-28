/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import com.nexamusic.music.constants.AppDecorationThemeKey
import com.nexamusic.music.ui.theme.AppDecorationTheme
import com.nexamusic.music.utils.rememberEnumPreference
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.nexamusic.music.LocalPlayerAwareWindowInsets
import com.nexamusic.music.R
import com.nexamusic.music.core.updater.getAutoUpdateCheckSetting
import com.nexamusic.music.core.updater.getUpdateAvailableState
import com.nexamusic.music.ui.component.AccountAvatar
import com.nexamusic.music.ui.component.SymbolIcon
import com.nexamusic.music.ui.component.sf
import com.nexamusic.music.ui.component.shapes.ContinuousCapsule
import com.nexamusic.music.ui.component.shapes.ContinuousRoundedRectangle
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.foundation.IosTheme
import com.nexamusic.music.ui.theme.paperCardChrome
import com.nexamusic.music.ui.theme.paperStampTile
import com.nexamusic.music.ui.ios.foundation.iosRowPress
import com.nexamusic.music.ui.ios.foundation.IosMetrics
import com.nexamusic.music.constants.LocalOnlyModeKey
import com.nexamusic.music.constants.LowEndPerformanceModeKey
import com.nexamusic.music.utils.rememberPreference
import com.nexamusic.music.ui.ios.compat.Icon
import com.nexamusic.music.ui.ios.compat.Switch
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.nexamusic.music.constants.SliderStyle
import com.nexamusic.music.viewmodels.HomeViewModel

/** Root rows that open a page directly rather than a category. */
private val sourcesLink = SettingsLink("Sources", R.drawable.link, { systemBlue }, SettingsAction.Route("settings/modules"), "Music sources, plugins & add-ons", "sources modules plugins extensions addons")
private val downloadsLink = SettingsLink("Downloads", R.drawable.download, { systemBlue }, SettingsAction.Route("settings/downloads"), "Quality, Wi-Fi only & export to Music/PikaMusic", "downloads offline export compatible wifi quality liked playlists")
private val recapLink = SettingsLink("Pika Recap", R.drawable.sparks, { systemPink }, SettingsAction.Route("recap"), "Monthly, Yearly & All-Time wrapped story", "recap wrapped stats year month top songs")
private val bgBatteryLink = SettingsLink(
    "Don't Kill My App",
    R.drawable.notification,
    { systemGreen },
    SettingsAction.Route("settings/background_optimization"),
    "Background power usage, battery exemption & auto-start",
    "dont kill my app background optimization battery power usage kill recents autostart notification permission doze keep alive",
)
private val historyLink = SettingsLink("History", R.drawable.music_history, { systemCyan }, SettingsAction.Route("history"))
private val statsLink = SettingsLink("Stats", R.drawable.stats, { systemYellow }, SettingsAction.Route("stats"))
private val listenTogetherLink = SettingsLink("Listen Together", R.drawable.group, { systemCyan }, SettingsAction.Route("listen_together_from_topbar"))
private val updateLink = SettingsLink("Software Update", R.drawable.network_update, { systemGray }, SettingsAction.Route("settings/update"))
private val telegramLink = SettingsLink(
    "Telegram Channel",
    R.drawable.link,
    { systemCyan },
    SettingsAction.ExternalUrl(com.nexamusic.music.ui.component.PIKA_TELEGRAM_CHANNEL_URL),
    "Join @pikamusicgit for updates & previews",
    "telegram channel community updates support",
)

/** The root, grouped the way the categories are read: Sources up top (like BitChord), then what you hear, see, data & help. */
private val rootGroups = listOf(
    listOf(sourcesLink, recapLink, listenTogetherLink),
    listOf(SettingsHubs.player.asLink(), SettingsHubs.playback.asLink(), SettingsHubs.appearance.asLink(), bgBatteryLink),
    listOf(downloadsLink, SettingsHubs.library.asLink(), SettingsHubs.accounts.asLink()),
    listOf(SettingsHubs.privacy.asLink(), historyLink, statsLink),
    listOf(updateLink, telegramLink, SettingsHubs.help.asLink()),
)

/** Wider than this, the root becomes a sidebar with the chosen category beside it. */
private val SplitWidth = 840.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val updateAvailable = getUpdateAvailableState(context) && getAutoUpdateCheckSetting(context)
    val homeViewModel: HomeViewModel = hiltViewModel()
    val accountName by homeViewModel.accountName.collectAsStateWithLifecycle()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsStateWithLifecycle()
    val onAction = rememberSettingsActionHandler(navController)

    var query by rememberSaveable { mutableStateOf("") }
    var selectedHubId by rememberSaveable { mutableStateOf(SettingsHubs.player.id) }
    val needsBgPerms = remember(context) {
        com.nexamusic.music.ui.component.needsBackgroundPlaybackPermissions(context)
    }
    val searchEntries = rememberSearchEntries()

    BoxWithConstraints(Modifier.fillMaxSize().background(IosTheme.colors.systemGroupedBackground)) {
        val split = maxWidth >= SplitWidth
        val trailing: (SettingsLink) -> String? = {
            when {
                it == updateLink && updateAvailable -> "1"
                it == bgBatteryLink && needsBgPerms -> "!"
                else -> null
            }
        }

        val rootList: @Composable (Boolean) -> Unit = { sidebar ->
            SettingsLazyPage(
                navController = navController,
                title = stringResource(R.string.settings),
                horizontalPadding = 16.dp,
                maxContentWidth = if (sidebar) 10_000.dp else 720.dp,
                listState = rememberLazyListState(),
            ) {
                item("profile") {
                    ProfileCard(accountName, accountImageUrl) { navController.navigate("settings/account") }
                }
                if (query.isBlank()) item("quickStudio") {
                    Spacer(Modifier.height(16.dp))
                    QuickStudioGrid(onAction = onAction)
                }
                if (query.isBlank()) item("quickChips") {
                    Spacer(Modifier.height(12.dp))
                    QuickJumpChips(onAction = onAction)
                }
                if (query.isBlank()) item("quickToggles") {
                    Spacer(Modifier.height(14.dp))
                    CompactQuickTogglesRow()
                }
                if (query.isBlank()) {
                    rootGroups.forEachIndexed { i, links ->
                        item("group$i") {
                            Spacer(Modifier.height(if (i == 0) 20.dp else 24.dp))
                            SettingsLinkCard(
                                title = listOf("SOURCES & SOCIAL", "EXPERIENCE", "YOUR MUSIC", "PRIVACY & DATA", "ABOUT").getOrNull(i),
                                links = links,
                                trailing = trailing,
                                selected = if (sidebar) links.firstOrNull { it.action == SettingsAction.Route("settings/hub/$selectedHubId") } else null,
                                onAction = { action ->
                                    val hub = (action as? SettingsAction.Route)?.route?.removePrefix("settings/hub/")?.let(SettingsHubs::byId)
                                    if (sidebar && hub != null) selectedHubId = hub.id else onAction(action)
                                },
                            )
                        }
                    }
                } else {
                    item("results") {
                        Spacer(Modifier.height(20.dp))
                        SearchResults(searchEntries, query, onAction)
                    }
                }
                // Clears the docked search field.
                item("searchSpace") { Spacer(Modifier.height(96.dp)) }
            }
        }

        if (split) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(380.dp).fillMaxHeight()) {
                    rootList(true)
                    SearchBar(query, { query = it }, Modifier.align(Alignment.BottomCenter))
                }
                Crossfade(selectedHubId, Modifier.weight(1f), tween(200), label = "settingsDetail") { id ->
                    val hub = SettingsHubs.byId(id) ?: SettingsHubs.player
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                    ) {
                        Text(
                            hub.title,
                            style = IosTheme.typography.largeTitle,
                            color = IosTheme.colors.label,
                            modifier = Modifier.padding(start = 4.dp, top = 40.dp, bottom = 20.dp),
                        )
                        Column(Modifier.widthIn(max = 720.dp)) { SettingsHubBody(hub, onAction) }
                    }
                }
            }
        } else {
            rootList(false)
            SearchBar(query, { query = it }, Modifier.align(Alignment.BottomCenter))
        }
    }
}

private data class SearchEntry(val link: SettingsLink, val category: String)

/** Every row of every category, plus the individual settings, searchable by name, description and synonyms. */
@Composable
private fun rememberSearchEntries(): List<SearchEntry> {
    val settings = getAllSearchableSettings()
    return remember(settings) {
        val fromTree = SettingsHubs.all.flatMap { hub ->
            listOf(SearchEntry(hub.asLink(), "Settings")) +
                hub.groups.flatMap { g -> g.links.map { SearchEntry(it, hub.title) } }
        }
        val treeTitles = fromTree.map { it.link.title.lowercase() }.toSet()
        fromTree + settings.filter { it.title.lowercase() !in treeTitles }.map { s ->
            SearchEntry(
                SettingsLink(
                    s.title,
                    R.drawable.search,
                    { systemGray },
                    when {
                        s.opensLyricsSheet -> SettingsAction.LyricsStyle
                        s.opensAppleMusicImport -> SettingsAction.AppleMusicImport
                        else -> SettingsAction.Route(s.route)
                    },
                    s.description,
                    s.keywords,
                ),
                s.category,
            )
        }
    }
}

@Composable
private fun SearchResults(entries: List<SearchEntry>, query: String, onAction: (SettingsAction) -> Unit) {
    val q = query.trim().lowercase()
    val terms = q.split(Regex("\\s+")).filter(String::isNotBlank)
    val hits = entries.filter { e ->
        val searchableText = listOfNotNull(e.link.title, e.link.subtitle, e.link.keywords, e.category)
            .joinToString(" ")
            .lowercase()
        terms.isNotEmpty() && terms.all { term -> searchableText.contains(term) }
    }
    if (hits.isEmpty()) {
        Text(
            "No settings found for “${query.trim()}”",
            style = IosTheme.typography.body,
            color = IosTheme.colors.secondaryLabel,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
        )
        return
    }
    // Results keep their category so "Background" under Player reads differently from a home background.
    SettingsLinkCard(
        title = "${hits.size} result${if (hits.size == 1) "" else "s"}",
        links = hits.map { it.link.copy(subtitle = it.category + (it.link.subtitle?.let { s -> " · $s" } ?: "")) },
        onAction = onAction,
    )
}

/** 2x2 quick-access studio bento grid for the most-used Pika Music features. */
@Composable
private fun QuickStudioGrid(onAction: (SettingsAction) -> Unit) {
    val activeTheme by rememberEnumPreference(AppDecorationThemeKey, AppDecorationTheme.NEW_YEAR)
    val colors = IosTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickStudioCard(
                title = "Themes",
                subtitle = activeTheme.displayName,
                icon = R.drawable.palette,
                tint = colors.systemPurple,
                modifier = Modifier.weight(1f),
                onClick = { onAction(SettingsAction.Route("settings/appearance/theme")) },
            )
            QuickStudioCard(
                title = "App Icons",
                subtitle = "20 3D styles",
                icon = R.drawable.nexamusic_logo,
                tint = colors.systemRed,
                tintIcon = false,
                modifier = Modifier.weight(1f),
                onClick = { onAction(SettingsAction.Route("settings/appearance/appicon")) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickStudioCard(
                title = "Player & Bars",
                subtitle = "${SliderStyle.entries.size} seekbars",
                icon = R.drawable.play,
                tint = colors.systemPink,
                modifier = Modifier.weight(1f),
                onClick = { onAction(SettingsAction.PlayerDesign) },
            )
            QuickStudioCard(
                title = "Audio & EQ",
                subtitle = "DSP · Pipeline",
                icon = R.drawable.equalizer,
                tint = colors.systemGreen,
                modifier = Modifier.weight(1f),
                onClick = { onAction(SettingsAction.Route("settings/equalizer")) },
            )
        }
    }
}

@Composable
private fun QuickStudioCard(
    title: String,
    subtitle: String,
    icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    tintIcon: Boolean = true,
    onClick: () -> Unit,
) {
    val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
    val cardShape = ContinuousRoundedRectangle(if (paperSpec != null) 14.dp else 18.dp)
    val tileShape = ContinuousRoundedRectangle(if (paperSpec != null) 9.dp else 11.dp)
    val isDark = IosTheme.colors.systemGroupedBackground.red * 0.299f +
        IosTheme.colors.systemGroupedBackground.green * 0.587f +
        IosTheme.colors.systemGroupedBackground.blue * 0.114f < 0.5f
    val glassFill = if (isDark) IosTheme.colors.secondarySystemGroupedBackground.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f)
    val glassRim = Brush.verticalGradient(
        if (isDark) listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.14f))
        else listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.06f), Color.White.copy(alpha = 0.45f)),
    )
    Row(
        modifier = modifier
            .then(
                if (paperSpec != null) {
                    Modifier.paperCardChrome(paperSpec, cardShape, cornerRadiusDp = 14.dp)
                } else {
                    Modifier
                        .clip(cardShape)
                        .background(glassFill)
                        .border(0.75.dp, glassRim, cardShape)
                }
            )
            .iosRowPress(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    if (paperSpec != null) {
                        Modifier.paperStampTile(paperSpec, title, tileShape)
                    } else {
                        Modifier
                            .clip(tileShape)
                            .background(tint.copy(alpha = 0.16f))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (tintIcon) tint else Color.Unspecified,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = IosTheme.typography.subheadline,
                fontWeight = FontWeight.SemiBold,
                color = IosTheme.colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = IosTheme.typography.caption2,
                color = IosTheme.colors.secondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class QuickChipItem(val label: String, val icon: Int, val action: SettingsAction)

@Composable
private fun QuickJumpChips(onAction: (SettingsAction) -> Unit) {
    val chips = remember {
        listOf(
            QuickChipItem("Sources", R.drawable.link, SettingsAction.Route("settings/modules")),
            QuickChipItem("Lock Screen", R.drawable.lock, SettingsAction.Route("settings/appearance/lockscreen")),
            QuickChipItem("Lyrics Style", R.drawable.lyrics, SettingsAction.LyricsStyle),
            QuickChipItem("Presets", R.drawable.palette, SettingsAction.Route("settings/appearance/presets")),
            QuickChipItem("Pipeline", R.drawable.info, SettingsAction.Route("settings/audio_pipeline")),
            QuickChipItem("DJ Console", R.drawable.equalizer, SettingsAction.Route("dj_console")),
            QuickChipItem("Automix", R.drawable.shuffle, SettingsAction.Route("settings/song_transitions")),
            QuickChipItem("Canvas", R.drawable.canvas_art, SettingsAction.Route("settings/appearance/canvas")),
            QuickChipItem("Backup", R.drawable.restore, SettingsAction.Route("settings/backup_restore")),
        )
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(chips, key = { it.label }) { chip ->
            val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
            val shape = if (paperSpec != null) ContinuousRoundedRectangle(10.dp) else CircleShape
            val isDarkChip = IosTheme.colors.systemGroupedBackground.red * 0.299f +
                IosTheme.colors.systemGroupedBackground.green * 0.587f +
                IosTheme.colors.systemGroupedBackground.blue * 0.114f < 0.5f
            Row(
                modifier = Modifier
                    .then(
                        if (paperSpec != null) {
                            Modifier.paperCardChrome(paperSpec, shape, cornerRadiusDp = 10.dp)
                        } else {
                            Modifier
                                .clip(shape)
                                .background(
                                    if (isDarkChip) Color.White.copy(alpha = 0.10f)
                                    else Color.White.copy(alpha = 0.72f),
                                )
                                .border(
                                    0.7.dp,
                                    Brush.verticalGradient(
                                        if (isDarkChip) listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                                        else listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.08f)),
                                    ),
                                    shape,
                                )
                        }
                    )
                    .clickable { onAction(chip.action) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(chip.icon),
                    contentDescription = null,
                    tint = IosTheme.tint,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    chip.label,
                    style = IosTheme.typography.footnote,
                    fontWeight = FontWeight.Medium,
                    color = IosTheme.colors.label,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Top quick-toggle tiles: Pika Recap, Local-only, and Low-end performance mode. */
@Composable
private fun CompactQuickTogglesRow() {
    val (pikaRecapEnabled, setPikaRecapEnabled) = rememberPreference(
        com.nexamusic.music.constants.PikaRecapEnabledKey,
        defaultValue = true,
    )
    val (localOnly, setLocalOnly) = rememberPreference(LocalOnlyModeKey, defaultValue = false)
    val (lowEnd, setLowEnd) = rememberPreference(LowEndPerformanceModeKey, defaultValue = false)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CompactToggleCard(
            title = "Pika Recap",
            subtitle = "Wrapped story cards & private on-device tracking",
            checked = pikaRecapEnabled,
            icon = R.drawable.sparks,
            onToggle = { setPikaRecapEnabled(!pikaRecapEnabled) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CompactToggleCard(
                title = "Local only",
                subtitle = "Offline library only",
                checked = localOnly,
                icon = R.drawable.music_note,
                onToggle = { setLocalOnly(!localOnly) },
                modifier = Modifier.weight(1f),
            )
            CompactToggleCard(
                title = "Low-end mode",
                subtitle = "Reduce blur & FX",
                checked = lowEnd,
                icon = R.drawable.speed,
                onToggle = { setLowEnd(!lowEnd) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CompactToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: Int,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
    val shape = ContinuousRoundedRectangle(if (paperSpec != null) 14.dp else 18.dp)
    val tileShape = ContinuousRoundedRectangle(if (paperSpec != null) 9.dp else 11.dp)
    val isDarkToggle = IosTheme.colors.systemGroupedBackground.red * 0.299f +
        IosTheme.colors.systemGroupedBackground.green * 0.587f +
        IosTheme.colors.systemGroupedBackground.blue * 0.114f < 0.5f
    Column(
        modifier = modifier
            .then(
                if (paperSpec != null) {
                    Modifier.paperCardChrome(paperSpec, shape, cornerRadiusDp = 14.dp)
                } else {
                    Modifier
                        .clip(shape)
                        .background(
                            if (isDarkToggle) IosTheme.colors.secondarySystemGroupedBackground.copy(alpha = 0.72f)
                            else Color.White.copy(alpha = 0.78f),
                        )
                        .border(
                            0.75.dp,
                            Brush.verticalGradient(
                                if (isDarkToggle) listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.12f))
                                else listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.06f), Color.White.copy(alpha = 0.45f)),
                            ),
                            shape,
                        )
                }
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .then(
                        if (paperSpec != null) {
                            Modifier.paperStampTile(paperSpec, title, tileShape)
                        } else {
                            Modifier
                                .clip(tileShape)
                                .background((if (checked) IosTheme.tint else IosTheme.colors.secondaryLabel).copy(alpha = 0.14f))
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = if (checked) IosTheme.tint else IosTheme.colors.secondaryLabel,
                    modifier = Modifier.size(16.dp),
                )
            }
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
        Column {
            Text(
                text = title,
                style = IosTheme.typography.subheadline,
                fontWeight = FontWeight.SemiBold,
                color = IosTheme.colors.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = IosTheme.typography.caption2,
                color = IosTheme.colors.secondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Local only mode: a root-level switch, so it is one tap from the top of Settings. */
@Composable
private fun LocalOnlyRow() {
    val (localOnly, setLocalOnly) = rememberPreference(LocalOnlyModeKey, defaultValue = false)
    val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
    val rowShape = ContinuousRoundedRectangle(if (paperSpec != null) 14.dp else IosMetrics.GroupedCornerRadius)
    val tileShape = ContinuousRoundedRectangle(if (paperSpec != null) 9.dp else 11.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (paperSpec != null) {
                    Modifier.paperCardChrome(paperSpec, rowShape)
                } else {
                    Modifier.clip(rowShape).background(IosTheme.colors.secondarySystemGroupedBackground)
                }
            )
            .clickable { setLocalOnly(!localOnly) }
            .defaultMinSize(minHeight = 76.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(
                    if (paperSpec != null) {
                        Modifier.paperStampTile(paperSpec, "Local-only mode", tileShape)
                    } else {
                        Modifier.clip(tileShape).background(SettingsDesign.tileColor("Local-only mode"))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(SettingsDesign.iconFor("Local-only mode", R.drawable.music_note)),
                null,
                tint = SettingsDesign.resolvedIconTint("Local-only mode"),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.local_only_mode), style = IosTheme.typography.body, color = IosTheme.colors.label)
            Text(
                stringResource(R.string.local_only_mode_desc),
                style = IosTheme.typography.footnote,
                color = IosTheme.colors.secondaryLabel,
            )
        }
        Switch(checked = localOnly, onCheckedChange = setLocalOnly)
    }
}

@Composable
private fun LowEndPerformanceRow() {
    val (lowEnd, setLowEnd) = rememberPreference(LowEndPerformanceModeKey, defaultValue = false)
    val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
    val rowShape = ContinuousRoundedRectangle(if (paperSpec != null) 14.dp else IosMetrics.GroupedCornerRadius)
    val tileShape = ContinuousRoundedRectangle(if (paperSpec != null) 9.dp else 11.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (paperSpec != null) {
                    Modifier.paperCardChrome(paperSpec, rowShape)
                } else {
                    Modifier.clip(rowShape).background(IosTheme.colors.secondarySystemGroupedBackground)
                }
            )
            .clickable { setLowEnd(!lowEnd) }
            .defaultMinSize(minHeight = 76.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(
                    if (paperSpec != null) {
                        Modifier.paperStampTile(paperSpec, "Low-end device mode", tileShape)
                    } else {
                        Modifier.clip(tileShape).background(SettingsDesign.tileColor("Low-end device mode"))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(SettingsDesign.iconFor("Low-end device mode", R.drawable.speed)),
                null,
                tint = SettingsDesign.resolvedIconTint("Low-end device mode"),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.low_end_performance_mode), style = IosTheme.typography.body, color = IosTheme.colors.label)
            Text(
                stringResource(R.string.low_end_performance_mode_desc),
                style = IosTheme.typography.footnote,
                color = IosTheme.colors.secondaryLabel,
            )
        }
        Switch(checked = lowEnd, onCheckedChange = setLowEnd)
    }
}

@Composable
private fun ProfileCard(accountName: String, accountImageUrl: String?, onClick: () -> Unit) {
    val signedIn = accountName.isNotBlank() && !accountName.equals("Guest", ignoreCase = true)
    val isDarkProfile = IosTheme.colors.systemGroupedBackground.red * 0.299f +
        IosTheme.colors.systemGroupedBackground.green * 0.587f +
        IosTheme.colors.systemGroupedBackground.blue * 0.114f < 0.5f
    val profileShape = ContinuousRoundedRectangle(20.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(profileShape)
            .background(
                if (isDarkProfile) IosTheme.colors.secondarySystemGroupedBackground.copy(alpha = 0.72f)
                else Color.White.copy(alpha = 0.78f),
            )
            .border(
                0.75.dp,
                Brush.verticalGradient(
                    if (isDarkProfile) listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.14f))
                    else listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.06f), Color.White.copy(alpha = 0.45f)),
                ),
                profileShape,
            )
            .iosRowPress(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountAvatar(
            imageUrl = accountImageUrl.takeIf { signedIn },
            name = accountName.takeIf { signedIn }.orEmpty(),
            size = 56.dp,
        )
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(
                if (signedIn) accountName else "Sign in",
                style = IosTheme.typography.title3.copy(fontSize = 22.sp),
                fontWeight = FontWeight.ExtraBold,
                color = IosTheme.colors.label,
                maxLines = 1,
            )
            Text(
                if (signedIn) "YouTube Music, sync and more" else "YouTube Music, Spotify and more",
                style = IosTheme.typography.footnote,
                color = IosTheme.colors.secondaryLabel,
                maxLines = 1,
            )
        }
        SymbolIcon(symbol = sf("chevron.right"), contentDescription = null, size = 14.dp, tint = IosTheme.colors.tertiaryLabel)
    }
}

/**
 * The docked search field: an opaque raised pill over a fade of the page colour, so rows
 * scrolling beneath it never show through. Rides above the keyboard when focused.
 */
@Composable
private fun SearchBar(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = IosTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(colors.systemGroupedBackground.copy(alpha = 0f), colors.systemGroupedBackground)))
            .imePadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(Modifier.widthIn(max = 680.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val paperSpec = com.nexamusic.music.ui.theme.LocalDecorationPaletteSpec.current?.takeIf { it.usesPaperSurface }
            val searchShape = if (paperSpec != null) ContinuousRoundedRectangle(14.dp) else ContinuousCapsule()
            Row(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .then(
                        if (paperSpec != null) {
                            Modifier.paperCardChrome(paperSpec, searchShape, cornerRadiusDp = 14.dp)
                        } else {
                            val isDarkSearch = colors.systemGroupedBackground.red * 0.299f +
                                colors.systemGroupedBackground.green * 0.587f +
                                colors.systemGroupedBackground.blue * 0.114f < 0.5f
                            Modifier
                                .shadow(10.dp, searchShape, clip = false)
                                .clip(searchShape)
                                .background(
                                    if (isDarkSearch) colors.secondarySystemGroupedBackground.copy(alpha = 0.74f)
                                    else Color.White.copy(alpha = 0.80f),
                                )
                                .border(
                                    0.75.dp,
                                    Brush.verticalGradient(
                                        if (isDarkSearch) listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                                        else listOf(Color.White.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.08f)),
                                    ),
                                    searchShape,
                                )
                        }
                    )
                    // The whole pill focuses the field, not just the line of text inside it.
                    .clickable(interactionSource = null, indication = null) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                    }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SymbolIcon(symbol = sf("magnifyingglass"), contentDescription = null, size = 18.dp, tint = colors.secondaryLabel)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(stringResource(R.string.search), style = IosTheme.typography.body, color = colors.secondaryLabel)
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        interactionSource = interaction,
                        textStyle = IosTheme.typography.body.copy(color = colors.label),
                        cursorBrush = SolidColor(IosTheme.tint),
                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    )
                }
            }
            AnimatedVisibility(
                visible = focused || value.isNotEmpty(),
                enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
            ) {
                Text(
                    stringResource(android.R.string.cancel),
                    style = IosTheme.typography.body,
                    color = IosTheme.tint,
                    modifier = Modifier
                        .padding(start = 14.dp)
                        .clickable {
                            onValueChange("")
                            focusManager.clearFocus()
                        },
                )
            }
        }
    }
}
