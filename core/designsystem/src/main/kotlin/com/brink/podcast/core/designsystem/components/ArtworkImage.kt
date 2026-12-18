package com.brink.podcast.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.math.absoluteValue

private val ArtworkPalettes: List<List<Color>> = listOf(
    listOf(Color(0xFF4F28B8), Color(0xFF9C42F4), Color(0xFF231347)),
    listOf(Color(0xFF0E6BA8), Color(0xFF39A2DB), Color(0xFF0B2545)),
    listOf(Color(0xFFB8336A), Color(0xFFF06449), Color(0xFF3B132A)),
    listOf(Color(0xFF157A6E), Color(0xFF499F68), Color(0xFF0F2E2B)),
    listOf(Color(0xFFD16014), Color(0xFFE8AA14), Color(0xFF441F0A)),
    listOf(Color(0xFF355070), Color(0xFF6D597A), Color(0xFF1B263B)),
    listOf(Color(0xFF8C2F39), Color(0xFFB23A48), Color(0xFF2C1016)),
    listOf(Color(0xFF2A6F97), Color(0xFF61A5C2), Color(0xFF012A4A)),
)

/**
 * Returns a deterministic rich gradient [Brush] derived from [seedId] so podcast artwork
 * fallbacks and ambient Now Playing backdrops always have a cohesive color identity.
 */
fun artworkBrushFor(seedId: String): Brush {
    val index = (seedId.hashCode().absoluteValue) % ArtworkPalettes.size
    return Brush.linearGradient(colors = ArtworkPalettes[index])
}

/**
 * Renders podcast or episode artwork via Coil 3 [AsyncImage] with a deterministic rich gradient
 * fallback when the URL is blank, offline, or loading.
 */
@Composable
fun ArtworkImage(
    url: String,
    seedId: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Rounded.Podcasts,
    fallbackIconSize: Dp = 32.dp,
) {
    Box(
        modifier = modifier.background(artworkBrushFor(seedId)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.84f),
            modifier = Modifier.size(fallbackIconSize),
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
