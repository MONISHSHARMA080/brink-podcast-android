package com.brink.podcast.ui.home

import com.brink.podcast.model.Episode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun buildHomeUiStateReturnsFullChronologicalTimelineWithoutDateOrCountCap() {
        val baseEpochMs = 1_765_000_000_000L
        val oneWeekMs = 7L * 24L * 60L * 60L * 1000L
        val episodes = (1..25).map { index ->
            Episode(
                id = "ep-$index",
                podcastId = "podcast-${index % 3}",
                podcastTitle = "Show ${index % 3}",
                title = "Episode $index",
                audioUrl = "https://example.com/ep-$index.mp3",
                publishedEpochMs = baseEpochMs - index * oneWeekMs,
                durationMs = 1_800_000L,
            )
        }.shuffled()

        val state = buildHomeUiState(
            allEpisodes = episodes,
            bookmarks = emptyList(),
            subscribedPodcastIds = setOf("podcast-0", "podcast-1", "podcast-2"),
        )

        assertEquals(25, state.recentReleases.size)
        assertEquals(8, state.upNextCards.size)
        assertEquals("ep-1", state.recentReleases.first().id)
        assertEquals("ep-25", state.recentReleases.last().id)
        for (i in 0 until state.recentReleases.lastIndex) {
            assertTrue(
                state.recentReleases[i].publishedEpochMs >= state.recentReleases[i + 1].publishedEpochMs,
            )
        }
    }

    @Test
    fun buildHomeUiStateFiltersToFollowedPodcastsWhenSubscribedIdsProvided() {
        val followedEpisode = Episode(
            id = "ep-followed",
            podcastId = "pod-followed",
            podcastTitle = "Followed Show",
            title = "Followed Drop",
            audioUrl = "https://example.com/followed.mp3",
            publishedEpochMs = 2_000L,
        )
        val previewOnlyEpisode = Episode(
            id = "ep-unfollowed",
            podcastId = "pod-preview",
            podcastTitle = "Preview Show",
            title = "Unfollowed Drop",
            audioUrl = "https://example.com/unfollowed.mp3",
            publishedEpochMs = 3_000L,
        )

        val state = buildHomeUiState(
            allEpisodes = listOf(previewOnlyEpisode, followedEpisode),
            bookmarks = emptyList(),
            subscribedPodcastIds = setOf("pod-followed"),
        )

        assertEquals(listOf("ep-followed"), state.recentReleases.map { it.id })
        assertEquals(listOf("ep-followed"), state.upNextCards.map { it.id })
    }
}
