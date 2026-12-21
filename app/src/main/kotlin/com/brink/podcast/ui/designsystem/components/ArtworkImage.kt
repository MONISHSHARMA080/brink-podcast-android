package com.brink.podcast.ui.designsystem.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.brink.podcast.ui.designsystem.theme.BrinkAccent
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin

private val Crimson99pi = Color(0xFF9E1B24)
private val ChartreuseHardFork = Color(0xFFE5E828)
private val HardForkBlue = Color(0xFF38B6FF)
private val EmeraldAcquired = Color(0xFF00633B)
private val EmeraldAcquiredTop = Color(0xFF00683E)
private val EmeraldAcquiredBottom = Color(0xFF005834)
private val GoldRolex = Color(0xFFE5C158)
private val GoldRolexShadow = Color(0xFFB5923D)
private val DecoderSageTop = Color(0xFFD6DBD4)
private val DecoderSageBottom = Color(0xFFC8CEC6)
private val DecoderChartreuse = Color(0xFFC5DF00)
private val DecoderChartreuseHighlight = Color(0xFFDFF42B)
private val DecoderChartreuseDeep = Color(0xFF5B6E00)
private val DecoderOlivePlay = Color(0xFF6B8410)
private val DecoderDeepInk = Color(0xFF141714)
private val DecoderCandleDark = Color(0xFF2B302C)
private val WhitespaceRegex = Regex("\\s+")
private val BrinkStudioBarHeights = floatArrayOf(0.28f, 0.52f, 0.72f, 0.44f, 0.62f)

private val FallbackEditorialColors: List<Color> = listOf(
    Color(0xFF1F4E5F),
    Color(0xFF8C3B2B),
    Color(0xFF2D5A4C),
    Color(0xFF3E4C5E),
    Color(0xFF7A4B2A),
    Color(0xFF2B4162),
    Color(0xFF5D4037),
    Color(0xFF37474F),
)

internal const val LIGHT_CANVAS_LUMINANCE_THRESHOLD = 0.42f

@Immutable
data class ArtworkCanvasPalette(
    val topColor: Color,
    val bottomColor: Color,
    val playAccentColor: Color,
    val isLightCanvas: Boolean,
    val heroTopEdgeColor: Color = topColor,
    val heroBottomEdgeColor: Color = topColor,
    val topEdgeStops: List<Color> = listOf(heroTopEdgeColor, heroTopEdgeColor),
    val bottomEdgeStops: List<Color> = listOf(heroBottomEdgeColor, heroBottomEdgeColor),
) {
    val isLightTopEdge: Boolean
        get() = heroTopEdgeColor.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD

    val isLightBottomEdge: Boolean
        get() = heroBottomEdgeColor.luminance() > LIGHT_CANVAS_LUMINANCE_THRESHOLD
}

private enum class EditorialShowKind {
    NinetyNinePi,
    HardFork,
    Acquired,
    Decoder,
    BrinkStudio,
    Generic,
}

private fun resolveEditorialShowKind(seedId: String, title: String): EditorialShowKind {
    val combined = "$seedId $title".lowercase()
    return when {
        "decoder" in combined -> EditorialShowKind.Decoder
        "99pi" in combined || "99%" in combined -> EditorialShowKind.NinetyNinePi
        "hardfork" in combined || "hard fork" in combined -> EditorialShowKind.HardFork
        "acquired" in combined -> EditorialShowKind.Acquired
        "brink" in combined || "cadence" in combined -> EditorialShowKind.BrinkStudio
        else -> EditorialShowKind.Generic
    }
}

fun artworkAccentColorFor(seedId: String, title: String = ""): Color =
    when (resolveEditorialShowKind(seedId, title)) {
        EditorialShowKind.Decoder -> DecoderSageTop
        EditorialShowKind.NinetyNinePi -> Crimson99pi
        EditorialShowKind.HardFork -> ChartreuseHardFork
        EditorialShowKind.Acquired -> EmeraldAcquired
        EditorialShowKind.BrinkStudio -> BrinkAccent
        EditorialShowKind.Generic -> {
            val index = seedId.hashCode().absoluteValue % FallbackEditorialColors.size
            FallbackEditorialColors[index]
        }
    }

fun artworkCanvasPaletteFor(
    seedId: String,
    podcastTitle: String = "",
    episodeTitle: String = "",
): ArtworkCanvasPalette {
    val combinedTitle = "$podcastTitle $episodeTitle"
    return when (resolveEditorialShowKind(seedId, combinedTitle)) {
        EditorialShowKind.Decoder -> ArtworkCanvasPalette(
            topColor = DecoderSageTop,
            bottomColor = DecoderSageBottom,
            playAccentColor = DecoderOlivePlay,
            isLightCanvas = true,
        )
        EditorialShowKind.Acquired -> ArtworkCanvasPalette(
            topColor = EmeraldAcquiredTop,
            bottomColor = EmeraldAcquiredBottom,
            playAccentColor = EmeraldAcquired,
            isLightCanvas = false,
        )
        EditorialShowKind.HardFork -> ArtworkCanvasPalette(
            topColor = ChartreuseHardFork,
            bottomColor = Color(0xFFD2D51F),
            playAccentColor = Color(0xFF141714),
            isLightCanvas = true,
        )
        EditorialShowKind.NinetyNinePi -> ArtworkCanvasPalette(
            topColor = Crimson99pi,
            bottomColor = Color(0xFF7B131A),
            playAccentColor = Crimson99pi,
            isLightCanvas = false,
        )
        EditorialShowKind.BrinkStudio -> ArtworkCanvasPalette(
            topColor = BrinkAccent,
            bottomColor = Color(0xFFD64316),
            playAccentColor = BrinkAccent,
            isLightCanvas = false,
        )
        EditorialShowKind.Generic -> {
            val base = artworkAccentColorFor(seedId, combinedTitle)
            ArtworkCanvasPalette(
                topColor = base,
                bottomColor = Color(
                    red = (base.red * 0.78f).coerceIn(0f, 1f),
                    green = (base.green * 0.78f).coerceIn(0f, 1f),
                    blue = (base.blue * 0.78f).coerceIn(0f, 1f),
                    alpha = 1f,
                ),
                playAccentColor = base,
                isLightCanvas = false,
            )
        }
    }
}

@Composable
fun ArtworkImage(
    url: String,
    seedId: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    podcastTitle: String = "",
    @Suppress("UNUSED_PARAMETER") fallbackIconSize: Dp = 32.dp,
) {
    val showLabel = podcastTitle.ifBlank { contentDescription.orEmpty() }
    val showKind = resolveEditorialShowKind(seedId = seedId, title = showLabel)
    val isRolexEpisode = "rolex" in contentDescription.orEmpty().lowercase()
    val hasRemoteUrl = url.isNotBlank()
    var remoteLoaded by remember(url) { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (!hasRemoteUrl || !remoteLoaded) {
            EditorialCoverArt(
                showKind = showKind,
                seedId = seedId,
                title = showLabel,
                isRolexEpisode = isRolexEpisode,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(artworkAccentColorFor(seedId = seedId, title = showLabel)),
            )
        }
        if (hasRemoteUrl) {
            RemoteArtworkOverlay(
                url = url,
                contentDescription = contentDescription,
                onLoadSuccess = { remoteLoaded = true },
                onLoadError = { remoteLoaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun EpisodeHeroArtwork(
    url: String,
    seedId: String,
    podcastTitle: String,
    episodeTitle: String,
    modifier: Modifier = Modifier,
) {
    val combinedTitle = "$podcastTitle $episodeTitle"
    val showKind = resolveEditorialShowKind(seedId = seedId, title = combinedTitle)
    val isRolexEpisode = "rolex" in episodeTitle.lowercase()
    val hasRemoteUrl = url.isNotBlank()
    var remoteLoaded by remember(url) { mutableStateOf(false) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (!hasRemoteUrl || !remoteLoaded) {
            if (showKind == EditorialShowKind.Acquired && isRolexEpisode) {
                RolexSeamlessHeroEmblem(modifier = Modifier.fillMaxSize())
            } else {
                EditorialCoverArt(
                    showKind = showKind,
                    seedId = seedId,
                    title = podcastTitle.ifBlank { episodeTitle },
                    isRolexEpisode = isRolexEpisode,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(artworkAccentColorFor(seedId = seedId, title = combinedTitle)),
            )
        }
        if (hasRemoteUrl) {
            RemoteArtworkOverlay(
                url = url,
                contentDescription = episodeTitle,
                onLoadSuccess = { remoteLoaded = true },
                onLoadError = { remoteLoaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun RemoteArtworkOverlay(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onLoadSuccess: () -> Unit = {},
    onLoadError: () -> Unit = {},
) {
    val cleanedUrl = remember(url) {
        url.replace("\r", "").replace("\n", "").replace("\t", "").trim()
    }
    var attemptedHttpsUpgrade by remember(cleanedUrl) { mutableStateOf(false) }
    val activeUrl = remember(cleanedUrl, attemptedHttpsUpgrade) {
        if (attemptedHttpsUpgrade && cleanedUrl.startsWith("http://", ignoreCase = true)) {
            "https://" + cleanedUrl.substring(7)
        } else {
            cleanedUrl
        }
    }
    if (activeUrl.isBlank()) return

    val context = LocalContext.current
    val request = remember(context, activeUrl) {
        ImageRequest.Builder(context)
            .data(activeUrl)
            .memoryCacheKey(activeUrl)
            .placeholderMemoryCacheKey(activeUrl)
            .crossfade(false)
            .build()
    }

    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        onSuccess = { onLoadSuccess() },
        onError = { state ->
            Log.w(
                "ArtworkImage",
                "Failed to load artwork url=$activeUrl error=${state.result.throwable.message}",
            )
            onLoadError()
            if (!attemptedHttpsUpgrade && cleanedUrl.startsWith("http://", ignoreCase = true)) {
                attemptedHttpsUpgrade = true
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun EditorialCoverArt(
    showKind: EditorialShowKind,
    seedId: String,
    title: String,
    isRolexEpisode: Boolean,
    modifier: Modifier = Modifier,
) {
    when (showKind) {
        EditorialShowKind.Decoder -> DecoderEditorialCover(modifier)
        EditorialShowKind.NinetyNinePi -> NinetyNineInvisibleCover(modifier)
        EditorialShowKind.HardFork -> HardForkCover(modifier)
        EditorialShowKind.Acquired -> AcquiredCover(
            wordmark = if (isRolexEpisode) "ROLEX" else "ACQUIRED",
            modifier = modifier,
        )
        EditorialShowKind.BrinkStudio -> BrinkStudioCover(modifier)
        EditorialShowKind.Generic -> GenericEditorialCover(seedId = seedId, title = title, modifier = modifier)
    }
}

private data class DecoderCandle(
    val x: Float,
    val top: Float,
    val bodyTop: Float,
    val bodyBottom: Float,
    val bottom: Float,
    val isLime: Boolean,
)

private val DecoderCandles = listOf(
    DecoderCandle(0.76f, 0.50f, 0.55f, 0.64f, 0.70f, true),
    DecoderCandle(0.805f, 0.47f, 0.52f, 0.61f, 0.66f, false),
    DecoderCandle(0.855f, 0.43f, 0.48f, 0.58f, 0.63f, false),
    DecoderCandle(0.905f, 0.40f, 0.45f, 0.54f, 0.59f, false),
    DecoderCandle(0.95f, 0.44f, 0.49f, 0.60f, 0.66f, true),
    DecoderCandle(0.992f, 0.49f, 0.54f, 0.68f, 0.74f, true),
)

private fun buildDecoderSilhouettePath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.06f, h * 0.58f)
    cubicTo(w * 0.05f, h * 0.44f, w * 0.09f, h * 0.34f, w * 0.21f, h * 0.32f)
    cubicTo(w * 0.29f, h * 0.31f, w * 0.36f, h * 0.39f, w * 0.46f, h * 0.35f)
    cubicTo(w * 0.56f, h * 0.31f, w * 0.64f, h * 0.17f, w * 0.76f, h * 0.19f)
    cubicTo(w * 0.85f, h * 0.21f, w * 0.92f, h * 0.29f, w * 0.89f, h * 0.40f)
    cubicTo(w * 0.86f, h * 0.48f, w * 0.78f, h * 0.53f, w * 0.81f, h * 0.64f)
    cubicTo(w * 0.83f, h * 0.73f, w * 0.74f, h * 0.84f, w * 0.62f, h * 0.88f)
    cubicTo(w * 0.50f, h * 0.91f, w * 0.41f, h * 0.86f, w * 0.32f, h * 0.87f)
    cubicTo(w * 0.23f, h * 0.88f, w * 0.21f, h * 0.77f, w * 0.14f, h * 0.74f)
    cubicTo(w * 0.08f, h * 0.71f, w * 0.06f, h * 0.65f, w * 0.06f, h * 0.58f)
    close()
}

private fun buildDecoderPrismPath(center: Offset, outerRadius: Float): Path = Path().apply {
    moveTo(center.x - outerRadius * 0.82f, center.y + outerRadius * 0.36f)
    lineTo(center.x + outerRadius * 0.18f, center.y - outerRadius * 0.62f)
    lineTo(center.x + outerRadius * 0.86f, center.y - outerRadius * 0.12f)
    lineTo(center.x - outerRadius * 0.12f, center.y + outerRadius * 0.84f)
    close()
}

@Composable
private fun DecoderEditorialCover(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .background(DecoderSageTop)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val bodyW = w * 0.024f
                val bodyCorner = CornerRadius(bodyW * 0.25f, bodyW * 0.25f)
                val wickStroke = (w * 0.0045f).coerceAtLeast(1.2f)
                val mapPath = buildDecoderSilhouettePath(w, h)
                val motifCenter = Offset(w * 0.50f, h * 0.51f)
                val outerRadius = w * 0.255f
                val motifRadialBrush = Brush.radialGradient(
                    colors = listOf(
                        DecoderChartreuseHighlight,
                        DecoderChartreuse,
                        DecoderChartreuseDeep,
                        DecoderDeepInk,
                    ),
                    center = Offset(motifCenter.x - outerRadius * 0.22f, motifCenter.y - outerRadius * 0.26f),
                    radius = outerRadius * 1.42f,
                )
                val ringStrokePx = (w * 0.0065f).coerceAtLeast(1.6f)
                val outerRingStroke = Stroke(width = ringStrokePx)
                val innerRingStroke = Stroke(width = ringStrokePx * 1.2f)
                val innerRingCenter = Offset(
                    motifCenter.x + outerRadius * 0.14f,
                    motifCenter.y - outerRadius * 0.10f,
                )
                val prismPath = buildDecoderPrismPath(motifCenter, outerRadius)
                val prismBrush = Brush.linearGradient(
                    colors = listOf(
                        DecoderDeepInk.copy(alpha = 0.78f),
                        DecoderChartreuse.copy(alpha = 0.18f),
                        DecoderChartreuseHighlight.copy(alpha = 0.52f),
                    ),
                    start = Offset(motifCenter.x - outerRadius, motifCenter.y + outerRadius),
                    end = Offset(motifCenter.x + outerRadius, motifCenter.y - outerRadius),
                )
                val dotPositions = List(11) { i ->
                    val angle = -2.35 + i * 0.16
                    val dist = outerRadius * 0.88f
                    Offset(
                        motifCenter.x + (cos(angle) * dist).toFloat(),
                        motifCenter.y + (sin(angle) * dist).toFloat(),
                    ) to (w * 0.0085f) * (1f - i * 0.045f)
                }

                onDrawBehind {
                    DecoderCandles.forEach { c ->
                        val cx = w * c.x
                        val color = if (c.isLime) DecoderChartreuse else DecoderCandleDark
                        drawLine(
                            color = color.copy(alpha = 0.85f),
                            start = Offset(cx, h * c.top),
                            end = Offset(cx, h * c.bottom),
                            strokeWidth = wickStroke,
                            cap = StrokeCap.Round,
                        )
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(cx - bodyW / 2f, h * c.bodyTop),
                            size = Size(bodyW, h * (c.bodyBottom - c.bodyTop)),
                            cornerRadius = bodyCorner,
                        )
                    }

                    drawPath(path = mapPath, color = DecoderDeepInk)

                    drawCircle(brush = motifRadialBrush, radius = outerRadius, center = motifCenter)
                    drawCircle(
                        color = DecoderDeepInk.copy(alpha = 0.72f),
                        radius = outerRadius * 0.72f,
                        center = motifCenter,
                        style = outerRingStroke,
                    )
                    drawCircle(
                        color = DecoderChartreuseHighlight.copy(alpha = 0.88f),
                        radius = outerRadius * 0.44f,
                        center = innerRingCenter,
                        style = innerRingStroke,
                    )
                    drawPath(path = prismPath, brush = prismBrush)

                    dotPositions.forEach { (dotCenter, dotRadius) ->
                        drawCircle(
                            color = DecoderChartreuseHighlight.copy(alpha = 0.90f),
                            radius = dotRadius,
                            center = dotCenter,
                        )
                    }

                    for (row in 0..4) {
                        val y = motifCenter.y + outerRadius * (0.20f + row * 0.12f)
                        val halfSpan = outerRadius * (0.64f - row * 0.10f)
                        drawLine(
                            color = DecoderDeepInk.copy(alpha = 0.58f),
                            start = Offset(motifCenter.x - halfSpan, y),
                            end = Offset(motifCenter.x + halfSpan, y),
                            strokeWidth = ringStrokePx * 0.9f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            },
    )
}

@Composable
private fun RolexSeamlessHeroEmblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(
            modifier = Modifier
                .size(width = 82.dp, height = 70.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val baseY = h * 0.78f
                    val baseRx = w * 0.25f
                    val baseRy = h * 0.092f
                    val tips = listOf(
                        Offset(w * 0.11f, h * 0.24f),
                        Offset(w * 0.30f, h * 0.15f),
                        Offset(w * 0.50f, h * 0.11f),
                        Offset(w * 0.70f, h * 0.15f),
                        Offset(w * 0.89f, h * 0.24f),
                    )
                    val baseAnchors = floatArrayOf(
                        cx - baseRx * 0.84f,
                        cx - baseRx * 0.44f,
                        cx,
                        cx + baseRx * 0.44f,
                        cx + baseRx * 0.84f,
                    )
                    val tipHalfW = w * 0.014f
                    val rootHalfW = w * 0.052f
                    val tinePaths = tips.mapIndexed { index, tip ->
                        val rootX = baseAnchors[index]
                        Path().apply {
                            moveTo(rootX - rootHalfW, baseY)
                            lineTo(tip.x - tipHalfW, tip.y)
                            lineTo(tip.x + tipHalfW, tip.y)
                            lineTo(rootX + rootHalfW, baseY)
                            close()
                        }
                    }
                    val tipBallRadius = w * 0.039f
                    val tipBallCenters = tips.map { Offset(it.x, it.y - w * 0.012f) }
                    val outerOvalTopLeft = Offset(cx - baseRx * 1.12f, baseY - baseRy * 0.85f)
                    val outerOvalSize = Size(baseRx * 2.24f, baseRy * 1.95f)
                    val midOvalTopLeft = Offset(cx - baseRx * 0.78f, baseY - baseRy * 0.22f)
                    val midOvalSize = Size(baseRx * 1.56f, baseRy * 0.92f)
                    val innerOvalTopLeft = Offset(cx - baseRx * 0.62f, baseY - baseRy * 0.06f)
                    val innerOvalSize = Size(baseRx * 1.24f, baseRy * 0.62f)

                    onDrawBehind {
                        tinePaths.forEachIndexed { index, tinePath ->
                            drawPath(path = tinePath, color = GoldRolex)
                            drawCircle(
                                color = GoldRolex,
                                radius = tipBallRadius,
                                center = tipBallCenters[index],
                            )
                        }
                        drawOval(color = GoldRolex, topLeft = outerOvalTopLeft, size = outerOvalSize)
                        drawOval(color = GoldRolexShadow, topLeft = midOvalTopLeft, size = midOvalSize)
                        drawOval(color = EmeraldAcquired, topLeft = innerOvalTopLeft, size = innerOvalSize)
                    }
                },
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "ROLEX",
            color = Color.White,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            letterSpacing = 2.8.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun NinetyNineInvisibleCover(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(0) }
    val sizeDp = with(density) { widthPx.toDp() }

    Box(
        modifier = modifier
            .background(Crimson99pi)
            .onSizeChanged { if (it.width != widthPx) widthPx = it.width },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val gridSteps = 6
                    val stepX = size.width / gridSteps
                    val stepY = size.height / gridSteps
                    val gridColor = Color.White.copy(alpha = 0.14f)
                    val stroke = (size.minDimension * 0.006f).coerceAtLeast(0.75f)
                    onDrawBehind {
                        for (i in 1 until gridSteps) {
                            drawLine(gridColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height), stroke)
                            drawLine(gridColor, Offset(0f, stepY * i), Offset(size.width, stepY * i), stroke)
                        }
                    }
                },
        )
        if (widthPx > 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding((sizeDp * 0.08f).coerceAtLeast(3.dp)),
            ) {
                Text(
                    text = "99%",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = (sizeDp.value * 0.31f).coerceIn(11f, 92f).sp,
                    lineHeight = (sizeDp.value * 0.32f).coerceIn(12f, 94f).sp,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                )
                if (sizeDp >= 48.dp) {
                    Text(
                        text = "INVISIBLE",
                        color = Color.White.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Bold,
                        fontSize = (sizeDp.value * 0.10f).coerceIn(5.5f, 26f).sp,
                        lineHeight = (sizeDp.value * 0.11f).coerceIn(6f, 28f).sp,
                        letterSpacing = (sizeDp.value * 0.015f).coerceIn(0.4f, 4f).sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private data class HardForkDot(
    val center: Offset,
    val radius: Float,
    val color: Color,
)

@Composable
private fun HardForkCover(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(0) }
    val sizeDp = with(density) { widthPx.toDp() }

    Box(
        modifier = modifier
            .background(ChartreuseHardFork)
            .onSizeChanged { if (it.width != widthPx) widthPx = it.width },
        contentAlignment = Alignment.BottomStart,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val center = Offset(size.width * 0.70f, size.height * 0.30f)
                    val minDim = size.minDimension
                    val maxRadius = minDim * 0.44f
                    val rays = 12
                    val rings = 4
                    val dots = buildList(rays * rings) {
                        for (ring in 1..rings) {
                            val radius = maxRadius * (ring.toFloat() / rings.toFloat())
                            val dotRadius = (minDim * 0.022f) * (1.25f - ring * 0.18f)
                            for (ray in 0 until rays) {
                                val angle = (2.0 * PI * ray / rays) + (ring * 0.18)
                                val cx = center.x + (cos(angle) * radius).toFloat()
                                val cy = center.y + (sin(angle) * radius).toFloat()
                                val dotColor = if ((ray + ring) % 2 == 0) HardForkBlue else BrinkAccent
                                add(HardForkDot(Offset(cx, cy), dotRadius, dotColor))
                            }
                        }
                    }
                    val centerDotRadius = minDim * 0.04f
                    onDrawBehind {
                        dots.forEach { dot ->
                            drawCircle(color = dot.color, radius = dot.radius, center = dot.center)
                        }
                        drawCircle(color = BrinkAccent, radius = centerDotRadius, center = center)
                    }
                },
        )
        if (widthPx > 0) {
            Text(
                text = "Hard\nFork",
                color = Color.Black,
                fontWeight = FontWeight.Black,
                fontSize = (sizeDp.value * 0.24f).coerceIn(9.5f, 68f).sp,
                lineHeight = (sizeDp.value * 0.24f).coerceIn(10f, 68f).sp,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.padding((sizeDp * 0.10f).coerceAtLeast(4.dp)),
            )
        }
    }
}

@Composable
private fun AcquiredCover(
    modifier: Modifier = Modifier,
    wordmark: String = "ACQUIRED",
) {
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(0) }
    val sizeDp = with(density) { widthPx.toDp() }

    Box(
        modifier = modifier
            .background(EmeraldAcquired)
            .onSizeChanged { if (it.width != widthPx) widthPx = it.width },
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cx = size.width * 0.5f
                    val baseY = size.height * 0.44f
                    val crownW = size.width * 0.34f
                    val crownH = size.height * 0.17f
                    val crownPath = Path().apply {
                        moveTo(cx - crownW * 0.5f, baseY)
                        lineTo(cx - crownW * 0.58f, baseY - crownH * 0.85f)
                        lineTo(cx - crownW * 0.22f, baseY - crownH * 0.32f)
                        lineTo(cx, baseY - crownH)
                        lineTo(cx + crownW * 0.22f, baseY - crownH * 0.32f)
                        lineTo(cx + crownW * 0.58f, baseY - crownH * 0.85f)
                        lineTo(cx + crownW * 0.5f, baseY)
                        close()
                    }
                    val barH = (size.minDimension * 0.022f).coerceAtLeast(1.5f)
                    val barTopLeft = Offset(cx - crownW * 0.5f, baseY + barH * 1.1f)
                    val barSize = Size(crownW, barH)
                    val barCorner = CornerRadius(barH, barH)
                    onDrawBehind {
                        drawPath(path = crownPath, color = GoldRolex)
                        drawRoundRect(
                            color = GoldRolex,
                            topLeft = barTopLeft,
                            size = barSize,
                            cornerRadius = barCorner,
                        )
                    }
                },
        )
        if (widthPx > 0) {
            Text(
                text = wordmark,
                color = Color.White,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp.value * 0.135f).coerceIn(6.5f, 36f).sp,
                letterSpacing = (sizeDp.value * 0.015f).coerceIn(0.4f, 3.5f).sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (sizeDp * 0.18f).coerceAtLeast(6.dp)),
            )
        }
    }
}

@Composable
private fun BrinkStudioCover(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(BrinkAccent),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val barWidth = size.width * 0.095f
                    val gap = size.width * 0.055f
                    val totalWidth = BrinkStudioBarHeights.size * barWidth + (BrinkStudioBarHeights.size - 1) * gap
                    val startX = (size.width - totalWidth) / 2f
                    val barCorner = CornerRadius(barWidth / 2f, barWidth / 2f)
                    val barRects = BrinkStudioBarHeights.mapIndexed { index, fraction ->
                        val h = size.height * fraction
                        val x = startX + index * (barWidth + gap)
                        val y = (size.height - h) / 2f
                        Offset(x, y) to Size(barWidth, h)
                    }
                    onDrawBehind {
                        rotate(degrees = -18f, pivot = center) {
                            barRects.forEach { (topLeft, rectSize) ->
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = topLeft,
                                    size = rectSize,
                                    cornerRadius = barCorner,
                                )
                            }
                        }
                    }
                },
        )
    }
}

@Composable
private fun GenericEditorialCover(
    seedId: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val bg = artworkAccentColorFor(seedId, title)
    val label = remember(title) { title.trim().ifBlank { "PODCAST" } }
    val monogram = remember(label) {
        label.split(WhitespaceRegex)
            .map { token -> token.filter { it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "P" }
    }
    val density = LocalDensity.current
    var widthPx by remember { mutableIntStateOf(0) }
    val sizeDp = with(density) { widthPx.toDp() }

    Box(
        modifier = modifier
            .background(bg)
            .onSizeChanged { if (it.width != widthPx) widthPx = it.width },
        contentAlignment = Alignment.BottomStart,
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val circleRadius = size.minDimension * 0.46f
                    val circleCenter = Offset(size.width * 0.85f, size.height * 0.18f)
                    val circleColor = Color.White.copy(alpha = 0.08f)
                    onDrawBehind {
                        drawCircle(color = circleColor, radius = circleRadius, center = circleCenter)
                    }
                },
        )
        if (widthPx > 0) {
            if (sizeDp >= 64.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((sizeDp * 0.10f).coerceAtLeast(4.dp)),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = monogram,
                        color = Color.White.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Black,
                        fontSize = (sizeDp.value * 0.26f).coerceIn(11f, 64f).sp,
                        lineHeight = (sizeDp.value * 0.28f).coerceIn(12f, 66f).sp,
                        maxLines = 1,
                    )
                    Text(
                        text = label,
                        color = Color.White.copy(alpha = 0.82f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (sizeDp.value * 0.11f).coerceIn(8f, 22f).sp,
                        lineHeight = (sizeDp.value * 0.13f).coerceIn(9f, 26f).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = monogram,
                        color = Color.White.copy(alpha = 0.94f),
                        fontWeight = FontWeight.Black,
                        fontSize = (sizeDp.value * 0.34f).coerceIn(13f, 24f).sp,
                        lineHeight = (sizeDp.value * 0.36f).coerceIn(14f, 26f).sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
