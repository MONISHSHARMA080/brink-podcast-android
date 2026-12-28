package com.brink.podcast.ui.designsystem.liquid

import android.os.Build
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.sin

private val MENU_SCREEN_EDGE_MARGIN = 16.dp
private val MENU_POPUP_BLEED = 28.dp
private val MENU_EXPANDED_CORNER_RADIUS = 26.dp
private val MENU_ITEM_HIGHLIGHT_RADIUS = 12.dp
private val MENU_CONTENT_SLIDE_DISTANCE = 8.dp
private val MENU_CONTENT_BLUR_RADIUS = 4.5.dp
private const val MENU_MIN_WIDTH_DP = 242
private const val MENU_MAX_WIDTH_DP = 258
private const val MENU_OVERSHOOT_EXTENT_FACTOR = 0.65f
private const val CORNER_RELAXATION_START = 0.24f

private val MENU_ENTER_WIDTH_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 310f)
private val MENU_ENTER_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 285f)
private val MENU_ENTER_MORPH_SPRING = spring<Float>(dampingRatio = 0.78f, stiffness = 300f)
private val MENU_ENTER_CORNER_SPRING = spring<Float>(dampingRatio = 0.80f, stiffness = 260f)

private val MENU_EXIT_WIDTH_SPRING = spring<Float>(dampingRatio = 0.86f, stiffness = 360f)
private val MENU_EXIT_HEIGHT_SPRING = spring<Float>(dampingRatio = 0.86f, stiffness = 340f)
private val MENU_EXIT_MORPH_SPRING = spring<Float>(dampingRatio = 0.86f, stiffness = 360f)
private val MENU_EXIT_CORNER_SPRING = spring<Float>(dampingRatio = 0.88f, stiffness = 400f)

private data class MorphSurfaceFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val cornerRadiusPx: Float,
    val morphProgress: Float,
    val lensingPulse: Float,
)

private data class MorphSurfaceStyle(
    val surfaceFill: Color,
    val topSpecularLip: Brush,
    val baseSpecularRim: Brush,
    val lensingSheenBrush: Brush,
    val pulseRimBrush: Brush,
    val outerHairline: Color,
    val shadowBaseAlpha: Float,
)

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
            tween(durationMillis = 16)
        } else {
            tween(durationMillis = 48, delayMillis = 200)
        },
        label = "liquidMenuTriggerHandoffAlpha",
    )
    val recoilScaleState = animateFloatAsState(
        targetValue = if (expanded) 1.07f else 1f,
        animationSpec = if (expanded) {
            spring(dampingRatio = 0.72f, stiffness = 460f)
        } else {
            spring(dampingRatio = 0.62f, stiffness = 340f)
        },
        label = "liquidMenuTriggerRecoilScale",
    )
    return this.graphicsLayer {
        alpha = alphaState.value
        val scale = recoilScaleState.value
        scaleX = scale
        scaleY = scale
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
    val cornerProgress: State<Float>,
    val contentAlpha: State<Float>,
    val contentBlurProgress: State<Float>,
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
    val cornerProgress = transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_CORNER_SPRING else MENU_EXIT_CORNER_SPRING },
        label = "menuCornerProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val contentAlpha = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 135, delayMillis = 46) else tween(durationMillis = 72)
        },
        label = "menuContentAlpha",
    ) { isOpen -> if (isOpen) 1f else 0f }
    val contentBlurProgress = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 155, delayMillis = 36) else tween(durationMillis = 80)
        },
        label = "menuContentBlur",
    ) { isOpen -> if (isOpen) 0f else 1f }
    val glyphAlpha = transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(durationMillis = 52) else tween(durationMillis = 70, delayMillis = 125)
        },
        label = "menuGlyphAlpha",
    ) { isOpen -> if (isOpen) 0f else 1f }
    return remember(
        widthProgress,
        heightProgress,
        morphProgress,
        cornerProgress,
        contentAlpha,
        contentBlurProgress,
        glyphAlpha,
    ) {
        LiquidMenuMorphMotion(
            widthProgress = widthProgress,
            heightProgress = heightProgress,
            morphProgress = morphProgress,
            cornerProgress = cornerProgress,
            contentAlpha = contentAlpha,
            contentBlurProgress = contentBlurProgress,
            glyphAlpha = glyphAlpha,
        )
    }
}

@Composable
private fun rememberMorphSurfaceStyle(): MorphSurfaceStyle {
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    return remember(isDark, glassiness) {
        val fillAlpha = if (isDark) {
            lerp(0.97f, 0.78f, glassiness)
        } else {
            lerp(0.97f, 0.82f, glassiness)
        }
        val surfaceFill = if (isDark) {
            Color(0xFF15171E).copy(alpha = fillAlpha)
        } else {
            Color(0xFFF8F9FD).copy(alpha = fillAlpha)
        }
        val topSpecularLip = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = if (isDark) 0.14f + glassiness * 0.08f else 0.74f),
            0.14f to Color.White.copy(alpha = if (isDark) 0.03f else 0.16f),
            0.58f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = if (isDark) 0.16f else 0.04f),
        )
        val baseSpecularRim = Brush.linearGradient(
            colorStops = if (isDark) {
                arrayOf(
                    0.0f to Color.White.copy(alpha = 0.44f),
                    0.30f to Color.White.copy(alpha = 0.14f),
                    0.68f to Color.White.copy(alpha = 0.09f),
                    1.0f to Color.White.copy(alpha = 0.28f),
                )
            } else {
                arrayOf(
                    0.0f to Color.White.copy(alpha = 0.92f),
                    0.40f to Color.White.copy(alpha = 0.36f),
                    1.0f to Color.Black.copy(alpha = 0.14f),
                )
            },
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
        val sheenPeak = if (isDark) 0.18f else 0.28f
        val lensingSheenBrush = Brush.linearGradient(
            0.0f to Color.White.copy(alpha = sheenPeak),
            0.46f to Color.Transparent,
            1.0f to Color.White.copy(alpha = sheenPeak * 0.45f),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
        val pulsePeak = if (isDark) 0.36f else 0.46f
        val pulseRimBrush = Brush.linearGradient(
            0.0f to Color.White.copy(alpha = pulsePeak),
            0.5f to Color.White.copy(alpha = pulsePeak * 0.25f),
            1.0f to Color.White.copy(alpha = pulsePeak * 0.68f),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
        MorphSurfaceStyle(
            surfaceFill = surfaceFill,
            topSpecularLip = topSpecularLip,
            baseSpecularRim = baseSpecularRim,
            lensingSheenBrush = lensingSheenBrush,
            pulseRimBrush = pulseRimBrush,
            outerHairline = if (isDark) Color.Black.copy(alpha = 0.36f) else Color.Black.copy(alpha = 0.12f),
            shadowBaseAlpha = if (isDark) 0.34f else 0.13f,
        )
    }
}

private fun computeMorphSurfaceFrame(
    fullWidth: Float,
    fullHeight: Float,
    anchorGeometry: LiquidMenuAnchorGeometry,
    motion: LiquidMenuMorphMotion,
    expandedRadiusPx: Float,
): MorphSurfaceFrame {
    val anchorW = anchorGeometry.anchorSizePx.width.coerceAtLeast(1).toFloat()
    val anchorH = anchorGeometry.anchorSizePx.height.coerceAtLeast(1).toFloat()
    val anchorX = anchorGeometry.anchorOffsetInPopupPx.x.toFloat()
    val anchorY = anchorGeometry.anchorOffsetInPopupPx.y.toFloat()

    val rawW = motion.widthProgress.value
    val rawH = motion.heightProgress.value
    val wFraction = rawW.coerceIn(0f, 1f)
    val hFraction = rawH.coerceIn(0f, 1f)
    val overshootW = (rawW - 1f).coerceAtLeast(0f) * MENU_OVERSHOOT_EXTENT_FACTOR * fullWidth
    val overshootH = (rawH - 1f).coerceAtLeast(0f) * MENU_OVERSHOOT_EXTENT_FACTOR * fullHeight

    val curW = lerp(anchorW, fullWidth, wFraction).coerceIn(anchorW, fullWidth) + overshootW
    val curH = lerp(anchorH, fullHeight, hFraction).coerceIn(anchorH, fullHeight) + overshootH

    val baseLeft = lerp(anchorX, 0f, wFraction)
    val baseTop = lerp(anchorY, 0f, hFraction)
    val left = if (anchorGeometry.rightAligned) baseLeft - overshootW else baseLeft
    val top = if (anchorGeometry.placedAbove) baseTop - overshootH else baseTop

    val morph = motion.morphProgress.value.coerceIn(0f, 1f)
    val cornerRaw = motion.cornerProgress.value.coerceIn(0f, 1f)
    val delayedCorner = ((cornerRaw - CORNER_RELAXATION_START) / (1f - CORNER_RELAXATION_START)).coerceIn(0f, 1f)
    val smoothCorner = delayedCorner * delayedCorner * (3f - 2f * delayedCorner)
    val maxCircleRadius = min(curW, curH) / 2f
    val cornerRadiusPx = lerp(maxCircleRadius, min(expandedRadiusPx, maxCircleRadius), smoothCorner)
    val lensingPulse = sin(morph * PI.toFloat()).coerceIn(0f, 1f)

    return MorphSurfaceFrame(
        left = left,
        top = top,
        width = curW,
        height = curH,
        cornerRadiusPx = cornerRadiusPx,
        morphProgress = morph,
        lensingPulse = lensingPulse,
    )
}

private fun DrawScope.drawMorphGlassPlatter(
    frame: MorphSurfaceFrame,
    style: MorphSurfaceStyle,
) {
    val topLeft = Offset(frame.left, frame.top)
    val rectSize = Size(frame.width, frame.height)
    val radius = frame.cornerRadiusPx
    val corner = CornerRadius(radius, radius)
    val morph = frame.morphProgress
    val pulse = frame.lensingPulse

    val outerSpread = lerp(3.dp.toPx(), 18.dp.toPx(), morph)
    val outerOffsetY = lerp(2.dp.toPx(), 12.dp.toPx(), morph)
    drawRoundRect(
        color = Color.Black.copy(alpha = style.shadowBaseAlpha * lerp(0.42f, 0.56f, morph)),
        topLeft = Offset(frame.left - outerSpread * 0.45f, frame.top + outerOffsetY - outerSpread * 0.25f),
        size = Size(frame.width + outerSpread * 0.9f, frame.height + outerSpread * 0.85f),
        cornerRadius = CornerRadius(radius + outerSpread * 0.4f, radius + outerSpread * 0.4f),
    )

    val innerSpread = lerp(1.5.dp.toPx(), 7.dp.toPx(), morph)
    val innerOffsetY = lerp(1.dp.toPx(), 4.5.dp.toPx(), morph)
    drawRoundRect(
        color = Color.Black.copy(alpha = style.shadowBaseAlpha * lerp(0.52f, 0.74f, morph)),
        topLeft = Offset(frame.left - innerSpread * 0.35f, frame.top + innerOffsetY - innerSpread * 0.2f),
        size = Size(frame.width + innerSpread * 0.7f, frame.height + innerSpread * 0.65f),
        cornerRadius = CornerRadius(radius + innerSpread * 0.25f, radius + innerSpread * 0.25f),
    )

    drawRoundRect(color = style.surfaceFill, topLeft = topLeft, size = rectSize, cornerRadius = corner)
    drawRoundRect(brush = style.topSpecularLip, topLeft = topLeft, size = rectSize, cornerRadius = corner)
    if (pulse > 0.01f) {
        drawRoundRect(brush = style.lensingSheenBrush, topLeft = topLeft, size = rectSize, cornerRadius = corner, alpha = pulse)
    }
    drawRoundRect(
        brush = style.baseSpecularRim,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx()),
    )
    if (pulse > 0.01f) {
        drawRoundRect(
            brush = style.pulseRimBrush,
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = corner,
            alpha = pulse,
            style = Stroke(width = 1.25.dp.toPx()),
        )
    }
    drawRoundRect(
        color = style.outerHairline,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = 0.5.dp.toPx()),
    )
}

@Composable
private fun LiquidGlassMorphSurface(
    frameProvider: (Float, Float) -> MorphSurfaceFrame,
    modifier: Modifier = Modifier,
) {
    val style = rememberMorphSurfaceStyle()
    Box(
        modifier = modifier.drawBehind {
            val frame = frameProvider(size.width, size.height)
            drawMorphGlassPlatter(frame = frame, style = style)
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
    val maxContentBlurPx = with(density) { MENU_CONTENT_BLUR_RADIUS.toPx() }
    val anchorW = anchorGeometry.anchorSizePx.width.coerceAtLeast(1)
    val anchorH = anchorGeometry.anchorSizePx.height.coerceAtLeast(1)
    val contentOriginX = if (anchorGeometry.rightAligned) 1f else 0f
    val contentOriginY = if (anchorGeometry.placedAbove) 1f else 0f

    val frameProvider = remember(anchorGeometry, motion, expandedRadiusPx) {
        { fullW: Float, fullH: Float ->
            computeMorphSurfaceFrame(
                fullWidth = fullW,
                fullHeight = fullH,
                anchorGeometry = anchorGeometry,
                motion = motion,
                expandedRadiusPx = expandedRadiusPx,
            )
        }
    }

    Layout(
        modifier = modifier.graphicsLayer {
            alpha = if (anchorGeometry.resolved) 1f else 0f
        },
        content = {
            LiquidGlassMorphSurface(frameProvider = frameProvider)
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
                    .widthIn(min = MENU_MIN_WIDTH_DP.dp, max = MENU_MAX_WIDTH_DP.dp)
                    .pointerInput(expandedState.targetState) {
                        if (expandedState.targetState) return@pointerInput
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                            }
                        }
                    }
                    .drawWithContent {
                        val frame = frameProvider(size.width, size.height)
                        clipPath.reset()
                        clipPath.addRoundRect(
                            RoundRect(
                                left = frame.left,
                                top = frame.top,
                                right = frame.left + frame.width,
                                bottom = frame.top + frame.height,
                                cornerRadius = CornerRadius(frame.cornerRadiusPx, frame.cornerRadiusPx),
                            ),
                        )
                        clipPath(clipPath) {
                            this@drawWithContent.drawContent()
                        }
                    }
                    .graphicsLayer {
                        val clamped = motion.morphProgress.value.coerceIn(0f, 1f)
                        val hFraction = motion.heightProgress.value.coerceIn(0f, 1f)
                        val contentScale = lerp(0.90f, 1f, clamped)
                        val blurPx = maxContentBlurPx * motion.contentBlurProgress.value.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(contentOriginX, contentOriginY)
                        alpha = motion.contentAlpha.value
                        scaleX = contentScale
                        scaleY = contentScale
                        translationY = lerp(
                            if (anchorGeometry.placedAbove) contentSlidePx else -contentSlidePx,
                            0f,
                            hFraction,
                        )
                        renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
                            BlurEffect(blurPx, blurPx, TileMode.Decal)
                        } else {
                            null
                        }
                    }
                    .padding(vertical = 6.dp),
                content = content,
            )
        },
    ) { measurables, constraints ->
        val menuPlaceable = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fullW = menuPlaceable.width.coerceAtLeast(anchorW)
        val fullH = menuPlaceable.height.coerceAtLeast(anchorH)
        val surfacePlaceable = measurables[0].measure(Constraints.fixed(fullW, fullH))
        val glyphPlaceable = measurables[1].measure(Constraints.fixed(anchorW, anchorH))
        layout(fullW + bleedPx * 2, fullH + bleedPx * 2) {
            surfacePlaceable.place(bleedPx, bleedPx)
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
    val isPressed by interactionSource.collectIsPressedAsState()
    val highlightAlphaState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 60 else 140),
        label = "liquidGlassMenuItemHighlight",
    )
    val highlightColor = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .drawBehind {
                val highlightAlpha = highlightAlphaState.value
                if (highlightAlpha > 0.01f) {
                    val insetX = 6.dp.toPx()
                    val insetY = 2.dp.toPx()
                    val radius = MENU_ITEM_HIGHLIGHT_RADIUS.toPx()
                    drawRoundRect(
                        color = highlightColor.copy(alpha = highlightColor.alpha * highlightAlpha),
                        topLeft = Offset(insetX, insetY),
                        size = Size((size.width - insetX * 2f).coerceAtLeast(0f), (size.height - insetY * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
            .brinkPressScale(
                pressedScale = 0.985f,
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
