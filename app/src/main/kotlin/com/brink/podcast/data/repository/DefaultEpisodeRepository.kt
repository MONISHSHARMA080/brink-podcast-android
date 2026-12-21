package com.brink.podcast.data.repository

import android.app.Application
import com.brink.podcast.data.source.local.BookmarkDao
import com.brink.podcast.data.source.local.BookmarkEntity
import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.data.source.network.PodcastNetworkDataSource
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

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

    override suspend fun downloadEpisode(episodeId: String): Result<String> =
        withContext(ioDispatcher) {
            runCatchingCancellable {
                val episode = episodeDao.getEpisode(episodeId)
                    ?: error("Episode not found: $episodeId")
                val episodesDir = File(application.filesDir, EPISODES_DIR)
                val destination = File(episodesDir, "${episode.id}.mp3")
                networkDataSource.downloadFile(url = episode.audioUrl, destination = destination)
                try {
                    episodeDao.updateLocalFilePath(
                        episodeId = episodeId,
                        localFilePath = destination.absolutePath,
                    )
                } catch (e: Throwable) {
                    val _ = runCatching { destination.delete() }
                    throw e
                }
                destination.absolutePath
            }
        }

    override suspend fun deleteDownload(episodeId: String) = withContext(ioDispatcher) {
        val episode = episodeDao.getEpisode(episodeId)
        episode?.localFilePath?.let { path ->
            val _ = runCatching { File(path).delete() }
        }
        episodeDao.updateLocalFilePath(episodeId = episodeId, localFilePath = null)
    }

    override suspend fun addBookmark(
        episodeId: String,
        positionMs: Long,
        title: String,
        note: String,
    ) = withContext(ioDispatcher) {
        bookmarkDao.upsertBookmark(
            buildBookmarkEntity(
                episodeId = episodeId,
                positionMs = positionMs,
                title = title,
                note = note,
            ),
        )
    }

    override suspend fun toggleBookmark(episodeId: String, positionMs: Long): Boolean =
        withContext(ioDispatcher) {
            if (bookmarkDao.countBookmarksForEpisode(episodeId) > 0) {
                bookmarkDao.deleteBookmarksForEpisode(episodeId)
                false
            } else {
                val episodeTitle = episodeDao.getEpisode(episodeId)?.title.orEmpty()
                bookmarkDao.upsertBookmark(
                    buildBookmarkEntity(
                        episodeId = episodeId,
                        positionMs = positionMs,
                        title = episodeTitle,
                        note = "",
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

    private fun buildBookmarkEntity(
        episodeId: String,
        positionMs: Long,
        title: String,
        note: String,
    ): BookmarkEntity = BookmarkEntity(
        id = UUID.randomUUID().toString(),
        episodeId = episodeId,
        positionMs = positionMs.coerceAtLeast(0L),
        title = title.trim().ifBlank { "Bookmark" },
        note = note.trim(),
        createdEpochMs = System.currentTimeMillis(),
    )

    private companion object {
        const val EPISODES_DIR = "episodes"
    }
}
