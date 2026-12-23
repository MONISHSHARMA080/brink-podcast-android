package com.brink.podcast.ui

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
}
