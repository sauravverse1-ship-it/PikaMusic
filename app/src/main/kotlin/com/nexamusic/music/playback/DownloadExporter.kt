/**
 * NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.playback

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.PlaceholderDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import com.nexamusic.music.playback.tagger.AudioTaggers
import com.nexamusic.music.utils.YTPlayerUtils
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** Exports a copy of downloaded audio and optional sidecars to shared storage. */
object DownloadExporter {
    const val FOLDER = "Music/PikaMusic"

    /** Cover and canvas files live in a hidden folder so Gallery never lists them next to the audio. */
    private const val ART_FOLDER = "Music/PikaMusic/.artwork"

    /** Legacy folder kept only so LocalAudioScanner ignores older exported files. */
    const val LEGACY_FOLDER = "Download/PikaMusic"

    class Package(
        val songId: String,
        val title: String,
        val artist: String,
        val album: String?,
        val audioMimeType: String?,
        val lyrics: String?,
        val coverUrl: String?,
        val video: YTPlayerUtils.VideoStream?,
    )

    private val taggingLock = Any()
    private const val MAX_TAG_BYTES = 64 * 1024 * 1024

    fun export(context: Context, cache: Cache, pkg: Package): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val mime = pkg.audioMimeType?.substringBefore(';')?.trim().takeUnless { it.isNullOrEmpty() } ?: "audio/mp4"
        val ext = extensionFor(mime)
        val base = exportBaseName(pkg.artist, pkg.title)

        // Download original high-res album artwork ONCE so it can be embedded directly
        // inside the exported audio file (covr / FLAC PICTURE / WebM Attachment) AND saved as a sidecar.
        val coverBytes: ByteArray? = pkg.coverUrl?.takeIf { it.isNotBlank() }?.let { url ->
            runCatching {
                val out = ByteArrayOutputStream()
                fetch(largeCover(url)) { it.copyTo(out) }
                out.toByteArray().takeIf { it.isNotEmpty() }
            }.onFailure { Timber.w(it, "Failed to fetch cover art for %s", base) }.getOrNull()
        }

        val audio = synchronized(taggingLock) {
            write(context, "$base.$ext", mime, pkg = pkg) { outStream ->
                val source = CacheDataSource(cache, PlaceholderDataSource.INSTANCE)
                val rawOut = ByteArrayOutputStream()
                try {
                    source.open(DataSpec.Builder().setUri(pkg.songId.toUri()).setKey(pkg.songId).build())
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = source.read(buffer, 0, buffer.size)
                        if (n == androidx.media3.common.C.RESULT_END_OF_INPUT) break
                        if (n == 0) throw IOException("Download cache read made no progress")
                        rawOut.write(buffer, 0, n)
                    }
                } finally {
                    source.close()
                }
                val rawBytes = rawOut.toByteArray()
                val finalBytes = if (AudioTaggers.carriesTags(ext) && rawBytes.size <= MAX_TAG_BYTES) {
                    AudioTaggers.embed(
                        extension = ext,
                        bytes = rawBytes,
                        title = pkg.title,
                        artist = pkg.artist,
                        album = pkg.album,
                        lyrics = pkg.lyrics,
                        cover = coverBytes,
                        coverIsPng = coverBytes?.let(AudioTaggers::isPng) == true,
                    )
                } else {
                    rawBytes
                }
                outStream.write(finalBytes)
            }
        } ?: return null
        pkg.lyrics?.takeIf { it.isNotBlank() }?.let { text ->
            write(context, "$base.lrc", "application/octet-stream") { it.write(text.toByteArray()) }
        }
        if (coverBytes != null) {
            ensureNoMedia(context)
            write(context, "$base.jpg", "application/octet-stream", ART_FOLDER) { it.write(coverBytes) }
        }
        pkg.video?.let { v ->
            ensureNoMedia(context)
            write(context, "$base.${extensionFor(v.mimeType)}", "application/octet-stream", ART_FOLDER) { out -> fetch(v.url) { it.copyTo(out) } }
        }
        return audio
    }

    private fun fetch(url: String, consume: (InputStream) -> Unit) {
        val request = okhttp3.Request.Builder().url(url).build()
        YTPlayerUtils.httpClient.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            consume(response.body.byteStream())
        }
    }

    /** A `.nomedia` marker keeps the scanner, and so Gallery, out of the artwork folder. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun ensureNoMedia(context: Context) {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val exists = resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
            arrayOf("$ART_FOLDER/", ".nomedia"),
            null,
        )?.use { it.moveToFirst() } == true
        if (!exists) write(context, ".nomedia", "application/octet-stream", ART_FOLDER) { }
    }

    /** Keep the MediaStore row hidden until writing succeeds. Handles Android 10–16 audio/webm rejections cleanly (BitChord parity). */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun write(
        context: Context,
        name: String,
        mime: String,
        folder: String = FOLDER,
        pkg: Package? = null,
        body: (java.io.OutputStream) -> Unit,
    ): Uri? {
        val resolver = context.contentResolver
        // MediaStore.Audio.Media refuses audio/webm on many Android 10–16 devices.
        val isAudioMime = mime.startsWith("audio/") && folder == FOLDER
        val audioCollectionSupported = isAudioMime && mime != "audio/webm"
        val primaryCollection = if (audioCollectionSupported) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }

        fun insertInto(collection: Uri, isAudioCol: Boolean): Uri? {
            runCatching {
                resolver.query(
                    collection,
                    arrayOf(MediaStore.MediaColumns._ID),
                    "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
                    arrayOf("$folder/", name),
                    null,
                )?.use { c -> if (c.moveToFirst()) resolver.delete(android.content.ContentUris.withAppendedId(collection, c.getLong(0)), null, null) }
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                if (isAudioCol) {
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    if (pkg != null) {
                        if (pkg.title.isNotBlank()) put(MediaStore.Audio.Media.TITLE, pkg.title)
                        if (pkg.artist.isNotBlank()) put(MediaStore.Audio.Media.ARTIST, pkg.artist)
                        if (!pkg.album.isNullOrBlank()) put(MediaStore.Audio.Media.ALBUM, pkg.album)
                    }
                }
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            return runCatching { resolver.insert(collection, values) }.getOrNull()
        }

        val uri = insertInto(primaryCollection, audioCollectionSupported)
            ?: (if (audioCollectionSupported) insertInto(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), false) else null)
            ?: return null
        return try {
            resolver.openOutputStream(uri)?.use(body) ?: error("No output stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            uri
        } catch (e: Exception) {
            Timber.e(e, "Export of %s failed", name)
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }
}

private val invalidFileNameCharacters = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
private val coverSizeSuffix = Regex("=w\\d+-h\\d+[^/]*$")

internal fun exportBaseName(artist: String, title: String): String =
    listOf(artist, title).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "Untitled" }
        .replace(invalidFileNameCharacters, "_").trim().take(120)

internal fun extensionFor(mimeType: String): String = when {
    "flac" in mimeType -> "flac"
    "video/webm" in mimeType -> "webm"
    "video/" in mimeType -> "mp4"
    "webm" in mimeType -> "webm"
    "mpeg" in mimeType || "mp3" in mimeType -> "mp3"
    "ogg" in mimeType -> "ogg"
    else -> "m4a"
}

internal fun largeCover(url: String): String =
    url.replace(coverSizeSuffix, "=w1200-h1200-l90-rj")
