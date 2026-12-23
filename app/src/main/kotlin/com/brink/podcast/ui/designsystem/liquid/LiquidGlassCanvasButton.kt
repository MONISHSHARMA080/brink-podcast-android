package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.highlight.HighlightStyle
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

private const val MID_CANVAS_LUMINANCE_THRESHOLD = 0.14f

data class CanvasTopBarAppearance(
    val isLightCanvas: Boolean,
    val luminance: Float,
    val inkColor: Color,
)

fun resolveCanvasTopBarAppearance(
    isLightTopEdge: Boolean,
    heroTopEdgeColor: Color,
    topEdgeStops: List<Color>,
): CanvasTopBarAppearance {
    val topLuminance = maxOf(
        heroTopEdgeColor.luminance(),
        topEdgeStops.firstOrNull()?.luminance() ?: 0f,
        topEdgeStops.lastOrNull()?.luminance() ?: 0f,
    )
    return CanvasTopBarAppearance(
        isLightCanvas = isLightTopEdge,
        luminance = topLuminance,
        inkColor = if (isLightTopEdge) BrinkLightCanvasInk else Color.White,
    )
}

fun Modifier.canvasLayerBackdrop(
    backdrop: LayerBackdrop,
    glassiness: Float,
): Modifier = if (
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    LiquidGlassTokens.isShaderActive(glassiness)
) {
    layerBackdrop(backdrop)
} else {
    this
}

@Composable
fun LiquidGlassCanvasCircleButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    isLightCanvas: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    canvasLuminance: Float = if (isLightCanvas) 1f else 0f,
    tint: Color = if (isLightCanvas) BrinkLightCanvasInk else Color.White,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
) {
    LiquidGlassCanvasButtonContainer(
        backdrop = backdrop,
        isLightCanvas = isLightCanvas,
        onClick = onClick,
        modifier = modifier,
        canvasLuminance = canvasLuminance,
        contentColor = tint,
        size = size,
        enabled = enabled,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun LiquidGlassCanvasButtonContainer(
    backdrop: Backdrop,
    isLightCanvas: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    canvasLuminance: Float = if (isLightCanvas) 1f else 0f,
    contentColor: Color = if (isLightCanvas) BrinkLightCanvasInk else Color.White,
    size: Dp = 40.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val tokens = remember(glassiness, isLightCanvas) {
        LiquidGlassTokens.from(glassiness = glassiness, isDark = !isLightCanvas)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val useShader = tokens.useBackdropShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    val surfaceFill = remember(glassiness, isLightCanvas, canvasLuminance, useShader) {
        canvasGlassBodyFill(
            glassiness = glassiness,
            isLightCanvas = isLightCanvas,
            canvasLuminance = canvasLuminance,
            useShader = useShader,
        )
    }
    val highlight = remember(glassiness, isLightCanvas) {
        Highlight(
            width = 0.75.dp,
            blurRadius = 0.25.dp,
            alpha = if (isLightCanvas) (0.90f * glassiness) else (0.64f * glassiness),
            style = HighlightStyle.Default(
                angle = 45f,
                falloff = 1.4f,
            ),
        )
    }
    val dropShadow = remember(glassiness, isLightCanvas) {
        Shadow(
            radius = (12f * glassiness).dp,
            offset = DpOffset(0.dp, 4.dp),
            color = Color.Black.copy(alpha = if (isLightCanvas) 0.10f else 0.22f),
            alpha = glassiness,
        )
    }
    val innerShadow = remember(glassiness, isLightCanvas) {
        InnerShadow(
            radius = (4f * glassiness).dp,
            offset = DpOffset(0.dp, 1.dp),
            color = Color.Black.copy(alpha = if (isLightCanvas) 0.05f else 0.16f),
            alpha = glassiness,
        )
    }
    val fallbackRim = remember(glassiness, isLightCanvas, canvasLuminance) {
        canvasFallbackRimBrush(
            glassiness = glassiness,
            isLightCanvas = isLightCanvas,
            canvasLuminance = canvasLuminance,
        )
    }
    val fallbackGloss = remember(glassiness, isLightCanvas) {
        canvasFallbackGlossBrush(
            glassiness = glassiness,
            isLightCanvas = isLightCanvas,
        )
    }

    val surfaceModifier = modifier
        .size(size)
        .brinkPressScale(
            pressedScale = 0.90f,
            enabled = enabled,
            interactionSource = interactionSource,
        )
        .then(
            if (useShader) {
                Modifier.canvasBackdropShaderModifier(
                    backdrop = backdrop,
                    tokens = tokens,
                    fillColor = surfaceFill,
                    highlight = highlight,
                    shadow = dropShadow,
                    innerShadow = innerShadow,
                )
            } else {
                Modifier.canvasFallbackGlassModifier(
                    glassiness = glassiness,
                    isLightCanvas = isLightCanvas,
                    fillColor = surfaceFill,
                    glossBrush = fallbackGloss,
                    rimBrush = fallbackRim,
                )
            },
        )

    Box(
        modifier = surfaceModifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
            }
        }
    }
}

private fun Modifier.canvasBackdropShaderModifier(
    backdrop: Backdrop,
    tokens: LiquidGlassTokens,
    fillColor: Color,
    highlight: Highlight,
    shadow: Shadow,
    innerShadow: InnerShadow,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { CircleShape },
    effects = {
        if (tokens.vibrancyEnabled) {
            vibrancy()
        }
        if (tokens.blurRadius > 0.dp) {
            blur(tokens.blurRadius.toPx())
        }
        val refractionHeight = (16f * tokens.glassiness).dp
        val refractionAmount = (28f * tokens.glassiness).dp
        if (refractionHeight > 0.dp && refractionAmount > 0.dp) {
            lens(
                refractionHeight = refractionHeight.toPx(),
                refractionAmount = refractionAmount.toPx(),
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
)

private fun Modifier.canvasFallbackGlassModifier(
    glassiness: Float,
    isLightCanvas: Boolean,
    fillColor: Color,
    glossBrush: Brush,
    rimBrush: Brush,
): Modifier {
    val shadowModifier = if (glassiness > 0f) {
        Modifier.shadow(
            elevation = 6.dp,
            shape = CircleShape,
            ambientColor = Color.Black.copy(alpha = if (isLightCanvas) 0.10f else 0.18f),
            spotColor = Color.Black.copy(alpha = if (isLightCanvas) 0.12f else 0.24f),
        )
    } else {
        Modifier
    }
    return this
        .then(shadowModifier)
        .clip(CircleShape)
        .background(fillColor)
        .background(glossBrush)
        .border(width = 0.75.dp, brush = rimBrush, shape = CircleShape)
}

private fun canvasGlassBodyFill(
    glassiness: Float,
    isLightCanvas: Boolean,
    canvasLuminance: Float,
    useShader: Boolean,
): Color = when {
    isLightCanvas && useShader -> Color.White.copy(alpha = 0.82f + (0.36f - 0.82f) * glassiness)
    isLightCanvas -> Color.White.copy(alpha = 0.86f + (0.58f - 0.86f) * glassiness)
    canvasLuminance > MID_CANVAS_LUMINANCE_THRESHOLD && useShader -> {
        Color.Black.copy(alpha = 0.54f + (0.22f - 0.54f) * glassiness)
    }
    canvasLuminance > MID_CANVAS_LUMINANCE_THRESHOLD -> {
        Color.Black.copy(alpha = 0.56f + (0.28f - 0.56f) * glassiness)
    }
    useShader -> Color.White.copy(alpha = 0.24f + (0.14f - 0.24f) * glassiness)
    else -> Color.White.copy(alpha = 0.26f + (0.16f - 0.26f) * glassiness)
}

private fun canvasFallbackRimBrush(
    glassiness: Float,
    isLightCanvas: Boolean,
    canvasLuminance: Float,
): Brush {
    val g = glassiness.coerceIn(0f, 1f)
    return when {
        isLightCanvas -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f * g + 0.14f),
                Color.White.copy(alpha = 0.36f * g + 0.08f),
            ),
        )
        canvasLuminance > MID_CANVAS_LUMINANCE_THRESHOLD -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.34f * g + 0.08f),
                Color.White.copy(alpha = 0.12f * g + 0.04f),
            ),
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f * g + 0.08f),
                Color.White.copy(alpha = 0.10f * g + 0.04f),
            ),
        )
    }
}

private fun canvasFallbackGlossBrush(
    glassiness: Float,
    isLightCanvas: Boolean,
): Brush {
    val g = glassiness.coerceIn(0f, 1f)
    return if (isLightCanvas) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.22f * g),
                0.48f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.03f * g),
            ),
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.14f * g),
                0.45f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.08f * g),
            ),
        )
    }
}
