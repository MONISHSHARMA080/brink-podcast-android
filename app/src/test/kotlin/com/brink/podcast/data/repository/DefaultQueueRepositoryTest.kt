package com.brink.podcast.data.repository

import android.app.Application
import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.data.source.local.PodcastWithUnplayedCount
import com.brink.podcast.data.source.local.QueueDao
import com.brink.podcast.data.source.local.QueueItemEntity
import com.brink.podcast.data.source.local.QueueItemWithEpisode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultQueueRepositoryTest {

    @Test
    fun clearQueueExceptKeepsOnlyActiveEpisode() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val queueDao = FakeQueueDao(
            initialItems = listOf(
                QueueItemEntity("ep-1", 0),
                QueueItemEntity("ep-2", 1),
                QueueItemEntity("ep-3", 2),
            ),
        )
        val repo = DefaultQueueRepository(
            queueDao = queueDao,
            sampleSeedData = SampleSeedData(
                application = Application(),
                podcastDao = UnusedPodcastDao(),
                episodeDao = UnusedEpisodeDao(),
                queueDao = queueDao,
                ioDispatcher = dispatcher,
            ),
            ioDispatcher = dispatcher,
        )

        repo.clearQueueExcept("ep-2")

        assertEquals(listOf(QueueItemEntity("ep-2", 0)), queueDao.getQueueItems())
    }

    @Test
    fun clearQueueExceptWithNullClearsEntireQueue() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val queueDao = FakeQueueDao(
            initialItems = listOf(
                QueueItemEntity("ep-1", 0),
                QueueItemEntity("ep-2", 1),
            ),
        )
        val repo = DefaultQueueRepository(
            queueDao = queueDao,
            sampleSeedData = SampleSeedData(
                application = Application(),
                podcastDao = UnusedPodcastDao(),
                episodeDao = UnusedEpisodeDao(),
                queueDao = queueDao,
                ioDispatcher = dispatcher,
            ),
            ioDispatcher = dispatcher,
        )

        repo.clearQueueExcept(null)

        assertTrue(queueDao.getQueueItems().isEmpty())
    }

    private class FakeQueueDao(
        initialItems: List<QueueItemEntity>,
    ) : QueueDao {
        private val items = MutableStateFlow(initialItems)

        override fun observeQueue(): Flow<List<QueueItemWithEpisode>> = flowOf(emptyList())

        override suspend fun getQueueItems(): List<QueueItemEntity> = items.value

        override suspend fun clearQueue() {
            items.value = emptyList()
        }

        override suspend fun upsertQueueItems(items: List<QueueItemEntity>) {
            this.items.value = items
        }
    }

    private class UnusedPodcastDao : PodcastDao {
        override fun observePodcasts(): Flow<List<PodcastWithUnplayedCount>> = flowOf(emptyList())
        override fun observePodcast(podcastId: String): Flow<PodcastWithUnplayedCount?> = flowOf(null)
        override suspend fun getPodcast(podcastId: String): PodcastEntity? = null
        override suspend fun getAllPodcasts(): List<PodcastEntity> = emptyList()
        override suspend fun countPodcasts(): Int = 0
        override suspend fun upsertPodcast(podcast: PodcastEntity) = Unit
        override suspend fun upsertPodcasts(podcasts: List<PodcastEntity>) = Unit
        override suspend fun toggleStarred(podcastId: String) = Unit
        override suspend fun updateShowSettings(
            podcastId: String,
            customPlaybackSpeed: Float?,
            customTrimSilence: Boolean?,
            customVoiceBoost: Boolean?,
            introSkipSeconds: Int,
            outroSkipSeconds: Int,
        ) = Unit
        override suspend fun deletePodcast(podcastId: String) = Unit
    }

    private class UnusedEpisodeDao : EpisodeDao {
        override fun observeEpisodesForPodcast(podcastId: String): Flow<List<EpisodeEntity>> = flowOf(emptyList())
        override fun observeAllEpisodes(): Flow<List<EpisodeEntity>> = flowOf(emptyList())
        override fun observeEpisode(episodeId: String): Flow<EpisodeEntity?> = flowOf(null)
        override suspend fun getEpisode(episodeId: String): EpisodeEntity? = null
        override suspend fun getEpisodesForPodcast(podcastId: String): List<EpisodeEntity> = emptyList()
        override suspend fun upsertEpisode(episode: EpisodeEntity) = Unit
        override suspend fun upsertEpisodes(episodes: List<EpisodeEntity>) = Unit
        override suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean) = Unit
        override suspend fun markPlayed(episodeId: String, played: Boolean) = Unit
        override suspend fun toggleStarred(episodeId: String) = Unit
        override suspend fun updateLocalFilePath(episodeId: String, localFilePath: String?) = Unit
    }
}
