package com.brink.podcast.analytics

import android.app.Application
import com.brink.podcast.BuildConfig
import com.brink.podcast.model.AppScope
import com.posthog.PostHog
import com.posthog.PostHogFeatureFlagsCallback
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

enum class OnboardingTopicsVariant(val id: Int) {
    SHINGLE_RIBBON(0),
    RIGHT_STACK_FILMSTRIP(1),
    ;

    companion object {
        const val FEATURE_FLAG_KEY = "onboarding-topics-layout"
        val FALLBACK: OnboardingTopicsVariant = SHINGLE_RIBBON

        fun fromFlagValue(rawValue: Any?): OnboardingTopicsVariant? {
            val parsedId = when (rawValue) {
                is Number -> rawValue.toInt()
                is String -> rawValue.trim().toIntOrNull()
                else -> null
            } ?: return null
            return entries.firstOrNull { it.id == parsedId }
        }
    }
}

data class OnboardingExperimentAssignment(
    val variant: OnboardingTopicsVariant = OnboardingTopicsVariant.FALLBACK,
    val enrolled: Boolean = false,
)

interface OnboardingAnalytics {
    fun initialize()

    fun resolveTopicsVariant(emitFlagCalled: Boolean = false): OnboardingExperimentAssignment

    fun registerFeatureFlagsListener(onFlagsLoaded: () -> Unit)

    fun recordTopicsOutcome(
        assignment: OnboardingExperimentAssignment,
        action: String,
        selectedTopicIds: Set<String>,
    )
}

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class PostHogOnboardingAnalytics(
    private val application: Application,
) : OnboardingAnalytics {

    private var initialized = false

    override fun initialize() {
        val apiKey = BuildConfig.POSTHOG_API_KEY.trim()
        if (apiKey.isEmpty() || initialized) {
            return
        }
        val host = BuildConfig.POSTHOG_HOST.trim().ifEmpty { DEFAULT_POSTHOG_HOST }
        val config = PostHogAndroidConfig(
            projectToken = apiKey,
            host = host,
        ).apply {
            captureApplicationLifecycleEvents = false
            captureDeepLinks = false
            captureScreenViews = false
            preloadFeatureFlags = true
        }
        PostHogAndroid.setup(application, config)
        initialized = true
    }

    override fun resolveTopicsVariant(emitFlagCalled: Boolean): OnboardingExperimentAssignment {
        if (!initialized) {
            return OnboardingExperimentAssignment()
        }
        val rawFlag = PostHog.getFeatureFlag(
            key = OnboardingTopicsVariant.FEATURE_FLAG_KEY,
            sendFeatureFlagEvent = emitFlagCalled,
        )
        val matched = OnboardingTopicsVariant.fromFlagValue(rawFlag)
        return if (matched != null) {
            OnboardingExperimentAssignment(
                variant = matched,
                enrolled = true,
            )
        } else {
            OnboardingExperimentAssignment()
        }
    }

    override fun registerFeatureFlagsListener(onFlagsLoaded: () -> Unit) {
        if (!initialized) {
            return
        }
        val alreadyLoaded = PostHog.getFeatureFlag(
            key = OnboardingTopicsVariant.FEATURE_FLAG_KEY,
            sendFeatureFlagEvent = false,
        ) != null
        if (alreadyLoaded) {
            return
        }
        PostHog.reloadFeatureFlags(PostHogFeatureFlagsCallback { onFlagsLoaded() })
    }

    override fun recordTopicsOutcome(
        assignment: OnboardingExperimentAssignment,
        action: String,
        selectedTopicIds: Set<String>,
    ) {
        if (!initialized || !assignment.enrolled) {
            return
        }
        PostHog.capture(
            event = EVENT_TOPICS_OUTCOME,
            properties = mapOf(
                PROP_FLAG_KEY to OnboardingTopicsVariant.FEATURE_FLAG_KEY,
                PROP_VARIANT to assignment.variant.id,
                PROP_ACTION to action,
                PROP_SELECTED_COUNT to selectedTopicIds.size,
                PROP_SELECTED_TOPICS to selectedTopicIds.sorted(),
            ),
        )
    }

    private companion object {
        const val DEFAULT_POSTHOG_HOST = "https://us.i.posthog.com"
        const val EVENT_TOPICS_OUTCOME = "onboarding_topics_outcome"
        const val PROP_FLAG_KEY = "feature_flag_key"
        const val PROP_VARIANT = "variant"
        const val PROP_ACTION = "action"
        const val PROP_SELECTED_COUNT = "selected_count"
        const val PROP_SELECTED_TOPICS = "selected_topics"
    }
}
