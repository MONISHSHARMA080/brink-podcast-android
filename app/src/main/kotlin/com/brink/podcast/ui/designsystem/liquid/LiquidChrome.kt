package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.roundToInt

internal val MiniPlayerShape = RoundedCornerShape(29.dp)
private val NoShadow = Shadow(
    radius = 0.dp,
    offset = DpOffset.Zero,
    color = Color.Transparent,
    alpha = 0f,
)

@Composable
fun LiquidGlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = MiniPlayerShape,
    glassinessOverride: Float? = null,
    tintOverride: Color? = null,
    isDarkOverride: Boolean? = null,
    contentColor: Color = LocalBrinkColors.current.textPrimary,
    bypassBackdrop: Boolean = false,
    includeShadow: Boolean = true,
    blurRadiusOverride: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = isDarkOverride ?: LocalIsDarkTheme.current
    val effectiveGlassiness = (glassinessOverride ?: LocalLiquidGlassLevel.current).coerceIn(0f, 1f)
    val tokens = remember(effectiveGlassiness, isDark) {
        LiquidGlassTokens.from(glassiness = effectiveGlassiness, isDark = isDark)
    }
    val fillColor = tintOverride ?: tokens.bodyFill
    val fallbackFillColor = tintOverride ?: tokens.fallbackBodyFill
    val effectiveBlurRadius = blurRadiusOverride ?: tokens.blurRadius

    val hoistedHighlight = remember(tokens.highlightWidth, tokens.highlightAlpha) {
        Highlight(
            width = tokens.highlightWidth,
            blurRadius = 0.16.dp,
            alpha = tokens.highlightAlpha,
            style = HighlightStyle.Default(
                angle = 45f,
                falloff = 2.2f,
            ),
        )
    }
    val hoistedShadow = remember(tokens.glassiness, isDark, includeShadow) {
        if (includeShadow) {
            Shadow(
                radius = (16f * tokens.glassiness).dp,
                offset = DpOffset(0.dp, 5.dp),
                color = Color.Black.copy(alpha = if (isDark) 0.22f else 0.10f),
                alpha = tokens.glassiness,
            )
        } else {
            NoShadow
        }
    }
    val hoistedInnerShadow = remember(tokens.innerShadowRadius, tokens.innerShadowColor, tokens.innerShadowAlpha) {
        InnerShadow(
            radius = tokens.innerShadowRadius,
            offset = DpOffset(0.dp, 1.dp),
            color = tokens.innerShadowColor,
            alpha = tokens.innerShadowAlpha,
        )
    }

    val hoistedFallbackRim = remember(isDark, tokens.glassiness) {
        LiquidGlassTokens.fallbackRimBrush(glassiness = tokens.glassiness, isDark = isDark)
    }

    val glassModifier = if (
        !bypassBackdrop &&
        tokens.useBackdropShader &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        modifier.buildBackdropShaderModifier(
            backdrop = backdrop,
            shape = shape,
            tokens = tokens,
            blurRadius = effectiveBlurRadius,
            fillColor = fillColor,
            highlight = hoistedHighlight,
            shadow = hoistedShadow,
            innerShadow = hoistedInnerShadow,
        )
    } else {
        modifier.buildFallbackGlassModifier(
            shape = shape,
            tokens = tokens,
            fallbackFillColor = fallbackFillColor,
            fallbackRim = hoistedFallbackRim,
            isDark = isDark,
            includeShadow = !bypassBackdrop && includeShadow,
        )
    }

    Box(modifier = glassModifier) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

private fun Modifier.buildBackdropShaderModifier(
    backdrop: Backdrop,
    shape: Shape,
    tokens: LiquidGlassTokens,
    blurRadius: Dp,
    fillColor: Color,
    highlight: Highlight,
    shadow: Shadow,
    innerShadow: InnerShadow,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        if (tokens.vibrancyEnabled) {
            vibrancy()
        }
        if (blurRadius > 0.dp) {
            blur(blurRadius.toPx())
        }
        if (tokens.refractionHeight > 0.dp && tokens.refractionAmount > 0.dp) {
            lens(
                refractionHeight = tokens.refractionHeight.toPx(),
                refractionAmount = tokens.refractionAmount.toPx(),
                depthEffect = true,
                chromaticAberration = tokens.chromaticAberration,
            )
        }
    },
    highlight = { highlight },
    shadow = { shadow },
    innerShadow = { innerShadow },
    onDrawSurface = {
        drawRect(fillColor)
    },
).let { base ->
    tokens.outerHairline?.let { base.border(0.5.dp, it, shape) } ?: base
}
private fun Modifier.buildFallbackGlassModifier(
    shape: Shape,
    tokens: LiquidGlassTokens,
    fallbackFillColor: Color,
    fallbackRim: Brush,
    isDark: Boolean,
    includeShadow: Boolean = true,
): Modifier {
    val fallbackShadow = if (includeShadow && tokens.glassiness > 0f) {
        Modifier.shadow(
            elevation = if (isDark) 8.dp else 12.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.26f else 0.18f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.24f),
        )
    } else {
        Modifier
    }
    val rimModifier = if (LiquidGlassTokens.isShaderActive(tokens.glassiness)) {
        Modifier.border(width = 1.15.dp, brush = fallbackRim, shape = shape)
    } else {
        Modifier
    }
    val outerHairlineModifier = tokens.outerHairline?.let { hairlineColor ->
        Modifier.border(width = 0.75.dp, color = hairlineColor, shape = shape)
    } ?: Modifier

    return this
        .then(fallbackShadow)
        .clip(shape)
        .background(fallbackFillColor)
        .background(tokens.innerGloss)
        .then(rimModifier)
        .then(outerHairlineModifier)
}

@Composable
fun LiquidGlassCircleButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
    tint: Color = LocalBrinkColors.current.textPrimary,
    tintSurfaceOverride: Color? = null,
    glassinessOverride: Float? = null,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    bypassBackdrop: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        glassinessOverride = glassinessOverride,
        tintOverride = tintSurfaceOverride,
        contentColor = tint,
        bypassBackdrop = bypassBackdrop,
        modifier = modifier
            .size(size)
            .brinkPressScale(
                pressedScale = 1.08f,
                interactionSource = interactionSource,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier
                    .then(iconModifier)
                    .size(iconSize),
            )
        }
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    activeColor: Color = LocalBrinkColors.current.textPrimary,
    inactiveColor: Color = LocalBrinkColors.current.textPrimary.copy(alpha = 0.22f),
    showThumb: Boolean = false,
    restingTrackHeight: Dp = 4.dp,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    var widthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    val trackHeightState = animateDpAsState(
        targetValue = if (isDragging) restingTrackHeight + 4.dp else restingTrackHeight,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "liquidSliderHeight",
    )
    val clamped = value.coerceIn(0f, 1f)
    val thumbSize = 24.dp
    val thumbPx = with(LocalDensity.current) { thumbSize.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showThumb) 32.dp else 24.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnValueChange((offset.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    currentOnValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        currentOnValueChange((offset.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnValueChangeFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnValueChangeFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnValueChange((change.position.x / widthPx.toFloat()).coerceIn(0f, 1f))
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val h = trackHeightState.value.roundToPx().coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                }
                .clip(CircleShape)
                .background(inactiveColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }
        if (showThumb) {
            Box(
                modifier = Modifier
                    .offset {
                        val travel = (widthPx.toFloat() - thumbPx).coerceAtLeast(0f)
                        IntOffset(x = (travel * clamped).roundToInt(), y = 0)
                    }
                    .size(thumbSize)
                    .shadow(elevation = 4.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        width = 0.5.dp,
                        color = Color.Black.copy(alpha = 0.12f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}
