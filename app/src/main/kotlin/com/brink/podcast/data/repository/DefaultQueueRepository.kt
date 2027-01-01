package com.brink.podcast.data.repository

import com.brink.podcast.data.source.local.QueueDao
import com.brink.podcast.data.source.local.QueueItemEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.QueueEntry
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultQueueRepository(
    private val queueDao: QueueDao,
    private val sampleSeedData: SampleSeedData,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QueueRepository {

    private val mutex = Mutex()

    override fun observeQueue(): Flow<List<QueueEntry>> =
        queueDao.observeQueue()
            .onStart { sampleSeedData.seedIfEmpty() }
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun enqueueNext(episodeId: String) = withContext(ioDispatcher) {
        mutex.withLock {
            val current = queueDao.getQueueItems()
                .map { it.episodeId }
                .filterNot { it == episodeId }
            val updated = listOf(episodeId) + current
            queueDao.replaceQueue(updated.toQueueEntities())
        }
    }

    override suspend fun enqueueLast(episodeId: String) = withContext(ioDispatcher) {
        mutex.withLock {
            val current = queueDao.getQueueItems()
                .map { it.episodeId }
                .filterNot { it == episodeId }
            val updated = current + episodeId
            queueDao.replaceQueue(updated.toQueueEntities())
        }
    }

    override suspend fun removeFromQueue(episodeId: String) = withContext(ioDispatcher) {
        mutex.withLock {
            val updated = queueDao.getQueueItems()
                .map { it.episodeId }
                .filterNot { it == episodeId }
            queueDao.replaceQueue(updated.toQueueEntities())
        }
    }

    override suspend fun clearQueue() = withContext(ioDispatcher) {
        mutex.withLock {
            queueDao.clearQueue()
        }
    }

    override suspend fun clearQueueExcept(episodeId: String?) = withContext(ioDispatcher) {
        mutex.withLock {
            if (episodeId == null) {
                queueDao.clearQueue()
            } else {
                val kept = queueDao.getQueueItems()
                    .map { it.episodeId }
                    .filter { it == episodeId }
                queueDao.replaceQueue(kept.toQueueEntities())
            }
        }
    }

    private fun List<String>.toQueueEntities(): List<QueueItemEntity> =
        mapIndexed { index, id -> QueueItemEntity(episodeId = id, queueOrder = index) }
}
