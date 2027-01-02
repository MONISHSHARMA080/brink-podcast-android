package com.brink.podcast.ui.designsystem.liquid

import android.graphics.BlurMaskFilter
import android.graphics.Paint as FrameworkPaint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import kotlin.math.min
import kotlin.math.roundToInt

internal data class LiquidGlassMenuOverlayEntry(
    val id: Int,
    val dismissOnBackPress: Boolean,
    val dismissOnClickOutside: Boolean,
    val onDismissRequest: () -> Unit,
    val overlayContent: @Composable (
        hostCoordinates: LayoutCoordinates?,
        hostSize: IntSize,
        backdrop: Backdrop?,
    ) -> Unit,
)

@Stable
class LiquidGlassMenuHostState internal constructor() {
    internal var activeEntry by mutableStateOf<LiquidGlassMenuOverlayEntry?>(null)
        private set

    private var nextId = 1

    internal fun allocateId(): Int = nextId++

    internal fun showOrUpdate(entry: LiquidGlassMenuOverlayEntry) {
        activeEntry = entry
    }

    internal fun remove(id: Int) {
        if (activeEntry?.id == id) {
            activeEntry = null
        }
    }
}

@Stable
private class HostBoundsState {
    var coordinates by mutableStateOf<LayoutCoordinates?>(null)
    var size by mutableStateOf(IntSize.Zero)
}

val LocalLiquidGlassMenuHost = compositionLocalOf<LiquidGlassMenuHostState?> { null }

@Composable
fun LiquidGlassMenuHost(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hostState = remember { LiquidGlassMenuHostState() }
    val hostBounds = remember { HostBoundsState() }

    CompositionLocalProvider(LocalLiquidGlassMenuHost provides hostState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    if (!coords.isAttached) return@onGloballyPositioned
                    if (hostBounds.coordinates != coords) {
                        hostBounds.coordinates = coords
                    }
                    if (hostBounds.size != coords.size) {
                        hostBounds.size = coords.size
                    }
                },
        ) {
            content()

            LiquidGlassMenuOverlayLayer(
                hostState = hostState,
                hostBounds = hostBounds,
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun LiquidGlassMenuOverlayLayer(
    hostState: LiquidGlassMenuHostState,
    hostBounds: HostBoundsState,
    backdrop: Backdrop?,
) {
    val entry = hostState.activeEntry ?: return
    BackHandler(enabled = entry.dismissOnBackPress) {
        entry.onDismissRequest()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(96f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(entry.id, entry.dismissOnClickOutside) {
                    detectTapGestures {
                        if (entry.dismissOnClickOutside) {
                            entry.onDismissRequest()
                        }
                    }
                },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
        ) {
            entry.overlayContent(hostBounds.coordinates, hostBounds.size, backdrop)
        }
    }
}

internal fun Rect.toHostIntRect(hostCoordinates: LayoutCoordinates?): IntRect {
    val hostTopLeft = hostCoordinates?.takeIf { it.isAttached }?.localToRoot(Offset.Zero) ?: Offset.Zero
    val left = (this.left - hostTopLeft.x).roundToInt()
    val top = (this.top - hostTopLeft.y).roundToInt()
    val right = (this.right - hostTopLeft.x).roundToInt().coerceAtLeast(left + 1)
    val bottom = (this.bottom - hostTopLeft.y).roundToInt().coerceAtLeast(top + 1)
    return IntRect(
        offset = IntOffset(left, top),
        size = IntSize(right - left, bottom - top),
    )
}

private const val MORPH_BLOOM_THRESHOLD = 0.24f
private const val MORPH_BLOOM_SPAN = 0.76f
private const val LIQUID_SQUASH_X = 0.18f
private const val LIQUID_STRETCH_Y = 0.24f
private const val MENU_OVERSHOOT_EXTENT_FACTOR = 0.36f

internal class AnchorBoundsHolder {
    var rect: Rect = Rect.Zero
}

internal class MorphGeometryHolder(
    var geometry: LiquidMenuAnchorGeometry = LiquidMenuAnchorGeometry(),
)

internal data class LiquidMenuAnchorGeometry(
    val resolved: Boolean = false,
    val anchorSizePx: IntSize = IntSize(1, 1),
    val anchorOffsetInMenuPx: IntOffset = IntOffset.Zero,
    val placedAbove: Boolean = false,
    val rightAligned: Boolean = true,
)

internal data class MorphSurfaceFrame(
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

internal fun computeMorphSurfaceFrame(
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

private const val MORPH_SETTLE_THRESHOLD = 0.995f
private const val EXIT_HANDOFF_FADE_THRESHOLD = 0.018f

internal fun resolveCachedShadowFilter(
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

internal fun shouldClipMorphShaderSurface(frame: MorphSurfaceFrame): Boolean =
    frame.progress < MORPH_SETTLE_THRESHOLD || frame.sizeProgress < MORPH_SETTLE_THRESHOLD

internal fun computeMorphExitHandoffAlpha(
    progress: Float,
    isClosing: Boolean,
): Float = if (isClosing && progress < EXIT_HANDOFF_FADE_THRESHOLD) {
    (progress / EXIT_HANDOFF_FADE_THRESHOLD).coerceIn(0f, 1f)
} else {
    1f
}

internal fun ContentDrawScope.drawMorphShaderClipAndRim(
    frame: MorphSurfaceFrame,
    isDark: Boolean,
    glassiness: Float,
    morphClipPath: Path,
    shadowPaint: FrameworkPaint,
    shadowBlurCache: Array<BlurMaskFilter?>,
    lastShadowBlurPx: IntArray,
) {
    if (!shouldClipMorphShaderSurface(frame)) {
        drawContent()
        return
    }
    val radius = frame.cornerRadiusPx
    val shadowBlurPx = lerp(6.dp.toPx(), (18f * glassiness).dp.toPx(), frame.progress)
    val shadowOffsetYPx = lerp(3.dp.toPx(), 8.dp.toPx(), frame.progress)
    val shadowAlpha = (if (isDark) 0.30f else 0.14f) * glassiness * lerp(0.55f, 1f, frame.progress)
    if (shadowAlpha > 0.005f) {
        val quantizedBlur = shadowBlurPx.roundToInt().coerceIn(1, shadowBlurCache.lastIndex)
        drawIntoCanvas { canvas ->
            shadowPaint.color = android.graphics.Color.argb(
                (shadowAlpha * 255f).toInt().coerceIn(0, 255),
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
    }
    morphClipPath.reset()
    morphClipPath.addRoundRect(
        RoundRect(
            left = frame.left,
            top = frame.top,
            right = frame.left + frame.width,
            bottom = frame.top + frame.height,
            cornerRadius = CornerRadius(radius, radius),
        ),
    )
    clipPath(morphClipPath) {
        this@drawMorphShaderClipAndRim.drawContent()
    }
    val rimBlend = (1f - frame.sizeProgress).coerceIn(0f, 1f)
    if (rimBlend > 0.01f) {
        val topLeft = Offset(frame.left, frame.top)
        val rimBrush = Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.88f * rimBlend * glassiness),
                0.30f to Color.White.copy(alpha = 0.28f * rimBlend * glassiness),
                0.60f to Color.Transparent,
                1.0f to Color.White.copy(alpha = 0.65f * rimBlend * glassiness),
            ),
            start = topLeft,
            end = Offset(frame.left + frame.width, frame.top + frame.height),
        )
        drawRoundRect(
            brush = rimBrush,
            topLeft = topLeft,
            size = Size(frame.width, frame.height),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.15.dp.toPx()),
        )
    }
}
