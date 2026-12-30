package com.brink.podcast.ui.onboarding

import com.brink.podcast.analytics.OnboardingAnalytics
import com.brink.podcast.analytics.OnboardingExperimentAssignment
import com.brink.podcast.analytics.OnboardingTopicsVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun fakeAnalyticsRecordsOnlyWhenEnrolled() {
        val analytics = FakeOnboardingAnalytics(
            assignment = OnboardingExperimentAssignment(
                variant = OnboardingTopicsVariant.RIGHT_STACK_FILMSTRIP,
                enrolled = true,
            ),
        )
        val resolved = analytics.resolveTopicsVariant(emitFlagCalled = true)
        analytics.recordTopicsOutcome(resolved, "continue", setOf("tech", "news"))

        assertTrue(resolved.enrolled)
        assertEquals(1, resolved.variant.id)
        assertEquals(1, analytics.outcomes.size)
        assertEquals("continue", analytics.outcomes.first().action)
        assertEquals(setOf("tech", "news"), analytics.outcomes.first().selectedTopicIds)
    }

    @Test
    fun fakeAnalyticsSkipsRecordingWhenFallbackUnenrolled() {
        val analytics = FakeOnboardingAnalytics(
            assignment = OnboardingExperimentAssignment(
                variant = OnboardingTopicsVariant.FALLBACK,
                enrolled = false,
            ),
        )
        val resolved = analytics.resolveTopicsVariant(emitFlagCalled = true)
        analytics.recordTopicsOutcome(resolved, "continue", setOf("tech"))

        assertEquals(OnboardingTopicsVariant.SHINGLE_RIBBON, resolved.variant)
        assertFalse(resolved.enrolled)
        assertTrue(analytics.outcomes.isEmpty())
    }

    private data class RecordedOutcome(
        val variant: OnboardingTopicsVariant,
        val action: String,
        val selectedTopicIds: Set<String>,
    )

    private class FakeOnboardingAnalytics(
        private var assignment: OnboardingExperimentAssignment,
    ) : OnboardingAnalytics {
        val outcomes = mutableListOf<RecordedOutcome>()

        override fun initialize() = Unit

        override fun resolveTopicsVariant(emitFlagCalled: Boolean): OnboardingExperimentAssignment = assignment

        override fun registerFeatureFlagsListener(onFlagsLoaded: () -> Unit) = Unit

        override fun recordTopicsOutcome(
            assignment: OnboardingExperimentAssignment,
            action: String,
            selectedTopicIds: Set<String>,
        ) {
            if (assignment.enrolled) {
                outcomes += RecordedOutcome(assignment.variant, action, selectedTopicIds)
            }
        }
    }
}
