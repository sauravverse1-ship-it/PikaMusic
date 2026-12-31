package com.nexamusic.music.ui.theme.comic

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a crisp `1080×1350` shareable **Pika Music Issue Cover** manga magazine PNG
 * featuring the actual album cover art, editorial badges, barcode, and registration ticks.
 */
suspend fun shareComicIssueCover(
    context: Context,
    title: String,
    artist: String,
    artworkUrl: String?,
    palette: PikaComicPalette,
    issueLabel: String = "ISSUE #02",
) {
    val outFile = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.deepInk.toArgb() }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.red.toArgb() }
        val greyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.inkGrey.toArgb() }
        val paperTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }

        // Background paper
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle print halftone edge dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.copy(alpha = 0.06f).toArgb()
        }
        var y = 24f
        while (y < h) {
            var x = if (((y / 28f).toInt() and 1) == 0) 20f else 34f
            while (x < w) {
                c.drawCircle(x, y, 2.2f, dotPaint)
                x += 28f
            }
            y += 28f
        }

        // Top editorial masthead
        val headerPaint = Paint(inkPaint).apply {
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        c.drawText("PIKA MUSIC", 64f, 102f, headerPaint)

        // Issue pill stamp
        val stampRect = RectF(w - 290f, 56f, w - 64f, 114f)
        c.drawRoundRect(stampRect, 8f, 8f, accentPaint)
        val strokePaint = Paint(inkPaint).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
        c.drawRoundRect(stampRect, 8f, 8f, strokePaint)
        val stampText = Paint(paperTextPaint).apply {
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(issueLabel, stampRect.centerX(), stampRect.centerY() + 9f, stampText)

        // Double newsprint rule
        c.drawRect(64f, 134f, w - 64f, 140f, inkPaint)
        c.drawRect(64f, 148f, w - 64f, 151f, inkPaint)

        // Album artwork plate
        val artRect = RectF(64f, 184f, w - 64f, 944f)
        // Offset shadow
        c.drawRoundRect(RectF(artRect.left + 12f, artRect.top + 12f, artRect.right + 12f, artRect.bottom + 12f), 14f, 14f, inkPaint)

        val artBitmap: Bitmap? = runCatching {
            if (!artworkUrl.isNullOrBlank()) {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .size(960)
                    .build()
                loader.execute(req).image?.toBitmap()
            } else null
        }.getOrNull()

        if (artBitmap != null) {
            val dst = Rect(artRect.left.toInt(), artRect.top.toInt(), artRect.right.toInt(), artRect.bottom.toInt())
            c.drawBitmap(artBitmap, null, dst, null)
        } else {
            c.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.blue.toArgb() })
        }
        c.drawRect(artRect, Paint(strokePaint).apply { strokeWidth = 8f })

        // Track Title & Artist
        val titlePaint = Paint(inkPaint).apply {
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cleanTitle = title.uppercase().let { if (it.length > 24) it.take(23) + "…" else it }
        c.drawText(cleanTitle, 64f, 1054f, titlePaint)

        val artistPaint = Paint(accentPaint).apply {
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        val cleanArtist = artist.let { if (it.length > 34) it.take(33) + "…" else it }
        c.drawText(cleanArtist, 64f, 1114f, artistPaint)

        // Bottom rule + Editorial barcode
        c.drawRect(64f, 1168f, w - 64f, 1172f, inkPaint)
        val metaPaint = Paint(greyPaint).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        c.drawText("COMIC UNIVERSE 2.0 • NOW SPINNING", 64f, 1236f, metaPaint)
        c.drawText("PIKA MUSIC AUDIO EDITION", 64f, 1272f, metaPaint)

        // Crisp decorative barcode bars
        var bx = w - 260f
        val barPattern = intArrayOf(4, 2, 6, 3, 2, 5, 3, 4, 2, 2, 6, 4, 3, 2, 5, 2, 3, 6, 2, 4)
        for (i in barPattern.indices) {
            val bw = barPattern[i] * 2f
            if (i % 2 == 0) {
                c.drawRect(bx, 1200f, bx + bw, 1276f, inkPaint)
            }
            bx += bw + 4f
        }

        // Corner registration ticks
        val t = Paint(inkPaint).apply { strokeWidth = 3f }
        c.drawLine(24f, 24f, 64f, 24f, t); c.drawLine(24f, 24f, 24f, 64f, t)
        c.drawLine(w - 64f, 24f, w - 24f, 24f, t); c.drawLine(w - 24f, 24f, w - 24f, 64f, t)
        c.drawLine(24f, h - 24f, 64f, h - 24f, t); c.drawLine(24f, h - 64f, 24f, h - 24f, t)
        c.drawLine(w - 64f, h - 24f, w - 24f, h - 24f, t); c.drawLine(w - 24f, h - 64f, w - 24f, h - 24f, t)

        val dir = File(context.cacheDir, "comic_cards").apply { mkdirs() }
        val file = File(dir, "pikamusic_issue_cover.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$title — $artist (via Pika Music Comic Universe 2.0)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Issue Cover"))
}

/**
 * Generates a crisp `1080×1350` multi-panel **Comic Lyric Strip PNG** with
 * up to 4 bold comic caption panels, header masthead, artwork thumbnail & barcode.
 */
suspend fun shareComicLyricPanel(
    context: Context,
    title: String,
    artist: String,
    lines: List<String>,
    artworkUrl: String?,
    palette: PikaComicPalette,
) {
    val cleanLines = lines.map { it.trim() }.filter { it.isNotBlank() }.take(4)
    if (cleanLines.isEmpty()) return
    val outFile = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.deepInk.toArgb() }
        val acc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.red.toArgb() }
        val paperTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val stroke = Paint(ink).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Subtle halftone grid
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.copy(alpha = 0.055f).toArgb() }
        var yy = 28f
        while (yy < h) {
            var xx = if (((yy / 32f).toInt() and 1) == 0) 20f else 36f
            while (xx < w) { c.drawCircle(xx, yy, 2.2f, dot); xx += 32f }
            yy += 32f
        }

        // Masthead
        val head = Paint(ink).apply { textSize = 36f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = 0.08f }
        c.drawText("PIKA MUSIC • LYRIC STRIP", 64f, 98f, head)
        c.drawRect(64f, 122f, w - 64f, 128f, ink)

        // Mini artwork & song info
        val artRect = RectF(64f, 158f, 204f, 298f)
        val artBmp = runCatching {
            if (!artworkUrl.isNullOrBlank()) {
                ImageLoader(context).execute(
                    ImageRequest.Builder(context).data(artworkUrl).allowHardware(false).size(280).build()
                ).image?.toBitmap()
            } else null
        }.getOrNull()
        if (artBmp != null) c.drawBitmap(artBmp, null, Rect(artRect.left.toInt(), artRect.top.toInt(), artRect.right.toInt(), artRect.bottom.toInt()), null)
        else c.drawRect(artRect, acc)
        c.drawRect(artRect, stroke)

        val tPaint = Paint(ink).apply { textSize = 40f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val aPaint = Paint(acc).apply { textSize = 28f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC) }
        c.drawText(title.uppercase().take(24), 234f, 214f, tPaint)
        c.drawText(artist.take(32), 234f, 262f, aPaint)

        // Stacked comic speech caption panels
        val panelTopStart = 352f
        val panelGap = 32f
        val availableH = 820f
        val panelH = (availableH - panelGap * (cleanLines.size - 1)) / cleanLines.size
        cleanLines.forEachIndexed { i, text ->
            val top = panelTopStart + i * (panelH + panelGap)
            val rect = RectF(64f, top, w - 64f, top + panelH)
            // Hard offset ink shadow
            c.drawRoundRect(RectF(rect.left + 10f, rect.top + 10f, rect.right + 10f, rect.bottom + 10f), 16f, 16f, ink)
            c.drawRoundRect(rect, 16f, 16f, if (i == 0) acc else bg)
            c.drawRoundRect(rect, 16f, 16f, stroke)
            val lp = if (i == 0) Paint(paperTxt) else Paint(ink)
            lp.textSize = if (cleanLines.size <= 3) 44f else 38f
            lp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val trimmed = if (text.length > 34) text.take(33) + "…" else text
            c.drawText(trimmed, rect.left + 38f, rect.centerY() + 14f, lp)
        }

        // Footer
        c.drawRect(64f, 1218f, w - 64f, 1222f, ink)
        val meta = Paint(ink).apply { textSize = 22f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = 0.08f }
        c.drawText("COMIC UNIVERSE 3.0 • PIKA MUSIC PRESS", 64f, 1278f, meta)

        val dir = File(context.cacheDir, "comic_cards").apply { mkdirs() }
        val file = File(dir, "pikamusic_lyric_strip.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$title — $artist (Lyric Strip via Pika Music)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Lyric Panel"))
}

/**
 * Generates a vertical `1080×1920` **9:16 Story Card PNG** ready for Instagram/WhatsApp Status:
 * bold editorial masthead, framed artwork, BPM/FX badge, title/artist, top 2 lyric lines & barcode.
 */
suspend fun shareComicStoryCard(
    context: Context,
    title: String,
    artist: String,
    artworkUrl: String?,
    palette: PikaComicPalette,
    metaBadge: String = "PIKA MUSIC • HI-FI",
    lyricHighlight: String? = null,
) {
    val outFile = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.deepInk.toArgb() }
        val acc = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.red.toArgb() }
        val grey = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.inkGrey.toArgb() }
        val paperTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.paper.toArgb() }
        val stroke = Paint(ink).apply { style = Paint.Style.STROKE; strokeWidth = 8f }

        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.copy(alpha = 0.055f).toArgb() }
        var yy = 32f
        while (yy < h) {
            var xx = if (((yy / 36f).toInt() and 1) == 0) 20f else 38f
            while (xx < w) { c.drawCircle(xx, yy, 2.5f, dot); xx += 36f }
            yy += 36f
        }

        // Top editorial masthead
        val head = Paint(ink).apply { textSize = 50f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = 0.08f }
        c.drawText("PIKA MUSIC PRESS", 68f, 152f, head)
        val stamp = RectF(w - 370f, 102f, w - 68f, 166f)
        c.drawRoundRect(stamp, 10f, 10f, acc)
        c.drawRoundRect(stamp, 10f, 10f, Paint(stroke).apply { strokeWidth = 5f })
        val stTxt = Paint(paperTxt).apply { textSize = 24f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        c.drawText(metaBadge.take(18), stamp.centerX(), stamp.centerY() + 9f, stTxt)
        c.drawRect(68f, 198f, w - 68f, 206f, ink)

        // Framed square artwork
        val artRect = RectF(68f, 256f, w - 68f, 1200f)
        c.drawRoundRect(RectF(artRect.left + 14f, artRect.top + 14f, artRect.right + 14f, artRect.bottom + 14f), 18f, 18f, ink)
        val artBmp = runCatching {
            if (!artworkUrl.isNullOrBlank()) {
                ImageLoader(context).execute(
                    ImageRequest.Builder(context).data(artworkUrl).allowHardware(false).size(960).build()
                ).image?.toBitmap()
            } else null
        }.getOrNull()
        if (artBmp != null) c.drawBitmap(artBmp, null, Rect(artRect.left.toInt(), artRect.top.toInt(), artRect.right.toInt(), artRect.bottom.toInt()), null)
        else c.drawRect(artRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.blue.toArgb() })
        c.drawRect(artRect, stroke)

        // Title & artist
        val tPaint = Paint(ink).apply { textSize = 62f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText(title.uppercase().let { if (it.length > 20) it.take(19) + "…" else it }, 68f, 1320f, tPaint)
        val aPaint = Paint(acc).apply { textSize = 44f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC) }
        c.drawText(artist.take(30), 68f, 1388f, aPaint)

        // Optional lyric pull-quote caption panel
        if (!lyricHighlight.isNullOrBlank()) {
            val lRect = RectF(68f, 1446f, w - 68f, 1608f)
            c.drawRoundRect(RectF(lRect.left + 8f, lRect.top + 8f, lRect.right + 8f, lRect.bottom + 8f), 14f, 14f, ink)
            c.drawRoundRect(lRect, 14f, 14f, bg)
            c.drawRoundRect(lRect, 14f, 14f, Paint(stroke).apply { strokeWidth = 5f })
            val lPaint = Paint(ink).apply { textSize = 36f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC) }
            val trimmed = lyricHighlight.trim().let { if (it.length > 42) it.take(41) + "…" else it }
            c.drawText("\"$trimmed\"", lRect.left + 32f, lRect.centerY() + 12f, lPaint)
        }

        // Bottom rule + barcode
        c.drawRect(68f, 1690f, w - 68f, 1696f, ink)
        val foot = Paint(grey).apply { textSize = 24f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = 0.08f }
        c.drawText("NOW SPINNING • COMIC UNIVERSE 4.0", 68f, 1756f, foot)
        c.drawText("PIKA MUSIC AUDIO EDITION", 68f, 1796f, foot)
        var bx = w - 270f
        intArrayOf(4, 2, 6, 3, 2, 5, 3, 4, 2, 2, 6, 4, 3, 2, 5, 2, 3, 6, 2, 4).forEachIndexed { i, bw ->
            val px = bw * 2f
            if (i % 2 == 0) c.drawRect(bx, 1726f, bx + px, 1806f, ink)
            bx += px + 4f
        }

        val dir = File(context.cacheDir, "comic_cards").apply { mkdirs() }
        val file = File(dir, "pikamusic_story_card.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        file
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$title — $artist (via Pika Music)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Story Card"))
}
