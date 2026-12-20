package com.brink.podcast.data.source.network

import org.junit.Assert.assertEquals
import org.junit.Test

class PodcastRssParserTest {

    private val parser = PodcastRssParser()

    @Test
    fun parse_extractsItunesArtworkForChannelAndEpisodes() {
        val channelArt = "https://content.production.cdn.art19.com/images/scamtown-show.jpeg"
        val episodeArt = "https://content.production.cdn.art19.com/images/scamtown-ep11.jpeg"
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" version="2.0">
              <channel>
                <title>Scamtown</title>
                <itunes:author>Apple TV / FunMeter</itunes:author>
                <itunes:category text="True Crime"/>
                <itunes:image href="$channelArt"/>
                <image>
                  <url>$channelArt</url>
                  <title>Scamtown</title>
                </image>
                <item>
                  <title>What the Puck? | 11</title>
                  <guid>ep-11</guid>
                  <enclosure url="https://rss.art19.com/episodes/ep11.mp3" type="audio/mpeg"/>
                  <itunes:image href="$episodeArt"/>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = parser.parse(xml = xml, feedUrl = "https://rss.art19.com/scamtown")

        assertEquals("Scamtown", parsed.podcast.title)
        assertEquals(channelArt, parsed.podcast.artworkUrl)
        assertEquals(1, parsed.episodes.size)
        assertEquals(episodeArt, parsed.episodes.first().artworkUrl)
        assertEquals(channelArt, parsed.episodes.first().podcastArtworkUrl)
    }

    @Test
    fun parse_fallsBackToStandardImageUrlWhenItunesHrefIsBlank() {
        val fallbackArt = "https://example.com/fallback-cover.jpg"
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" version="2.0">
              <channel>
                <title>Fallback Show</title>
                <itunes:image href="   "/>
                <image>
                  <url>
                    $fallbackArt
                  </url>
                </image>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = parser.parse(xml = xml, feedUrl = "https://example.com/feed.xml")

        assertEquals(fallbackArt, parsed.podcast.artworkUrl)
    }

    @Test
    fun parse_stripsEmbeddedNewlinesAndWhitespaceFromArtworkUrl() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" version="2.0">
              <channel>
                <title>Whitespace Show</title>
                <itunes:image href="  https://example.com/art&#10;work.jpg&#9;  "/>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = parser.parse(xml = xml, feedUrl = "https://example.com/ws.xml")

        assertEquals("https://example.com/artwork.jpg", parsed.podcast.artworkUrl)
    }

    @Test
    fun sanitizeArtworkUrl_removesControlWhitespace() {
        assertEquals(
            "https://example.com/cover.jpeg",
            PodcastRssParser.sanitizeArtworkUrl(
                buildString {
                    append('\t')
                    append(" https://example.com/")
                    append('\r')
                    append('\n')
                    append("cover.jpeg ")
                    append('\n')
                },
            ),
        )
    }
}
