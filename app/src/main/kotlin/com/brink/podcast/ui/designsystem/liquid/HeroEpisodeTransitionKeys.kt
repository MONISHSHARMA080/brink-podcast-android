package com.brink.podcast.ui.designsystem.liquid

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object HeroEpisodeTransitionKeys {
    fun container(episodeId: String): String = "hero_episode_container_$episodeId"

    fun artwork(episodeId: String): String = "hero_episode_artwork_$episodeId"

    fun title(episodeId: String): String = "hero_episode_title_$episodeId"

    fun podcastTitle(episodeId: String): String = "hero_episode_podcast_title_$episodeId"
}

val HeroStageBottomCornerRadius: Dp = 28.dp

fun heroEpisodeTitleStyle(
    textAlign: TextAlign = TextAlign.Start,
    shadow: Shadow? = null,
): TextStyle = TextStyle(
    fontSize = 24.sp,
    lineHeight = 29.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.4).sp,
    textAlign = textAlign,
    shadow = shadow,
)

private val HeroExpandEasing = CubicBezierEasing(0.18f, 0.92f, 0.28f, 1.0f)

fun computeHeroStageHeight(
    windowWidth: Dp,
    windowHeight: Dp,
    artworkTop: Dp,
): Dp {
    val minStageHeight = minOf(560.dp, windowHeight * 0.85f)
    return (artworkTop + windowWidth + 188.dp)
        .coerceIn(minStageHeight, (windowHeight * 0.78f).coerceAtLeast(minStageHeight))
}

@OptIn(ExperimentalSharedTransitionApi::class)
val HeroEpisodeBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = 300,
        easing = HeroExpandEasing,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
val HeroPodcastTitleBoundsTransform: BoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = 120,
        easing = HeroExpandEasing,
    )
}

val HeroEpisodeContainerEnter: EnterTransition = EnterTransition.None

val HeroEpisodeContainerExit: ExitTransition = ExitTransition.None

val HeroEpisodeTextEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
    initialAlpha = 0.85f,
)

val HeroEpisodeTextExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
)

val HeroPodcastTitleEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 110, delayMillis = 130, easing = FastOutSlowInEasing),
)

val HeroPodcastTitleExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 28, easing = FastOutSlowInEasing),
)

val HeroStageOverlayEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 150, delayMillis = 55, easing = FastOutSlowInEasing),
)

val HeroStageOverlayExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 115, easing = FastOutSlowInEasing),
)

val HeroHomeFeedEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 150, delayMillis = 135, easing = FastOutSlowInEasing),
)

val HeroHomeFeedExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
)

val HeroEpisodeDetailChromeEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 150, delayMillis = 55, easing = FastOutSlowInEasing),
)

val HeroEpisodeDetailChromeExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
)

val HeroEpisodeDetailBodyEnter: EnterTransition = fadeIn(
    animationSpec = tween(durationMillis = 155, delayMillis = 65, easing = FastOutSlowInEasing),
) + slideInVertically(
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 420f,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    ),
    initialOffsetY = { fullHeight -> (fullHeight / 16).coerceAtMost(24) },
)

val HeroEpisodeDetailBodyExit: ExitTransition = fadeOut(
    animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing),
)

@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.optionalRenderInSharedOverlay(
    sharedTransitionScope: SharedTransitionScope?,
    zIndexInOverlay: Float = 0f,
    enabled: Boolean = true,
): Modifier {
    if (!enabled || sharedTransitionScope == null) return this
    return with(sharedTransitionScope) {
        this@optionalRenderInSharedOverlay.renderInSharedTransitionScopeOverlay(
            zIndexInOverlay = zIndexInOverlay,
        )
    }
}

fun Modifier.optionalAnimateEnterExit(
    animatedVisibilityScope: AnimatedVisibilityScope?,
    enter: EnterTransition,
    exit: ExitTransition,
    enabled: Boolean = true,
): Modifier {
    if (!enabled || animatedVisibilityScope == null) return this
    return with(animatedVisibilityScope) {
        this@optionalAnimateEnterExit.animateEnterExit(
            enter = enter,
            exit = exit,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun rememberHeroContainerOverlayClip(
    collapsedHeightPx: Float,
    expandedHeightPx: Float,
    collapsedBottomRadius: Dp = HeroStageBottomCornerRadius,
): SharedTransitionScope.OverlayClip {
    return remember(collapsedHeightPx, expandedHeightPx, collapsedBottomRadius) {
        val clipPath = Path()
        object : SharedTransitionScope.OverlayClip {
            override fun getClipPath(
                sharedContentState: SharedTransitionScope.SharedContentState,
                bounds: Rect,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Path {
                val bottomRadiusPx = with(density) { collapsedBottomRadius.toPx() }.coerceAtLeast(0f)
                val spanPx = (expandedHeightPx - collapsedHeightPx).coerceAtLeast(1f)
                val collapseFraction = ((expandedHeightPx - bounds.height) / spanPx).coerceIn(0f, 1f)
                val adjustedCollapse = (collapseFraction * 1.25f - 0.25f).coerceIn(0f, 1f)
                val eased = adjustedCollapse * adjustedCollapse * (3f - 2f * adjustedCollapse)
                val maxRadiusPx = minOf(bounds.width, bounds.height) * 0.5f
                val radiusPx = (bottomRadiusPx * eased).coerceIn(0f, maxRadiusPx)
                clipPath.rewind()
                clipPath.addRoundRect(
                    RoundRect(
                        left = bounds.left,
                        top = bounds.top,
                        right = bounds.right,
                        bottom = bounds.bottom,
                        topLeftCornerRadius = CornerRadius.Zero,
                        topRightCornerRadius = CornerRadius.Zero,
                        bottomRightCornerRadius = CornerRadius(radiusPx, radiusPx),
                        bottomLeftCornerRadius = CornerRadius(radiusPx, radiusPx),
                    ),
                )
                return clipPath
            }
        }
    }
}
