package com.brink.podcast.ui.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.brinkPressScale
import com.brink.podcast.ui.designsystem.theme.BrinkHeart
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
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
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val shaderActive = LiquidGlassTokens.isShaderActive(glassiness)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val heartScale = remember { Animatable(1f) }
    val fillPulseProgress = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapApplied by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        runFavoriteTapAnimation(
            applied = lastTapApplied,
            heartScale = heartScale,
            fillPulseProgress = fillPulseProgress,
        )
    }

    val activeFillTarget = lerp(Color.White, BrinkHeart, 0.14f)
        .copy(alpha = 0.94f - 0.18f * glassiness)
    val containerColor by animateColorAsState(
        targetValue = if (isFavorite) activeFillTarget else pillFill,
        animationSpec = tween(durationMillis = 200),
        label = "favoritePillFill",
    )
    val rimTopColor by animateColorAsState(
        targetValue = favoriteRimTopColor(isFavorite, isLightCanvas, shaderActive, glassiness),
        animationSpec = tween(durationMillis = 200),
        label = "favoriteRimTopColor",
    )
    val rimBottomColor by animateColorAsState(
        targetValue = favoriteRimBottomColor(isFavorite, isLightCanvas, shaderActive, glassiness),
        animationSpec = tween(durationMillis = 200),
        label = "favoriteRimBottomColor",
    )
    val rimBrush = remember(rimTopColor, rimBottomColor) {
        Brush.verticalGradient(colors = listOf(rimTopColor, rimBottomColor))
    }
    val glossBrush = remember(isFavorite, glassiness, shaderActive) {
        favoriteGlossBrush(isFavorite, glassiness, shaderActive)
    }
    val iconTint by animateColorAsState(
        targetValue = if (isFavorite) BrinkHeart else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "favoriteIconTint",
    )

    Box(
        modifier = Modifier
            .size(42.dp)
            .brinkPressScale(pressedScale = 0.88f, interactionSource = interactionSource)
            .clip(CircleShape)
            .background(containerColor)
            .then(if (glossBrush != null) Modifier.background(glossBrush) else Modifier)
            .drawWithContent {
                val p = fillPulseProgress.value
                if (p < 0.99f) {
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val ringRadius = size.minDimension * (0.16f + 0.30f * p)
                    drawCircle(
                        color = BrinkHeart.copy(alpha = (1f - p) * 0.55f),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = (1.8.dp.toPx() * (1f - p)).coerceAtLeast(0.5f)),
                    )
                }
                drawContent()
            }
            .border(width = 0.75.dp, brush = rimBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastTapApplied = !isFavorite
                    tapCount += 1
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isFavorite,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
            label = "favoriteIconMorph",
            modifier = Modifier.graphicsLayer {
                val s = heartScale.value
                scaleX = s
                scaleY = s
            },
        ) { favored ->
            Icon(
                imageVector = if (favored) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (favored) "Remove favorite" else "Favorite episode",
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private suspend fun runFavoriteTapAnimation(
    applied: Boolean,
    heartScale: Animatable<Float, *>,
    fillPulseProgress: Animatable<Float, *>,
) = kotlinx.coroutines.coroutineScope {
    if (applied) {
        launch {
            fillPulseProgress.snapTo(0f)
            fillPulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            )
        }
        heartScale.snapTo(0.74f)
        heartScale.animateTo(
            targetValue = 1.24f,
            animationSpec = spring(dampingRatio = 0.44f, stiffness = 560f),
        )
        heartScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f),
        )
    } else {
        fillPulseProgress.snapTo(1f)
        heartScale.snapTo(0.86f)
        heartScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        )
    }
}

private fun favoriteRimTopColor(
    isFavorite: Boolean,
    isLightCanvas: Boolean,
    shaderActive: Boolean,
    glassiness: Float,
): Color = when {
    isFavorite -> Color.White.copy(alpha = 0.72f * (0.35f + 0.65f * glassiness))
    shaderActive -> Color.White.copy(alpha = (if (isLightCanvas) 0.42f else 0.20f) * glassiness)
    else -> Color.Transparent
}

private fun favoriteRimBottomColor(
    isFavorite: Boolean,
    isLightCanvas: Boolean,
    shaderActive: Boolean,
    glassiness: Float,
): Color = when {
    isFavorite -> BrinkHeart.copy(alpha = 0.46f)
    shaderActive -> Color.White.copy(alpha = (if (isLightCanvas) 0.12f else 0.06f) * glassiness)
    else -> Color.Transparent
}

private fun favoriteGlossBrush(
    isFavorite: Boolean,
    glassiness: Float,
    shaderActive: Boolean,
): Brush? {
    if (!shaderActive) return null
    val topAlpha = (if (isFavorite) 0.44f else 0.16f) * glassiness
    val bottomColor = if (isFavorite) BrinkHeart.copy(alpha = 0.12f * glassiness) else Color.Transparent
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to Color.White.copy(alpha = topAlpha),
            0.55f to Color.Transparent,
            1.0f to bottomColor,
        ),
    )
}

@Composable
private fun BookmarkActionPill(
    isBookmarked: Boolean,
    pillFill: Color,
    inkColor: Color,
    onClick: () -> Unit,
) {
    val accentBrink = LocalBrinkColors.current.accentBrink
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val iconScale = remember { Animatable(1f) }
    val iconRotation = remember { Animatable(0f) }
    val iconOffsetY = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(1f) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapSaved by remember { mutableStateOf(false) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        if (lastTapSaved) {
            launch {
                burstProgress.snapTo(0f)
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                )
            }
            launch {
                iconRotation.snapTo(-14f)
                iconRotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 480f),
                )
            }
            launch {
                iconOffsetY.snapTo(-6f)
                iconOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.44f, stiffness = 500f),
                )
            }
            iconScale.snapTo(0.72f)
            iconScale.animateTo(
                targetValue = 1.36f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 540f),
            )
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 420f),
            )
        } else {
            burstProgress.snapTo(1f)
            iconRotation.snapTo(0f)
            iconOffsetY.snapTo(0f)
            iconScale.snapTo(0.84f)
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
            )
        }
    }

    val containerColor by animateColorAsState(
        targetValue = if (isBookmarked) Color.White.copy(alpha = 0.94f) else pillFill,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkPillFill",
    )
    val rimColor by animateColorAsState(
        targetValue = if (isBookmarked) accentBrink.copy(alpha = 0.36f) else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkRimColor",
    )
    val iconTint by animateColorAsState(
        targetValue = if (isBookmarked) accentBrink else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkIconTint",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isBookmarked) BrinkLightCanvasInk else inkColor,
        animationSpec = tween(durationMillis = 200),
        label = "bookmarkLabelColor",
    )

    Row(
        modifier = Modifier
            .height(42.dp)
            .drawBehind {
                val p = burstProgress.value
                if (p < 0.99f) {
                    val spread = 12.dp.toPx() * p
                    val corner = (size.height * 0.5f) + spread
                    drawRoundRect(
                        color = accentBrink.copy(alpha = (1f - p) * 0.55f),
                        topLeft = Offset(-spread, -spread),
                        size = Size(size.width + spread * 2f, size.height + spread * 2f),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = (2.6.dp.toPx() * (1f - p)).coerceAtLeast(0.6f)),
                    )
                }
            }
            .brinkPressScale(pressedScale = 0.90f, interactionSource = interactionSource)
            .clip(RoundedCornerShape(21.dp))
            .background(containerColor)
            .border(width = 1.dp, color = rimColor, shape = RoundedCornerShape(21.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    lastTapSaved = !isBookmarked
                    tapCount += 1
                    onClick()
                },
            )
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
            tint = iconTint,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer {
                    val s = iconScale.value
                    scaleX = s
                    scaleY = s
                    rotationZ = iconRotation.value
                    translationY = iconOffsetY.value.dp.toPx()
                },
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
                color = labelColor,
                maxLines = 1,
            )
        }
    }
}
