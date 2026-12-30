package com.nexamusic.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.spine.SpineModule
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.Text

@Composable
internal fun ModuleLogo(module: SpineModule, modifier: Modifier = Modifier) {
    val image = module.logo?.takeIf(String::isNotBlank) ?: module.icon?.takeIf(String::isNotBlank)
    var loaded by remember(image) { mutableStateOf(false) }
    var failed by remember(image) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(AppTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded || failed || image == null) {
            Text(
                text = module.name.take(1).ifBlank { "?" },
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (image != null && !failed) {
            AsyncImage(
                model = image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { loaded = true },
                onError = { failed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
