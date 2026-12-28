/**
 * Ported from TeamBitChord/BitChord (Mp4Boxes, Mp4Sidx, Mp4Tagger, FlacTagger, WebmTagger)
 * for Pika Music. Pure-Kotlin binary metadata taggers that embed original album cover art,
 * title, artist, album, and synced lyrics directly into exported .m4a, .flac, and .webm files.
 */

package com.nexamusic.music.playback.tagger

import java.io.ByteArrayOutputStream

object AudioTaggers {
    private const val MEAN = "com.pikamusic.app"
    private const val VENDOR = "Pika Music"
    private const val WORD_LYRICS_FIELD = "WORD_LYRICS"

    fun carriesTags(extension: String): Boolean = extension.lowercase() in setOf("m4a", "mp4", "flac", "webm")

    /**
     * Best-effort in-memory tagging: returns [bytes] unchanged on any unrecognized layout
     * or error so an export never fails or corrupts audio.
     */
    fun embed(
        extension: String,
        bytes: ByteArray,
        title: String,
        artist: String,
        album: String?,
        lyrics: String?,
        cover: ByteArray?,
        coverIsPng: Boolean = false,
        wordLyrics: String? = null,
    ): ByteArray = runCatching {
        val coverMime = if (coverIsPng) "image/png" else "image/jpeg"
        when (extension.lowercase()) {
            "m4a", "mp4" -> {
                val indexed = Mp4Sidx.ensure(bytes)
                Mp4Tagger.tag(indexed, title, artist, album, lyrics, cover, coverIsPng, wordLyrics)
            }
            "flac" -> FlacTagger.tag(bytes, title, artist, album, lyrics, cover, coverMime, wordLyrics)
            "webm" -> WebmTagger.tag(bytes, title, artist, album, lyrics, cover, coverMime, wordLyrics)
            else -> bytes
        }
    }.getOrDefault(bytes)

    internal fun isPng(data: ByteArray): Boolean =
        data.size >= 8 &&
            data[0] == 0x89.toByte() &&
            data[1] == 0x50.toByte() &&
            data[2] == 0x4E.toByte() &&
            data[3] == 0x47.toByte()

    internal object Mp4Boxes {
        class Box(val offset: Int, val headerLen: Int, val size: Int, val type: String) {
            val content get() = offset + headerLen
            val end get() = offset + size
        }

        fun boxes(bytes: ByteArray, start: Int = 0, end: Int = bytes.size): List<Box> {
            val out = mutableListOf<Box>()
            var pos = start
            while (pos + 8 <= end) {
                var size = readU32(bytes, pos)
                var header = 8
                if (size == 1L) {
                    if (pos + 16 > end) break
                    size = readU64(bytes, pos + 8)
                    header = 16
                } else if (size == 0L) {
                    size = (end - pos).toLong()
                }
                if (size < header || pos + size > end) break
                out += Box(pos, header, size.toInt(), String(bytes, pos + 4, 4, Charsets.ISO_8859_1))
                pos += size.toInt()
            }
            return out
        }

        fun child(bytes: ByteArray, parent: Box, type: String): Box? =
            boxes(bytes, parent.content, parent.end).firstOrNull { it.type == type }

        fun flags(b: ByteArray, box: Box): Int = readU32(b, box.content).toInt() and 0xFFFFFF

        fun readU32(b: ByteArray, off: Int): Long =
            ((b[off].toLong() and 0xFF) shl 24) or ((b[off + 1].toLong() and 0xFF) shl 16) or
                ((b[off + 2].toLong() and 0xFF) shl 8) or (b[off + 3].toLong() and 0xFF)

        fun readU64(b: ByteArray, off: Int): Long {
            var v = 0L
            for (i in 0 until 8) v = (v shl 8) or (b[off + i].toLong() and 0xFF)
            return v
        }

        fun writeU32(b: ByteArray, off: Int, value: Long) {
            for (i in 0 until 4) b[off + i] = ((value shr (8 * (3 - i))) and 0xFF).toByte()
        }

        fun writeU64(b: ByteArray, off: Int, value: Long) {
            for (i in 0 until 8) b[off + i] = ((value shr (8 * (7 - i))) and 0xFF).toByte()
        }

        class Sample(val offset: Int, val size: Int, val duration: Long)

        fun samples(bytes: ByteArray, moof: Box, trackId: Long, trexDuration: Long, trexSize: Long): List<Sample>? {
            val out = mutableListOf<Sample>()
            for (traf in boxes(bytes, moof.content, moof.end).filter { it.type == "traf" }) {
                val parts = boxes(bytes, traf.content, traf.end)
                val tfhd = parts.firstOrNull { it.type == "tfhd" } ?: continue
                if (readU32(bytes, tfhd.content + 4) != trackId) continue
                val tf = flags(bytes, tfhd)
                if (tf and 0x1 != 0) return null
                var p = tfhd.content + 8
                if (tf and 0x2 != 0) p += 4
                val defaultDuration = if (tf and 0x8 != 0) readU32(bytes, p).also { p += 4 } else trexDuration
                val defaultSize = if (tf and 0x10 != 0) readU32(bytes, p) else trexSize

                var cursor = boxes(bytes, moof.end, bytes.size).firstOrNull { it.type == "mdat" }?.content ?: return null
                for (trun in parts.filter { it.type == "trun" }) {
                    val f = flags(bytes, trun)
                    val count = readU32(bytes, trun.content + 4).toInt()
                    var q = trun.content + 8
                    if (f and 0x1 != 0) {
                        cursor = moof.offset + readU32(bytes, q).toInt()
                        q += 4
                    }
                    if (f and 0x4 != 0) q += 4
                    repeat(count) {
                        val duration = if (f and 0x100 != 0) readU32(bytes, q).also { q += 4 } else defaultDuration
                        val size = if (f and 0x200 != 0) readU32(bytes, q).also { q += 4 } else defaultSize
                        if (f and 0x400 != 0) q += 4
                        if (f and 0x800 != 0) q += 4
                        if (size <= 0 || cursor + size > bytes.size) return null
                        out += Sample(cursor, size.toInt(), duration)
                        cursor += size.toInt()
                    }
                }
            }
            return out
        }
    }

    internal object Mp4Sidx {
        private class Fragment(val offset: Int, var end: Int, val ticks: Long, val decodeTime: Long?)

        fun ensure(bytes: ByteArray): ByteArray = runCatching { index(bytes) }.getOrNull() ?: bytes

        private fun index(bytes: ByteArray): ByteArray? {
            val top = Mp4Boxes.boxes(bytes)
            if (top.any { it.type == "sidx" }) return null
            val moov = top.firstOrNull { it.type == "moov" } ?: return null
            val moofs = top.filter { it.type == "moof" }
            if (moofs.isEmpty() || moofs.first().offset < moov.end) return null

            val moovChildren = Mp4Boxes.boxes(bytes, moov.content, moov.end)
            val mvex = moovChildren.firstOrNull { it.type == "mvex" } ?: return null
            val traks = moovChildren.filter { it.type == "trak" }
            if (traks.size != 1) return null
            val mdhd = Mp4Boxes.child(bytes, Mp4Boxes.child(bytes, traks.first(), "mdia") ?: return null, "mdhd") ?: return null
            val timescale = Mp4Boxes.readU32(bytes, mdhd.content + if (bytes[mdhd.content].toInt() == 1) 20 else 12)
            if (timescale <= 0) return null
            val tkhd = Mp4Boxes.child(bytes, traks.first(), "tkhd") ?: return null
            val trackId = Mp4Boxes.readU32(bytes, tkhd.content + if (bytes[tkhd.content].toInt() == 1) 20 else 12)
            val trex = Mp4Boxes.boxes(bytes, mvex.content, mvex.end)
                .firstOrNull { it.type == "trex" && Mp4Boxes.readU32(bytes, it.content + 4) == trackId }
            val trexDuration = trex?.let { Mp4Boxes.readU32(bytes, it.content + 12) } ?: 0L
            val trexSize = trex?.let { Mp4Boxes.readU32(bytes, it.content + 16) } ?: 0L

            val fragments = moofs.map { moof ->
                val samples = Mp4Boxes.samples(bytes, moof, trackId, trexDuration, trexSize) ?: return null
                Fragment(moof.offset, moof.end, samples.sumOf { it.duration }, decodeTime(bytes, moof))
            }
            fragments.forEachIndexed { i, f -> f.end = fragments.getOrNull(i + 1)?.offset ?: bytes.size }
            if (fragments.any { it.ticks <= 0 || it.end - it.offset <= 0 }) return null

            val sidxSize = 40 + 12 * fragments.size
            val firstOffset = (fragments.first().offset - moov.end).toLong()
            val out = ByteArray(sidxSize)
            Mp4Boxes.writeU32(out, 0, sidxSize.toLong())
            "sidx".forEachIndexed { i, c -> out[4 + i] = c.code.toByte() }
            out[8] = 1
            Mp4Boxes.writeU32(out, 12, trackId)
            Mp4Boxes.writeU32(out, 16, timescale)
            Mp4Boxes.writeU64(out, 20, fragments.first().decodeTime ?: 0L)
            Mp4Boxes.writeU64(out, 28, firstOffset)
            out[38] = (fragments.size shr 8).toByte()
            out[39] = fragments.size.toByte()
            fragments.forEachIndexed { i, f ->
                val at = 40 + 12 * i
                Mp4Boxes.writeU32(out, at, (f.end - f.offset).toLong())
                Mp4Boxes.writeU32(out, at + 4, f.ticks)
                Mp4Boxes.writeU32(out, at + 8, 0x90000000L)
            }
            return bytes.copyOf(moov.end) + out + bytes.copyOfRange(moov.end, bytes.size)
        }

        private fun decodeTime(bytes: ByteArray, moof: Mp4Boxes.Box): Long? {
            val traf = Mp4Boxes.child(bytes, moof, "traf") ?: return null
            val tfdt = Mp4Boxes.child(bytes, traf, "tfdt") ?: return null
            return if (bytes[tfdt.content].toInt() == 1) Mp4Boxes.readU64(bytes, tfdt.content + 4)
            else Mp4Boxes.readU32(bytes, tfdt.content + 4)
        }
    }

    internal object Mp4Tagger {
        private data class BoxRef(val offset: Int, val headerLen: Int, val size: Int, val rawSize32: Long, val type: String) {
            val contentOffset get() = offset + headerLen
            val end get() = offset + size
        }

        private val CONTAINERS = setOf("moov", "trak", "mdia", "minf", "stbl")

        fun tag(
            bytes: ByteArray,
            title: String,
            artist: String,
            album: String?,
            lyrics: String?,
            cover: ByteArray?,
            coverIsPng: Boolean,
            wordLyrics: String? = null,
        ): ByteArray {
            val items = mutableListOf<ByteArray>()
            if (title.isNotBlank()) items += textItem("©nam", title)
            if (artist.isNotBlank()) items += textItem("©ART", artist)
            if (!album.isNullOrBlank()) items += textItem("©alb", album)
            if (!lyrics.isNullOrBlank()) items += textItem("©lyr", lyrics)
            if (!wordLyrics.isNullOrBlank()) items += freeformItem(WORD_LYRICS_FIELD, wordLyrics)
            if (cover != null && cover.isNotEmpty()) items += coverItem(cover, coverIsPng)
            if (items.isEmpty()) return bytes

            val moov = runCatching {
                parseBoxes(bytes, 0, bytes.size).firstOrNull { it.type == "moov" }
            }.getOrNull() ?: return bytes

            return runCatching {
                insert(bytes, moov, box("udta", metaAtom(ilstAtom(items))))
            }.getOrDefault(bytes)
        }

        private fun insert(bytes: ByteArray, moov: BoxRef, udta: ByteArray): ByteArray {
            val insertAt = moov.end
            val delta = udta.size
            val prefix = bytes.copyOf(insertAt)
            if (moov.rawSize32 != 0L) {
                if (moov.headerLen == 16) {
                    Mp4Boxes.writeU64(prefix, moov.offset + 8, moov.size.toLong() + delta)
                } else {
                    Mp4Boxes.writeU32(prefix, moov.offset, moov.size.toLong() + delta)
                }
            }
            val offsetBoxes = mutableListOf<BoxRef>()
            collectOffsetBoxes(bytes, moov, offsetBoxes)
            offsetBoxes.forEach { b ->
                when (b.type) {
                    "stco" -> patchStco(prefix, b, insertAt, delta)
                    "co64" -> patchCo64(prefix, b, insertAt, delta)
                }
            }
            return prefix + udta + bytes.copyOfRange(insertAt, bytes.size)
        }

        private fun collectOffsetBoxes(bytes: ByteArray, box: BoxRef, out: MutableList<BoxRef>) {
            if (box.type == "stco" || box.type == "co64") {
                out += box
                return
            }
            if (box.type in CONTAINERS) {
                parseBoxes(bytes, box.contentOffset, box.end).forEach { collectOffsetBoxes(bytes, it, out) }
            }
        }

        private fun patchStco(bytes: ByteArray, box: BoxRef, insertAt: Int, delta: Int) {
            val base = box.contentOffset + 4
            val count = Mp4Boxes.readU32(bytes, base).toInt()
            var p = base + 4
            repeat(count) {
                val off = Mp4Boxes.readU32(bytes, p)
                if (off >= insertAt) Mp4Boxes.writeU32(bytes, p, off + delta)
                p += 4
            }
        }

        private fun patchCo64(bytes: ByteArray, box: BoxRef, insertAt: Int, delta: Int) {
            val base = box.contentOffset + 4
            val count = Mp4Boxes.readU32(bytes, base).toInt()
            var p = base + 4
            repeat(count) {
                val off = Mp4Boxes.readU64(bytes, p)
                if (off >= insertAt) Mp4Boxes.writeU64(bytes, p, off + delta)
                p += 8
            }
        }

        private fun parseBoxes(bytes: ByteArray, start: Int, end: Int): List<BoxRef> {
            val out = mutableListOf<BoxRef>()
            var pos = start
            while (pos + 8 <= end) {
                val size32 = Mp4Boxes.readU32(bytes, pos)
                val type = String(bytes, pos + 4, 4, Charsets.ISO_8859_1)
                var headerLen = 8
                var size = size32
                if (size32 == 1L) {
                    if (pos + 16 > end) break
                    size = Mp4Boxes.readU64(bytes, pos + 8)
                    headerLen = 16
                } else if (size32 == 0L) {
                    size = (end - pos).toLong()
                }
                if (size < headerLen || pos + size > end || size > Int.MAX_VALUE) break
                out += BoxRef(pos, headerLen, size.toInt(), size32, type)
                pos += size.toInt()
            }
            return out
        }

        private fun box(type: String, payload: ByteArray): ByteArray {
            val out = ByteArray(8 + payload.size)
            Mp4Boxes.writeU32(out, 0, (8 + payload.size).toLong())
            type.toByteArray(Charsets.ISO_8859_1).copyInto(out, 4)
            payload.copyInto(out, 8)
            return out
        }

        private fun dataAtom(typeIndicator: Int, payload: ByteArray): ByteArray {
            val body = ByteArray(8 + payload.size)
            Mp4Boxes.writeU32(body, 0, typeIndicator.toLong())
            payload.copyInto(body, 8)
            return box("data", body)
        }

        private fun textItem(fourCc: String, text: String): ByteArray =
            box(fourCc, dataAtom(1, text.toByteArray(Charsets.UTF_8)))

        private fun coverItem(image: ByteArray, isPng: Boolean): ByteArray =
            box("covr", dataAtom(if (isPng) 14 else 13, image))

        private fun freeformItem(name: String, text: String): ByteArray {
            val mean = box("mean", ByteArray(4) + MEAN.toByteArray(Charsets.UTF_8))
            val label = box("name", ByteArray(4) + name.toByteArray(Charsets.UTF_8))
            return box("----", mean + label + dataAtom(1, text.toByteArray(Charsets.UTF_8)))
        }

        private fun hdlrAtom(): ByteArray {
            val body = ByteArray(25)
            "mdir".toByteArray(Charsets.ISO_8859_1).copyInto(body, 8)
            return box("hdlr", body)
        }

        private fun ilstAtom(items: List<ByteArray>): ByteArray {
            val payload = ByteArray(items.sumOf { it.size })
            var p = 0
            items.forEach { it.copyInto(payload, p); p += it.size }
            return box("ilst", payload)
        }

        private fun metaAtom(ilst: ByteArray): ByteArray {
            val hdlr = hdlrAtom()
            val payload = ByteArray(4 + hdlr.size + ilst.size)
            hdlr.copyInto(payload, 4)
            ilst.copyInto(payload, 4 + hdlr.size)
            return box("meta", payload)
        }
    }

    internal object FlacTagger {
        private val MAGIC = "fLaC".toByteArray(Charsets.US_ASCII)
        private const val BLOCK_HEADER = 4
        private const val TYPE_STREAMINFO = 0
        private const val TYPE_PADDING = 1
        private const val TYPE_VORBIS_COMMENT = 4
        private const val TYPE_PICTURE = 6
        private val REPLACED = setOf(TYPE_PADDING, TYPE_VORBIS_COMMENT, TYPE_PICTURE)
        private const val MAX_BLOCK_BYTES = (1 shl 24) - 1
        private const val PICTURE_FRONT_COVER = 3

        fun tag(
            bytes: ByteArray,
            title: String,
            artist: String,
            album: String?,
            lyrics: String?,
            cover: ByteArray?,
            coverMime: String,
            wordLyrics: String? = null,
        ): ByteArray = runCatching {
            val done = header(bytes, title, artist, album, lyrics, cover, coverMime, wordLyrics)
                ?: return@runCatching bytes
            val out = ByteArrayOutputStream(done.first.size + (bytes.size - done.second))
            out.write(done.first)
            out.write(bytes, done.second, bytes.size - done.second)
            out.toByteArray()
        }.getOrDefault(bytes)

        private fun header(
            head: ByteArray,
            title: String,
            artist: String,
            album: String?,
            lyrics: String?,
            cover: ByteArray?,
            coverMime: String,
            wordLyrics: String?,
        ): Pair<ByteArray, Int>? {
            if (!head.regionMatches(0, MAGIC)) return null
            val blocks = mutableListOf<Triple<Int, Int, Int>>()
            var offset = MAGIC.size
            while (true) {
                if (offset + BLOCK_HEADER > head.size) return null
                val flags = head[offset].toInt() and 0xFF
                val length = ((head[offset + 1].toInt() and 0xFF) shl 16) or
                    ((head[offset + 2].toInt() and 0xFF) shl 8) or
                    (head[offset + 3].toInt() and 0xFF)
                val start = offset + BLOCK_HEADER
                if (start + length > head.size) return null
                blocks += Triple(flags and 0x7F, start, length)
                offset = start + length
                if (flags and 0x80 != 0) break
            }
            if (blocks.firstOrNull()?.first != TYPE_STREAMINFO) return null
            val additions = listOfNotNull(
                vorbisComment(title, artist, album, lyrics, wordLyrics)?.let { TYPE_VORBIS_COMMENT to it },
                cover?.takeIf { it.isNotEmpty() }?.let { TYPE_PICTURE to picture(it, coverMime) },
            ).filter { it.second.size <= MAX_BLOCK_BYTES }
            if (additions.isEmpty()) return null

            val chain = blocks.filterNot { it.first in REPLACED }
                .map { it.first to head.copyOfRange(it.second, it.second + it.third) } + additions
            val out = ByteArrayOutputStream(offset + additions.sumOf { it.second.size } + 64)
            out.write(MAGIC)
            chain.forEachIndexed { index, (type, payload) ->
                out.write(if (index == chain.lastIndex) type or 0x80 else type)
                out.write((payload.size ushr 16) and 0xFF)
                out.write((payload.size ushr 8) and 0xFF)
                out.write(payload.size and 0xFF)
                out.write(payload)
            }
            return out.toByteArray() to offset
        }

        private fun vorbisComment(title: String, artist: String, album: String?, lyrics: String?, wordLyrics: String?): ByteArray? {
            val fields = buildList {
                if (title.isNotBlank()) add("TITLE=$title")
                if (artist.isNotBlank()) add("ARTIST=$artist")
                if (!album.isNullOrBlank()) add("ALBUM=$album")
                if (!lyrics.isNullOrBlank()) add("LYRICS=$lyrics")
                if (!wordLyrics.isNullOrBlank()) add("$WORD_LYRICS_FIELD=$wordLyrics")
            }
            if (fields.isEmpty()) return null
            val out = ByteArrayOutputStream()
            val vendor = VENDOR.toByteArray(Charsets.UTF_8)
            out.writeLe(vendor.size)
            out.write(vendor)
            out.writeLe(fields.size)
            for (field in fields) {
                val enc = field.toByteArray(Charsets.UTF_8)
                out.writeLe(enc.size)
                out.write(enc)
            }
            return out.toByteArray()
        }

        private fun picture(cover: ByteArray, mime: String): ByteArray {
            val out = ByteArrayOutputStream(cover.size + 64)
            val mimeBytes = mime.toByteArray(Charsets.US_ASCII)
            out.writeBe(PICTURE_FRONT_COVER)
            out.writeBe(mimeBytes.size)
            out.write(mimeBytes)
            out.writeBe(0); out.writeBe(0); out.writeBe(0); out.writeBe(0); out.writeBe(0)
            out.writeBe(cover.size)
            out.write(cover)
            return out.toByteArray()
        }

        private fun ByteArrayOutputStream.writeLe(v: Int) {
            write(v and 0xFF); write((v ushr 8) and 0xFF); write((v ushr 16) and 0xFF); write((v ushr 24) and 0xFF)
        }

        private fun ByteArrayOutputStream.writeBe(v: Int) {
            write((v ushr 24) and 0xFF); write((v ushr 16) and 0xFF); write((v ushr 8) and 0xFF); write(v and 0xFF)
        }
    }

    internal object WebmTagger {
        private val EBML_HEADER_ID = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte())
        private val SEGMENT_ID = byteArrayOf(0x18, 0x53.toByte(), 0x80.toByte(), 0x67)
        private val ID_TAGS = byteArrayOf(0x12, 0x54, 0xC3.toByte(), 0x67)
        private val ID_TAG = byteArrayOf(0x73, 0x73)
        private val ID_TARGETS = byteArrayOf(0x63, 0xC0.toByte())
        private val ID_SIMPLETAG = byteArrayOf(0x67, 0xC8.toByte())
        private val ID_TAGNAME = byteArrayOf(0x45, 0xA3.toByte())
        private val ID_TAGSTRING = byteArrayOf(0x44, 0x87.toByte())
        private val ID_ATTACHMENTS = byteArrayOf(0x19, 0x41, 0xA4.toByte(), 0x69)
        private val ID_ATTACHEDFILE = byteArrayOf(0x61, 0xA7.toByte())
        private val ID_FILENAME = byteArrayOf(0x46, 0x6E)
        private val ID_FILEDESCRIPTION = byteArrayOf(0x46, 0x7E)
        private val ID_FILEMIMETYPE = byteArrayOf(0x46, 0x60)
        private val ID_FILEDATA = byteArrayOf(0x46, 0x5C)
        private val ID_FILEUID = byteArrayOf(0x46, 0xAE.toByte())

        fun tag(
            bytes: ByteArray,
            title: String,
            artist: String,
            album: String?,
            lyrics: String?,
            cover: ByteArray?,
            coverMime: String,
            wordLyrics: String? = null,
        ): ByteArray = runCatching {
            insert(bytes, buildTail(title, artist, album, lyrics, cover, coverMime, wordLyrics))
        }.getOrDefault(bytes)

        private fun insert(bytes: ByteArray, tail: ByteArray): ByteArray {
            if (tail.isEmpty()) return bytes
            if (bytes.size < 16 || !bytes.regionMatches(0, EBML_HEADER_ID)) return bytes
            val headerSize = readSize(bytes, EBML_HEADER_ID.size) ?: return bytes
            val segmentIdOffset = EBML_HEADER_ID.size + headerSize.second + headerSize.first.toInt()
            if (segmentIdOffset + 4 > bytes.size || !bytes.regionMatches(segmentIdOffset, SEGMENT_ID)) return bytes
            val segmentSize = readSize(bytes, segmentIdOffset + SEGMENT_ID.size) ?: return bytes
            val segmentContentStart = segmentIdOffset + SEGMENT_ID.size + segmentSize.second

            if (segmentSize.third) {
                return bytes.copyOf(bytes.size + tail.size).also { tail.copyInto(it, bytes.size) }
            }
            if (segmentContentStart + segmentSize.first != bytes.size.toLong()) return bytes
            val newSize = segmentSize.first + tail.size
            val maxForWidth = (1L shl (7 * segmentSize.second)) - 2
            if (newSize > maxForWidth) return bytes
            val out = bytes.copyOf(bytes.size + tail.size)
            tail.copyInto(out, bytes.size)
            writeVint(out, segmentIdOffset + SEGMENT_ID.size, newSize, segmentSize.second)
            return out
        }

        private fun buildTail(title: String, artist: String, album: String?, lyrics: String?, cover: ByteArray?, coverMime: String, wordLyrics: String?): ByteArray {
            var out = ByteArray(0)
            val simple = mutableListOf<ByteArray>()
            if (title.isNotBlank()) simple += simpleTag("TITLE", title)
            if (artist.isNotBlank()) simple += simpleTag("ARTIST", artist)
            if (!album.isNullOrBlank()) simple += simpleTag("ALBUM", album)
            if (!lyrics.isNullOrBlank()) simple += simpleTag("LYRICS", lyrics)
            if (!wordLyrics.isNullOrBlank()) simple += simpleTag(WORD_LYRICS_FIELD, wordLyrics)
            if (simple.isNotEmpty()) {
                val payload = simple.fold(elem(ID_TARGETS, ByteArray(0))) { acc, s -> acc + s }
                out += elem(ID_TAGS, elem(ID_TAG, payload))
            }
            if (cover != null && cover.isNotEmpty()) {
                val fileName = elem(ID_FILENAME, "cover.jpg".toByteArray(Charsets.UTF_8))
                val desc = elem(ID_FILEDESCRIPTION, "Cover (front)".toByteArray(Charsets.UTF_8))
                val mime = elem(ID_FILEMIMETYPE, coverMime.toByteArray(Charsets.US_ASCII))
                val uid = elem(ID_FILEUID, byteArrayOf(0, 0, 0, 0, 0, 0, 0, 1))
                val data = elem(ID_FILEDATA, cover)
                out += elem(ID_ATTACHMENTS, elem(ID_ATTACHEDFILE, fileName + desc + mime + uid + data))
            }
            return out
        }

        private fun simpleTag(name: String, value: String): ByteArray =
            elem(ID_SIMPLETAG, elem(ID_TAGNAME, name.toByteArray(Charsets.US_ASCII)) + elem(ID_TAGSTRING, value.toByteArray(Charsets.UTF_8)))

        private fun elem(id: ByteArray, payload: ByteArray): ByteArray =
            id + encodeVint(payload.size.toLong()) + payload

        private fun readSize(bytes: ByteArray, offset: Int): Triple<Long, Int, Boolean>? {
            if (offset >= bytes.size) return null
            val first = bytes[offset].toInt() and 0xFF
            var width = 1
            var mask = 0x80
            while (mask != 0 && (first and mask) == 0) { mask = mask shr 1; width++ }
            if (mask == 0 || offset + width > bytes.size) return null
            var value = (first and (mask - 1)).toLong()
            for (i in 1 until width) value = (value shl 8) or (bytes[offset + i].toLong() and 0xFF)
            return Triple(value, width, value == (1L shl (7 * width)) - 1)
        }

        private fun encodeVint(value: Long): ByteArray {
            var width = 1
            while (width < 8 && value > (1L shl (7 * width)) - 2) width++
            return ByteArray(width).also { writeVint(it, 0, value, width) }
        }

        private fun writeVint(bytes: ByteArray, offset: Int, value: Long, width: Int) {
            var v = value
            for (i in width - 1 downTo 0) { bytes[offset + i] = (v and 0xFF).toByte(); v = v shr 8 }
            bytes[offset] = (bytes[offset].toInt() or (0x80 shr (width - 1))).toByte()
        }
    }

    private fun ByteArray.regionMatches(offset: Int, other: ByteArray): Boolean {
        if (offset < 0 || offset + other.size > size) return false
        for (i in other.indices) if (this[offset + i] != other[i]) return false
        return true
    }
}
