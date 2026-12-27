/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.recap

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import timber.log.Timber
import java.io.File
import java.util.Calendar
import java.util.concurrent.Executors

/** One raw listening event persisted strictly on-device in pika_recap.db. */
data class RawRecapEvent(
    val songId: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val artistArt: String?,
    val albumId: String,
    val albumName: String,
    val albumArt: String?,
    val releaseYear: Int?,
    val genre: String?,
    val timestampMs: Long,
    val listenedSeconds: Int,
    val durationSeconds: Int,
    val isSkipped: Boolean,
    val isRepeat: Boolean,
    val isLiked: Boolean,
    val isDownloaded: Boolean,
    val fromSearch: Boolean,
    val countedPlay: Boolean,
)

/**
 * Dedicated, properly indexed local SQLite store for Pika Recap.
 * Separate from song.db so we never disrupt existing Room migrations or playback threads.
 * All writes run asynchronously on a dedicated single background thread.
 * Privacy guarantee: zero network calls, zero uploads, clearable via Privacy Settings.
 */
object PikaRecapStore {
    private const val DB_NAME = "pika_recap.db"
    private const val DB_VERSION = 1
    private const val TABLE = "recap_events"
    private const val CACHE_DIR = "pika_recap_cache"
    const val MIN_COUNTED_PLAY_SECONDS = 30

    private val writer = Executors.newSingleThreadExecutor { r ->
        Thread(r, "PikaRecapWriter").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }
    }

    @Volatile
    private var helper: RecapDbHelper? = null

    @Volatile
    private var lastSearchSongId: String? = null

    @Volatile
    private var lastSearchAtMs: Long = 0L

    private fun dbHelper(context: Context): RecapDbHelper =
        helper ?: synchronized(this) {
            helper ?: RecapDbHelper(context.applicationContext).also { helper = it }
        }

    /** Marks a song as initiated from Search so the next play is tagged `from_search = 1`. */
    fun markPlayedFromSearch(songId: String) {
        lastSearchSongId = songId
        lastSearchAtMs = System.currentTimeMillis()
    }

    private fun consumeFromSearch(songId: String): Boolean {
        val matches = lastSearchSongId == songId && (System.currentTimeMillis() - lastSearchAtMs) < 90_000L
        if (matches) lastSearchSongId = null
        return matches
    }

    /** Logs a completed/partial play asynchronously. Play counts ONLY after 30 seconds listened. */
    fun recordPlay(
        context: Context,
        songId: String,
        title: String,
        artistId: String = "",
        artistName: String = "",
        artistArt: String? = null,
        albumId: String = "",
        albumName: String = "",
        albumArt: String? = null,
        releaseYear: Int? = null,
        genre: String? = null,
        listenedSeconds: Int,
        durationSeconds: Int = 0,
        isSkipped: Boolean = false,
        isRepeat: Boolean = false,
        isLiked: Boolean = false,
        isDownloaded: Boolean = false,
    ) {
        if (songId.isBlank() || listenedSeconds < 1) return
        val fromSearch = consumeFromSearch(songId)
        val counted = listenedSeconds >= MIN_COUNTED_PLAY_SECONDS
        val ts = System.currentTimeMillis()
        val appCtx = context.applicationContext
        writer.execute {
            runCatching {
                val cv = ContentValues().apply {
                    put("song_id", songId)
                    put("title", title.ifBlank { "Unknown" })
                    put("artist_id", artistId)
                    put("artist_name", artistName.ifBlank { "Unknown Artist" })
                    put("artist_art", artistArt.orEmpty())
                    put("album_id", albumId)
                    put("album_name", albumName)
                    put("album_art", albumArt.orEmpty())
                    put("release_year", releaseYear ?: 0)
                    put("genre", genre.orEmpty())
                    put("timestamp_ms", ts)
                    put("listened_seconds", listenedSeconds)
                    put("duration_seconds", durationSeconds)
                    put("is_skipped", if (isSkipped) 1 else 0)
                    put("is_repeat", if (isRepeat) 1 else 0)
                    put("is_liked", if (isLiked) 1 else 0)
                    put("is_downloaded", if (isDownloaded) 1 else 0)
                    put("from_search", if (fromSearch) 1 else 0)
                    put("counted_play", if (counted) 1 else 0)
                }
                dbHelper(appCtx).writableDatabase.insert(TABLE, null, cv)
            }.onFailure { Timber.tag("PikaRecap").w(it, "Failed to record play") }
        }
    }

    /** Logs a quick skip (< 30s) so Recap can show the user's most skipped song. */
    fun recordSkip(
        context: Context,
        songId: String,
        title: String,
        artistName: String,
        albumName: String,
        albumArt: String?,
        listenedSeconds: Int,
    ) {
        recordPlay(
            context = context,
            songId = songId,
            title = title,
            artistName = artistName,
            albumName = albumName,
            albumArt = albumArt,
            listenedSeconds = listenedSeconds.coerceIn(1, 29),
            isSkipped = true,
        )
    }

    /** Logs a like or download interaction asynchronously. */
    fun recordAction(
        context: Context,
        songId: String,
        title: String,
        artistName: String,
        albumArt: String?,
        isLiked: Boolean = false,
        isDownloaded: Boolean = false,
    ) {
        if (songId.isBlank()) return
        val ts = System.currentTimeMillis()
        val appCtx = context.applicationContext
        writer.execute {
            runCatching {
                val cv = ContentValues().apply {
                    put("song_id", songId)
                    put("title", title.ifBlank { "Unknown" })
                    put("artist_id", "")
                    put("artist_name", artistName.ifBlank { "Unknown Artist" })
                    put("artist_art", albumArt.orEmpty())
                    put("album_id", "")
                    put("album_name", "")
                    put("album_art", albumArt.orEmpty())
                    put("release_year", 0)
                    put("genre", "")
                    put("timestamp_ms", ts)
                    put("listened_seconds", 0)
                    put("duration_seconds", 0)
                    put("is_skipped", 0)
                    put("is_repeat", 0)
                    put("is_liked", if (isLiked) 1 else 0)
                    put("is_downloaded", if (isDownloaded) 1 else 0)
                    put("from_search", 0)
                    put("counted_play", 0)
                }
                dbHelper(appCtx).writableDatabase.insert(TABLE, null, cv)
            }.onFailure { Timber.tag("PikaRecap").w(it, "Failed to record action") }
        }
    }

    /** Reads raw events inside [fromMs, toMs] on a background thread. */
    fun queryEvents(context: Context, fromMs: Long, toMs: Long): List<RawRecapEvent> {
        val out = ArrayList<RawRecapEvent>()
        runCatching {
            val db = dbHelper(context).readableDatabase
            db.rawQuery(
                """
                SELECT song_id, title, artist_id, artist_name, artist_art, album_id, album_name,
                       album_art, release_year, genre, timestamp_ms, listened_seconds, duration_seconds,
                       is_skipped, is_repeat, is_liked, is_downloaded, from_search, counted_play
                FROM $TABLE
                WHERE timestamp_ms BETWEEN ? AND ?
                ORDER BY timestamp_ms ASC
                """.trimIndent(),
                arrayOf(fromMs.toString(), toMs.toString()),
            ).use { c ->
                while (c.moveToNext()) {
                    val ry = c.getInt(8)
                    out.add(
                        RawRecapEvent(
                            songId = c.getString(0),
                            title = c.getString(1),
                            artistId = c.getString(2),
                            artistName = c.getString(3),
                            artistArt = c.getString(4).takeIf { it.isNotBlank() },
                            albumId = c.getString(5),
                            albumName = c.getString(6),
                            albumArt = c.getString(7).takeIf { it.isNotBlank() },
                            releaseYear = if (ry > 1900) ry else null,
                            genre = c.getString(9).takeIf { it.isNotBlank() },
                            timestampMs = c.getLong(10),
                            listenedSeconds = c.getInt(11),
                            durationSeconds = c.getInt(12),
                            isSkipped = c.getInt(13) == 1,
                            isRepeat = c.getInt(14) == 1,
                            isLiked = c.getInt(15) == 1,
                            isDownloaded = c.getInt(16) == 1,
                            fromSearch = c.getInt(17) == 1,
                            countedPlay = c.getInt(18) == 1,
                        ),
                    )
                }
            }
        }.onFailure { Timber.tag("PikaRecap").w(it, "Failed to query events") }
        return out
    }

    /** Instant cache read for snappy zero-spinner open. */
    fun readCache(context: Context, periodKey: String): RecapData? = runCatching {
        val f = cacheFile(context, periodKey)
        if (!f.exists()) null else RecapData.fromJson(f.readText())
    }.getOrNull()

    fun writeCache(context: Context, data: RecapData) {
        runCatching {
            val f = cacheFile(context, data.periodKey)
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, "${f.name}.tmp")
            tmp.writeText(data.toJson())
            tmp.renameTo(f)
        }.onFailure { Timber.tag("PikaRecap").w(it, "Failed to write cache") }
    }

    private fun cacheFile(context: Context, periodKey: String): File {
        val safe = periodKey.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(File(context.filesDir, CACHE_DIR), "$safe.json")
    }

    /** Wipes every local Recap event and cached snapshot. */
    fun clearAll(context: Context) {
        val appCtx = context.applicationContext
        writer.execute {
            runCatching {
                dbHelper(appCtx).writableDatabase.delete(TABLE, null, null)
                File(appCtx.filesDir, CACHE_DIR).deleteRecursively()
            }.onFailure { Timber.tag("PikaRecap").w(it, "Failed to clear Recap data") }
        }
    }

    /** Returns the period key for the given type & current date (e.g. "MONTHLY_2026-12", "YEARLY_2026"). */
    fun currentPeriodKey(type: RecapPeriodType): String {
        val cal = Calendar.getInstance()
        return when (type) {
            RecapPeriodType.MONTHLY -> "MONTHLY_${cal.get(Calendar.YEAR)}-${(cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}"
            RecapPeriodType.YEARLY -> "YEARLY_${cal.get(Calendar.YEAR)}"
            RecapPeriodType.ALL_TIME -> "ALL_TIME"
        }
    }

    /** Returns the [fromMs, toMs] window for a Recap period. */
    fun periodWindow(type: RecapPeriodType): Pair<Long, Long> {
        val now = Calendar.getInstance()
        return when (type) {
            RecapPeriodType.MONTHLY -> {
                val start = Calendar.getInstance().apply {
                    set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                start.timeInMillis to now.timeInMillis
            }
            RecapPeriodType.YEARLY -> {
                val start = Calendar.getInstance().apply {
                    set(now.get(Calendar.YEAR), Calendar.JANUARY, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                start.timeInMillis to now.timeInMillis
            }
            RecapPeriodType.ALL_TIME -> 0L to now.timeInMillis
        }
    }

    private class RecapDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {
        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    song_id TEXT NOT NULL,
                    title TEXT NOT NULL,
                    artist_id TEXT NOT NULL DEFAULT '',
                    artist_name TEXT NOT NULL DEFAULT '',
                    artist_art TEXT NOT NULL DEFAULT '',
                    album_id TEXT NOT NULL DEFAULT '',
                    album_name TEXT NOT NULL DEFAULT '',
                    album_art TEXT NOT NULL DEFAULT '',
                    release_year INTEGER NOT NULL DEFAULT 0,
                    genre TEXT NOT NULL DEFAULT '',
                    timestamp_ms INTEGER NOT NULL,
                    listened_seconds INTEGER NOT NULL,
                    duration_seconds INTEGER NOT NULL DEFAULT 0,
                    is_skipped INTEGER NOT NULL DEFAULT 0,
                    is_repeat INTEGER NOT NULL DEFAULT 0,
                    is_liked INTEGER NOT NULL DEFAULT 0,
                    is_downloaded INTEGER NOT NULL DEFAULT 0,
                    from_search INTEGER NOT NULL DEFAULT 0,
                    counted_play INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_recap_ts ON $TABLE(timestamp_ms)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_recap_song ON $TABLE(song_id)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_recap_artist ON $TABLE(artist_name)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_recap_counted_ts ON $TABLE(counted_play, timestamp_ms)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
