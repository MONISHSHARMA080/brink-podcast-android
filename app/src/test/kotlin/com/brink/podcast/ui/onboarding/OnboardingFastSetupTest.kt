package com.brink.podcast.ui.onboarding

import com.brink.podcast.data.repository.subscribeFeedsBatch
import com.brink.podcast.model.Podcast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingFastSetupTest {

    @Test
    fun returnsQuicklyAfterFirstSuccessAndFinishesSlowFeedsInBackground() = runTest {
        val bgScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val completedUrls = mutableListOf<String>()
        val startedAt = currentTime

        val ok = subscribeFeedsBatch(
            feedUrls = listOf("https://fast.example/rss", "https://slow.example/rss"),
            maxWaitMs = 1_200L,
            graceWindowMs = 250L,
            backgroundScope = bgScope,
            subscribeSingle = { url ->
                if (url.contains("fast")) {
                    delay(150L)
                } else {
                    delay(8_000L)
                }
                completedUrls += url
                Result.success(samplePodcast(url))
            },
        )

        val elapsed = currentTime - startedAt
        assertTrue(ok)
        assertTrue(elapsed <= 500L)
        assertEquals(listOf("https://fast.example/rss"), completedUrls)

        advanceTimeBy(8_500L)
        advanceUntilIdle()
        assertEquals(
            setOf("https://fast.example/rss", "https://slow.example/rss"),
            completedUrls.toSet(),
        )
    }

    @Test
    fun proceedsAtMaxWaitWhenAllFeedsAreSlowAndStillSyncsInBackground() = runTest {
        val bgScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val completedUrls = mutableListOf<String>()
        val startedAt = currentTime

        val ok = subscribeFeedsBatch(
            feedUrls = listOf("https://slow1.example/rss", "https://slow2.example/rss"),
            maxWaitMs = 1_200L,
            graceWindowMs = 250L,
            backgroundScope = bgScope,
            subscribeSingle = { url ->
                delay(5_000L)
                completedUrls += url
                Result.success(samplePodcast(url))
            },
        )

        val elapsed = currentTime - startedAt
        assertTrue(ok)
        assertEquals(1_200L, elapsed)
        assertTrue(completedUrls.isEmpty())

        advanceTimeBy(5_000L)
        advanceUntilIdle()
        assertEquals(2, completedUrls.size)
    }

    @Test
    fun returnsFalseImmediatelyWhenAllFeedsFailBeforeTimeout() = runTest {
        val bgScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val startedAt = currentTime

        val ok = subscribeFeedsBatch(
            feedUrls = listOf("https://bad1.example/rss", "https://bad2.example/rss"),
            maxWaitMs = 1_200L,
            graceWindowMs = 250L,
            backgroundScope = bgScope,
            subscribeSingle = {
                delay(100L)
                Result.failure(IllegalStateException("Network offline"))
            },
        )

        val elapsed = currentTime - startedAt
        assertFalse(ok)
        assertEquals(100L, elapsed)
    }

    @Test
    fun returnsFalseForBlankOrEmptyFeeds() = runTest {
        val bgScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val ok = subscribeFeedsBatch(
            feedUrls = listOf("", "   "),
            maxWaitMs = 1_200L,
            graceWindowMs = 250L,
            backgroundScope = bgScope,
            subscribeSingle = { Result.success(samplePodcast(it)) },
        )
        assertFalse(ok)
    }

    private fun samplePodcast(feedUrl: String): Podcast = Podcast(
        id = feedUrl,
        title = "Show",
        author = "Host",
        description = "",
        feedUrl = feedUrl,
        artworkUrl = "",
    )
}
