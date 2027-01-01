package com.brink.podcast.ui.designsystem.liquid

import android.graphics.BlurMaskFilter
import android.graphics.Paint as FrameworkPaint
import android.os.Build
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.brink.podcast.ui.designsystem.theme.BrinkLightGlassBase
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
import com.kyant.backdrop.shadow.Shadow as BackdropShadow
import kotlin.math.min
import kotlin.math.roundToInt

private val MENU_SCREEN_EDGE_MARGIN = 16.dp
private val MENU_TRIGGER_GAP = 14.dp
private val MENU_HORIZONTAL_BLEED = 48.dp
private val MENU_VERTICAL_BLEED = 84.dp
private val MENU_EXPANDED_CORNER_RADIUS = 30.dp
private val MENU_CONTENT_BLUR_RADIUS = 6.dp
private val MENU_GLYPH_BLUR_RADIUS = 4.dp
private val MENU_TRAVEL_ARC_PULL = 26.dp
private const val MENU_MIN_WIDTH_DP = 242
private const val MENU_MAX_WIDTH_DP = 258
private const val MORPH_BLOOM_THRESHOLD = 0.24f
private const val MORPH_BLOOM_SPAN = 0.76f
private const val GLYPH_FADE_END = 0.38f
private const val LIQUID_SQUASH_X = 0.18f
private const val LIQUID_STRETCH_Y = 0.24f
private const val MENU_OVERSHOOT_EXTENT_FACTOR = 0.36f
private const val MAX_CACHED_BLUR_PX = 48
private const val MAX_CACHED_SHADOW_BLUR_PX = 96
private const val CORNER_QUANTIZE_STEP_PX = 2f

private val MENU_ENTER_PROGRESS_SPRING = spring<Float>(dampingRatio = 0.76f, stiffness = 289f)
private val MENU_EXIT_PROGRESS_SPRING = spring<Float>(dampingRatio = 0.86f, stiffness = 324f)

private class AnchorBoundsHolder {
    var rect: Rect = Rect.Zero
}

private class MorphGeometryHolder(
    var geometry: LiquidMenuAnchorGeometry = LiquidMenuAnchorGeometry(),
)

private data class MorphSurfaceFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val centerX: Float,
    val centerY: Float,
    val cornerRadiusPx: Float,
    val progress: Float,
    val sizeProgress: Float,
    val blurProgress: Float,
)

private data class MorphSurfaceStyle(
    val isDark: Boolean,
    val glassiness: Float,
    val shaderBodyFill: Color,
    val crystalBaseFill: Color,
    val luminousVeil: Brush,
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
            tween(durationMillis = 48, delayMillis = 210)
        },
        label = "liquidMenuTriggerHandoffAlpha",
    )
    val recoilScaleState = animateFloatAsState(
        targetValue = if (expanded) 1.08f else 1f,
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
    val anchorOffsetInMenuPx: IntOffset = IntOffset.Zero,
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
        val triggerGapPx = with(density) { MENU_TRIGGER_GAP.roundToPx() }
        val hBleedPx = with(density) { MENU_HORIZONTAL_BLEED.roundToPx() }
        val vBleedPx = with(density) { MENU_VERTICAL_BLEED.roundToPx() }
        val offsetXPx = with(density) { contentOffset.x.roundToPx() }
        val offsetYPx = with(density) { contentOffset.y.roundToPx() }
        val menuW = (popupContentSize.width - hBleedPx * 2).coerceAtLeast(1)
        val menuH = (popupContentSize.height - vBleedPx * 2).coerceAtLeast(1)

        val anchorCenterX = anchorBounds.left + anchorBounds.width / 2
        val preferRightAligned = anchorCenterX >= windowSize.width / 2

        val rawX = if (preferRightAligned) {
            anchorBounds.right - menuW + offsetXPx
        } else {
            anchorBounds.left + offsetXPx
        }
        val maxX = (windowSize.width - menuW - marginPx).coerceAtLeast(marginPx)
        val menuX = rawX.coerceIn(marginPx, maxX)

        val expandDownY = anchorBounds.bottom + triggerGapPx + offsetYPx
        val expandUpY = anchorBounds.top - triggerGapPx - menuH - offsetYPx
        val fitsBelow = expandDownY + menuH + marginPx <= windowSize.height
        val fitsAbove = expandUpY >= marginPx
        val placedAbove = !fitsBelow && fitsAbove
        val maxY = (windowSize.height - menuH - marginPx).coerceAtLeast(marginPx)
        val menuY = (if (placedAbove) expandUpY else expandDownY).coerceIn(marginPx, maxY)

        val anchorW = anchorBounds.width.coerceAtLeast(1)
        val anchorH = anchorBounds.height.coerceAtLeast(1)
        val anchorOffsetX = anchorBounds.left - menuX
        val anchorOffsetY = anchorBounds.top - menuY

        onGeometryResolved(
            LiquidMenuAnchorGeometry(
                resolved = true,
                anchorSizePx = IntSize(anchorW, anchorH),
                anchorOffsetInMenuPx = IntOffset(anchorOffsetX, anchorOffsetY),
                placedAbove = placedAbove,
                rightAligned = preferRightAligned,
            ),
        )
        return IntOffset(menuX - hBleedPx, menuY - vBleedPx)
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
    properties: PopupProperties = PopupProperties(focusable = true, clippingEnabled = false),
    content: @Composable ColumnScope.() -> Unit,
) {
    val expandedState = remember { MutableTransitionState(false) }
    expandedState.targetState = expanded
    val overlayHost = LocalLiquidGlassMenuHost.current
    val anchorBoundsHolder = remember { AnchorBoundsHolder() }

    if (overlayHost != null) {
        Box(
            modifier = Modifier.onGloballyPositioned { coords ->
                if (!coords.isAttached) return@onGloballyPositioned
                val nextBounds = coords.parentLayoutCoordinates
                    ?.takeIf { it.isAttached }
                    ?.boundsInRoot()
                    ?: coords.boundsInRoot()
                if (nextBounds != anchorBoundsHolder.rect) {
                    anchorBoundsHolder.rect = nextBounds
                }
            },
        )
        val entryId = remember(overlayHost) { overlayHost.allocateId() }
        val isVisible = expandedState.currentState || expandedState.targetState
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val latestOnDismiss by rememberUpdatedState(onDismissRequest)
        val latestContent by rememberUpdatedState(content)
        val latestOffset by rememberUpdatedState(offset)
        val latestTriggerIcon by rememberUpdatedState(triggerIcon)
        val latestTriggerIconSize by rememberUpdatedState(triggerIconSize)
        val latestModifier by rememberUpdatedState(modifier)
        LaunchedEffect(overlayHost, entryId, isVisible, properties.dismissOnBackPress, properties.dismissOnClickOutside) {
            if (isVisible) {
                overlayHost.showOrUpdate(
                    LiquidGlassMenuOverlayEntry(
                        id = entryId,
                        dismissOnBackPress = properties.dismissOnBackPress,
                        dismissOnClickOutside = properties.dismissOnClickOutside,
                        onDismissRequest = { latestOnDismiss() },
                        overlayContent = { hostCoords, hostSize, backdrop ->
                            val anchorRect = anchorBoundsHolder.rect
                            if (!anchorRect.isEmpty) {
                                HostedLiquidGlassMenuOverlay(
                                    expandedState = expandedState,
                                    anchorBoundsInHost = anchorRect.toHostIntRect(hostCoords),
                                    hostSize = hostSize,
                                    contentOffset = latestOffset,
                                    density = density,
                                    layoutDirection = layoutDirection,
                                    backdrop = backdrop,
                                    triggerIcon = latestTriggerIcon,
                                    triggerIconSize = latestTriggerIconSize,
                                    modifier = latestModifier,
                                    content = latestContent,
                                )
                            }
                        },
                    ),
                )
            } else {
                overlayHost.remove(entryId)
            }
        }
        DisposableEffect(overlayHost, entryId) {
            onDispose { overlayHost.remove(entryId) }
        }
        return
    }

    if (!expandedState.currentState && !expandedState.targetState) return

    val density = LocalDensity.current
    val geometryHolder = remember { MorphGeometryHolder() }
    val positionProvider = remember(offset, density, geometryHolder) {
        LiquidGlassMorphMenuPositionProvider(
            contentOffset = offset,
            density = density,
            onGeometryResolved = { geometry ->
                geometryHolder.geometry = geometry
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
            anchorGeometryProvider = { geometryHolder.geometry },
            triggerIcon = triggerIcon,
            triggerIconSize = triggerIconSize,
            backdrop = null,
            modifier = modifier,
            content = content,
        )
    }
}

@Composable
private fun HostedLiquidGlassMenuOverlay(
    expandedState: MutableTransitionState<Boolean>,
    anchorBoundsInHost: IntRect,
    hostSize: IntSize,
    contentOffset: DpOffset,
    density: Density,
    layoutDirection: LayoutDirection,
    backdrop: Backdrop?,
    triggerIcon: ImageVector,
    triggerIconSize: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val geometryHolder = remember {
        MorphGeometryHolder(
            LiquidMenuAnchorGeometry(
                resolved = false,
                anchorSizePx = IntSize(
                    anchorBoundsInHost.width.coerceAtLeast(1),
                    anchorBoundsInHost.height.coerceAtLeast(1),
                ),
            ),
        )
    }
    val positionProvider = remember(contentOffset, density, geometryHolder) {
        LiquidGlassMorphMenuPositionProvider(
            contentOffset = contentOffset,
            density = density,
            onGeometryResolved = { geometry ->
                geometryHolder.geometry = geometry
            },
        )
    }

    Layout(
        modifier = modifier,
        content = {
            LiquidGlassMorphMenuContent(
                expandedState = expandedState,
                anchorGeometryProvider = { geometryHolder.geometry },
                triggerIcon = triggerIcon,
                triggerIconSize = triggerIconSize,
                backdrop = backdrop,
                content = content,
            )
        },
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeable = measurables[0].measure(childConstraints)
        val effectiveHostSize = if (hostSize.width > 0 && hostSize.height > 0) {
            hostSize
        } else {
            IntSize(constraints.maxWidth.coerceAtLeast(1), constraints.maxHeight.coerceAtLeast(1))
        }
        val menuOffset = positionProvider.calculatePosition(
            anchorBounds = anchorBoundsInHost,
            windowSize = effectiveHostSize,
            layoutDirection = layoutDirection,
            popupContentSize = IntSize(placeable.width, placeable.height),
        )
        layout(placeable.width, placeable.height) {
            placeable.place(menuOffset.x, menuOffset.y)
        }
    }
}

@Composable
private fun rememberMorphProgressState(
    expandedState: MutableTransitionState<Boolean>,
): State<Float> {
    val transition = rememberTransition(expandedState, label = "liquidGlassMenuMorph")
    return transition.animateFloat(
        transitionSpec = { if (targetState) MENU_ENTER_PROGRESS_SPRING else MENU_EXIT_PROGRESS_SPRING },
        label = "menuUnifiedProgress",
    ) { isOpen -> if (isOpen) 1f else 0f }
}

@Composable
private fun rememberMorphSurfaceStyle(): MorphSurfaceStyle {
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    return remember(isDark, glassiness) {
        val shaderBodyFill = BrinkLightGlassBase.copy(alpha = lerp(0.92f, 0.46f, glassiness))
        val crystalBaseFill = BrinkLightGlassBase.copy(alpha = lerp(0.94f, 0.76f, glassiness))
        val luminousVeil = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = lerp(0.18f, 0.34f, glassiness)),
                0.42f to Color.Transparent,
                1.0f to Color(0xFFD4DEEC).copy(alpha = lerp(0.05f, 0.12f, glassiness)),
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
        )
        MorphSurfaceStyle(
            isDark = false,
            glassiness = glassiness,
            shaderBodyFill = shaderBodyFill,
            crystalBaseFill = crystalBaseFill,
            luminousVeil = luminousVeil,
            outerHairline = Color.Black.copy(alpha = if (isDark) 0.16f else 0.10f),
            shadowBaseAlpha = if (isDark) 0.24f else 0.14f,
        )
    }
}

private fun computeMorphSurfaceFrame(
    fullWidth: Float,
    fullHeight: Float,
    anchorGeometry: LiquidMenuAnchorGeometry,
    rawProgress: Float,
    expandedRadiusPx: Float,
    travelArcPullPx: Float,
): MorphSurfaceFrame {
    val anchorW = anchorGeometry.anchorSizePx.width.coerceAtLeast(1).toFloat()
    val anchorH = anchorGeometry.anchorSizePx.height.coerceAtLeast(1).toFloat()
    val anchorX = anchorGeometry.anchorOffsetInMenuPx.x.toFloat()
    val anchorY = anchorGeometry.anchorOffsetInMenuPx.y.toFloat()

    val clamped = rawProgress.coerceIn(0f, 1f)
    val overshoot = (rawProgress - 1f).coerceAtLeast(0f) * MENU_OVERSHOOT_EXTENT_FACTOR

    val pathT = 1f - (1f - clamped) * (1f - clamped)
    val sizeT = ((clamped - MORPH_BLOOM_THRESHOLD) / MORPH_BLOOM_SPAN).coerceIn(0f, 1f)
    val blurProgress = (if (clamped > 0.5f) (1f - clamped) / 0.5f else clamped / 0.5f).coerceIn(0f, 1f)

    val safeFullW = fullWidth.coerceAtLeast(anchorW)
    val safeFullH = fullHeight.coerceAtLeast(anchorH)
    val overshootW = overshoot * safeFullW
    val overshootH = overshoot * safeFullH
    val baseW = lerp(anchorW, safeFullW, sizeT).coerceIn(anchorW, safeFullW) + overshootW
    val baseH = lerp(anchorH, safeFullH, sizeT).coerceIn(anchorH, safeFullH) + overshootH

    val curW = (baseW * (1f - blurProgress * LIQUID_SQUASH_X)).coerceAtLeast(1f)
    val curH = (baseH * (1f + blurProgress * LIQUID_STRETCH_Y)).coerceAtLeast(1f)

    val startCenterX = anchorX + anchorW / 2f
    val startCenterY = anchorY + anchorH / 2f
    val endCenterX = fullWidth / 2f
    val endCenterY = fullHeight / 2f

    val jCurveX = pathT * 0.72f + sizeT * 0.28f
    val pullSign = if (anchorGeometry.placedAbove) -1f else 1f
    val centerX = lerp(startCenterX, endCenterX, jCurveX)
    val centerY = lerp(startCenterY, endCenterY, pathT) + pullSign * travelArcPullPx * blurProgress

    val left = centerX - curW / 2f
    val top = centerY - curH / 2f

    val maxCircleRadius = min(curW, curH) / 2f
    val cornerRadiusPx = lerp(maxCircleRadius, min(expandedRadiusPx, maxCircleRadius), sizeT)

    return MorphSurfaceFrame(
        left = left,
        top = top,
        width = curW,
        height = curH,
        centerX = centerX,
        centerY = centerY,
        cornerRadiusPx = cornerRadiusPx,
        progress = clamped,
        sizeProgress = sizeT,
        blurProgress = blurProgress,
    )
}

private fun resolveCachedShadowFilter(
    cache: Array<BlurMaskFilter?>,
    radiusPx: Int,
): BlurMaskFilter {
    val idx = radiusPx.coerceIn(1, cache.lastIndex)
    val existing = cache[idx]
    if (existing != null) return existing
    val created = BlurMaskFilter(idx.toFloat(), BlurMaskFilter.Blur.NORMAL)
    cache[idx] = created
    return created
}

private fun DrawScope.drawMorphGlassPlatter(
    frame: MorphSurfaceFrame,
    style: MorphSurfaceStyle,
    shadowPaint: FrameworkPaint,
    shadowBlurCache: Array<BlurMaskFilter?>,
    lastShadowBlurPx: IntArray,
) {
    val topLeft = Offset(frame.left, frame.top)
    val rectSize = Size(frame.width, frame.height)
    val radius = frame.cornerRadiusPx
    val corner = CornerRadius(radius, radius)
    val morph = frame.progress
    val blurPulse = frame.blurProgress

    val shadowBlurPx = lerp(6.dp.toPx(), 18.dp.toPx(), morph)
    val shadowOffsetYPx = lerp(3.dp.toPx(), 10.dp.toPx(), morph)
    val quantizedBlur = shadowBlurPx.roundToInt().coerceIn(1, shadowBlurCache.lastIndex)
    drawIntoCanvas { canvas ->
        shadowPaint.color = android.graphics.Color.argb(
            (style.shadowBaseAlpha * lerp(0.65f, 1f, morph) * 255f).toInt().coerceIn(0, 255),
            0,
            0,
            0,
        )
        if (shadowPaint.maskFilter == null || lastShadowBlurPx[0] != quantizedBlur) {
            shadowPaint.maskFilter = resolveCachedShadowFilter(shadowBlurCache, quantizedBlur)
            lastShadowBlurPx[0] = quantizedBlur
        }
        canvas.nativeCanvas.drawRoundRect(
            frame.left,
            frame.top + shadowOffsetYPx,
            frame.left + frame.width,
            frame.top + frame.height + shadowOffsetYPx,
            radius,
            radius,
            shadowPaint,
        )
    }

    val bottomRight = Offset(frame.left + frame.width, frame.top + frame.height)
    val g = style.glassiness
    val frameTopSpecular = Brush.verticalGradient(
        colorStops = if (style.isDark) {
            arrayOf(
                0.0f to Color.White.copy(alpha = lerp(0.10f, 0.26f, g) + 0.10f * blurPulse),
                0.08f to Color.White.copy(alpha = lerp(0.02f, 0.06f, g)),
                0.18f to Color.Transparent,
            )
        } else {
            arrayOf(
                0.0f to Color.White.copy(alpha = lerp(0.24f, 0.42f, g)),
                0.09f to Color.White.copy(alpha = lerp(0.06f, 0.12f, g)),
                0.18f to Color.Transparent,
            )
        },
        startY = frame.top,
        endY = frame.top + frame.height,
    )
    val frameSpecularRim = Brush.linearGradient(
        colorStops = if (style.isDark) {
            arrayOf(
                0.0f to Color.White.copy(alpha = lerp(0.56f, 0.98f, g)),
                0.20f to Color(0xFFDCEBFF).copy(alpha = lerp(0.14f, 0.28f, g)),
                0.48f to Color.White.copy(alpha = lerp(0.03f, 0.08f, g) + 0.12f * blurPulse),
                0.76f to Color(0xFFDCEBFF).copy(alpha = lerp(0.10f, 0.24f, g)),
                1.0f to Color.White.copy(alpha = lerp(0.40f, 0.78f, g)),
            )
        } else {
            arrayOf(
                0.0f to Color.White.copy(alpha = 0.98f),
                0.24f to Color.White.copy(alpha = 0.48f),
                0.52f to Color.Transparent,
                0.78f to Color(0xFF9CB0CC).copy(alpha = 0.24f),
                1.0f to Color.White.copy(alpha = 0.88f),
            )
        },
        start = topLeft,
        end = bottomRight,
    )
    val frameDispersionRim = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF9BE7FF).copy(alpha = if (style.isDark) 0.34f else 0.22f),
            0.48f to Color.White.copy(alpha = if (style.isDark) 0.36f else 0.34f),
            1.0f to Color(0xFFE6D6FF).copy(alpha = if (style.isDark) 0.28f else 0.20f),
        ),
        start = topLeft,
        end = bottomRight,
    )

    val frostAlpha = lerp(0.18f, style.crystalBaseFill.alpha, morph)
    drawRoundRect(
        color = style.crystalBaseFill.copy(alpha = frostAlpha),
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
    )
    drawRoundRect(brush = style.luminousVeil, topLeft = topLeft, size = rectSize, cornerRadius = corner)
    drawRoundRect(brush = frameTopSpecular, topLeft = topLeft, size = rectSize, cornerRadius = corner)

    val hairlineOffset = 0.5.dp.toPx()
    drawRoundRect(
        color = style.outerHairline,
        topLeft = Offset(frame.left - hairlineOffset, frame.top - hairlineOffset),
        size = Size(frame.width + hairlineOffset * 2f, frame.height + hairlineOffset * 2f),
        cornerRadius = CornerRadius(radius + hairlineOffset, radius + hairlineOffset),
        style = Stroke(width = 0.75.dp.toPx()),
    )
    drawRoundRect(
        brush = frameDispersionRim,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        alpha = lerp(0.14f, 0.95f, blurPulse),
        style = Stroke(width = lerp(1.0.dp.toPx(), 1.8.dp.toPx(), blurPulse)),
    )
    drawRoundRect(
        brush = frameSpecularRim,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = lerp(1.3.dp.toPx(), 1.9.dp.toPx(), blurPulse)),
    )
}

internal fun createMorphBackdropShape(cornerRadiusPx: Float): Shape =
    RoundedCornerShape(cornerRadiusPx.coerceAtLeast(0f))

@Composable
private fun LiquidGlassMorphSurface(
    frameProvider: (Float, Float) -> MorphSurfaceFrame,
    fullSizeProvider: () -> IntSize,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
) {
    val style = rememberMorphSurfaceStyle()
    val useShader = backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(style.glassiness)

    if (useShader) {
        val g = style.glassiness
        val tokens = remember(g, style.isDark) { LiquidGlassTokens.from(g, style.isDark) }
        val menuBlur = (18f * g).dp
        val refractionHeight = tokens.refractionHeight
        val refractionAmount = tokens.refractionAmount
        val expandedShape = remember { RoundedCornerShape(MENU_EXPANDED_CORNER_RADIUS) }
        val highlight = remember(tokens) {
            Highlight(
                width = tokens.highlightWidth,
                blurRadius = 0.16.dp,
                alpha = tokens.highlightAlpha,
                style = HighlightStyle.Default(angle = 45f, falloff = 2.2f),
            )
        }
        val dropShadow = remember(style.isDark, g) {
            BackdropShadow(
                radius = (18f * g).dp,
                offset = DpOffset(0.dp, 8.dp),
                color = Color.Black.copy(alpha = if (style.isDark) 0.30f else 0.14f),
                alpha = g,
            )
        }
        val innerShadow = remember(tokens) {
            InnerShadow(
                radius = tokens.innerShadowRadius,
                offset = DpOffset(0.dp, 1.dp),
                color = tokens.innerShadowColor,
                alpha = tokens.innerShadowAlpha,
            )
        }
        val cachedShapeRadiusPx = remember { floatArrayOf(-1f) }
        val cachedShapeRef = remember { arrayOf<Shape>(expandedShape) }
        val currentFrame: () -> MorphSurfaceFrame = {
            val full = fullSizeProvider()
            frameProvider(
                full.width.coerceAtLeast(1).toFloat(),
                full.height.coerceAtLeast(1).toFloat(),
            )
        }
        Box(modifier = modifier) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = {
                            val full = fullSizeProvider()
                            val fullW = full.width.coerceAtLeast(1).toFloat()
                            val fullH = full.height.coerceAtLeast(1).toFloat()
                            val frame = frameProvider(fullW, fullH)
                            if (frame.sizeProgress >= 0.99f && frame.progress >= 0.99f) {
                                expandedShape
                            } else {
                                val minScale = min(frame.width / fullW, frame.height / fullH).coerceAtLeast(0.05f)
                                val maxRadius = min(fullW, fullH) / 2f
                                val rawRadius = (frame.cornerRadiusPx / minScale).coerceIn(0f, maxRadius)
                                val quantized = ((rawRadius / CORNER_QUANTIZE_STEP_PX).roundToInt() * CORNER_QUANTIZE_STEP_PX)
                                    .coerceIn(0f, maxRadius)
                                if (cachedShapeRadiusPx[0] != quantized) {
                                    cachedShapeRadiusPx[0] = quantized
                                    cachedShapeRef[0] = createMorphBackdropShape(quantized)
                                }
                                cachedShapeRef[0]
                            }
                        },
                        effects = {
                            if (tokens.vibrancyEnabled) {
                                vibrancy()
                            }
                            if (menuBlur > 0.dp) {
                                blur(menuBlur.toPx())
                            }
                            val maxRefraction = (min(size.width, size.height) * 0.48f).coerceAtLeast(0f)
                            val clampedHeight = min(refractionHeight.toPx(), maxRefraction)
                            val clampedAmount = min(refractionAmount.toPx(), maxRefraction)
                            if (clampedHeight > 0f && clampedAmount > 0f) {
                                lens(
                                    refractionHeight = clampedHeight,
                                    refractionAmount = clampedAmount,
                                    depthEffect = true,
                                    chromaticAberration = tokens.chromaticAberration,
                                )
                            }
                        },
                        highlight = { highlight },
                        shadow = { dropShadow },
                        innerShadow = { innerShadow },
                        layerBlock = {
                            val fullW = size.width.coerceAtLeast(1f)
                            val fullH = size.height.coerceAtLeast(1f)
                            val frame = frameProvider(fullW, fullH)
                            transformOrigin = TransformOrigin.Center
                            scaleX = (frame.width / fullW).coerceAtLeast(0.01f)
                            scaleY = (frame.height / fullH).coerceAtLeast(0.01f)
                            translationX = frame.centerX - fullW / 2f
                            translationY = frame.centerY - fullH / 2f
                        },
                        onDrawSurface = {
                            val frostAlpha = lerp(0.14f, style.shaderBodyFill.alpha, currentFrame().progress)
                            drawRect(style.shaderBodyFill.copy(alpha = frostAlpha))
                            drawRect(style.luminousVeil)
                        },
                    ),
            )
        }
    } else {
        val shadowPaint = remember { FrameworkPaint(FrameworkPaint.ANTI_ALIAS_FLAG) }
        val shadowBlurCache = remember { arrayOfNulls<BlurMaskFilter>(MAX_CACHED_SHADOW_BLUR_PX + 1) }
        val lastShadowBlurPx = remember { intArrayOf(-1) }
        Box(
            modifier = modifier.drawBehind {
                val frame = frameProvider(size.width, size.height)
                drawMorphGlassPlatter(
                    frame = frame,
                    style = style,
                    shadowPaint = shadowPaint,
                    shadowBlurCache = shadowBlurCache,
                    lastShadowBlurPx = lastShadowBlurPx,
                )
            },
        )
    }
}

private fun resolveCachedMorphBlurEffect(
    cache: Array<BlurEffect?>,
    blurPx: Float,
    visibleAlpha: Float,
): BlurEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || visibleAlpha <= 0.01f || blurPx <= 0.5f) {
        return null
    }
    val idx = blurPx.roundToInt().coerceIn(1, cache.lastIndex)
    val existing = cache[idx]
    if (existing != null) return existing
    val created = BlurEffect(idx.toFloat(), idx.toFloat(), TileMode.Decal)
    cache[idx] = created
    return created
}

@Composable
private fun LiquidGlassMorphTriggerGlyph(
    anchorGeometryProvider: () -> LiquidMenuAnchorGeometry,
    maxGlyphBlurPx: Float,
    triggerIcon: ImageVector,
    triggerIconSize: Dp,
    fullSizeProvider: () -> IntSize,
    frameProvider: (Float, Float) -> MorphSurfaceFrame,
    blurCache: Array<BlurEffect?>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = modifier.graphicsLayer {
            val full = fullSizeProvider()
            val frame = frameProvider(full.width.toFloat(), full.height.toFloat())
            val labelFade = (frame.progress / GLYPH_FADE_END).coerceIn(0f, 1f)
            val glyphAlpha = 1f - labelFade
            val blurPx = maxGlyphBlurPx * frame.blurProgress
            val geometry = anchorGeometryProvider()
            val anchorW = geometry.anchorSizePx.width.coerceAtLeast(1)
            val anchorH = geometry.anchorSizePx.height.coerceAtLeast(1)
            val startCx = geometry.anchorOffsetInMenuPx.x + anchorW / 2f
            val startCy = geometry.anchorOffsetInMenuPx.y + anchorH / 2f
            alpha = glyphAlpha
            val glyphScale = lerp(1f, 0.80f, labelFade)
            scaleX = glyphScale
            scaleY = glyphScale
            translationX = frame.centerX - startCx
            translationY = frame.centerY - startCy
            renderEffect = resolveCachedMorphBlurEffect(blurCache, blurPx, glyphAlpha)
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
}

@Composable
private fun LiquidGlassMorphMenuContent(
    expandedState: MutableTransitionState<Boolean>,
    anchorGeometryProvider: () -> LiquidMenuAnchorGeometry,
    triggerIcon: ImageVector,
    triggerIconSize: Dp,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val progressState = rememberMorphProgressState(expandedState = expandedState)
    val density = LocalDensity.current
    val clipPath = remember { Path() }
    val blurCache = remember { arrayOfNulls<BlurEffect>(MAX_CACHED_BLUR_PX + 1) }

    val hBleedPx = with(density) { MENU_HORIZONTAL_BLEED.roundToPx() }
    val vBleedPx = with(density) { MENU_VERTICAL_BLEED.roundToPx() }
    val expandedRadiusPx = with(density) { MENU_EXPANDED_CORNER_RADIUS.toPx() }
    val maxContentBlurPx = with(density) { MENU_CONTENT_BLUR_RADIUS.toPx() }
    val maxGlyphBlurPx = with(density) { MENU_GLYPH_BLUR_RADIUS.toPx() }
    val travelArcPullPx = with(density) { MENU_TRAVEL_ARC_PULL.toPx() }
    val initialAnchorSize = anchorGeometryProvider().anchorSizePx
    val fullSizeRef = remember {
        intArrayOf(
            initialAnchorSize.width.coerceAtLeast(1),
            initialAnchorSize.height.coerceAtLeast(1),
        )
    }
    val fullSizeProvider = remember { { IntSize(fullSizeRef[0], fullSizeRef[1]) } }

    val frameProvider = remember(anchorGeometryProvider, progressState, expandedRadiusPx, travelArcPullPx) {
        { fullW: Float, fullH: Float ->
            computeMorphSurfaceFrame(
                fullWidth = fullW,
                fullHeight = fullH,
                anchorGeometry = anchorGeometryProvider(),
                rawProgress = progressState.value,
                expandedRadiusPx = expandedRadiusPx,
                travelArcPullPx = travelArcPullPx,
            )
        }
    }

    Layout(
        modifier = modifier.graphicsLayer {
            alpha = if (anchorGeometryProvider().resolved) 1f else 0f
        },
        content = {
            LiquidGlassMorphSurface(
                frameProvider = frameProvider,
                fullSizeProvider = fullSizeProvider,
                backdrop = backdrop,
            )
            LiquidGlassMorphTriggerGlyph(
                anchorGeometryProvider = anchorGeometryProvider,
                maxGlyphBlurPx = maxGlyphBlurPx,
                triggerIcon = triggerIcon,
                triggerIconSize = triggerIconSize,
                fullSizeProvider = fullSizeProvider,
                frameProvider = frameProvider,
                blurCache = blurCache,
            )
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
                        val contentAlpha = ((frame.sizeProgress - 0.52f) / 0.44f).coerceIn(0f, 1f)
                        if (contentAlpha <= 0.01f) return@drawWithContent
                        if (frame.progress >= 0.995f && frame.sizeProgress >= 0.995f) {
                            drawContent()
                            return@drawWithContent
                        }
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
                        val fullW = size.width.coerceAtLeast(1f)
                        val fullH = size.height.coerceAtLeast(1f)
                        val frame = frameProvider(fullW, fullH)
                        val geometry = anchorGeometryProvider()
                        val anchorW = geometry.anchorSizePx.width.coerceAtLeast(1)
                        val anchorH = geometry.anchorSizePx.height.coerceAtLeast(1)
                        val minAspectScale = min(anchorW / fullW, anchorH / fullH).coerceIn(0.18f, 1f)
                        val contentAlpha = ((frame.sizeProgress - 0.52f) / 0.44f).coerceIn(0f, 1f)
                        val contentScale = lerp(minAspectScale.coerceAtLeast(0.72f), 1f, contentAlpha)
                        val blurPx = maxContentBlurPx * frame.blurProgress
                        transformOrigin = TransformOrigin.Center
                        alpha = contentAlpha
                        scaleX = contentScale
                        scaleY = contentScale
                        translationX = frame.centerX - fullW / 2f
                        translationY = frame.centerY - fullH / 2f
                        renderEffect = resolveCachedMorphBlurEffect(blurCache, blurPx, contentAlpha)
                    }
                    .padding(vertical = 8.dp),
                content = content,
            )
        },
    ) { measurables, constraints ->
        val geometry = anchorGeometryProvider()
        val anchorW = geometry.anchorSizePx.width.coerceAtLeast(1)
        val anchorH = geometry.anchorSizePx.height.coerceAtLeast(1)
        val menuPlaceable = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val fullW = menuPlaceable.width.coerceAtLeast(anchorW)
        val fullH = menuPlaceable.height.coerceAtLeast(anchorH)
        fullSizeRef[0] = fullW
        fullSizeRef[1] = fullH
        val surfacePlaceable = measurables[0].measure(Constraints.fixed(fullW, fullH))
        val glyphPlaceable = measurables[1].measure(Constraints.fixed(anchorW, anchorH))
        layout(fullW + hBleedPx * 2, fullH + vBleedPx * 2) {
            val placedGeometry = anchorGeometryProvider()
            surfacePlaceable.place(hBleedPx, vBleedPx)
            glyphPlaceable.place(
                hBleedPx + placedGeometry.anchorOffsetInMenuPx.x,
                vBleedPx + placedGeometry.anchorOffsetInMenuPx.y,
            )
            menuPlaceable.place(hBleedPx, vBleedPx)
        }
    }
}
