package com.brink.podcast.ui.search

import com.brink.podcast.data.repository.decodeRecentSearches
import com.brink.podcast.data.repository.encodeRecentSearches
import com.brink.podcast.data.repository.sanitizeRecentSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchRecentHistoryTest {

    @Test
    fun sanitizeRecentSearchQuery_trimsAndNormalizesNewlines() {
        assertEquals("99% Invisible", sanitizeRecentSearchQuery("  99%\nInvisible\r "))
        assertEquals("Acquired", sanitizeRecentSearchQuery("Acquired"))
    }

    @Test
    fun sanitizeRecentSearchQuery_rejectsTooShortAndUrls() {
        assertNull(sanitizeRecentSearchQuery(""))
        assertNull(sanitizeRecentSearchQuery("   "))
        assertNull(sanitizeRecentSearchQuery("a"))
        assertNull(sanitizeRecentSearchQuery("https://feeds.simplecast.com/BqbsxVfO"))
        assertNull(sanitizeRecentSearchQuery("http://example.com/rss"))
    }

    @Test
    fun encodeAndDecodeRecentSearches_roundTripsAndFiltersBlank() {
        val input = listOf("99% Invisible", "Decoder with Nilay Patel", "Acquired", "Hard Fork")
        val encoded = encodeRecentSearches(input)
        assertEquals(input, decodeRecentSearches(encoded))
    }

    @Test
    fun decodeRecentSearches_handlesNullOrBlank() {
        assertEquals(emptyList<String>(), decodeRecentSearches(null))
        assertEquals(emptyList<String>(), decodeRecentSearches(""))
        assertEquals(emptyList<String>(), decodeRecentSearches("   \n  "))
    }
}
