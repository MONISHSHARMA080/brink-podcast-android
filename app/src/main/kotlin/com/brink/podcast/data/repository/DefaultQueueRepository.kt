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
            .flowOn(ioDispatcher)

    override suspend fun enqueueNext(episodeId: String) = mutateQueue { current ->
        listOf(episodeId) + current.filterNot { it == episodeId }
    }

    override suspend fun enqueueLast(episodeId: String) = mutateQueue { current ->
        current.filterNot { it == episodeId } + episodeId
    }

    override suspend fun removeFromQueue(episodeId: String) = mutateQueue { current ->
        current.filterNot { it == episodeId }
    }

    override suspend fun moveQueueItem(fromIndex: Int, toIndex: Int) = mutateQueue { current ->
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) {
            return@mutateQueue null
        }
        current.toMutableList().apply {
            add(toIndex, removeAt(fromIndex))
        }
    }

    override suspend fun clearQueue() = withContext(ioDispatcher) {
        mutex.withLock {
            queueDao.clearQueue()
        }
    }

    private suspend inline fun mutateQueue(crossinline transform: (List<String>) -> List<String>?) =
        withContext(ioDispatcher) {
            mutex.withLock {
                val current = queueDao.getQueueItems().map { it.episodeId }
                val updated = transform(current) ?: return@withLock
                queueDao.replaceQueue(updated.toQueueEntities())
            }
        }

    private fun List<String>.toQueueEntities(): List<QueueItemEntity> =
        mapIndexed { index, id -> QueueItemEntity(episodeId = id, queueOrder = index) }
}
