package com.brink.podcast.ui.onboarding

import com.brink.podcast.analytics.OnboardingExperimentAssignment
import com.brink.podcast.analytics.OnboardingTopicsVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingExperimentTest {

    @Test
    fun fromFlagValueMapsTwoIntValuesAndReturnsNullOtherwise() {
        assertEquals(
            OnboardingTopicsVariant.SHINGLE_RIBBON,
            OnboardingTopicsVariant.fromFlagValue(0),
        )
        assertEquals(
            OnboardingTopicsVariant.SHINGLE_RIBBON,
            OnboardingTopicsVariant.fromFlagValue("0"),
        )
        assertEquals(
            OnboardingTopicsVariant.RIGHT_STACK_FILMSTRIP,
            OnboardingTopicsVariant.fromFlagValue(1),
        )
        assertEquals(
            OnboardingTopicsVariant.RIGHT_STACK_FILMSTRIP,
            OnboardingTopicsVariant.fromFlagValue("1"),
        )
        assertNull(OnboardingTopicsVariant.fromFlagValue(null))
        assertNull(OnboardingTopicsVariant.fromFlagValue(2))
        assertNull(OnboardingTopicsVariant.fromFlagValue("shingle_ribbon"))
        assertNull(OnboardingTopicsVariant.fromFlagValue(true))
    }

    @Test
    fun fallbackAssignmentDefaultsToShingleRibbonZeroAndIsNotEnrolled() {
        val fallback = OnboardingExperimentAssignment()
        assertEquals(OnboardingTopicsVariant.SHINGLE_RIBBON, fallback.variant)
        assertEquals(0, fallback.variant.id)
        assertFalse(fallback.enrolled)
    }
}
