/**
 * Ported from TeamBitChord/BitChord DownloadSession.kt for Pika Music.
 * Tracks every song download queued during this sitting so the top-bar progress ring
 * and in-place Download Manager sheet stay accurate and visible until reviewed.
 */
package com.nexamusic.music.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

sealed interface DownloadProgress {
    data object Queued : DownloadProgress
    data class Running(val fraction: Float) : DownloadProgress
    data object Done : DownloadProgress
    data class Failed(val reason: String) : DownloadProgress

    val settled: Boolean get() = this is Done || this is Failed
}

object DownloadSession {
    data class Item(
        val id: String,
        val title: String,
        val artist: String = "",
        val progress: DownloadProgress,
        val sequence: Long,
    )

    data class State(
        val items: List<Item> = emptyList(),
        val seenAt: Long = 0L,
        val settledAt: Long = 0L,
    ) {
        val waiting: Int get() = items.count { !it.progress.settled }
        val finished: Int get() = items.count { it.progress is DownloadProgress.Done }
        val failed: Int get() = items.count { it.progress is DownloadProgress.Failed }
        val busy: Boolean get() = waiting > 0

        val fraction: Float
            get() {
                if (items.isEmpty()) return 0f
                val total = items.sumOf { item ->
                    when (val p = item.progress) {
                        is DownloadProgress.Running -> p.fraction.toDouble()
                        DownloadProgress.Queued -> 0.0
                        else -> 1.0
                    }
                }
                return (total / items.size).toFloat().coerceIn(0f, 1f)
            }

        val visible: Boolean get() = items.isNotEmpty() && (busy || seenAt < settledAt)
    }

    private val clock = AtomicLong(0L)
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun queued(id: String, title: String, artist: String = "") {
        update(id, title, artist, DownloadProgress.Queued)
    }

    fun running(id: String, title: String, fraction: Float, artist: String = "") {
        update(id, title, artist, DownloadProgress.Running(fraction.coerceIn(0f, 1f)))
    }

    fun done(id: String, title: String, artist: String = "") {
        update(id, title, artist, DownloadProgress.Done)
    }

    fun failed(id: String, title: String, reason: String, artist: String = "") {
        update(id, title, artist, DownloadProgress.Failed(reason))
    }

    fun forget(id: String) {
        _state.update { s ->
            s.copy(items = s.items.filterNot { it.id == id })
        }
    }

    fun markSeen() {
        val now = clock.incrementAndGet()
        _state.update { s -> s.copy(seenAt = now) }
    }

    fun clearFinished() {
        val now = clock.incrementAndGet()
        _state.update { s ->
            val kept = s.items.filterNot { it.progress.settled }
            s.copy(items = kept, seenAt = now)
        }
    }

    private fun update(id: String, title: String, artist: String, progress: DownloadProgress) {
        val seq = clock.incrementAndGet()
        _state.update { s ->
            val existing = s.items.find { it.id == id }
            val resolvedTitle = title.ifBlank { existing?.title.orEmpty().ifBlank { "Track" } }
            val resolvedArtist = artist.ifBlank { existing?.artist.orEmpty() }
            val nextItem = Item(
                id = id,
                title = resolvedTitle,
                artist = resolvedArtist,
                progress = progress,
                sequence = existing?.sequence ?: seq,
            )
            val nextItems = if (existing != null) {
                s.items.map { if (it.id == id) nextItem else it }
            } else {
                s.items + nextItem
            }
            val nowBusy = nextItems.any { !it.progress.settled }
            val nextSettledAt = if (!nowBusy) seq else s.settledAt
            s.copy(items = nextItems, settledAt = nextSettledAt)
        }
    }
}
