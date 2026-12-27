/**
 * On-device listening aggregates modeled directly after BitChord's ListeningStats:
 * one JSON file per calendar month, atomic writes, zero uploads, zero server.
 * Also merges existing `song.db` Event rows so users see their real history immediately.
 */
package com.nexamusic.music.data.stats

import android.content.Context
import com.nexamusic.music.db.MusicDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
private data class TrackStat(
    val song: ReplaySong,
    val ms: Long = 0L,
    val plays: Int = 0,
)

@Serializable
private data class NameStat(
    val name: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val browseId: String? = null,
    val ms: Long = 0L,
    val plays: Int = 0,
)

@Serializable
private data class MonthBucket(
    val month: String,
    val tracks: MutableMap<String, TrackStat> = mutableMapOf(),
    val artists: MutableMap<String, NameStat> = mutableMapOf(),
    val albums: MutableMap<String, NameStat> = mutableMapOf(),
    val hours: MutableList<Long> = MutableList(24) { 0L },
    val days: MutableMap<String, Long> = mutableMapOf(),
    val dayTracks: MutableMap<String, MutableMap<String, Long>> = mutableMapOf(),
)

object ListeningStats {
    private const val DIR_NAME = "replay_stats"
    private const val MIN_COUNTED_PLAY_MS = 30_000L

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeLock = Mutex()
    private val dayFmt = DateTimeFormatter.ISO_LOCAL_DATE

    @Volatile
    private var directory: File? = null

    @Volatile
    private var databaseRef: MusicDatabase? = null

    @Volatile
    private var version = 0L

    val peerRevision = MutableStateFlow(0L)

    fun init(context: Context, database: MusicDatabase? = null) {
        directory = File(context.applicationContext.filesDir, DIR_NAME)
        if (database != null) databaseRef = database
    }

    fun attachDatabase(database: MusicDatabase) {
        databaseRef = database
    }

    /** Records a listen asynchronously on IO. Only plays >= 30s increment play count. */
    fun record(
        context: Context,
        song: ReplaySong,
        listenedMs: Long,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        if (song.videoId.isBlank() || listenedMs < 1_000L) return
        val dir = directory ?: File(context.applicationContext.filesDir, DIR_NAME).also { directory = it }
        val counted = listenedMs >= MIN_COUNTED_PLAY_MS
        writer.launch {
            writeLock.withLock {
                runCatching {
                    dir.mkdirs()
                    val zdt = Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault())
                    val ym = YearMonth.from(zdt)
                    val dateKey = zdt.toLocalDate().format(dayFmt)
                    val bucket = readBucket(dir, ym) ?: MonthBucket(month = ym.toString())

                    val prevT = bucket.tracks[song.videoId]
                    bucket.tracks[song.videoId] = TrackStat(
                        song = if (song.thumbnailUrl.isNullOrBlank() && prevT != null) {
                            song.copy(thumbnailUrl = prevT.song.thumbnailUrl)
                        } else song,
                        ms = (prevT?.ms ?: 0L) + listenedMs,
                        plays = (prevT?.plays ?: 0) + (if (counted) 1 else 0),
                    )

                    val aName = song.artist.ifBlank { "Unknown Artist" }
                    val prevA = bucket.artists[aName]
                    bucket.artists[aName] = NameStat(
                        name = aName,
                        artworkUrl = prevA?.artworkUrl ?: song.thumbnailUrl,
                        browseId = prevA?.browseId ?: song.artistId,
                        ms = (prevA?.ms ?: 0L) + listenedMs,
                        plays = (prevA?.plays ?: 0) + (if (counted) 1 else 0),
                    )

                    val albName = song.album?.takeIf { it.isNotBlank() }
                    if (albName != null) {
                        val albKey = "$albName|$aName"
                        val prevAlb = bucket.albums[albKey]
                        bucket.albums[albKey] = NameStat(
                            name = albName,
                            subtitle = aName,
                            artworkUrl = prevAlb?.artworkUrl ?: song.thumbnailUrl,
                            browseId = prevAlb?.browseId ?: song.albumId,
                            ms = (prevAlb?.ms ?: 0L) + listenedMs,
                            plays = (prevAlb?.plays ?: 0) + (if (counted) 1 else 0),
                        )
                    }

                    val h = zdt.hour.coerceIn(0, 23)
                    while (bucket.hours.size < 24) bucket.hours.add(0L)
                    bucket.hours[h] = bucket.hours[h] + listenedMs
                    bucket.days[dateKey] = (bucket.days[dateKey] ?: 0L) + listenedMs
                    val dtMap = bucket.dayTracks.getOrPut(dateKey) { mutableMapOf() }
                    dtMap[song.videoId] = (dtMap[song.videoId] ?: 0L) + listenedMs

                    writeBucket(dir, ym, bucket)
                    version++
                    peerRevision.value = version
                }.onFailure { Timber.tag("ListeningStats").w(it, "Failed to record listen") }
            }
        }
    }

    /** Clears all local Replay aggregate files. */
    fun clearAll(context: Context) {
        val dir = directory ?: File(context.applicationContext.filesDir, DIR_NAME).also { directory = it }
        writer.launch {
            writeLock.withLock {
                runCatching { dir.deleteRecursively() }
                version++
                peerRevision.value = version
            }
        }
    }

    fun allMonths(): List<YearMonth> {
        val dir = directory ?: return emptyList()
        val files = dir.listFiles { f -> f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { runCatching { YearMonth.parse(it.nameWithoutExtension) }.getOrNull() }.sorted()
    }

    /** Computes a complete [ReplaySummary] for [period], merging local JSON buckets + legacy `song.db` events. */
    suspend fun summary(period: ReplayPeriod, context: Context? = null): ReplaySummary = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        val dir = directory ?: context?.let { File(it.applicationContext.filesDir, DIR_NAME).also { d -> directory = d } }
        val range = period.range(today)
        val fromDate = range?.first
        val toDate = range?.second

        val tracks = HashMap<String, TrackStat>()
        val artists = HashMap<String, NameStat>()
        val albums = HashMap<String, NameStat>()
        val hours = LongArray(24)
        val days = HashMap<String, Long>()
        var earliestMonth: String? = null

        // 1. Read local monthly JSON buckets.
        if (dir != null && dir.exists()) {
            allMonths().forEach { ym ->
                if (!period.covers(ym, today)) return@forEach
                val b = readBucket(dir, ym) ?: return@forEach
                if (earliestMonth == null || b.month < earliestMonth!!) earliestMonth = b.month
                if (period.needsDayFilter() && fromDate != null && toDate != null) {
                    b.days.forEach { (dKey, ms) ->
                        val ld = runCatching { LocalDate.parse(dKey) }.getOrNull() ?: return@forEach
                        if (ld !in fromDate..toDate) return@forEach
                        days[dKey] = (days[dKey] ?: 0L) + ms
                    }
                    b.dayTracks.forEach { (dKey, tMap) ->
                        val ld = runCatching { LocalDate.parse(dKey) }.getOrNull() ?: return@forEach
                        if (ld !in fromDate..toDate) return@forEach
                        tMap.forEach { (vid, ms) ->
                            val src = b.tracks[vid] ?: return@forEach
                            val prev = tracks[vid]
                            tracks[vid] = TrackStat(
                                song = src.song,
                                ms = (prev?.ms ?: 0L) + ms,
                                plays = (prev?.plays ?: 0) + (if (ms >= MIN_COUNTED_PLAY_MS) 1 else 0),
                            )
                            val aName = src.song.artist.ifBlank { "Unknown Artist" }
                            val pa = artists[aName]
                            artists[aName] = NameStat(
                                name = aName,
                                artworkUrl = pa?.artworkUrl ?: src.song.thumbnailUrl,
                                browseId = pa?.browseId ?: src.song.artistId,
                                ms = (pa?.ms ?: 0L) + ms,
                                plays = (pa?.plays ?: 0) + (if (ms >= MIN_COUNTED_PLAY_MS) 1 else 0),
                            )
                            val alb = src.song.album?.takeIf { it.isNotBlank() }
                            if (alb != null) {
                                val ak = "$alb|$aName"
                                val palb = albums[ak]
                                albums[ak] = NameStat(
                                    name = alb,
                                    subtitle = aName,
                                    artworkUrl = palb?.artworkUrl ?: src.song.thumbnailUrl,
                                    browseId = palb?.browseId ?: src.song.albumId,
                                    ms = (palb?.ms ?: 0L) + ms,
                                    plays = (palb?.plays ?: 0) + (if (ms >= MIN_COUNTED_PLAY_MS) 1 else 0),
                                )
                            }
                        }
                    }
                } else {
                    b.tracks.forEach { (vid, ts) ->
                        val prev = tracks[vid]
                        tracks[vid] = TrackStat(
                            song = ts.song,
                            ms = (prev?.ms ?: 0L) + ts.ms,
                            plays = (prev?.plays ?: 0) + ts.plays,
                        )
                    }
                    b.artists.forEach { (k, ns) ->
                        val prev = artists[k]
                        artists[k] = NameStat(
                            name = ns.name,
                            subtitle = ns.subtitle ?: prev?.subtitle,
                            artworkUrl = ns.artworkUrl ?: prev?.artworkUrl,
                            browseId = ns.browseId ?: prev?.browseId,
                            ms = (prev?.ms ?: 0L) + ns.ms,
                            plays = (prev?.plays ?: 0) + ns.plays,
                        )
                    }
                    b.albums.forEach { (k, ns) ->
                        val prev = albums[k]
                        albums[k] = NameStat(
                            name = ns.name,
                            subtitle = ns.subtitle ?: prev?.subtitle,
                            artworkUrl = ns.artworkUrl ?: prev?.artworkUrl,
                            browseId = ns.browseId ?: prev?.browseId,
                            ms = (prev?.ms ?: 0L) + ns.ms,
                            plays = (prev?.plays ?: 0) + ns.plays,
                        )
                    }
                    for (i in 0 until minOf(24, b.hours.size)) hours[i] += b.hours[i]
                    b.days.forEach { (dKey, ms) -> days[dKey] = (days[dKey] ?: 0L) + ms }
                }
            }
        }

        // 2. Fallback / supplement from existing `song.db` Event rows when local JSON buckets are empty
        //    so existing Pika Music listeners immediately see their real Replay on day 1!
        val db = databaseRef
        if (tracks.isEmpty() && db != null) {
            runCatching {
                val zone = ZoneId.systemDefault()
                db.events().first().forEach { ews ->
                    val ld = ews.event.timestamp.atZone(zone).toLocalDate()
                    if (fromDate != null && toDate != null && ld !in fromDate..toDate) return@forEach
                    val ms = ews.event.playTime.coerceAtLeast(0L)
                    if (ms < 1_000L) return@forEach
                    val ymStr = YearMonth.from(ld).toString()
                    if (earliestMonth == null || ymStr < earliestMonth!!) earliestMonth = ymStr
                    val firstArtist = ews.song.artists.firstOrNull()
                    val artistName = firstArtist?.name
                        ?: ews.song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
                    val albumName = ews.song.album?.title ?: ews.song.song.albumName
                    val rs = ReplaySong(
                        videoId = ews.song.id,
                        title = ews.song.title,
                        artist = artistName,
                        artistId = firstArtist?.id,
                        album = albumName,
                        albumId = ews.song.album?.id ?: ews.song.song.albumId,
                        thumbnailUrl = ews.song.thumbnailUrl ?: ews.song.album?.thumbnailUrl,
                        durationSeconds = ews.song.song.duration.coerceAtLeast(0),
                    )
                    val counted = ms >= MIN_COUNTED_PLAY_MS
                    val prevT = tracks[rs.videoId]
                    tracks[rs.videoId] = TrackStat(
                        song = rs,
                        ms = (prevT?.ms ?: 0L) + ms,
                        plays = (prevT?.plays ?: 0) + (if (counted) 1 else 0),
                    )
                    val prevA = artists[artistName]
                    artists[artistName] = NameStat(
                        name = artistName,
                        artworkUrl = prevA?.artworkUrl ?: firstArtist?.thumbnailUrl ?: rs.thumbnailUrl,
                        browseId = prevA?.browseId ?: firstArtist?.id,
                        ms = (prevA?.ms ?: 0L) + ms,
                        plays = (prevA?.plays ?: 0) + (if (counted) 1 else 0),
                    )
                    if (!albumName.isNullOrBlank()) {
                        val ak = "$albumName|$artistName"
                        val prevAlb = albums[ak]
                        albums[ak] = NameStat(
                            name = albumName,
                            subtitle = artistName,
                            artworkUrl = prevAlb?.artworkUrl ?: ews.song.album?.thumbnailUrl ?: rs.thumbnailUrl,
                            browseId = prevAlb?.browseId ?: rs.albumId,
                            ms = (prevAlb?.ms ?: 0L) + ms,
                            plays = (prevAlb?.plays ?: 0) + (if (counted) 1 else 0),
                        )
                    }
                    hours[ews.event.timestamp.hour.coerceIn(0, 23)] += ms
                    val dKey = ld.format(dayFmt)
                    days[dKey] = (days[dKey] ?: 0L) + ms
                }
            }.onFailure { Timber.tag("ListeningStats").w(it, "Legacy song.db read failed") }
        }

        val rankedSongs = tracks.values
            .filter { it.ms > 0L }
            .sortedByDescending { it.ms }
            .map { RankedSong(it.song, it.ms, it.plays.coerceAtLeast(1)) }
        val rankedArtists = artists.values
            .filter { it.ms > 0L }
            .sortedByDescending { it.ms }
            .map { RankedEntry(it.name, it.subtitle, it.artworkUrl, it.browseId, it.ms, it.plays.coerceAtLeast(1)) }
        val rankedAlbums = albums.values
            .filter { it.ms > 0L }
            .sortedByDescending { it.ms }
            .map { RankedEntry(it.name, it.subtitle, it.artworkUrl, it.browseId, it.ms, it.plays.coerceAtLeast(1)) }

        val busiest = days.maxByOrNull { it.value }
        val totalMs = rankedSongs.sumOf { it.ms }
        val totalPlays = rankedSongs.sumOf { it.plays }

        ReplaySummary(
            period = period,
            label = period.label(today),
            totalMs = totalMs,
            totalPlays = totalPlays,
            songs = rankedSongs,
            artists = rankedArtists,
            albums = rankedAlbums,
            genres = emptyList(),
            hourOfDay = hours.toList(),
            busiestDay = busiest?.key,
            busiestDayMs = busiest?.value ?: 0L,
            distinctSongs = rankedSongs.size,
            distinctArtists = rankedArtists.size,
            distinctAlbums = rankedAlbums.size,
            since = earliestMonth,
        )
    }

    private fun readBucket(dir: File, ym: YearMonth): MonthBucket? = runCatching {
        val f = File(dir, "$ym.json")
        if (!f.exists()) null else json.decodeFromString<MonthBucket>(f.readText())
    }.getOrNull()

    private fun writeBucket(dir: File, ym: YearMonth, bucket: MonthBucket) {
        val f = File(dir, "$ym.json")
        val tmp = File(dir, "$ym.json.tmp")
        tmp.writeText(json.encodeToString(bucket))
        tmp.renameTo(f)
    }
}
