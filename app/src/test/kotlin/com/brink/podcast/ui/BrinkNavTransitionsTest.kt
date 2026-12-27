package com.brink.podcast.ui

import com.brink.podcast.navigation.BrinkRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrinkNavTransitionsTest {

    @Test
    fun forwardStackPushPlacesIncomingScreenAboveOutgoingWithoutSizeTransform() {
        val transform = BrinkNavTransitions.forward(isTabSwitch = false)
        assertEquals(BrinkNavTransitions.PUSH_TARGET_Z_INDEX, transform.targetContentZIndex, 0f)
        assertTrue(transform.targetContentZIndex > 0f)
        assertNull(transform.sizeTransform)
    }

    @Test
    fun popStackTransitionKeepsExitingScreenAboveReturningScreenWithoutSizeTransform() {
        val transform = BrinkNavTransitions.pop(isTabSwitch = false)
        assertEquals(BrinkNavTransitions.POP_TARGET_Z_INDEX, transform.targetContentZIndex, 0f)
        assertTrue(transform.targetContentZIndex < 0f)
        assertNull(transform.sizeTransform)
    }

    @Test
    fun predictivePopKeepsExitingScreenAboveReturningScreenWithoutSizeTransform() {
        val transform = BrinkNavTransitions.predictivePop(isTabSwitch = false)
        assertEquals(BrinkNavTransitions.POP_TARGET_Z_INDEX, transform.targetContentZIndex, 0f)
        assertTrue(transform.targetContentZIndex < 0f)
        assertNull(transform.sizeTransform)
    }

    @Test
    fun tabSwitchTransitionsUseNeutralZIndexAndNoSizeTransform() {
        val forwardTab = BrinkNavTransitions.forward(isTabSwitch = true)
        val popTab = BrinkNavTransitions.pop(isTabSwitch = true)
        val predictiveTab = BrinkNavTransitions.predictivePop(isTabSwitch = true)

        assertEquals(BrinkNavTransitions.TAB_TARGET_Z_INDEX, forwardTab.targetContentZIndex, 0f)
        assertEquals(BrinkNavTransitions.TAB_TARGET_Z_INDEX, popTab.targetContentZIndex, 0f)
        assertEquals(BrinkNavTransitions.TAB_TARGET_Z_INDEX, predictiveTab.targetContentZIndex, 0f)
        assertNull(forwardTab.sizeTransform)
        assertNull(popTab.sizeTransform)
        assertNull(predictiveTab.sizeTransform)
    }

    @Test
    fun predictivePopDetectsTabSwitchOnlyAtRootBackStackDepth() {
        assertTrue(BrinkNavTransitions.isPredictivePopTabSwitch(activeBackStackSize = 0))
        assertTrue(BrinkNavTransitions.isPredictivePopTabSwitch(activeBackStackSize = 1))
        assertFalse(BrinkNavTransitions.isPredictivePopTabSwitch(activeBackStackSize = 2))
        assertFalse(BrinkNavTransitions.isPredictivePopTabSwitch(activeBackStackSize = 4))
    }

    @Test
    fun heroEpisodeTransitionMatchesHomeAndHeroCarouselDetailOnly() {
        val heroDetail = BrinkRoute.EpisodeDetail(episodeId = "ep-1", fromHeroCarousel = true)
        val standardDetail = BrinkRoute.EpisodeDetail(episodeId = "ep-1", fromHeroCarousel = false)

        assertTrue(BrinkNavTransitions.isHeroEpisodeTransition(BrinkRoute.Home, heroDetail))
        assertTrue(BrinkNavTransitions.isHeroEpisodeTransition(heroDetail, BrinkRoute.Home))
        assertFalse(BrinkNavTransitions.isHeroEpisodeTransition(BrinkRoute.Home, standardDetail))
        assertFalse(BrinkNavTransitions.isHeroEpisodeTransition(standardDetail, BrinkRoute.Home))
        assertFalse(BrinkNavTransitions.isHeroEpisodeTransition(BrinkRoute.Library, heroDetail))
        assertFalse(BrinkNavTransitions.isHeroEpisodeTransition(BrinkRoute.Home, BrinkRoute.PodcastDetail("pod-1")))
    }

    @Test
    fun heroSharedTransitionsPreserveZIndexAndNullSizeTransform() {
        val forward = BrinkNavTransitions.forward(isTabSwitch = false, isHeroSharedTransition = true)
        val pop = BrinkNavTransitions.pop(isTabSwitch = false, isHeroSharedTransition = true)
        val predictivePop = BrinkNavTransitions.predictivePop(isTabSwitch = false, isHeroSharedTransition = true)

        assertEquals(BrinkNavTransitions.PUSH_TARGET_Z_INDEX, forward.targetContentZIndex, 0f)
        assertEquals(BrinkNavTransitions.POP_TARGET_Z_INDEX, pop.targetContentZIndex, 0f)
        assertEquals(BrinkNavTransitions.POP_TARGET_Z_INDEX, predictivePop.targetContentZIndex, 0f)
        assertNull(forward.sizeTransform)
        assertNull(pop.sizeTransform)
        assertNull(predictivePop.sizeTransform)
    }
}
