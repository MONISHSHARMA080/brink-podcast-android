package com.brink.podcast.data.source.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PodcastDao {

    @Query(
        """
        SELECT p.*, (SELECT COUNT(*) FROM episodes e WHERE e.podcastId = p.id AND e.isPlayed = 0) AS unplayedCount
        FROM podcasts p
        WHERE p.isSubscribed = 1
        ORDER BY p.isStarred DESC, p.title COLLATE NOCASE ASC
        """
    )
    fun observePodcasts(): Flow<List<PodcastWithUnplayedCount>>

    @Query(
        """
        SELECT p.*, (SELECT COUNT(*) FROM episodes e WHERE e.podcastId = p.id AND e.isPlayed = 0) AS unplayedCount
        FROM podcasts p
        WHERE p.id = :podcastId
        LIMIT 1
        """
    )
    fun observePodcast(podcastId: String): Flow<PodcastWithUnplayedCount?>

    @Query("SELECT * FROM podcasts WHERE id = :podcastId LIMIT 1")
    suspend fun getPodcast(podcastId: String): PodcastEntity?

    @Query("SELECT * FROM podcasts WHERE isSubscribed = 1")
    suspend fun getAllPodcasts(): List<PodcastEntity>

    @Query("SELECT COUNT(*) FROM podcasts")
    suspend fun countPodcasts(): Int

    @Upsert
    suspend fun upsertPodcast(podcast: PodcastEntity)

    @Upsert
    suspend fun upsertPodcasts(podcasts: List<PodcastEntity>)

    @Query("UPDATE podcasts SET isStarred = NOT isStarred WHERE id = :podcastId")
    suspend fun toggleStarred(podcastId: String)

    @Query(
        """
        UPDATE podcasts
        SET customPlaybackSpeed = :customPlaybackSpeed,
            customTrimSilence = :customTrimSilence,
            customVoiceBoost = :customVoiceBoost,
            introSkipSeconds = :introSkipSeconds,
            outroSkipSeconds = :outroSkipSeconds
        WHERE id = :podcastId
        """
    )
    suspend fun updateShowSettings(
        podcastId: String,
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    )

    @Query("DELETE FROM podcasts WHERE id = :podcastId")
    suspend fun deletePodcast(podcastId: String)
}

@Dao
interface EpisodeDao {

    @Query("SELECT * FROM episodes WHERE podcastId = :podcastId ORDER BY publishedEpochMs DESC")
    fun observeEpisodesForPodcast(podcastId: String): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes ORDER BY publishedEpochMs DESC")
    fun observeAllEpisodes(): Flow<List<EpisodeEntity>>

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    fun observeEpisode(episodeId: String): Flow<EpisodeEntity?>

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    suspend fun getEpisode(episodeId: String): EpisodeEntity?

    @Query("SELECT * FROM episodes WHERE podcastId = :podcastId")
    suspend fun getEpisodesForPodcast(podcastId: String): List<EpisodeEntity>

    @Upsert
    suspend fun upsertEpisode(episode: EpisodeEntity)

    @Upsert
    suspend fun upsertEpisodes(episodes: List<EpisodeEntity>)

    @Query("UPDATE episodes SET positionMs = :positionMs, isPlayed = :isPlayed WHERE id = :episodeId")
    suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean)

    @Query("UPDATE episodes SET isPlayed = :played WHERE id = :episodeId")
    suspend fun markPlayed(episodeId: String, played: Boolean)

    @Query("UPDATE episodes SET isStarred = NOT isStarred WHERE id = :episodeId")
    suspend fun toggleStarred(episodeId: String)

    @Query("UPDATE episodes SET localFilePath = :localFilePath WHERE id = :episodeId")
    suspend fun updateLocalFilePath(episodeId: String, localFilePath: String?)
}

@Dao
interface QueueDao {

    @Query(
        """
        SELECT e.*, q.queueOrder
        FROM queue_items q
        INNER JOIN episodes e ON e.id = q.episodeId
        ORDER BY q.queueOrder ASC
        """
    )
    fun observeQueue(): Flow<List<QueueItemWithEpisode>>

    @Query("SELECT * FROM queue_items ORDER BY queueOrder ASC")
    suspend fun getQueueItems(): List<QueueItemEntity>

    @Upsert
    suspend fun upsertQueueItems(items: List<QueueItemEntity>)

    @Query("DELETE FROM queue_items WHERE episodeId = :episodeId")
    suspend fun deleteByEpisodeId(episodeId: String)

    @Query("DELETE FROM queue_items")
    suspend fun clearQueue()

    @Transaction
    suspend fun replaceQueue(items: List<QueueItemEntity>) {
        clearQueue()
        if (items.isNotEmpty()) {
            upsertQueueItems(items)
        }
    }
}

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks WHERE episodeId = :episodeId ORDER BY positionMs ASC")
    fun observeBookmarks(episodeId: String): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdEpochMs DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Upsert
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
    suspend fun deleteBookmark(bookmarkId: String)
}
