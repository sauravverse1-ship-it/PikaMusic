/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.recap

import android.content.Context
import android.graphics.Color
import androidx.palette.graphics.Palette
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.nexamusic.music.db.MusicDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Computes full Pika Recap statistics strictly on-device from `pika_recap.db` merged with
 * existing `song.db` playback events so users get rich results from day 1.
 */
object PikaRecapEngine {

    private val genreColors = longArrayOf(
        0xFFFF375F,
        0xFFF5C542,
        0xFFA855F7,
        0xFF38BDF8,
        0xFF34D399,
        0xFFFB923C,
    )

    private val monthShortNames = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    /** Returns cached snapshot immediately for instant open, or null if never computed yet. */
    fun loadCached(context: Context, periodType: RecapPeriodType): RecapData? =
        PikaRecapStore.readCache(context, PikaRecapStore.currentPeriodKey(periodType))

    /** Recomputes Recap stats in the background, updates the disk cache, and returns fresh data. */
    suspend fun compute(
        context: Context,
        database: MusicDatabase,
        periodType: RecapPeriodType,
    ): RecapData = withContext(Dispatchers.IO) {
        val periodKey = PikaRecapStore.currentPeriodKey(periodType)
        val (fromMs, toMs) = PikaRecapStore.periodWindow(periodType)
        val nowCal = Calendar.getInstance()
        val yearLabel = nowCal.get(Calendar.YEAR).toString()
        val displayTitle = when (periodType) {
            RecapPeriodType.MONTHLY -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(toMs))
            RecapPeriodType.YEARLY -> "Your $yearLabel in Music"
            RecapPeriodType.ALL_TIME -> "Your All-Time Recap"
        }

        // 1. Read local rich tracking store (`pika_recap.db`).
        val localEvents = PikaRecapStore.queryEvents(context, fromMs, toMs)

        // 2. Also read legacy `song.db` Event rows inside [fromMs, toMs] so existing users
        //    immediately enjoy a rich Recap without starting from zero.
        val legacyEvents = runCatching {
            val zone = ZoneId.systemDefault()
            database.events().first().mapNotNull { ews ->
                val ts = ews.event.timestamp.atZone(zone).toInstant().toEpochMilli()
                if (ts !in fromMs..toMs) return@mapNotNull null
                val listenedSec = (ews.event.playTime / 1000L).toInt().coerceAtLeast(0)
                if (listenedSec <= 0) return@mapNotNull null
                val primaryArtist = ews.song.artists.firstOrNull()
                RawRecapEvent(
                    songId = ews.song.id,
                    title = ews.song.title,
                    artistId = primaryArtist?.id.orEmpty(),
                    artistName = primaryArtist?.name ?: ews.song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
                    artistArt = primaryArtist?.thumbnailUrl ?: ews.song.thumbnailUrl,
                    albumId = ews.song.album?.id ?: ews.song.song.albumId.orEmpty(),
                    albumName = ews.song.album?.title ?: ews.song.song.albumName.orEmpty(),
                    albumArt = ews.song.album?.thumbnailUrl ?: ews.song.thumbnailUrl,
                    releaseYear = ews.song.song.year ?: ews.song.album?.year,
                    genre = null,
                    timestampMs = ts,
                    listenedSeconds = listenedSec,
                    durationSeconds = ews.song.song.duration.coerceAtLeast(0),
                    isSkipped = false,
                    isRepeat = false,
                    isLiked = ews.song.song.liked,
                    isDownloaded = ews.song.song.isDownloaded,
                    fromSearch = false,
                    countedPlay = listenedSec >= PikaRecapStore.MIN_COUNTED_PLAY_SECONDS,
                )
            }
        }.getOrDefault(emptyList())

        // Deduplicate closely overlapping legacy vs rich events for the same song inside 20s.
        val mergedEvents = ArrayList<RawRecapEvent>(localEvents.size + legacyEvents.size)
        val localFingerprints = HashSet<String>(localEvents.size * 2)
        for (ev in localEvents) {
            mergedEvents.add(ev)
            if (ev.countedPlay) {
                localFingerprints.add("${ev.songId}_${ev.timestampMs / 20_000L}")
            }
        }
        for (ev in legacyEvents) {
            val fp = "${ev.songId}_${ev.timestampMs / 20_000L}"
            if (fp !in localFingerprints) {
                mergedEvents.add(ev)
            }
        }

        val countedEvents = mergedEvents.filter { it.countedPlay }
        val totalSeconds = countedEvents.sumOf { it.listenedSeconds.toLong() }
        val totalMinutes = (totalSeconds / 60L).coerceAtLeast(0L)
        val totalPlays = countedEvents.size

        // Group songs, artists, albums.
        class MutableSong(
            val id: String,
            var title: String,
            var artistName: String,
            var albumName: String,
            var art: String?,
            var plays: Int = 0,
            var seconds: Long = 0L,
            var skips: Int = 0,
            var releaseYear: Int? = null,
        )
        val songMap = LinkedHashMap<String, MutableSong>()
        val artistSec = HashMap<String, Long>()
        val artistPlays = HashMap<String, Int>()
        val artistArt = HashMap<String, String?>()
        val artistIdMap = HashMap<String, String>()
        val albumSec = HashMap<String, Long>()
        val albumPlays = HashMap<String, Int>()
        val albumArtist = HashMap<String, String>()
        val albumArt = HashMap<String, String?>()
        val albumIdMap = HashMap<String, String>()
        val monthArtistSec = HashMap<Int, HashMap<String, Long>>() // month(0..11) -> artistName -> seconds
        val daySec = HashMap<String, Long>()
        val daySongPlays = HashMap<String, HashMap<String, Int>>() // dayKey -> songId -> count
        val activeDayKeys = HashSet<Long>()
        val todSec = LongArray(4) // 0: Morning (5-11), 1: Afternoon (12-16), 2: Evening (17-20), 3: Night (21-4)

        var repeatCount = 0
        var likesCount = 0
        var downloadsCount = 0
        var searchPlaysCount = 0
        var weightedYearSum = 0.0
        var weightedYearCount = 0.0

        val cal = Calendar.getInstance()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        for (ev in mergedEvents) {
            if (ev.isLiked) likesCount++
            if (ev.isDownloaded) downloadsCount++
            if (ev.fromSearch) searchPlaysCount++
            if (ev.isRepeat) repeatCount++

            val ms = songMap.getOrPut(ev.songId) {
                MutableSong(
                    id = ev.songId,
                    title = ev.title,
                    artistName = ev.artistName,
                    albumName = ev.albumName,
                    art = ev.albumArt ?: ev.artistArt,
                    releaseYear = ev.releaseYear,
                )
            }
            if (ms.art.isNullOrBlank()) ms.art = ev.albumArt ?: ev.artistArt
            if (ms.releaseYear == null && ev.releaseYear != null) ms.releaseYear = ev.releaseYear
            if (ev.isSkipped) ms.skips++

            if (!ev.countedPlay) continue

            ms.plays++
            ms.seconds += ev.listenedSeconds.toLong()

            val aName = ev.artistName.ifBlank { "Unknown Artist" }
            artistSec[aName] = (artistSec[aName] ?: 0L) + ev.listenedSeconds
            artistPlays[aName] = (artistPlays[aName] ?: 0) + 1
            if (artistArt[aName].isNullOrBlank() && !ev.artistArt.isNullOrBlank()) {
                artistArt[aName] = ev.artistArt
            } else if (artistArt[aName].isNullOrBlank() && !ev.albumArt.isNullOrBlank()) {
                artistArt[aName] = ev.albumArt
            }
            if (artistIdMap[aName].isNullOrBlank()) artistIdMap[aName] = ev.artistId

            val albKey = ev.albumName.ifBlank { ev.title }
            albumSec[albKey] = (albumSec[albKey] ?: 0L) + ev.listenedSeconds
            albumPlays[albKey] = (albumPlays[albKey] ?: 0) + 1
            albumArtist[albKey] = aName
            if (albumArt[albKey].isNullOrBlank() && !ev.albumArt.isNullOrBlank()) {
                albumArt[albKey] = ev.albumArt
            }
            if (albumIdMap[albKey].isNullOrBlank()) albumIdMap[albKey] = ev.albumId

            cal.timeInMillis = ev.timestampMs
            val month = cal.get(Calendar.MONTH)
            val mMap = monthArtistSec.getOrPut(month) { HashMap() }
            mMap[aName] = (mMap[aName] ?: 0L) + ev.listenedSeconds

            val dayKey = dateFmt.format(Date(ev.timestampMs))
            daySec[dayKey] = (daySec[dayKey] ?: 0L) + ev.listenedSeconds
            val ds = daySongPlays.getOrPut(dayKey) { HashMap() }
            ds[ev.songId] = (ds[ev.songId] ?: 0) + 1

            // Local day index for streak calculation.
            val epochDay = (cal.get(Calendar.YEAR) * 366L) + cal.get(Calendar.DAY_OF_YEAR)
            activeDayKeys.add(epochDay)

            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val bucket = when (hour) {
                in 5..11 -> 0
                in 12..16 -> 1
                in 17..20 -> 2
                else -> 3
            }
            todSec[bucket] += ev.listenedSeconds.toLong()

            ev.releaseYear?.takeIf { it in 1950..2030 }?.let { yr ->
                weightedYearSum += yr * ev.listenedSeconds.toDouble()
                weightedYearCount += ev.listenedSeconds.toDouble()
            }
        }

        val topSongs = songMap.values
            .filter { it.plays > 0 }
            .sortedWith(compareByDescending<MutableSong> { it.seconds }.thenByDescending { it.plays })
            .take(5)
            .map {
                RecapSongStat(
                    id = it.id,
                    title = it.title,
                    artistName = it.artistName,
                    albumName = it.albumName,
                    thumbnailUrl = it.art,
                    playCount = it.plays,
                    minutes = (it.seconds / 60L).coerceAtLeast(1L),
                    releaseYear = it.releaseYear,
                )
            }

        val quizOptions = buildQuizOptions(topSongs, songMap.values.filter { it.plays > 0 })

        val topArtists = artistSec.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (name, sec) ->
                RecapArtistStat(
                    id = artistIdMap[name].orEmpty(),
                    name = name,
                    imageUrl = artistArt[name],
                    minutes = (sec / 60L).coerceAtLeast(1L),
                    playCount = artistPlays[name] ?: 1,
                )
            }

        val raceArtistNames = topArtists.map { it.name }
        val sortedMonths = monthArtistSec.keys.sorted()
        val runningTotals = HashMap<String, Long>()
        val raceFrames = sortedMonths.map { m ->
            val mMap = monthArtistSec[m].orEmpty()
            for (name in raceArtistNames) {
                runningTotals[name] = (runningTotals[name] ?: 0L) + (mMap[name] ?: 0L)
            }
            val ranked = raceArtistNames
                .map { it to ((runningTotals[it] ?: 0L) / 60L) }
                .sortedByDescending { it.second }
            RecapMonthRaceFrame(
                monthLabel = monthShortNames[m.coerceIn(0, 11)],
                artistMinutes = ranked,
            )
        }

        val topAlbums = albumSec.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (title, sec) ->
                RecapAlbumStat(
                    id = albumIdMap[title].orEmpty(),
                    title = title,
                    artistName = albumArtist[title].orEmpty(),
                    coverUrl = albumArt[title],
                    minutes = (sec / 60L).coerceAtLeast(1L),
                    playCount = albumPlays[title] ?: 1,
                )
            }

        val topGenres = inferGenres(countedEvents)

        val uniqueSongs = songMap.values.count { it.plays > 0 }
        val uniqueArtists = artistSec.size
        val uniqueAlbums = albumSec.size

        // Longest listening streak in consecutive calendar days.
        val longestStreak = computeLongestStreak(activeDayKeys)

        // Biggest day.
        val biggestEntry = daySec.maxByOrNull { it.value }
        val biggestDay = biggestEntry?.let { (dKey, sec) ->
            val parsedDate = runCatching { dateFmt.parse(dKey) }.getOrNull()
            val pretty = if (parsedDate != null) {
                SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(parsedDate)
            } else dKey
            val topDaySongPair = daySongPlays[dKey]?.maxByOrNull { it.value }
            val topDaySong = topDaySongPair?.let { songMap[it.key] }
            RecapBiggestDay(
                dateLabel = pretty,
                minutes = (sec / 60L).coerceAtLeast(1L),
                topSongTitle = topDaySong?.title ?: topSongs.firstOrNull()?.title.orEmpty(),
                topSongArtist = topDaySong?.artistName ?: topSongs.firstOrNull()?.artistName.orEmpty(),
                topSongArt = topDaySong?.art ?: topSongs.firstOrNull()?.thumbnailUrl,
                topSongRepeats = topDaySongPair?.value ?: 1,
            )
        }

        // Most skipped song.
        val mostSkipped = songMap.values
            .filter { it.skips > 0 }
            .maxByOrNull { it.skips }
            ?.let {
                RecapSongStat(
                    id = it.id, title = it.title, artistName = it.artistName,
                    albumName = it.albumName, thumbnailUrl = it.art,
                    playCount = it.skips, minutes = (it.seconds / 60L),
                    releaseYear = it.releaseYear,
                )
            }

        // Most replayed song in a single day.
        var maxDaySongId: String? = null
        var maxDaySongCount = 0
        for ((_, sMap) in daySongPlays) {
            for ((sid, cnt) in sMap) {
                if (cnt > maxDaySongCount) {
                    maxDaySongCount = cnt
                    maxDaySongId = sid
                }
            }
        }
        val mostReplayedSong = maxDaySongId?.let { songMap[it] }?.let {
            RecapSongStat(
                id = it.id, title = it.title, artistName = it.artistName,
                albumName = it.albumName, thumbnailUrl = it.art,
                playCount = maxDaySongCount, minutes = (it.seconds / 60L).coerceAtLeast(1L),
                releaseYear = it.releaseYear,
            )
        }

        val currentYear = nowCal.get(Calendar.YEAR)
        val avgReleaseYear = if (weightedYearCount > 0.0) {
            (weightedYearSum / weightedYearCount).roundToInt().coerceIn(1960, currentYear)
        } else {
            currentYear - 3
        }
        val listeningAge = (18 + abs(currentYear - avgReleaseYear) * 1.15).roundToInt().coerceIn(16, 72)

        val todMinutes = todSec.map { (it / 60L) }
        val personality = computePersonality(
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            uniqueArtists = uniqueArtists,
            topArtistShare = if (totalSeconds > 0 && artistSec.isNotEmpty()) {
                artistSec.values.max().toFloat() / totalSeconds.toFloat()
            } else 0f,
            repeatRatio = if (totalPlays > 0) repeatCount.toFloat() / totalPlays.toFloat() else 0f,
            nightShare = if (todSec.sum() > 0) todSec[3].toFloat() / todSec.sum().toFloat() else 0f,
            morningShare = if (todSec.sum() > 0) todSec[0].toFloat() / todSec.sum().toFloat() else 0f,
            streakDays = longestStreak,
        )

        val palette = extractPaletteFromUrl(
            context = context,
            imageUrl = topSongs.firstOrNull()?.thumbnailUrl ?: topArtists.firstOrNull()?.imageUrl,
        )

        val result = RecapData(
            periodType = periodType,
            periodKey = periodKey,
            displayTitle = displayTitle,
            yearLabel = yearLabel,
            totalMinutes = totalMinutes,
            totalPlays = totalPlays,
            uniqueSongs = uniqueSongs,
            uniqueArtists = uniqueArtists,
            uniqueAlbums = uniqueAlbums,
            topSongs = topSongs,
            quizOptions = quizOptions,
            topArtists = topArtists,
            artistRaceFrames = raceFrames,
            topAlbums = topAlbums,
            topGenres = topGenres,
            personality = personality,
            listeningAge = listeningAge,
            avgReleaseYear = avgReleaseYear,
            biggestDay = biggestDay,
            habits = RecapHabits(
                longestStreakDays = longestStreak,
                timeOfDayMinutes = todMinutes,
                mostSkippedSong = mostSkipped,
                mostReplayedInDaySong = mostReplayedSong,
                mostReplayedInDayCount = maxDaySongCount,
                likesCount = likesCount,
                downloadsCount = downloadsCount,
                searchPlaysCount = searchPlaysCount,
            ),
            palette = palette,
            computedAtMs = System.currentTimeMillis(),
        )
        PikaRecapStore.writeCache(context, result)
        result
    }

    private fun buildQuizOptions(topSongs: List<RecapSongStat>, all: List<Any>): List<RecapSongStat> {
        if (topSongs.isEmpty()) return emptyList()
        val picked = topSongs.take(4).toMutableList()
        val seed = topSongs.first().id.hashCode()
        return picked.shuffled(kotlin.random.Random(seed))
    }

    private fun computeLongestStreak(epochDays: Set<Long>): Int {
        if (epochDays.isEmpty()) return 0
        val sorted = epochDays.sorted()
        var best = 1
        var cur = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1L) {
                cur++
                if (cur > best) best = cur
            } else if (sorted[i] != sorted[i - 1]) {
                cur = 1
            }
        }
        return best
    }

    private fun computePersonality(
        totalMinutes: Long,
        totalPlays: Int,
        uniqueArtists: Int,
        topArtistShare: Float,
        repeatRatio: Float,
        nightShare: Float,
        morningShare: Float,
        streakDays: Int,
    ): RecapPersonality = when {
        nightShare >= 0.36f -> RecapPersonality(
            badge = "NIGHT OWL",
            title = "Night Owl Listener",
            subtitle = "Your speakers come alive after dark when everyone else is asleep.",
            emoji = "🦉",
            accentHex = 0xFFA855F7,
        )
        repeatRatio >= 0.28f -> RecapPersonality(
            badge = "REPEAT OFFENDER",
            title = "Repeat Offender",
            subtitle = "When a track hits just right, once is never enough.",
            emoji = "🔁",
            accentHex = 0xFFFF375F,
        )
        topArtistShare >= 0.35f -> RecapPersonality(
            badge = "LOYAL FAN",
            title = "The Loyal Fan",
            subtitle = "You rode hard with your #1 artist all season long.",
            emoji = "💎",
            accentHex = 0xFFF5C542,
        )
        morningShare >= 0.36f -> RecapPersonality(
            badge = "EARLY BIRD",
            title = "Early Bird Curator",
            subtitle = "Sunlight, coffee, and your morning soundtrack never miss.",
            emoji = "🌅",
            accentHex = 0xFFFB923C,
        )
        streakDays >= 7 || totalMinutes >= 1500 -> RecapPersonality(
            badge = "MARATHONER",
            title = "Marathon Listener",
            subtitle = "Unstoppable daily streaks and endless queues define your vibe.",
            emoji = "🔥",
            accentHex = 0xFFEF4444,
        )
        uniqueArtists >= 12 || totalPlays >= 25 -> RecapPersonality(
            badge = "EXPLORER",
            title = "Sound Explorer",
            subtitle = "Always discovering fresh voices, new moods, and hidden gems.",
            emoji = "🧭",
            accentHex = 0xFF38BDF8,
        )
        else -> RecapPersonality(
            badge = "TASTEMAKER",
            title = "Rising Tastemaker",
            subtitle = "Every queue you build hits different. Keep the vibes spinning.",
            emoji = "✨",
            accentHex = 0xFFF472B6,
        )
    }

    private fun inferGenres(events: List<RawRecapEvent>): List<RecapGenreStat> {
        val counts = HashMap<String, Long>()
        for (ev in events) {
            val tag = ev.genre?.takeIf { it.isNotBlank() } ?: inferMoodTag(ev.title, ev.artistName, ev.timestampMs)
            counts[tag] = (counts[tag] ?: 0L) + ev.listenedSeconds.toLong().coerceAtLeast(1L)
        }
        val total = counts.values.sum().coerceAtLeast(1L)
        return counts.entries
            .sortedByDescending { it.value }
            .take(5)
            .mapIndexed { idx, (name, sec) ->
                RecapGenreStat(
                    name = name,
                    percentage = ((sec * 100f) / total).coerceIn(1f, 100f),
                    colorHex = genreColors[idx % genreColors.size],
                )
            }
    }

    private fun inferMoodTag(title: String, artist: String, tsMs: Long): String {
        val blob = "$title $artist".lowercase(Locale.ROOT)
        return when {
            "lofi" in blob || "lo-fi" in blob || "chill" in blob || "rain" in blob || "sleep" in blob -> "Chill & Lo-Fi"
            "phonk" in blob || "gym" in blob || "beast" in blob || "workout" in blob -> "Phonk & Energy"
            "remix" in blob || "dj" in blob || "club" in blob || "bass" in blob || "edm" in blob -> "Electronic & Club"
            "sad" in blob || "heartbreak" in blob || "alone" in blob || "pain" in blob || "acoustic" in blob -> "Moody & Acoustic"
            "rap" in blob || "trap" in blob || "hip hop" in blob || "drill" in blob -> "Hip-Hop & Trap"
            "punjabi" in blob || "hindi" in blob || "bollywood" in blob || "arijit" in blob || "sidhu" in blob || "pritam" in blob -> "Desi & Bollywood"
            "pop" in blob || "love" in blob || "baby" in blob || "night" in blob -> "Pop & Late Night"
            else -> {
                val cal = Calendar.getInstance().apply { timeInMillis = tsMs }
                when (cal.get(Calendar.HOUR_OF_DAY)) {
                    in 21..23, in 0..4 -> "Late Night Vibes"
                    in 5..11 -> "Morning Feel-Good"
                    in 12..16 -> "Daytime Flow"
                    else -> "Golden Hour Mix"
                }
            }
        }
    }

    private suspend fun extractPaletteFromUrl(context: Context, imageUrl: String?): RecapPalette {
        if (imageUrl.isNullOrBlank()) return RecapPalette()
        return runCatching {
            val req = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(128, 128)
                .allowHardware(false)
                .build()
            val bmp = (SingletonImageLoader.get(context).execute(req) as? SuccessResult)
                ?.image?.toBitmap() ?: return RecapPalette()
            val p = Palette.from(bmp).maximumColorCount(16).generate()
            val primary = p.vibrantSwatch?.rgb ?: p.lightVibrantSwatch?.rgb ?: 0xFFFF375F.toInt()
            val secondary = p.lightVibrantSwatch?.rgb ?: p.mutedSwatch?.rgb ?: 0xFFF5C542.toInt()
            val tertiary = p.darkVibrantSwatch?.rgb ?: p.darkMutedSwatch?.rgb ?: 0xFFA855F7.toInt()
            val baseDark = blendTowardMaroon(p.darkMutedSwatch?.rgb ?: p.dominantSwatch?.rgb ?: 0xFF2B0812.toInt())
            RecapPalette(
                baseDarkHex = baseDark.toLong() and 0xFFFFFFFFL,
                primaryHex = brightenIfTooDark(primary).toLong() and 0xFFFFFFFFL,
                secondaryHex = brightenIfTooDark(secondary).toLong() and 0xFFFFFFFFL,
                tertiaryHex = brightenIfTooDark(tertiary).toLong() and 0xFFFFFFFFL,
            )
        }.getOrDefault(RecapPalette())
    }

    private fun blendTowardMaroon(color: Int): Int {
        val mr = 0x1F; val mg = 0x05; val mb = 0x0D
        val r = (Color.red(color) * 0.38f + mr * 0.62f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * 0.32f + mg * 0.68f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * 0.38f + mb * 0.62f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun brightenIfTooDark(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        if (hsv[2] < 0.72f) hsv[2] = 0.85f
        if (hsv[1] < 0.35f) hsv[1] = 0.55f
        return Color.HSVToColor(hsv)
    }
}
