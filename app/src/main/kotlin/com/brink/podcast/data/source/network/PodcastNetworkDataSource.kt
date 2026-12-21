package com.brink.podcast.data.source.network

import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale

@SingleIn(AppScope::class)
@Inject
class PodcastNetworkDataSource(
    private val httpClient: HttpClient,
    private val rssParser: PodcastRssParser,
) {

    suspend fun fetchFeed(feedUrl: String): ParsedFeed {
        val xml = httpClient.get(feedUrl).bodyAsText()
        return rssParser.parse(xml = xml, feedUrl = feedUrl)
    }

    suspend fun searchDirectory(query: String, limit: Int = 25): List<DirectoryPodcast> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()

        val response = httpClient.get(ITUNES_SEARCH_URL) {
            parameter("media", "podcast")
            parameter("term", trimmed)
            parameter("limit", limit.coerceIn(1, 100))
        }.body<ItunesSearchResponse>()

        return response.results.mapNotNull { it.toDirectoryPodcastOrNull() }
    }

    suspend fun fetchTopPodcasts(countryCode: String, limit: Int = 25): List<ChartPodcast> {
        val normalized = countryCode.trim().lowercase(Locale.US)
        val code = if (COUNTRY_CODE_REGEX.matches(normalized)) normalized else DEFAULT_COUNTRY_CODE
        val url = String.format(Locale.US, APPLE_TOP_PODCASTS_URL, code, limit.coerceIn(1, 100))
        val response = httpClient.get(url).body<AppleChartResponse>()
        return response.feed.results.mapIndexedNotNull { index, item ->
            val id = item.id.trim()
            val title = item.name.trim()
            if (id.isBlank() || title.isBlank()) return@mapIndexedNotNull null
            ChartPodcast(
                rank = index + 1,
                appleId = id,
                title = title,
                author = item.artistName.trim(),
                artworkUrl = upgradeAppleArtworkUrl(item.artworkUrl100),
                category = item.genres.firstOrNull()?.name.orEmpty(),
                isExplicit = item.contentAdvisoryRating?.contains(EXPLICIT_TOKEN, ignoreCase = true) == true,
            )
        }
    }

    suspend fun lookupPodcastById(appleId: String): DirectoryPodcast? {
        val trimmed = appleId.trim()
        if (trimmed.isBlank()) return null
        val response = httpClient.get(ITUNES_LOOKUP_URL) {
            parameter("id", trimmed)
            parameter("entity", "podcast")
        }.body<ItunesSearchResponse>()
        return response.results.firstNotNullOfOrNull { it.toDirectoryPodcastOrNull() }
    }

    suspend fun downloadFile(url: String, destination: File) {
        val parentDir = destination.parentFile
        parentDir?.mkdirs()
        val tempFile = File.createTempFile("${destination.name}.", ".part", parentDir)
        var succeeded = false
        try {
            httpClient.prepareGet(url) {
                timeout {
                    requestTimeoutMillis = Long.MAX_VALUE
                }
            }.execute { response ->
                check(response.status.isSuccess()) {
                    "HTTP ${response.status.value} downloading episode"
                }
                val channel = response.bodyAsChannel()
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (!channel.isClosedForRead) {
                        val bytesRead = channel.readAvailable(buffer, 0, buffer.size)
                        if (bytesRead > 0) {
                            output.write(buffer, 0, bytesRead)
                        } else if (bytesRead < 0) {
                            break
                        }
                    }
                    output.flush()
                }
            }
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }
            succeeded = true
        } finally {
            if (!succeeded) {
                tempFile.delete()
            }
        }
    }

    private fun upgradeAppleArtworkUrl(url: String): String =
        url.replace(APPLE_ARTWORK_SIZE_REGEX, "/600x600bb.jpg")

    companion object {
        private const val ITUNES_SEARCH_URL = "https://itunes.apple.com/search"
        private const val ITUNES_LOOKUP_URL = "https://itunes.apple.com/lookup"
        private const val APPLE_TOP_PODCASTS_URL =
            "https://rss.marketingtools.apple.com/api/v2/%s/podcasts/top/%d/podcasts.json"
        private const val DEFAULT_COUNTRY_CODE = "us"
        private const val EXPLICIT_TOKEN = "expl"
        private const val DEFAULT_BUFFER_SIZE = 16 * 1024
        private val COUNTRY_CODE_REGEX = Regex("^[a-z]{2}$")
        private val APPLE_ARTWORK_SIZE_REGEX = Regex("/\\d+x\\d+bb\\.(png|jpg|jpeg|webp)$")
    }
}

@Serializable
private data class ItunesSearchResponse(
    val resultCount: Int = 0,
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
) {
    fun toDirectoryPodcastOrNull(): DirectoryPodcast? {
        val normalizedFeedUrl = feedUrl?.trim().orEmpty()
        if (normalizedFeedUrl.isBlank()) return null
        return DirectoryPodcast(
            feedUrl = normalizedFeedUrl,
            title = collectionName.orEmpty().ifBlank { trackName.orEmpty() },
            author = artistName.orEmpty(),
            artworkUrl = artworkUrl600.orEmpty().ifBlank { artworkUrl100.orEmpty() },
            category = primaryGenreName.orEmpty(),
            episodeCount = trackCount ?: 0,
        )
    }
}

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
