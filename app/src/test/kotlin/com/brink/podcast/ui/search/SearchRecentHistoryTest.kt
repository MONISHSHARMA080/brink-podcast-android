package com.brink.podcast.ui.search

import com.brink.podcast.data.repository.UserSettingsSerializer
import com.brink.podcast.data.repository.sanitizeRecentSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun userSettingsSerializer_defaultInstanceHasOnboardingUncompleted() {
        val defaults = UserSettingsSerializer.defaultValue
        assertFalse(defaults.hasGlassiness())
        assertFalse(defaults.onboardingCompleted)
        assertTrue(defaults.recentSearchesList.isEmpty())
    }
}
