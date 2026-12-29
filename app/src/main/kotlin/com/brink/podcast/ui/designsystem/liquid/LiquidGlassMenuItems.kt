package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.BrinkDestructiveLight
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk

private val MENU_ITEM_HIGHLIGHT_RADIUS = 18.dp

@Composable
fun LiquidGlassMenuItem(
    text: String,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val baseTint = if (destructive) {
        colorLerp(BrinkDestructiveLight, Color.Black, 0.14f)
    } else {
        BrinkLightCanvasInk
    }
    val contentTint = if (enabled) baseTint else baseTint.copy(alpha = 0.42f)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val highlightAlphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 60 else 140),
        label = "liquidGlassMenuItemHighlight",
    )
    val highlightColor = Color.Black.copy(alpha = 0.08f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .brinkPressScale(
                pressedScale = 0.985f,
                enabled = enabled,
                interactionSource = interactionSource,
            )
            .drawBehind {
                val highlightAlpha = highlightAlphaState.value
                if (highlightAlpha > 0.01f) {
                    val insetX = 8.dp.toPx()
                    val insetY = 2.dp.toPx()
                    val radius = MENU_ITEM_HIGHLIGHT_RADIUS.toPx()
                    drawRoundRect(
                        color = highlightColor.copy(alpha = highlightColor.alpha * highlightAlpha),
                        topLeft = Offset(insetX, insetY),
                        size = Size(
                            (size.width - insetX * 2f).coerceAtLeast(0f),
                            (size.height - insetY * 2f).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = text,
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun LiquidGlassMenuDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(0.5.dp)
            .background(Color.Black.copy(alpha = 0.11f)),
    )
}
