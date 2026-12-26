package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.BrinkDestructiveLight
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import kotlin.math.roundToInt

private const val MENU_COLLAPSED_SCALE_X = 0.20f
private const val MENU_COLLAPSED_SCALE_Y = 0.14f
private val MENU_SCREEN_EDGE_MARGIN = 12.dp
private val MENU_ENTER_SCALE_X_SPRING = spring<Float>(dampingRatio = 0.78f, stiffness = 420f)
private val MENU_ENTER_SCALE_Y_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 400f)
private val MENU_EXIT_SCALE_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 540f)
private val MENU_TRIGGER_MORPH_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 480f)

@Composable
fun Modifier.brinkPressScale(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
): Modifier {
    var localPressed by remember { mutableStateOf(false) }
    val isPressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        localPressed
    }
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "brinkPressScale",
    )
    val pressDetector = if (interactionSource == null) {
        Modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                localPressed = true
                waitForUpOrCancellation()
                localPressed = false
            }
        }
    } else {
        Modifier
    }
    return this
        .graphicsLayer {
            val scale = scaleState.value
            scaleX = scale
            scaleY = scale
        }
        .then(pressDetector)
}

@Composable
fun Modifier.liquidMenuTriggerMorph(
    expanded: Boolean,
): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (expanded) 0.90f else 1f,
        animationSpec = MENU_TRIGGER_MORPH_SPRING,
        label = "liquidMenuTriggerScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (expanded) 0.72f else 1f,
        animationSpec = tween(durationMillis = if (expanded) 110 else 160),
        label = "liquidMenuTriggerAlpha",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

private class LiquidGlassMorphMenuPositionProvider(
    private val contentOffset: DpOffset,
    private val density: Density,
    private val onPlacementResolved: (TransformOrigin, Boolean) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val marginPx = with(density) { MENU_SCREEN_EDGE_MARGIN.roundToPx() }
        val offsetXPx = with(density) { contentOffset.x.roundToPx() }
        val offsetYPx = with(density) { contentOffset.y.roundToPx() }
        val anchorCenterX = anchorBounds.left + anchorBounds.width / 2
        val preferRightAligned = anchorCenterX >= windowSize.width / 2

        val rawX = if (preferRightAligned) {
            anchorBounds.right - popupContentSize.width + offsetXPx
        } else {
            anchorBounds.left + offsetXPx
        }
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val x = rawX.coerceIn(marginPx, maxX)

        val anchorGapPx = with(density) { 6.dp.roundToPx() }
        val expandDownY = anchorBounds.bottom + anchorGapPx + offsetYPx
        val expandUpY = anchorBounds.top - popupContentSize.height - anchorGapPx - offsetYPx
        val fitsBelow = expandDownY + popupContentSize.height + marginPx <= windowSize.height
        val fitsAbove = expandUpY >= marginPx
        val placedAbove = !fitsBelow && fitsAbove
        val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
        val y = (if (placedAbove) expandUpY else expandDownY).coerceIn(marginPx, maxY)

        val pivotX = ((anchorCenterX - x).toFloat() / popupContentSize.width.coerceAtLeast(1).toFloat())
            .coerceIn(0.08f, 0.92f)
        val pivotY = if (placedAbove) 1f else 0f
        onPlacementResolved(TransformOrigin(pivotX, pivotY), placedAbove)
        return IntOffset(x, y)
    }
}

@Composable
fun LiquidGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded

    if (!expandedState.currentState && !expandedState.targetState) return

    val density = LocalDensity.current
    var transformOrigin by remember { mutableStateOf(TransformOrigin(0.92f, 0.08f)) }
    var placedAbove by remember { mutableStateOf(false) }
    val positionProvider = remember(offset, density) {
        LiquidGlassMorphMenuPositionProvider(
            contentOffset = offset,
            density = density,
            onPlacementResolved = { origin, above ->
                transformOrigin = origin
                placedAbove = above
            },
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        LiquidGlassMorphMenuContent(
            expandedState = expandedState,
            transformOrigin = transformOrigin,
            placedAbove = placedAbove,
            modifier = modifier,
            content = content,
        )
    }
}

private data class LiquidMenuMorphMotion(
    val scaleX: Float,
    val scaleY: Float,
    val containerAlpha: Float,
    val contentAlpha: Float,
    val cornerRadius: Dp,
    val contentSlideY: Float,
)

@Composable
private fun rememberLiquidMenuMorphMotion(
    expandedState: MutableTransitionState<Boolean>,
    placedAbove: Boolean,
): LiquidMenuMorphMotion {
    val transition = rememberTransition(expandedState, label = "liquidGlassMenuMorph")
    val scaleX by transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_SCALE_X_SPRING else MENU_EXIT_SCALE_SPRING },
        label = "menuScaleX",
    ) { isOpen -> if (isOpen) 1f else MENU_COLLAPSED_SCALE_X }
    val scaleY by transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_SCALE_Y_SPRING else MENU_EXIT_SCALE_SPRING },
        label = "menuScaleY",
    ) { isOpen -> if (isOpen) 1f else MENU_COLLAPSED_SCALE_Y }
    val containerAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = if (targetState) 85 else 130) },
        label = "menuContainerAlpha",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val contentAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 95, delayMillis = 15) else tween(durationMillis = 65)
        },
        label = "menuContentAlpha",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val cornerRadius by transition.animateDp(
        transitionSpec = {
            if (targetState) spring(dampingRatio = 0.80f, stiffness = 420f) else tween(durationMillis = 120)
        },
        label = "menuCornerRadius",
    ) { isOpen -> if (isOpen) 22.dp else 30.dp }
    val collapsedSlideY = if (placedAbove) 8f else -8f
    val contentSlideY by transition.animateFloat(
        transitionSpec = {
            if (targetState) spring(dampingRatio = 0.82f, stiffness = 420f) else tween(durationMillis = 90)
        },
        label = "menuContentSlideY",
    ) { isOpen -> if (isOpen) 0f else collapsedSlideY }
    return LiquidMenuMorphMotion(
        scaleX = scaleX,
        scaleY = scaleY,
        containerAlpha = containerAlpha,
        contentAlpha = contentAlpha,
        cornerRadius = cornerRadius,
        contentSlideY = contentSlideY,
    )
}

@Composable
private fun LiquidGlassMorphMenuContent(
    expandedState: MutableTransitionState<Boolean>,
    transformOrigin: TransformOrigin,
    placedAbove: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = rememberLiquidMenuMorphMotion(
        expandedState = expandedState,
        placedAbove = placedAbove,
    )
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val surfaceFill = remember(isDark, glassiness) {
        val alpha = (0.96f - glassiness * 0.04f).coerceIn(0.92f, 0.98f)
        if (isDark) Color(0xFF1A1C22).copy(alpha = alpha) else Color(0xFFF8F9FC).copy(alpha = alpha)
    }
    val topGlossBrush = remember(isDark, glassiness) {
        val sheenTop = if (isDark) 0.14f + glassiness * 0.06f else 0.72f
        val sheenMid = if (isDark) 0.04f else 0.24f
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = sheenTop),
            0.35f to Color.White.copy(alpha = sheenMid),
            1.0f to Color.Transparent,
        )
    }
    val specularRim = remember(isDark, glassiness) {
        LiquidGlassTokens.fallbackRimBrush(glassiness = glassiness.coerceAtLeast(0.45f), isDark = isDark)
    }
    val outerHairline = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.12f)
    }
    val shadowColor = remember(isDark) {
        Color.Black.copy(alpha = if (isDark) 0.56f else 0.20f)
    }
    val morphShape = RoundedCornerShape(motion.cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                this.transformOrigin = transformOrigin
                this.scaleX = motion.scaleX
                this.scaleY = motion.scaleY
                this.alpha = motion.containerAlpha
            }
            .widthIn(min = 204.dp, max = 264.dp)
            .shadow(
                elevation = (20f * motion.containerAlpha).roundToInt().dp,
                shape = morphShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(morphShape)
            .background(surfaceFill)
            .background(topGlossBrush)
            .border(width = 1.dp, brush = specularRim, shape = morphShape)
            .border(width = 0.5.dp, color = outerHairline, shape = morphShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.alpha = motion.contentAlpha
                    this.translationY = motion.contentSlideY.dp.toPx()
                }
                .padding(vertical = 6.dp),
            content = content,
        )
    }
}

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
        destructive -> if (isDark) BrinkDestructive else BrinkDestructiveLight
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
