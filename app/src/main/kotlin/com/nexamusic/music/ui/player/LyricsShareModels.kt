/**
 * Ported from TeamBitChord/BitChord LyricLine.kt & LyricsShare.kt for Pika Music.
 * Carries word- and syllable-level timing math so the Lyrics Share card and video
 * sweep, lift, and glow held words identically to the player lyrics panel.
 */

package com.nexamusic.music.ui.player

import androidx.compose.ui.graphics.ImageBitmap
import com.nexamusic.music.lyrics.LyricsUtils

data class ShareLyricSyllable(
    val startMs: Long,
    val endMs: Long,
    val startChar: Int,
    val endChar: Int,
) {
    companion object {
        fun normalized(parts: List<ShareLyricSyllable>, length: Int): List<ShareLyricSyllable> {
            val usable = parts
                .filter { it.endChar > it.startChar && it.startChar < length }
                .sortedBy { it.startChar }
            if (usable.size < 2) return emptyList()
            return usable.mapIndexed { index, part ->
                ShareLyricSyllable(
                    startMs = part.startMs,
                    endMs = maxOf(part.startMs, part.endMs),
                    startChar = if (index == 0) 0 else part.startChar,
                    endChar = usable.getOrNull(index + 1)?.startChar ?: length,
                )
            }
        }
    }
}

data class ShareLyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val syllables: List<ShareLyricSyllable> = emptyList(),
) {
    fun charsSungAt(positionMs: Long): Float {
        if (positionMs <= startMs) return 0f
        if (positionMs >= endMs) return text.length.toFloat()
        if (syllables.isEmpty()) {
            val span = (endMs - startMs).coerceAtLeast(1L)
            return (positionMs - startMs).toFloat() / span * text.length
        }
        for (syllable in syllables) {
            if (positionMs < syllable.startMs) return syllable.startChar.toFloat()
            if (positionMs < syllable.endMs) {
                val span = (syllable.endMs - syllable.startMs).coerceAtLeast(1L)
                val through = (positionMs - syllable.startMs).toFloat() / span
                return syllable.startChar + through * (syllable.endChar - syllable.startChar)
            }
        }
        return text.length.toFloat()
    }
}

data class ShareLyricTiming(
    val timeMs: Long,
    val text: String,
    val words: List<ShareLyricWord> = emptyList(),
    val sungUntilMs: Long? = null,
) {
    val isWordSynced: Boolean get() = words.isNotEmpty()

    val wordSpans: List<IntRange> by lazy(LazyThreadSafetyMode.NONE) {
        var offset = 0
        words.map { word ->
            val start = text.indexOf(word.text, offset).takeIf { it >= 0 } ?: offset
            val end = (start + word.text.length).coerceAtMost(text.length)
            offset = end
            start until end
        }
    }

    val sweepSpans: List<IntRange> by lazy(LazyThreadSafetyMode.NONE) {
        words.flatMapIndexed { index, word ->
            val span = wordSpans[index]
            if (word.syllables.isEmpty()) {
                listOf(span)
            } else {
                word.syllables.map { (span.first + it.startChar) until (span.first + it.endChar) }
            }
        }
    }

    val endMs: Long
        get() = words.lastOrNull()?.endMs ?: sungUntilMs ?: timeMs

    fun revealedChars(positionMs: Long): Float {
        if (words.isEmpty()) return if (positionMs >= timeMs) text.length.toFloat() else 0f
        var offset = 0
        words.forEachIndexed { index, word ->
            val start = text.indexOf(word.text, offset).takeIf { it >= 0 } ?: offset
            val end = (start + word.text.length).coerceAtMost(text.length)
            if (positionMs < word.startMs) return start.toFloat()
            if (positionMs < word.endMs) return start + word.charsSungAt(positionMs)
            val next = words.getOrNull(index + 1)
            if (next != null && positionMs < next.startMs) {
                val gapStart = text.indexOf(next.text, end).takeIf { it >= 0 } ?: end
                val pause = (next.startMs - word.endMs).coerceAtLeast(1L)
                val through = (positionMs - word.endMs).toFloat() / pause
                return end + through * (gapStart - end)
            }
            offset = end
        }
        return text.length.toFloat()
    }

    fun wordLift(index: Int, positionMs: Long): Float {
        val word = words.getOrNull(index) ?: return 0f
        val riseMs = (word.endMs - word.startMs).toFloat().coerceIn(RISE_MIN_MS, RISE_MS)
        val rising = ((positionMs - word.startMs) / riseMs).coerceIn(0f, 1f)
        val falling = (1f - (positionMs - word.endMs) / RISE_MS).coerceIn(0f, 1f)
        return liftHeight(word) * smoothStep(minOf(rising, falling))
    }

    val growingWords: List<ShareGrowingWord> by lazy(LazyThreadSafetyMode.NONE) {
        words.mapIndexedNotNull { index, word ->
            if (word.canGrow()) ShareGrowingWord(index, word) else null
        }
    }

    fun growingAt(index: Int): ShareGrowingWord? =
        growingWords.firstOrNull { it.index == index }
}

class ShareGrowingWord internal constructor(
    val index: Int,
    word: ShareLyricWord,
) {
    val startMs: Long = word.startMs
    val endMs: Long = word.endMs

    private val chars: Int = word.text.length
    private val scalePeak = FloatArray(chars)
    private val shiftPeak = FloatArray(chars)
    private val risePeak = FloatArray(chars)
    private val bloomPeak = FloatArray(chars)

    val restsAtMs: Long

    init {
        val held = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val earned = ((held - GROW_RAMP_MIN_MS) / (GROW_RAMP_MAX_MS - GROW_RAMP_MIN_MS))
            .coerceIn(0f, 1f)
            .let { it * it * it }
        val decay = decayRate(chars, held)
        val bloomPace = minOf(GROW_BLOOM_PACE_MAX, held / GROW_BLOOM_PACE_MS)
        val bloomSpread = when {
            chars <= 3 -> GROW_BLOOM_SHORT
            chars >= 6 -> GROW_BLOOM_LONG
            else -> 1f
        }
        val base = if (chars <= 3) GROW_BASE_SHORT else GROW_BASE_LONG
        val liftPace = (held / GROW_LIFT_PACE_MS).coerceIn(GROW_LIFT_FLOOR, 1f)

        for (i in 0 until chars) {
            val place = if (chars > 1) i.toFloat() / (chars - 1) else 0f
            val reach = earned * (1f - place * decay)
            val scale = 1f + base + reach * GROW_SCALE_RANGE
            scalePeak[i] = scale * GROW_SCALE_TRIM
            bloomPeak[i] = (GROW_BLOOM_FLOOR + reach * GROW_BLOOM_RANGE) * bloomPace * bloomSpread
            risePeak[i] = ((scale - 1f) / GROW_SCALE_CEILING) * liftPace
            val centre = (i + 0.5f) / chars
            shiftPeak[i] = (centre - 0.5f) * 2f * (scale - 1f) * GROW_SHIFT_EM * GROW_SCALE_TRIM
        }
        val last = (chars - 1).coerceAtLeast(0) * GROW_STAGGER + GROW_SPAN
        restsAtMs = startMs + (held * last).toLong()
    }

    fun sampleInto(charIndex: Int, positionMs: Long, into: ShareCharGrowth) {
        val safe = charIndex.coerceIn(0, (chars - 1).coerceAtLeast(0))
        if (chars == 0) {
            into.scale = 1f; into.shift = 0f; into.rise = 0f; into.bloom = 0f
            return
        }
        val span = (endMs - startMs).coerceAtLeast(1L).toFloat()
        val elapsed = positionMs - startMs - safe * span * GROW_STAGGER
        val phase = (elapsed / (span * GROW_SPAN)).coerceIn(0f, 1f)
        val peakScale = scalePeak[safe]
        when {
            phase < GROW_IN -> {
                val t = smoothStep(phase / GROW_IN)
                into.scale = 1f + (peakScale - 1f) * t
                into.shift = shiftPeak[safe] * t
                into.rise = risePeak[safe] * t
                into.bloom = bloomPeak[safe] * t
            }
            phase < GROW_HOLD -> {
                into.scale = peakScale
                into.shift = shiftPeak[safe]
                into.rise = risePeak[safe]
                into.bloom = bloomPeak[safe]
            }
            phase < GROW_OUT -> {
                val t = smoothStep((phase - GROW_HOLD) / (GROW_OUT - GROW_HOLD))
                into.scale = peakScale + (1f - peakScale) * t
                into.shift = shiftPeak[safe] * (1f - t)
                into.rise = risePeak[safe] + (GROW_REST - risePeak[safe]) * t
                into.bloom = bloomPeak[safe] * (1f - t)
            }
            else -> {
                into.scale = 1f
                into.shift = 0f
                into.rise = GROW_REST
                into.bloom = 0f
            }
        }
    }
}

class ShareCharGrowth {
    var scale: Float = 1f
    var shift: Float = 0f
    var rise: Float = 0f
    var bloom: Float = 0f
}

data class LyricsShareLine(
    val text: String,
    val subText: String? = null,
    val isGap: Boolean = false,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val timing: ShareLyricTiming? = null,
)

data class LyricsShareSongInfo(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long = 0L,
)

data class LyricsShareRequest(
    val song: LyricsShareSongInfo,
    val artworkUrl: String?,
    val lines: List<LyricsShareLine>,
    val backdrop: ImageBitmap? = null,
)

const val SHARE_CARD_CHAR_BUDGET = 250
const val SHARE_CARD_MAX_LINES = 5

fun fitsOnCard(taken: Int, text: String?): Boolean =
    taken + (text?.length ?: 0) <= SHARE_CARD_CHAR_BUDGET

/**
 * Converts Pika Music's raw lyrics (enhanced word-synced LRC/TTML, line-synced LRC,
 * or plain text) into full [LyricsShareLine] entries with accurate start/end times
 * and word timings so the share card and video animate identically to the player.
 */
fun parseRawLyricsToShareEntries(rawLyrics: String, fallbackDurationMs: Long = 0L): List<LyricsShareLine> {
    if (rawLyrics.isBlank()) return emptyList()
    val parsed = runCatching { LyricsUtils.parseLyrics(rawLyrics) }.getOrDefault(emptyList())
        .filter { it.text.isNotBlank() }

    if (parsed.isNotEmpty() && parsed.any { it.time > 0L || !it.words.isNullOrEmpty() }) {
        val sorted = parsed.sortedBy { it.time }
        return sorted.mapIndexed { idx, entry ->
            val words = entry.words
                ?.filter { it.text.isNotBlank() }
                ?.map { w ->
                    val s = (w.startTime * 1000.0).toLong().coerceAtLeast(0L)
                    val e = (w.endTime * 1000.0).toLong().coerceAtLeast(s + 40L)
                    ShareLyricWord(startMs = s, endMs = e, text = w.text.trim())
                }
                .orEmpty()
            val startMs = words.firstOrNull()?.startMs ?: entry.time
            val nextStart = sorted.getOrNull(idx + 1)?.let { next ->
                next.words?.firstOrNull()?.let { (it.startTime * 1000.0).toLong() } ?: next.time
            }
            val endMs = words.lastOrNull()?.endMs
                ?: nextStart?.takeIf { it > startMs }
                ?: fallbackDurationMs.takeIf { it > startMs }?.coerceAtMost(startMs + 6_000L)
                ?: (startMs + 3_500L)
            val sub = entry.translatedTextFlow.value?.takeIf { it.isNotBlank() }
                ?: entry.romanizedTextFlow.value?.takeIf { it.isNotBlank() }
            LyricsShareLine(
                text = entry.text.trim(),
                subText = sub,
                isGap = false,
                startMs = startMs,
                endMs = endMs.coerceAtLeast(startMs + 400L),
                timing = ShareLyricTiming(
                    timeMs = startMs,
                    text = entry.text.trim(),
                    words = words,
                    sungUntilMs = endMs.coerceAtLeast(startMs + 400L),
                ),
            )
        }
    }

    val lrcTag = Regex("""\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?]""")
    val wordTag = Regex("""<\d{1,2}:\d{2}(?:[.:]\d{1,3})?>""")
    return rawLyrics.lineSequence()
        .map { it.replace(lrcTag, "").replace(wordTag, "").trim() }
        .filter { it.isNotBlank() }
        .map { LyricsShareLine(text = it) }
        .toList()
}

/** Builds the card passage from sorted picked indices, inserting "(...)" gaps for skipped lines. */
fun buildSelectedShareLines(all: List<LyricsShareLine>, pickedIndices: Set<Int>): List<LyricsShareLine> {
    val sorted = pickedIndices.filter { it in all.indices }.sorted()
    if (sorted.isEmpty()) return emptyList()
    val out = ArrayList<LyricsShareLine>(sorted.size * 2)
    sorted.forEachIndexed { pos, idx ->
        if (pos > 0 && idx - sorted[pos - 1] > 1) {
            out += LyricsShareLine(text = "(...)", isGap = true)
        }
        out += all[idx]
    }
    return out
}

private fun liftHeight(word: ShareLyricWord): Float {
    val held = (word.endMs - word.startMs).toFloat()
    val through = ((held - LIFT_QUICK_MS) / (LIFT_HELD_MS - LIFT_QUICK_MS)).coerceIn(0f, 1f)
    return LIFT_FLOOR + (1f - LIFT_FLOOR) * smoothStep(through)
}

private fun smoothStep(fraction: Float) = fraction * fraction * (3f - 2f * fraction)

private fun ShareLyricWord.canGrow(): Boolean {
    val length = text.length
    if (length == 0 || length > GROW_MAX_CHARS) return false
    if ('-' in text || text.any { it.isBlockScript() || it.isJoinedScript() }) return false
    val held = endMs - startMs
    return when {
        length == 1 -> held >= GROW_MIN_SOLO_MS
        length <= 3 -> held >= GROW_MIN_SHORT_MS + (length - 2) * GROW_SHORT_STEP_MS
        length == 4 -> held >= GROW_MIN_FOUR_MS
        else -> held >= GROW_MIN_LONG_MS && held >= length * GROW_MS_PER_CHAR
    }
}

private fun decayRate(length: Int, heldMs: Float): Float {
    val long = length > GROW_DECAY_LONG_CHARS
    val quick = heldMs < GROW_DECAY_QUICK_MS
    if (!long && !quick) return 0f
    var strength = 0f
    if (long) strength += minOf((length - GROW_DECAY_LONG_CHARS) / 5f, 1f) * GROW_DECAY_LONG
    if (quick) {
        val short = maxOf(0f, 1f - (heldMs - GROW_DECAY_QUICK_FLOOR_MS) / 400f)
        strength += short * if (length > 3) GROW_DECAY_QUICK else GROW_DECAY_QUICK_TINY
    }
    return minOf(strength, GROW_DECAY_MAX)
}

private fun Char.isBlockScript(): Boolean =
    this in '一'..'鿿' || this in '぀'..'ゟ' ||
        this in '゠'..'ヿ' || this in '가'..'힯'

private fun Char.isJoinedScript(): Boolean =
    this in '֐'..'ࣿ'

private const val RISE_MS = 700f
private const val RISE_MIN_MS = 250f
private const val LIFT_QUICK_MS = 150f
private const val LIFT_HELD_MS = 900f
private const val LIFT_FLOOR = 0.25f

private const val GROW_MAX_CHARS = 7
private const val GROW_MIN_SOLO_MS = 1_100L
private const val GROW_MIN_SHORT_MS = 1_360L
private const val GROW_SHORT_STEP_MS = 140L
private const val GROW_MIN_FOUR_MS = 1_050L
private const val GROW_MIN_LONG_MS = 900L
private const val GROW_MS_PER_CHAR = 200L

private const val GROW_DECAY_LONG_CHARS = 5
private const val GROW_DECAY_QUICK_MS = 1_200f
private const val GROW_DECAY_QUICK_FLOOR_MS = 800f
private const val GROW_DECAY_LONG = 0.4f
private const val GROW_DECAY_QUICK = 0.3f
private const val GROW_DECAY_QUICK_TINY = 0.1f
private const val GROW_DECAY_MAX = 0.7f

private const val GROW_STAGGER = 0.09f
private const val GROW_SPAN = 1.5f
private const val GROW_IN = 0.25f
private const val GROW_HOLD = 0.30f
private const val GROW_OUT = 0.75f
private const val GROW_REST = 1f

private const val GROW_RAMP_MIN_MS = 400f
private const val GROW_RAMP_MAX_MS = 3_000f
private const val GROW_BASE_SHORT = 0.05f
private const val GROW_BASE_LONG = 0.04f
private const val GROW_SCALE_RANGE = 0.08f
private const val GROW_SCALE_CEILING = 0.1f
private const val GROW_SCALE_TRIM = 0.98f
private const val GROW_SHIFT_EM = 25f / 34f
private const val GROW_BLOOM_FLOOR = 0.35f
private const val GROW_BLOOM_RANGE = 0.45f
private const val GROW_BLOOM_PACE_MS = 1_500f
private const val GROW_BLOOM_PACE_MAX = 1.1f
private const val GROW_BLOOM_SHORT = 0.85f
private const val GROW_BLOOM_LONG = 1.1f
private const val GROW_LIFT_PACE_MS = 2_000f
private const val GROW_LIFT_FLOOR = 0.3f
