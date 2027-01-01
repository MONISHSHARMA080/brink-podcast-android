package com.brink.podcast.data.source.network

import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.model.stablePodcastId
import dev.zacsweers.metro.Inject
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.SAXNotRecognizedException
import org.xml.sax.SAXNotSupportedException
import org.xml.sax.helpers.DefaultHandler
import java.io.BufferedInputStream
import java.io.InputStream
import java.io.PushbackInputStream
import java.io.StringReader
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.ParserConfigurationException
import javax.xml.parsers.SAXParserFactory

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
        val startIndex = findXmlStartIndex(xml)
        val reader = StringReader(if (startIndex == 0) xml else xml.substring(startIndex))
        return parseInputSource(
            inputSource = InputSource(reader),
            feedUrl = feedUrl,
            nowEpochMs = nowEpochMs,
        )
    }

    fun parse(
        inputStream: InputStream,
        feedUrl: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): ParsedFeed {
        val cleanedStream = skipLeadingBomAndWhitespace(inputStream)
        return parseInputSource(
            inputSource = InputSource(cleanedStream),
            feedUrl = feedUrl,
            nowEpochMs = nowEpochMs,
        )
    }

    private fun parseInputSource(
        inputSource: InputSource,
        feedUrl: String,
        nowEpochMs: Long,
    ): ParsedFeed {
        val normalizedFeedUrl = normalizeFeedUrl(feedUrl)
        val podcastId = stablePodcastId(normalizedFeedUrl)
        val handler = RssSaxHandler(
            podcastId = podcastId,
            normalizedFeedUrl = normalizedFeedUrl,
            nowEpochMs = nowEpochMs,
            parseDuration = ::parseDurationMs,
            parsePubDate = ::parsePubDateEpochMs,
        )
        val saxParser = synchronized(SAX_FACTORY) { SAX_FACTORY.newSAXParser() }
        saxParser.parse(inputSource, handler)
        return handler.buildResult()
    }

    private fun findXmlStartIndex(xml: String): Int {
        var index = 0
        while (index < xml.length && isSkippableLeadingChar(xml[index])) {
            index += 1
        }
        return index
    }

    private fun isSkippableLeadingChar(ch: Char): Boolean =
        ch == '\uFEFF' || ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t'

    private fun skipLeadingBomAndWhitespace(raw: InputStream): InputStream {
        val buffered = if (raw is BufferedInputStream) raw else BufferedInputStream(raw, STREAM_BUFFER_BYTES)
        val pushback = PushbackInputStream(buffered, BOM_PUSHBACK_BYTES)
        val bom = ByteArray(UTF8_BOM_LENGTH)
        val readCount = pushback.read(bom, 0, UTF8_BOM_LENGTH)
        if (readCount > 0 && !isUtf8Bom(bom, readCount)) {
            pushback.unread(bom, 0, readCount)
        }
        var next = pushback.read()
        while (next != -1 && isAsciiWhitespaceByte(next)) {
            next = pushback.read()
        }
        if (next != -1) {
            pushback.unread(next)
        }
        return pushback
    }

    private fun isUtf8Bom(bytes: ByteArray, length: Int): Boolean =
        length == UTF8_BOM_LENGTH &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF

    private fun isAsciiWhitespaceByte(byteVal: Int): Boolean =
        byteVal == ' '.code || byteVal == '\n'.code || byteVal == '\r'.code || byteVal == '\t'.code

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

        if (cleaned.length >= 19 && cleaned[4] == '-' && cleaned[10] == 'T') {
            return parseIsoDateEpochMs(cleaned)
        }
        for (formatter in RFC_DATE_FORMATTERS) {
            try {
                return ZonedDateTime.parse(cleaned, formatter).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
            }
        }
        return parseIsoDateEpochMs(cleaned)
    }

    private fun parseIsoDateEpochMs(cleaned: String): Long {
        try {
            return Instant.parse(cleaned).toEpochMilli()
        } catch (_: DateTimeParseException) {
        }
        return try {
            ZonedDateTime.parse(cleaned, DateTimeFormatter.ISO_ZONED_DATE_TIME).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            0L
        }
    }

    companion object {
        internal const val ITUNES_NS = "http://www.itunes.com/dtds/podcast-1.0.dtd"
        internal const val CONTENT_NS = "http://purl.org/rss/1.0/modules/content/"
        internal const val DC_NS = "http://purl.org/dc/elements/1.1/"
        internal const val PSC_NS = "http://podlove.org/simple-chapters"

        private const val STREAM_BUFFER_BYTES = 16 * 1024
        private const val UTF8_BOM_LENGTH = 3
        private const val BOM_PUSHBACK_BYTES = 4

        private val SAX_FACTORY: SAXParserFactory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
            setOptionalFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setOptionalFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setOptionalFeature("http://xml.org/sax/features/external-general-entities", false)
            setOptionalFeature("http://xml.org/sax/features/external-parameter-entities", false)
        }

        private fun SAXParserFactory.setOptionalFeature(name: String, value: Boolean) {
            try {
                setFeature(name, value)
            } catch (_: ParserConfigurationException) {
            } catch (_: SAXNotRecognizedException) {
            } catch (_: SAXNotSupportedException) {
            }
        }

        internal fun sanitizeArtworkUrl(raw: String): String =
            raw.replace("\r", "")
                .replace("\n", "")
                .replace("\t", "")
                .trim()

        private val RFC_DATE_FORMATTERS: List<DateTimeFormatter> = listOf(
            DateTimeFormatter.RFC_1123_DATE_TIME,
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US),
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss zzz", Locale.US),
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm Z", Locale.US),
        )
    }
}

private enum class ChannelTagKey {
    TITLE,
    ITUNES_AUTHOR,
    DC_CREATOR,
    MANAGING_EDITOR,
    DESCRIPTION,
    ITUNES_SUMMARY,
    ITUNES_IMAGE_TEXT,
    IMAGE_URL,
    CATEGORY_TEXT,
}

private enum class ItemTagKey {
    GUID,
    TITLE,
    DESCRIPTION,
    ITUNES_SUMMARY,
    CONTENT_ENCODED,
    PUB_DATE,
    ITUNES_DURATION,
    ITUNES_IMAGE_TEXT,
    ITUNES_SEASON,
    ITUNES_EPISODE,
}

private class ItemAccumulator {
    var audioUrl: String = ""
    var itunesImageHref: String = ""
    val texts = HashMap<ItemTagKey, String>(12)
    val chapters = ArrayList<Chapter>()

    fun putIfAbsent(key: ItemTagKey, value: String) {
        if (value.isNotEmpty() && !texts.containsKey(key)) {
            texts[key] = value
        }
    }

    fun reset() {
        audioUrl = ""
        itunesImageHref = ""
        texts.clear()
        chapters.clear()
    }
}

private class RssSaxHandler(
    private val podcastId: String,
    private val normalizedFeedUrl: String,
    private val nowEpochMs: Long,
    private val parseDuration: (String?) -> Long,
    private val parsePubDate: (String?) -> Long,
) : DefaultHandler() {

    private var depth = 0
    private var foundChannel = false
    private var channelDepth = -1
    private var inChannelImage = false
    private var inItem = false
    private var itemDepth = -1
    private var inChapters = false

    private val channelTexts = HashMap<ChannelTagKey, String>(12)
    private var channelItunesImageHref = ""
    private var channelItunesCategoryText = ""

    private val currentItem = ItemAccumulator()
    private val rawEpisodes = ArrayList<Episode>()

    private var activeChannelKey: ChannelTagKey? = null
    private var activeItemKey: ItemTagKey? = null
    private var captureDepth = -1
    private val textBuffer = StringBuilder(256)

    override fun startElement(
        uri: String?,
        localName: String?,
        qName: String?,
        attributes: Attributes?,
    ) {
        depth += 1
        val ns = uri.orEmpty()
        val local = resolveLocalName(localName, qName)
        val rawQName = qName.orEmpty()

        if (!foundChannel) {
            if (local.equals("channel", ignoreCase = true) && ns.isEmpty()) {
                foundChannel = true
                channelDepth = depth
            }
            return
        }

        if (inItem) {
            handleItemStartElement(ns, local, rawQName, attributes)
        } else {
            handleChannelStartElement(ns, local, rawQName, attributes)
        }
    }

    override fun characters(ch: CharArray, start: Int, length: Int) {
        if (activeChannelKey != null || activeItemKey != null) {
            textBuffer.append(ch, start, length)
        }
    }

    override fun endElement(uri: String?, localName: String?, qName: String?) {
        if (depth == captureDepth) {
            finishCapture()
        }
        if (inItem) {
            if (depth == itemDepth + 1 && inChapters) {
                inChapters = false
            } else if (depth == itemDepth) {
                finalizeCurrentItem()
                inItem = false
                itemDepth = -1
            }
        } else if (foundChannel) {
            if (depth == channelDepth + 1 && inChannelImage) {
                inChannelImage = false
            } else if (depth == channelDepth) {
                channelDepth = -1
            }
        }
        depth -= 1
    }

    private fun handleChannelStartElement(
        ns: String,
        local: String,
        qName: String,
        attributes: Attributes?,
    ) {
        if (inChannelImage && depth == channelDepth + 2) {
            if (ns.isEmpty() && local.equals("url", ignoreCase = true)) {
                beginChannelCapture(ChannelTagKey.IMAGE_URL)
            }
            return
        }
        if (depth != channelDepth + 1) return

        val lower = local.lowercase(Locale.ROOT)
        if (ns.isEmpty() && lower == "item") {
            inItem = true
            itemDepth = depth
            currentItem.reset()
            return
        }
        if (ns.isEmpty() && lower == "image") {
            inChannelImage = true
            return
        }
        if (isItunesNs(ns, qName)) {
            handleChannelItunesTag(lower, attributes)
            return
        }
        val key = matchChannelTextTag(ns, lower)
        if (key != null) {
            beginChannelCapture(key)
        }
    }

    private fun handleChannelItunesTag(lower: String, attributes: Attributes?) {
        when (lower) {
            "image" -> {
                if (channelItunesImageHref.isEmpty()) {
                    channelItunesImageHref = attributes?.getValue("href")?.trim().orEmpty()
                }
                beginChannelCapture(ChannelTagKey.ITUNES_IMAGE_TEXT)
            }
            "category" -> {
                if (channelItunesCategoryText.isEmpty()) {
                    channelItunesCategoryText = attributes?.getValue("text")?.trim().orEmpty()
                }
            }
            "author" -> beginChannelCapture(ChannelTagKey.ITUNES_AUTHOR)
            "summary" -> beginChannelCapture(ChannelTagKey.ITUNES_SUMMARY)
        }
    }

    private fun matchChannelTextTag(ns: String, lower: String): ChannelTagKey? {
        if (ns == PodcastRssParser.DC_NS && lower == "creator") return ChannelTagKey.DC_CREATOR
        if (ns.isNotEmpty()) return null
        return CHANNEL_PLAIN_TAGS[lower]
    }

    private fun handleItemStartElement(
        ns: String,
        local: String,
        qName: String,
        attributes: Attributes?,
    ) {
        val lower = local.lowercase(Locale.ROOT)
        if (inChapters && depth == itemDepth + 2) {
            if (ns == PodcastRssParser.PSC_NS && lower == "chapter") {
                addPodloveChapter(attributes)
            }
            return
        }
        if (depth != itemDepth + 1) return

        if (ns.isEmpty() && lower == "enclosure") {
            if (currentItem.audioUrl.isEmpty()) {
                currentItem.audioUrl = attributes?.getValue("url")?.trim().orEmpty()
            }
            return
        }
        if (ns == PodcastRssParser.PSC_NS && lower == "chapters") {
            inChapters = true
            return
        }
        if (isItunesNs(ns, qName)) {
            handleItemItunesTag(lower, attributes)
            return
        }
        val key = matchItemTextTag(ns, lower)
        if (key != null) {
            beginItemCapture(key)
        }
    }

    private fun handleItemItunesTag(lower: String, attributes: Attributes?) {
        if (lower == "image") {
            if (currentItem.itunesImageHref.isEmpty()) {
                currentItem.itunesImageHref = attributes?.getValue("href")?.trim().orEmpty()
            }
            beginItemCapture(ItemTagKey.ITUNES_IMAGE_TEXT)
            return
        }
        ITEM_ITUNES_TAGS[lower]?.let(::beginItemCapture)
    }

    private fun matchItemTextTag(ns: String, lower: String): ItemTagKey? {
        if (ns == PodcastRssParser.CONTENT_NS && lower == "encoded") return ItemTagKey.CONTENT_ENCODED
        if (ns.isNotEmpty()) return null
        return ITEM_PLAIN_TAGS[lower]
    }

    private fun addPodloveChapter(attributes: Attributes?) {
        val title = attributes?.getValue("title")?.trim().orEmpty()
        val startRaw = attributes?.getValue("start")?.trim().orEmpty()
        if (title.isBlank() || startRaw.isBlank()) return
        currentItem.chapters.add(
            Chapter(
                title = title,
                startMs = parseDuration(startRaw),
                artworkUrl = attributes?.getValue("image")?.trim()?.ifBlank { null },
            ),
        )
    }

    private fun beginChannelCapture(key: ChannelTagKey) {
        activeChannelKey = key
        activeItemKey = null
        captureDepth = depth
        textBuffer.setLength(0)
    }

    private fun beginItemCapture(key: ItemTagKey) {
        activeItemKey = key
        activeChannelKey = null
        captureDepth = depth
        textBuffer.setLength(0)
    }

    private fun finishCapture() {
        val value = textBuffer.toString().trim()
        val channelKey = activeChannelKey
        val itemKey = activeItemKey
        activeChannelKey = null
        activeItemKey = null
        captureDepth = -1
        textBuffer.setLength(0)

        if (value.isEmpty()) return
        if (channelKey != null && !channelTexts.containsKey(channelKey)) {
            channelTexts[channelKey] = value
        } else if (itemKey != null) {
            currentItem.putIfAbsent(itemKey, value)
        }
    }

    private fun finalizeCurrentItem() {
        val audioUrl = currentItem.audioUrl
        if (audioUrl.isBlank()) return

        val guid = currentItem.texts[ItemTagKey.GUID].orEmpty()
        val title = currentItem.texts[ItemTagKey.TITLE].orEmpty().ifBlank { "Untitled Episode" }
        val description = currentItem.texts[ItemTagKey.DESCRIPTION].orEmpty()
            .ifBlank { currentItem.texts[ItemTagKey.ITUNES_SUMMARY].orEmpty() }
            .ifBlank { currentItem.texts[ItemTagKey.CONTENT_ENCODED].orEmpty() }
        val publishedEpochMs = parsePubDate(currentItem.texts[ItemTagKey.PUB_DATE])
        val durationMs = parseDuration(currentItem.texts[ItemTagKey.ITUNES_DURATION])
        val artworkUrl = PodcastRssParser.sanitizeArtworkUrl(
            currentItem.itunesImageHref.ifBlank {
                currentItem.texts[ItemTagKey.ITUNES_IMAGE_TEXT].orEmpty()
            },
        )
        val seasonNumber = currentItem.texts[ItemTagKey.ITUNES_SEASON]?.toIntOrNull()
        val episodeNumber = currentItem.texts[ItemTagKey.ITUNES_EPISODE]?.toIntOrNull()
        val uniqueKey = guid.ifBlank { audioUrl }
        val episodeId = stablePodcastId("$podcastId|$uniqueKey")

        rawEpisodes.add(
            Episode(
                id = episodeId,
                podcastId = podcastId,
                podcastTitle = "",
                podcastArtworkUrl = "",
                title = title,
                description = description,
                audioUrl = audioUrl,
                artworkUrl = artworkUrl,
                publishedEpochMs = publishedEpochMs,
                durationMs = durationMs,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                chapters = if (currentItem.chapters.isEmpty()) emptyList() else currentItem.chapters.toList(),
            ),
        )
    }

    fun buildResult(): ParsedFeed {
        if (!foundChannel) {
            error("RSS feed is missing <channel> element")
        }
        val podcastTitle = channelTexts[ChannelTagKey.TITLE].orEmpty().ifBlank { normalizedFeedUrl }
        val podcastAuthor = channelTexts[ChannelTagKey.ITUNES_AUTHOR].orEmpty()
            .ifBlank { channelTexts[ChannelTagKey.DC_CREATOR].orEmpty() }
            .ifBlank { channelTexts[ChannelTagKey.MANAGING_EDITOR].orEmpty() }
        val podcastDescription = channelTexts[ChannelTagKey.DESCRIPTION].orEmpty()
            .ifBlank { channelTexts[ChannelTagKey.ITUNES_SUMMARY].orEmpty() }
        val podcastArtworkUrl = PodcastRssParser.sanitizeArtworkUrl(
            channelItunesImageHref
                .ifBlank { channelTexts[ChannelTagKey.ITUNES_IMAGE_TEXT].orEmpty() }
                .ifBlank { channelTexts[ChannelTagKey.IMAGE_URL].orEmpty() },
        )
        val podcastCategory = channelItunesCategoryText
            .ifBlank { channelTexts[ChannelTagKey.CATEGORY_TEXT].orEmpty() }

        val episodes = rawEpisodes.map { episode ->
            episode.copy(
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

    private fun resolveLocalName(localName: String?, qName: String?): String =
        if (!localName.isNullOrEmpty()) localName else qName.orEmpty().substringAfter(':')

    private fun isItunesNs(ns: String, qName: String): Boolean =
        ns == PodcastRssParser.ITUNES_NS || qName.startsWith("itunes:", ignoreCase = true)

    companion object {
        private val CHANNEL_PLAIN_TAGS: Map<String, ChannelTagKey> = mapOf(
            "title" to ChannelTagKey.TITLE,
            "description" to ChannelTagKey.DESCRIPTION,
            "managingeditor" to ChannelTagKey.MANAGING_EDITOR,
            "category" to ChannelTagKey.CATEGORY_TEXT,
        )

        private val ITEM_PLAIN_TAGS: Map<String, ItemTagKey> = mapOf(
            "guid" to ItemTagKey.GUID,
            "title" to ItemTagKey.TITLE,
            "description" to ItemTagKey.DESCRIPTION,
            "pubdate" to ItemTagKey.PUB_DATE,
        )

        private val ITEM_ITUNES_TAGS: Map<String, ItemTagKey> = mapOf(
            "summary" to ItemTagKey.ITUNES_SUMMARY,
            "duration" to ItemTagKey.ITUNES_DURATION,
            "season" to ItemTagKey.ITUNES_SEASON,
            "episode" to ItemTagKey.ITUNES_EPISODE,
        )
    }
}
