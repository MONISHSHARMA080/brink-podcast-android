package com.brink.podcast.data.repository

import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.model.resolveDeviceCountryCode
import com.brink.podcast.model.runSuspendCatching
import com.brink.podcast.data.source.network.PodcastNetworkDataSource
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap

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

    private val backgroundScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val topChartsCache = ConcurrentHashMap<String, List<ChartPodcast>>()
    private val genreChartsCache = ConcurrentHashMap<String, List<ChartPodcast>>()
    private val lookupCache = ConcurrentHashMap<String, DirectoryPodcast>()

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
            runSuspendCatching {
                val parsed = networkDataSource.fetchFeed(normalizeFeedUrl(feedUrl))
                PodcastPreview(
                    podcast = parsed.podcast.copy(isSubscribed = false),
                    episodes = parsed.episodes,
                )
            }
        }

    override suspend fun subscribeByFeedUrl(feedUrl: String): Result<Podcast> =
        withContext(ioDispatcher) {
            runSuspendCatching {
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

    override suspend fun subscribeFeedsForOnboarding(
        feedUrls: List<String>,
        maxWaitMs: Long,
    ): Boolean = subscribeFeedsBatch(
        feedUrls = feedUrls,
        maxWaitMs = maxWaitMs,
        graceWindowMs = ONBOARDING_FAST_GRACE_MS,
        backgroundScope = backgroundScope,
        subscribeSingle = { url -> subscribeByFeedUrl(url) },
    )

    override suspend fun refreshPodcast(podcastId: String): Result<Unit> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val podcast = podcastDao.getPodcast(podcastId)
                    ?: error("Podcast not found: $podcastId")
                val feedUrl = podcast.feedUrl.trim()
                if (feedUrl.isEmpty()) error("Missing RSS feed URL")
                val _ = subscribeByFeedUrl(feedUrl).getOrThrow()
                Unit
            }
        }

    override suspend fun refreshAllPodcasts(): Result<Unit> =
        withContext(ioDispatcher) {
            runSuspendCatching {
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
                val _ = runSuspendCatching { File(path).delete() }
            }
        }
        podcastDao.deletePodcast(podcastId)
    }

    override suspend fun searchDirectory(query: String): Result<List<DirectoryPodcast>> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                networkDataSource.searchDirectory(query)
            }
        }

    override suspend fun fetchTopPodcasts(countryCode: String, limit: Int): Result<List<ChartPodcast>> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val key = "${countryCode.trim().lowercase()}_$limit"
                topChartsCache[key]?.let { return@runSuspendCatching it }
                val fetched = networkDataSource.fetchTopPodcasts(countryCode = countryCode, limit = limit)
                if (fetched.isNotEmpty()) {
                    topChartsCache[key] = fetched
                }
                fetched
            }
        }

    override suspend fun fetchTopPodcastsByGenre(
        countryCode: String,
        genreId: Int,
        limit: Int,
    ): Result<List<ChartPodcast>> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val localCountry = resolveDeviceCountryCode(countryCode)
                val key = "merged_${localCountry}_${genreId}_$limit"
                genreChartsCache[key]?.let { return@runSuspendCatching it }
                val merged = fetchMergedGenreCharts(localCountry, genreId, limit)
                if (merged.isNotEmpty()) {
                    genreChartsCache[key] = merged
                }
                merged
            }
        }

    private suspend fun fetchMergedGenreCharts(
        localCountry: String,
        genreId: Int,
        limit: Int,
    ): List<ChartPodcast> = coroutineScope {
        val localDeferred = async {
            runSuspendCatching {
                networkDataSource.fetchTopPodcastsByGenre(
                    countryCode = localCountry,
                    genreId = genreId,
                    limit = limit,
                )
            }.getOrDefault(emptyList())
        }
        val globalDeferred = if (localCountry == "us") {
            null
        } else {
            async {
                runSuspendCatching {
                    networkDataSource.fetchTopPodcastsByGenre(
                        countryCode = "us",
                        genreId = genreId,
                        limit = limit,
                    )
                }.getOrDefault(emptyList())
            }
        }
        interleaveChartPodcasts(localDeferred.await(), globalDeferred?.await().orEmpty())
    }

    override suspend fun searchDirectoryByGenre(
        query: String,
        genreId: Int,
        limit: Int,
        offset: Int,
    ): Result<List<DirectoryPodcast>> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val localCountry = resolveDeviceCountryCode()
                coroutineScope {
                    val localDeferred = async {
                        runSuspendCatching {
                            networkDataSource.searchDirectoryByGenre(
                                query = query,
                                genreId = genreId,
                                countryCode = localCountry,
                                limit = limit,
                                offset = offset,
                            )
                        }.getOrDefault(emptyList())
                    }
                    val globalDeferred = if (localCountry == "us") {
                        null
                    } else {
                        async {
                            runSuspendCatching {
                                networkDataSource.searchDirectoryByGenre(
                                    query = query,
                                    genreId = genreId,
                                    countryCode = "us",
                                    limit = limit,
                                    offset = offset,
                                )
                            }.getOrDefault(emptyList())
                        }
                    }
                    interleaveDirectoryPodcasts(localDeferred.await(), globalDeferred?.await().orEmpty())
                }
            }
        }

    private fun interleaveChartPodcasts(
        localCharts: List<ChartPodcast>,
        globalCharts: List<ChartPodcast>,
    ): List<ChartPodcast> {
        val result = ArrayList<ChartPodcast>(localCharts.size + globalCharts.size)
        val seenIds = HashSet<String>()
        val seenTitles = HashSet<String>()
        val maxLen = maxOf(localCharts.size, globalCharts.size)
        for (index in 0 until maxLen) {
            localCharts.getOrNull(index)?.let { chart ->
                if (seenIds.add(chart.appleId) && seenTitles.add(chart.title.trim().lowercase())) {
                    result.add(chart)
                }
            }
            globalCharts.getOrNull(index)?.let { chart ->
                if (seenIds.add(chart.appleId) && seenTitles.add(chart.title.trim().lowercase())) {
                    result.add(chart)
                }
            }
        }
        return result
    }

    private fun interleaveDirectoryPodcasts(
        localResults: List<DirectoryPodcast>,
        globalResults: List<DirectoryPodcast>,
    ): List<DirectoryPodcast> {
        val result = ArrayList<DirectoryPodcast>(localResults.size + globalResults.size)
        val seenFeeds = HashSet<String>()
        val seenTitles = HashSet<String>()
        val maxLen = maxOf(localResults.size, globalResults.size)
        for (index in 0 until maxLen) {
            localResults.getOrNull(index)?.let { show ->
                if (seenFeeds.add(show.feedUrl) && seenTitles.add(show.title.trim().lowercase())) {
                    result.add(show)
                }
            }
            globalResults.getOrNull(index)?.let { show ->
                if (seenFeeds.add(show.feedUrl) && seenTitles.add(show.title.trim().lowercase())) {
                    result.add(show)
                }
            }
        }
        return result
    }

    override suspend fun lookupPodcastById(appleId: String): Result<DirectoryPodcast> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                lookupCache[appleId]?.let { return@runSuspendCatching it }
                val resolved = networkDataSource.lookupPodcastById(appleId)
                    ?: error("Could not resolve podcast feed")
                lookupCache[appleId] = resolved
                resolved
            }
        }
}

private const val ONBOARDING_FAST_GRACE_MS: Long = 250L

internal suspend fun subscribeFeedsBatch(
    feedUrls: List<String>,
    maxWaitMs: Long,
    graceWindowMs: Long,
    backgroundScope: CoroutineScope,
    subscribeSingle: suspend (String) -> Result<Podcast>,
): Boolean {
    val uniqueUrls = feedUrls.filter { it.isNotBlank() }.distinct()
    if (uniqueUrls.isEmpty()) return false
    val results = Channel<Boolean>(Channel.UNLIMITED)
    uniqueUrls.forEach { url ->
        backgroundScope.launch {
            val success = subscribeSingle(url).isSuccess
            results.trySend(success)
        }
    }
    return awaitOnboardingSubscriptions(
        results = results,
        totalCount = uniqueUrls.size,
        maxWaitMs = maxWaitMs,
        graceWindowMs = graceWindowMs,
    )
}

private suspend fun awaitOnboardingSubscriptions(
    results: Channel<Boolean>,
    totalCount: Int,
    maxWaitMs: Long,
    graceWindowMs: Long,
): Boolean {
    var completed = 0
    var succeeded = 0
    val completedWithinLimit = withTimeoutOrNull(maxWaitMs.coerceAtLeast(1L)) {
        while (completed < totalCount) {
            val isSuccess = results.receive()
            completed += 1
            if (isSuccess) {
                succeeded += 1
                break
            }
        }
        if (succeeded > 0 && completed < totalCount) {
            withTimeoutOrNull(graceWindowMs.coerceAtLeast(1L)) {
                while (completed < totalCount) {
                    if (results.receive()) succeeded += 1
                    completed += 1
                }
            }
        }
        true
    }
    return succeeded > 0 || completedWithinLimit == null
}
