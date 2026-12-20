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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object NowPlayingTransitionKeys {
    const val PlayerContainer = "now_playing_container"
    const val Artwork = "now_playing_artwork"
}

/**
 * Unified critically-damped spring for both the player container and focal artwork so they
 * travel in lockstep with zero mid-flight drift or bounce jitter.
 */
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
    animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing),
)

val MiniPlayerEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 180, delayMillis = 40, easing = FastOutSlowInEasing),
)

val MiniPlayerExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
)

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
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        if (clipShape != null) {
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
                clipInOverlayDuringTransition = OverlayClip(clipShape),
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
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) return this
    return with(sharedTransitionScope) {
        val sharedState = rememberSharedContentState(key = key)
        if (clipShape != null) {
            this@optionalSharedElement.sharedElement(
                sharedContentState = sharedState,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                placeholderSize = placeholderSize,
                renderInOverlayDuringTransition = renderInOverlayDuringTransition,
                zIndexInOverlay = zIndexInOverlay,
                clipInOverlayDuringTransition = OverlayClip(clipShape),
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
fun rememberTransitionCornerRadius(
    animatedVisibilityScope: AnimatedVisibilityScope?,
    visibleRadius: Dp,
    hiddenRadius: Dp,
    label: String,
): Dp {
    if (animatedVisibilityScope == null) return visibleRadius.coerceAtLeast(0.dp)
    val animatedCorner by animatedVisibilityScope.transition.animateDp(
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
    return animatedCorner.coerceAtLeast(0.dp)
}
