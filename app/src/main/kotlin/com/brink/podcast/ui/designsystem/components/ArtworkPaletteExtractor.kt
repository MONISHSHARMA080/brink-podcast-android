package com.brink.podcast.ui.designsystem.components

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import coil3.BitmapImage
import coil3.Image
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val PALETTE_CACHE_MAX_ENTRIES = 128
private const val SAMPLE_SIZE_PX = 64
private const val PLAY_ACCENT_DARK_CANVAS_MAX_LUMINANCE = 0.32f
private const val PLAY_ACCENT_TARGET_MAX_LUMINANCE = 0.28f
private const val COLOR_ANIMATION_MS = 380
private const val HUE_BUCKET_COUNT = 18
private const val NEUTRAL_BUCKET_COUNT = 4
private const val CHROMATIC_SATURATION_THRESHOLD = 0.20f
private const val CHROMATIC_VALUE_THRESHOLD = 0.14f
private const val MIN_CHROMATIC_BORDER_RATIO = 0.14
private const val EDGE_BAND_ROWS = 2
private const val EDGE_STOP_COUNT = 5

private object ArtworkPaletteCache {
    private val cache = LruCache<String, ArtworkCanvasPalette>(PALETTE_CACHE_MAX_ENTRIES)

    fun get(url: String): ArtworkCanvasPalette? = synchronized(cache) { cache.get(url) }

    fun put(url: String, palette: ArtworkCanvasPalette) {
        synchronized(cache) { cache.put(url, palette) }
    }
}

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
    val srcW = bitmap.width.coerceAtLeast(1)
    val srcH = bitmap.height.coerceAtLeast(1)
    val squareSide = minOf(srcW, srcH)
    val cropped = if (srcW != srcH) {
        val offsetX = (srcW - squareSide) / 2
        val offsetY = (srcH - squareSide) / 2
        Bitmap.createBitmap(bitmap, offsetX, offsetY, squareSide, squareSide)
    } else {
        bitmap
    }
    val scaled = if (cropped.width == SAMPLE_SIZE_PX && cropped.height == SAMPLE_SIZE_PX) {
        cropped
    } else {
        cropped.scale(SAMPLE_SIZE_PX, SAMPLE_SIZE_PX)
    }
    val width = scaled.width.coerceAtLeast(1)
    val height = scaled.height.coerceAtLeast(1)
    val pixels = IntArray(width * height)
    scaled.getPixels(pixels, 0, width, 0, 0, width, height)
    if (scaled !== cropped && scaled !== bitmap) {
        scaled.recycle()
    }
    if (cropped !== bitmap) {
        cropped.recycle()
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

private fun sampleHorizontalEdgeStops(
    grid: SampledBitmapGrid,
    rows: IntArray,
    weights: DoubleArray,
    fallback: Color,
): List<Color> = List(EDGE_STOP_COUNT) { segment ->
    val startX = (segment * grid.width) / EDGE_STOP_COUNT
    val endX = (((segment + 1) * grid.width) / EDGE_STOP_COUNT).coerceAtLeast(startX + 1)
    var sumR = 0.0
    var sumG = 0.0
    var sumB = 0.0
    var totalW = 0.0
    for (rowIdx in rows.indices) {
        val y = rows[rowIdx].coerceIn(0, grid.height - 1)
        val w = weights[rowIdx]
        val rowOffset = y * grid.width
        for (x in startX until endX) {
            val argb = grid.pixels[rowOffset + x]
            if (((argb ushr 24) and 0xFF) >= 128) {
                sumR += ((argb ushr 16) and 0xFF) * w
                sumG += ((argb ushr 8) and 0xFF) * w
                sumB += (argb and 0xFF) * w
                totalW += w
            }
        }
    }
    if (totalW > 0.0) {
        Color(
            red = (sumR / totalW / 255.0).toFloat().coerceIn(0f, 1f),
            green = (sumG / totalW / 255.0).toFloat().coerceIn(0f, 1f),
            blue = (sumB / totalW / 255.0).toFloat().coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        fallback
    }
}

private fun ensureWhiteButtonContrast(color: Color): Color {
    val lum = color.luminance()
    if (lum <= PLAY_ACCENT_TARGET_MAX_LUMINANCE) return color
    val darkenFraction = ((lum - PLAY_ACCENT_TARGET_MAX_LUMINANCE) / lum.coerceAtLeast(0.01f)).coerceIn(0.12f, 0.52f)
    return lerp(color, Color.Black, darkenFraction)
}

private fun resolvePlayAccentColor(
    heroBottomEdge: Color,
    bestAccentColor: Color?,
    isLightBottomCanvas: Boolean,
): Color {
    val bottomLum = heroBottomEdge.luminance()
    if (bottomLum <= PLAY_ACCENT_DARK_CANVAS_MAX_LUMINANCE) {
        return ensureWhiteButtonContrast(heroBottomEdge)
    }
    val preferred = bestAccentColor ?: if (isLightBottomCanvas) {
        lerp(heroBottomEdge, Color.Black, 0.55f)
    } else {
        heroBottomEdge
    }
    return ensureWhiteButtonContrast(preferred)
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
    val topEdgeStops = sampleHorizontalEdgeStops(
        grid = grid,
        rows = intArrayOf(0, 1, 2),
        weights = doubleArrayOf(3.0, 2.0, 1.0),
        fallback = heroTopEdge,
    )
    val bottomEdgeStops = sampleHorizontalEdgeStops(
        grid = grid,
        rows = intArrayOf(grid.height - 1, (grid.height - 2).coerceAtLeast(0)),
        weights = doubleArrayOf(3.0, 1.5),
        fallback = heroBottomEdge,
    )
    val isLightCanvas = dominant.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD
    val isLightBottomCanvas = heroBottomEdge.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD
    val bottomColor = lerp(dominant, Color.Black, if (isLightCanvas) 0.02f else 0.04f)
    val playAccent = resolvePlayAccentColor(
        heroBottomEdge = heroBottomEdge,
        bestAccentColor = bestAccentColor,
        isLightBottomCanvas = isLightBottomCanvas,
    )

    return ArtworkCanvasPalette(
        topColor = dominant,
        bottomColor = bottomColor,
        playAccentColor = playAccent,
        isLightCanvas = isLightCanvas,
        heroTopEdgeColor = heroTopEdge,
        heroBottomEdgeColor = heroBottomEdge,
        topEdgeStops = topEdgeStops,
        bottomEdgeStops = bottomEdgeStops,
    )
}

private fun normalizeEdgeStops(stops: List<Color>, fallback: Color): List<Color> {
    if (stops.size == EDGE_STOP_COUNT) return stops
    if (stops.isEmpty()) return List(EDGE_STOP_COUNT) { fallback }
    return List(EDGE_STOP_COUNT) { index ->
        val mapped = (index * (stops.size - 1)) / (EDGE_STOP_COUNT - 1)
        stops[mapped.coerceIn(0, stops.lastIndex)]
    }
}

internal fun sanitizeArtworkUrl(artworkUrl: String?): String =
    artworkUrl
        .orEmpty()
        .replace("\r", "")
        .replace("\n", "")
        .replace("\t", "")
        .trim()

private suspend fun loadAndCachePalette(
    context: Context,
    cleanedUrl: String,
    bypassCache: Boolean = false,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
): ArtworkCanvasPalette? {
    if (cleanedUrl.isBlank()) return null
    if (!bypassCache) {
        ArtworkPaletteCache.get(cleanedUrl)?.let { return it }
    }
    val extracted = withContext(ioDispatcher) {
        runCatching {
            val loader = SingletonImageLoader.get(context)
            val request = ImageRequest.Builder(context)
                .data(cleanedUrl)
                .size(SAMPLE_SIZE_PX)
                .allowHardware(false)
                .build()
            val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
            val bitmap = result.image.toBitmap()
            withContext(defaultDispatcher) {
                extractArtworkCanvasPalette(bitmap)
            }
        }.onFailure { if (it is CancellationException) throw it }.getOrNull()
    }
    if (extracted != null) {
        ArtworkPaletteCache.put(cleanedUrl, extracted)
    }
    return extracted
}

private fun extractPaletteFromCoilImage(image: Image): ArtworkCanvasPalette? {
    val rawBitmap = (image as? BitmapImage)?.bitmap ?: return null
    if (rawBitmap.isRecycled || rawBitmap.width <= 0 || rawBitmap.height <= 0) {
        return null
    }
    return if (rawBitmap.config == Bitmap.Config.HARDWARE) {
        val softwareCopy: Bitmap? = rawBitmap.copy(Bitmap.Config.ARGB_8888, false)
        if (softwareCopy != null) {
            try {
                extractArtworkCanvasPalette(softwareCopy)
            } finally {
                softwareCopy.recycle()
            }
        } else {
            null
        }
    } else {
        extractArtworkCanvasPalette(rawBitmap)
    }
}

private suspend fun extractAndCacheFromImage(
    cleanedUrl: String,
    image: Image,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    val extracted = withContext(defaultDispatcher) {
        extractPaletteFromCoilImage(image)
    }
    if (extracted != null) {
        ArtworkPaletteCache.put(cleanedUrl, extracted)
    }
}

internal fun hasCachedArtworkPalette(artworkUrl: String?): Boolean {
    val cleanedUrl = sanitizeArtworkUrl(artworkUrl)
    return cleanedUrl.isNotBlank() && ArtworkPaletteCache.get(cleanedUrl) != null
}

internal suspend fun cacheArtworkPaletteFromImage(
    artworkUrl: String?,
    image: Image,
) {
    val cleanedUrl = sanitizeArtworkUrl(artworkUrl)
    if (cleanedUrl.isBlank() || ArtworkPaletteCache.get(cleanedUrl) != null) return
    extractAndCacheFromImage(cleanedUrl = cleanedUrl, image = image)
}

private fun resolveMemoryCachePalette(
    context: Context,
    cleanedUrl: String,
): Pair<ArtworkCanvasPalette, Boolean>? {
    val memoryImage = SingletonImageLoader.get(context)
        .memoryCache
        ?.get(MemoryCache.Key(cleanedUrl))
        ?.image
        ?: return null
    val extracted = extractPaletteFromCoilImage(memoryImage) ?: return null
    val rawBitmap = (memoryImage as? BitmapImage)?.bitmap
    val isSampleSized = rawBitmap != null &&
        rawBitmap.width <= SAMPLE_SIZE_PX &&
        rawBitmap.height <= SAMPLE_SIZE_PX
    if (isSampleSized) {
        ArtworkPaletteCache.put(cleanedUrl, extracted)
    }
    return extracted to !isSampleSized
}

suspend fun prefetchArtworkCanvasPalette(
    context: Context,
    artworkUrl: String?,
) {
    val cleanedUrl = sanitizeArtworkUrl(artworkUrl)
    if (cleanedUrl.isBlank() || ArtworkPaletteCache.get(cleanedUrl) != null) return
    loadAndCachePalette(context = context, cleanedUrl = cleanedUrl)
}

private fun lerpPalette(
    start: ArtworkCanvasPalette,
    stop: ArtworkCanvasPalette,
    fraction: Float,
): ArtworkCanvasPalette {
    val t = fraction.coerceIn(0f, 1f)
    if (t >= 0.999f) return stop
    if (t <= 0.001f) return start
    val startTopStops = normalizeEdgeStops(start.topEdgeStops, start.heroTopEdgeColor)
    val stopTopStops = normalizeEdgeStops(stop.topEdgeStops, stop.heroTopEdgeColor)
    val startBottomStops = normalizeEdgeStops(start.bottomEdgeStops, start.heroBottomEdgeColor)
    val stopBottomStops = normalizeEdgeStops(stop.bottomEdgeStops, stop.heroBottomEdgeColor)
    return ArtworkCanvasPalette(
        topColor = lerp(start.topColor, stop.topColor, t),
        bottomColor = lerp(start.bottomColor, stop.bottomColor, t),
        playAccentColor = lerp(start.playAccentColor, stop.playAccentColor, t),
        isLightCanvas = stop.isLightCanvas,
        heroTopEdgeColor = lerp(start.heroTopEdgeColor, stop.heroTopEdgeColor, t),
        heroBottomEdgeColor = lerp(start.heroBottomEdgeColor, stop.heroBottomEdgeColor, t),
        topEdgeStops = List(EDGE_STOP_COUNT) { index ->
            lerp(startTopStops[index], stopTopStops[index], t)
        },
        bottomEdgeStops = List(EDGE_STOP_COUNT) { index ->
            lerp(startBottomStops[index], stopBottomStops[index], t)
        },
    )
}

@Immutable
private data class PaletteResolution(
    val palette: ArtworkCanvasPalette,
    val isPending: Boolean,
    val resolvedSynchronously: Boolean = false,
    val refreshCanonical: Boolean = false,
)

@Immutable
private data class PaletteTransitionState(
    val startPalette: ArtworkCanvasPalette,
    val endPalette: ArtworkCanvasPalette,
    val lastWasPending: Boolean,
)

private fun resolveInitialPalette(
    context: Context,
    artworkUrl: String?,
    cleanedUrl: String,
    fallback: ArtworkCanvasPalette,
    neutralLoadingPalette: ArtworkCanvasPalette,
): PaletteResolution {
    if (artworkUrl == null) {
        return PaletteResolution(palette = neutralLoadingPalette, isPending = true)
    }
    if (cleanedUrl.isBlank()) {
        return PaletteResolution(
            palette = fallback,
            isPending = false,
            resolvedSynchronously = true,
        )
    }
    val cached = ArtworkPaletteCache.get(cleanedUrl)
    if (cached != null) {
        return PaletteResolution(
            palette = cached,
            isPending = false,
            resolvedSynchronously = true,
        )
    }
    val memoryHit = resolveMemoryCachePalette(context, cleanedUrl)
    return if (memoryHit != null) {
        val (palette, needsCanonicalRefresh) = memoryHit
        PaletteResolution(
            palette = palette,
            isPending = needsCanonicalRefresh,
            resolvedSynchronously = true,
            refreshCanonical = needsCanonicalRefresh,
        )
    } else {
        PaletteResolution(palette = neutralLoadingPalette, isPending = true)
    }
}

@Composable
fun rememberArtworkCanvasPalette(
    artworkUrl: String?,
    fallbackTitle: String,
    seedId: String = "default",
    episodeTitle: String = "",
): ArtworkCanvasPalette {
    val context = LocalContext.current
    val brinkColors = LocalBrinkColors.current
    val neutralLoadingPalette = remember(
        brinkColors.bgCanvas,
        brinkColors.surfaceGrouped,
        brinkColors.accentBrink,
    ) {
        val base = brinkColors.bgCanvas
        ArtworkCanvasPalette(
            topColor = base,
            bottomColor = brinkColors.surfaceGrouped,
            playAccentColor = brinkColors.accentBrink,
            isLightCanvas = base.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD,
            heroTopEdgeColor = base,
            heroBottomEdgeColor = base,
        )
    }
    val cleanedUrl = remember(artworkUrl) { sanitizeArtworkUrl(artworkUrl) }
    val fallback = remember(seedId, fallbackTitle, episodeTitle) {
        artworkCanvasPaletteFor(
            seedId = seedId,
            podcastTitle = fallbackTitle,
            episodeTitle = episodeTitle,
        )
    }
    var resolution by remember(artworkUrl, fallback, neutralLoadingPalette) {
        mutableStateOf(
            resolveInitialPalette(
                context = context,
                artworkUrl = artworkUrl,
                cleanedUrl = cleanedUrl,
                fallback = fallback,
                neutralLoadingPalette = neutralLoadingPalette,
            ),
        )
    }

    LaunchedEffect(artworkUrl, fallback, neutralLoadingPalette) {
        if (artworkUrl != null && cleanedUrl.isNotBlank() && resolution.isPending) {
            val extracted = loadAndCachePalette(
                context = context,
                cleanedUrl = cleanedUrl,
                bypassCache = resolution.refreshCanonical,
            )
            resolution = PaletteResolution(
                palette = extracted ?: resolution.palette.takeIf { resolution.resolvedSynchronously } ?: fallback,
                isPending = false,
                resolvedSynchronously = false,
                refreshCanonical = false,
            )
        }
    }

    var transitionState by remember {
        mutableStateOf(
            PaletteTransitionState(
                startPalette = resolution.palette,
                endPalette = resolution.palette,
                lastWasPending = resolution.isPending,
            ),
        )
    }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(resolution) {
        val targetPalette = resolution.palette
        val current = transitionState
        when {
            targetPalette == current.endPalette -> {
                transitionState = current.copy(lastWasPending = resolution.isPending)
            }
            current.lastWasPending && resolution.resolvedSynchronously -> {
                transitionState = PaletteTransitionState(
                    startPalette = targetPalette,
                    endPalette = targetPalette,
                    lastWasPending = false,
                )
                progress.snapTo(1f)
            }
            else -> {
                val currentPalette = lerpPalette(current.startPalette, current.endPalette, progress.value)
                transitionState = PaletteTransitionState(
                    startPalette = currentPalette,
                    endPalette = targetPalette,
                    lastWasPending = resolution.isPending,
                )
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = COLOR_ANIMATION_MS),
                )
            }
        }
    }

    return if (transitionState.lastWasPending && resolution.resolvedSynchronously) {
        resolution.palette
    } else {
        lerpPalette(transitionState.startPalette, transitionState.endPalette, progress.value)
    }
}
