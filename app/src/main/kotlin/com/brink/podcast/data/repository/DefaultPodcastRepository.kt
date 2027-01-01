package com.brink.podcast.data.repository

import androidx.room.withTransaction
import com.brink.podcast.data.source.local.BrinkDatabase
import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.data.source.network.PodcastNetworkDataSource
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.model.resolveDeviceCountryCode
import com.brink.podcast.model.runSuspendCatching
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

private data class TimedCacheEntry<T>(
    val value: T,
    val expiresAtMs: Long,
)

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultPodcastRepository(
    private val database: BrinkDatabase,
    private val podcastDao: PodcastDao,
    private val episodeDao: EpisodeDao,
    private val networkDataSource: PodcastNetworkDataSource,
    private val sampleSeedData: SampleSeedData,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PodcastRepository {

    private val backgroundScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val topChartsCache = ConcurrentHashMap<String, TimedCacheEntry<List<ChartPodcast>>>()
    private val genreChartsCache = ConcurrentHashMap<String, TimedCacheEntry<List<ChartPodcast>>>()
    private val lookupCache = ConcurrentHashMap<String, TimedCacheEntry<DirectoryPodcast>>()

    override fun observePodcasts(): Flow<List<Podcast>> =
        podcastDao.observePodcasts()
            .onStart { sampleSeedData.seedIfEmpty() }
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override fun observePodcast(podcastId: String): Flow<Podcast?> =
        podcastDao.observePodcast(podcastId)
            .map { it?.toDomain() }
            .distinctUntilChanged()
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
                syncFeed(feedUrl = feedUrl)
            }
        }

    private suspend fun syncFeed(feedUrl: String): Podcast {
        val parsed = networkDataSource.fetchFeed(normalizeFeedUrl(feedUrl))
        return database.withTransaction {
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

            val mergedEntities = parsed.episodes.map { episode ->
                val existing = existingEpisodes[episode.id]
                val effectivePodcastArtworkUrl = episode.podcastArtworkUrl.ifBlank { mergedArtworkUrl }
                val merged = if (existing != null) {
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
                EpisodeEntity.fromDomain(merged)
            }

            podcastDao.upsertPodcast(PodcastEntity.fromDomain(mergedPodcast))
            val changedEntities = mergedEntities.filter { entity ->
                existingEpisodes[entity.id] != entity
            }
            if (changedEntities.isNotEmpty()) {
                episodeDao.upsertEpisodes(changedEntities)
            }

            mergedPodcast.copy(unplayedCount = mergedEntities.count { !it.isPlayed })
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
                syncFeed(feedUrl = feedUrl)
                Unit
            }
        }

    override suspend fun refreshAllPodcasts(): Result<Unit> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val podcasts = podcastDao.getAllPodcasts()
                if (podcasts.isEmpty()) return@runSuspendCatching
                val semaphore = Semaphore(MAX_CONCURRENT_REFRESHES)
                val results = coroutineScope {
                    podcasts.map { podcast ->
                        async {
                            semaphore.withPermit {
                                runSuspendCatching {
                                    val feedUrl = podcast.feedUrl.trim()
                                    if (feedUrl.isEmpty()) error("Missing RSS feed URL")
                                    syncFeed(feedUrl = feedUrl)
                                }
                            }
                        }
                    }.awaitAll()
                }
                val succeededCount = results.count { it.isSuccess }
                val firstFailure = results.firstOrNull { it.isFailure }?.exceptionOrNull()
                if (succeededCount == 0 && firstFailure != null) {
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
                runSuspendCatching { File(path).delete() }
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
                topChartsCache.getValid(key)?.let { return@runSuspendCatching it }
                val fetched = networkDataSource.fetchTopPodcasts(countryCode = countryCode, limit = limit)
                if (fetched.isNotEmpty()) {
                    topChartsCache.putWithTtl(key, fetched, CHARTS_CACHE_TTL_MS)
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
                genreChartsCache.getValid(key)?.let { return@runSuspendCatching it }
                val merged = fetchLocalAndUs(
                    localCountry = localCountry,
                    fetch = { storefront ->
                        networkDataSource.fetchTopPodcastsByGenre(
                            countryCode = storefront,
                            genreId = genreId,
                            limit = limit,
                        )
                    },
                    merge = { local, global ->
                        interleaveUnique(local, global, key = { it.appleId }, title = { it.title })
                    },
                )
                if (merged.isNotEmpty()) {
                    genreChartsCache.putWithTtl(key, merged, CHARTS_CACHE_TTL_MS)
                }
                merged
            }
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
                fetchLocalAndUs(
                    localCountry = localCountry,
                    fetch = { storefront ->
                        networkDataSource.searchDirectoryByGenre(
                            query = query,
                            genreId = genreId,
                            countryCode = storefront,
                            limit = limit,
                            offset = offset,
                        )
                    },
                    merge = { local, global ->
                        interleaveUnique(local, global, key = { it.feedUrl }, title = { it.title })
                    },
                )
            }
        }

    private suspend fun <T> fetchLocalAndUs(
        localCountry: String,
        fetch: suspend (String) -> List<T>,
        merge: (List<T>, List<T>) -> List<T>,
    ): List<T> = coroutineScope {
        val localDeferred = async { runSuspendCatching { fetch(localCountry) } }
        val globalDeferred = if (localCountry == "us") {
            null
        } else {
            async { runSuspendCatching { fetch("us") } }
        }
        val localResult = localDeferred.await()
        val globalResult = globalDeferred?.await()
        if (localResult.isFailure && (globalResult == null || globalResult.isFailure)) {
            throw localResult.exceptionOrNull()
                ?: globalResult?.exceptionOrNull()
                ?: IllegalStateException("Network request failed")
        }
        merge(localResult.getOrDefault(emptyList()), globalResult?.getOrDefault(emptyList()).orEmpty())
    }

    private inline fun <T> interleaveUnique(
        local: List<T>,
        global: List<T>,
        key: (T) -> String,
        title: (T) -> String,
    ): List<T> {
        val result = ArrayList<T>(local.size + global.size)
        val seenKeys = HashSet<String>()
        val seenTitles = HashSet<String>()
        val maxLen = maxOf(local.size, global.size)
        for (index in 0 until maxLen) {
            local.getOrNull(index)?.let { item ->
                if (seenKeys.add(key(item)) && seenTitles.add(title(item).trim().lowercase())) {
                    result.add(item)
                }
            }
            global.getOrNull(index)?.let { item ->
                if (seenKeys.add(key(item)) && seenTitles.add(title(item).trim().lowercase())) {
                    result.add(item)
                }
            }
        }
        return result
    }

    override suspend fun lookupPodcastById(appleId: String): Result<DirectoryPodcast> =
        withContext(ioDispatcher) {
            runSuspendCatching {
                val normalizedId = appleId.trim()
                lookupCache.getValid(normalizedId)?.let { return@runSuspendCatching it }
                val resolved = networkDataSource.lookupPodcastById(normalizedId)
                    ?: error("Could not resolve podcast feed")
                lookupCache.putWithTtl(normalizedId, resolved, LOOKUP_CACHE_TTL_MS)
                resolved
            }
        }

    private fun <T> ConcurrentHashMap<String, TimedCacheEntry<T>>.getValid(key: String): T? {
        val entry = this[key] ?: return null
        if (System.currentTimeMillis() >= entry.expiresAtMs) {
            remove(key, entry)
            return null
        }
        return entry.value
    }

    private fun <T> ConcurrentHashMap<String, TimedCacheEntry<T>>.putWithTtl(
        key: String,
        value: T,
        ttlMs: Long,
    ) {
        if (size >= MAX_CACHE_ENTRIES) {
            val now = System.currentTimeMillis()
            entries.removeIf { it.value.expiresAtMs <= now }
            if (size >= MAX_CACHE_ENTRIES) {
                entries.minByOrNull { it.value.expiresAtMs }?.let { oldest ->
                    remove(oldest.key, oldest.value)
                }
            }
        }
        this[key] = TimedCacheEntry(value = value, expiresAtMs = System.currentTimeMillis() + ttlMs)
    }

    companion object {
        private const val MAX_CONCURRENT_REFRESHES = 4
        private const val MAX_CACHE_ENTRIES = 128
        private const val CHARTS_CACHE_TTL_MS = 20L * 60L * 1_000L
        private const val LOOKUP_CACHE_TTL_MS = 24L * 60L * 60L * 1_000L
    }
}

private const val ONBOARDING_FAST_GRACE_MS: Long = 250L
private const val MAX_CONCURRENT_ONBOARDING_SUBSCRIBES = 4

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
    val semaphore = Semaphore(MAX_CONCURRENT_ONBOARDING_SUBSCRIBES)
    val remaining = AtomicInteger(uniqueUrls.size)
    uniqueUrls.forEach { url ->
        backgroundScope.launch {
            try {
                val success = semaphore.withPermit { subscribeSingle(url).isSuccess }
                results.trySend(success)
            } finally {
                if (remaining.decrementAndGet() == 0) {
                    results.close()
                }
            }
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
