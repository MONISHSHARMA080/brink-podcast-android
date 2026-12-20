package com.brink.podcast.data.repository

import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.data.source.network.PodcastNetworkDataSource
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

@Suppress("TooGenericExceptionCaught") // Intentional Result wrapper for I/O and parser failures while rethrowing cancellation
internal inline fun <R> runCatchingCancellable(block: () -> R): Result<R> =
    try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        Result.failure(e)
    }

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultPodcastRepository(
    private val podcastDao: PodcastDao,
    private val episodeDao: EpisodeDao,
    private val networkDataSource: PodcastNetworkDataSource,
    private val sampleSeedData: SampleSeedData,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PodcastRepository {

    override fun observePodcasts(): Flow<List<Podcast>> =
        podcastDao.observePodcasts()
            .onStart { sampleSeedData.seedIfEmpty() }
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observePodcast(podcastId: String): Flow<Podcast?> =
        podcastDao.observePodcast(podcastId)
            .map { it?.toDomain() }
            .flowOn(ioDispatcher)

    override suspend fun fetchPodcastPreview(feedUrl: String): Result<PodcastPreview> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val parsed = networkDataSource.fetchFeed(normalizeFeedUrl(feedUrl))
                PodcastPreview(
                    podcast = parsed.podcast.copy(isSubscribed = false),
                    episodes = parsed.episodes,
                )
            }
        }

    override suspend fun subscribeByFeedUrl(feedUrl: String): Result<Podcast> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val parsed = networkDataSource.fetchFeed(normalizeFeedUrl(feedUrl))
                val existingPodcast = podcastDao.getPodcast(parsed.podcast.id)
                val mergedArtworkUrl = parsed.podcast.artworkUrl.ifBlank {
                    existingPodcast?.artworkUrl.orEmpty()
                }
                val mergedPodcast = parsed.podcast.copy(
                    artworkUrl = mergedArtworkUrl,
                    isSubscribed = true,
                    isStarred = existingPodcast?.isStarred ?: false,
                    customPlaybackSpeed = existingPodcast?.customPlaybackSpeed,
                    customTrimSilence = existingPodcast?.customTrimSilence,
                    customVoiceBoost = existingPodcast?.customVoiceBoost,
                    introSkipSeconds = existingPodcast?.introSkipSeconds ?: 0,
                    outroSkipSeconds = existingPodcast?.outroSkipSeconds ?: 0,
                )
                val existingEpisodes = episodeDao.getEpisodesForPodcast(mergedPodcast.id)
                    .associateBy { it.id }

                val mergedEpisodes = parsed.episodes.map { episode ->
                    val existing = existingEpisodes[episode.id]
                    val effectivePodcastArtworkUrl = episode.podcastArtworkUrl.ifBlank { mergedArtworkUrl }
                    if (existing != null) {
                        episode.copy(
                            podcastArtworkUrl = effectivePodcastArtworkUrl,
                            artworkUrl = episode.artworkUrl.ifBlank { existing.artworkUrl },
                            localFilePath = existing.localFilePath,
                            positionMs = existing.positionMs,
                            isPlayed = existing.isPlayed,
                            isStarred = existing.isStarred,
                        )
                    } else {
                        episode.copy(podcastArtworkUrl = effectivePodcastArtworkUrl)
                    }
                }

                podcastDao.upsertPodcast(PodcastEntity.fromDomain(mergedPodcast))
                if (mergedEpisodes.isNotEmpty()) {
                    episodeDao.upsertEpisodes(mergedEpisodes.map(EpisodeEntity::fromDomain))
                }

                mergedPodcast.copy(unplayedCount = mergedEpisodes.count { !it.isPlayed })
            }
        }

    override suspend fun refreshPodcast(podcastId: String): Result<Unit> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val podcast = podcastDao.getPodcast(podcastId)
                    ?: error("Podcast not found: $podcastId")
                val _ = subscribeByFeedUrl(podcast.feedUrl).getOrThrow()
                Unit
            }
        }

    override suspend fun refreshAllPodcasts(): Result<Unit> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val podcasts = podcastDao.getAllPodcasts()
                var succeededCount = 0
                var firstFailure: Throwable? = null
                for (podcast in podcasts) {
                    val result = refreshPodcast(podcast.id)
                    if (result.isSuccess) {
                        succeededCount++
                    } else if (firstFailure == null) {
                        firstFailure = result.exceptionOrNull()
                    }
                }
                if (podcasts.isNotEmpty() && succeededCount == 0 && firstFailure != null) {
                    throw firstFailure
                }
            }
        }

    override suspend fun toggleStarred(podcastId: String) = withContext(ioDispatcher) {
        podcastDao.toggleStarred(podcastId)
    }

    override suspend fun updateShowSettings(
        podcastId: String,
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    ) = withContext(ioDispatcher) {
        podcastDao.updateShowSettings(
            podcastId = podcastId,
            customPlaybackSpeed = customPlaybackSpeed,
            customTrimSilence = customTrimSilence,
            customVoiceBoost = customVoiceBoost,
            introSkipSeconds = introSkipSeconds.coerceAtLeast(0),
            outroSkipSeconds = outroSkipSeconds.coerceAtLeast(0),
        )
    }

    override suspend fun unsubscribe(podcastId: String) = withContext(ioDispatcher) {
        val episodes = episodeDao.getEpisodesForPodcast(podcastId)
        episodes.forEach { episode ->
            episode.localFilePath?.let { path ->
                val _ = runCatching { File(path).delete() }
            }
        }
        podcastDao.deletePodcast(podcastId)
    }

    override suspend fun searchDirectory(query: String): Result<List<DirectoryPodcast>> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                networkDataSource.searchDirectory(query)
            }
        }

    override suspend fun importOpml(opmlXml: String): Result<Int> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val feedUrls = extractOpmlFeedUrls(opmlXml)
                var importedCount = 0
                for (feedUrl in feedUrls) {
                    if (subscribeByFeedUrl(feedUrl).isSuccess) {
                        importedCount++
                    }
                }
                importedCount
            }
        }

    private fun extractOpmlFeedUrls(opmlXml: String): List<String> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            val _ = runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            val _ = runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        val document = factory.newDocumentBuilder()
            .parse(InputSource(StringReader(opmlXml.trimStart('\uFEFF', ' ', '\n', '\r', '\t'))))
        val outlines = document.getElementsByTagName("outline")
        val urls = LinkedHashSet<String>()
        for (index in 0 until outlines.length) {
            val element = outlines.item(index) as? Element ?: continue
            val xmlUrl = element.getAttribute("xmlUrl").trim()
                .ifBlank { element.getAttribute("xmlurl").trim() }
            if (xmlUrl.isNotBlank()) {
                urls.add(xmlUrl)
            }
        }
        return urls.toList()
    }
}
