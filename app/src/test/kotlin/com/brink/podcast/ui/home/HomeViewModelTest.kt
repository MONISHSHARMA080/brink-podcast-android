package com.brink.podcast.ui.home

import com.brink.podcast.model.Episode
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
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

    @Test
    fun buildHomeUiStateGroupsReleasesByTodayYesterdayWeekdayAndDate() {
        val today = LocalDate.of(2026, 12, 28)
        val utc = ZoneOffset.UTC
        fun epochAt(date: LocalDate, hour: Int): Long =
            date.atTime(hour, 0).toInstant(utc).toEpochMilli()

        val episodes = listOf(
            sampleEpisode("ep-today-1", epochAt(today, 14)),
            sampleEpisode("ep-today-2", epochAt(today, 9)),
            sampleEpisode("ep-yesterday", epochAt(today.minusDays(1), 18)),
            sampleEpisode("ep-thursday", epochAt(LocalDate.of(2026, 12, 24), 21)),
            sampleEpisode("ep-prev-week", epochAt(LocalDate.of(2026, 12, 21), 21)),
            sampleEpisode("ep-prev-year", epochAt(LocalDate.of(2025, 12, 21), 12)),
        )

        val state = buildHomeUiState(
            allEpisodes = episodes.shuffled(),
            bookmarks = emptyList(),
            today = today,
            zoneId = utc,
            locale = Locale.US,
        )

        assertEquals(
            listOf("Today", "Yesterday", "Thursday", "Mon, 21 Dec", "Sun, 21 Dec 2025"),
            state.recentReleaseGroups.map { it.label },
        )
        assertEquals(
            listOf("ep-today-1", "ep-today-2"),
            state.recentReleaseGroups[0].episodes.map { it.id },
        )
        assertEquals(
            listOf("ep-yesterday"),
            state.recentReleaseGroups[1].episodes.map { it.id },
        )
        assertEquals(
            listOf("ep-thursday"),
            state.recentReleaseGroups[2].episodes.map { it.id },
        )
        assertEquals(
            listOf("ep-prev-week"),
            state.recentReleaseGroups[3].episodes.map { it.id },
        )
        assertEquals(
            listOf("ep-prev-year"),
            state.recentReleaseGroups[4].episodes.map { it.id },
        )
    }

    @Test
    fun buildHomeUiStateSeparatesNewDropsCarouselFromContinueListening() {
        val base = 1_766_500_000_000L
        val episodes = (1..10).map { idx ->
            sampleEpisode(id = "fresh-$idx", publishedEpochMs = base + idx * 1_000L)
        } + listOf(
            sampleEpisode(id = "in-progress-1", publishedEpochMs = base + 50_000L).copy(positionMs = 120_000L),
            sampleEpisode(id = "in-progress-2", publishedEpochMs = base + 40_000L).copy(positionMs = 60_000L),
            sampleEpisode(id = "played-1", publishedEpochMs = base + 60_000L).copy(isPlayed = true),
        )

        val state = buildHomeUiState(allEpisodes = episodes, bookmarks = emptyList())
        val heroIds = state.upNextCards.map { it.id }.toSet()

        assertTrue(state.upNextCards.isNotEmpty())
        assertTrue(state.upNextCards.all { !it.isPlayed && it.positionMs == 0L })
        assertTrue(state.upNextCards.size <= 8)
        assertTrue(state.upNextCards.zipWithNext().all { (a, b) -> a.publishedEpochMs >= b.publishedEpochMs })
        assertTrue(state.continueListening.none { it.id in heroIds })
        assertEquals(setOf("in-progress-1", "in-progress-2"), state.continueListening.map { it.id }.toSet())
        assertTrue(state.recentReleases.isNotEmpty())
    }

    private fun sampleEpisode(id: String, publishedEpochMs: Long): Episode = Episode(
        id = id,
        podcastId = "pod-1",
        podcastTitle = "Daily Show",
        title = "Title $id",
        audioUrl = "https://example.com/$id.mp3",
        publishedEpochMs = publishedEpochMs,
        durationMs = 1_800_000L,
    )
}
