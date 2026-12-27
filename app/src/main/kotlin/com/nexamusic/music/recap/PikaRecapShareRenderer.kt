/**
 * Pika Music / NexaMusic Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.recap

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import kotlin.math.min

/**
 * Renders any Pika Recap slide to a crisp 1080×1920 PNG (or Summary Card to 1080×1080 PNG)
 * matching the on-screen frosted liquid-glass palette with "Made with Pika Music" watermark,
 * then opens the Android share sheet via FileProvider.
 */
object PikaRecapShareRenderer {

    suspend fun shareSlide(
        context: Context,
        data: RecapData,
        slideIndex: Int,
        square: Boolean = false,
    ) {
        val width = 1080
        val height = if (square) 1080 else 1920
        val bmp = withContext(Dispatchers.IO) {
            val topArt = fetchBitmap(context, data.topSongs.firstOrNull()?.thumbnailUrl)
            val artistArt = fetchBitmap(context, data.topArtists.firstOrNull()?.imageUrl)
            renderBitmap(width, height, data, slideIndex, topArt, artistArt, square)
        }
        val uri = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "recap_share").apply { mkdirs() }
            val file = File(dir, "pika_recap_${data.periodKey}_s${slideIndex}_${if (square) "sq" else "story"}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
            bmp.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${data.displayTitle} — ${NumberFormat.getIntegerInstance().format(data.totalMinutes)} minutes listened on Pika Music!",
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Pika Recap"))
    }

    private suspend fun fetchBitmap(context: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val req = ImageRequest.Builder(context)
                .data(url)
                .size(640, 640)
                .allowHardware(false)
                .build()
            (SingletonImageLoader.get(context).execute(req) as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    }

    private fun renderBitmap(
        w: Int,
        h: Int,
        data: RecapData,
        slideIndex: Int,
        topArt: Bitmap?,
        artistArt: Bitmap?,
        square: Boolean,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val nf = NumberFormat.getIntegerInstance()

        val base = data.palette.baseDarkHex.toInt() or 0xFF000000.toInt()
        val p1 = data.palette.primaryHex.toInt() or 0xFF000000.toInt()
        val p2 = data.palette.secondaryHex.toInt() or 0xFF000000.toInt()
        val p3 = data.palette.tertiaryHex.toInt() or 0xFF000000.toInt()

        // Rich maroon + artwork-tinted mesh background.
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(base, blend(base, p3, 0.25f), Color.parseColor("#0A0205")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Glowing ambient orbs.
        val orb = Paint(Paint.ANTI_ALIAS_FLAG)
        orb.shader = RadialGradient(w * 0.18f, h * 0.16f, w * 0.72f, withAlpha(p1, 130), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb)
        orb.shader = RadialGradient(w * 0.85f, h * 0.72f, w * 0.75f, withAlpha(p2, 95), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb)

        val pad = 76f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = if (square) 54f else 66f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 220)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = if (square) 30f else 36f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 165)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            textSize = if (square) 24f else 28f
        }
        val bigNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p2
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            textSize = if (square) 98f else 148f
        }

        // Top eyebrow label.
        mutedPaint.letterSpacing = 0.18f
        c.drawText("PIKA RECAP • ${data.yearLabel}", pad, if (square) 78f else 120f, mutedPaint)
        mutedPaint.letterSpacing = 0f

        when {
            square || slideIndex == 11 -> {
                // Summary Share Card (1080×1920 or 1080×1080).
                val heroSize = if (square) 240f else 360f
                val heroTop = if (square) 120f else 180f
                val heroBmp = artistArt ?: topArt
                drawGlassCard(c, RectF(pad, heroTop, w - pad, h - (if (square) 130f else 200f)), 44f, p1, p2)
                if (heroBmp != null) {
                    drawRoundedBitmap(c, heroBmp, RectF(pad + 44f, heroTop + 44f, pad + 44f + heroSize, heroTop + 44f + heroSize), 34f)
                }
                val infoX = pad + heroSize + 80f
                titlePaint.textSize = if (square) 46f else 54f
                c.drawText("Minutes Listened", infoX, heroTop + 108f, mutedPaint)
                bigNumPaint.textSize = if (square) 78f else 98f
                c.drawText(nf.format(data.totalMinutes), infoX, heroTop + 196f, bigNumPaint)
                bodyPaint.textSize = if (square) 26f else 32f
                c.drawText("${data.personality.emoji} ${data.personality.badge}", infoX, heroTop + 250f, bodyPaint)
                c.drawText("Top Genre: ${data.topGenres.firstOrNull()?.name ?: "Eclectic"}", infoX, heroTop + (if (square) 294f else 300f), mutedPaint)

                // Dual columns: Top 5 Songs & Top 5 Artists.
                val colsTop = heroTop + heroSize + 86f
                val colW = (w - pad * 2f - 108f) / 2f
                bodyPaint.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
                bodyPaint.textSize = if (square) 26f else 32f
                c.drawText("TOP SONGS", pad + 44f, colsTop, bodyPaint)
                c.drawText("TOP ARTISTS", pad + 64f + colW, colsTop, bodyPaint)
                bodyPaint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                val rowStep = if (square) 58f else 84f
                data.topSongs.take(5).forEachIndexed { idx, s ->
                    val y = colsTop + 56f + idx * rowStep
                    val line = TextUtils.ellipsize("${idx + 1}. ${s.title}", bodyPaint, colW - 12f, TextUtils.TruncateAt.END).toString()
                    c.drawText(line, pad + 44f, y, bodyPaint)
                }
                data.topArtists.take(5).forEachIndexed { idx, a ->
                    val y = colsTop + 56f + idx * rowStep
                    val line = TextUtils.ellipsize("${idx + 1}. ${a.name}", bodyPaint, colW - 12f, TextUtils.TruncateAt.END).toString()
                    c.drawText(line, pad + 64f + colW, y, bodyPaint)
                }

                if (!square) {
                    val footTop = h - 380f
                    mutedPaint.textSize = 30f
                    c.drawText("${nf.format(data.totalPlays)} plays  •  ${data.uniqueArtists} artists  •  Listening Age ${data.listeningAge}", pad + 44f, footTop, mutedPaint)
                    data.biggestDay?.let {
                        c.drawText("Biggest day: ${it.dateLabel} (${nf.format(it.minutes)} min)", pad + 44f, footTop + 48f, mutedPaint)
                    }
                }
            }
            slideIndex == 1 -> {
                c.drawText("You listened for", pad, 460f, titlePaint)
                c.drawText(nf.format(data.totalMinutes), pad, 650f, bigNumPaint)
                c.drawText("minutes", pad, 740f, titlePaint)
                c.drawText("That's ${String.format("%.1f", data.daysListened)} days of nonstop music", pad, 860f, bodyPaint)
                c.drawText("${nf.format(data.totalPlays)} plays  •  ${data.uniqueSongs} unique songs", pad, 924f, mutedPaint)
            }
            slideIndex == 3 -> {
                c.drawText("Your Top 5 Songs", pad, 260f, titlePaint)
                if (topArt != null) {
                    drawRoundedBitmap(c, topArt, RectF(pad, 320f, pad + 260f, 580f), 32f)
                }
                data.topSongs.take(5).forEachIndexed { i, s ->
                    val y = 700f + i * 165f
                    drawGlassCard(c, RectF(pad, y - 82f, w - pad, y + 48f), 28f, p1, p2)
                    c.drawText("#${i + 1}", pad + 34f, y, titlePaint.apply { textSize = 48f })
                    val t = TextUtils.ellipsize(s.title, bodyPaint, w - pad * 2f - 170f, TextUtils.TruncateAt.END).toString()
                    c.drawText(t, pad + 130f, y - 14f, bodyPaint)
                    c.drawText("${s.artistName}  •  ${s.playCount} plays", pad + 130f, y + 28f, mutedPaint)
                }
            }
            slideIndex == 4 -> {
                c.drawText("Your Top 5 Artists", pad, 260f, titlePaint)
                data.topArtists.take(5).forEachIndexed { i, a ->
                    val y = 420f + i * 190f
                    drawGlassCard(c, RectF(pad, y - 84f, w - pad, y + 54f), 28f, p1, p3)
                    c.drawText("#${i + 1}", pad + 34f, y, titlePaint.apply { textSize = 50f })
                    val t = TextUtils.ellipsize(a.name, bodyPaint, w - pad * 2f - 170f, TextUtils.TruncateAt.END).toString()
                    c.drawText(t, pad + 130f, y - 14f, bodyPaint)
                    c.drawText("${nf.format(a.minutes)} min  •  ${a.playCount} plays", pad + 130f, y + 28f, mutedPaint)
                }
            }
            slideIndex == 7 -> {
                drawGlassCard(c, RectF(pad, 380f, w - pad, 1340f), 44f, p1, p2)
                c.drawText(data.personality.emoji, w / 2f - 70f, 620f, TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 140f })
                c.drawText(data.personality.badge, pad + 56f, 800f, bigNumPaint.apply { textSize = 74f })
                c.drawText(data.personality.title, pad + 56f, 900f, titlePaint.apply { textSize = 56f })
                c.drawText(
                    TextUtils.ellipsize(data.personality.subtitle, bodyPaint, w - pad * 2f - 112f, TextUtils.TruncateAt.END).toString(),
                    pad + 56f, 980f, bodyPaint,
                )
            }
            else -> {
                c.drawText(data.displayTitle, pad, 340f, titlePaint)
                if (topArt != null) {
                    drawRoundedBitmap(c, topArt, RectF(w / 2f - 280f, 440f, w / 2f + 280f, 1000f), 48f)
                }
                c.drawText(nf.format(data.totalMinutes), pad, 1210f, bigNumPaint)
                c.drawText("minutes of music", pad, 1290f, bodyPaint)
                c.drawText("${data.personality.emoji} ${data.personality.title}", pad, 1390f, bodyPaint)
                data.topSongs.firstOrNull()?.let {
                    c.drawText("#1: ${it.title} — ${it.artistName}", pad, 1460f, mutedPaint)
                }
            }
        }

        // Branding watermark on every exported image.
        val wm = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 210)
            typeface = Typeface.create("sans-serif-bold", Typeface.NORMAL)
            textSize = if (square) 24f else 28f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Made with Pika Music", w / 2f, h - (if (square) 54f else 90f), wm)
        return bmp
    }

    private fun drawGlassCard(c: Canvas, rect: RectF, radius: Float, c1: Int, c2: Int) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 22)
        }
        c.drawRoundRect(rect, radius, radius, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(withAlpha(c1, 165), withAlpha(Color.WHITE, 90), withAlpha(c2, 140)),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRoundRect(rect, radius, radius, stroke)
    }

    private fun drawRoundedBitmap(c: Canvas, bmp: Bitmap, dst: RectF, radius: Float) {
        val scaled = Bitmap.createScaledBitmap(bmp, dst.width().toInt().coerceAtLeast(1), dst.height().toInt().coerceAtLeast(1), true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        c.save()
        c.translate(dst.left, dst.top)
        c.drawRoundRect(RectF(0f, 0f, dst.width(), dst.height()), radius, radius, paint)
        c.restore()
        if (scaled !== bmp) scaled.recycle()
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun blend(a: Int, b: Int, ratio: Float): Int {
        val inv = 1f - ratio
        return Color.rgb(
            (Color.red(a) * inv + Color.red(b) * ratio).toInt().coerceIn(0, 255),
            (Color.green(a) * inv + Color.green(b) * ratio).toInt().coerceIn(0, 255),
            (Color.blue(a) * inv + Color.blue(b) * ratio).toInt().coerceIn(0, 255),
        )
    }
}
