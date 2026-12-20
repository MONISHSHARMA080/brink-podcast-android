package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale

object NowPlayingTransitionKeys {
    const val PlayerContainer = "now_playing_container"
    const val Artwork = "now_playing_artwork"
}

/**
 * Near-critically damped container bounds spring tuned for silky iOS-style expansion/collapse
 * between the floating mini-player pill and full-screen Now Playing sheet with zero bounce jitter.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.92f,
        stiffness = 320f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

/**
 * Slightly more responsive bounds spring for the focal artwork so it glides cleanly above
 * the morphing container (`zIndexInOverlay = 2f` over `1f`) without overshoot or flicker.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val NowPlayingArtworkBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.90f,
        stiffness = 340f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

val NowPlayingEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
)

val NowPlayingExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
)

val MiniPlayerEnterTransition: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
)

val MiniPlayerExitTransition: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.optionalSharedBounds(
    key: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    boundsTransform: BoundsTransform = NowPlayingBoundsTransform,
    enter: EnterTransition = NowPlayingEnterTransition,
    exit: ExitTransition = NowPlayingExitTransition,
    resizeMode: SharedTransitionScope.ResizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center,
    ),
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
