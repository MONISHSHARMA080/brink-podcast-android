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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val PALETTE_CACHE_MAX_ENTRIES = 64
private const val SAMPLE_SIZE_PX = 64
private const val LUMINANCE_LIGHT_THRESHOLD = 0.42f
private const val COLOR_ANIMATION_MS = 380
private const val HUE_BUCKET_COUNT = 18
private const val NEUTRAL_BUCKET_COUNT = 4
private const val CHROMATIC_SATURATION_THRESHOLD = 0.20f
private const val CHROMATIC_VALUE_THRESHOLD = 0.14f
private const val MIN_CHROMATIC_BORDER_RATIO = 0.14
private const val EDGE_BAND_ROWS = 2

private object ArtworkPaletteCache {
    private val cache = LruCache<String, ArtworkCanvasPalette>(PALETTE_CACHE_MAX_ENTRIES)

    fun get(url: String): ArtworkCanvasPalette? = synchronized(cache) { cache.get(url) }

    fun put(url: String, palette: ArtworkCanvasPalette) {
        synchronized(cache) { cache.put(url, palette) }
    }
}

/**
 * Downsamples [bitmap] to a 32×32 grid and extracts a dominant full-bleed background color
 * plus dedicated top-edge and bottom-edge colors using hue/neutral bucketing so center subjects
 * (portraits, logos, text) never muddy the extracted canvas colors.
 */
private data class SampledBitmapGrid(
    val pixels: IntArray,
    val width: Int,
    val height: Int,
)

private class ColorBucket {
    var weight: Double = 0.0
    var sumR: Double = 0.0
    var sumG: Double = 0.0
    var sumB: Double = 0.0
    var sumSat: Double = 0.0

    fun add(r: Int, g: Int, b: Int, sat: Float, w: Double) {
        weight += w
        sumR += r * w
        sumG += g * w
        sumB += b * w
        sumSat += sat * w
    }

    val averageSat: Double get() = if (weight > 0.0) sumSat / weight else 0.0

    fun toColor(): Color = Color(
        red = (sumR / weight / 255.0).toFloat().coerceIn(0f, 1f),
        green = (sumG / weight / 255.0).toFloat().coerceIn(0f, 1f),
        blue = (sumB / weight / 255.0).toFloat().coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private class BucketHistogram {
    val hueBuckets = Array(HUE_BUCKET_COUNT) { ColorBucket() }
    val neutralBuckets = Array(NEUTRAL_BUCKET_COUNT) { ColorBucket() }
    var totalWeight: Double = 0.0

    fun add(r: Int, g: Int, b: Int, weight: Double, hsv: FloatArray) {
        totalWeight += weight
        android.graphics.Color.RGBToHSV(r, g, b, hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]
        if (sat >= CHROMATIC_SATURATION_THRESHOLD && value >= CHROMATIC_VALUE_THRESHOLD) {
            val hueIndex = ((hue / (360f / HUE_BUCKET_COUNT)).toInt()).coerceIn(0, HUE_BUCKET_COUNT - 1)
            hueBuckets[hueIndex].add(r, g, b, sat, weight)
        } else {
            val neutralIndex = (value * NEUTRAL_BUCKET_COUNT).toInt().coerceIn(0, NEUTRAL_BUCKET_COUNT - 1)
            neutralBuckets[neutralIndex].add(r, g, b, sat, weight)
        }
    }

    fun selectMode(fallback: Color = Color(0xFF1C1C1E)): Color {
        if (totalWeight <= 0.0) return fallback
        val bestHue = hueBuckets.filter { it.weight > 0.0 }.maxByOrNull { it.weight }
        val bestNeutral = neutralBuckets.filter { it.weight > 0.0 }.maxByOrNull { it.weight }
        val winner = when {
            bestHue != null && bestNeutral != null -> if (bestHue.weight >= bestNeutral.weight) bestHue else bestNeutral
            bestHue != null -> bestHue
            bestNeutral != null -> bestNeutral
            else -> null
        }
        return winner?.toColor() ?: fallback
    }

    fun selectDominant(fallback: Color = Color(0xFF1C1C1E)): Color {
        val bestChromatic = hueBuckets
            .filter { it.weight > 0.0 }
            .maxByOrNull { it.weight * (0.70 + 0.60 * it.averageSat) }
        val bestNeutral = neutralBuckets
            .filter { it.weight > 0.0 }
            .maxByOrNull { it.weight }
        return when {
            totalWeight <= 0.0 -> fallback
            bestChromatic != null && (bestChromatic.weight / totalWeight) >= MIN_CHROMATIC_BORDER_RATIO -> {
                bestChromatic.toColor()
            }
            bestNeutral != null -> bestNeutral.toColor()
            bestChromatic != null -> bestChromatic.toColor()
            else -> fallback
        }
    }
}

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

private fun borderWeight(x: Int, y: Int, width: Int, height: Int): Double {
    val topEdge = y < 4
    val sideEdge = x < 4 || x >= width - 4
    val bottomEdge = y >= height - 3
    return when {
        topEdge && sideEdge -> 1.6
        topEdge -> 1.5
        sideEdge -> 1.2
        bottomEdge -> 0.55
        else -> 0.0
    }
}

private fun edgeBandWeight(distanceFromEdge: Int): Double = when (distanceFromEdge) {
    0 -> 2.0
    1 -> 0.8
    else -> 0.4
}

private fun scoreAccentCandidate(r: Int, g: Int, b: Int, hsv: FloatArray): Float {
    android.graphics.Color.RGBToHSV(r, g, b, hsv)
    val sat = hsv[1]
    val value = hsv[2]
    if (value !in 0.22f..0.92f || sat <= 0.24f) return -1f
    return sat * 0.72f + (1f - abs(value - 0.52f)) * 0.28f
}

fun extractArtworkCanvasPalette(bitmap: Bitmap): ArtworkCanvasPalette {
    val grid = downsampleBitmapGrid(bitmap)
    val borderHistogram = BucketHistogram()
    val topEdgeHistogram = BucketHistogram()
    val bottomEdgeHistogram = BucketHistogram()
    var bestAccentColor: Color? = null
    var bestAccentScore = -1f
    val hsv = FloatArray(3)

    for (y in 0 until grid.height) {
        for (x in 0 until grid.width) {
            val argb = grid.pixels[y * grid.width + x]
            if (((argb ushr 24) and 0xFF) >= 128) {
                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF
                val score = scoreAccentCandidate(r, g, b, hsv)
                if (score > bestAccentScore) {
                    bestAccentScore = score
                    bestAccentColor = Color(r / 255f, g / 255f, b / 255f, 1f)
                }
                val w = borderWeight(x, y, grid.width, grid.height)
                if (w > 0.0) {
                    borderHistogram.add(r, g, b, w, hsv)
                }
                if (y < EDGE_BAND_ROWS) {
                    topEdgeHistogram.add(r, g, b, edgeBandWeight(y), hsv)
                }
                val distFromBottom = (grid.height - 1) - y
                if (distFromBottom < EDGE_BAND_ROWS) {
                    bottomEdgeHistogram.add(r, g, b, edgeBandWeight(distFromBottom), hsv)
                }
            }
        }
    }

    val dominant = borderHistogram.selectDominant()
    val heroTopEdge = topEdgeHistogram.selectMode(fallback = dominant)
    val heroBottomEdge = bottomEdgeHistogram.selectMode(fallback = dominant)
    val isLightCanvas = dominant.luminance() > LUMINANCE_LIGHT_THRESHOLD
    val bottomColor = lerp(dominant, Color.Black, if (isLightCanvas) 0.02f else 0.04f)
    val playAccent = bestAccentColor ?: if (isLightCanvas) lerp(dominant, Color.Black, 0.45f) else dominant

    return ArtworkCanvasPalette(
        topColor = dominant,
        bottomColor = bottomColor,
        playAccentColor = playAccent,
        isLightCanvas = isLightCanvas,
        heroTopEdgeColor = heroTopEdge,
        heroBottomEdgeColor = heroBottomEdge,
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
                    .size(SAMPLE_SIZE_PX)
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
    val animatedHeroTop by animateColorAsState(
        targetValue = targetPalette.heroTopEdgeColor,
        animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
        label = "artworkHeroTopEdge",
    )
    val animatedHeroBottom by animateColorAsState(
        targetValue = targetPalette.heroBottomEdgeColor,
        animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
        label = "artworkHeroBottomEdge",
    )

    return ArtworkCanvasPalette(
        topColor = animatedTop,
        bottomColor = animatedBottom,
        playAccentColor = animatedAccent,
        isLightCanvas = targetPalette.isLightCanvas,
        heroTopEdgeColor = animatedHeroTop,
        heroBottomEdgeColor = animatedHeroBottom,
    )
}
