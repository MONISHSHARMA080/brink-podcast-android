package com.brink.podcast.data.source.network

import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.resolveDeviceCountryCode
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.retry
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.jvm.javaio.toInputStream
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale

@SingleIn(AppScope::class)
@Inject
class PodcastNetworkDataSource(
    private val httpClient: HttpClient,
    private val rssParser: PodcastRssParser,
) {

    suspend fun fetchFeed(feedUrl: String): ParsedFeed =
        httpClient.prepareGet(feedUrl).execute { response ->
            if (!response.status.isSuccess()) {
                throw IOException("Feed unavailable (HTTP ${response.status.value})")
            }
            response.bodyAsChannel().toInputStream().use { stream ->
                rssParser.parse(inputStream = stream, feedUrl = feedUrl)
            }
        }

    suspend fun searchDirectory(
        query: String,
        countryCode: String = resolveDeviceCountryCode(),
        limit: Int = 25,
    ): List<DirectoryPodcast> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        val rawJson = fetchText(url = ITUNES_SEARCH_URL, errorPrefix = "Directory search failed") {
            parameter("media", "podcast")
            parameter("country", resolveDeviceCountryCode(countryCode))
            parameter("term", trimmed)
            parameter("limit", limit.coerceIn(1, 100))
        }
        val response = NetworkJson.decodeFromString<ItunesSearchResponse>(rawJson)
        return response.results.mapNotNull { it.toDirectoryPodcast() }
    }

    suspend fun searchDirectoryByGenre(
        query: String,
        genreId: Int,
        countryCode: String = resolveDeviceCountryCode(),
        limit: Int = 50,
        offset: Int = 0,
    ): List<DirectoryPodcast> {
        val trimmed = query.trim()
        if (trimmed.isBlank() || genreId <= 0) return emptyList()

        val rawJson = fetchText(url = ITUNES_SEARCH_URL, errorPrefix = "Genre search failed") {
            parameter("media", "podcast")
            parameter("country", resolveDeviceCountryCode(countryCode))
            parameter("genreId", genreId)
            parameter("term", trimmed)
            parameter("limit", limit.coerceIn(1, 200))
            if (offset > 0) {
                parameter("offset", offset)
            }
        }
        val response = NetworkJson.decodeFromString<ItunesSearchResponse>(rawJson)
        return response.results.mapNotNull { it.toDirectoryPodcast() }
    }

    suspend fun fetchTopPodcastsByGenre(
        countryCode: String,
        genreId: Int,
        limit: Int = 200,
    ): List<ChartPodcast> {
        if (genreId <= 0) return emptyList()
        val coercedLimit = limit.coerceIn(1, 200)
        return fetchWithUsFallback(countryCode) { storefront ->
            fetchGenreTopPodcastsForStorefront(storefront, genreId, coercedLimit)
        }
    }

    private suspend fun fetchGenreTopPodcastsForStorefront(
        storefrontCode: String,
        genreId: Int,
        limit: Int,
    ): List<ChartPodcast> {
        val url = ITUNES_GENRE_TOP_PODCASTS_URL.format(Locale.ROOT, storefrontCode, limit, genreId)
        val rawJson = fetchText(url = url, errorPrefix = "Genre charts unavailable")
        val response = NetworkJson.decodeFromString<ItunesGenreRssResponse>(rawJson)
        val entryElement = response.feed?.entry ?: return emptyList()
        val entries: List<ItunesGenreEntryDto> = when (entryElement) {
            is JsonArray -> entryElement.map { NetworkJson.decodeFromJsonElement<ItunesGenreEntryDto>(it) }
            else -> listOf(NetworkJson.decodeFromJsonElement<ItunesGenreEntryDto>(entryElement))
        }
        return entries.mapIndexedNotNull { index, entry ->
            val id = entry.id?.attributes?.id?.trim().orEmpty()
            val title = entry.name?.label?.trim().orEmpty()
            if (id.isBlank() || title.isBlank()) return@mapIndexedNotNull null
            val rawArtwork = extractLargestArtwork(entry.image)
            ChartPodcast(
                rank = index + 1,
                appleId = id,
                title = title,
                author = entry.artist?.label?.trim().orEmpty(),
                artworkUrl = upgradeArtworkUrl(rawArtwork, targetSize = 300),
                category = entry.category?.attributes?.label?.trim().orEmpty(),
                isExplicit = entry.contentType?.attributes?.label?.contains("expl", ignoreCase = true) == true,
            )
        }
    }

    private fun extractLargestArtwork(imageElement: JsonElement?): String {
        if (imageElement == null) return ""
        return when (imageElement) {
            is JsonArray -> imageElement.lastOrNull()
                ?.let { NetworkJson.decodeFromJsonElement<RssLabelDto>(it).label.trim() }
                .orEmpty()
            else -> NetworkJson.decodeFromJsonElement<RssLabelDto>(imageElement).label.trim()
        }
    }

    suspend fun fetchTopPodcasts(countryCode: String, limit: Int = 25): List<ChartPodcast> {
        val coercedLimit = limit.coerceIn(1, 100)
        return fetchWithUsFallback(countryCode) { storefront ->
            fetchTopPodcastsForStorefront(storefront, coercedLimit)
        }
    }

    private suspend fun <T> fetchWithUsFallback(
        countryCode: String,
        fetch: suspend (String) -> List<T>,
    ): List<T> {
        val code = resolveDeviceCountryCode(countryCode)
        val primary = try {
            fetch(code)
        } catch (error: IOException) {
            if (code == "us") throw error
            emptyList()
        }
        if (primary.isNotEmpty() || code == "us") return primary
        return fetch("us")
    }

    private suspend fun fetchTopPodcastsForStorefront(
        storefrontCode: String,
        limit: Int,
    ): List<ChartPodcast> {
        val url = APPLE_TOP_PODCASTS_URL.format(Locale.ROOT, storefrontCode, limit)
        val rawJson = fetchText(url = url, errorPrefix = "Top charts unavailable")
        val response = NetworkJson.decodeFromString<AppleChartResponse>(rawJson)
        return response.feed.results.mapIndexedNotNull { index, item ->
            val id = item.id.trim()
            val title = item.name.trim()
            if (id.isBlank() || title.isBlank()) return@mapIndexedNotNull null
            ChartPodcast(
                rank = index + 1,
                appleId = id,
                title = title,
                author = item.artistName.trim(),
                artworkUrl = upgradeArtworkUrl(item.artworkUrl100, targetSize = 600),
                category = item.genres.firstOrNull()?.name.orEmpty(),
                isExplicit = item.contentAdvisoryRating?.contains("expl", ignoreCase = true) == true,
            )
        }
    }

    suspend fun lookupPodcastById(appleId: String): DirectoryPodcast? {
        val trimmed = appleId.trim()
        if (trimmed.isBlank()) return null
        val rawJson = fetchText(url = ITUNES_LOOKUP_URL, errorPrefix = "Podcast lookup failed") {
            parameter("id", trimmed)
            parameter("entity", "podcast")
        }
        val response = NetworkJson.decodeFromString<ItunesSearchResponse>(rawJson)
        return response.results.firstNotNullOfOrNull { it.toDirectoryPodcast() }
    }

    suspend fun downloadFile(url: String, destination: File) {
        val validatedUrl = validateDownloadUrl(url)
        destination.parentFile?.mkdirs()
        val tempFile = File(destination.parentFile, "${destination.name}.part")
        var succeeded = false
        try {
            val bytesWritten = httpClient.prepareGet(validatedUrl) {
                retry {
                    maxRetries = 0
                }
                timeout {
                    requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                }
            }.execute { response ->
                validateDownloadResponse(response)
                streamToFile(channel = response.bodyAsChannel(), target = tempFile)
            }
            if (bytesWritten <= 0L) {
                tempFile.delete()
                throw IOException("Downloaded file was empty")
            }
            Files.move(
                tempFile.toPath(),
                destination.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
            succeeded = true
        } finally {
            if (!succeeded) {
                tempFile.delete()
            }
        }
    }

    private suspend fun fetchText(
        url: String,
        errorPrefix: String,
        configure: HttpRequestBuilder.() -> Unit = {},
    ): String {
        val response = httpClient.get(url, configure)
        if (!response.status.isSuccess()) {
            throw IOException("$errorPrefix (HTTP ${response.status.value})")
        }
        return response.bodyAsText()
    }

    private fun validateDownloadResponse(response: HttpResponse) {
        if (!response.status.isSuccess()) {
            throw IOException("Download failed (HTTP ${response.status.value})")
        }
        val mimeType = response.contentType()?.let {
            "${it.contentType}/${it.contentSubtype}".lowercase(Locale.ROOT)
        }
        if (mimeType != null && mimeType in REJECTED_DOWNLOAD_MIME_TYPES) {
            throw IOException("Audio file unavailable")
        }
    }

    private fun validateDownloadUrl(url: String): String {
        val trimmed = url.trim()
        val hasHttpScheme = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        require(trimmed.isNotBlank() && hasHttpScheme) { "Invalid download URL" }
        return trimmed
    }

    private suspend fun streamToFile(channel: ByteReadChannel, target: File): Long {
        var totalBytes = 0L
        target.outputStream().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (!channel.isClosedForRead) {
                currentCoroutineContext().ensureActive()
                val bytesRead = channel.readAvailable(buffer, 0, buffer.size)
                if (bytesRead > 0) {
                    output.write(buffer, 0, bytesRead)
                    totalBytes += bytesRead
                } else if (bytesRead < 0) {
                    break
                }
            }
            output.flush()
        }
        return totalBytes
    }

    companion object {
        private const val ITUNES_SEARCH_URL = "https://itunes.apple.com/search"
        private const val ITUNES_LOOKUP_URL = "https://itunes.apple.com/lookup"
        private const val APPLE_TOP_PODCASTS_URL =
            "https://rss.marketingtools.apple.com/api/v2/%s/podcasts/top/%d/podcasts.json"
        private const val ITUNES_GENRE_TOP_PODCASTS_URL =
            "https://itunes.apple.com/%s/rss/toppodcasts/limit=%d/genre=%d/json"
        private val ARTWORK_SIZE_REGEX = Regex("""/\d+x\d+bb\.(png|jpg)""", RegexOption.IGNORE_CASE)
        private const val DEFAULT_BUFFER_SIZE = 16 * 1024
        private val REJECTED_DOWNLOAD_MIME_TYPES = setOf(
            "text/html",
            "text/xml",
            "text/plain",
            "application/xml",
            "application/rss+xml",
            "application/json",
        )

        private fun upgradeArtworkUrl(raw: String, targetSize: Int): String =
            raw.replace(ARTWORK_SIZE_REGEX, "/${targetSize}x${targetSize}bb.jpg")
    }
}

private fun ItunesPodcastDto.toDirectoryPodcast(): DirectoryPodcast? {
    val cleanFeedUrl = feedUrl?.trim().orEmpty()
    if (cleanFeedUrl.isBlank()) return null
    return DirectoryPodcast(
        feedUrl = cleanFeedUrl,
        title = collectionName.orEmpty().ifBlank { trackName.orEmpty() },
        author = artistName.orEmpty(),
        artworkUrl = artworkUrl600.orEmpty().ifBlank { artworkUrl100.orEmpty() },
        category = primaryGenreName.orEmpty(),
        episodeCount = trackCount ?: 0,
    )
}

@Serializable
private data class ItunesSearchResponse(
    val results: List<ItunesPodcastDto> = emptyList(),
)

@Serializable
private data class ItunesPodcastDto(
    val feedUrl: String? = null,
    val collectionName: String? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val artworkUrl600: String? = null,
    val artworkUrl100: String? = null,
    val primaryGenreName: String? = null,
    val trackCount: Int? = null,
)

@Serializable
private data class ItunesGenreRssResponse(
    val feed: ItunesGenreFeedDto? = null,
)

@Serializable
private data class ItunesGenreFeedDto(
    val entry: JsonElement? = null,
)

@Serializable
private data class ItunesGenreEntryDto(
    val id: RssIdDto? = null,
    @SerialName("im:name") val name: RssLabelDto? = null,
    @SerialName("im:artist") val artist: RssLabelDto? = null,
    @SerialName("im:image") val image: JsonElement? = null,
    val category: RssCategoryDto? = null,
    @SerialName("im:contentType") val contentType: RssCategoryDto? = null,
)

@Serializable
private data class RssLabelDto(
    val label: String = "",
)

@Serializable
private data class RssIdDto(
    val attributes: RssIdAttributesDto? = null,
)

@Serializable
private data class RssIdAttributesDto(
    @SerialName("im:id") val id: String = "",
)

@Serializable
private data class RssCategoryDto(
    val attributes: RssLabelDto? = null,
)

@Serializable
private data class AppleChartResponse(
    val feed: AppleChartFeed = AppleChartFeed(),
)

@Serializable
private data class AppleChartFeed(
    val results: List<AppleChartPodcastDto> = emptyList(),
)

@Serializable
private data class AppleChartPodcastDto(
    val id: String = "",
    val name: String = "",
    val artistName: String = "",
    val artworkUrl100: String = "",
    val genres: List<AppleChartGenreDto> = emptyList(),
    val contentAdvisoryRating: String? = null,
)

@Serializable
private data class AppleChartGenreDto(
    val name: String = "",
)
