package com.music.spine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Hosts the searchTracks / getTrackStreamUrl contract. Reuse [shared] for playback. */
class ModuleManager {
    private val json = Json { isLenient = true; ignoreUnknownKeys = true; explicitNulls = false }
    private val indexes = SharedModuleCalls<List<SpineModule>>(10 * 60_000L)
    private val loads = SharedModuleCalls<LoadedModule>(0)
    private val searches = SharedModuleCalls<ModuleSearchResponse>(60_000L)
    private val streams = SharedModuleCalls<ModuleStreamResponse>(30_000L)
    private val liveStreams = SharedModuleCalls<ModuleStreamResponse>(0)
    private val loadedLock = Any()
    private val loadedModules = LinkedHashMap<String, LoadedModule>(16, 0.75f, true)
    private val addonManifests = ConcurrentHashMap<String, ModuleManifest>()
    private val rateLimits = ConcurrentHashMap<String, Long>()
    private val sourceFailureCooldowns = ConcurrentHashMap<String, Long>()

    data class LoadedModule(
        val module: SpineModule,
        val jsCode: String,
        val baseUrl: String,
        val engineId: String,
        val manifest: ModuleManifest = ModuleManifest(),
    )

    suspend fun fetchIndex(sourceUrl: String, refresh: Boolean = false): Result<List<SpineModule>> {
        val cleanUrl = sourceUrl.trim().trimEnd('/')
        if (refresh) {
            indexes.remove(cleanUrl)
            sourceFailureCooldowns.remove(cleanUrl)
        } else {
            val cooldownUntil = sourceFailureCooldowns[cleanUrl] ?: 0L
            if (cooldownUntil > System.currentTimeMillis()) {
                return Result.failure(IllegalStateException("Source temporarily unavailable; retrying shortly"))
            }
        }
        return indexes.get(cleanUrl) {
            catching {
                require(EclipseAddon.isAllowedUrl(cleanUrl)) { "Module index must use HTTPS" }
                val uriPath = runCatching { URI(cleanUrl).path.orEmpty() }.getOrDefault("")
                val looksJson = uriPath.endsWith(".json", ignoreCase = true)
                var resolvedSource = cleanUrl
                var body = try {
                    download(resolvedSource, ModuleSandboxPolicy.MAX_INDEX_BYTES)
                } catch (error: Exception) {
                    if (error is CancellationException || looksJson) throw error
                    resolvedSource = appendManifestPath(cleanUrl)
                    download(resolvedSource, ModuleSandboxPolicy.MAX_INDEX_BYTES)
                }
                if (!EclipseAddon.isManifest(json, body) && !looksJson && !body.trimStart().startsWith("{")) {
                    resolvedSource = appendManifestPath(cleanUrl)
                    body = download(resolvedSource, ModuleSandboxPolicy.MAX_INDEX_BYTES)
                }
                if (EclipseAddon.isManifest(json, body)) {
                    val module = EclipseAddon.toModule(json, resolvedSource, body).copy(sourceUrl = cleanUrl)
                    addonManifests[module.download] = EclipseAddon.moduleManifest(json, body)
                    sourceFailureCooldowns.remove(cleanUrl)
                    return@catching listOf(module)
                }
                val modules = ModuleIndex.parseModules(json, body).map { module ->
                    fun imageUrl(value: String?): String? = value?.takeIf(String::isNotBlank)?.let {
                        safeResolveUrl(cleanUrl, it)
                    }
                    module.copy(
                        download = safeResolveUrl(cleanUrl, module.download),
                        logo = imageUrl(module.logo),
                        icon = imageUrl(module.icon),
                        sourceUrl = cleanUrl,
                    )
                }
                sourceFailureCooldowns.remove(cleanUrl)
                modules
            }.onFailure { error ->
                if (error !is CancellationException) {
                    sourceFailureCooldowns[cleanUrl] = System.currentTimeMillis() + FAILED_SOURCE_COOLDOWN_MS
                }
            }
        }
    }

    suspend fun loadModule(
        module: SpineModule,
        resolveBaseUrl: suspend (String) -> String = { it },
    ): Result<LoadedModule> = catching {
        if (module.type == EclipseAddon.TYPE) {
            val manifest = addonManifests[module.download]
                ?: EclipseAddon.moduleManifest(
                    json,
                    download(appendManifestPath(module.download), ModuleSandboxPolicy.MAX_INDEX_BYTES),
                ).also { addonManifests[module.download] = it }
            return@catching LoadedModule(
                module = module,
                jsCode = "",
                baseUrl = module.download,
                engineId = digest("eclipse|${module.download}|${module.version}"),
                manifest = manifest,
            )
        }
        val downloadUrl = if (module.download.startsWith("https://", ignoreCase = true) ||
            module.download.startsWith("http://", ignoreCase = true)
        ) {
            module.download
        } else {
            val base = resolveBaseUrl(module.download).trimEnd('/') + "/"
            safeResolveUrl(base, module.download)
        }
        require(EclipseAddon.isAllowedUrl(downloadUrl)) { "Module download must use HTTPS" }
        val engineId = digest("$downloadUrl|${module.version}|${module.code}|${module.lastUpdated}")
        synchronized(loadedLock) { loadedModules[engineId] }?.let { loaded ->
            if (QuickJsExecutor.isLoaded(engineId)) {
                val current = if (loaded.module == module) loaded else loaded.copy(module = module)
                synchronized(loadedLock) { loadedModules[engineId] = current }
                return@catching current
            }
        }
        loads.get(engineId) {
            catching {
                val cached = synchronized(loadedLock) { loadedModules[engineId] }
                val sourceFile = cacheDir?.resolve("$engineId.js")
                val source = cached?.jsCode
                    ?: readCachedSource(sourceFile)
                    ?: download(downloadUrl, ModuleSandboxPolicy.MAX_MODULE_BYTES)
                val baseUrl = downloadUrl.substringBeforeLast('/')
                val result = QuickJsExecutor.loadModule(engineId, source, baseUrl)
                if (result.isFailure) {
                    withContext(Dispatchers.IO) { runCatching { sourceFile?.delete() } }
                    synchronized(loadedLock) { loadedModules.remove(engineId) }
                }
                val manifest = runCatching {
                    json.decodeFromString<ModuleManifest>(result.getOrThrow())
                }.getOrDefault(ModuleManifest())
                val loaded = LoadedModule(module, source, baseUrl, engineId, manifest)
                if (cached == null) writeCachedSource(sourceFile, source)
                var evictedKey: String? = null
                synchronized(loadedLock) {
                    if (loadedModules.size >= 32 && !loadedModules.containsKey(engineId)) {
                        evictedKey = loadedModules.keys.firstOrNull()
                        evictedKey?.let(loadedModules::remove)
                    }
                    loadedModules[engineId] = loaded
                }
                evictedKey?.let(QuickJsExecutor::unload)
                loaded
            }
        }.getOrThrow()
    }

    suspend fun searchTracks(
        loaded: LoadedModule,
        query: String,
        limit: Int = 50,
        settings: Map<String, String> = emptyMap(),
    ): Result<ModuleSearchResponse> {
        val context = contextArg(settings)
        return searches.get(keyOf(loaded.engineId, query, limit.toString(), context)) {
            catching {
                if (loaded.module.type == EclipseAddon.TYPE) {
                    EclipseAddon.parseSearch(
                        json,
                        download(
                            EclipseAddon.searchUrl(
                                loaded.baseUrl,
                                query,
                                EclipseAddon.parameters(loaded.manifest, settings),
                            ),
                            ModuleSandboxPolicy.MAX_RESPONSE_BYTES,
                        ),
                        limit,
                    )
                } else {
                    val raw = call(
                        loaded,
                        "searchTracks",
                        listOf(JsLiteral.encode(query), limit.toString(), context),
                    )
                    json.decodeFromString<ModuleSearchResponse>(raw)
                }
            }
        }
    }

    suspend fun getStreamUrl(
        loaded: LoadedModule,
        trackId: String,
        settings: Map<String, String> = emptyMap(),
        quality: String = settings["quality"].orEmpty(),
    ): Result<ModuleStreamResponse> {
        val context = contextArg(settings)
        val calls = if (loaded.manifest.noStreamCache) liveStreams else streams
        return calls.get(keyOf(loaded.engineId, trackId, quality, context)) {
            catching {
                if (loaded.module.type == EclipseAddon.TYPE) {
                    EclipseAddon.parseStream(
                        json,
                        trackId,
                        download(
                            EclipseAddon.streamUrl(
                                loaded.baseUrl,
                                trackId,
                                EclipseAddon.parameters(loaded.manifest, settings, quality),
                            ),
                            ModuleSandboxPolicy.MAX_RESPONSE_BYTES,
                        ),
                    )
                } else {
                    val raw = call(
                        loaded,
                        "getTrackStreamUrl",
                        listOf(JsLiteral.encode(trackId), JsLiteral.encode(quality), context),
                    )
                    json.decodeFromString<ModuleStreamResponse>(raw)
                }
            }
        }
    }

    private suspend fun call(loaded: LoadedModule, export: String, args: List<String>): String {
        QuickJsExecutor.loadModule(loaded.engineId, loaded.jsCode, loaded.baseUrl).getOrThrow()
        val first = QuickJsExecutor.callExport(loaded.engineId, export, args)
        if (first.isSuccess) return first.getOrThrow()
        val msg = first.exceptionOrNull()?.message.orEmpty()
        // If the engine was evicted right between loadModule and callExport, reload once and retry.
        if (msg.contains("not loaded", ignoreCase = true)) {
            QuickJsExecutor.loadModule(loaded.engineId, loaded.jsCode, loaded.baseUrl).getOrThrow()
            return QuickJsExecutor.callExport(loaded.engineId, export, args).getOrThrow()
        }
        throw first.exceptionOrNull() ?: IllegalStateException("Module call failed")
    }

    private suspend fun readCachedSource(file: File?): String? = withContext(Dispatchers.IO) {
        runCatching { file?.takeIf { it.isFile && it.length() in 1..ModuleSandboxPolicy.MAX_MODULE_BYTES }?.readText() }
            .getOrNull()
    }

    private suspend fun writeCachedSource(file: File?, source: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                file?.parentFile?.mkdirs()
                file?.writeText(source)
                file?.parentFile?.listFiles()
                    ?.filter { it.extension == "js" }
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(64)
                    ?.forEach { runCatching { it.delete() } }
            }
        }
    }

    fun invalidateIndex(sourceUrl: String) {
        val clean = sourceUrl.trim().trimEnd('/')
        indexes.remove(clean)
        sourceFailureCooldowns.remove(clean)
        runCatching { addonManifests.remove(EclipseAddon.baseUrl(clean)) }
    }

    fun unloadModule(moduleId: String) {
        val engineIds = synchronized(loadedLock) {
            val matching = loadedModules.entries.filter { it.value.module.id == moduleId }.map { it.key }
            matching.forEach(loadedModules::remove)
            matching
        }
        engineIds.forEach { key ->
            loads.remove(key)
            QuickJsExecutor.unload(key)
            val prefix = "${key.length}:$key|"
            searches.removeWhere { it.startsWith(prefix) }
            streams.removeWhere { it.startsWith(prefix) }
            liveStreams.removeWhere { it.startsWith(prefix) }
        }
    }

    fun unloadAll() {
        val keys = synchronized(loadedLock) {
            loadedModules.keys.toList().also { loadedModules.clear() }
        }
        keys.forEach(QuickJsExecutor::unload)
        addonManifests.clear()
        indexes.clear()
        loads.clear()
        searches.clear()
        streams.clear()
        liveStreams.clear()
        sourceFailureCooldowns.clear()
    }

    private suspend fun download(url: String, maxBytes: Long): String = withContext(Dispatchers.IO) {
        var currentUrl = url.trim()
        repeat(ModuleSandboxPolicy.MAX_REDIRECTS + 1) {
            require(EclipseAddon.isAllowedUrl(currentUrl)) { "Source URL must use HTTPS" }
            val uri = runCatching { URI(currentUrl) }.getOrNull()
                ?: throw IllegalArgumentException("Invalid source URL")
            val origin = "${uri.scheme}://${uri.authority}"
            val waitMs = (rateLimits[origin] ?: 0L) - System.currentTimeMillis()
            require(waitMs <= 0L) {
                "This source is rate limited. Try again in ${(waitMs + 999) / 1000} seconds"
            }
            val request = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()
            val (code, redirectTarget, body, retryAfterHeader) = suspendCancellableCoroutine<FetchResult> { cont ->
                val call = httpClient.newCall(request)
                cont.invokeOnCancellation { call.cancel() }
                call.enqueue(object : Callback {
                    override fun onFailure(call: Call, error: IOException) {
                        if (cont.isActive) cont.resumeWithException(error)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        try {
                            response.use { resp ->
                                if (resp.code in 300..399) {
                                    val next = resp.header("Location")?.let { resp.request.url.resolve(it)?.toString() }
                                    if (cont.isActive) {
                                        cont.resume(FetchResult(resp.code, next, "", null))
                                    }
                                    return
                                }
                                val respBody = resp.body
                                if (respBody == null) {
                                    if (cont.isActive) cont.resume(FetchResult(resp.code, null, "", resp.header("Retry-After")))
                                    return
                                }
                                if (respBody.contentLength() > maxBytes) {
                                    throw IOException("Response exceeded size limit")
                                }
                                val text = respBody.byteStream().use { readBounded(it, maxBytes) }.toString(Charsets.UTF_8)
                                if (cont.isActive) {
                                    cont.resume(FetchResult(resp.code, null, text, resp.header("Retry-After")))
                                }
                            }
                        } catch (error: Exception) {
                            if (cont.isActive) cont.resumeWithException(error)
                        }
                    }
                })
            }
            if (code in 300..399) {
                currentUrl = redirectTarget ?: error("Source redirected without a usable Location")
                return@repeat
            }
            if (code == 429) {
                val retrySeconds = retryAfterHeader?.toLongOrNull()?.coerceIn(1, 300) ?: 5L
                rateLimits[origin] = System.currentTimeMillis() + retrySeconds * 1000
                error("This source is rate limited. Try again in $retrySeconds seconds")
            }
            if (code !in 200..299) {
                val reason = runCatching {
                    json.decodeFromString(JsonObject.serializer(), body)["error"]
                        ?.let { (it as? JsonPrimitive)?.content }
                }.getOrNull()
                error(reason ?: "Source request failed: HTTP $code")
            }
            return@withContext body
        }
        error("Source followed too many redirects")
    }

    private data class FetchResult(
        val code: Int,
        val redirectUrl: String?,
        val body: String,
        val retryAfter: String?,
    )

    private fun appendManifestPath(url: String): String {
        val base = url.substringBefore('?').trimEnd('/')
        val query = if ('?' in url) "?" + url.substringAfter('?') else ""
        return if (base.endsWith("/manifest.json", ignoreCase = true)) "$base$query"
        else "$base/manifest.json$query"
    }

    private suspend fun <T> catching(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        val shared by lazy { ModuleManager() }
        @Volatile var cacheDir: File? = null
        /** Eclipse addons require `NexaMusic/<app-version>`, supplied by the app at startup. */
        @Volatile var userAgent: String = "NexaMusic"
        private const val FAILED_SOURCE_COOLDOWN_MS = 30_000L

        private val httpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .callTimeout(18, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        }

        internal fun contextArg(settings: Map<String, String>): String = buildJsonObject {
            putJsonObject("settings") {
                settings.toSortedMap().forEach { (key, value) ->
                    putJsonObject(key) { put("value", value) }
                }
            }
        }.toString()

        private fun keyOf(vararg parts: String) = parts.joinToString("|") { "${it.length}:$it" }
        private fun digest(value: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
            val digits = "0123456789abcdef"
            return buildString(bytes.size * 2) {
                for (byte in bytes) {
                    val v = byte.toInt() and 0xff
                    append(digits[v ushr 4])
                    append(digits[v and 0x0f])
                }
            }
        }
    }
}
