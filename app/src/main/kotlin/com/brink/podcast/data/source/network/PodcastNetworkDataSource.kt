package com.brink.podcast.data.source.network

import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.utils.io.readAvailable
import kotlinx.serialization.Serializable
import java.io.File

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

        val rawJson = httpClient.get(ITUNES_SEARCH_URL) {
            parameter("media", "podcast")
            parameter("term", trimmed)
            parameter("limit", limit.coerceIn(1, 100))
        }.bodyAsText()

        val response = NetworkJson.decodeFromString<ItunesSearchResponse>(rawJson)
        return response.results.mapNotNull { item ->
            val feedUrl = item.feedUrl?.trim().orEmpty()
            if (feedUrl.isBlank()) return@mapNotNull null
            DirectoryPodcast(
                feedUrl = feedUrl,
                title = item.collectionName.orEmpty().ifBlank { item.trackName.orEmpty() },
                author = item.artistName.orEmpty(),
                artworkUrl = item.artworkUrl600.orEmpty().ifBlank { item.artworkUrl100.orEmpty() },
                category = item.primaryGenreName.orEmpty(),
                episodeCount = item.trackCount ?: 0,
            )
        }
    }

    suspend fun fetchTopPodcasts(countryCode: String, limit: Int = 25): List<ChartPodcast> {
        val code = countryCode.trim().lowercase().ifBlank { "us" }
        val url = APPLE_TOP_PODCASTS_URL.format(code, limit.coerceIn(1, 100))
        val rawJson = httpClient.get(url).bodyAsText()
        val response = NetworkJson.decodeFromString<AppleChartResponse>(rawJson)
        return response.feed.results.mapIndexedNotNull { index, item ->
            val id = item.id.trim()
            val title = item.name.trim()
            if (id.isBlank() || title.isBlank()) return@mapIndexedNotNull null
            val upgradedArtwork = item.artworkUrl100
                .replace("/100x100bb.png", "/600x600bb.jpg")
                .replace("/100x100bb.jpg", "/600x600bb.jpg")
            ChartPodcast(
                rank = index + 1,
                appleId = id,
                title = title,
                author = item.artistName.trim(),
                artworkUrl = upgradedArtwork,
                category = item.genres.firstOrNull()?.name.orEmpty(),
                isExplicit = item.contentAdvisoryRating?.contains("expl", ignoreCase = true) == true,
            )
        }
    }

    suspend fun lookupPodcastById(appleId: String): DirectoryPodcast? {
        val trimmed = appleId.trim()
        if (trimmed.isBlank()) return null
        val rawJson = httpClient.get(ITUNES_LOOKUP_URL) {
            parameter("id", trimmed)
            parameter("entity", "podcast")
        }.bodyAsText()
        val response = NetworkJson.decodeFromString<ItunesSearchResponse>(rawJson)
        val item = response.results.firstOrNull { !it.feedUrl.isNullOrBlank() } ?: return null
        val feedUrl = item.feedUrl?.trim().orEmpty()
        if (feedUrl.isBlank()) return null
        return DirectoryPodcast(
            feedUrl = feedUrl,
            title = item.collectionName.orEmpty().ifBlank { item.trackName.orEmpty() },
            author = item.artistName.orEmpty(),
            artworkUrl = item.artworkUrl600.orEmpty().ifBlank { item.artworkUrl100.orEmpty() },
            category = item.primaryGenreName.orEmpty(),
            episodeCount = item.trackCount ?: 0,
        )
    }

    suspend fun downloadFile(url: String, destination: File) {
        destination.parentFile?.mkdirs()
        val tempFile = File(destination.parentFile, "${destination.name}.part")
        var succeeded = false
        try {
            httpClient.prepareGet(url).execute { response ->
                check(response.status.value in 200..299) {
                    "Download failed (HTTP ${response.status.value})"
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
            if (destination.exists()) destination.delete()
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

    companion object {
        private const val ITUNES_SEARCH_URL = "https://itunes.apple.com/search"
        private const val ITUNES_LOOKUP_URL = "https://itunes.apple.com/lookup"
        private const val APPLE_TOP_PODCASTS_URL =
            "https://rss.marketingtools.apple.com/api/v2/%s/podcasts/top/%d/podcasts.json"
        private const val DEFAULT_BUFFER_SIZE = 16 * 1024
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
