package com.brink.podcast.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PodcastModelsTest {

    @Test
    fun normalizeFeedUrl_trimsWhitespaceAndTrailingSlashes() {
        assertEquals(
            "https://example.com/feed.xml",
            normalizeFeedUrl("  https://example.com/feed.xml  "),
        )
        assertEquals(
            "https://example.com/feed",
            normalizeFeedUrl("https://example.com/feed/"),
        )
        assertEquals(
            "https://example.com/feed",
            normalizeFeedUrl("  https://example.com/feed///  "),
        )
    }

    @Test
    fun stablePodcastId_isDeterministicAcrossEquivalentUrls() {
        val canonical = stablePodcastId("https://example.com/feed")
        val withTrailingSlash = stablePodcastId("https://example.com/feed/")
        val withWhitespaceAndSlashes = stablePodcastId("  https://example.com/feed///  ")

        assertEquals(canonical, withTrailingSlash)
        assertEquals(canonical, withWhitespaceAndSlashes)
    }

    @Test
    fun stablePodcastId_differsForDifferentUrls() {
        val idA = stablePodcastId("https://example.com/show-a/feed.xml")
        val idB = stablePodcastId("https://example.com/show-b/feed.xml")

        assertNotEquals(idA, idB)
    }
}
