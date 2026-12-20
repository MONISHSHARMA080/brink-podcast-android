package com.brink.podcast.ui.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import kotlin.math.PI
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin

private val Crimson99pi = Color(0xFF9E1B24)
private val ChartreuseHardFork = Color(0xFFE5E828)
private val HardForkBlue = Color(0xFF38B6FF)
private val HardForkOrange = Color(0xFFFF5A26)
private val EmeraldAcquired = Color(0xFF00633B)
private val EmeraldAcquiredTop = Color(0xFF00683E)
private val EmeraldAcquiredBottom = Color(0xFF005834)
private val GoldRolex = Color(0xFFE5C158)
private val GoldRolexShadow = Color(0xFFB5923D)
private val VermilionBrink = Color(0xFFFF5A26)
private val DecoderSageTop = Color(0xFFD6DBD4)
private val DecoderSageBottom = Color(0xFFC8CEC6)
private val DecoderChartreuse = Color(0xFFC5DF00)
private val DecoderChartreuseHighlight = Color(0xFFDFF42B)
private val DecoderChartreuseDeep = Color(0xFF5B6E00)
private val DecoderOlivePlay = Color(0xFF6B8410)
private val DecoderDeepInk = Color(0xFF141714)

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

/**
 * Full-bleed canvas color & ink metadata derived from a show/episode's editorial cover art.
 */
data class ArtworkCanvasPalette(
    val topColor: Color,
    val bottomColor: Color,
    val playAccentColor: Color,
    val isLightCanvas: Boolean,
    val heroTopEdgeColor: Color = topColor,
    val heroBottomEdgeColor: Color = topColor,
)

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

/**
 * Returns the primary editorial hue associated with a show [seedId] / [title], used for
 * Now Playing backdrops and Podcast Detail hero gradients.
 */
fun artworkAccentColorFor(seedId: String, title: String = ""): Color =
    when (resolveEditorialShowKind(seedId, title)) {
        EditorialShowKind.Decoder -> DecoderSageTop
        EditorialShowKind.NinetyNinePi -> Crimson99pi
        EditorialShowKind.HardFork -> ChartreuseHardFork
        EditorialShowKind.Acquired -> EmeraldAcquired
        EditorialShowKind.BrinkStudio -> VermilionBrink
        EditorialShowKind.Generic -> {
            val index = seedId.hashCode().absoluteValue % FallbackEditorialColors.size
            FallbackEditorialColors[index]
        }
    }

/**
 * Returns the full-bleed canvas palette (top/bottom field color, play-icon accent, and ink polarity)
 * for full-bleed screens such as NowPlayingSheet and EpisodeDetailScreen.
 */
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
            topColor = VermilionBrink,
            bottomColor = Color(0xFFD64316),
            playAccentColor = VermilionBrink,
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

/**
 * Returns a deterministic rich gradient [Brush] derived from [seedId].
 */
fun artworkBrushFor(seedId: String, title: String = ""): Brush {
    val base = artworkAccentColorFor(seedId, title)
    return Brush.linearGradient(
        colors = listOf(
            base,
            Color(
                red = (base.red * 0.62f).coerceIn(0f, 1f),
                green = (base.green * 0.62f).coerceIn(0f, 1f),
                blue = (base.blue * 0.62f).coerceIn(0f, 1f),
                alpha = 1f,
            ),
        ),
    )
}

/**
 * Renders podcast or episode artwork via Coil 3 [AsyncImage] with deterministic, magazine-grade
 * editorial cover art when offline, loading, or running in Roborazzi JVM tests.
 */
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

    Box(modifier = modifier) {
        EditorialCoverArt(
            showKind = showKind,
            seedId = seedId,
            title = showLabel,
            isRolexEpisode = isRolexEpisode,
            modifier = Modifier.fillMaxSize(),
        )
        if (url.isNotBlank()) {
            RemoteArtworkOverlay(
                url = url,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Seamless full-bleed hero artwork for EpisodeDetailScreen — renders emblem/editorial artwork
 * directly on the parent full-bleed color canvas with no card frame or border.
 */
@Composable
fun EpisodeHeroArtwork(
    url: String,
    seedId: String,
    podcastTitle: String,
    episodeTitle: String,
    modifier: Modifier = Modifier,
) {
    val showKind = resolveEditorialShowKind(seedId = seedId, title = "$podcastTitle $episodeTitle")
    val isRolexEpisode = "rolex" in episodeTitle.lowercase()

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        when {
            showKind == EditorialShowKind.Acquired && isRolexEpisode -> {
                RolexSeamlessHeroEmblem(modifier = Modifier.fillMaxSize())
            }
            else -> {
                EditorialCoverArt(
                    showKind = showKind,
                    seedId = seedId,
                    title = podcastTitle.ifBlank { episodeTitle },
                    isRolexEpisode = isRolexEpisode,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (url.isNotBlank()) {
            RemoteArtworkOverlay(
                url = url,
                contentDescription = episodeTitle,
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
        onError = { state ->
            Log.w(
                "ArtworkImage",
                "Failed to load artwork url=$activeUrl error=${state.result.throwable.message}",
            )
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

/**
 * High-contrast magazine-grade editorial graphic for Decoder on a light sage-gray full-bleed canvas:
 * bold organic black silhouette, rising market candlestick bars on the right, and a luminous
 * acid-chartreuse geometric silicon/lens prism motif with halftone texture in the center.
 */
@Composable
private fun DecoderEditorialCover(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(DecoderSageTop)) {
        val w = size.width
        val h = size.height

        drawDecoderCandlesticks(w = w, h = h)
        drawDecoderSilhouette(w = w, h = h)
        drawDecoderGeometricMotif(w = w, h = h)
    }
}

private fun DrawScope.drawDecoderSilhouette(w: Float, h: Float) {
    val mapPath = Path().apply {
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
    drawPath(path = mapPath, color = DecoderDeepInk)
}

private fun DrawScope.drawDecoderCandlesticks(w: Float, h: Float) {
    val candles = listOf(
        DecoderCandle(0.76f, 0.50f, 0.55f, 0.64f, 0.70f, true),
        DecoderCandle(0.805f, 0.47f, 0.52f, 0.61f, 0.66f, false),
        DecoderCandle(0.855f, 0.43f, 0.48f, 0.58f, 0.63f, false),
        DecoderCandle(0.905f, 0.40f, 0.45f, 0.54f, 0.59f, false),
        DecoderCandle(0.95f, 0.44f, 0.49f, 0.60f, 0.66f, true),
        DecoderCandle(0.992f, 0.49f, 0.54f, 0.68f, 0.74f, true),
    )
    val bodyW = w * 0.024f
    val wickStroke = (w * 0.0045f).coerceAtLeast(1.2f)
    candles.forEach { c ->
        val cx = w * c.x
        val color = if (c.isLime) DecoderChartreuse else Color(0xFF2B302C)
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
            cornerRadius = CornerRadius(bodyW * 0.25f, bodyW * 0.25f),
        )
    }
}

private fun DrawScope.drawDecoderGeometricMotif(w: Float, h: Float) {
    val center = Offset(w * 0.50f, h * 0.51f)
    val outerRadius = w * 0.255f

    // Luminous acid-chartreuse editorial orb with dramatic duotone lighting
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                DecoderChartreuseHighlight,
                DecoderChartreuse,
                DecoderChartreuseDeep,
                DecoderDeepInk,
            ),
            center = Offset(center.x - outerRadius * 0.22f, center.y - outerRadius * 0.26f),
            radius = outerRadius * 1.42f,
        ),
        radius = outerRadius,
        center = center,
    )

    // Precision concentric architectural rings evoking optical/silicon geometry
    val ringStroke = (w * 0.0065f).coerceAtLeast(1.6f)
    drawCircle(
        color = DecoderDeepInk.copy(alpha = 0.72f),
        radius = outerRadius * 0.72f,
        center = center,
        style = Stroke(width = ringStroke),
    )
    drawCircle(
        color = DecoderChartreuseHighlight.copy(alpha = 0.88f),
        radius = outerRadius * 0.44f,
        center = Offset(center.x + outerRadius * 0.14f, center.y - outerRadius * 0.10f),
        style = Stroke(width = ringStroke * 1.2f),
    )

    // Editorial diagonal duotone slice / prism ribbon
    val prismPath = Path().apply {
        moveTo(center.x - outerRadius * 0.82f, center.y + outerRadius * 0.36f)
        lineTo(center.x + outerRadius * 0.18f, center.y - outerRadius * 0.62f)
        lineTo(center.x + outerRadius * 0.86f, center.y - outerRadius * 0.12f)
        lineTo(center.x - outerRadius * 0.12f, center.y + outerRadius * 0.84f)
        close()
    }
    drawPath(
        path = prismPath,
        brush = Brush.linearGradient(
            colors = listOf(
                DecoderDeepInk.copy(alpha = 0.78f),
                DecoderChartreuse.copy(alpha = 0.18f),
                DecoderChartreuseHighlight.copy(alpha = 0.52f),
            ),
            start = Offset(center.x - outerRadius, center.y + outerRadius),
            end = Offset(center.x + outerRadius, center.y - outerRadius),
        ),
    )

    // Crisp halftone dot-matrix arc along upper-left highlight
    val dots = 11
    for (i in 0 until dots) {
        val angle = (-2.35 + i * 0.16)
        val dist = outerRadius * 0.88f
        val dx = center.x + (cos(angle) * dist).toFloat()
        val dy = center.y + (sin(angle) * dist).toFloat()
        drawCircle(
            color = DecoderChartreuseHighlight.copy(alpha = 0.90f),
            radius = (w * 0.0085f) * (1f - i * 0.045f),
            center = Offset(dx, dy),
        )
    }

    // Precision architectural horizontal scanlines inside lower hemisphere
    for (row in 0..4) {
        val y = center.y + outerRadius * (0.20f + row * 0.12f)
        val halfSpan = outerRadius * (0.64f - row * 0.10f)
        drawLine(
            color = DecoderDeepInk.copy(alpha = 0.58f),
            start = Offset(center.x - halfSpan, y),
            end = Offset(center.x + halfSpan, y),
            strokeWidth = ringStroke * 0.9f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Seamless full-bleed gold 5-point crown + bold serif "ROLEX" emblem rendered directly on
 * the unbroken emerald canvas (Phone 2).
 */
@Composable
private fun RolexSeamlessHeroEmblem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(width = 82.dp, height = 70.dp)) {
            drawFivePointRolexCrown()
        }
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

private fun DrawScope.drawFivePointRolexCrown() {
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
    val baseAnchors = listOf(
        cx - baseRx * 0.84f,
        cx - baseRx * 0.44f,
        cx,
        cx + baseRx * 0.44f,
        cx + baseRx * 0.84f,
    )
    val tipHalfW = w * 0.014f
    val rootHalfW = w * 0.052f

    tips.forEachIndexed { index, tip ->
        val rootX = baseAnchors[index]
        val tinePath = Path().apply {
            moveTo(rootX - rootHalfW, baseY)
            lineTo(tip.x - tipHalfW, tip.y)
            lineTo(tip.x + tipHalfW, tip.y)
            lineTo(rootX + rootHalfW, baseY)
            close()
        }
        drawPath(path = tinePath, color = GoldRolex)
        drawCircle(
            color = GoldRolex,
            radius = w * 0.039f,
            center = Offset(tip.x, tip.y - w * 0.012f),
        )
    }

    drawOval(
        color = GoldRolex,
        topLeft = Offset(cx - baseRx * 1.12f, baseY - baseRy * 0.85f),
        size = Size(baseRx * 2.24f, baseRy * 1.95f),
    )
    drawOval(
        color = GoldRolexShadow,
        topLeft = Offset(cx - baseRx * 0.78f, baseY - baseRy * 0.22f),
        size = Size(baseRx * 1.56f, baseRy * 0.92f),
    )
    drawOval(
        color = EmeraldAcquired,
        topLeft = Offset(cx - baseRx * 0.62f, baseY - baseRy * 0.06f),
        size = Size(baseRx * 1.24f, baseRy * 0.62f),
    )
}

@Composable
private fun NinetyNineInvisibleCover(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.background(Crimson99pi),
        contentAlignment = Alignment.Center,
    ) {
        val sizeDp = maxWidth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridSteps = 6
            val stepX = size.width / gridSteps
            val stepY = size.height / gridSteps
            val gridColor = Color.White.copy(alpha = 0.14f)
            val stroke = (size.minDimension * 0.006f).coerceAtLeast(0.75f)
            for (i in 1 until gridSteps) {
                drawLine(gridColor, Offset(stepX * i, 0f), Offset(stepX * i, size.height), stroke)
                drawLine(gridColor, Offset(0f, stepY * i), Offset(size.width, stepY * i), stroke)
            }
        }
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

@Composable
private fun HardForkCover(modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.background(ChartreuseHardFork),
        contentAlignment = Alignment.BottomStart,
    ) {
        val sizeDp = maxWidth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.70f, size.height * 0.30f)
            val maxRadius = size.minDimension * 0.44f
            val rays = 12
            val rings = 4
            for (ring in 1..rings) {
                val radius = maxRadius * (ring.toFloat() / rings.toFloat())
                val dotRadius = (size.minDimension * 0.022f) * (1.25f - ring * 0.18f)
                for (ray in 0 until rays) {
                    val angle = (2.0 * PI * ray / rays) + (ring * 0.18)
                    val cx = center.x + (cos(angle) * radius).toFloat()
                    val cy = center.y + (sin(angle) * radius).toFloat()
                    val dotColor = if ((ray + ring) % 2 == 0) HardForkBlue else HardForkOrange
                    drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
                }
            }
            drawCircle(color = HardForkOrange, radius = size.minDimension * 0.04f, center = center)
        }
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

@Composable
private fun AcquiredCover(
    wordmark: String = "ACQUIRED",
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.background(EmeraldAcquired),
        contentAlignment = Alignment.Center,
    ) {
        val sizeDp = maxWidth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val baseY = size.height * 0.44f
            val crownW = size.width * 0.34f
            val crownH = size.height * 0.17f
            val path = Path().apply {
                moveTo(cx - crownW * 0.5f, baseY)
                lineTo(cx - crownW * 0.58f, baseY - crownH * 0.85f)
                lineTo(cx - crownW * 0.22f, baseY - crownH * 0.32f)
                lineTo(cx, baseY - crownH)
                lineTo(cx + crownW * 0.22f, baseY - crownH * 0.32f)
                lineTo(cx + crownW * 0.58f, baseY - crownH * 0.85f)
                lineTo(cx + crownW * 0.5f, baseY)
                close()
            }
            drawPath(path = path, color = GoldRolex)
            val barH = (size.minDimension * 0.022f).coerceAtLeast(1.5f)
            drawRoundRect(
                color = GoldRolex,
                topLeft = Offset(cx - crownW * 0.5f, baseY + barH * 1.1f),
                size = Size(crownW, barH),
                cornerRadius = CornerRadius(barH, barH),
            )
        }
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

@Composable
private fun BrinkStudioCover(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(VermilionBrink),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val heights = listOf(0.28f, 0.52f, 0.72f, 0.44f, 0.62f)
            val barWidth = size.width * 0.095f
            val gap = size.width * 0.055f
            val totalWidth = heights.size * barWidth + (heights.size - 1) * gap
            val startX = (size.width - totalWidth) / 2f
            rotate(degrees = -18f, pivot = center) {
                heights.forEachIndexed { index, fraction ->
                    val h = size.height * fraction
                    val x = startX + index * (barWidth + gap)
                    val y = (size.height - h) / 2f
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GenericEditorialCover(
    seedId: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val bg = artworkAccentColorFor(seedId, title)
    val label = title.trim().ifBlank { "PODCAST" }
    val monogram = label.split(Regex("\\s+"))
        .map { token -> token.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "P" }

    BoxWithConstraints(
        modifier = modifier.background(bg),
        contentAlignment = Alignment.BottomStart,
    ) {
        val sizeDp = maxWidth
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.46f,
                center = Offset(size.width * 0.85f, size.height * 0.18f),
            )
        }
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
