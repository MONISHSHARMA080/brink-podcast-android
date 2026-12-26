package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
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
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val MENU_SCREEN_EDGE_MARGIN = 12.dp
private val MENU_POPUP_BLEED = 28.dp
private val MENU_EXPANDED_CORNER_RADIUS = 24.dp
private val MENU_CONTENT_SLIDE_DISTANCE = 10.dp
private const val MENU_OVERSHOOT_SCALE_FACTOR = 0.55f
private val MENU_ENTER_WIDTH_SPRING = spring<Float>(dampingRatio = 0.68f, stiffness = 460f)
private val MENU_ENTER_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.66f, stiffness = 390f)
private val MENU_ENTER_MORPH_SPRING = spring<Float>(dampingRatio = 0.72f, stiffness = 440f)
private val MENU_EXIT_WIDTH_SPRING = spring<Float>(dampingRatio = 0.90f, stiffness = 580f)
private val MENU_EXIT_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.90f, stiffness = 540f)
private val MENU_EXIT_MORPH_SPRING = spring<Float>(dampingRatio = 0.90f, stiffness = 580f)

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
    val alphaState = animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = if (expanded) {
            tween(durationMillis = 12)
        } else {
            tween(durationMillis = 42, delayMillis = 150)
        },
        label = "liquidMenuTriggerHandoffAlpha",
    )
    return this.graphicsLayer {
        alpha = alphaState.value
    }
}

private data class LiquidMenuAnchorGeometry(
    val resolved: Boolean = false,
    val anchorSizePx: IntSize = IntSize(1, 1),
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
        val bleedPx = with(density) { MENU_POPUP_BLEED.roundToPx() }
        val offsetXPx = with(density) { contentOffset.x.roundToPx() }
        val offsetYPx = with(density) { contentOffset.y.roundToPx() }
        val menuW = (popupContentSize.width - bleedPx * 2).coerceAtLeast(1)
        val menuH = (popupContentSize.height - bleedPx * 2).coerceAtLeast(1)

        val anchorCenterX = anchorBounds.left + anchorBounds.width / 2
        val preferRightAligned = anchorCenterX >= windowSize.width / 2

        val rawX = if (preferRightAligned) {
            anchorBounds.right - menuW + offsetXPx
        } else {
            anchorBounds.left + offsetXPx
        }
        val maxX = (windowSize.width - menuW - marginPx).coerceAtLeast(marginPx)
        val menuX = rawX.coerceIn(marginPx, maxX)

        val expandDownY = anchorBounds.top + offsetYPx
        val expandUpY = anchorBounds.bottom - menuH - offsetYPx
        val fitsBelow = expandDownY + menuH + marginPx <= windowSize.height
        val fitsAbove = expandUpY >= marginPx
        val placedAbove = !fitsBelow && fitsAbove
        val maxY = (windowSize.height - menuH - marginPx).coerceAtLeast(marginPx)
        val menuY = (if (placedAbove) expandUpY else expandDownY).coerceIn(marginPx, maxY)

        val anchorW = anchorBounds.width.coerceAtLeast(1)
        val anchorH = anchorBounds.height.coerceAtLeast(1)
        val anchorOffsetX = (anchorBounds.left - menuX).coerceIn(0, (menuW - anchorW).coerceAtLeast(0))
        val anchorOffsetY = (anchorBounds.top - menuY).coerceIn(0, (menuH - anchorH).coerceAtLeast(0))

        onGeometryResolved(
            LiquidMenuAnchorGeometry(
                resolved = true,
                anchorSizePx = IntSize(anchorW, anchorH),
                anchorOffsetInPopupPx = IntOffset(anchorOffsetX, anchorOffsetY),
                placedAbove = placedAbove,
                rightAligned = preferRightAligned,
            ),
        )
        return IntOffset(menuX - bleedPx, menuY - bleedPx)
    }
}

@Composable
fun LiquidGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    triggerIcon: ImageVector = Icons.Rounded.MoreHoriz,
    triggerIconSize: Dp = 20.dp,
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
            onGeometryResolved = { geometry ->
                if (geometry != anchorGeometry) {
                    anchorGeometry = geometry
                }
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
            anchorGeometry = anchorGeometry,
            triggerIcon = triggerIcon,
            triggerIconSize = triggerIconSize,
            modifier = modifier,
            content = content,
        )
    }
}

private class LiquidMenuMorphMotion(
    val widthProgress: State<Float>,
    val heightProgress: State<Float>,
    val morphProgress: State<Float>,
    val contentAlpha: State<Float>,
    val glyphAlpha: State<Float>,
)

@Composable
private fun rememberLiquidMenuMorphMotion(
    expandedState: MutableTransitionState<Boolean>,
): LiquidMenuMorphMotion {
    val transition = rememberTransition(expandedState, label = "liquidGlassMenuMorph")
    val widthProgress = transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_WIDTH_SPRING else MENU_EXIT_WIDTH_SPRING },
        label = "menuWidthProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val heightProgress = transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_HEIGHT_SPRING else MENU_EXIT_HEIGHT_SPRING },
        label = "menuHeightProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val morphProgress = transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_MORPH_SPRING else MENU_EXIT_MORPH_SPRING },
        label = "menuMorphProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val contentAlpha = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 105, delayMillis = 36) else tween(durationMillis = 55)
        },
        label = "menuContentAlpha",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val glyphAlpha = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 58) else tween(durationMillis = 75, delayMillis = 75)
        },
        label = "menuGlyphAlpha",
    ) { isOpen -> if (isOpen) 0f else 1f }
    return remember(widthProgress, heightProgress, morphProgress, contentAlpha, glyphAlpha) {
        LiquidMenuMorphMotion(
            widthProgress = widthProgress,
            heightProgress = heightProgress,
            morphProgress = morphProgress,
            contentAlpha = contentAlpha,
            glyphAlpha = glyphAlpha,
        )
    }
}

@Composable
private fun LiquidGlassMorphSurface(
    cornerRadiusPxProvider: () -> Float,
    morphProgressProvider: () -> Float,
    lensingPulseProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    val surfaceFill = remember(isDark, glassiness) {
        val alpha = if (isDark) {
            (0.88f - glassiness * 0.08f).coerceIn(0.80f, 0.92f)
        } else {
            (0.92f - glassiness * 0.06f).coerceIn(0.86f, 0.95f)
        }
        if (isDark) Color(0xFF181A20).copy(alpha = alpha) else Color(0xFFF7F8FC).copy(alpha = alpha)
    }
    val topSpecularLip = remember(isDark, glassiness) {
        val topAlpha = if (isDark) 0.16f + glassiness * 0.06f else 0.70f
        val midAlpha = if (isDark) 0.02f else 0.14f
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = topAlpha),
            0.12f to Color.White.copy(alpha = midAlpha),
            0.55f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = if (isDark) 0.14f else 0.03f),
        )
    }
    val baseSpecularRim = remember(isDark) {
        Brush.linearGradient(
            colorStops = if (isDark) {
                arrayOf(
                    0.0f to Color.White.copy(alpha = 0.40f),
                    0.32f to Color.White.copy(alpha = 0.14f),
                    0.68f to Color.White.copy(alpha = 0.08f),
                    1.0f to Color.White.copy(alpha = 0.24f),
                )
            } else {
                arrayOf(
                    0.0f to Color.White.copy(alpha = 0.88f),
                    0.42f to Color.White.copy(alpha = 0.34f),
                    1.0f to Color.Black.copy(alpha = 0.10f),
                )
            },
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
    val lensingSheenBrush = remember(isDark) {
        val peak = if (isDark) 0.16f else 0.26f
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = peak),
            0.45f to Color.Transparent,
            1.0f to Color.White.copy(alpha = peak * 0.45f),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
    val pulseRimBrush = remember(isDark) {
        val peak = if (isDark) 0.32f else 0.42f
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = peak),
            0.5f to Color.White.copy(alpha = peak * 0.25f),
            1.0f to Color.White.copy(alpha = peak * 0.65f),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
    }
    val outerHairline = remember(isDark) {
        if (isDark) Color.Black.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.10f)
    }
    val shadowBaseAlpha = if (isDark) 0.30f else 0.11f

    Box(
        modifier = modifier.drawBehind {
            val radiusPx = cornerRadiusPxProvider()
            val morph = morphProgressProvider()
            val pulse = lensingPulseProvider()
            val corner = CornerRadius(radiusPx, radiusPx)

            val outerSpread = lerp(3.dp.toPx(), 14.dp.toPx(), morph)
            val outerOffsetY = lerp(2.dp.toPx(), 10.dp.toPx(), morph)
            drawRoundRect(
                color = Color.Black.copy(alpha = shadowBaseAlpha * lerp(0.45f, 0.52f, morph)),
                topLeft = Offset(-outerSpread * 0.45f, outerOffsetY - outerSpread * 0.25f),
                size = Size(size.width + outerSpread * 0.9f, size.height + outerSpread * 0.85f),
                cornerRadius = CornerRadius(radiusPx + outerSpread * 0.4f, radiusPx + outerSpread * 0.4f),
            )
            val innerSpread = lerp(1.5.dp.toPx(), 6.dp.toPx(), morph)
            val innerOffsetY = lerp(1.dp.toPx(), 4.dp.toPx(), morph)
            drawRoundRect(
                color = Color.Black.copy(alpha = shadowBaseAlpha * lerp(0.55f, 0.72f, morph)),
                topLeft = Offset(-innerSpread * 0.35f, innerOffsetY - innerSpread * 0.2f),
                size = Size(size.width + innerSpread * 0.7f, size.height + innerSpread * 0.65f),
                cornerRadius = CornerRadius(radiusPx + innerSpread * 0.25f, radiusPx + innerSpread * 0.25f),
            )

            drawRoundRect(color = surfaceFill, cornerRadius = corner)
            drawRoundRect(brush = topSpecularLip, cornerRadius = corner)
            if (pulse > 0.01f) {
                drawRoundRect(brush = lensingSheenBrush, cornerRadius = corner, alpha = pulse)
            }
            drawRoundRect(
                brush = baseSpecularRim,
                cornerRadius = corner,
                style = Stroke(width = 1.dp.toPx()),
            )
            if (pulse > 0.01f) {
                drawRoundRect(
                    brush = pulseRimBrush,
                    cornerRadius = corner,
                    alpha = pulse,
                    style = Stroke(width = 1.25.dp.toPx()),
                )
            }
            drawRoundRect(
                color = outerHairline,
                cornerRadius = corner,
                style = Stroke(width = 0.5.dp.toPx()),
            )
        },
    )
}

@Composable
private fun LiquidGlassMorphMenuContent(
    expandedState: MutableTransitionState<Boolean>,
    anchorGeometry: LiquidMenuAnchorGeometry,
    triggerIcon: ImageVector,
    triggerIconSize: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = rememberLiquidMenuMorphMotion(expandedState = expandedState)
    val density = LocalDensity.current
    val colors = LocalBrinkColors.current
    val clipPath = remember { Path() }

    val bleedPx = with(density) { MENU_POPUP_BLEED.roundToPx() }
    val expandedRadiusPx = with(density) { MENU_EXPANDED_CORNER_RADIUS.toPx() }
    val contentSlidePx = with(density) { MENU_CONTENT_SLIDE_DISTANCE.toPx() }
    val anchorW = anchorGeometry.anchorSizePx.width.coerceAtLeast(1)
    val anchorH = anchorGeometry.anchorSizePx.height.coerceAtLeast(1)
    val collapsedRadiusPx = min(anchorW, anchorH) / 2f
    val contentOriginX = if (anchorGeometry.rightAligned) 1f else 0f
    val contentOriginY = if (anchorGeometry.placedAbove) 1f else 0f

    val cornerRadiusPxProvider = remember(collapsedRadiusPx, expandedRadiusPx, motion) {
        {
            val clamped = motion.morphProgress.value.coerceIn(0f, 1f)
            val smooth = clamped * clamped * (3f - 2f * clamped)
            lerp(collapsedRadiusPx, expandedRadiusPx, smooth)
        }
    }
    val morphProgressProvider = remember(motion) {
        { motion.morphProgress.value.coerceIn(0f, 1f) }
    }
    val lensingPulseProvider = remember(motion) {
        {
            val clamped = motion.morphProgress.value.coerceIn(0f, 1f)
            sin(clamped * PI.toFloat()).coerceIn(0f, 1f)
        }
    }

    Layout(
        modifier = modifier.graphicsLayer {
            if (!anchorGeometry.resolved) {
                alpha = 0f
                return@graphicsLayer
            }
            val overshootX = (motion.widthProgress.value - 1f).coerceAtLeast(0f) * MENU_OVERSHOOT_SCALE_FACTOR
            val overshootY = (motion.heightProgress.value - 1f).coerceAtLeast(0f) * MENU_OVERSHOOT_SCALE_FACTOR
            transformOrigin = TransformOrigin(contentOriginX, contentOriginY)
            scaleX = 1f + overshootX
            scaleY = 1f + overshootY
        },
        content = {
            LiquidGlassMorphSurface(
                cornerRadiusPxProvider = cornerRadiusPxProvider,
                morphProgressProvider = morphProgressProvider,
                lensingPulseProvider = lensingPulseProvider,
            )
            Box(
                modifier = Modifier.graphicsLayer {
                    val clamped = motion.morphProgress.value.coerceIn(0f, 1f)
                    alpha = motion.glyphAlpha.value
                    val glyphScale = lerp(1f, 0.72f, clamped)
                    scaleX = glyphScale
                    scaleY = glyphScale
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = triggerIcon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(triggerIconSize),
                )
            }
            Column(
                modifier = Modifier
                    .widthIn(min = 204.dp, max = 264.dp)
                    .pointerInput(expandedState.targetState) {
                        if (expandedState.targetState) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                    }
                    .drawWithContent {
                        val wFraction = motion.widthProgress.value.coerceIn(0f, 1f)
                        val hFraction = motion.heightProgress.value.coerceIn(0f, 1f)
                        val curW = lerp(anchorW.toFloat(), size.width, wFraction).coerceIn(anchorW.toFloat(), size.width)
                        val curH = lerp(anchorH.toFloat(), size.height, hFraction).coerceIn(anchorH.toFloat(), size.height)
                        val curX = lerp(anchorGeometry.anchorOffsetInPopupPx.x.toFloat(), 0f, wFraction)
                        val curY = lerp(anchorGeometry.anchorOffsetInPopupPx.y.toFloat(), 0f, hFraction)
                        val radiusPx = cornerRadiusPxProvider()
                        clipPath.reset()
                        clipPath.addRoundRect(
                            RoundRect(
                                left = curX,
                                top = curY,
                                right = curX + curW,
                                bottom = curY + curH,
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                            ),
                        )
                        clipPath(clipPath) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        val clamped = motion.morphProgress.value.coerceIn(0f, 1f)
                        val hFraction = motion.heightProgress.value.coerceIn(0f, 1f)
                        val contentScale = lerp(0.84f, 1f, clamped)
                        transformOrigin = TransformOrigin(contentOriginX, contentOriginY)
                        alpha = motion.contentAlpha.value
                        scaleX = contentScale
                        scaleY = contentScale
                        translationY = lerp(
                            if (anchorGeometry.placedAbove) contentSlidePx else -contentSlidePx,
                            0f,
                            hFraction,
                        )
                    }
                    .padding(vertical = 6.dp),
                content = content,
            )
        },
    ) { measurables, constraints ->
        val wFraction = motion.widthProgress.value.coerceIn(0f, 1f)
        val hFraction = motion.heightProgress.value.coerceIn(0f, 1f)
        val menuPlaceable = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fullW = menuPlaceable.width.coerceAtLeast(anchorW)
        val fullH = menuPlaceable.height.coerceAtLeast(anchorH)
        val curW = lerp(anchorW.toFloat(), fullW.toFloat(), wFraction).roundToInt().coerceIn(anchorW, fullW)
        val curH = lerp(anchorH.toFloat(), fullH.toFloat(), hFraction).roundToInt().coerceIn(anchorH, fullH)
        val curX = lerp(anchorGeometry.anchorOffsetInPopupPx.x.toFloat(), 0f, wFraction).roundToInt()
        val curY = lerp(anchorGeometry.anchorOffsetInPopupPx.y.toFloat(), 0f, hFraction).roundToInt()
        val surfacePlaceable = measurables[0].measure(Constraints.fixed(curW, curH))
        val glyphPlaceable = measurables[1].measure(Constraints.fixed(anchorW, anchorH))
        layout(fullW + bleedPx * 2, fullH + bleedPx * 2) {
            surfacePlaceable.place(bleedPx + curX, bleedPx + curY)
            glyphPlaceable.place(
                bleedPx + anchorGeometry.anchorOffsetInPopupPx.x,
                bleedPx + anchorGeometry.anchorOffsetInPopupPx.y,
            )
            menuPlaceable.place(bleedPx, bleedPx)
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
