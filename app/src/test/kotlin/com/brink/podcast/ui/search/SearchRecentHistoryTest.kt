package com.brink.podcast.ui.search

import com.brink.podcast.data.proto.ThemeModeProto
import com.brink.podcast.data.proto.UserSettingsProto
import com.brink.podcast.data.repository.UserSettingsSerializer
import com.brink.podcast.data.repository.sanitizeRecentSearchQuery
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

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
    fun userSettingsSerializer_roundTripsProtoFieldsAndRecentSearches() = runBlocking {
        val original = UserSettingsProto.newBuilder()
            .setGlassiness(0.5f)
            .setThemeMode(ThemeModeProto.THEME_MODE_DARK)
            .setOnboardingCompleted(true)
            .addAllRecentSearches(listOf("Hard Fork", "99% Invisible", "Acquired"))
            .build()

        val bytes = ByteArrayOutputStream().use { out ->
            UserSettingsSerializer.writeTo(original, out)
            out.toByteArray()
        }
        val decoded = UserSettingsSerializer.readFrom(ByteArrayInputStream(bytes))

        assertEquals(0.5f, decoded.glassiness, 0.0001f)
        assertEquals(ThemeModeProto.THEME_MODE_DARK, decoded.themeMode)
        assertTrue(decoded.onboardingCompleted)
        assertEquals(listOf("Hard Fork", "99% Invisible", "Acquired"), decoded.recentSearchesList)
    }

    @Test
    fun userSettingsSerializer_defaultInstanceHasOnboardingUncompleted() {
        val defaults = UserSettingsSerializer.defaultValue
        assertFalse(defaults.hasGlassiness())
        assertFalse(defaults.onboardingCompleted)
        assertTrue(defaults.recentSearchesList.isEmpty())
    }
}
