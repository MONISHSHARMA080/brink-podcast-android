package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop

private const val CANVAS_BUTTON_PRESS_SCALE = 1.08f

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
    contentColor: Color = if (isLightCanvas) BrinkLightCanvasInk else Color.White,
    size: Dp = 40.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    LiquidGlassSurface(
        backdrop = backdrop,
        shape = CircleShape,
        isDarkOverride = !isLightCanvas,
        contentColor = contentColor,
        includeShadow = isLightCanvas,
        modifier = modifier
            .size(size)
            .brinkPressScale(
                pressedScale = CANVAS_BUTTON_PRESS_SCALE,
                enabled = enabled,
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
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
