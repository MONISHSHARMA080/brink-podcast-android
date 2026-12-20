package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel

private val LiquidMenuShape = RoundedCornerShape(20.dp)
private val DestructiveDarkColor = Color(0xFFFF453A)
private val DestructiveLightColor = Color(0xFFD70015)

/**
 * Tactile press scale modifier using a bouncy spring on `graphicsLayer`.
 * Pass [interactionSource] to bind to an existing `clickable` source, or leave it `null`
 * to observe press/release directly without consuming pointer events.
 */
@Composable
fun Modifier.brinkPressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
): Modifier {
    val isPressed = if (interactionSource != null) {
        val state by interactionSource.collectIsPressedAsState()
        state
    } else {
        var pressed by remember { mutableStateOf(false) }
        val targetScale by animateFloatAsState(
            targetValue = if (pressed && enabled) pressedScale else 1f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
            label = "brinkPressScale",
        )
        return this
            .graphicsLayer {
                scaleX = targetScale
                scaleY = targetScale
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "brinkPressScaleBound",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Frosted iOS 26 Liquid Glass popup menu wrapping Material3 [DropdownMenu] with transparent
 * chrome, translucent glass body fill, vertical inner gloss, and crisp `1.dp` specular rim.
 */
@Composable
fun LiquidGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val bodyFill = remember(isDark, glassiness) {
        val alpha = if (isDark) {
            0.94f - (0.14f * glassiness)
        } else {
            0.96f - (0.12f * glassiness)
        }
        if (isDark) Color(0xFF1C1C20).copy(alpha = alpha) else Color(0xFFFBFBFD).copy(alpha = alpha)
    }
    val innerGloss = remember(isDark, glassiness) {
        if (isDark) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.06f * glassiness),
                    0.40f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.08f * glassiness),
                ),
            )
        } else {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.14f * glassiness),
                    0.42f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.03f * glassiness),
                ),
            )
        }
    }
    val specularRim = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f)),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.09f)),
            )
        }
    }
    val shadowColor = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f)
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        properties = properties,
        shape = LiquidMenuShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 196.dp, max = 260.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = LiquidMenuShape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                )
                .clip(LiquidMenuShape)
                .background(bodyFill)
                .background(innerGloss)
                .border(width = 1.dp, brush = specularRim, shape = LiquidMenuShape),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                content = content,
            )
        }
    }
}

/**
 * Single action row inside a [LiquidGlassDropdownMenu] with iOS 26 spacing (`44.dp` min height,
 * `15.sp` Medium label, `18.dp` trailing icon, and tactile [brinkPressScale] feedback).
 */
@Composable
fun LiquidGlassMenuItem(
    text: String,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current
    val baseTint = when {
        destructive -> if (isDark) DestructiveDarkColor else DestructiveLightColor
        else -> colors.textPrimary
    }
    val contentTint = if (enabled) baseTint else baseTint.copy(alpha = 0.40f)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .brinkPressScale(
                pressedScale = 0.98f,
                enabled = enabled,
                interactionSource = interactionSource,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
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
        if (icon != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Subtle hairline divider between groups inside a [LiquidGlassDropdownMenu].
 */
@Composable
fun LiquidGlassMenuDivider(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val dividerColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(0.5.dp)
            .background(dividerColor),
    )
}
