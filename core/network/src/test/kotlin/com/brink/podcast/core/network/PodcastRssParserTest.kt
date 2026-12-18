package com.brink.podcast.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PodcastRssParserTest {

    private val parser = PodcastRssParser()

    @Test
    fun `parses RSS 2_0 channel and iTunes episode metadata`() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0"
                 xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"
                 xmlns:psc="http://podlove.org/simple-chapters">
              <channel>
                <title>Design Matters Daily</title>
                <description>Stories about architecture, sound, and craft.</description>
                <itunes:author>Roman Studio</itunes:author>
                <itunes:image href="https://example.com/art/show.jpg" />
                <itunes:category text="Design" />
                <item>
                  <guid>ep-101</guid>
                  <title>The Geometry of Sound</title>
                  <description>Exploring acoustic spaces in modern concert halls.</description>
                  <enclosure url="https://example.com/audio/ep101.mp3" length="123456" type="audio/mpeg" />
                  <pubDate>Tue, 15 Dec 2026 10:00:00 +0000</pubDate>
                  <itunes:duration>01:02:03</itunes:duration>
                  <itunes:image href="https://example.com/art/ep101.jpg" />
                  <itunes:season>2</itunes:season>
                  <itunes:episode>14</itunes:episode>
                  <psc:chapters version="1.2">
                    <psc:chapter start="00:00:00" title="Intro" />
                    <psc:chapter start="00:12:30" title="Acoustic Shells" />
                  </psc:chapters>
                </item>
                <item>
                  <guid>ep-100</guid>
                  <title>Glass and Refraction</title>
                  <description>Why optical layers feel natural.</description>
                  <enclosure url="https://example.com/audio/ep100.mp3" length="98765" type="audio/mpeg" />
                  <pubDate>Tue, 08 Dec 2026 10:00:00 GMT</pubDate>
                  <itunes:duration>45:30</itunes:duration>
                </item>
                <item>
                  <guid>ep-99</guid>
                  <title>Short Dispatch</title>
                  <enclosure url="https://example.com/audio/ep99.mp3" type="audio/mpeg" />
                  <itunes:duration>1800</itunes:duration>
                </item>
                <item>
                  <guid>no-enclosure</guid>
                  <title>Announcement Without Audio</title>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val result = parser.parse(
            xml = xml,
            feedUrl = "https://example.com/feed.xml",
            nowEpochMs = 1_797_600_000_000L,
        )

        assertEquals("Design Matters Daily", result.podcast.title)
        assertEquals("Roman Studio", result.podcast.author)
        assertEquals("Stories about architecture, sound, and craft.", result.podcast.description)
        assertEquals("https://example.com/art/show.jpg", result.podcast.artworkUrl)
        assertEquals("Design", result.podcast.category)
        assertEquals(3, result.podcast.unplayedCount)
        assertEquals(1_797_600_000_000L, result.podcast.lastSyncedEpochMs)
        assertEquals(3, result.episodes.size)

        val first = result.episodes[0]
        assertEquals("The Geometry of Sound", first.title)
        assertEquals("https://example.com/audio/ep101.mp3", first.audioUrl)
        assertEquals("https://example.com/art/ep101.jpg", first.artworkUrl)
        assertEquals(3_723_000L, first.durationMs)
        assertEquals(2, first.seasonNumber)
        assertEquals(14, first.episodeNumber)
        assertTrue(first.publishedEpochMs > 0L)
        assertEquals(2, first.chapters.size)
        assertEquals("Acoustic Shells", first.chapters[1].title)
        assertEquals(750_000L, first.chapters[1].startMs)

        val second = result.episodes[1]
        assertEquals(2_730_000L, second.durationMs)
        assertEquals("https://example.com/art/show.jpg", second.effectiveArtworkUrl)
        assertNull(second.seasonNumber)
        assertNull(second.episodeNumber)

        val third = result.episodes[2]
        assertEquals(1_800_000L, third.durationMs)
    }

    @Test
    fun `falls back to channel image url when itunes image is absent`() {
        val xml = """
            <rss version="2.0">
              <channel>
                <title>Classic Feed</title>
                <image>
                  <url>https://example.com/classic-cover.png</url>
                  <title>Classic Feed</title>
                </image>
              </channel>
            </rss>
        """.trimIndent()

        val result = parser.parse(xml = xml, feedUrl = "https://example.com/classic.xml")
        assertEquals("https://example.com/classic-cover.png", result.podcast.artworkUrl)
    }

    @Test
    fun `parses all supported duration formats accurately`() {
        assertEquals(3_723_000L, parser.parseDurationMs("01:02:03"))
        assertEquals(3_723_500L, parser.parseDurationMs("01:02:03.5"))
        assertEquals(2_730_000L, parser.parseDurationMs("45:30"))
        assertEquals(1_800_000L, parser.parseDurationMs("1800"))
        assertEquals(90_500L, parser.parseDurationMs("90.5"))
        assertEquals(0L, parser.parseDurationMs(""))
        assertEquals(0L, parser.parseDurationMs("invalid"))
    }
}
