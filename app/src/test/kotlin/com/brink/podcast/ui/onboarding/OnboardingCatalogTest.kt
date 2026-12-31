package com.brink.podcast.ui.onboarding

import com.brink.podcast.model.ChartPodcast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingCatalogTest {

    @Test
    fun baseTopicsIncludeExpandedGenresWithVerifiedArtworkAndFeeds() {
        val topics = OnboardingCatalog.baseTopics
        val topicIds = topics.map { it.id }.toSet()

        assertEquals(19, topics.size)
        val expectedNewIds = setOf(
            "tvfilm",
            "music",
            "education",
            "fiction",
            "leisure",
            "spirituality",
            "kidsfamily",
        )
        assertTrue(topicIds.containsAll(expectedNewIds))

        topics.forEach { topic ->
            assertTrue("Topic ${topic.id} should have at least 5 shows", topic.shows.size >= 5)
            topic.shows.forEach { show ->
                assertTrue(
                    "Show ${show.id} must have https artworkUrl",
                    show.artworkUrl.startsWith("https://"),
                )
                assertTrue(
                    "Show ${show.id} must have non-blank appleId",
                    show.appleId.isNotBlank(),
                )
                assertTrue(
                    "Show ${show.id} must have non-blank feedUrl",
                    show.feedUrl.isNotBlank(),
                )
            }
        }
    }

    @Test
    fun mergeRegionalAndGlobalChartsNormalizesArtworkAndMatchesNewGenres() {
        val charts = listOf(
            ChartPodcast(
                rank = 1,
                appleId = "1001",
                title = "Film Talk Weekly",
                author = "Cinema Host",
                artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/x/600x600bb.jpg",
                category = "TV & Film",
                isExplicit = false,
            ),
            ChartPodcast(
                rank = 2,
                appleId = "1002",
                title = "Mindful Mornings",
                author = "Zen Studio",
                artworkUrl = "https://is1-ssl.mzstatic.com/image/thumb/y/100x100bb.png",
                category = "Religion & Spirituality",
                isExplicit = false,
            ),
        )

        val merged = OnboardingCatalog.mergeRegionalAndGlobalCharts(
            localCharts = charts,
            globalCharts = emptyList(),
        )
        val tvFilm = merged.first { it.id == "tvfilm" }
        val spirituality = merged.first { it.id == "spirituality" }

        assertEquals("Film Talk Weekly", tvFilm.shows.first().title)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/x/300x300bb.jpg",
            tvFilm.shows.first().artworkUrl,
        )
        assertEquals("Mindful Mornings", spirituality.shows.first().title)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/y/300x300bb.jpg",
            spirituality.shows.first().artworkUrl,
        )
    }
}
