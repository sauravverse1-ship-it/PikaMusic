/**
 * Pika Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nexamusic.music.R
import com.nexamusic.music.constants.AppIconKey
import com.nexamusic.music.ui.component.SymbolIcon
import com.nexamusic.music.ui.component.sf
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.utils.AppIcon
import com.nexamusic.music.utils.AppIconCategory
import com.nexamusic.music.utils.rememberPreference

@Composable
fun AppIconScreen(
    navController: NavController,
    @Suppress("UNUSED_PARAMETER") scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val (selectedIconId, onSelectedIconIdChange) = rememberPreference(AppIconKey, AppIcon.DEFAULT.id)
    val selectedIcon = remember(selectedIconId) { AppIcon.fromId(selectedIconId) }

    SettingsPage(
        navController = navController,
        title = stringResource(R.string.app_icon),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Active icon hero banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(AppTheme.colorScheme.surfaceContainer)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppIconTile(
                    icon = selectedIcon,
                    modifier = Modifier.size(68.dp),
                    cornerRadius = 18.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(selectedIcon.labelRes),
                        style = AppTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${selectedIcon.category.title} · Active launcher icon",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Categorized icon grid
            AppIconCategory.entries.forEach { category ->
                val iconsInCategory = remember(category) { AppIcon.entries.filter { it.category == category } }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = category.title,
                        style = AppTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    iconsInCategory.chunked(4).forEach { rowIcons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowIcons.forEach { icon ->
                                val isSelected = icon == selectedIcon
                                AppIconGridItem(
                                    icon = icon,
                                    selected = isSelected,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (icon != selectedIcon) {
                                            onSelectedIconIdChange(icon.id)
                                            AppIcon.apply(context, icon)
                                            Toast.makeText(
                                                context,
                                                "Icon set to ${context.getString(icon.labelRes)}",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                )
                            }
                            repeat(4 - rowIcons.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.app_icon_change_warning),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AppIconGridItem(
    icon: AppIcon,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        label = "iconBorderColor",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.5.dp else 1.dp,
        label = "iconBorderWidth",
    )
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(18.dp))
                .padding(3.dp),
        ) {
            AppIconTile(
                icon = icon,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 15.dp,
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(AppTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    SymbolIcon(
                        symbol = sf("checkmark"),
                        contentDescription = null,
                        size = 10.dp,
                        tint = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = stringResource(icon.labelRes),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AppTheme.colorScheme.primary else AppTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AppIconTile(
    icon: AppIcon,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 16.dp,
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(icon.bgRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painter = painterResource(icon.fgRes),
            contentDescription = stringResource(icon.labelRes),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
