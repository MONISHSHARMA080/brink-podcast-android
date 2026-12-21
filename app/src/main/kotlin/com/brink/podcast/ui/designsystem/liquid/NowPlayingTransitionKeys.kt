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
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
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
        stiffness = 380f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingArtworkBoundsTransform: BoundsTransform = NowPlayingBoundsTransform

val NowPlayingEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 220, delayMillis = 50, easing = FastOutSlowInEasing),
)

val NowPlayingExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
)

val MiniPlayerEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
)

val MiniPlayerExitTransition: ExitTransition = fadeOut(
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

@Composable
fun rememberTransitionCornerRadiusState(
    animatedVisibilityScope: AnimatedVisibilityScope?,
    visibleRadius: Dp,
    hiddenRadius: Dp,
    label: String,
): State<Dp> {
    if (animatedVisibilityScope == null) {
        return remember(visibleRadius) { mutableStateOf(visibleRadius.coerceAtLeast(0.dp)) }
    }
    return animatedVisibilityScope.transition.animateDp(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 380f,
            )
        },
        label = label,
    ) { state ->
        when (state) {
            EnterExitState.Visible -> visibleRadius
            EnterExitState.PreEnter, EnterExitState.PostExit -> hiddenRadius
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberDynamicOverlayClip(radiusProvider: () -> Dp): SharedTransitionScope.OverlayClip {
    return remember(radiusProvider) {
        val clipPath = Path()
        object : SharedTransitionScope.OverlayClip {
            override fun getClipPath(
                sharedContentState: SharedTransitionScope.SharedContentState,
                bounds: Rect,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Path {
                val maxRadiusPx = minOf(bounds.width, bounds.height) * 0.5f
                val radiusPx = with(density) { radiusProvider().coerceAtLeast(0.dp).toPx() }
                    .coerceAtMost(maxRadiusPx)
                clipPath.rewind()
                clipPath.addRoundRect(RoundRect(bounds, CornerRadius(radiusPx, radiusPx)))
                return clipPath
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberContainerPillOverlayClip(
    windowHeightPx: Int,
    pillHeight: Dp = 58.dp,
    pillRadius: Dp = 29.dp,
): SharedTransitionScope.OverlayClip {
    return remember(windowHeightPx, pillHeight, pillRadius) {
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
                val smoothFraction = collapseFraction * collapseFraction * (3f - 2f * collapseFraction)
                val maxRadiusPx = minOf(bounds.width, bounds.height) * 0.5f
                val radiusPx = (pillRadiusPx * smoothFraction).coerceAtMost(maxRadiusPx)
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
