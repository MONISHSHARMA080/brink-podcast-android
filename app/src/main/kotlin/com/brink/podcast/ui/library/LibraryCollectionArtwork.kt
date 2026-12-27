package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme

@Composable
internal fun FannedArtworkStack(
    items: List<ArtworkStackItem>,
    fallbackIcon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    cardSize: Dp = 40.dp,
    cornerRadius: Dp = 10.dp,
    borderColor: Color? = null,
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val resolvedBorder = borderColor ?: if (isDark) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val cardShape = RoundedCornerShape(cornerRadius)
    val stageWidth = cardSize * 1.78f
    val stageHeight = cardSize * 1.14f

    Box(
        modifier = modifier
            .width(stageWidth)
            .height(stageHeight),
        contentAlignment = Alignment.Center,
    ) {
        when (items.size) {
            0 -> EmptyArtworkStackPlaceholder(
                icon = fallbackIcon,
                accentColor = accentColor,
                cardSize = cardSize,
                cornerRadius = cornerRadius,
            )

            1 -> SingleCollectionArtworkCard(
                item = items[0],
                cardSize = cardSize,
                cardShape = cardShape,
                accentColor = accentColor,
                borderColor = resolvedBorder,
                shiftPx = with(density) { (cardSize * 0.16f).toPx() },
            )

            2 -> TwoArtworkFan(
                front = items[0],
                back = items[1],
                cardSize = cardSize,
                cardShape = cardShape,
                borderColor = resolvedBorder,
                shiftPx = with(density) { (cardSize * 0.26f).toPx() },
            )

            else -> ThreeArtworkFan(
                front = items[0],
                left = items[1],
                right = items[2],
                cardSize = cardSize,
                cardShape = cardShape,
                borderColor = resolvedBorder,
                shiftPx = with(density) { (cardSize * 0.34f).toPx() },
                verticalLiftPx = with(density) { (cardSize * 0.05f).toPx() },
            )
        }
    }
}

@Composable
private fun EmptyArtworkStackPlaceholder(
    icon: ImageVector,
    accentColor: Color,
    cardSize: Dp,
    cornerRadius: Dp,
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(cardSize)
            .clip(shape)
            .background(accentColor.copy(alpha = if (isDark) 0.22f else 0.16f))
            .border(0.75.dp, accentColor.copy(alpha = if (isDark) 0.35f else 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(cardSize * 0.48f),
        )
    }
}

@Composable
private fun BoxScope.SingleCollectionArtworkCard(
    item: ArtworkStackItem,
    cardSize: Dp,
    cardShape: RoundedCornerShape,
    accentColor: Color,
    borderColor: Color,
    shiftPx: Float,
) {
    val isDark = LocalIsDarkTheme.current
    Box(
        modifier = Modifier
            .size(cardSize * 0.92f)
            .graphicsLayer {
                translationX = shiftPx
                translationY = -shiftPx * 0.2f
                rotationZ = 9f
            }
            .clip(cardShape)
            .background(accentColor.copy(alpha = if (isDark) 0.28f else 0.22f))
            .border(0.75.dp, borderColor.copy(alpha = 0.5f), cardShape),
    )
    ArtworkCardTile(
        item = item,
        size = cardSize,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationX = -shiftPx * 0.35f
            rotationZ = -2f
        },
    )
}

@Composable
private fun BoxScope.TwoArtworkFan(
    front: ArtworkStackItem,
    back: ArtworkStackItem,
    cardSize: Dp,
    cardShape: RoundedCornerShape,
    borderColor: Color,
    shiftPx: Float,
) {
    ArtworkCardTile(
        item = back,
        size = cardSize * 0.94f,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationX = shiftPx
            translationY = -shiftPx * 0.08f
            rotationZ = 10f
        },
    )
    ArtworkCardTile(
        item = front,
        size = cardSize,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationX = -shiftPx * 0.65f
            translationY = shiftPx * 0.08f
            rotationZ = -5f
        },
    )
}

@Composable
private fun BoxScope.ThreeArtworkFan(
    front: ArtworkStackItem,
    left: ArtworkStackItem,
    right: ArtworkStackItem,
    cardSize: Dp,
    cardShape: RoundedCornerShape,
    borderColor: Color,
    shiftPx: Float,
    verticalLiftPx: Float,
) {
    ArtworkCardTile(
        item = left,
        size = cardSize * 0.90f,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationX = -shiftPx
            translationY = verticalLiftPx
            rotationZ = -12f
        },
    )
    ArtworkCardTile(
        item = right,
        size = cardSize * 0.90f,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationX = shiftPx
            translationY = verticalLiftPx
            rotationZ = 12f
        },
    )
    ArtworkCardTile(
        item = front,
        size = cardSize,
        shape = cardShape,
        borderColor = borderColor,
        modifier = Modifier.graphicsLayer {
            translationY = -verticalLiftPx * 0.5f
        },
    )
}

@Composable
private fun ArtworkCardTile(
    item: ArtworkStackItem,
    size: Dp,
    shape: RoundedCornerShape,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.25.dp, borderColor, shape),
    ) {
        ArtworkImage(
            url = item.artworkUrl,
            seedId = item.seedId,
            podcastTitle = item.title,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
internal fun PlaylistHeroArtwork(
    items: List<ArtworkStackItem>,
    fallbackIcon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val glowBrush = remember(accentColor, isDark) {
        Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isDark) 0.34f else 0.22f),
                accentColor.copy(alpha = 0f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .background(glowBrush),
        )
        FannedArtworkStack(
            items = items,
            fallbackIcon = fallbackIcon,
            accentColor = accentColor,
            cardSize = 112.dp,
            cornerRadius = 22.dp,
        )
    }
}

@Composable
internal fun FolderArtworkFan(
    items: List<ArtworkStackItem>,
    fallbackIcon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val density = LocalDensity.current
    val borderColor = if (isDark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.94f)
    val cardShape = RoundedCornerShape(14.dp)
    val cardSize = 74.dp
    val shiftPx = with(density) { 28.dp.toPx() }
    val dropPx = with(density) { 7.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (items.isEmpty()) {
            EmptyArtworkStackPlaceholder(
                icon = fallbackIcon,
                accentColor = accentColor,
                cardSize = 62.dp,
                cornerRadius = 14.dp,
            )
            return
        }
        if (items.size >= 2) {
            ArtworkCardTile(
                item = items[1],
                size = cardSize * 0.90f,
                shape = cardShape,
                borderColor = borderColor,
                modifier = Modifier.graphicsLayer {
                    translationX = -shiftPx
                    translationY = dropPx
                    rotationZ = -11f
                },
            )
        }
        if (items.size >= 3) {
            ArtworkCardTile(
                item = items[2],
                size = cardSize * 0.90f,
                shape = cardShape,
                borderColor = borderColor,
                modifier = Modifier.graphicsLayer {
                    translationX = shiftPx
                    translationY = dropPx
                    rotationZ = 11f
                },
            )
        }
        items.firstOrNull()?.let { lead ->
            ArtworkCardTile(
                item = lead,
                size = cardSize,
                shape = cardShape,
                borderColor = borderColor,
            )
        }
    }
}
