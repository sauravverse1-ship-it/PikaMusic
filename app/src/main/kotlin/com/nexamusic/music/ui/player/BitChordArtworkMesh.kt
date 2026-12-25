/**
 * Adapted from TeamBitChord/BitChord (https://github.com/TeamBitChord/BitChord)
 * Licensed under GNU General Public License v3.0 (GPL-3.0). See LICENSE and NOTICE.
 *
 * Verbatim port of BitChord's zero-RenderEffect `ArtworkMeshBackdrop`:
 * averages artwork into a 6x6 grid of means, flips + rotates rows below the seam,
 * smoothstep-resamples to 32x32, runs 3 CPU box-blur passes (radius 1), and draws it
 * with one bilinear GPU draw — silky 60–120 FPS even on Android 10 (API 29) tablets.
 */

package com.nexamusic.music.ui.player

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

@Immutable
internal class BitChordArtworkMesh(val image: ImageBitmap)

private const val MESH_GRID = 6
private const val MESH_TEX = 32
private const val MESH_PX = 120
private const val MESH_SAMPLE = 128
private const val MESH_BLUR_RADIUS = 1
private const val MESH_BLUR_PASSES = 3
private const val MESH_VIBRANCE = 1.12f
private const val MESH_FLOOR = 0.045f
private const val MESH_FADE_MS = 900
private const val MESH_LIVE_FADE_MS = 100
private const val MESH_CACHE_ENTRIES = 64

private val MeshFallbackColor = Color(0xFF121212)

private val meshBitmapCache = object : LinkedHashMap<String, BitChordArtworkMesh>(0, 0.75f, true) {
    override fun removeEldestEntry(eldest: Map.Entry<String, BitChordArtworkMesh>) = size > MESH_CACHE_ENTRIES
}

/**
 * Loads and caches a 6x6 → 32x32 smoothstep-interpolated artwork mesh on a worker thread.
 * When [liveFrame] is non-null (from a playing Canvas video), updates the mesh smoothly while
 * rejecting near-black transient frames.
 */
@Composable
internal fun rememberBitChordArtworkMesh(
    imageUrl: String?,
    liveFrame: Bitmap? = null,
): BitChordArtworkMesh? {
    val context = LocalContext.current
    var mesh by remember(imageUrl) { mutableStateOf(imageUrl?.let(meshBitmapCache::get)) }

    LaunchedEffect(imageUrl) {
        if (imageUrl == null) {
            mesh = null
            return@LaunchedEffect
        }
        meshBitmapCache[imageUrl]?.let {
            mesh = it
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .size(MESH_PX)
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request)
        val bitmap = (result as? SuccessResult)?.image?.toBitmap() ?: return@LaunchedEffect
        val built = withContext(Dispatchers.Default) {
            buildArtworkMesh(bitmap.asImageBitmap(), imageUrl.hashCode())
        } ?: return@LaunchedEffect
        meshBitmapCache[imageUrl] = built
        mesh = built
    }

    LaunchedEffect(imageUrl, liveFrame) {
        val frame = liveFrame ?: return@LaunchedEffect
        val built = withContext(Dispatchers.Default) {
            val img = frame.asImageBitmap()
            if (isLikelyBlackMeshFrame(img)) null else buildArtworkMesh(img, imageUrl?.hashCode() ?: 0)
        } ?: return@LaunchedEffect
        mesh = built
    }

    return mesh
}

/**
 * Draws [mesh] across the full bounds with a single bilinear GPU sample per layer — zero
 * RenderEffect overhead, safe on API 26–36 (including Android 10 tablets).
 */
@Composable
internal fun BitChordArtworkMeshBackdrop(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    liveFrame: Bitmap? = null,
    seam: () -> Dp = { 0.dp },
    fallback: Color = MeshFallbackColor,
    reduceAnimation: Boolean = false,
) {
    val mesh = rememberBitChordArtworkMesh(imageUrl = imageUrl, liveFrame = liveFrame)
    var shown by remember { mutableStateOf(mesh) }
    var incoming by remember { mutableStateOf<BitChordArtworkMesh?>(null) }
    val fade = remember { Animatable(0f) }

    LaunchedEffect(mesh, reduceAnimation) {
        val next = mesh
        val current = shown
        if (next === current) return@LaunchedEffect
        if (current == null || next == null || reduceAnimation) {
            shown = next
            incoming = null
            return@LaunchedEffect
        }
        incoming = next
        fade.snapTo(0f)
        fade.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (liveFrame != null) MESH_LIVE_FADE_MS else MESH_FADE_MS,
                easing = if (liveFrame != null) LinearEasing else FastOutSlowInEasing,
            ),
        )
        shown = next
        incoming = null
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(fallback),
    ) {
        val seamY = seam().toPx().coerceIn(0f, size.height)
        shown?.let { drawMesh(it, seamY, alpha = 1f) }
        incoming?.let { drawMesh(it, seamY, alpha = fade.value) }
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.08f),
                    Color.Black.copy(alpha = 0.34f),
                ),
            ),
        )
    }
}

private fun DrawScope.drawMesh(mesh: BitChordArtworkMesh, seamY: Float, alpha: Float) {
    if (alpha <= 0.001f) return
    val image = mesh.image
    val width = size.width.roundToInt().coerceAtLeast(1)
    if (seamY > 0.5f) {
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, 1),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(width, seamY.roundToInt().coerceAtLeast(1)),
            alpha = alpha,
            filterQuality = FilterQuality.Low,
        )
    }
    drawImage(
        image = image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset(0, seamY.roundToInt()),
        dstSize = IntSize(width, (size.height - seamY).roundToInt().coerceAtLeast(1)),
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

private fun isLikelyBlackMeshFrame(source: ImageBitmap): Boolean {
    val w = source.width
    val h = source.height
    if (w < 1 || h < 1) return true
    val stepY = (h / 8).coerceAtLeast(1)
    val stepX = (w / 8).coerceAtLeast(1)
    val line = IntArray(w)
    var sum = 0L
    var count = 0
    var y = 0
    while (y < h) {
        source.readPixels(line, startX = 0, startY = y, width = w, height = 1)
        var x = 0
        while (x < w) {
            val p = line[x]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += (r * 2126 + g * 7152 + b * 722) / 10_000
            count++
            x += stepX
        }
        y += stepY
    }
    return count == 0 || (sum / count) < 8
}

private fun buildArtworkMesh(source: ImageBitmap, seed: Int): BitChordArtworkMesh? {
    val width = source.width
    val height = source.height
    if (width < 1 || height < 1) return null

    val cols = MESH_GRID.coerceAtMost(width)
    val rows = MESH_GRID.coerceAtMost(height)
    val rowStep = (height / MESH_SAMPLE).coerceAtLeast(1)
    val colStep = (width / MESH_SAMPLE).coerceAtLeast(1)

    val cells = rows * cols
    val red = LongArray(cells)
    val green = LongArray(cells)
    val blue = LongArray(cells)
    val count = IntArray(cells)

    val line = IntArray(width)
    var y = 0
    while (y < height) {
        source.readPixels(line, startX = 0, startY = y, width = width, height = 1)
        val rowBase = ((height - 1 - y) * rows / height) * cols
        var x = 0
        while (x < width) {
            val cell = rowBase + x * cols / width
            val pixel = line[x]
            red[cell] += (pixel shr 16) and 0xFF
            green[cell] += (pixel shr 8) and 0xFF
            blue[cell] += pixel and 0xFF
            count[cell]++
            x += colStep
        }
        y += rowStep
    }

    val grid = IntArray(cells) { cell ->
        val n = count[cell].coerceAtLeast(1)
        meshArgb((red[cell] / n).toInt(), (green[cell] / n).toInt(), (blue[cell] / n).toInt()).liftedForMesh()
    }
    val texels = grid.rotatedBelowSeam(cols, rows, seed).resampled(cols, rows, MESH_TEX)
    val scratch = IntArray(texels.size)
    repeat(MESH_BLUR_PASSES) {
        meshBoxBlurPass(texels, scratch, MESH_TEX, MESH_TEX, MESH_BLUR_RADIUS, horizontal = true)
        meshBoxBlurPass(scratch, texels, MESH_TEX, MESH_TEX, MESH_BLUR_RADIUS, horizontal = false)
    }
    return BitChordArtworkMesh(Bitmap.createBitmap(texels, MESH_TEX, MESH_TEX, Bitmap.Config.ARGB_8888).asImageBitmap())
}

private fun IntArray.rotatedBelowSeam(cols: Int, rows: Int, seed: Int): IntArray {
    if (rows <= 1) return this
    val random = Random(seed)
    val mirror = random.nextBoolean()
    val shift = random.nextInt(cols)
    val out = copyOf()
    for (row in 1 until rows) {
        val base = row * cols
        for (x in 0 until cols) {
            val src = if (mirror) cols - 1 - x else x
            out[base + x] = this[base + (src + shift) % cols]
        }
    }
    return out
}

private fun IntArray.resampled(cols: Int, rows: Int, size: Int): IntArray {
    val out = IntArray(size * size)
    for (ty in 0 until size) {
        val fy = (ty + 0.5f) / size * rows - 0.5f
        val y0 = floor(fy).toInt().coerceIn(0, rows - 1)
        val y1 = (y0 + 1).coerceAtMost(rows - 1)
        val wy = meshSmoothstep(fy - y0)
        for (tx in 0 until size) {
            val fx = (tx + 0.5f) / size * cols - 0.5f
            val x0 = floor(fx).toInt().coerceIn(0, cols - 1)
            val x1 = (x0 + 1).coerceAtMost(cols - 1)
            val wx = meshSmoothstep(fx - x0)
            val top = meshLerpArgb(this[y0 * cols + x0], this[y0 * cols + x1], wx)
            val bottom = meshLerpArgb(this[y1 * cols + x0], this[y1 * cols + x1], wx)
            out[ty * size + tx] = meshLerpArgb(top, bottom, wy)
        }
    }
    return out
}

private fun meshSmoothstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun meshLerpArgb(from: Int, to: Int, t: Float): Int {
    if (t <= 0f) return from
    if (t >= 1f) return to
    fun ch(shift: Int): Int {
        val a = (from shr shift) and 0xFF
        val b = (to shr shift) and 0xFF
        return (a + ((b - a) * t)).roundToInt().coerceIn(0, 255)
    }
    return meshArgb(ch(16), ch(8), ch(0))
}

private fun meshArgb(r: Int, g: Int, b: Int): Int =
    (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

private fun Int.liftedForMesh(): Int {
    val hsl = FloatArray(3).also { ColorUtils.colorToHSL(this, it) }
    hsl[1] = (hsl[1] * MESH_VIBRANCE).coerceAtMost(1f)
    hsl[2] = hsl[2].coerceAtLeast(MESH_FLOOR)
    return ColorUtils.HSLToColor(hsl)
}

private fun meshBoxBlurPass(
    source: IntArray,
    target: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
) {
    val major = if (horizontal) width else height
    val minor = if (horizontal) height else width
    val window = radius * 2 + 1
    repeat(minor) { fixed ->
        var red = 0
        var green = 0
        var blue = 0
        fun pixel(at: Int): Int {
            val position = at.coerceIn(0, major - 1)
            return if (horizontal) source[fixed * width + position]
            else source[position * width + fixed]
        }
        for (offset in -radius..radius) {
            val color = pixel(offset)
            red += color shr 16 and 0xFF
            green += color shr 8 and 0xFF
            blue += color and 0xFF
        }
        repeat(major) { moving ->
            val index = if (horizontal) fixed * width + moving else moving * width + fixed
            target[index] = meshArgb(
                (red + window / 2) / window,
                (green + window / 2) / window,
                (blue + window / 2) / window,
            )
            val leaving = pixel(moving - radius)
            val entering = pixel(moving + radius + 1)
            red += (entering shr 16 and 0xFF) - (leaving shr 16 and 0xFF)
            green += (entering shr 8 and 0xFF) - (leaving shr 8 and 0xFF)
            blue += (entering and 0xFF) - (leaving and 0xFF)
        }
    }
}
