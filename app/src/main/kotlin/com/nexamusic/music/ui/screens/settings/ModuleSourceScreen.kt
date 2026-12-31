/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.ui.screens.settings

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.datastore.preferences.core.edit
import androidx.navigation.NavController
import com.music.spine.EclipseAddon
import com.music.spine.ModuleManager
import com.music.spine.SpineModule
import com.nexamusic.music.R
import com.nexamusic.music.constants.EnabledModulesKey
import com.nexamusic.music.constants.FetchedModulesKey
import com.nexamusic.music.constants.ModuleSourcesKey
import com.nexamusic.music.ui.component.IconButton
import com.nexamusic.music.ui.component.ModernSwitch
import com.nexamusic.music.ui.component.SymbolIcon
import com.nexamusic.music.ui.component.sf
import com.nexamusic.music.ui.ios.compat.AlertDialog
import com.nexamusic.music.ui.ios.compat.AppTheme
import com.nexamusic.music.ui.ios.compat.CircularProgressIndicator
import com.nexamusic.music.ui.ios.compat.HorizontalDivider
import com.nexamusic.music.ui.ios.compat.OutlinedTextField
import com.nexamusic.music.ui.ios.compat.Text
import com.nexamusic.music.ui.ios.compat.TextButton
import com.nexamusic.music.ui.theme.AppleTokens
import com.nexamusic.music.utils.ModulePlaybackResolver
import com.nexamusic.music.utils.dataStore
import com.nexamusic.music.utils.rememberPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.json.JSONArray

private val moduleSourceJson = Json { ignoreUnknownKeys = true; explicitNulls = false }
private val moduleListSerializer = ListSerializer(SpineModule.serializer())

private fun parseStringList(raw: String): List<String> = runCatching {
    val arr = JSONArray(raw)
    buildList(arr.length()) {
        for (i in 0 until arr.length()) {
            arr.optString(i, "").trim().takeIf { it.isNotEmpty() }?.let(::add)
        }
    }.distinct()
}.getOrDefault(emptyList())

private fun decodeModules(raw: String): List<SpineModule> = runCatching {
    moduleSourceJson.decodeFromString(moduleListSerializer, raw)
        .filter { it.id.isNotBlank() }
        .distinctBy { it.id }
}.getOrDefault(emptyList())

private fun normalizeSourceUrl(raw: String): String {
    val trimmed = raw.trim().trimEnd('/')
    if (trimmed.isEmpty()) return ""
    return if ("://" in trimmed) trimmed else "https://$trimmed"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleSourceScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val moduleManager = remember { ModuleManager.shared }

    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            ModuleManager.cacheDir = context.filesDir.resolve("module-scripts")
        }
    }

    val sourceStatus = remember { mutableStateMapOf<String, Pair<String, Boolean>>() }
    val checkingSources = remember { mutableStateMapOf<String, Boolean>() }

    val (sourcesJson, _) = rememberPreference(ModuleSourcesKey, defaultValue = "[]")
    val (enabledJson, _) = rememberPreference(EnabledModulesKey, defaultValue = "[]")
    val (fetchedModulesJson, _) = rememberPreference(FetchedModulesKey, defaultValue = "[]")

    val sourceUrls by produceState(initialValue = emptyList(), key1 = sourcesJson) {
        value = withContext(Dispatchers.Default) { parseStringList(sourcesJson) }
    }
    val enabledOrder by produceState(initialValue = emptyList(), key1 = enabledJson) {
        value = withContext(Dispatchers.Default) { parseStringList(enabledJson) }
    }
    val fetchedModules by produceState(initialValue = emptyList(), key1 = fetchedModulesJson) {
        value = withContext(Dispatchers.Default) { decodeModules(fetchedModulesJson) }
    }

    val enabledIds = remember(enabledOrder) { enabledOrder.toSet() }
    val availableModules = remember(fetchedModules, enabledIds) {
        fetchedModules.filter { it.id.isNotBlank() && it.id !in enabledIds }.distinctBy { it.id }
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun navigateToModule(moduleId: String) {
        if (moduleId.isBlank()) return
        navController.navigate("settings/modules/${Uri.encode(moduleId)}")
    }

    fun saveEnabledOrder(order: List<String>) {
        val clean = order.filter { it.isNotBlank() }.distinct()
        scope.launch(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                prefs[EnabledModulesKey] = JSONArray(clean).toString()
            }
            ModulePlaybackResolver.clearCache()
        }
    }

    fun toggleModule(moduleId: String) {
        if (moduleId.isBlank()) return
        scope.launch(Dispatchers.IO) {
            context.dataStore.edit { prefs ->
                val current = parseStringList(prefs[EnabledModulesKey] ?: "[]")
                val updated = if (moduleId in current) current - moduleId else current + moduleId
                prefs[EnabledModulesKey] = JSONArray(updated).toString()
            }
            moduleManager.unloadModule(moduleId)
            ModulePlaybackResolver.clearCache()
        }
    }

    fun removeSource(url: String) {
        scope.launch(Dispatchers.IO) {
            val removedIds = hashSetOf<String>()
            val addonBase = runCatching { EclipseAddon.baseUrl(url) }.getOrNull()
            context.dataStore.edit { prefs ->
                val currentSources = parseStringList(prefs[ModuleSourcesKey] ?: "[]")
                val currentModules = decodeModules(prefs[FetchedModulesKey] ?: "[]")
                val currentEnabled = parseStringList(prefs[EnabledModulesKey] ?: "[]")
                currentModules.forEach { module ->
                    val fromThisSource = module.sourceUrl.trimEnd('/') == url.trimEnd('/') ||
                        (addonBase != null && module.type == EclipseAddon.TYPE && module.download.trimEnd('/') == addonBase.trimEnd('/'))
                    if (fromThisSource) removedIds.add(module.id)
                }
                prefs[ModuleSourcesKey] = JSONArray(currentSources.filterNot { it == url }).toString()
                prefs[EnabledModulesKey] = JSONArray(currentEnabled.filterNot { it in removedIds }).toString()
                prefs[FetchedModulesKey] = moduleSourceJson.encodeToString(
                    moduleListSerializer,
                    currentModules.filterNot { it.id in removedIds },
                )
            }
            removedIds.forEach(moduleManager::unloadModule)
            moduleManager.invalidateIndex(url)
            ModulePlaybackResolver.clearCache()
            withContext(Dispatchers.Main) {
                sourceStatus.remove(url)
                checkingSources.remove(url)
            }
        }
    }

    SettingsLazyPage(
        navController = navController,
        title = stringResource(R.string.module_sources),
        pageColor = AppTheme.colorScheme.background,
    ) {
        item {
            Text(
                text = "SOURCES",
                style = AppTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = AppTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp),
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(AppleTokens.CardCorner))
                    .background(AppTheme.colorScheme.surfaceContainer),
            ) {
                sourceUrls.forEachIndexed { index, url ->
                    key(url) {
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                color = AppTheme.colorScheme.outlineVariant,
                                thickness = 0.5.dp,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = url.substringAfter("://").take(40).ifBlank { url },
                                    style = AppTheme.typography.bodyLarge,
                                    color = AppTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = url,
                                    style = AppTheme.typography.bodySmall,
                                    color = AppTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                sourceStatus[url]?.let { (status, isError) ->
                                    Text(
                                        text = status,
                                        style = AppTheme.typography.bodySmall,
                                        color = if (isError) AppTheme.colorScheme.error else AppTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            TextButton(
                                enabled = checkingSources[url] != true,
                                onClick = {
                                    scope.launch {
                                        checkingSources[url] = true
                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                withTimeoutOrNull(18_000L) {
                                                    moduleManager.fetchIndex(url, refresh = true)
                                                } ?: Result.failure(IllegalStateException("Timed out reaching source"))
                                            }
                                            sourceStatus[url] = result.fold(
                                                onSuccess = {
                                                    if (it.isEmpty()) context.getString(R.string.module_source_empty) to true
                                                    else context.getString(R.string.module_source_available, it.size) to false
                                                },
                                                onFailure = { err ->
                                                    (err.message?.take(80) ?: context.getString(R.string.module_check_failed)) to true
                                                },
                                            )
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (e: Exception) {
                                            sourceStatus[url] = (e.message?.take(80) ?: context.getString(R.string.module_check_failed)) to true
                                        } finally {
                                            checkingSources[url] = false
                                        }
                                    }
                                },
                            ) {
                                if (checkingSources[url] == true) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(stringResource(R.string.module_check))
                                }
                            }
                            IconButton(
                                onClick = { removeSource(url) },
                                onLongClick = { removeSource(url) },
                            ) {
                                SymbolIcon(
                                    symbol = sf("xmark"),
                                    contentDescription = stringResource(R.string.remove),
                                    size = 18.dp,
                                    tint = AppTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                if (sourceUrls.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        color = AppTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAddDialog = true }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SymbolIcon(symbol = sf("plus"), contentDescription = null, size = 20.dp, tint = AppTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.add_source),
                        style = AppTheme.typography.bodyLarge,
                        color = AppTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (sourceUrls.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                TextButton(
                    onClick = {
                        scope.launch {
                            isRefreshing = true
                            errorMessage = null
                            try {
                                val urlsSnapshot = sourceUrls.toList()
                                val results = withContext(Dispatchers.IO) {
                                    coroutineScope {
                                        urlsSnapshot.map { url ->
                                            async {
                                                val res = withTimeoutOrNull(18_000L) {
                                                    moduleManager.fetchIndex(url, refresh = true)
                                                } ?: Result.failure(IllegalStateException("Timed out reaching source"))
                                                url to res
                                            }
                                        }.awaitAll()
                                    }
                                }
                                val allModules = results.flatMap { (url, result) ->
                                    sourceStatus[url] = result.fold(
                                        onSuccess = {
                                            if (it.isEmpty()) context.getString(R.string.module_source_empty) to true
                                            else context.getString(R.string.module_source_available, it.size) to false
                                        },
                                        onFailure = { err ->
                                            (err.message?.take(80) ?: context.getString(R.string.module_check_failed)) to true
                                        },
                                    )
                                    result.getOrNull().orEmpty()
                                }
                                val hadFailure = results.any { it.second.isFailure }
                                if (hadFailure) {
                                    errorMessage = context.getString(R.string.module_refresh_partial)
                                }
                                withContext(Dispatchers.IO) {
                                    context.dataStore.edit { prefs ->
                                        val existing = if (hadFailure) {
                                            decodeModules(prefs[FetchedModulesKey] ?: "[]")
                                        } else {
                                            emptyList()
                                        }
                                        val merged = (allModules + existing)
                                            .filter { it.id.isNotBlank() }
                                            .distinctBy { it.id }
                                        prefs[FetchedModulesKey] = moduleSourceJson.encodeToString(moduleListSerializer, merged)
                                    }
                                    ModulePlaybackResolver.clearCache()
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (e: Exception) {
                                errorMessage = e.message ?: context.getString(R.string.module_check_failed)
                            } finally {
                                isRefreshing = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    enabled = !isRefreshing,
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.module_refreshing))
                    } else {
                        Text(stringResource(R.string.fetch_modules))
                    }
                }
            }
        }

        errorMessage?.let { message ->
            item {
                Text(
                    text = message,
                    color = AppTheme.colorScheme.error,
                    style = AppTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }

        if (enabledOrder.isNotEmpty()) {
            item {
                Text(
                    text = "ENABLED — DRAG TO SET PRIORITY",
                    style = AppTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                )
            }
            item {
                val modulesById = remember(fetchedModules) { fetchedModules.associateBy { it.id } }
                EnabledModulesPriorityList(
                    enabledOrder = enabledOrder,
                    modulesById = modulesById,
                    onReorder = ::saveEnabledOrder,
                    onDisable = ::toggleModule,
                    onClick = ::navigateToModule,
                )
            }
        }

        if (availableModules.isNotEmpty()) {
            item {
                Text(
                    text = "AVAILABLE MODULES",
                    style = AppTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                )
            }

            items(availableModules, key = { it.id }) { module ->
                ModuleItem(
                    module = module,
                    isEnabled = false,
                    onToggle = { toggleModule(module.id) },
                    onClick = { navigateToModule(module.id) },
                )
            }
        }

        if (fetchedModules.isEmpty() && !isRefreshing && sourceUrls.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.no_modules_found),
                    style = AppTheme.typography.bodyMedium,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                )
            }
        }

        item {
            Spacer(Modifier.height(80.dp))
        }
    }

    if (showAddDialog) {
        var urlInput by remember { mutableStateOf("") }
        var isAdding by remember { mutableStateOf(false) }
        var dialogError by remember { mutableStateOf<String?>(null) }
        var addJob by remember { mutableStateOf<Job?>(null) }

        fun closeDialog() {
            addJob?.cancel()
            addJob = null
            isAdding = false
            dialogError = null
            showAddDialog = false
        }

        AlertDialog(
            onDismissRequest = { closeDialog() },
            title = { Text(stringResource(R.string.add_module_source)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.add_module_source_desc),
                        style = AppTheme.typography.bodyMedium,
                        color = AppTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    dialogError?.let {
                        Text(
                            text = it,
                            color = AppTheme.colorScheme.error,
                            style = AppTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            if (dialogError != null) dialogError = null
                        },
                        enabled = !isAdding,
                        singleLine = true,
                        label = { Text(stringResource(R.string.source_url)) },
                        placeholder = { Text("https://example.com/index.json") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (isAdding) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Checking source…",
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = normalizeSourceUrl(urlInput)
                        when {
                            url.isBlank() -> {
                                dialogError = "Please enter a valid source URL"
                            }
                            !EclipseAddon.isAllowedUrl(url) -> {
                                dialogError = "Source URL must use HTTPS"
                            }
                            sourceUrls.any { it.equals(url, ignoreCase = true) } -> {
                                dialogError = "This source is already added"
                            }
                            else -> {
                                addJob = scope.launch {
                                    isAdding = true
                                    dialogError = null
                                    try {
                                        val modules = withContext(Dispatchers.IO) {
                                            ModuleManager.cacheDir = context.filesDir.resolve("module-scripts")
                                            withTimeoutOrNull(20_000L) {
                                                moduleManager.fetchIndex(url, refresh = true)
                                            } ?: Result.failure(IllegalStateException("Timed out reaching this source"))
                                        }.getOrThrow()

                                        val validModules = modules.filter { it.id.isNotBlank() }.distinctBy { it.id }
                                        require(validModules.isNotEmpty()) { "No addons or modules found at that URL" }

                                        withContext(Dispatchers.IO) {
                                            context.dataStore.edit { prefs ->
                                                val existingSources = parseStringList(prefs[ModuleSourcesKey] ?: "[]")
                                                val existingModules = decodeModules(prefs[FetchedModulesKey] ?: "[]")
                                                val existingEnabled = parseStringList(prefs[EnabledModulesKey] ?: "[]")
                                                val existingIds = existingModules.mapTo(HashSet()) { it.id }
                                                val brandNewIds = validModules.map { it.id }.filterNot { it in existingIds }

                                                prefs[ModuleSourcesKey] = JSONArray((existingSources + url).distinct()).toString()
                                                prefs[FetchedModulesKey] = moduleSourceJson.encodeToString(
                                                    moduleListSerializer,
                                                    (validModules + existingModules).distinctBy { it.id },
                                                )
                                                prefs[EnabledModulesKey] = JSONArray((existingEnabled + brandNewIds).distinct()).toString()
                                            }
                                            ModulePlaybackResolver.clearCache()
                                        }
                                        sourceStatus[url] = context.getString(R.string.module_source_available, validModules.size) to false
                                        showAddDialog = false
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (error: Exception) {
                                        dialogError = error.message?.take(140) ?: "Unable to add this source"
                                    } finally {
                                        isAdding = false
                                        addJob = null
                                    }
                                }
                            }
                        }
                    },
                    enabled = urlInput.isNotBlank() && !isAdding,
                ) {
                    Text(stringResource(R.string.add_source))
                }
            },
            dismissButton = {
                TextButton(onClick = { closeDialog() }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun EnabledModulesPriorityList(
    enabledOrder: List<String>,
    modulesById: Map<String, SpineModule>,
    onReorder: (List<String>) -> Unit,
    onDisable: (String) -> Unit,
    onClick: (String) -> Unit,
) {
    val density = LocalDensity.current
    val rowHeight = 64.dp
    val rowHeightPx = with(density) { rowHeight.toPx() }

    val cleanEnabled = remember(enabledOrder) { enabledOrder.filter { it.isNotBlank() }.distinct() }
    var order by remember { mutableStateOf(cleanEnabled) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(cleanEnabled, draggingId) {
        if (draggingId == null) {
            order = cleanEnabled
        }
    }

    val visibleOrder = remember(order, modulesById) { order.filter { modulesById.containsKey(it) } }
    if (visibleOrder.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(AppleTokens.CardCorner))
            .background(AppTheme.colorScheme.surfaceContainer),
    ) {
        visibleOrder.forEachIndexed { index, moduleId ->
            key(moduleId) {
                val module = modulesById[moduleId]
                if (module != null) {
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 64.dp),
                        color = AppTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )
                }
                val isDragging = draggingId == moduleId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffset else 0f
                            scaleX = if (isDragging) 1.01f else 1f
                            scaleY = if (isDragging) 1.01f else 1f
                        }
                        .clickable(enabled = draggingId == null) { onClick(moduleId) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${index + 1}",
                        style = AppTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = AppTheme.colorScheme.primary,
                        modifier = Modifier.width(24.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    ModuleLogo(module)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = module.name,
                            style = AppTheme.typography.bodyLarge,
                            color = AppTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = module.author.ifBlank { module.id },
                            style = AppTheme.typography.bodySmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        enabled = draggingId == null,
                        onClick = { onDisable(moduleId) },
                        onLongClick = { onDisable(moduleId) },
                    ) {
                        SymbolIcon(
                            symbol = sf("xmark"),
                            contentDescription = stringResource(R.string.remove),
                            size = 18.dp,
                            tint = AppTheme.colorScheme.error,
                        )
                    }
                    SymbolIcon(
                        symbol = sf("line.3.horizontal"),
                        contentDescription = null,
                        size = 24.dp,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .pointerInput(moduleId) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingId = moduleId
                                        dragOffset = 0f
                                    },
                                    onDragEnd = {
                                        val committed = order
                                        draggingId = null
                                        dragOffset = 0f
                                        onReorder(committed)
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffset = 0f
                                        order = cleanEnabled
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffset += dragAmount.y
                                        val vis = order.filter { modulesById.containsKey(it) }
                                        val hidden = order.filterNot { modulesById.containsKey(it) }
                                        val current = vis.indexOf(moduleId)
                                        if (current < 0) return@detectDragGestures
                                        if (dragOffset > rowHeightPx / 2 && current < vis.size - 1) {
                                            val swapped = vis.toMutableList().apply {
                                                val next = this[current + 1]
                                                this[current + 1] = this[current]
                                                this[current] = next
                                            }
                                            order = swapped + hidden
                                            dragOffset -= rowHeightPx
                                        } else if (dragOffset < -rowHeightPx / 2 && current > 0) {
                                            val swapped = vis.toMutableList().apply {
                                                val prev = this[current - 1]
                                                this[current - 1] = this[current]
                                                this[current] = prev
                                            }
                                            order = swapped + hidden
                                            dragOffset += rowHeightPx
                                        }
                                    },
                                )
                            },
                        tint = AppTheme.colorScheme.onSurfaceVariant,
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun ModuleItem(
    module: SpineModule,
    isEnabled: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(AppleTokens.CardCorner))
            .background(AppTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModuleLogo(module)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = module.name,
                    style = AppTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AppTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (module.isLossless) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "LOSSLESS",
                        style = AppTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AppTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AppTheme.colorScheme.primary.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = listOfNotNull(
                    module.author.takeIf { it.isNotBlank() },
                    module.version.takeIf { it.isNotBlank() }?.let { "v$it" },
                ).joinToString(" ").ifBlank { module.id },
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colorScheme.onSurfaceVariant,
            )
            if (module.description.isNotBlank()) {
                Text(
                    text = module.description,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (module.tags.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    module.tags.take(4).forEach { tag ->
                        Text(
                            text = tag,
                            style = AppTheme.typography.labelSmall,
                            color = AppTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AppTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        ModernSwitch(
            checked = isEnabled,
            onCheckedChange = { onToggle() },
        )
    }
}
