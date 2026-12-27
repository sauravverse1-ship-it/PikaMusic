/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.recap

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class RecapPeriodType(val label: String, val shortLabel: String) {
    MONTHLY("Monthly Recap", "Month"),
    YEARLY("Yearly Recap", "Year"),
    ALL_TIME("All-Time Recap", "All-Time"),
}

@Immutable
data class RecapSongStat(
    val id: String,
    val title: String,
    val artistName: String,
    val albumName: String,
    val thumbnailUrl: String?,
    val playCount: Int,
    val minutes: Long,
    val releaseYear: Int? = null,
)

@Immutable
data class RecapArtistStat(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val minutes: Long,
    val playCount: Int,
)

@Immutable
data class RecapAlbumStat(
    val id: String,
    val title: String,
    val artistName: String,
    val coverUrl: String?,
    val minutes: Long,
    val playCount: Int,
)

@Immutable
data class RecapGenreStat(
    val name: String,
    val percentage: Float,
    val colorHex: Long,
)

@Immutable
data class RecapMonthRaceFrame(
    val monthLabel: String,
    val artistMinutes: List<Pair<String, Long>>,
)

@Immutable
data class RecapPersonality(
    val badge: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accentHex: Long,
)

@Immutable
data class RecapBiggestDay(
    val dateLabel: String,
    val minutes: Long,
    val topSongTitle: String,
    val topSongArtist: String,
    val topSongArt: String?,
    val topSongRepeats: Int,
)

@Immutable
data class RecapHabits(
    val longestStreakDays: Int,
    val timeOfDayMinutes: List<Long>, // [Morning, Afternoon, Evening, Night]
    val mostSkippedSong: RecapSongStat? = null,
    val mostReplayedInDaySong: RecapSongStat? = null,
    val mostReplayedInDayCount: Int = 0,
    val likesCount: Int = 0,
    val downloadsCount: Int = 0,
    val searchPlaysCount: Int = 0,
)

@Immutable
data class RecapPalette(
    val baseDarkHex: Long = 0xFF1F050D,
    val primaryHex: Long = 0xFFFF375F,
    val secondaryHex: Long = 0xFFF5C542,
    val tertiaryHex: Long = 0xFFA855F7,
)

@Immutable
data class RecapData(
    val periodType: RecapPeriodType,
    val periodKey: String,
    val displayTitle: String,
    val yearLabel: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val uniqueSongs: Int,
    val uniqueArtists: Int,
    val uniqueAlbums: Int,
    val topSongs: List<RecapSongStat>,
    val quizOptions: List<RecapSongStat>,
    val topArtists: List<RecapArtistStat>,
    val artistRaceFrames: List<RecapMonthRaceFrame>,
    val topAlbums: List<RecapAlbumStat>,
    val topGenres: List<RecapGenreStat>,
    val personality: RecapPersonality,
    val listeningAge: Int,
    val avgReleaseYear: Int,
    val biggestDay: RecapBiggestDay?,
    val habits: RecapHabits,
    val palette: RecapPalette,
    val computedAtMs: Long,
) {
    val isEnoughData: Boolean
        get() = totalPlays >= 1 && topSongs.isNotEmpty()

    val daysListened: Double
        get() = totalMinutes / 1440.0

    fun toJson(): String {
        val root = JSONObject()
        root.put("periodType", periodType.name)
        root.put("periodKey", periodKey)
        root.put("displayTitle", displayTitle)
        root.put("yearLabel", yearLabel)
        root.put("totalMinutes", totalMinutes)
        root.put("totalPlays", totalPlays)
        root.put("uniqueSongs", uniqueSongs)
        root.put("uniqueArtists", uniqueArtists)
        root.put("uniqueAlbums", uniqueAlbums)
        root.put("listeningAge", listeningAge)
        root.put("avgReleaseYear", avgReleaseYear)
        root.put("computedAtMs", computedAtMs)

        root.put("topSongs", JSONArray().apply { topSongs.forEach { put(it.toJson()) } })
        root.put("quizOptions", JSONArray().apply { quizOptions.forEach { put(it.toJson()) } })

        root.put("topArtists", JSONArray().apply {
            topArtists.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("imageUrl", it.imageUrl ?: "")
                    put("minutes", it.minutes); put("playCount", it.playCount)
                })
            }
        })

        root.put("artistRaceFrames", JSONArray().apply {
            artistRaceFrames.forEach { frame ->
                put(JSONObject().apply {
                    put("monthLabel", frame.monthLabel)
                    put("pairs", JSONArray().apply {
                        frame.artistMinutes.forEach { (name, min) ->
                            put(JSONObject().apply { put("n", name); put("m", min) })
                        }
                    })
                })
            }
        })

        root.put("topAlbums", JSONArray().apply {
            topAlbums.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("title", it.title); put("artistName", it.artistName)
                    put("coverUrl", it.coverUrl ?: ""); put("minutes", it.minutes); put("playCount", it.playCount)
                })
            }
        })

        root.put("topGenres", JSONArray().apply {
            topGenres.forEach {
                put(JSONObject().apply {
                    put("name", it.name); put("percentage", it.percentage.toDouble()); put("colorHex", it.colorHex)
                })
            }
        })

        root.put("personality", JSONObject().apply {
            put("badge", personality.badge); put("title", personality.title)
            put("subtitle", personality.subtitle); put("emoji", personality.emoji)
            put("accentHex", personality.accentHex)
        })

        biggestDay?.let { bd ->
            root.put("biggestDay", JSONObject().apply {
                put("dateLabel", bd.dateLabel); put("minutes", bd.minutes)
                put("topSongTitle", bd.topSongTitle); put("topSongArtist", bd.topSongArtist)
                put("topSongArt", bd.topSongArt ?: ""); put("topSongRepeats", bd.topSongRepeats)
            })
        }

        root.put("habits", JSONObject().apply {
            put("longestStreakDays", habits.longestStreakDays)
            put("tod", JSONArray().apply { habits.timeOfDayMinutes.forEach { put(it) } })
            habits.mostSkippedSong?.let { put("mostSkippedSong", it.toJson()) }
            habits.mostReplayedInDaySong?.let { put("mostReplayedInDaySong", it.toJson()) }
            put("mostReplayedInDayCount", habits.mostReplayedInDayCount)
            put("likesCount", habits.likesCount)
            put("downloadsCount", habits.downloadsCount)
            put("searchPlaysCount", habits.searchPlaysCount)
        })

        root.put("palette", JSONObject().apply {
            put("baseDarkHex", palette.baseDarkHex)
            put("primaryHex", palette.primaryHex)
            put("secondaryHex", palette.secondaryHex)
            put("tertiaryHex", palette.tertiaryHex)
        })
        return root.toString()
    }

    companion object {
        private fun RecapSongStat.toJson(): JSONObject = JSONObject().apply {
            put("id", id); put("title", title); put("artistName", artistName); put("albumName", albumName)
            put("thumbnailUrl", thumbnailUrl ?: ""); put("playCount", playCount); put("minutes", minutes)
            put("releaseYear", releaseYear ?: -1)
        }

        private fun songFromJson(o: JSONObject): RecapSongStat = RecapSongStat(
            id = o.optString("id"),
            title = o.optString("title"),
            artistName = o.optString("artistName"),
            albumName = o.optString("albumName"),
            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
            playCount = o.optInt("playCount"),
            minutes = o.optLong("minutes"),
            releaseYear = o.optInt("releaseYear", -1).takeIf { it > 1900 },
        )

        fun fromJson(raw: String): RecapData? = runCatching {
            val r = JSONObject(raw)
            val songsArr = r.optJSONArray("topSongs") ?: JSONArray()
            val topSongs = (0 until songsArr.length()).map { songFromJson(songsArr.getJSONObject(it)) }
            val quizArr = r.optJSONArray("quizOptions") ?: JSONArray()
            val quizOptions = (0 until quizArr.length()).map { songFromJson(quizArr.getJSONObject(it)) }
            val artArr = r.optJSONArray("topArtists") ?: JSONArray()
            val topArtists = (0 until artArr.length()).map {
                val o = artArr.getJSONObject(it)
                RecapArtistStat(
                    id = o.optString("id"), name = o.optString("name"),
                    imageUrl = o.optString("imageUrl").takeIf { s -> s.isNotBlank() },
                    minutes = o.optLong("minutes"), playCount = o.optInt("playCount"),
                )
            }
            val raceArr = r.optJSONArray("artistRaceFrames") ?: JSONArray()
            val raceFrames = (0 until raceArr.length()).map {
                val o = raceArr.getJSONObject(it)
                val pairsArr = o.optJSONArray("pairs") ?: JSONArray()
                val pairs = (0 until pairsArr.length()).map { idx ->
                    val po = pairsArr.getJSONObject(idx)
                    po.optString("n") to po.optLong("m")
                }
                RecapMonthRaceFrame(o.optString("monthLabel"), pairs)
            }
            val albArr = r.optJSONArray("topAlbums") ?: JSONArray()
            val topAlbums = (0 until albArr.length()).map {
                val o = albArr.getJSONObject(it)
                RecapAlbumStat(
                    id = o.optString("id"), title = o.optString("title"), artistName = o.optString("artistName"),
                    coverUrl = o.optString("coverUrl").takeIf { s -> s.isNotBlank() },
                    minutes = o.optLong("minutes"), playCount = o.optInt("playCount"),
                )
            }
            val gArr = r.optJSONArray("topGenres") ?: JSONArray()
            val topGenres = (0 until gArr.length()).map {
                val o = gArr.getJSONObject(it)
                RecapGenreStat(o.optString("name"), o.optDouble("percentage").toFloat(), o.optLong("colorHex", 0xFFFF375F))
            }
            val po = r.getJSONObject("personality")
            val personality = RecapPersonality(
                badge = po.optString("badge"), title = po.optString("title"),
                subtitle = po.optString("subtitle"), emoji = po.optString("emoji"),
                accentHex = po.optLong("accentHex", 0xFFFF375F),
            )
            val bdObj = r.optJSONObject("biggestDay")
            val biggestDay = bdObj?.let {
                RecapBiggestDay(
                    dateLabel = it.optString("dateLabel"), minutes = it.optLong("minutes"),
                    topSongTitle = it.optString("topSongTitle"), topSongArtist = it.optString("topSongArtist"),
                    topSongArt = it.optString("topSongArt").takeIf { s -> s.isNotBlank() },
                    topSongRepeats = it.optInt("topSongRepeats"),
                )
            }
            val ho = r.getJSONObject("habits")
            val todArr = ho.optJSONArray("tod") ?: JSONArray()
            val tod = if (todArr.length() == 4) (0 until 4).map { todArr.optLong(it) } else listOf(0L, 0L, 0L, 0L)
            val habits = RecapHabits(
                longestStreakDays = ho.optInt("longestStreakDays"),
                timeOfDayMinutes = tod,
                mostSkippedSong = ho.optJSONObject("mostSkippedSong")?.let(::songFromJson),
                mostReplayedInDaySong = ho.optJSONObject("mostReplayedInDaySong")?.let(::songFromJson),
                mostReplayedInDayCount = ho.optInt("mostReplayedInDayCount"),
                likesCount = ho.optInt("likesCount"),
                downloadsCount = ho.optInt("downloadsCount"),
                searchPlaysCount = ho.optInt("searchPlaysCount"),
            )
            val pal = r.optJSONObject("palette")
            val palette = if (pal != null) {
                RecapPalette(
                    baseDarkHex = pal.optLong("baseDarkHex", 0xFF1F050D),
                    primaryHex = pal.optLong("primaryHex", 0xFFFF375F),
                    secondaryHex = pal.optLong("secondaryHex", 0xFFF5C542),
                    tertiaryHex = pal.optLong("tertiaryHex", 0xFFA855F7),
                )
            } else RecapPalette()

            RecapData(
                periodType = runCatching { RecapPeriodType.valueOf(r.optString("periodType")) }
                    .getOrDefault(RecapPeriodType.YEARLY),
                periodKey = r.optString("periodKey"),
                displayTitle = r.optString("displayTitle"),
                yearLabel = r.optString("yearLabel"),
                totalMinutes = r.optLong("totalMinutes"),
                totalPlays = r.optInt("totalPlays"),
                uniqueSongs = r.optInt("uniqueSongs"),
                uniqueArtists = r.optInt("uniqueArtists"),
                uniqueAlbums = r.optInt("uniqueAlbums"),
                topSongs = topSongs,
                quizOptions = quizOptions,
                topArtists = topArtists,
                artistRaceFrames = raceFrames,
                topAlbums = topAlbums,
                topGenres = topGenres,
                personality = personality,
                listeningAge = r.optInt("listeningAge", 24),
                avgReleaseYear = r.optInt("avgReleaseYear", 2022),
                biggestDay = biggestDay,
                habits = habits,
                palette = palette,
                computedAtMs = r.optLong("computedAtMs"),
            )
        }.getOrNull()
    }
}
