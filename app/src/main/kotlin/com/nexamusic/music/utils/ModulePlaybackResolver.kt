package com.nexamusic.music.utils

import android.media.MediaCodecList
import com.nexamusic.music.constants.AudioQuality
import com.music.spine.ModuleManager
import com.music.spine.ModuleSearchResult
import com.music.spine.ModuleStreamResponse
import com.music.spine.SpineModule
import com.music.innertube.models.response.PlayerResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import timber.log.Timber
import java.net.URI
import java.util.Locale

/** Bounded concurrent module lookup; strict track matching prevents mismatched audio. */
internal object ModulePlaybackResolver {
    data class Match(
        val module: SpineModule,
        val track: ModuleSearchResult,
        val stream: ModuleStreamResponse,
        val mimeType: String,
        val lossless: Boolean,
        val atmos: Boolean,
        val priority: Int,
    )

    private data class LookupRequest(
        val enabledOrder: List<String>,
        val priorityById: Map<String, Int>,
        val settings: Map<String, Map<String, String>>,
        val target: ModuleTrackMatcher.Target,
        val queries: List<String>,
        val audioQuality: AudioQuality,
        val allowLossless: Boolean,
        val forceSelectedQuality: Boolean,
    )

    private val supportsAtmos by lazy {
        runCatching {
            MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos.any { codec ->
                !codec.isEncoder && codec.supportedTypes.any { it.contains("eac3", true) }
            }
        }.getOrDefault(false)
    }

    private data class CachedMatch(val match: Match, val expiresAtMs: Long)
    private val lookupCache = object : LinkedHashMap<String, CachedMatch>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedMatch>): Boolean = size > 64
    }
    private const val DEFAULT_CACHE_TTL_MS = 60_000L
    private const val EXPIRY_SAFETY_MARGIN_MS = 15_000L

    private val gate = Semaphore(3)

    fun clearCache() {
        synchronized(lookupCache) { lookupCache.clear() }
    }

    suspend fun resolve(
        sourceUrls: List<String>,
        enabledOrder: List<String>,
        settings: Map<String, Map<String, String>>,
        title: String,
        artists: List<String>,
        duration: Int?,
        query: String,
        audioQuality: AudioQuality,
        allowLossless: Boolean,
        forceSelectedQuality: Boolean,
        album: String? = null,
        isVideo: Boolean = false,
    ): Match? {
        val cleanSources = sourceUrls.map { it.trim().trimEnd('/') }.filter { it.isNotBlank() }.distinct()
        val cleanOrder = enabledOrder.filter { it.isNotBlank() }.distinct()
        if (cleanSources.isEmpty() || cleanOrder.isEmpty() || title.isBlank()) return null

        val target = ModuleTrackMatcher.Target(
            title = title,
            artists = artists,
            durationSec = duration?.takeIf { it > 0 },
            album = album?.takeIf { it.isNotBlank() },
            isVideo = isVideo,
        )
        val smartQueries = (ModuleTrackMatcher.queries(target) + listOf(query.trim()))
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)

        val cacheKey = buildString {
            append(title.lowercase(Locale.ROOT)).append('|')
            append(artists.joinToString(",").lowercase(Locale.ROOT)).append('|')
            append(duration ?: -1).append('|')
            append(album.orEmpty().lowercase(Locale.ROOT)).append('|')
            append(cleanSources.sorted().joinToString(",")).append('|')
            append(cleanOrder.joinToString(",")).append('|')
            append(audioQuality.name).append('|')
            append(allowLossless).append('|')
            append(forceSelectedQuality).append('|')
            append(isVideo)
        }
        val nowMs = System.currentTimeMillis()
        synchronized(lookupCache) {
            lookupCache[cacheKey]?.let { cached ->
                if (nowMs < cached.expiresAtMs) return cached.match
                lookupCache.remove(cacheKey)
            }
        }

        val priorityById = cleanOrder.withIndex().associate { it.value to it.index }
        val resolved = withTimeoutOrNull(14_000L) {
            supervisorScope {
                val request = LookupRequest(
                    enabledOrder = cleanOrder,
                    priorityById = priorityById,
                    settings = settings,
                    target = target,
                    queries = smartQueries,
                    audioQuality = audioQuality,
                    allowLossless = allowLossless,
                    forceSelectedQuality = forceSelectedQuality,
                )
                val deadline = System.nanoTime() / 1_000_000 + 14_000L
                val answers = Channel<Match>(Channel.UNLIMITED)
                val jobs = cleanSources.map { source ->
                    launch(Dispatchers.IO) {
                        val modules = ModuleManager.shared.fetchIndex(source).getOrNull().orEmpty()
                            .filter { it.id in priorityById }
                            .sortedBy { priorityById[it.id] ?: Int.MAX_VALUE }
                        supervisorScope {
                            modules.forEach { module ->
                                launch {
                                    try {
                                        val match = gate.withPermit { findModuleMatch(module, source, request) }
                                        if (match != null) answers.send(match)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Timber.tag("ModulePlayback").w("Module %s failed: %s", module.id, e.message)
                                    }
                                }
                            }
                        }
                    }
                }
                val completion = launch { jobs.joinAll(); answers.close() }
                try {
                    val first = answers.receiveCatching().getOrNull() ?: return@supervisorScope null
                    val firstIsHiFi = first.lossless || first.atmos
                    if (firstIsHiFi && first.priority == 0) return@supervisorScope first
                    val candidates = mutableListOf(first)
                    val graceMs = if (firstIsHiFi) 400L else 900L
                    val grace = minOf(graceMs, deadline - System.nanoTime() / 1_000_000 - 20L)
                    if (grace > 0) withTimeoutOrNull(grace) {
                        for (answer in answers) {
                            candidates.add(answer)
                            if ((answer.lossless || answer.atmos) && answer.priority == 0) break
                        }
                    }
                    candidates.minWithOrNull(
                        compareByDescending<Match> { it.lossless || it.atmos }
                            .thenBy { it.priority },
                    )
                } finally {
                    jobs.forEach { it.cancel() }
                    completion.cancel()
                    answers.cancel()
                }
            }
        }
        if (resolved != null) {
            val storedAt = System.currentTimeMillis()
            val streamExpiryMs = resolved.stream.expiresAt?.let { it * 1000L - EXPIRY_SAFETY_MARGIN_MS }
            val expiresAt = if (streamExpiryMs != null) {
                minOf(storedAt + DEFAULT_CACHE_TTL_MS, streamExpiryMs)
            } else {
                storedAt + DEFAULT_CACHE_TTL_MS
            }
            if (expiresAt > storedAt) {
                synchronized(lookupCache) {
                    lookupCache[cacheKey] = CachedMatch(resolved, expiresAt)
                }
            }
        }
        return resolved
    }

    private suspend fun findModuleMatch(
        module: SpineModule,
        source: String,
        request: LookupRequest,
    ): Match? {
        val loaded = ModuleManager.shared.loadModule(module) { source.substringBeforeLast('/') }
            .getOrElse { e ->
                Timber.tag("ModulePlayback").w("Load failed for %s: %s", module.id, e.message)
                return null
            }
        val moduleSettings = request.settings[module.id]
        val configured = loaded.manifest.defaults + moduleSettings.orEmpty().filterValues { it.isNotBlank() }
        val selected = selectedQuality(
            audioQuality = request.audioQuality,
            forceSelectedQuality = request.forceSelectedQuality,
            allowLossless = request.allowLossless,
            moduleSettings = moduleSettings,
        )
        val wanted = qualityForDevice(loaded, compatibleQuality(loaded, selected), supportsAtmos)
        fun settingsFor(tier: String) = configured + mapOf(
            "quality" to tier,
            "fallbackMode" to if (tierIsLossless(tier)) "strict" else "flexible",
            "dolbyAtmos" to (wantsAtmos(tier) && supportsAtmos && !request.forceSelectedQuality).toString(),
        )

        val candidates = findCandidates(
            loaded = loaded,
            queries = request.queries,
            target = request.target,
            settings = settingsFor(wanted),
        )
        if (candidates.isEmpty()) return null

        val losslessUpgradeTier = if (
            request.allowLossless && !request.forceSelectedQuality &&
            request.audioQuality != AudioQuality.LOW && !tierIsLossless(wanted)
        ) {
            listOf(compatibleQuality(loaded, "LOSSLESS"))
        } else {
            emptyList()
        }
        val tiers = (losslessUpgradeTier +
            listOf(wanted) +
            (if (wantsAtmos(wanted)) listOf(stereoQuality(loaded)) else emptyList()) +
            (if (wanted != "LOW") listOf("HIGH") else emptyList())).distinct()
        val priority = request.priorityById[module.id] ?: Int.MAX_VALUE

        for (track in candidates) {
            for (tier in tiers) {
                val stream = ModuleManager.shared.getStreamUrl(
                    loaded, track.id, settingsFor(tier), hostTier(tier),
                ).getOrNull() ?: continue
                val url = stream.streamUrl?.takeIf(::validUrl) ?: continue
                val mime = mimeType(stream, track, url)
                val atmos = isAtmos(stream, mime)
                if (atmos && (!supportsAtmos || request.forceSelectedQuality)) continue

                val lossless = mime.contains("flac", true) || mime.contains("alac", true) || mime.contains("wav", true)
                if (lossless && (!request.allowLossless || request.forceSelectedQuality)) continue
                if (tierIsLossless(tier) && !lossless) continue
                if (wantsAtmos(tier) && !atmos) continue

                return Match(
                    module = module,
                    track = track,
                    stream = stream,
                    mimeType = mime,
                    lossless = lossless,
                    atmos = atmos,
                    priority = priority,
                )
            }

            val directUrl = track.streamUrl?.takeIf(::validUrl) ?: continue
            val directStream = ModuleStreamResponse(
                streamUrl = directUrl,
                track = com.music.spine.ModuleStreamTrack(
                    id = track.id,
                    format = track.format,
                    audioQuality = track.audioQuality,
                ),
            )
            val mime = mimeType(directStream, track, directUrl)
            val atmos = isAtmos(directStream, mime)
            val lossless = mime.contains("flac", true) || mime.contains("alac", true) || mime.contains("wav", true)
            if (atmos && (!supportsAtmos || request.forceSelectedQuality)) continue
            if (lossless && (!request.allowLossless || request.forceSelectedQuality)) continue
            return Match(
                module = module,
                track = track,
                stream = directStream,
                mimeType = mime,
                lossless = lossless,
                atmos = atmos,
                priority = priority,
            )
        }
        return null
    }

    private fun tierIsLossless(quality: String): Boolean = quality.uppercase(Locale.ROOT).let {
        it.contains("LOSSLESS") || it.contains("HIRES") || it.contains("HI_RES") ||
            it.contains("FLAC") || it == "CD"
    }

    private fun selectedQuality(
        audioQuality: AudioQuality,
        forceSelectedQuality: Boolean,
        allowLossless: Boolean,
        moduleSettings: Map<String, String>?,
    ): String {
        if (forceSelectedQuality || !allowLossless) {
            return if (audioQuality == AudioQuality.LOW) "LOW" else "HIGH"
        }
        moduleSettings?.get("quality")?.takeIf { it.isNotBlank() }?.let { return it }
        if (audioQuality == AudioQuality.LOW) return "LOW"
        return "LOSSLESS"
    }

    private suspend fun findCandidates(
        loaded: ModuleManager.LoadedModule,
        queries: List<String>,
        target: ModuleTrackMatcher.Target,
        settings: Map<String, String>,
    ): List<ModuleSearchResult> {
        val seenIds = HashSet<String>()
        val collected = mutableListOf<ModuleSearchResult>()

        for (query in queries) {
            val tracks = ModuleManager.shared.searchTracks(loaded, query, 10, settings)
                .getOrNull()?.tracks.orEmpty()
            for (track in tracks) {
                if (track.id.isNotBlank() && seenIds.add(track.id)) {
                    collected.add(track)
                }
            }
            val matched = ModuleTrackMatcher.ranked(collected, target)
            if (matched.isNotEmpty()) {
                return resolveCollisions(matched, target).take(3)
            }
        }
        return emptyList()
    }

    private fun resolveCollisions(
        ranked: List<ModuleSearchResult>,
        target: ModuleTrackMatcher.Target,
    ): List<ModuleSearchResult> {
        if (ranked.size <= 1 || !ModuleTrackMatcher.hasConflictingAlbums(ranked, target)) {
            return ranked
        }
        // Multiple releases match with no album hint on the target: only proceed when
        // one candidate is clearly more specifically credited than the others.
        val winner = ModuleTrackMatcher.uniquelyMostCreditedCloseMatch(ranked, target)
        return if (winner != null) listOf(winner) else emptyList()
    }

    /** Rejects malformed, non-HTTP, placeholder, and doubled-origin URLs before playback. */
    internal fun validUrl(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        if (parsed.scheme !in setOf("https", "http") || parsed.host.isBlank()) return false
        val path = parsed.encodedPath
        if (path.endsWith("/undefined") || path.endsWith("/null")) return false
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd >= 0) {
            val originEnd = trimmed.indexOf('/', schemeEnd + 3)
            if (originEnd >= 0 && trimmed.indexOf(trimmed.substring(0, originEnd), originEnd) >= 0) {
                return false
            }
        }
        return true
    }

    private fun safePath(url: String): String =
        url.toHttpUrlOrNull()?.encodedPath
            ?: runCatching { URI(url).path.orEmpty() }.getOrDefault("")

    internal fun mimeType(stream: ModuleStreamResponse, track: ModuleSearchResult, url: String): String {
        stream.track?.mimeType?.takeIf { it.startsWith("audio/", true) }?.let { return it }
        stream.mimeType?.takeIf { it.startsWith("audio/", true) }?.let { return it }
        val resolved = listOfNotNull(stream.track?.format, stream.track?.codec, stream.track?.audioQuality)
        val description = (if (resolved.any { it.isNotBlank() }) resolved else listOf(track.audioQuality, track.format))
            .plus(safePath(url))
            .joinToString(" ").uppercase(Locale.ROOT)
        return when {
            "EAC3" in description || "EC-3" in description || "ATMOS" in description -> "audio/mp4; codecs=\"ec-3\""
            "ALAC" in description -> "audio/mp4; codecs=\"alac\""
            "FLAC" in description || "LOSSLESS" in description || "HIRES" in description || "HI_RES" in description || "HI-RES" in description -> "audio/flac"
            "WAV" in description || "PCM" in description -> "audio/wav"
            "OPUS" in description -> "audio/ogg; codecs=\"opus\""
            "AAC" in description || ".M4A" in description -> "audio/mp4"
            else -> "audio/mpeg"
        }
    }

    internal fun isAtmos(stream: ModuleStreamResponse, mime: String): Boolean =
        listOf(mime, stream.track?.codec, stream.track?.audioQuality).any {
            it?.let { value -> value.contains("EAC3", true) || value.contains("EC-3", true) || value.contains("ATMOS", true) } == true
        } || stream.track?.audioModes.orEmpty().any { it.contains("ATMOS", true) }

    private fun wantsAtmos(quality: String) = quality.uppercase(Locale.ROOT).let {
        it == "MAX" || it.contains("DOLBY") || it.contains("ATMOS") || it.contains("EAC3")
    }

    internal fun hostTier(quality: String) = when (quality.uppercase(Locale.ROOT)) {
        "LOW" -> "LOW"
        "HIGH" -> "HIGH"
        else -> "LOSSLESS"
    }

    private fun stereoQuality(loaded: ModuleManager.LoadedModule) = compatibleQuality(loaded, "HIRES")

    internal fun qualityForDevice(loaded: ModuleManager.LoadedModule, quality: String, supportsAtmos: Boolean) =
        if (wantsAtmos(quality) && !supportsAtmos) stereoQuality(loaded) else compatibleQuality(loaded, quality)

    private fun compatibleQuality(loaded: ModuleManager.LoadedModule, quality: String): String {
        val options = loaded.manifest.settings["quality"]?.options?.map { it.value }.orEmpty()
        if (quality in options || options.isEmpty()) return quality
        return when (quality.uppercase(Locale.ROOT)) {
            "HIRES", "HI_RES" -> listOf("HI_RES", "HIRES")
            "LOSSLESS", "CD" -> listOf("CD", "LOSSLESS")
            "EAC3_JOC", "MAX", "DOLBY_ATMOS" -> listOf("HI_RES_DOLBY", "MAX", "EAC3_JOC")
            else -> listOf(quality)
        }.firstOrNull { it in options } ?: quality
    }

    fun Match.playbackData(meta: PlayerResponse?): YTPlayerUtils.PlaybackData {
        val url = requireNotNull(stream.streamUrl)
        val path = safePath(url)
        val tier = when { atmos -> "DOLBY_ATMOS"; lossless -> "LOSSLESS"; else -> stream.track?.audioQuality ?: "HIGH" }
        val rate = stream.track?.sampleRate?.let { if (it < 1000) (it * 1000).toInt() else it.toInt() }
        val bitrate = stream.track?.bitrate?.let { if (it < 10_000) it * 1000 else it }
            ?: when { atmos -> 768_000; lossless -> 1_411_000; else -> 320_000 }
        return YTPlayerUtils.PlaybackData(
            audioConfig = meta?.playerConfig?.audioConfig,
            videoDetails = meta?.videoDetails,
            playbackTracking = meta?.playbackTracking,
            format = PlayerResponse.StreamingData.Format(
                itag = when { atmos -> 9997; lossless -> 9998; else -> 9996 },
                url = url,
                mimeType = mimeType,
                bitrate = bitrate,
                width = null,
                height = null,
                contentLength = null,
                quality = tier,
                fps = null,
                qualityLabel = null,
                averageBitrate = null,
                audioQuality = tier,
                approxDurationMs = track.duration.takeIf { it > 0 }?.let { (it * 1000L).toString() },
                audioSampleRate = rate,
                audioChannels = null,
                loudnessDb = null,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            ),
            streamUrl = url,
            streamExpiresInSeconds = stream.expiresAt?.let {
                (it - System.currentTimeMillis() / 1000 - 10).coerceIn(0L, 30L).toInt()
            } ?: 30,
            isSpineStream = true,
            isDashStream = stream.streamType.equals("dash", true) || path.endsWith(".mpd", true),
            isHlsStream = stream.streamType.equals("hls", true) || stream.mimeType.orEmpty().contains("mpegurl", true) ||
                path.endsWith(".m3u8", true),
        )
    }
}
