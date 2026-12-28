/**
 * Adapted from BitChord's Replay data model for Pika Music (on-device only, zero uploads).
 */
package com.nexamusic.music.data.stats

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

internal const val ROW_ART_PX = 160
internal const val CARD_ART_PX = 480
internal const val HEADER_ART_PX = 720

/** Track snapshot matching BitChord Replay's Song shape. */
@Serializable
data class ReplaySong(
    val videoId: String,
    val title: String,
    val artist: String,
    val artistId: String? = null,
    val album: String? = null,
    val albumId: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Int = 0,
)

fun String?.artworkAt(sizePx: Int): String? = this

/** A row on one of the four Replay charts. */
data class RankedEntry(
    val title: String,
    val subtitle: String?,
    val artworkUrl: String?,
    val browseId: String?,
    val ms: Long,
    val plays: Int,
)

/** A song row carrying its full [ReplaySong] snapshot. */
data class RankedSong(val song: ReplaySong, val ms: Long, val plays: Int)

/** One month's top song for the year story. */
data class ReplayMonthTop(val month: YearMonth, val song: RankedSong)

/** A calendar year snapshot for the Replay year story. */
data class ReplayYearData(
    val year: Int,
    val summary: ReplaySummary,
    val dayMs: Map<String, Long>,
    val monthTops: List<ReplayMonthTop>,
    val busiestDaySong: ReplaySong?,
)

/** How far back a Replay reaches. */
enum class ReplayPeriod(val chip: String) {
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    THIS_YEAR("This year"),
    ALL_TIME("All time"),
    ;

    fun range(today: LocalDate): Pair<LocalDate, LocalDate>? = when (this) {
        THIS_WEEK -> today.with(DayOfWeek.MONDAY) to today
        THIS_MONTH -> {
            val ym = YearMonth.from(today)
            ym.atDay(1) to ym.atEndOfMonth()
        }
        THIS_YEAR -> LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year, 12, 31)
        ALL_TIME -> null
    }

    fun covers(month: YearMonth, today: LocalDate): Boolean = when (this) {
        THIS_WEEK -> {
            val range = month.atDay(1)..month.atEndOfMonth()
            val weekStart = today.with(DayOfWeek.MONDAY)
            !(today < range.start || weekStart > range.endInclusive)
        }
        THIS_MONTH -> month == YearMonth.from(today)
        THIS_YEAR -> month.year == today.year
        ALL_TIME -> true
    }

    fun needsDayFilter(): Boolean = this == THIS_WEEK

    fun label(today: LocalDate): String = when (this) {
        THIS_WEEK -> "This week"
        THIS_MONTH -> YearMonth.from(today).month.name.lowercase(Locale.ROOT)
            .replaceFirstChar { it.uppercase(Locale.ROOT) } + " ${today.year}"
        THIS_YEAR -> today.year.toString()
        ALL_TIME -> "All time"
    }
}

/** Everything the Replay page, stories, and poster renderer draw, pre-sorted once. */
data class ReplaySummary(
    val period: ReplayPeriod,
    val label: String,
    val totalMs: Long,
    val totalPlays: Int,
    val songs: List<RankedSong>,
    val artists: List<RankedEntry>,
    val albums: List<RankedEntry>,
    val genres: List<RankedEntry>,
    val hourOfDay: List<Long>,
    val busiestDay: String?,
    val busiestDayMs: Long,
    val distinctSongs: Int,
    val distinctArtists: Int,
    val distinctAlbums: Int,
    val since: String?,
) {
    val minutes: Long get() = totalMs / 60_000
    val hours: Long get() = totalMs / 3_600_000
    val isEmpty: Boolean get() = songs.isEmpty()

    val peakHour: Int?
        get() = hourOfDay.withIndex()
            .filter { it.value > 0 }
            .maxByOrNull { it.value }
            ?.index
}

/** Minimal revision emitter matching BitChord's ArtistFacts API for live Replay updates. */
object ArtistFacts {
    val revision = kotlinx.coroutines.flow.MutableStateFlow(0L)
    val genresAvailable: Boolean = false
}
