package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop

val LiquidSheetEnter: EnterTransition = slideInVertically(
    animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
    initialOffsetY = { it },
) + fadeIn(animationSpec = tween(durationMillis = 180))

val LiquidSheetExit: ExitTransition = slideOutVertically(
    animationSpec = spring(dampingRatio = 0.92f, stiffness = 440f),
    targetOffsetY = { it },
) + fadeOut(animationSpec = tween(durationMillis = 150))

@Immutable
data class LiquidSheetBackdropMotion(
    val scale: Float,
    val scrimAlpha: Float,
    val cornerRadius: Dp,
    val blurRadius: Dp,
)

@Composable
fun rememberLiquidSheetBackdropMotion(
    visible: Boolean,
    glassiness: Float,
    isDark: Boolean = LocalIsDarkTheme.current,
    targetScale: Float = 0.95f,
    darkScrimAlpha: Float = 0.28f,
    lightScrimAlpha: Float = 0.16f,
    maxBlurRadius: Dp = 18.dp,
): LiquidSheetBackdropMotion {
    val scale by animateFloatAsState(
        targetValue = if (visible) targetScale else 1f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
        label = "liquidSheetBackdropScale",
    )
    val scrimTarget = when {
        !visible -> 0f
        isDark -> darkScrimAlpha
        else -> lightScrimAlpha
    }
    val scrimAlpha by animateFloatAsState(
        targetValue = scrimTarget,
        animationSpec = tween(durationMillis = 220),
        label = "liquidSheetBackdropScrim",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (visible) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f),
        label = "liquidSheetBackdropCorner",
    )
    val blurRadius by animateDpAsState(
        targetValue = if (visible && LiquidGlassTokens.isShaderActive(glassiness)) maxBlurRadius else 0.dp,
        animationSpec = tween(durationMillis = 240),
        label = "liquidSheetBackdropBlur",
    )
    return LiquidSheetBackdropMotion(
        scale = scale,
        scrimAlpha = scrimAlpha,
        cornerRadius = cornerRadius,
        blurRadius = blurRadius,
    )
}

fun liquidSheetBackdropBrush(
    topColor: Color,
    bottomColor: Color,
    isLightBottom: Boolean,
): Brush {
    val bottomDeep = lerp(bottomColor, Color.Black, if (isLightBottom) 0.02f else 0.055f)
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0.0f to topColor,
            0.55f to bottomColor,
            1.0f to bottomDeep,
        ),
    )
}

fun Modifier.liquidSheetBackdropStage(
    active: Boolean,
    backdropBrush: Brush,
    backdrop: LayerBackdrop,
    captureLayer: Boolean = true,
): Modifier {
    val withStageBg = if (active) background(backdropBrush) else this
    return if (captureLayer) withStageBg.layerBackdrop(backdrop) else withStageBg
}

@Composable
fun LiquidSheetScrim(
    alpha: Float,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
) {
    val scrimInteractionSource = remember { MutableInteractionSource() }
    val dismissModifier = if (dismissible) {
        Modifier.clickable(
            interactionSource = scrimInteractionSource,
            indication = null,
            onClick = onDismiss,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { this.alpha = alpha }
            .background(Color.Black)
            .then(dismissModifier),
    )
}

@Composable
fun LiquidGlassModalSheet(
    backdrop: Backdrop,
    tintColor: Color,
    isLightArtwork: Boolean,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    topPadding: Dp = 18.dp,
    contentHorizontalPadding: Dp = 16.dp,
    headerTrailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 100.dp.toPx() }
    val maxDragOffsetPx = with(density) { 280.dp.toPx() }
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val swallowInteractionSource = remember { MutableInteractionSource() }

    val sheetTint = remember(
        tintColor,
        isLightArtwork,
        glassiness,
        isDark,
        colors.bgSheet,
        colors.surfaceElevated,
    ) {
        computeModalSheetTint(
            tintColor = tintColor,
            isLightArtwork = isLightArtwork,
            glassiness = glassiness,
            isDark = isDark,
            bgSheet = colors.bgSheet,
            surfaceElevated = colors.surfaceElevated,
        )
    }
    val topSheenBrush = remember(isDark, glassiness) {
        computeModalSheenBrush(isDark = isDark, strength = glassiness)
    }
    val rimBrush = remember(isDark, glassiness) {
        computeModalRimBrush(isDark = isDark, strength = glassiness)
    }
    val handleColor = colors.textPrimary.copy(alpha = if (isDark) 0.34f else 0.22f)
    val blurRadius = if (LiquidGlassTokens.isShaderActive(glassiness)) (16f * glassiness).dp else 0.dp

    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    val dragOffsetState = animateFloatAsState(
        targetValue = (dragAccumulated * 0.72f).coerceIn(0f, maxDragOffsetPx),
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f),
        label = "liquidModalSheetDragOffset",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = topPadding)
            .graphicsLayer { translationY = dragOffsetState.value },
    ) {
        LiquidGlassSurface(
            backdrop = backdrop,
            shape = sheetShape,
            tintOverride = sheetTint,
            contentColor = colors.textPrimary,
            includeShadow = false,
            blurRadiusOverride = blurRadius,
            modifier = Modifier
                .fillMaxSize()
                .border(width = 0.75.dp, brush = rimBrush, shape = sheetShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(sheetShape)
                    .background(topSheenBrush)
                    .clickable(
                        interactionSource = swallowInteractionSource,
                        indication = null,
                        onClick = {},
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(dismissThresholdPx) {
                            detectVerticalDragGestures(
                                onDragStart = { dragAccumulated = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragAccumulated = (dragAccumulated + dragAmount).coerceAtLeast(0f)
                                },
                                onDragEnd = {
                                    val shouldDismiss = dragAccumulated > dismissThresholdPx
                                    dragAccumulated = 0f
                                    if (shouldDismiss) {
                                        latestOnDismiss()
                                    }
                                },
                                onDragCancel = { dragAccumulated = 0f },
                            )
                        }
                        .padding(horizontal = 16.dp)
                        .padding(top = 10.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(handleColor),
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 76.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp,
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = tabularTextStyle(
                                        TextStyle(
                                            fontSize = 12.5.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    ),
                                    color = colors.textPrimary.copy(alpha = 0.66f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                            headerTrailing()
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = contentHorizontalPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content,
                )
            }
        }
    }
}

@Composable
fun LiquidSheetCloseButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val (fill, border) = rememberModalControlColors()
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(fill)
            .border(width = 0.5.dp, color = border, shape = CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription,
            tint = colors.textPrimary.copy(alpha = 0.88f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun LiquidSheetDonePill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Done",
) {
    val colors = LocalBrinkColors.current
    val (fill, border) = rememberModalControlColors()
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(fill)
            .border(width = 0.5.dp, color = border, shape = CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun rememberModalControlColors(): Pair<Color, Color> {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    return remember(glassiness, isDark, colors.surfacePill) {
        when {
            !LiquidGlassTokens.isShaderActive(glassiness) -> colors.surfacePill to Color.Transparent
            isDark -> Color.White.copy(alpha = 0.14f) to Color.White.copy(alpha = 0.22f)
            else -> Color.Black.copy(alpha = 0.07f) to Color.Black.copy(alpha = 0.10f)
        }
    }
}

private fun computeModalSheetTint(
    tintColor: Color,
    isLightArtwork: Boolean,
    glassiness: Float,
    isDark: Boolean,
    bgSheet: Color,
    surfaceElevated: Color,
): Color {
    if (!LiquidGlassTokens.isShaderActive(glassiness)) return bgSheet
    val supportsBackdropShader = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val tintFraction = computeModalTintFraction(isDark = isDark, isLightArtwork = isLightArtwork)
    val baseGlass = lerp(start = surfaceElevated, stop = tintColor, fraction = tintFraction)
    val startAlpha = if (isDark) 0.94f else 0.96f
    val glassAlpha = computeModalGlassAlpha(
        isDark = isDark,
        supportsBackdropShader = supportsBackdropShader,
        isLightArtwork = isLightArtwork,
    )
    return baseGlass.copy(alpha = startAlpha + (glassAlpha - startAlpha) * glassiness)
}

private fun computeModalTintFraction(
    isDark: Boolean,
    isLightArtwork: Boolean,
): Float = when {
    isDark && isLightArtwork -> 0.14f
    isDark -> 0.22f
    isLightArtwork -> 0.18f
    else -> 0.10f
}

private fun computeModalGlassAlpha(
    isDark: Boolean,
    supportsBackdropShader: Boolean,
    isLightArtwork: Boolean,
): Float = if (isDark) {
    when {
        supportsBackdropShader && isLightArtwork -> 0.62f
        supportsBackdropShader -> 0.48f
        isLightArtwork -> 0.86f
        else -> 0.82f
    }
} else {
    if (supportsBackdropShader) 0.68f else 0.88f
}

private fun computeModalSheenBrush(
    isDark: Boolean,
    strength: Float,
): Brush = if (isDark) {
    Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.10f * strength),
        0.22f to Color.White.copy(alpha = 0.02f * strength),
        0.45f to Color.Transparent,
    )
} else {
    Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.36f * strength),
        0.24f to Color.White.copy(alpha = 0.08f * strength),
        0.48f to Color.Transparent,
    )
}

private fun computeModalRimBrush(
    isDark: Boolean,
    strength: Float,
): Brush = if (isDark) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.30f * strength),
            Color.White.copy(alpha = 0.08f * strength),
            Color.Transparent,
        ),
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.78f * strength),
            Color.Black.copy(alpha = 0.08f * strength),
            Color.Transparent,
        ),
    )
}
