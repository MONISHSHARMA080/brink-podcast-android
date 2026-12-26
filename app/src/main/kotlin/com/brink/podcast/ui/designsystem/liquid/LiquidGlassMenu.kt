package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.MutableTransitionState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.brink.podcast.ui.designsystem.theme.BrinkDestructive
import com.brink.podcast.ui.designsystem.theme.BrinkDestructiveLight
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import kotlin.math.min
import kotlin.math.roundToInt

private val MENU_SCREEN_EDGE_MARGIN = 12.dp
private val MENU_EXPANDED_CORNER_RADIUS = 22.dp
private val MENU_ENTER_WIDTH_SPRING = spring<Float>(dampingRatio = 0.74f, stiffness = 360f)
private val MENU_ENTER_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.72f, stiffness = 300f)
private val MENU_ENTER_MORPH_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 360f)
private val MENU_EXIT_WIDTH_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 520f)
private val MENU_EXIT_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 500f)
private val MENU_EXIT_MORPH_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 520f)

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
    val alpha by animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = if (expanded) {
            tween(durationMillis = 16)
        } else {
            tween(durationMillis = 48, delayMillis = 165)
        },
        label = "liquidMenuTriggerHandoffAlpha",
    )
    return this.graphicsLayer {
        this.alpha = alpha
    }
}

private data class LiquidMenuAnchorGeometry(
    val anchorSizePx: IntSize = IntSize(120, 120),
    val anchorOffsetInPopupPx: IntOffset = IntOffset.Zero,
    val placedAbove: Boolean = false,
    val rightAligned: Boolean = true,
)

private class LiquidGlassMorphMenuPositionProvider(
    private val contentOffset: DpOffset,
    private val density: Density,
    private val onGeometryResolved: (LiquidMenuAnchorGeometry) -> Unit,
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

        val expandDownY = anchorBounds.top + offsetYPx
        val expandUpY = anchorBounds.bottom - popupContentSize.height - offsetYPx
        val fitsBelow = expandDownY + popupContentSize.height + marginPx <= windowSize.height
        val fitsAbove = expandUpY >= marginPx
        val placedAbove = !fitsBelow && fitsAbove
        val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
        val y = (if (placedAbove) expandUpY else expandDownY).coerceIn(marginPx, maxY)

        val anchorW = anchorBounds.width.coerceAtLeast(1)
        val anchorH = anchorBounds.height.coerceAtLeast(1)
        val anchorOffsetX = (anchorBounds.left - x).coerceIn(0, (popupContentSize.width - anchorW).coerceAtLeast(0))
        val anchorOffsetY = (anchorBounds.top - y).coerceIn(0, (popupContentSize.height - anchorH).coerceAtLeast(0))

        onGeometryResolved(
            LiquidMenuAnchorGeometry(
                anchorSizePx = IntSize(anchorW, anchorH),
                anchorOffsetInPopupPx = IntOffset(anchorOffsetX, anchorOffsetY),
                placedAbove = placedAbove,
                rightAligned = preferRightAligned,
            ),
        )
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
    var anchorGeometry by remember { mutableStateOf(LiquidMenuAnchorGeometry()) }
    val positionProvider = remember(offset, density) {
        LiquidGlassMorphMenuPositionProvider(
            contentOffset = offset,
            density = density,
            onGeometryResolved = { geometry -> anchorGeometry = geometry },
        )
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        LiquidGlassMorphMenuContent(
            expandedState = expandedState,
            anchorGeometry = anchorGeometry,
            modifier = modifier,
            content = content,
        )
    }
}

private data class LiquidMenuMorphMotion(
    val widthProgress: Float,
    val heightProgress: Float,
    val morphProgress: Float,
    val contentAlpha: Float,
    val glyphAlpha: Float,
)

@Composable
private fun rememberLiquidMenuMorphMotion(
    expandedState: MutableTransitionState<Boolean>,
): LiquidMenuMorphMotion {
    val transition = rememberTransition(expandedState, label = "liquidGlassMenuMorph")
    val widthProgress by transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_WIDTH_SPRING else MENU_EXIT_WIDTH_SPRING },
        label = "menuWidthProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val heightProgress by transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_HEIGHT_SPRING else MENU_EXIT_HEIGHT_SPRING },
        label = "menuHeightProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val morphProgress by transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_MORPH_SPRING else MENU_EXIT_MORPH_SPRING },
        label = "menuMorphProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val contentAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 120, delayMillis = 50) else tween(durationMillis = 65)
        },
        label = "menuContentAlpha",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val glyphAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 70) else tween(durationMillis = 85, delayMillis = 85)
        },
        label = "menuGlyphAlpha",
    ) { isOpen -> if (isOpen) 0f else 1f }
    return LiquidMenuMorphMotion(
        widthProgress = widthProgress,
        heightProgress = heightProgress,
        morphProgress = morphProgress,
        contentAlpha = contentAlpha,
        glyphAlpha = glyphAlpha,
    )
}

@Composable
private fun LiquidGlassMorphSurface(
    cornerRadius: Dp,
    morphProgress: Float,
    modifier: Modifier = Modifier,
) {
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
    val morphShape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = lerp(4f, 20f, morphProgress).roundToInt().dp,
                shape = morphShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(morphShape)
            .background(surfaceFill)
            .background(topGlossBrush)
            .border(width = 1.dp, brush = specularRim, shape = morphShape)
            .border(width = 0.5.dp, color = outerHairline, shape = morphShape),
    )
}

@Composable
private fun LiquidGlassMorphMenuContent(
    expandedState: MutableTransitionState<Boolean>,
    anchorGeometry: LiquidMenuAnchorGeometry,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = rememberLiquidMenuMorphMotion(expandedState = expandedState)
    val density = LocalDensity.current
    val colors = LocalBrinkColors.current

    val clampedMorph = motion.morphProgress.coerceIn(0f, 1f)
    val anchorW = anchorGeometry.anchorSizePx.width.coerceAtLeast(1)
    val anchorH = anchorGeometry.anchorSizePx.height.coerceAtLeast(1)
    val collapsedRadiusDp = with(density) { (min(anchorW, anchorH) / 2f).toDp() }
    val currentCornerRadius = lerp(
        collapsedRadiusDp.value,
        MENU_EXPANDED_CORNER_RADIUS.value,
        clampedMorph,
    ).dp
    val wFraction = motion.widthProgress.coerceIn(0f, 1f)
    val hFraction = motion.heightProgress.coerceIn(0f, 1f)
    val contentOriginX = if (anchorGeometry.rightAligned) 1f else 0f
    val contentOriginY = if (anchorGeometry.placedAbove) 1f else 0f
    val contentScale = lerp(0.74f, 1f, clampedMorph)

    Layout(
        modifier = modifier,
        content = {
            LiquidGlassMorphSurface(
                cornerRadius = currentCornerRadius,
                morphProgress = clampedMorph,
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = motion.glyphAlpha
                    val glyphScale = lerp(1f, 0.55f, clampedMorph)
                    scaleX = glyphScale
                    scaleY = glyphScale
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(min = 204.dp, max = 264.dp)
                    .drawWithContent {
                        val curW = lerp(anchorW.toFloat(), size.width, wFraction).coerceIn(anchorW.toFloat(), size.width)
                        val curH = lerp(anchorH.toFloat(), size.height, hFraction).coerceIn(anchorH.toFloat(), size.height)
                        val curX = lerp(anchorGeometry.anchorOffsetInPopupPx.x.toFloat(), 0f, wFraction)
                        val curY = lerp(anchorGeometry.anchorOffsetInPopupPx.y.toFloat(), 0f, hFraction)
                        val radiusPx = currentCornerRadius.toPx()
                        val clipBounds = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    left = curX,
                                    top = curY,
                                    right = curX + curW,
                                    bottom = curY + curH,
                                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                                ),
                            )
                        }
                        clipPath(clipBounds) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(contentOriginX, contentOriginY)
                        alpha = motion.contentAlpha
                        scaleX = contentScale
                        scaleY = contentScale
                    }
                    .padding(vertical = 6.dp),
                content = content,
            )
        },
    ) { measurables, constraints ->
        val menuPlaceable = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fullW = menuPlaceable.width.coerceAtLeast(anchorW)
        val fullH = menuPlaceable.height.coerceAtLeast(anchorH)
        val curW = lerp(anchorW.toFloat(), fullW.toFloat(), wFraction).roundToInt().coerceIn(anchorW, fullW)
        val curH = lerp(anchorH.toFloat(), fullH.toFloat(), hFraction).roundToInt().coerceIn(anchorH, fullH)
        val curX = lerp(anchorGeometry.anchorOffsetInPopupPx.x.toFloat(), 0f, wFraction).roundToInt()
        val curY = lerp(anchorGeometry.anchorOffsetInPopupPx.y.toFloat(), 0f, hFraction).roundToInt()
        val surfacePlaceable = measurables[0].measure(Constraints.fixed(curW, curH))
        val glyphPlaceable = measurables[1].measure(Constraints.fixed(anchorW, anchorH))
        layout(fullW, fullH) {
            surfacePlaceable.placeRelative(curX, curY)
            glyphPlaceable.placeRelative(
                anchorGeometry.anchorOffsetInPopupPx.x,
                anchorGeometry.anchorOffsetInPopupPx.y,
            )
            menuPlaceable.placeRelative(0, 0)
        }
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
