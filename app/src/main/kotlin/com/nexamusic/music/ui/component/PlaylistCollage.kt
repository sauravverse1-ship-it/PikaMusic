/**
 * Ported from sudhanshu632008-hash/Musicpaglu PlaylistCollage.kt for Pika Music.
 * Renders a dreamy 120 FPS floating album-art collage behind playlist hero headers:
 * one centered hero cover plus up to 8 rounded sleeves drifting smoothly in depth-layered
 * orbit on a single clock with zero per-frame recompositions or allocations.
 */

package com.nexamusic.music.ui.component

import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.nexamusic.music.ui.utils.resize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val THUMB_PX = 360
private const val MAIN_PX = 600
private const val MAIN_SHAPE = 4
private const val ENTER_MS = 720
private const val MAIN_CENTRE_Y = 0.44f
private const val FAR_DIM = 0.42f
private const val TILES_WAIT_MS = 2_000L

private val COLLAGE_RADII = arrayOf(
    floatArrayOf(0.22f, 0.22f, 0.22f, 0.22f),
    floatArrayOf(0.50f, 0.50f, 0.50f, 0.50f),
    floatArrayOf(0.45f, 0.08f, 0.45f, 0.08f),
    floatArrayOf(0.08f, 0.42f, 0.08f, 0.42f),
    floatArrayOf(0.30f, 0.10f, 0.30f, 0.12f),
)

private class CollageSlot(
    val x: Float, val y: Float, val size: Float, val rot: Float, val depth: Float, val shape: Int,
    val period: Float, val phase: Float, val ampX: Float, val ampY: Float, val ampR: Float,
)

private val COLLAGE_SLOTS = listOf(
    CollageSlot(-0.02f, 0.20f, 0.44f, -9f, 0.85f, 2, 31f, 0.4f, 0.030f, 0.022f, 2.2f),
    CollageSlot(0.50f, 0.04f, 0.42f, 0f, 0.60f, 1, 27f, 2.1f, 0.024f, 0.030f, 3.0f),
    CollageSlot(1.00f, 0.08f, 0.34f, 14f, 0.70f, 0, 34f, 4.0f, 0.026f, 0.020f, 2.5f),
    CollageSlot(0.98f, 0.42f, 0.36f, 9f, 1.00f, 3, 23f, 5.2f, 0.030f, 0.026f, 3.0f),
    CollageSlot(0.02f, 0.60f, 0.38f, -5f, 0.90f, 0, 29f, 1.3f, 0.028f, 0.030f, 2.5f),
    CollageSlot(0.88f, 0.74f, 0.28f, 7f, 0.55f, 1, 37f, 3.3f, 0.022f, 0.024f, 3.0f),
    CollageSlot(0.16f, 0.84f, 0.25f, -12f, 0.50f, 0, 33f, 0.9f, 0.020f, 0.020f, 3.0f),
    CollageSlot(0.60f, 0.88f, 0.24f, 6f, 0.45f, 2, 39f, 2.7f, 0.020f, 0.020f, 3.0f),
)

private val COLLAGE_DRAW_ORDER = COLLAGE_SLOTS.indices.sortedBy { COLLAGE_SLOTS[it].depth }

@Stable
private class CollageAnimState {
    var seconds by mutableDoubleStateOf(0.0)
    var visible by mutableStateOf(true)
    var main by mutableStateOf<ImageBitmap?>(null)
    var tiles by mutableStateOf<List<ImageBitmap?>>(emptyList())
}

private class CollageGeo {
    private var w = -1f
    private var h = -1f
    val sides = FloatArray(COLLAGE_SLOTS.size)
    val paths = Array(COLLAGE_SLOTS.size) { Path() }
    var mainSide = 0f
    val mainPath = Path()

    fun ensure(width: Float, height: Float) {
        if (w == width && h == height) return
        w = width
        h = height
        COLLAGE_SLOTS.forEachIndexed { idx, slot ->
            val s = width * slot.size
            sides[idx] = s
            val half = s / 2f
            val r = COLLAGE_RADII[slot.shape]
            paths[idx].reset()
            paths[idx].addRoundRect(
                RoundRect(
                    left = -half, top = -half, right = half, bottom = half,
                    topLeftCornerRadius = CornerRadius(s * r[0]),
                    topRightCornerRadius = CornerRadius(s * r[1]),
                    bottomRightCornerRadius = CornerRadius(s * r[2]),
                    bottomLeftCornerRadius = CornerRadius(s * r[3]),
                ),
            )
        }
        mainSide = min(width * 0.56f, height * 0.52f)
        val mh = mainSide / 2f
        val mr = COLLAGE_RADII[MAIN_SHAPE]
        mainPath.reset()
        mainPath.addRoundRect(
            RoundRect(
                left = -mh, top = -mh, right = mh, bottom = mh,
                topLeftCornerRadius = CornerRadius(mainSide * mr[0]),
                topRightCornerRadius = CornerRadius(mainSide * mr[1]),
                bottomRightCornerRadius = CornerRadius(mainSide * mr[2]),
                bottomLeftCornerRadius = CornerRadius(mainSide * mr[3]),
            ),
        )
    }
}

@Composable
internal fun PlaylistCollageBackground(
    heroArtwork: String?,
    coverUrls: List<String>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val borderPx = with(LocalDensity.current) { 0.75.dp.toPx() }
    val uniqueCovers = remember(heroArtwork, coverUrls) {
        val list = ArrayList<String>(COLLAGE_SLOTS.size + 1)
        heroArtwork?.takeIf { it.isNotBlank() }?.let { list += it }
        coverUrls.forEach { u ->
            if (u.isNotBlank() && u !in list && list.size < COLLAGE_SLOTS.size + 1) {
                list += u
            }
        }
        list
    }
    if (uniqueCovers.isEmpty()) return

    val state = remember(uniqueCovers) { CollageAnimState() }
    val geometry = remember { CollageGeo() }
    val enter = remember(uniqueCovers) { Animatable(0f) }

    val motionAllowed = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) > 0f
    }

    LaunchedEffect(uniqueCovers) {
        val mainUrl = uniqueCovers.first()
        val tileUrls = uniqueCovers.drop(1).take(COLLAGE_SLOTS.size)
        val mainImg = loadCollageBitmap(context, mainUrl, MAIN_PX)
        if (mainImg != null) state.main = mainImg
        val loadedTiles = withTimeoutOrNull(TILES_WAIT_MS) {
            coroutineScope {
                tileUrls.map { url -> async(Dispatchers.IO) { loadCollageBitmap(context, url, THUMB_PX) } }.awaitAll()
            }
        }
        if (loadedTiles != null) state.tiles = loadedTiles
        if (motionAllowed) {
            enter.animateTo(1f, tween(ENTER_MS, easing = FastOutSlowInEasing))
        } else {
            enter.snapTo(1f)
        }
    }

    LaunchedEffect(lifecycle, state, motionAllowed) {
        if (!motionAllowed) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            snapshotFlow { state.visible }.collectLatest { running ->
                if (!running) return@collectLatest
                var last = withFrameNanos { it }
                while (true) {
                    val now = withFrameNanos { it }
                    state.seconds += ((now - last) / 1_000_000_000.0).coerceAtMost(0.1)
                    last = now
                }
            }
        }
    }

    Spacer(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val v = coords.isAttached && coords.boundsInWindow().let { !it.isEmpty && it.bottom > 0f }
                if (v != state.visible) state.visible = v
            }
            .graphicsLayer()
            .drawBehind {
                val p = enter.value
                if (p <= 0.01f) return@drawBehind
                val w = size.width
                val h = size.height.coerceAtLeast(1f)
                geometry.ensure(w, h)
                val t = state.seconds

                // Floating outer sleeves in depth order
                for (i in COLLAGE_DRAW_ORDER) {
                    val img = state.tiles.getOrNull(i) ?: continue
                    val s = COLLAGE_SLOTS[i]
                    val omega = 2.0 * PI / s.period
                    val dx = (s.ampX * w * s.depth * sin(omega * t + s.phase)).toFloat()
                    val dy = (s.ampY * w * s.depth * sin(omega * 0.83 * t + s.phase * 1.7 + 1.1)).toFloat()
                    val rot = s.rot + (s.ampR * sin(omega * 0.61 * t + s.phase * 0.9)).toFloat()
                    val sc = (1f + 0.03f * sin(omega * 1.2 * t + s.phase * 2.3).toFloat()) * (0.90f + 0.10f * p)
                    drawCollageTile(
                        img = img,
                        path = geometry.paths[i],
                        side = geometry.sides[i],
                        cx = s.x * w + dx,
                        cy = s.y * h + dy,
                        rot = rot,
                        sc = sc,
                        alpha = p * (0.72f + 0.28f * s.depth),
                        dim = (1f - s.depth) * FAR_DIM,
                        borderPx = borderPx,
                    )
                }

                // Centered hero sleeve with gentle drift & soft shadow
                val main = state.main ?: return@drawBehind
                val om = 2.0 * PI / 26.0
                val rot = -6f + (1.6 * sin(om * t)).toFloat()
                val cx = w / 2f + (0.012 * w * sin(om * 0.7 * t + 1.0)).toFloat()
                val cy = h * MAIN_CENTRE_Y + (0.012 * w * sin(om * 0.9 * t + 2.0)).toFloat()
                val sc = (0.90f + 0.10f * p) * (1f + 0.012f * sin(om * 1.3 * t).toFloat())
                withTransform({
                    translate(cx, cy + 0.025f * w)
                    rotate(rot, Offset.Zero)
                    scale(sc * 1.03f, sc * 1.03f, Offset.Zero)
                }) {
                    drawPath(geometry.mainPath, Color.Black.copy(alpha = 0.28f * p))
                }
                drawCollageTile(
                    img = main,
                    path = geometry.mainPath,
                    side = geometry.mainSide,
                    cx = cx,
                    cy = cy,
                    rot = rot,
                    sc = sc,
                    alpha = p,
                    dim = 0f,
                    borderPx = borderPx * 1.3f,
                )
            },
    )
}

private fun DrawScope.drawCollageTile(
    img: ImageBitmap,
    path: Path,
    side: Float,
    cx: Float,
    cy: Float,
    rot: Float,
    sc: Float,
    alpha: Float,
    dim: Float,
    borderPx: Float,
) {
    val m = min(img.width, img.height)
    val sideI = side.toInt().coerceAtLeast(2)
    withTransform({
        translate(cx, cy)
        rotate(rot, Offset.Zero)
        scale(sc, sc, Offset.Zero)
        clipPath(path)
    }) {
        drawImage(
            image = img,
            srcOffset = IntOffset((img.width - m) / 2, (img.height - m) / 2),
            srcSize = IntSize(m, m),
            dstOffset = IntOffset(-sideI / 2, -sideI / 2),
            dstSize = IntSize(sideI, sideI),
            alpha = alpha,
            filterQuality = FilterQuality.Medium,
        )
        if (dim > 0f) drawPath(path, Color.Black.copy(alpha = dim * alpha))
        if (borderPx > 0f) drawPath(path, Color.White.copy(alpha = 0.26f * alpha), style = Stroke(borderPx * 2f))
    }
}

private suspend fun loadCollageBitmap(context: Context, url: String, px: Int): ImageBitmap? = runCatching {
    val sized = url.resize(px, px)
    val request = ImageRequest.Builder(context)
        .data(sized)
        .size(px)
        .allowHardware(false)
        .build()
    val raw = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap() ?: return null
    val sw = if (raw.config == Bitmap.Config.HARDWARE) raw.copy(Bitmap.Config.ARGB_8888, false) else raw
    sw?.asImageBitmap()
}.getOrNull()
