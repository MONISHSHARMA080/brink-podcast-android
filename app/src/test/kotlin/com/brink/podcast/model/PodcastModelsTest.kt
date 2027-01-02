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

    @Test
    fun resolveDeviceCountryCode_normalizesValidIsoAndFallsBackToUs() {
        assertEquals("in", resolveDeviceCountryCode("IN"))
        assertEquals("fr", resolveDeviceCountryCode(" fr "))
        assertEquals("us", resolveDeviceCountryCode(""))
        assertEquals("us", resolveDeviceCountryCode("invalid"))
    }

    @Test
    fun chartCountryFromCountryCode_supportsArbitraryIsoCountriesAndOrdersSelectedFirst() {
        val france = ChartCountry.fromCountryCode("FR")
        assertEquals("fr", france.code)
        assertEquals("France", france.displayName)
        assertEquals("🇫🇷", france.flagEmoji)

        val options = ChartCountry.chipOptionsFor(france)
        assertEquals("fr", options.first().code)
        assertEquals(ChartCountry.PRESETS.size + 1, options.size)
    }

    @Test
    fun resolveCountryCodeFromSignals_prioritizesNetworkThenSimThenTimeZoneThenLocale() {
        assertEquals(
            "in",
            resolveCountryCodeFromSignals(
                networkCountryIso = "IN",
                simCountryIso = "GB",
                timeZoneRegion = "DE",
                localeCountry = "US",
            ),
        )
        assertEquals(
            "in",
            resolveCountryCodeFromSignals(
                networkCountryIso = "",
                simCountryIso = "in",
                timeZoneRegion = "DE",
                localeCountry = "US",
            ),
        )
        assertEquals(
            "in",
            resolveCountryCodeFromSignals(
                networkCountryIso = null,
                simCountryIso = "",
                timeZoneRegion = "IN",
                localeCountry = "US",
            ),
        )
        assertEquals(
            "gb",
            resolveCountryCodeFromSignals(
                networkCountryIso = "",
                simCountryIso = "",
                timeZoneRegion = "001",
                localeCountry = "GB",
            ),
        )
        assertEquals(
            "us",
            resolveCountryCodeFromSignals(
                networkCountryIso = "",
                simCountryIso = null,
                timeZoneRegion = "001",
                localeCountry = "",
            ),
        )
    }
}
