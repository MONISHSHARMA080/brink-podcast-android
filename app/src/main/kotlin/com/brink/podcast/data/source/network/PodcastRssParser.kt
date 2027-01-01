package com.brink.podcast.data.source.network

import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.model.stablePodcastId
import dev.zacsweers.metro.Inject
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException

data class ParsedFeed(
    val podcast: Podcast,
    val episodes: List<Episode>,
)

@Inject
class PodcastRssParser {

    fun parse(
        xml: String,
        feedUrl: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ParsedFeed {
        val factory = createSecureDocumentBuilderFactory()
        val document = factory.newDocumentBuilder()
            .parse(InputSource(StringReader(xml.trimStart('\uFEFF', ' ', '\n', '\r', '\t'))))
        val channel = document.getElementsByTagName("channel").item(0) as? Element
            ?: error("RSS feed is missing <channel> element")

        val normalizedFeedUrl = normalizeFeedUrl(feedUrl)
        val podcastId = stablePodcastId(normalizedFeedUrl)
        val podcastTitle = channel.directChildText("title").ifBlank { normalizedFeedUrl }
        val podcastAuthor = channel.directChildText("author", ITUNES_NS)
            .ifBlank { channel.directChildText("creator", DC_NS) }
            .ifBlank { channel.directChildText("managingEditor") }
        val podcastDescription = channel.directChildText("description")
            .ifBlank { channel.directChildText("summary", ITUNES_NS) }
        val podcastArtworkUrl = sanitizeArtworkUrl(
            channel.directChildAttribute("image", "href", ITUNES_NS)
                .ifBlank { channel.directChildText("image", ITUNES_NS) }
                .ifBlank { channel.directChild("image")?.directChildText("url").orEmpty() },
        )
        val podcastCategory = channel.directChildAttribute("category", "text", ITUNES_NS)
            .ifBlank { channel.directChildText("category") }

        val episodes = channel.directChildren("item").mapNotNull { item ->
            parseEpisode(
                item = item,
                podcastId = podcastId,
                podcastTitle = podcastTitle,
                podcastArtworkUrl = podcastArtworkUrl,
            )
        }

        val podcast = Podcast(
            id = podcastId,
            feedUrl = normalizedFeedUrl,
            title = podcastTitle,
            author = podcastAuthor,
            description = podcastDescription,
            artworkUrl = podcastArtworkUrl,
            category = podcastCategory,
            isSubscribed = true,
            isStarred = false,
            unplayedCount = episodes.count { !it.isPlayed },
            lastSyncedEpochMs = nowEpochMs,
        )

        return ParsedFeed(podcast = podcast, episodes = episodes)
    }

    private fun createSecureDocumentBuilderFactory(): DocumentBuilderFactory =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isCoalescing = true
            isIgnoringComments = true
            setOptionalFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setOptionalFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setOptionalFeature("http://xml.org/sax/features/external-general-entities", false)
            setOptionalFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }

    private fun DocumentBuilderFactory.setOptionalFeature(name: String, value: Boolean) {
        try {
            setFeature(name, value)
        } catch (_: ParserConfigurationException) {
        }
    }

    private fun parseEpisode(
        item: Element,
        podcastId: String,
        podcastTitle: String,
        podcastArtworkUrl: String,
    ): Episode? {
        val audioUrl = item.directChildAttribute("enclosure", "url")
        if (audioUrl.isBlank()) return null

        val guid = item.directChildText("guid")
        val title = item.directChildText("title").ifBlank { "Untitled Episode" }
        val description = item.directChildText("description")
            .ifBlank { item.directChildText("summary", ITUNES_NS) }
            .ifBlank { item.directChildText("encoded", CONTENT_NS) }
        val publishedEpochMs = parsePubDateEpochMs(item.directChildText("pubDate"))
        val durationMs = parseDurationMs(item.directChildText("duration", ITUNES_NS))
        val artworkUrl = sanitizeArtworkUrl(
            item.directChildAttribute("image", "href", ITUNES_NS)
                .ifBlank { item.directChildText("image", ITUNES_NS) },
        )
        val seasonNumber = item.directChildText("season", ITUNES_NS).toIntOrNull()
        val episodeNumber = item.directChildText("episode", ITUNES_NS).toIntOrNull()
        val chapters = parsePodloveChapters(item)

        val uniqueKey = guid.ifBlank { audioUrl }
        val episodeId = stablePodcastId("$podcastId|$uniqueKey")

        return Episode(
            id = episodeId,
            podcastId = podcastId,
            podcastTitle = podcastTitle,
            podcastArtworkUrl = podcastArtworkUrl,
            title = title,
            description = description,
            audioUrl = audioUrl,
            artworkUrl = artworkUrl,
            publishedEpochMs = publishedEpochMs,
            durationMs = durationMs,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            chapters = chapters,
        )
    }

    private fun parsePodloveChapters(item: Element): List<Chapter> {
        val chaptersContainer = item.directChild("chapters", PSC_NS) ?: return emptyList()
        return chaptersContainer.directChildren("chapter", PSC_NS).mapNotNull { chapterEl ->
            val title = chapterEl.getAttribute("title").trim()
            val startRaw = chapterEl.getAttribute("start").trim()
            if (title.isBlank() || startRaw.isBlank()) return@mapNotNull null
            Chapter(
                title = title,
                startMs = parseDurationMs(startRaw),
                artworkUrl = chapterEl.getAttribute("image").trim().ifBlank { null },
            )
        }
    }

    internal fun parseDurationMs(raw: String?): Long {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isBlank()) return 0L

        val parts = cleaned.split(":")
        val totalSeconds: Double? = when (parts.size) {
            1 -> parts[0].toDoubleOrNull()
            2 -> {
                val minutes = parts[0].toLongOrNull()
                val seconds = parts[1].toDoubleOrNull()
                if (minutes != null && seconds != null) minutes * 60.0 + seconds else null
            }
            3 -> {
                val hours = parts[0].toLongOrNull()
                val minutes = parts[1].toLongOrNull()
                val seconds = parts[2].toDoubleOrNull()
                if (hours != null && minutes != null && seconds != null) {
                    hours * 3600.0 + minutes * 60.0 + seconds
                } else {
                    null
                }
            }
            else -> null
        }
        return ((totalSeconds ?: 0.0) * 1_000.0).toLong().coerceAtLeast(0L)
    }

    internal fun parsePubDateEpochMs(raw: String?): Long {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isBlank()) return 0L

        for (formatter in DATE_FORMATTERS) {
            try {
                return ZonedDateTime.parse(cleaned, formatter).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
            }
        }
        return try {
            Instant.parse(cleaned).toEpochMilli()
        } catch (_: DateTimeParseException) {
            0L
        }
    }

    private fun Element.directChildren(localName: String, namespaceUri: String? = null): List<Element> {
        val result = mutableListOf<Element>()
        var node: Node? = firstChild
        while (node != null) {
            if (node is Element && node.matchesTag(localName, namespaceUri)) {
                result.add(node)
            }
            node = node.nextSibling
        }
        return result
    }

    private fun Element.directChild(localName: String, namespaceUri: String? = null): Element? {
        var node: Node? = firstChild
        while (node != null) {
            if (node is Element && node.matchesTag(localName, namespaceUri)) {
                return node
            }
            node = node.nextSibling
        }
        return null
    }

    private fun Element.directChildText(localName: String, namespaceUri: String? = null): String =
        directChild(localName, namespaceUri)?.textContent?.trim().orEmpty()

    private fun Element.directChildAttribute(
        localName: String,
        attributeName: String,
        namespaceUri: String? = null,
    ): String = directChild(localName, namespaceUri)?.getAttribute(attributeName)?.trim().orEmpty()

    private fun Element.matchesTag(targetLocalName: String, namespaceUri: String?): Boolean {
        val actualLocal = this.localName ?: this.tagName.substringAfter(':')
        if (!actualLocal.equals(targetLocalName, ignoreCase = true)) return false
        if (namespaceUri == null) {
            return this.namespaceURI == null
        }
        return this.namespaceURI == namespaceUri ||
            (namespaceUri == ITUNES_NS && this.tagName.startsWith("itunes:", ignoreCase = true))
    }

    companion object {
        private const val ITUNES_NS = "http://www.itunes.com/dtds/podcast-1.0.dtd"
        private const val CONTENT_NS = "http://purl.org/rss/1.0/modules/content/"
        private const val DC_NS = "http://purl.org/dc/elements/1.1/"
        private const val PSC_NS = "http://podlove.org/simple-chapters"

        internal fun sanitizeArtworkUrl(raw: String): String =
            raw.replace("\r", "")
                .replace("\n", "")
                .replace("\t", "")
                .trim()

        private val DATE_FORMATTERS: List<DateTimeFormatter> = listOf(
            DateTimeFormatter.RFC_1123_DATE_TIME,
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss zzz", Locale.US),
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm Z", Locale.US),
            DateTimeFormatter.ISO_ZONED_DATE_TIME,
        )
    }
}
