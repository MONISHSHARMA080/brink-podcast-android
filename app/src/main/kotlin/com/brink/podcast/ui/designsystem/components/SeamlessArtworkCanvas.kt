package com.brink.podcast.ui.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val SeamlessArtworkTopOffset: Dp = 52.dp

@Composable
fun SeamlessArtworkBackdropCanvas(
    palette: ArtworkCanvasPalette,
    artworkTop: Dp,
    artworkSize: Dp,
    modifier: Modifier = Modifier,
    fadeBottomToDeep: Boolean = true,
) {
    val isLightBottom = palette.isLightBottomEdge
    val topStops = if (palette.topEdgeStops.size >= 2) {
        palette.topEdgeStops
    } else {
        listOf(palette.heroTopEdgeColor, palette.heroTopEdgeColor)
    }
    val bottomStops = if (palette.bottomEdgeStops.size >= 2) {
        palette.bottomEdgeStops
    } else {
        listOf(palette.heroBottomEdgeColor, palette.heroBottomEdgeColor)
    }
    val bottomUnified = palette.heroBottomEdgeColor
    val bottomDeep = if (fadeBottomToDeep) {
        lerp(bottomUnified, Color.Black, if (isLightBottom) 0.02f else 0.055f)
    } else {
        bottomUnified
    }
    val hasVaryingBottomStops = bottomStops.any { it != bottomUnified }

    Spacer(
        modifier = modifier
            .graphicsLayer()
            .drawWithCache {
                val width = size.width
                val height = size.height
                val artTopPx = artworkTop.toPx().coerceIn(0f, height)
                val artSizePx = artworkSize.toPx().coerceAtLeast(1f)
                val artBottomPx = (artTopPx + artSizePx).coerceIn(0f, height)
                val blendStartY = (artTopPx + artSizePx * 0.22f).coerceIn(0f, height)
                val blendEndY = (artTopPx + artSizePx * 0.78f).coerceIn(
                    blendStartY + 1f,
                    height.coerceAtLeast(blendStartY + 1f),
                )
                val transitionDepthPx = 88.dp.toPx()
                val edgeBlendEndY = (artBottomPx + transitionDepthPx).coerceAtMost(height)
                val layerPaint = Paint()

                val lowerBaseBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to bottomUnified,
                        0.55f to bottomUnified,
                        1.0f to bottomDeep,
                    ),
                    startY = blendStartY,
                    endY = height.coerceAtLeast(blendStartY + 1f),
                )

                val upperBrush = Brush.horizontalGradient(
                    colors = topStops,
                    startX = 0f,
                    endX = width,
                )

                val upperLayerBounds = Rect(0f, 0f, width, blendEndY)
                val upperFadeStartFrac = (blendStartY / blendEndY.coerceAtLeast(1f)).coerceIn(0f, 0.98f)
                val upperFadeMidFrac = (upperFadeStartFrac + (1f - upperFadeStartFrac) * 0.5f).coerceIn(0f, 0.99f)
                val upperVerticalMask = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black,
                        upperFadeStartFrac to Color.Black,
                        upperFadeMidFrac to Color.Black.copy(alpha = 0.5f),
                        1.0f to Color.Transparent,
                    ),
                    startY = 0f,
                    endY = blendEndY,
                )

                val edgeBlendHeight = (edgeBlendEndY - blendEndY).coerceAtLeast(0f)
                val bottomLayerBounds = Rect(0f, blendEndY, width, edgeBlendEndY)
                val lowerEdgeHorizontalBrush = if (hasVaryingBottomStops) {
                    Brush.horizontalGradient(
                        colors = bottomStops,
                        startX = 0f,
                        endX = width,
                    )
                } else {
                    null
                }
                val lowerEdgeMask = if (hasVaryingBottomStops && edgeBlendHeight > 1f) {
                    val fadeStartFrac = ((artBottomPx - blendEndY) / edgeBlendHeight).coerceIn(0f, 0.98f)
                    val fadeMidFrac = (fadeStartFrac + (1f - fadeStartFrac) * 0.42f).coerceIn(0f, 0.99f)
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black,
                            fadeStartFrac to Color.Black,
                            fadeMidFrac to Color.Black.copy(alpha = 0.46f),
                            1.0f to Color.Transparent,
                        ),
                        startY = blendEndY,
                        endY = edgeBlendEndY,
                    )
                } else {
                    null
                }

                onDrawBehind {
                    drawRect(
                        brush = lowerBaseBrush,
                        topLeft = Offset.Zero,
                        size = Size(width, height),
                    )

                    if (lowerEdgeHorizontalBrush != null && lowerEdgeMask != null && edgeBlendHeight > 1f) {
                        drawIntoCanvas { canvas ->
                            canvas.saveLayer(bottomLayerBounds, layerPaint)
                            drawRect(
                                brush = lowerEdgeHorizontalBrush,
                                topLeft = Offset(0f, blendEndY),
                                size = Size(width, edgeBlendHeight),
                            )
                            drawRect(
                                brush = lowerEdgeMask,
                                topLeft = Offset(0f, blendEndY),
                                size = Size(width, edgeBlendHeight),
                                blendMode = BlendMode.DstIn,
                            )
                            canvas.restore()
                        }
                    }

                    if (blendEndY > 1f) {
                        drawIntoCanvas { canvas ->
                            canvas.saveLayer(upperLayerBounds, layerPaint)
                            drawRect(
                                brush = upperBrush,
                                topLeft = Offset.Zero,
                                size = Size(width, blendEndY),
                            )
                            drawRect(
                                brush = upperVerticalMask,
                                topLeft = Offset.Zero,
                                size = Size(width, blendEndY),
                                blendMode = BlendMode.DstIn,
                            )
                            canvas.restore()
                        }
                    }
                }
            },
    )
}

private fun featherSmoothstep(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return clamped * clamped * (3f - 2f * clamped)
}

fun Modifier.seamlessArtworkVerticalFeather(
    enabled: Boolean,
    expandedWidth: Dp? = null,
    collapsedWidth: Dp = 40.dp,
): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithCache {
            val featherStrength = if (expandedWidth == null) {
                1f
            } else {
                val collapsedPx = collapsedWidth.toPx().coerceAtLeast(1f)
                val expandedPx = expandedWidth.toPx().coerceAtLeast(collapsedPx + 1f)
                val widthFraction = ((size.width - collapsedPx) / (expandedPx - collapsedPx))
                    .coerceIn(0f, 1f)
                featherSmoothstep((widthFraction - 0.55f) / 0.41f)
            }
            val maskBrush = if (featherStrength > 0.005f) {
                val edgeAlpha = (1f - featherStrength).coerceIn(0f, 1f)
                val topMidAlpha = (1f - 0.48f * featherStrength).coerceIn(0f, 1f)
                val botUpperAlpha = (1f - 0.28f * featherStrength).coerceIn(0f, 1f)
                val botLowerAlpha = (1f - 0.70f * featherStrength).coerceIn(0f, 1f)
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.000f to Color.Black.copy(alpha = edgeAlpha),
                        0.016f to Color.Black.copy(alpha = topMidAlpha),
                        0.036f to Color.Black,
                        0.964f to Color.Black,
                        0.978f to Color.Black.copy(alpha = botUpperAlpha),
                        0.991f to Color.Black.copy(alpha = botLowerAlpha),
                        1.000f to Color.Black.copy(alpha = edgeAlpha),
                    ),
                    startY = 0f,
                    endY = size.height,
                )
            } else {
                null
            }
            onDrawWithContent {
                drawContent()
                if (maskBrush != null) {
                    drawRect(
                        brush = maskBrush,
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
}

@Composable
fun SeamlessArtworkHero(
    palette: ArtworkCanvasPalette,
    artworkUrl: String,
    seedId: String,
    podcastTitle: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    artworkModifier: Modifier = Modifier,
) {
    val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val artworkTop = topSafePadding + SeamlessArtworkTopOffset
    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidth = with(density) { windowSize.width.toDp() }
    val windowHeight = with(density) { windowSize.height.toDp() }
    val maxArtworkHeight = (windowHeight - artworkTop - 220.dp).coerceAtLeast(180.dp)
    val artworkSize = minOf(windowWidth, maxArtworkHeight)
    val isFullBleedWidth = (windowWidth - artworkSize) < 1.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(artworkTop + artworkSize + 16.dp),
    ) {
        SeamlessArtworkBackdropCanvas(
            palette = palette,
            artworkTop = artworkTop,
            artworkSize = artworkSize,
            fadeBottomToDeep = false,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .padding(top = artworkTop)
                .size(artworkSize)
                .align(Alignment.TopCenter)
                .then(artworkModifier),
            contentAlignment = Alignment.Center,
        ) {
            val artworkShapeModifier = if (isFullBleedWidth) {
                Modifier.seamlessArtworkVerticalFeather(enabled = true)
            } else {
                Modifier.clip(RoundedCornerShape(20.dp))
            }
            ArtworkImage(
                url = artworkUrl,
                seedId = seedId,
                podcastTitle = podcastTitle,
                contentDescription = contentDescription,
                modifier = Modifier
                    .fillMaxSize()
                    .then(artworkShapeModifier),
            )
        }
    }
}
