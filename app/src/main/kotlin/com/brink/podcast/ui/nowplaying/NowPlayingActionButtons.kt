package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun NowPlayingBottomActionRow(
    isLightCanvas: Boolean,
    inkColor: Color,
    onFavorite: () -> Unit,
    onBookmark: () -> Unit,
    onOpenQueue: () -> Unit,
    isFavorite: Boolean = false,
    isBookmarked: Boolean = false,
) {
    val pillFill = if (isLightCanvas) Color.Black.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.13f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FavoriteActionButton(
            isFavorite = isFavorite,
            isLightCanvas = isLightCanvas,
            pillFill = pillFill,
            inkColor = inkColor,
            onClick = onFavorite,
        )

        BookmarkActionPill(
            isBookmarked = isBookmarked,
            isLightCanvas = isLightCanvas,
            pillFill = pillFill,
            inkColor = inkColor,
            onClick = onBookmark,
        )

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(pillFill)
                .clickable(role = Role.Button, onClick = onOpenQueue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Queue",
                tint = inkColor,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun FavoriteActionButton(
    isFavorite: Boolean,
    isLightCanvas: Boolean,
    pillFill: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    MonochromeGlassToggle(
        isActive = isFavorite,
        isLightCanvas = isLightCanvas,
        pillFill = pillFill,
        inkColor = inkColor,
        shape = CircleShape,
        pressedScale = 0.88f,
        containerPeakScale = 1.08f,
        animationLabelPrefix = "favorite",
        onClick = onClick,
        modifier = Modifier.size(42.dp),
        invertSurfaceWhenActive = false,
    ) { contentTint, iconScale ->
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
            label = "favoriteIconMorph",
            modifier = iconScale,
        ) { favored ->
            Icon(
                imageVector = if (favored) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (favored) "Remove favorite" else "Favorite episode",
                tint = contentTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun BookmarkActionPill(
    isBookmarked: Boolean,
    isLightCanvas: Boolean,
    pillFill: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    MonochromeGlassToggle(
        isActive = isBookmarked,
        isLightCanvas = isLightCanvas,
        pillFill = pillFill,
        inkColor = inkColor,
        shape = RoundedCornerShape(21.dp),
        pressedScale = 0.90f,
        containerPeakScale = 1.06f,
        animationLabelPrefix = "bookmark",
        onClick = onClick,
        modifier = Modifier.height(42.dp),
    ) { contentTint, iconScale ->
        Row(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 440f),
                )
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier
                    .size(18.dp)
                    .then(iconScale),
            )
            Spacer(modifier = Modifier.width(6.dp))
            AnimatedContent(
                targetState = isBookmarked,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                label = "bookmarkLabelMorph",
            ) { saved ->
                Text(
                    text = if (saved) "Saved" else "Bookmark",
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = contentTint,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MonochromeGlassToggle(
    isActive: Boolean,
    isLightCanvas: Boolean,
    pillFill: Color,
    inkColor: Color,
    shape: Shape,
    pressedScale: Float,
    containerPeakScale: Float,
    animationLabelPrefix: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    invertSurfaceWhenActive: Boolean = true,
    content: @Composable (contentTint: Color, iconScaleModifier: Modifier) -> Unit,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val shaderActive = LiquidGlassTokens.isShaderActive(glassiness)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val iconScale = remember { Animatable(1f) }
    val containerScale = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapApplied by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        runMonochromePopAnimation(
            applied = lastTapApplied,
            iconScale = iconScale,
            containerScale = containerScale,
            containerPeakScale = containerPeakScale,
        )
    }

    val surfaceActive = isActive && invertSurfaceWhenActive
    val containerColor by animateColorAsState(
        targetValue = if (surfaceActive) monochromeActiveFill(isLightCanvas, glassiness) else pillFill,
        animationSpec = tween(durationMillis = 200),
        label = "${animationLabelPrefix}PillFill",
    )
    val rimTopColor by animateColorAsState(
        targetValue = monochromeRimTopColor(surfaceActive, isLightCanvas, shaderActive, glassiness),
        animationSpec = tween(durationMillis = 200),
        label = "${animationLabelPrefix}RimTopColor",
    )
    val rimBottomColor by animateColorAsState(
        targetValue = monochromeRimBottomColor(surfaceActive, isLightCanvas, shaderActive, glassiness),
        animationSpec = tween(durationMillis = 200),
        label = "${animationLabelPrefix}RimBottomColor",
    )
    val rimBrush = remember(rimTopColor, rimBottomColor) {
        Brush.verticalGradient(colors = listOf(rimTopColor, rimBottomColor))
    }
    val glossBrush = remember(surfaceActive, isLightCanvas, glassiness, shaderActive) {
        monochromeGlassGlossBrush(surfaceActive, isLightCanvas, glassiness, shaderActive)
    }
    val contentTint by animateColorAsState(
        targetValue = if (surfaceActive) monochromeActiveContentColor(isLightCanvas) else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "${animationLabelPrefix}ContentTint",
    )
    val iconScaleModifier = Modifier.graphicsLayer {
        val s = iconScale.value
        scaleX = s
        scaleY = s
    }

    Box(
        modifier = modifier
            .brinkPressScale(pressedScale = pressedScale, interactionSource = interactionSource)
            .graphicsLayer {
                val s = containerScale.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(containerColor)
            .then(if (glossBrush != null) Modifier.background(glossBrush) else Modifier)
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastTapApplied = !isActive
                    tapCount += 1
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(contentTint, iconScaleModifier)
    }
}

private suspend fun runMonochromePopAnimation(
    applied: Boolean,
    iconScale: Animatable<Float, *>,
    containerScale: Animatable<Float, *>,
    containerPeakScale: Float,
) = coroutineScope {
    if (applied) {
        launch {
            containerScale.animateTo(
                targetValue = containerPeakScale,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 560f),
            )
            containerScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
            )
        }
        launch {
            iconScale.animateTo(
                targetValue = 1.32f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 560f),
            )
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 400f),
            )
        }
    } else {
        launch {
            containerScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            )
        }
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            )
        }
    }
}

private fun monochromeActiveFill(
    isLightCanvas: Boolean,
    glassiness: Float,
): Color = if (isLightCanvas) {
    BrinkLightCanvasInk.copy(alpha = 0.88f - 0.12f * glassiness)
} else {
    Color.White.copy(alpha = 0.92f - 0.14f * glassiness)
}

private fun monochromeActiveContentColor(isLightCanvas: Boolean): Color =
    if (isLightCanvas) Color.White else BrinkLightCanvasInk

private fun monochromeRimTopColor(
    isActive: Boolean,
    isLightCanvas: Boolean,
    shaderActive: Boolean,
    glassiness: Float,
): Color = when {
    isActive && isLightCanvas -> Color.White.copy(alpha = 0.28f + 0.16f * glassiness)
    isActive -> Color.White.copy(alpha = 0.72f * (0.45f + 0.55f * glassiness))
    shaderActive -> Color.White.copy(alpha = (if (isLightCanvas) 0.36f else 0.22f) * glassiness)
    else -> Color.Transparent
}

private fun monochromeRimBottomColor(
    isActive: Boolean,
    isLightCanvas: Boolean,
    shaderActive: Boolean,
    glassiness: Float,
): Color = when {
    isActive && isLightCanvas -> Color.Black.copy(alpha = 0.36f)
    isActive -> Color.Black.copy(alpha = 0.16f)
    shaderActive -> Color.White.copy(alpha = (if (isLightCanvas) 0.10f else 0.06f) * glassiness)
    else -> Color.Transparent
}

private fun monochromeGlassGlossBrush(
    isActive: Boolean,
    isLightCanvas: Boolean,
    glassiness: Float,
    shaderActive: Boolean,
): Brush? {
    if (!shaderActive) return null
    val topAlpha = if (isActive) {
        (if (isLightCanvas) 0.18f else 0.36f) * glassiness
    } else {
        0.12f * glassiness
    }
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = topAlpha),
            0.55f to Color.Transparent,
            1.0f to Color.Transparent,
        ),
    )
}
