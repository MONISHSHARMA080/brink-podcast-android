package com.brink.podcast.data.repository

import android.app.Application
import com.brink.podcast.data.source.local.BookmarkDao
import com.brink.podcast.data.source.local.BookmarkEntity
import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.runSuspendCatching
import com.brink.podcast.data.source.network.PodcastNetworkDataSource
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultEpisodeRepository(
    private val application: Application,
    private val podcastDao: PodcastDao,
    private val episodeDao: EpisodeDao,
    private val bookmarkDao: BookmarkDao,
    private val networkDataSource: PodcastNetworkDataSource,
    private val sampleSeedData: SampleSeedData,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : EpisodeRepository {

    private val _downloadingEpisodeIds = MutableStateFlow<Set<String>>(emptySet())
    override val downloadingEpisodeIds: StateFlow<Set<String>> = _downloadingEpisodeIds.asStateFlow()
    private val activeDownloadJobs = ConcurrentHashMap<String, Job>()

    override fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>> =
        episodeDao.observeEpisodesForPodcast(podcastId)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeAllEpisodes(): Flow<List<Episode>> =
        episodeDao.observeAllEpisodes()
            .onStart { sampleSeedData.seedIfEmpty() }
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeEpisode(episodeId: String): Flow<Episode?> =
        episodeDao.observeEpisode(episodeId)
            .map { it?.toDomain() }
            .flowOn(ioDispatcher)

    override fun observeBookmarks(episodeId: String): Flow<List<Bookmark>> =
        bookmarkDao.observeBookmarks(episodeId)
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override fun observeAllBookmarks(): Flow<List<Bookmark>> =
        bookmarkDao.observeAllBookmarks()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(ioDispatcher)

    override suspend fun updatePlaybackProgress(
        episodeId: String,
        positionMs: Long,
        isPlayed: Boolean,
    ) = withContext(ioDispatcher) {
        episodeDao.updatePlaybackProgress(
            episodeId = episodeId,
            positionMs = positionMs.coerceAtLeast(0L),
            isPlayed = isPlayed,
        )
    }

    override suspend fun markPlayed(episodeId: String, played: Boolean) =
        withContext(ioDispatcher) {
            episodeDao.markPlayed(episodeId = episodeId, played = played)
        }

    override suspend fun toggleStarred(episodeId: String) = withContext(ioDispatcher) {
        episodeDao.toggleStarred(episodeId)
    }

    override suspend fun downloadEpisode(episodeId: String): Result<String> {
        if (!tryMarkDownloading(episodeId)) {
            return Result.failure(IllegalStateException("Download already in progress"))
        }
        val currentJob = currentCoroutineContext()[Job]
        if (currentJob != null) {
            activeDownloadJobs[episodeId] = currentJob
        }
        return try {
            withContext(ioDispatcher) {
                runSuspendCatching {
                    val episode = episodeDao.getEpisode(episodeId)
                        ?: error("Episode unavailable for download")
                    val episodesDir = File(application.filesDir, "episodes")
                    val destination = File(episodesDir, "${episode.id}.mp3")
                    networkDataSource.downloadFile(url = episode.audioUrl, destination = destination)
                    episodeDao.updateLocalFilePath(
                        episodeId = episodeId,
                        localFilePath = destination.absolutePath,
                    )
                    withTimeoutOrNull(DOWNLOAD_COMMIT_SYNC_TIMEOUT_MS) {
                        episodeDao.observeEpisode(episodeId).first { !it?.localFilePath.isNullOrBlank() }
                    }
                    destination.absolutePath
                }
            }
        } finally {
            if (currentJob != null) {
                activeDownloadJobs.remove(episodeId, currentJob)
            }
            _downloadingEpisodeIds.update { it - episodeId }
        }
    }

    override fun cancelDownload(episodeId: String) {
        _downloadingEpisodeIds.update { it - episodeId }
        activeDownloadJobs.remove(episodeId)?.cancel()
    }

    private fun tryMarkDownloading(episodeId: String): Boolean {
        while (true) {
            val current = _downloadingEpisodeIds.value
            if (episodeId in current) return false
            if (_downloadingEpisodeIds.compareAndSet(current, current + episodeId)) return true
        }
    }

    override suspend fun deleteDownload(episodeId: String) = withContext(ioDispatcher) {
        val episode = episodeDao.getEpisode(episodeId)
        episode?.localFilePath?.let { path ->
            val _ = runSuspendCatching { File(path).delete() }
        }
        episodeDao.updateLocalFilePath(episodeId = episodeId, localFilePath = null)
    }

    override suspend fun addBookmark(
        episodeId: String,
        positionMs: Long,
        title: String,
        note: String,
    ) = withContext(ioDispatcher) {
        val bookmark = BookmarkEntity(
            id = UUID.randomUUID().toString(),
            episodeId = episodeId,
            positionMs = positionMs.coerceAtLeast(0L),
            title = title.trim().ifBlank { "Bookmark" },
            note = note.trim(),
            createdEpochMs = System.currentTimeMillis(),
        )
        bookmarkDao.upsertBookmark(bookmark)
    }

    override suspend fun toggleBookmark(episodeId: String, positionMs: Long): Boolean =
        withContext(ioDispatcher) {
            if (bookmarkDao.countBookmarksForEpisode(episodeId) > 0) {
                bookmarkDao.deleteBookmarksForEpisode(episodeId)
                false
            } else {
                val episodeTitle = episodeDao.getEpisode(episodeId)?.title?.trim().orEmpty()
                bookmarkDao.upsertBookmark(
                    BookmarkEntity(
                        id = UUID.randomUUID().toString(),
                        episodeId = episodeId,
                        positionMs = positionMs.coerceAtLeast(0L),
                        title = episodeTitle.ifBlank { "Bookmark" },
                        note = "",
                        createdEpochMs = System.currentTimeMillis(),
                    ),
                )
                true
            }
        }

    override suspend fun ensureEpisodeStored(episode: Episode) = withContext(ioDispatcher) {
        if (episodeDao.getEpisode(episode.id) != null) return@withContext
        if (podcastDao.getPodcast(episode.podcastId) == null) {
            podcastDao.upsertPodcast(
                PodcastEntity(
                    id = episode.podcastId,
                    feedUrl = "",
                    title = episode.podcastTitle.ifBlank { "Podcast" },
                    author = "",
                    artworkUrl = episode.effectiveArtworkUrl,
                    isSubscribed = false,
                ),
            )
        }
        episodeDao.upsertEpisode(EpisodeEntity.fromDomain(episode))
    }

    override suspend fun deleteBookmark(bookmarkId: String) = withContext(ioDispatcher) {
        bookmarkDao.deleteBookmark(bookmarkId)
    }

    private companion object {
        const val DOWNLOAD_COMMIT_SYNC_TIMEOUT_MS = 250L
    }
}
