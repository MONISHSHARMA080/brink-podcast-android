package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.approachLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

object NowPlayingTransitionKeys {
    const val PlayerContainer = "now_playing_container"
    const val Artwork = "now_playing_artwork"
}

@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 450f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingArtworkBoundsTransform: BoundsTransform = NowPlayingBoundsTransform

val NowPlayingEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
)

val NowPlayingExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 130, delayMillis = 110, easing = FastOutSlowInEasing),
)

val MiniPlayerEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
)

val MiniPlayerExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 100, delayMillis = 70, easing = FastOutSlowInEasing),
)

val DockEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 180, delayMillis = 50, easing = FastOutSlowInEasing),
)

val DockExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
)

@OptIn(ExperimentalSharedTransitionApi::class)
fun isPlayerSharedTransitionActive(
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Boolean {
    if (sharedTransitionScope?.isTransitionActive == true) return true
    val transition = animatedVisibilityScope?.transition ?: return false
    return transition.isRunning ||
        transition.currentState != EnterExitState.Visible ||
        transition.targetState != EnterExitState.Visible
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSkipToLookaheadSize(
    sharedTransitionScope: SharedTransitionScope?,
): Modifier {
    if (sharedTransitionScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalSkipToLookaheadSize.skipToLookaheadSize()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.scaleLookaheadSurfaceToFillBounds(
    sharedTransitionScope: SharedTransitionScope?,
): Modifier {
    if (sharedTransitionScope == null) return this
    return this.approachLayout(
        isMeasurementApproachInProgress = { sharedTransitionScope.isTransitionActive },
    ) { measurable, constraints ->
        val lookaheadW = lookaheadSize.width
        val lookaheadH = lookaheadSize.height
        if (lookaheadW <= 0 || lookaheadH <= 0) {
            val fallback = measurable.measure(constraints)
            return@approachLayout layout(fallback.width, fallback.height) {
                fallback.place(0, 0)
            }
        }
        val placeable = measurable.measure(Constraints.fixed(lookaheadW, lookaheadH))
        val targetW = if (constraints.hasBoundedWidth) {
            constraints.maxWidth.coerceAtLeast(lookaheadW)
        } else {
            lookaheadW
        }
        val targetH = if (constraints.hasBoundedHeight) {
            constraints.maxHeight.coerceAtLeast(lookaheadH)
        } else {
            lookaheadH
        }
        val needsScale = targetW != lookaheadW || targetH != lookaheadH
        layout(targetW, targetH) {
            val dx = (targetW - lookaheadW) / 2
            val dy = (targetH - lookaheadH) / 2
            if (needsScale) {
                val uniformScale = maxOf(
                    targetW.toFloat() / lookaheadW.toFloat(),
                    targetH.toFloat() / lookaheadH.toFloat(),
                )
                placeable.placeWithLayer(dx, dy) {
                    scaleX = uniformScale
                    scaleY = uniformScale
                }
            } else {
                placeable.place(dx, dy)
            }
        }
    }
}

fun Modifier.artworkAdaptiveCornerClip(
    expandedWidth: Dp,
    expandedRadius: Dp,
    collapsedWidth: Dp = 40.dp,
    collapsedRadius: Dp = 12.dp,
    restingCollapsedShape: Shape? = null,
    restingExpandedShape: Shape? = null,
): Modifier = graphicsLayer {
    val collapsedWidthPx = collapsedWidth.toPx().coerceAtLeast(1f)
    val expandedWidthPx = expandedWidth.toPx().coerceAtLeast(collapsedWidthPx + 1f)
    val collapsedRadiusPx = collapsedRadius.toPx().coerceAtLeast(0f)
    val expandedRadiusPx = expandedRadius.toPx().coerceAtLeast(0f)
    val expandFraction = ((size.width - collapsedWidthPx) / (expandedWidthPx - collapsedWidthPx))
        .coerceIn(0f, 1f)
    val maxRadiusPx = minOf(size.width, size.height) * 0.5f
    val radiusPx = (collapsedRadiusPx + (expandedRadiusPx - collapsedRadiusPx) * expandFraction)
        .coerceIn(0f, maxRadiusPx)
    if (radiusPx <= 0.5f) {
        shape = RectangleShape
        clip = false
    } else {
        shape = when {
            expandFraction <= 0.001f && restingCollapsedShape != null -> restingCollapsedShape
            expandFraction >= 0.999f && restingExpandedShape != null -> restingExpandedShape
            else -> RoundedCornerShape(radiusPx)
        }
        clip = true
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedBounds(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = NowPlayingBoundsTransform,
    enter: EnterTransition = NowPlayingEnterTransition,
    exit: ExitTransition = NowPlayingExitTransition,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
    placeholderSize: SharedTransitionScope.PlaceholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
    renderInOverlayDuringTransition: Boolean = true,
    zIndexInOverlay: Float = 0f,
    clipShape: Shape? = null,
    overlayClip: SharedTransitionScope.OverlayClip? = null,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        val resolvedClip = overlayClip ?: clipShape?.let { OverlayClip(it) }
        if (resolvedClip != null) {
            this@optionalSharedBounds.sharedBounds(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                enter = enter,
                exit = exit,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                placeholderSize = placeholderSize,
                renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                zIndexInOverlay = zIndexInOverlay,
                clipInOverlayDuringTransition = resolvedClip,
            )
        } else {
            this@optionalSharedBounds.sharedBounds(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                enter = enter,
                exit = exit,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                placeholderSize = placeholderSize,
                renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                zIndexInOverlay = zIndexInOverlay,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedElement(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = NowPlayingArtworkBoundsTransform,
    placeholderSize: SharedTransitionScope.PlaceholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
    renderInOverlayDuringTransition: Boolean = true,
    zIndexInOverlay: Float = 0f,
    clipShape: Shape? = null,
    overlayClip: SharedTransitionScope.OverlayClip? = null,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        val resolvedClip = overlayClip ?: clipShape?.let { OverlayClip(it) }
        if (resolvedClip != null) {
            this@optionalSharedElement.sharedElement(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                placeholderSize = placeholderSize,
                renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                zIndexInOverlay = zIndexInOverlay,
                clipInOverlayDuringTransition = resolvedClip,
            )
        } else {
            this@optionalSharedElement.sharedElement(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                placeholderSize = placeholderSize,
                renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                zIndexInOverlay = zIndexInOverlay,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberContainerPillOverlayClip(
    windowHeightPx: Int,
    pillHeight: Dp = 58.dp,
    pillRadius: Dp = 29.dp,
    minCornerRadiusPxProvider: () -> Float = { 0f },
): SharedTransitionScope.OverlayClip {
    return remember(windowHeightPx, pillHeight, pillRadius, minCornerRadiusPxProvider) {
        val clipPath = Path()
        object : SharedTransitionScope.OverlayClip {
            override fun getClipPath(
                sharedContentState: SharedTransitionScope.SharedContentState,
                bounds: Rect,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Path {
                val pillHeightPx = with(density) { pillHeight.toPx() }.coerceAtLeast(1f)
                val pillRadiusPx = with(density) { pillRadius.toPx() }.coerceAtLeast(0f)
                val fullHeightPx = windowHeightPx.toFloat()
                    .takeIf { it > pillHeightPx + 1f }
                    ?: (pillHeightPx * 10f)
                val collapseFraction = ((fullHeightPx - bounds.height) / (fullHeightPx - pillHeightPx))
                    .coerceIn(0f, 1f)
                val inverse = 1f - collapseFraction
                val easedFraction = 1f - inverse * inverse * inverse
                val minRadiusPx = minCornerRadiusPxProvider().coerceIn(0f, pillRadiusPx)
                val maxRadiusPx = minOf(bounds.width, bounds.height) * 0.5f
                val radiusPx = (minRadiusPx + (pillRadiusPx - minRadiusPx) * easedFraction)
                    .coerceIn(0f, maxRadiusPx)
                clipPath.rewind()
                clipPath.addRoundRect(RoundRect(bounds, CornerRadius(radiusPx, radiusPx)))
                return clipPath
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberArtworkCornerOverlayClip(
    expandedWidth: Dp,
    expandedRadius: Dp,
    collapsedWidth: Dp = 40.dp,
    collapsedRadius: Dp = 12.dp,
): SharedTransitionScope.OverlayClip {
    return remember(expandedWidth, expandedRadius, collapsedWidth, collapsedRadius) {
        val clipPath = Path()
        object : SharedTransitionScope.OverlayClip {
            override fun getClipPath(
                sharedContentState: SharedTransitionScope.SharedContentState,
                bounds: Rect,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Path {
                val collapsedWidthPx = with(density) { collapsedWidth.toPx() }.coerceAtLeast(1f)
                val expandedWidthPx = with(density) { expandedWidth.toPx() }
                    .coerceAtLeast(collapsedWidthPx + 1f)
                val collapsedRadiusPx = with(density) { collapsedRadius.toPx() }.coerceAtLeast(0f)
                val expandedRadiusPx = with(density) { expandedRadius.toPx() }.coerceAtLeast(0f)
                val expandFraction = ((bounds.width - collapsedWidthPx) / (expandedWidthPx - collapsedWidthPx))
                    .coerceIn(0f, 1f)
                val maxRadiusPx = minOf(bounds.width, bounds.height) * 0.5f
                val radiusPx = (collapsedRadiusPx + (expandedRadiusPx - collapsedRadiusPx) * expandFraction)
                    .coerceIn(0f, maxRadiusPx)
                clipPath.rewind()
                clipPath.addRoundRect(RoundRect(bounds, CornerRadius(radiusPx, radiusPx)))
                return clipPath
            }
        }
    }
}
