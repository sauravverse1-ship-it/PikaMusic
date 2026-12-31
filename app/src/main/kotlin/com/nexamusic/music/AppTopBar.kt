/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music

import com.nexamusic.music.ui.component.sf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.exoplayer.offline.Download
import com.nexamusic.music.core.updater.downloadmanager.UpdateDownloadProgress
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.composables.sfsymbols.SfSymbols
import com.composables.sfsymbols.monochrome.SFChartBar
import com.composables.sfsymbols.monochrome.SFClock
import com.composables.sfsymbols.monochrome.SFPlus
import com.nexamusic.music.R
import com.nexamusic.music.ui.component.AccountAvatar
import com.nexamusic.music.ui.component.CreatePlaylistDialog
import com.nexamusic.music.ui.component.FrostedTopBar
import com.nexamusic.music.ui.component.GlassCircleButton
import com.nexamusic.music.ui.component.TopFadeBlur
import com.nexamusic.music.ui.component.rememberAppBackgroundTint
import com.nexamusic.music.ui.component.backdrop.Backdrop
import com.nexamusic.music.ui.ios.component.IosGlyph
import com.nexamusic.music.ui.ios.compat.DropdownMenu
import com.nexamusic.music.ui.ios.compat.DropdownMenuItem
import com.nexamusic.music.ui.ios.compat.IosMenuDivider
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.compat.menuTrigger
import com.nexamusic.music.ui.ios.foundation.IosGlassSpec
import com.nexamusic.music.ui.ios.foundation.iosGlass
import com.nexamusic.music.ui.screens.Screens
import com.nexamusic.music.ui.theme.AppDecorationTheme
import com.nexamusic.music.ui.theme.LocalAccentTextColor
import com.nexamusic.music.ui.theme.LocalAppDecorationTheme
import com.nexamusic.music.ui.theme.SfProFontFamily
import com.nexamusic.music.ui.theme.isHueless
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap as ComposeStrokeCap
import dev.chrisbanes.haze.HazeState

/** The persistent top bar: edge blur plus the large title and the library/profile actions. */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
fun AppTopBar(
    visible: Boolean,
    showRail: Boolean,
    startInset: Dp,
    hazeState: HazeState,
    backdrop: Backdrop?,
    cutoutInsets: WindowInsets,
    statusBarTop: Dp,
    effectiveRoute: String?,
    titleRes: Int?,
    accountImageUrl: String?,
    accountName: String,
    navController: NavHostController,
    onAccountClick: () -> Unit,
    chromeVisible: Boolean = visible,
) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(durationMillis = 300)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Keep the blur fixed during scrolling; route visibility controls when it hides.
                TopFadeBlur(
                    hazeState = hazeState,
                    pageColor = rememberAppBackgroundTint(
                        AppTheme.colorScheme.background
                    ),
                    backdrop = backdrop,
                    startFade = if (showRail) startInset else 0.dp,
                )
                // Titles/wordmark stay neutral per theme; only hero-tinted
                // screens keep the artwork-derived accent text.
                val topBarAmbient = LocalAmbientBackgroundColor.current.value
                val topBarTitleColor = if (topBarAmbient.isSpecified && !topBarAmbient.isHueless()) {
                    LocalAccentTextColor.current
                } else {
                    AppTheme.colorScheme.onSurface
                }
                if (chromeVisible) FrostedTopBar(
                    // The blur above spans the full width; only the content clears the side bar and cutouts.
                    modifier = Modifier
                        .windowInsetsPadding(cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End))
                        .padding(start = startInset)
                        .padding(top = if (showRail) 0.dp else {
                            val titleTop = if (effectiveRoute == Screens.Library.route) 61.dp else 62.dp
                            maxOf(statusBarTop, titleTop) - statusBarTop
                        }),
                    leadingInset = if (showRail) 12.dp else 16.dp,
                    largeTitle = !showRail,
                    leading = {
                        // SF Pro Text is wider than Apple's Display face at this size.
                        val activeDecoration = LocalAppDecorationTheme.current
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = if (showRail) Modifier else Modifier.height(41.dp),
                        ) {
                            Text(
                                text = titleRes?.let { stringResource(it) } ?: "",
                                style = AppTheme.typography.titleLarge.copy(
                                    fontFamily = SfProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 34.sp,
                                    lineHeight = 41.sp,
                                    letterSpacing = (-0.6).sp,
                                ),
                                color = topBarTitleColor,
                                maxLines = 1,
                            )
                            if (activeDecoration != AppDecorationTheme.DEFAULT) {
                                Spacer(Modifier.width(8.dp))
                                TopBarThemeSticker(
                                    theme = activeDecoration,
                                    accentTint = topBarTitleColor,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    },
                    actions = {
                        TopBarDownloadButton(navController)
                        if (effectiveRoute == Screens.Library.route) {
                            LibraryTopBarActions(navController)
                        } else {
                            GlassCircleButton(size = 44.dp, applyAdditiveChrome = false, forceFlat = true, onClick = onAccountClick) {
                                BadgedBox(badge = {}) {
                                    AccountAvatar(
                                        accountImageUrl, accountName,
                                        description = stringResource(R.string.account),
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
}

@Composable
private fun TopBarThemeSticker(
    theme: AppDecorationTheme,
    accentTint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (theme) {
            AppDecorationTheme.NEW_YEAR,
            AppDecorationTheme.GOLDEN_FESTIVE -> {
                // Champagne gold firework burst + four-point sparkle
                val gold = Color(0xFFFFD66B)
                val warm = Color(0xFFFFA94D)
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    val inner = if (i % 2 == 0) w * 0.14f else w * 0.22f
                    val outer = if (i % 2 == 0) w * 0.46f else w * 0.36f
                    drawLine(
                        color = if (i % 2 == 0) gold else warm,
                        start = Offset(cx + (kotlin.math.cos(angle) * inner).toFloat(), cy + (kotlin.math.sin(angle) * inner).toFloat()),
                        end = Offset(cx + (kotlin.math.cos(angle) * outer).toFloat(), cy + (kotlin.math.sin(angle) * outer).toFloat()),
                        strokeWidth = w * 0.085f,
                        cap = ComposeStrokeCap.Round,
                    )
                }
                drawCircle(color = Color.White, radius = w * 0.11f, center = Offset(cx, cy))
            }
            AppDecorationTheme.CHRISTMAS,
            AppDecorationTheme.WINTER_CAROL -> {
                // Pine tree with gold star topper
                val star = Color(0xFFFFD447)
                val tree = Color(0xFF2ECC71)
                val top = Path().apply {
                    moveTo(cx, h * 0.24f)
                    lineTo(w * 0.22f, h * 0.78f)
                    lineTo(w * 0.78f, h * 0.78f)
                    close()
                }
                drawPath(top, color = tree)
                drawRect(color = Color(0xFF8D5524), topLeft = Offset(cx - w * 0.08f, h * 0.78f), size = Size(w * 0.16f, h * 0.16f))
                drawCircle(color = star, radius = w * 0.11f, center = Offset(cx, h * 0.18f))
                drawCircle(color = Color(0xFFFF4D5A), radius = w * 0.065f, center = Offset(w * 0.42f, h * 0.56f))
                drawCircle(color = star, radius = w * 0.06f, center = Offset(w * 0.58f, h * 0.66f))
            }
            AppDecorationTheme.COLD_WINTER -> {
                // Crystalline snowflake
                val ice = Color(0xFF9BE7FF)
                for (i in 0 until 3) {
                    val a = i * (Math.PI / 3.0)
                    val dx = (kotlin.math.cos(a) * w * 0.42f).toFloat()
                    val dy = (kotlin.math.sin(a) * h * 0.42f).toFloat()
                    drawLine(ice, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = w * 0.09f, cap = ComposeStrokeCap.Round)
                }
                drawCircle(Color.White, radius = w * 0.10f, center = Offset(cx, cy))
            }
            AppDecorationTheme.SAKURA_SPRING -> {
                // 5-petal sakura blossom
                val petal = Color(0xFFFFA8C8)
                for (i in 0 until 5) {
                    val a = i * (2.0 * Math.PI / 5.0) - Math.PI / 2.0
                    drawCircle(
                        color = petal,
                        radius = w * 0.18f,
                        center = Offset(cx + (kotlin.math.cos(a) * w * 0.23f).toFloat(), cy + (kotlin.math.sin(a) * h * 0.23f).toFloat()),
                    )
                }
                drawCircle(Color(0xFFFFE5EE), radius = w * 0.11f, center = Offset(cx, cy))
            }
            AppDecorationTheme.REM_RAM -> {
                // Dual ice-blue + rose-pink twin orbs
                drawCircle(Color(0xFF72C8FF), radius = w * 0.25f, center = Offset(w * 0.34f, cy))
                drawCircle(Color(0xFFFF8AB8), radius = w * 0.25f, center = Offset(w * 0.66f, cy))
            }
            AppDecorationTheme.REZERO_SPIRIT -> {
                // Violet astral clockwork ring + sparkle
                val violet = Color(0xFFC5A8FF)
                drawCircle(violet, radius = w * 0.36f, center = Offset(cx, cy), style = Stroke(width = w * 0.08f))
                drawCircle(Color.White, radius = w * 0.12f, center = Offset(cx, cy))
            }
            AppDecorationTheme.SLAYER_BLADE -> {
                // Flame & aqua diagonal slash
                drawLine(Color(0xFFFF5E3A), Offset(w * 0.16f, h * 0.84f), Offset(w * 0.84f, h * 0.16f), strokeWidth = w * 0.14f, cap = ComposeStrokeCap.Round)
                drawLine(Color(0xFF4ADEDE), Offset(w * 0.28f, h * 0.86f), Offset(w * 0.86f, h * 0.28f), strokeWidth = w * 0.07f, cap = ComposeStrokeCap.Round)
            }
            AppDecorationTheme.INFINITE_VOID -> {
                // Azure domain ring
                drawCircle(Color(0xFF3FA9FF), radius = w * 0.38f, center = Offset(cx, cy), style = Stroke(width = w * 0.09f))
                drawCircle(Color(0xFF0A1024), radius = w * 0.23f, center = Offset(cx, cy))
                drawCircle(Color(0xFFB3E5FC), radius = w * 0.08f, center = Offset(cx, cy))
            }
            AppDecorationTheme.COMET_TWILIGHT -> {
                // Shooting comet trail + head
                drawLine(Color(0xFFFFB5D8), Offset(w * 0.14f, h * 0.78f), Offset(w * 0.72f, h * 0.26f), strokeWidth = w * 0.12f, cap = ComposeStrokeCap.Round)
                drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.74f, h * 0.24f))
            }
            AppDecorationTheme.DEATH_NOTE -> {
                // Crimson apple silhouette
                drawCircle(Color(0xFFD62839), radius = w * 0.32f, center = Offset(cx, h * 0.58f))
                drawLine(Color(0xFFE0E0E0), Offset(cx, h * 0.26f), Offset(w * 0.58f, h * 0.12f), strokeWidth = w * 0.08f, cap = ComposeStrokeCap.Round)
            }
            AppDecorationTheme.ATTACK_ON_TITAN -> {
                // Brass shield badge
                val shield = Path().apply {
                    moveTo(w * 0.22f, h * 0.16f)
                    lineTo(w * 0.78f, h * 0.16f)
                    lineTo(w * 0.74f, h * 0.62f)
                    lineTo(cx, h * 0.88f)
                    lineTo(w * 0.26f, h * 0.62f)
                    close()
                }
                drawPath(shield, color = Color(0xFFB8A369))
                drawLine(Color.White, Offset(cx, h * 0.26f), Offset(cx, h * 0.74f), strokeWidth = w * 0.08f, cap = ComposeStrokeCap.Round)
            }
            AppDecorationTheme.MONSOON_RAIN -> {
                // Aqua raindrop
                val drop = Path().apply {
                    moveTo(cx, h * 0.12f)
                    quadraticTo(w * 0.86f, h * 0.58f, cx, h * 0.88f)
                    quadraticTo(w * 0.14f, h * 0.58f, cx, h * 0.12f)
                    close()
                }
                drawPath(drop, color = Color(0xFF67D1FF))
            }
            AppDecorationTheme.VINYL_LOFI -> {
                // Amber vinyl disc
                drawCircle(Color(0xFF2B1D14), radius = w * 0.42f, center = Offset(cx, cy))
                drawCircle(Color(0xFFFFB454), radius = w * 0.18f, center = Offset(cx, cy))
                drawCircle(Color(0xFF2B1D14), radius = w * 0.06f, center = Offset(cx, cy))
            }
            AppDecorationTheme.BMW_M_EDITION -> {
                // Slanted 3-bar BMW Motorsport M-stripes badge
                val skew = w * 0.16f
                val sw = w * 0.18f
                val gap = w * 0.055f
                val topY = h * 0.20f
                val botY = h * 0.80f
                val startX = cx - (sw * 1.5f + gap)
                val colors = arrayOf(Color(0xFF1C69D4), Color(0xFF2D2B88), Color(0xFFE7222E))
                for (i in 0 until 3) {
                    val bx = startX + i * (sw + gap)
                    val p = Path().apply {
                        moveTo(bx + skew, topY)
                        lineTo(bx + skew + sw, topY)
                        lineTo(bx - skew * 0.4f + sw, botY)
                        lineTo(bx - skew * 0.4f, botY)
                        close()
                    }
                    drawPath(p, color = colors[i])
                }
            }
            AppDecorationTheme.PINTEREST_PAPER,
            AppDecorationTheme.NEO_PAPER -> {
                // Editorial paper stamp badge
                drawRoundRect(
                    color = accentTint,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = Stroke(width = w * 0.09f),
                )
                drawCircle(Color(0xFFFF5A5F), radius = w * 0.12f, center = Offset(cx, cy))
            }
            else -> {
                // Crisp 4-point glass sparkle
                val sparkle = Path().apply {
                    moveTo(cx, h * 0.08f)
                    quadraticTo(cx, cy, w * 0.92f, cy)
                    quadraticTo(cx, cy, cx, h * 0.92f)
                    quadraticTo(cx, cy, w * 0.08f, cy)
                    quadraticTo(cx, cy, cx, h * 0.08f)
                    close()
                }
                drawPath(sparkle, color = accentTint.copy(alpha = 0.88f))
            }
        }
    }
}

@Composable
private fun LibraryTopBarActions(navController: NavHostController) {
    var menuExpanded by remember {
        mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .iosGlass(shape = CircleShape, spec = IosGlassSpec.Control, interactive = true)
                .menuTrigger { menuExpanded = true },
        ) {
            IosGlyph(
                symbol = sf("ellipsis"),
                tint = AppTheme.colorScheme.onSurface,
                box = 22.dp,
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.new_playlist_ellipsis)) },
                leadingIcon = {
                    IosGlyph(sf("SFPlus"), AppTheme.colorScheme.onSurface, 19.dp, enterOnly = true)
                },
                onClick = {
                    menuExpanded = false
                    showCreatePlaylist = true
                },
            )
            IosMenuDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.history)) },
                leadingIcon = {
                    IosGlyph(sf("SFClock"), AppTheme.colorScheme.onSurface, 19.dp, enterOnly = true)
                },
                onClick = {
                    menuExpanded = false
                    navController.navigate("history")
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.stats)) },
                leadingIcon = {
                    IosGlyph(sf("SFChartBar"), AppTheme.colorScheme.onSurface, 19.dp, enterOnly = true)
                },
                onClick = {
                    menuExpanded = false
                    navController.navigate("stats")
                },
            )
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(onDismiss = { showCreatePlaylist = false })
    }

    Spacer(Modifier.width(8.dp))
}

/**
 * Ported from BitChord's TopBarDownloadButton (DownloadManagerSheet.kt).
 * Appears automatically in the top bar while any music track or app update is downloading,
 * displaying a live animated circular progress ring with percentage progress.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun TopBarDownloadButton(navController: NavHostController) {
    val session by com.nexamusic.music.playback.DownloadSession.state.collectAsStateWithLifecycle()
    val downloadUtil = LocalDownloadUtil.current.get()
    val downloads by downloadUtil.downloads.collectAsStateWithLifecycle()
    val updateFraction by UpdateDownloadProgress.fraction.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var showSheet by remember { mutableStateOf(false) }

    val activeMusic = remember(downloads) {
        downloads.values.filter {
            it.state == Download.STATE_DOWNLOADING ||
                it.state == Download.STATE_QUEUED ||
                it.state == Download.STATE_RESTARTING
        }
    }
    val updateBusy = updateFraction != null
    val musicBusy = activeMusic.isNotEmpty() || session.busy
    val busy = updateBusy || musicBusy
    val failed = !busy && session.failed > 0
    val visible = busy || session.visible

    val targetFraction = when {
        updateBusy -> updateFraction ?: 0f
        activeMusic.isNotEmpty() -> {
            val sum = activeMusic.sumOf { d ->
                d.percentDownloaded.takeIf { it >= 0f }?.div(100f)?.toDouble() ?: 0.0
            }
            (sum / activeMusic.size).toFloat().coerceIn(0f, 1f)
        }
        session.items.isNotEmpty() -> session.fraction
        else -> 1f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(280),
        label = "topBarDownloadRing",
    )
    val tint by animateColorAsState(
        targetValue = if (failed) AppTheme.colorScheme.error else AppTheme.colorScheme.primary,
        animationSpec = tween(220),
        label = "topBarDownloadTint",
    )

    AnimatedVisibility(
        visible = visible,
        enter = expandHorizontally(animationSpec = tween(260), expandFrom = Alignment.End) +
            fadeIn(animationSpec = tween(durationMillis = 160, delayMillis = 100)),
        exit = fadeOut(animationSpec = tween(120)) +
            shrinkHorizontally(animationSpec = tween(durationMillis = 220, delayMillis = 60), shrinkTowards = Alignment.End),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(end = 6.dp)
                .size(40.dp)
                .clip(CircleShape)
                .iosGlass(shape = CircleShape, spec = IosGlassSpec.Control, interactive = true)
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showSheet = true
                },
        ) {
            if (busy) {
                CircularProgressIndicator(
                    progress = { animatedProgress.coerceAtLeast(0.02f) },
                    modifier = Modifier.size(26.dp),
                    color = tint,
                    trackColor = tint.copy(alpha = 0.22f),
                    strokeWidth = 2.dp,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
            }
            Icon(
                imageVector = when {
                    failed -> Icons.Rounded.ErrorOutline
                    busy -> Icons.Rounded.ArrowDownward
                    else -> Icons.Rounded.DownloadDone
                },
                contentDescription = if (busy) "Downloading ${(targetFraction * 100).toInt()}%" else "Downloads",
                tint = tint,
                modifier = Modifier.size(if (busy) 14.dp else 18.dp),
            )
        }
    }

    if (showSheet) {
        com.nexamusic.music.ui.component.DownloadManagerSheet(
            onDismiss = { showSheet = false },
            onOpenDownloadsSettings = {
                showSheet = false
                navController.navigate("settings/downloads")
            },
        )
    }
}
