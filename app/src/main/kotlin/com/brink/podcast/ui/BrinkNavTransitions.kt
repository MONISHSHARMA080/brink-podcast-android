package com.brink.podcast.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import com.brink.podcast.navigation.BrinkRoute

internal object BrinkNavTransitions {
    private const val NAV_SPRING_STIFFNESS = 380f
    private const val DOCK_SPRING_STIFFNESS = 420f
    private const val PARALLAX_NUMERATOR = 3
    private const val PARALLAX_DENOMINATOR = 10
    private const val UNDERLAY_DIM_ALPHA = 0.86f
    private const val PREDICTIVE_POP_DURATION_MS = 320
    private const val TAB_ENTER_DURATION_MS = 160
    private const val TAB_EXIT_DURATION_MS = 120
    private const val HERO_SHARED_EXIT_MS = 140
    private const val HERO_SHARED_POP_EXIT_MS = 150
    private const val SCRIM_ENTER_DURATION_MS = 220
    private const val SCRIM_EXIT_DURATION_MS = 180
    private const val DOCK_FADE_ENTER_MS = 180
    private const val DOCK_FADE_EXIT_MS = 140

    const val PUSH_TARGET_Z_INDEX = 1f
    const val POP_TARGET_Z_INDEX = -1f
    const val TAB_TARGET_Z_INDEX = 0f

    private val NavSlideSpringSpec = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = NAV_SPRING_STIFFNESS,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    )

    private val NavDepthFadeSpringSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = NAV_SPRING_STIFFNESS,
    )

    private val PredictivePopSlideSpec = tween<IntOffset>(
        durationMillis = PREDICTIVE_POP_DURATION_MS,
        easing = LinearEasing,
    )

    private val PredictivePopFadeSpec = tween<Float>(
        durationMillis = PREDICTIVE_POP_DURATION_MS,
        easing = LinearEasing,
    )

    private val DockOverlaySlideSpringSpec = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = DOCK_SPRING_STIFFNESS,
        visibilityThreshold = IntOffset.VisibilityThreshold,
    )

    val DockOverlayEnter: EnterTransition =
        fadeIn(tween(durationMillis = DOCK_FADE_ENTER_MS, easing = FastOutSlowInEasing)) +
            slideInVertically(animationSpec = DockOverlaySlideSpringSpec) { it / 3 }

    val DockOverlayExit: ExitTransition =
        fadeOut(tween(durationMillis = DOCK_FADE_EXIT_MS, easing = FastOutSlowInEasing)) +
            slideOutVertically(animationSpec = DockOverlaySlideSpringSpec) { it / 3 }

    val BottomScrimEnter: EnterTransition =
        fadeIn(tween(durationMillis = SCRIM_ENTER_DURATION_MS, easing = FastOutSlowInEasing))

    val BottomScrimExit: ExitTransition =
        fadeOut(tween(durationMillis = SCRIM_EXIT_DURATION_MS, easing = FastOutSlowInEasing))

    fun isHeroEpisodeTransition(
        initialKey: Any?,
        targetKey: Any?,
    ): Boolean {
        val forwardFromHome = initialKey is BrinkRoute.Home &&
            (targetKey as? BrinkRoute.EpisodeDetail)?.fromHeroCarousel == true
        val popToHome = (initialKey as? BrinkRoute.EpisodeDetail)?.fromHeroCarousel == true &&
            targetKey is BrinkRoute.Home
        return forwardFromHome || popToHome
    }

    fun forward(
        isTabSwitch: Boolean,
        isHeroSharedTransition: Boolean = false,
    ): ContentTransform = when {
        isTabSwitch -> tabSwitch()
        isHeroSharedTransition -> heroSharedForward()
        else -> ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = NavSlideSpringSpec,
                initialOffsetX = { fullWidth -> fullWidth },
            ),
            initialContentExit = slideOutHorizontally(
                animationSpec = NavSlideSpringSpec,
                targetOffsetX = { fullWidth -> parallaxOffset(fullWidth) },
            ) + fadeOut(
                animationSpec = NavDepthFadeSpringSpec,
                targetAlpha = UNDERLAY_DIM_ALPHA,
            ),
            targetContentZIndex = PUSH_TARGET_Z_INDEX,
            sizeTransform = null,
        )
    }

    fun pop(
        isTabSwitch: Boolean,
        isHeroSharedTransition: Boolean = false,
    ): ContentTransform = when {
        isTabSwitch -> tabSwitch()
        isHeroSharedTransition -> heroSharedPop()
        else -> ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = NavSlideSpringSpec,
                initialOffsetX = { fullWidth -> parallaxOffset(fullWidth) },
            ) + fadeIn(
                animationSpec = NavDepthFadeSpringSpec,
                initialAlpha = UNDERLAY_DIM_ALPHA,
            ),
            initialContentExit = slideOutHorizontally(
                animationSpec = NavSlideSpringSpec,
                targetOffsetX = { fullWidth -> fullWidth },
            ),
            targetContentZIndex = POP_TARGET_Z_INDEX,
            sizeTransform = null,
        )
    }

    fun predictivePop(
        isTabSwitch: Boolean,
        isHeroSharedTransition: Boolean = false,
    ): ContentTransform = when {
        isTabSwitch -> tabSwitch()
        isHeroSharedTransition -> heroSharedPop()
        else -> ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = PredictivePopSlideSpec,
                initialOffsetX = { fullWidth -> parallaxOffset(fullWidth) },
            ) + fadeIn(
                animationSpec = PredictivePopFadeSpec,
                initialAlpha = UNDERLAY_DIM_ALPHA,
            ),
            initialContentExit = slideOutHorizontally(
                animationSpec = PredictivePopSlideSpec,
                targetOffsetX = { fullWidth -> fullWidth },
            ),
            targetContentZIndex = POP_TARGET_Z_INDEX,
            sizeTransform = null,
        )
    }

    fun isPredictivePopTabSwitch(activeBackStackSize: Int): Boolean = activeBackStackSize <= 1

    private fun heroSharedForward(): ContentTransform = ContentTransform(
        targetContentEnter = EnterTransition.None,
        initialContentExit = fadeOut(
            animationSpec = tween(
                durationMillis = HERO_SHARED_EXIT_MS,
                easing = FastOutSlowInEasing,
            ),
        ),
        targetContentZIndex = PUSH_TARGET_Z_INDEX,
        sizeTransform = null,
    )

    private fun heroSharedPop(): ContentTransform = ContentTransform(
        targetContentEnter = EnterTransition.None,
        initialContentExit = fadeOut(
            animationSpec = tween(
                durationMillis = HERO_SHARED_POP_EXIT_MS,
                easing = FastOutSlowInEasing,
            ),
        ),
        targetContentZIndex = POP_TARGET_Z_INDEX,
        sizeTransform = null,
    )

    private fun tabSwitch(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(
            animationSpec = tween(durationMillis = TAB_ENTER_DURATION_MS, easing = FastOutSlowInEasing),
        ),
        initialContentExit = fadeOut(
            animationSpec = tween(durationMillis = TAB_EXIT_DURATION_MS, easing = FastOutSlowInEasing),
        ),
        targetContentZIndex = TAB_TARGET_Z_INDEX,
        sizeTransform = null,
    )

    private fun parallaxOffset(fullWidth: Int): Int =
        -(fullWidth * PARALLAX_NUMERATOR) / PARALLAX_DENOMINATOR
}
