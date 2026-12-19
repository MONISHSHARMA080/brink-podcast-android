package com.brink.podcast.ui.designsystem.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PALETTE_CACHE_MAX_ENTRIES = 64
private const val SAMPLE_SIZE_PX = 24
private const val LUMINANCE_LIGHT_THRESHOLD = 0.56f
private const val COLOR_ANIMATION_MS = 380

private object ArtworkPaletteCache {
    private val cache = LruCache<String, ArtworkCanvasPalette>(PALETTE_CACHE_MAX_ENTRIES)

    fun get(url: String): ArtworkCanvasPalette? = synchronized(cache) { cache.get(url) }

    fun put(url: String, palette: ArtworkCanvasPalette) {
        synchronized(cache) { cache.put(url, palette) }
    }
}

/**
 * Downsamples [bitmap] to a 24×24 grid and extracts a dominant full-bleed background color,
 * a subtle bottom shift, an accent highlight for primary controls, and luminance polarity.
 */
private data class SampledBitmapGrid(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
)

private fun downsampleBitmapGrid(bitmap: Bitmap): SampledBitmapGrid {
    val scaled = if (bitmap.width == SAMPLE_SIZE_PX && bitmap.height == SAMPLE_SIZE_PX) {
        bitmap
    } else {
        Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, true)
    }
    val width = scaled.width.coerceAtLeast(1)
    val height = scaled.height.coerceAtLeast(1)
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)
    if (scaled !== bitmap) {
        scaled.recycle()
    }
    return SampledBitmapGrid(pixels = pixels, width = width, height = height)
}

private fun isBorderPixel(x: Int, y: Int, width: Int, height: Int): Boolean {
    val nearHorizontal = x <= 2 || x >= width - 3
    val nearVertical = y <= 2 || y >= height - 3
    return nearHorizontal || nearVertical
}

private fun scoreAccentCandidate(r: Int, g: Int, b: Int, hsv: FloatArray): Float {
    android.graphics.Color.RGBToHSV(r, g, b, hsv)
    val sat = hsv[1]
    val value = hsv[2]
    if (value !in 0.22f..0.92f || sat <= 0.24f) return -1f
    return sat * 0.72f + (1f - kotlin.math.abs(value - 0.52f)) * 0.28f
}

fun extractArtworkCanvasPalette(bitmap: Bitmap): ArtworkCanvasPalette {
    val grid = downsampleBitmapGrid(bitmap)
    var weightedR = 0.0
    var weightedG = 0.0
    var weightedB = 0.0
    var totalWeight = 0.0
    var bestAccentColor: Color? = null
    var bestAccentScore = -1f
    val hsv = FloatArray(3)

    for (y in 0 until grid.height) {
        for (x in 0 until grid.width) {
            val argb = grid.pixels[y * grid.width + x]
            if (((argb ushr 24) and 0xFF) < 128) continue

            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val weight = if (isBorderPixel(x, y, grid.width, grid.height)) 2.2 else 1.0
            weightedR += r * weight
            weightedG += g * weight
            weightedB += b * weight
            totalWeight += weight

            val score = scoreAccentCandidate(r, g, b, hsv)
            if (score > bestAccentScore) {
                bestAccentScore = score
                bestAccentColor = Color(r / 255f, g / 255f, b / 255f, 1f)
            }
        }
    }

    val dominant = if (totalWeight > 0.0) {
        Color(
            red = (weightedR / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            green = (weightedG / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            blue = (weightedB / totalWeight / 255.0).toFloat().coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        Color(0xFF1C1C1E)
    }

    val luminance = 0.2126f * dominant.red + 0.7152f * dominant.green + 0.0722f * dominant.blue
    val isLightCanvas = luminance > LUMINANCE_LIGHT_THRESHOLD
    val bottomColor = lerp(dominant, Color.Black, if (isLightCanvas) 0.06f else 0.18f)
    val playAccent = bestAccentColor ?: if (isLightCanvas) lerp(dominant, Color.Black, 0.45f) else dominant

    return ArtworkCanvasPalette(
        topColor = dominant,
        bottomColor = bottomColor,
        playAccentColor = playAccent,
        isLightCanvas = isLightCanvas,
    )
}

/**
 * Resolves a live full-bleed [ArtworkCanvasPalette] for [artworkUrl], starting immediately from
 * [artworkCanvasPaletteFor] and smoothly animating to the extracted remote bitmap palette once loaded.
 */
@Composable
fun rememberArtworkCanvasPalette(
    artworkUrl: String?,
    fallbackTitle: String,
    seedId: String = "default",
    episodeTitle: String = "",
): ArtworkCanvasPalette {
    val context = LocalContext.current
    val fallback = remember(seedId, fallbackTitle, episodeTitle) {
        artworkCanvasPaletteFor(
            seedId = seedId,
            podcastTitle = fallbackTitle,
            episodeTitle = episodeTitle,
        )
    }
    var targetPalette by remember(artworkUrl, fallback) {
        mutableStateOf(
            artworkUrl?.takeIf { it.isNotBlank() }?.let(ArtworkPaletteCache::get) ?: fallback,
        )
    }

    LaunchedEffect(artworkUrl, fallback) {
        val url = artworkUrl?.trim().orEmpty()
        if (url.isBlank()) {
            targetPalette = fallback
            return@LaunchedEffect
        }
        ArtworkPaletteCache.get(url)?.let { cached ->
            targetPalette = cached
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(48)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
                val bitmap = result.image.toBitmap()
                withContext(Dispatchers.Default) {
                    extractArtworkCanvasPalette(bitmap)
                }
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()
        }
        if (extracted != null) {
            ArtworkPaletteCache.put(url, extracted)
            targetPalette = extracted
        }
    }

    val animatedTop by animateColorAsState(
        targetValue = targetPalette.topColor,
        animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
        label = "artworkTopColor",
    )
    val animatedBottom by animateColorAsState(
        targetValue = targetPalette.bottomColor,
        animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
        label = "artworkBottomColor",
    )
    val animatedAccent by animateColorAsState(
        targetValue = targetPalette.playAccentColor,
        animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
        label = "artworkPlayAccent",
    )

    return ArtworkCanvasPalette(
        topColor = animatedTop,
        bottomColor = animatedBottom,
        playAccentColor = animatedAccent,
        isLightCanvas = targetPalette.isLightCanvas,
    )
}
