/**
 * Ported from TeamBitChord/BitChord LyricsShareCard.kt for Pika Music.
 * Software Bitmap + android.graphics.Canvas renderer supporting both compact
 * auto-height cards and 1080x1920 9:16 frosted Story layouts with exact
 * word-synced sweep, feather, lift, and held-word bloom glow.
 */

package com.nexamusic.music.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.res.ResourcesCompat
import com.nexamusic.music.R
import com.nexamusic.music.ui.replay.Fonts
import com.nexamusic.music.ui.replay.drawArtwork
import com.nexamusic.music.ui.replay.ellipsised
import com.nexamusic.music.ui.replay.loadBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

internal suspend fun renderLyricsShareCard(
    context: Context,
    card: LyricsShareRequest,
    story: Boolean = false,
    showLogo: Boolean = true,
    transparent: Boolean = false,
    fallbackTopColor: Int = 0xFF4A1024.toInt(),
    fallbackBottomColor: Int = 0xFF14060B.toInt(),
): Bitmap = lyricsCardPainter(
    context, card, story, showLogo, transparent, fallbackTopColor, fallbackBottomColor,
).render(null)

internal suspend fun lyricsCardPainter(
    context: Context,
    card: LyricsShareRequest,
    story: Boolean = false,
    showLogo: Boolean = true,
    transparent: Boolean = false,
    fallbackTopColor: Int = 0xFF4A1024.toInt(),
    fallbackBottomColor: Int = 0xFF14060B.toInt(),
): LyricsCardPainter = withContext(Dispatchers.Default) {
    val type = Fonts(context)
    val cover = card.artworkUrl?.let { loadBitmap(context, it) }
    val layout = if (story) {
        layoutStory(context, type, card, cover, showLogo, transparent, fallbackTopColor, fallbackBottomColor)
    } else {
        layoutCard(context, type, card, cover, showLogo, transparent, fallbackTopColor, fallbackBottomColor)
    }
    LyricsCardPainter(layout, card.lines)
}

internal class PlacedRow internal constructor(val row: ShareRow, val x: Float, val baseline: Float)

internal class CardLayout internal constructor(
    val width: Int,
    val height: Int,
    val base: Bitmap,
    val rows: List<PlacedRow>,
)

private fun place(plan: SharePlan, x: Float, top: Float): List<PlacedRow> {
    var y = top
    return plan.rows.map { row ->
        val baseline = y + row.gapBefore - row.paint.ascent() +
            if (row.isGap) row.paint.textSize * GAP_MARKER_OFFSET else 0f
        y += row.gapBefore + row.height
        PlacedRow(row, x, baseline)
    }
}

private fun drawPikaMark(
    canvas: Canvas,
    context: Context,
    right: Float,
    baseline: Float,
    heightPx: Float = 38f,
    tint: Int = 0xE6FFFFFF.toInt(),
) {
    val mark = runCatching {
        ResourcesCompat.getDrawable(context.resources, R.drawable.nexamusic_logo_mark, null)
    }.getOrNull() ?: return
    val w = heightPx * mark.intrinsicWidth / mark.intrinsicHeight.coerceAtLeast(1)
    mark.mutate().apply {
        setTint(tint)
        setBounds((right - w).toInt(), (baseline - heightPx).toInt(), right.toInt(), baseline.toInt())
        draw(canvas)
    }
}

private fun layoutCard(
    context: Context,
    type: Fonts,
    card: LyricsShareRequest,
    cover: Bitmap?,
    showLogo: Boolean,
    transparent: Boolean,
    topColor: Int,
    bottomColor: Int,
): CardLayout {
    val headTop = if (showLogo) HEADER_BOTTOM + GAP_ABOVE_BODY else FOOTER_PAD
    val frameRoom = MAX_CARD_H - FOOTER_THUMB - FOOTER_PAD - GAP_BELOW_BODY - headTop
    val plan = fittestPlan(type, card.lines, frameRoom)
    val bodyTop = headTop
    val bodyBottom = bodyTop + plan.content
    val cardH = bodyBottom + GAP_BELOW_BODY + FOOTER_THUMB + FOOTER_PAD

    val bitmap = Bitmap.createBitmap(CARD_W, cardH.roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (!transparent) drawPlayerBackdrop(canvas, card.backdrop, cover, cardH, topColor, bottomColor)

    if (showLogo) {
        val brand = type.heading(46f, 0xE6FFFFFF.toInt()).apply {
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(BRAND, CARD_W - CARD_MARGIN, HEADER_BASELINE, brand)
        drawPikaMark(
            canvas = canvas,
            context = context,
            right = CARD_W - CARD_MARGIN - brand.measureText(BRAND) - LOGO_GAP,
            baseline = HEADER_BASELINE + 2f,
            heightPx = 38f,
            tint = 0xE6FFFFFF.toInt(),
        )
    }

    val thumbY = cardH - FOOTER_PAD - FOOTER_THUMB
    drawArtwork(canvas, cover, card.song.title, CARD_MARGIN, thumbY, FOOTER_THUMB, false)
    val textX = CARD_MARGIN + FOOTER_THUMB + 34f
    val room = CARD_W - CARD_MARGIN - textX
    val title = type.body(50f, Color.WHITE, bold = true)
    canvas.drawText(ellipsised(card.song.title, title, room), textX, thumbY + 74f, title)
    val artist = type.body(42f, 0x99FFFFFF.toInt())
    canvas.drawText(ellipsised(card.song.artist, artist, room), textX, thumbY + 132f, artist)

    return CardLayout(bitmap.width, bitmap.height, bitmap, place(plan, CARD_MARGIN, bodyTop))
}

private fun layoutStory(
    context: Context,
    type: Fonts,
    card: LyricsShareRequest,
    cover: Bitmap?,
    showLogo: Boolean,
    transparent: Boolean,
    topColor: Int,
    bottomColor: Int,
): CardLayout {
    val height = MAX_CARD_H
    val bitmap = Bitmap.createBitmap(CARD_W, height.roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (!transparent) drawPlayerBackdrop(canvas, card.backdrop, cover, height, topColor, bottomColor)

    val left = (CARD_W - STORY_PANEL_W) / 2f
    val contentW = STORY_PANEL_W - STORY_PAD * 2
    val bandH = STORY_BAND_PAD * 2 + STORY_THUMB
    val lyricRoom = STORY_PANEL_MAX_H - STORY_PAD * 2 - bandH
    val plan = fittestPlan(type, card.lines, lyricRoom, contentW, STORY_LADDER)
    val panelH = STORY_PAD + plan.content + STORY_PAD + bandH
    val top = (height - panelH) / 2f
    val panel = RectF(left, top, left + STORY_PANEL_W, top + panelH)

    // Frosted glass panel: dark anchor + translucent white veil + lighter footer band + hairline rim
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    fill.color = 0x12000000
    canvas.drawRoundRect(panel, STORY_RADIUS, STORY_RADIUS, fill)
    fill.color = 0x1FFFFFFF
    canvas.drawRoundRect(panel, STORY_RADIUS, STORY_RADIUS, fill)

    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x33FFFFFF
    }
    val bandTop = panel.bottom - bandH
    canvas.save()
    canvas.clipPath(Path().apply { addRoundRect(panel, STORY_RADIUS, STORY_RADIUS, Path.Direction.CW) })
    fill.color = 0x1AFFFFFF
    canvas.drawRect(panel.left, bandTop, panel.right, panel.bottom, fill)
    canvas.restore()
    canvas.drawRoundRect(panel, STORY_RADIUS, STORY_RADIUS, rim)

    val x = left + STORY_PAD
    val thumbY = bandTop + STORY_BAND_PAD
    drawArtwork(canvas, cover, card.song.title, x, thumbY, STORY_THUMB, false)
    val textX = x + STORY_THUMB + 28f
    val room = left + STORY_PANEL_W - STORY_PAD - textX
    val title = type.body(36f, Color.WHITE, bold = true)
    val artist = type.body(36f, 0xE6FFFFFF.toInt())
    val lineCount = if (showLogo) 3 else 2
    val lineH = 44f
    var baseline = thumbY + (STORY_THUMB - lineH * lineCount) / 2f + lineH - 10f
    canvas.drawText(ellipsised(card.song.title, title, room), textX, baseline, title)
    baseline += lineH
    canvas.drawText(ellipsised(card.song.artist, artist, room), textX, baseline, artist)
    if (showLogo) {
        baseline += lineH
        val brand = type.body(30f, 0xA6FFFFFF.toInt(), bold = true)
        val mark = runCatching {
            ResourcesCompat.getDrawable(context.resources, R.drawable.nexamusic_logo_mark, null)
        }.getOrNull()
        var brandX = textX
        if (mark != null) {
            val markH = 24f
            val markW = markH * mark.intrinsicWidth / mark.intrinsicHeight.coerceAtLeast(1)
            mark.mutate().apply {
                setTint(0xA6FFFFFF.toInt())
                setBounds(
                    brandX.toInt(),
                    (baseline - markH + 2f).toInt(),
                    (brandX + markW).toInt(),
                    (baseline + 2f).toInt(),
                )
                draw(canvas)
            }
            brandX += markW + 8f
        }
        canvas.drawText(BRAND, brandX, baseline, brand)
    }
    return CardLayout(bitmap.width, bitmap.height, bitmap, place(plan, x, top + STORY_PAD))
}

internal class LyricsCardPainter internal constructor(
    private val layout: CardLayout,
    private val lines: List<LyricsShareLine>,
) {
    val width: Int get() = layout.width
    val height: Int get() = layout.height

    private val basePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val scratch = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fade = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val growth = ShareCharGrowth()

    private val rank = IntArray(lines.size).also { ranks ->
        var next = 0
        lines.forEachIndexed { index, line -> ranks[index] = if (line.isGap) -1 else next++ }
    }

    fun render(positionMs: Long?, into: Bitmap? = null): Bitmap {
        val bitmap = into ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        drawOn(Canvas(bitmap), positionMs)
        return bitmap
    }

    fun drawOn(canvas: Canvas, positionMs: Long?) {
        canvas.drawBitmap(layout.base, 0f, 0f, basePaint)
        val active = positionMs?.let(::activeLine) ?: -1
        for (placed in layout.rows) drawRow(canvas, placed, positionMs, active)
    }

    private fun activeLine(positionMs: Long): Int {
        var first = -1
        var last = -1
        lines.forEachIndexed { index, line ->
            if (line.isGap) return@forEachIndexed
            val start = line.startMs ?: line.timing?.timeMs ?: return@forEachIndexed
            if (first < 0) first = index
            if (positionMs >= start) last = index
        }
        return if (last >= 0) last else first
    }

    private fun drawRow(canvas: Canvas, placed: PlacedRow, positionMs: Long?, active: Int) {
        val row = placed.row
        val line = lines.getOrNull(row.line)
        if (positionMs == null || row.isGap || line == null || active < 0) {
            canvas.drawText(row.text, placed.x, placed.baseline, row.paint)
            return
        }
        val timing = line.timing
        val distance = abs(rank[row.line] - rank[active]).coerceAtMost(LINE_FALLOFF.lastIndex)
        val alpha = row.paint.alpha * LINE_FALLOFF[distance]
        val start = line.startMs ?: timing?.timeMs ?: 0L
        val swept = timing != null && timing.isWordSynced && !row.rtl

        if (!swept) {
            val lit = if (positionMs >= start) 1f else UNSUNG_ALPHA
            scratch.set(row.paint)
            scratch.alpha = (alpha * lit).roundToInt()
            canvas.drawText(row.text, placed.x, placed.baseline, scratch)
            return
        }
        val wordTiming = timing!!
        val revealedInLine = if (row.isSub) {
            val lead = wordTiming.text.length.coerceAtLeast(1)
            (wordTiming.revealedChars(positionMs) / lead).coerceIn(0f, 1f) * (line.subText?.length ?: 0)
        } else {
            wordTiming.revealedChars(positionMs)
        }
        val revealed = (revealedInLine - row.start).coerceIn(0f, row.text.length.toFloat())
        val sung = positionMs >= wordTiming.endMs
        val dim = if (sung) 1f else UNSUNG_ALPHA
        val lifts = !row.isSub

        scratch.set(row.paint)
        scratch.alpha = (alpha * dim).roundToInt()
        drawPieces(canvas, placed, scratch, positionMs, wordTiming, lifts, bloom = false)
        if (revealed <= 0f || (sung && revealed >= row.text.length)) return

        scratch.alpha = alpha.roundToInt()
        if (revealed >= row.text.length) {
            drawPieces(canvas, placed, scratch, positionMs, wordTiming, lifts, bloom = true)
            return
        }
        val size = row.paint.textSize
        val edge = placed.x + sweepX(row, revealed, if (row.isSub) emptyList() else wordTiming.sweepSpans)
        val feather = minOf(size * FEATHER_RATIO, edge - placed.x)
        val top = placed.baseline + row.paint.ascent() - size * HEADROOM_RATIO
        val bottom = placed.baseline + row.paint.descent() + size * 0.1f
        val save = canvas.saveLayer(0f, top, layout.width.toFloat(), bottom, null)
        canvas.clipRect(0f, top, edge + feather, bottom)
        drawPieces(canvas, placed, scratch, positionMs, wordTiming, lifts, bloom = true)
        if (feather > 0.5f) {
            fade.shader = LinearGradient(
                edge, 0f, edge + feather, 0f,
                Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, top, layout.width.toFloat(), bottom, fade)
        }
        canvas.restoreToCount(save)
    }

    private fun drawPieces(
        canvas: Canvas,
        placed: PlacedRow,
        paint: Paint,
        positionMs: Long,
        timing: ShareLyricTiming,
        lifts: Boolean,
        bloom: Boolean,
    ) {
        val row = placed.row
        val text = row.text
        if (!lifts) {
            canvas.drawText(text, placed.x, placed.baseline, paint)
            return
        }
        val size = paint.textSize
        val rise = size * RISE_RATIO
        val rowStart = row.start
        val rowEnd = rowStart + text.length
        fun run(from: Int, to: Int, dy: Float) {
            if (to <= from) return
            canvas.drawText(text, from, to, placed.x + paint.measureText(text, 0, from), placed.baseline + dy, paint)
        }
        var cursor = 0
        timing.wordSpans.forEachIndexed { index, span ->
            val from = maxOf(span.first, rowStart) - rowStart
            val to = minOf(span.last + 1, rowEnd) - rowStart
            if (to <= from) return@forEachIndexed
            run(cursor, from, 0f)
            val grow = timing.growingAt(index)
            if (grow != null && positionMs >= grow.startMs && positionMs <= grow.restsAtMs) {
                for (k in from until to) {
                    val letter = rowStart + k - span.first
                    grow.sampleInto(letter, positionMs, growth)
                    val left = placed.x + paint.measureText(text, 0, k)
                    val w = paint.measureText(text, k, k + 1)
                    val cx = left + w / 2f + growth.shift * size
                    val y = placed.baseline - growth.rise * rise
                    canvas.save()
                    canvas.scale(growth.scale, growth.scale, cx, y)
                    if (bloom && growth.bloom > 0.01f) {
                        glow.set(paint)
                        glow.alpha = (paint.alpha * growth.bloom.coerceAtMost(1f)).roundToInt()
                        glow.maskFilter = BlurMaskFilter(size * GLOW_RATIO, BlurMaskFilter.Blur.NORMAL)
                        canvas.drawText(text, k, k + 1, cx - w / 2f, y, glow)
                    }
                    canvas.drawText(text, k, k + 1, cx - w / 2f, y, paint)
                    canvas.restore()
                }
            } else {
                run(from, to, -timing.wordLift(index, positionMs) * rise)
            }
            cursor = to
        }
        run(cursor, text.length, 0f)
    }

    private fun sweepX(row: ShareRow, chars: Float, spans: List<IntRange>): Float {
        val text = row.text
        val paint = row.paint
        val at = row.start + chars
        val piece = spans.firstOrNull { at >= it.first && at < it.last + 1 }
        if (piece != null && piece.first >= row.start && piece.last + 1 <= row.start + text.length) {
            val from = paint.measureText(text, 0, piece.first - row.start)
            val to = paint.measureText(text, 0, piece.last + 1 - row.start)
            return from + (to - from) * (at - piece.first) / (piece.last + 1 - piece.first).coerceAtLeast(1)
        }
        val k = chars.toInt().coerceIn(0, text.length)
        val here = paint.measureText(text, 0, k)
        val next = paint.measureText(text, 0, (k + 1).coerceAtMost(text.length))
        return here + (next - here) * (chars - k)
    }
}

internal fun renderLyricsShareBackdrop(
    card: LyricsShareRequest,
    height: Int,
    fallbackCover: Bitmap? = null,
    topColor: Int = 0xFF4A1024.toInt(),
    bottomColor: Int = 0xFF14060B.toInt(),
): Bitmap {
    val bitmap = Bitmap.createBitmap(CARD_W, height, Bitmap.Config.ARGB_8888)
    drawPlayerBackdrop(Canvas(bitmap), card.backdrop, fallbackCover, height.toFloat(), topColor, bottomColor)
    return bitmap
}

/**
 * Draws the player's blurred backdrop, or a softly box-blurred copy of the album cover
 * over the palette gradient so the card is ALWAYS rich and luminous even when no
 * pre-captured GPU backdrop is available.
 */
private fun drawPlayerBackdrop(
    canvas: Canvas,
    backdrop: ImageBitmap?,
    cover: Bitmap?,
    height: Float,
    topColor: Int,
    bottomColor: Int,
) {
    val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, 0f, height, topColor, bottomColor, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, CARD_W.toFloat(), height, grad)

    val source = backdrop?.asAndroidBitmap() ?: cover?.let(::softBlurCover) ?: return
    val image = if (source.config == Bitmap.Config.HARDWARE) {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return
    } else {
        source
    }
    val scale = maxOf(CARD_W / image.width.toFloat(), height / image.height)
    val w = image.width * scale
    val h = image.height * scale
    val dst = RectF((CARD_W - w) / 2f, (height - h) / 2f, (CARD_W + w) / 2f, (height + h) / 2f)
    canvas.drawBitmap(image, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    canvas.drawColor(0x52000000)
}

/** Lightweight multi-pass stack blur at tiny size for silky software backdrop fallbacks. */
private fun softBlurCover(src: Bitmap): Bitmap? = runCatching {
    val sw = 48
    val sh = (48f * src.height / src.width.coerceAtLeast(1)).roundToInt().coerceIn(32, 96)
    val small = Bitmap.createScaledBitmap(src, sw, sh, true)
    val pixels = IntArray(sw * sh)
    small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
    val temp = IntArray(sw * sh)
    val radius = 5
    repeat(3) {
        for (y in 0 until sh) {
            var r = 0; var g = 0; var b = 0; var c = 0
            for (x in 0 until sw) {
                r = 0; g = 0; b = 0; c = 0
                val x0 = (x - radius).coerceAtLeast(0)
                val x1 = (x + radius).coerceAtMost(sw - 1)
                for (kx in x0..x1) {
                    val p = pixels[y * sw + kx]
                    r += Color.red(p); g += Color.green(p); b += Color.blue(p); c++
                }
                temp[y * sw + x] = Color.rgb(r / c, g / c, b / c)
            }
        }
        for (x in 0 until sw) {
            for (y in 0 until sh) {
                var r = 0; var g = 0; var b = 0; var c = 0
                val y0 = (y - radius).coerceAtLeast(0)
                val y1 = (y + radius).coerceAtMost(sh - 1)
                for (ky in y0..y1) {
                    val p = temp[ky * sw + x]
                    r += Color.red(p); g += Color.green(p); b += Color.blue(p); c++
                }
                pixels[y * sw + x] = Color.rgb(r / c, g / c, b / c)
            }
        }
    }
    small.setPixels(pixels, 0, sw, 0, 0, sw, sh)
    small
}.getOrNull()

internal class ShareRow internal constructor(
    val text: String,
    val paint: Paint,
    val height: Float,
    val gapBefore: Float,
    val isGap: Boolean = false,
    val line: Int = -1,
    val start: Int = 0,
    val isSub: Boolean = false,
    val rtl: Boolean = false,
)

private class SharePlan(val rows: List<ShareRow>, val ascent: Float) {
    val content: Float
        get() = ascent + rows.fold(0f) { total, row -> total + row.gapBefore + row.height }
}

private fun fittestPlan(
    type: Fonts,
    lines: List<LyricsShareLine>,
    room: Float,
    width: Float = CARD_CONTENT_W,
    ladder: FloatArray = FIT_LADDER,
): SharePlan {
    for (size in ladder) {
        val plan = planAt(type, lines, size, width)
        if (plan.content <= room) return plan
    }
    return planAt(type, lines, ladder.last(), width)
}

private fun planAt(type: Fonts, lines: List<LyricsShareLine>, size: Float, width: Float): SharePlan {
    val primary = type.heading(size, Color.WHITE).apply { letterSpacing = TRACKING }
    val subSize = (size * SUB_RATIO).coerceAtLeast(SUB_FLOOR)
    val secondary = type.heading(subSize, SUB_COLOR).apply { letterSpacing = SUB_TRACKING }

    val rows = mutableListOf<ShareRow>()
    lines.forEachIndexed { index, line ->
        if (line.isGap) {
            val marker = type.body(size * 0.65f, 0x66FFFFFF.toInt())
            val markerHeight = marker.descent() - marker.ascent()
            rows += ShareRow("(...)", marker, markerHeight, 0f, isGap = true, line = index)
            return@forEachIndexed
        }
        var firstOfLine = true
        fun add(text: String, paint: Paint, height: Float, start: Int, isSub: Boolean, rtl: Boolean) {
            val gap = when {
                rows.isEmpty() -> 0f
                firstOfLine && index > 0 -> size * 0.55f
                else -> 0f
            }
            rows += ShareRow(text, paint, height, gap, line = index, start = start, isSub = isSub, rtl = rtl)
            firstOfLine = false
        }
        fun addRows(source: String, paint: Paint, height: Float, isSub: Boolean) {
            val rtl = isRtl(source)
            var cursor = 0
            wrapText(source, paint, width).forEach { piece ->
                val at = source.indexOf(piece, cursor).takeIf { it >= 0 } ?: cursor
                cursor = at + piece.length
                add(piece, paint, height, at, isSub, rtl)
            }
        }
        addRows(line.text, primary, size * LEAD, isSub = false)
        val sub = line.subText
        if (!sub.isNullOrBlank() && sub != line.text) {
            addRows(sub, secondary, subSize * SUB_LEAD, isSub = true)
        }
    }
    return SharePlan(rows, -primary.ascent())
}

private fun wrapText(text: String, paint: Paint, width: Float): List<String> {
    val source = text.trim()
    if (source.isEmpty()) return listOf("")
    val out = mutableListOf<String>()
    var rest = source
    while (rest.isNotEmpty()) {
        val fit = paint.breakText(rest, true, width, null)
        if (fit <= 0) {
            out += rest
            break
        }
        val space = rest.lastIndexOf(' ', fit - 1)
        val take = if (space > 0 && fit < rest.length) space else fit
        if (take <= 0) {
            out += rest
            break
        }
        out += rest.substring(0, take).trimEnd()
        rest = rest.substring(take).trimStart()
    }
    return out.filter { it.isNotEmpty() }.ifEmpty { listOf("") }
}

private fun isRtl(text: String): Boolean =
    !java.text.Bidi(text, java.text.Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()

private const val CARD_W = 1080
private const val MAX_CARD_H = 1920f
private const val CARD_MARGIN = 72f
private const val CARD_CONTENT_W = CARD_W - CARD_MARGIN * 2
private const val LOGO_GAP = 16f
private const val BRAND = "Pika Music"

private const val HEADER_BASELINE = 132f
private const val HEADER_BOTTOM = 170f
private const val GAP_ABOVE_BODY = 20f
private const val GAP_BELOW_BODY = 20f
private const val FOOTER_THUMB = 160f
private const val FOOTER_PAD = 96f
private const val SUB_FLOOR = 24f

private const val UNSUNG_ALPHA = 0.45f
private val LINE_FALLOFF = floatArrayOf(1f, 0.8f, 0.7f, 0.58f, 0.46f)
private const val FEATHER_RATIO = 30f / 34f
private const val RISE_RATIO = 2f / 34f
private const val HEADROOM_RATIO = 0.35f
private const val GLOW_RATIO = 6f / 34f
private const val GAP_MARKER_OFFSET = 0.18f

private val FIT_LADDER = floatArrayOf(96f, 88f, 80f, 72f, 64f, 56f, 50f, 44f, 38f, 32f)

private const val STORY_PANEL_W = 760f
private const val STORY_PANEL_MAX_H = 1280f
private const val STORY_PAD = 52f
private const val STORY_RADIUS = 44f
private const val STORY_THUMB = 128f
private const val STORY_BAND_PAD = 40f
private val STORY_LADDER = floatArrayOf(60f, 56f, 52f, 48f, 44f, 40f, 36f, 32f)

private const val TRACKING = -0.7f / 34f
private const val SUB_TRACKING = -0.7f / 20f
private const val LEAD = 41f / 34f
private const val SUB_LEAD = 25f / 20f
private const val SUB_RATIO = 20f / 34f
private val SUB_COLOR = 0xD9FFFFFF.toInt()
