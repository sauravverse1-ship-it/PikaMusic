/**
 * Pika Music / NexaMusic Project (C) 2026
 * BitChord-inspired Lyrics Share Card sheet: select up to 5 lyric lines,
 * preview on an artwork-tinted Liquid Glass card, and share as a crisp PNG.
 */

package com.nexamusic.music.ui.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.nexamusic.music.ui.theme.SFProDisplayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val MAX_SHARED_LINES = 5
private val LRC_TAG_REGEX = Regex("""\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?]""")

@Composable
fun LyricsShareSheet(
    title: String,
    artist: String,
    artworkUrl: String?,
    rawLyrics: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = rememberArtworkMeshPalette(artworkUrl)
    val accentTop = palette.colors.firstOrNull() ?: Color(0xFF4A1024)
    val accentBottom = palette.colors.lastOrNull() ?: Color(0xFF14060B)

    val lines = remember(rawLyrics) {
        rawLyrics.lineSequence()
            .map { it.replace(LRC_TAG_REGEX, "").trim() }
            .filter { it.isNotBlank() }
            .toList()
    }
    val selected = remember {
        mutableStateListOf<Int>().apply {
            lines.indices.take(3).forEach(::add)
        }
    }
    var sharing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(accentTop.copy(alpha = 0.94f), Color(0xFF0A060A)),
                    ),
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Cancel",
                    fontFamily = SFProDisplayFontFamily,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 16.sp,
                    modifier = Modifier.clickable(onClick = onDismiss).padding(8.dp),
                )
                Text(
                    text = "Share Lyrics",
                    fontFamily = SFProDisplayFontFamily,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (sharing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text(
                        text = "Share",
                        fontFamily = SFProDisplayFontFamily,
                        color = if (selected.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.4f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable(enabled = selected.isNotEmpty()) {
                                val chosen = selected.sorted().mapNotNull { lines.getOrNull(it) }
                                if (chosen.isEmpty()) return@clickable
                                sharing = true
                                scope.launch {
                                    val ok = shareLyricCardImage(
                                        context = context,
                                        title = title,
                                        artist = artist,
                                        lines = chosen,
                                        topColor = accentTop.toArgb(),
                                        bottomColor = accentBottom.toArgb(),
                                    )
                                    sharing = false
                                    if (ok) onDismiss()
                                }
                            }
                            .padding(8.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Live Liquid Glass Share Card preview
            val previewShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(previewShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentTop.copy(alpha = 0.78f),
                                accentBottom.copy(alpha = 0.90f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.10f)),
                        ),
                        shape = previewShape,
                    )
                    .padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.12f)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = artist,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                val chosenLines = selected.sorted().mapNotNull { lines.getOrNull(it) }
                if (chosenLines.isEmpty()) {
                    Text(
                        text = "Tap up to $MAX_SHARED_LINES lines below",
                        fontFamily = SFProDisplayFontFamily,
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.55f),
                    )
                } else {
                    chosenLines.forEach { line ->
                        Text(
                            text = line,
                            fontFamily = SFProDisplayFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Pika Music",
                    fontFamily = SFProDisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.58f),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Select up to $MAX_SHARED_LINES lines (${selected.size}/$MAX_SHARED_LINES)",
                fontFamily = SFProDisplayFontFamily,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(8.dp))

            if (lines.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No lyrics available to share for this song.",
                        fontFamily = SFProDisplayFontFamily,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(lines, key = { i, _ -> i }) { index, line ->
                        val isSelected = index in selected
                        val rowShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.06f),
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.45f)
                                    else Color.White.copy(alpha = 0.10f),
                                    shape = rowShape,
                                )
                                .clickable {
                                    if (isSelected) {
                                        selected.remove(index)
                                    } else if (selected.size < MAX_SHARED_LINES) {
                                        selected.add(index)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = line,
                                fontFamily = SFProDisplayFontFamily,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun shareLyricCardImage(
    context: Context,
    title: String,
    artist: String,
    lines: List<String>,
    topColor: Int,
    bottomColor: Int,
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                topColor, bottomColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Centered frosted glass card
        val cardRect = RectF(84f, 440f, w - 84f, 1480f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, 54f, 54f, cardPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = android.graphics.Color.argb(95, 255, 255, 255)
        }
        canvas.drawRoundRect(cardRect, 54f, 54f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(190, 255, 255, 255)
            textSize = 34f
        }
        canvas.drawText(title.take(36), 144f, 550f, titlePaint)
        canvas.drawText(artist.take(44), 144f, 602f, artistPaint)

        val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val lyricText = lines.joinToString("\n")
        val layout = StaticLayout.Builder
            .obtain(lyricText, 0, lyricText.length, lyricPaint, w - 288)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(14f, 1.0f)
            .build()
        canvas.save()
        canvas.translate(144f, 700f)
        layout.draw(canvas)
        canvas.restore()

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(175, 255, 255, 255)
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Made with Pika Music", 144f, 1410f, brandPaint)

        val dir = File(context.cacheDir, "shared_lyrics").apply { mkdirs() }
        val file = File(dir, "pika_lyrics_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$lyricText\n— $title ($artist) • Pika Music")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Lyrics").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
}
