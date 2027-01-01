package com.brink.podcast.data.source.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val DatabaseJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Entity(
    tableName = "podcasts",
    indices = [Index(value = ["feedUrl"])],
)
data class PodcastEntity(
    @PrimaryKey val id: String,
    val feedUrl: String,
    val title: String,
    val author: String,
    val description: String = "",
    val artworkUrl: String = "",
    val category: String = "",
    val isSubscribed: Boolean = true,
    val isStarred: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val customPlaybackSpeed: Float? = null,
    val customTrimSilence: Boolean? = null,
    val customVoiceBoost: Boolean? = null,
    val introSkipSeconds: Int = 0,
    val outroSkipSeconds: Int = 0,
) {
    fun toDomain(unplayedCount: Int = 0): Podcast = Podcast(
        id = id,
        feedUrl = feedUrl,
        title = title,
        author = author,
        description = description,
        artworkUrl = artworkUrl,
        category = category,
        isSubscribed = isSubscribed,
        isStarred = isStarred,
        unplayedCount = unplayedCount,
        lastSyncedEpochMs = lastSyncedEpochMs,
        customPlaybackSpeed = customPlaybackSpeed,
        customTrimSilence = customTrimSilence,
        customVoiceBoost = customVoiceBoost,
        introSkipSeconds = introSkipSeconds,
        outroSkipSeconds = outroSkipSeconds,
    )

    companion object {
        fun fromDomain(podcast: Podcast): PodcastEntity = PodcastEntity(
            id = podcast.id,
            feedUrl = podcast.feedUrl,
            title = podcast.title,
            author = podcast.author,
            description = podcast.description,
            artworkUrl = podcast.artworkUrl,
            category = podcast.category,
            isSubscribed = podcast.isSubscribed,
            isStarred = podcast.isStarred,
            lastSyncedEpochMs = podcast.lastSyncedEpochMs,
            customPlaybackSpeed = podcast.customPlaybackSpeed,
            customTrimSilence = podcast.customTrimSilence,
            customVoiceBoost = podcast.customVoiceBoost,
            introSkipSeconds = podcast.introSkipSeconds,
            outroSkipSeconds = podcast.outroSkipSeconds,
        )
    }
}

data class PodcastWithUnplayedCount(
    @Embedded val podcast: PodcastEntity,
    val unplayedCount: Int,
) {
    fun toDomain(): Podcast = podcast.toDomain(unplayedCount = unplayedCount)
}

@Entity(
    tableName = "episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastEntity::class,
            parentColumns = ["id"],
            childColumns = ["podcastId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["podcastId", "isPlayed"]),
        Index(value = ["podcastId", "publishedEpochMs"]),
        Index(value = ["publishedEpochMs"]),
    ],
)
data class EpisodeEntity(
    @PrimaryKey val id: String,
    val podcastId: String,
    val podcastTitle: String,
    val podcastArtworkUrl: String = "",
    val title: String,
    val description: String = "",
    val audioUrl: String,
    val localFilePath: String? = null,
    val artworkUrl: String = "",
    val publishedEpochMs: Long = 0L,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlayed: Boolean = false,
    val isStarred: Boolean = false,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val chaptersJson: String = "[]",
) {
    fun toDomain(): Episode = Episode(
        id = id,
        podcastId = podcastId,
        podcastTitle = podcastTitle,
        podcastArtworkUrl = podcastArtworkUrl,
        title = title,
        description = description,
        audioUrl = audioUrl,
        localFilePath = localFilePath,
        artworkUrl = artworkUrl,
        publishedEpochMs = publishedEpochMs,
        durationMs = durationMs,
        positionMs = positionMs,
        isPlayed = isPlayed,
        isStarred = isStarred,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        chapters = decodeChapters(chaptersJson),
    )

    companion object {
        private fun decodeChapters(rawJson: String): List<Chapter> {
            if (rawJson.isBlank() || rawJson == "[]") return emptyList()
            return try {
                DatabaseJson.decodeFromString<List<Chapter>>(rawJson)
            } catch (_: SerializationException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        }

        fun fromDomain(episode: Episode): EpisodeEntity = EpisodeEntity(
            id = episode.id,
            podcastId = episode.podcastId,
            podcastTitle = episode.podcastTitle,
            podcastArtworkUrl = episode.podcastArtworkUrl,
            title = episode.title,
            description = episode.description,
            audioUrl = episode.audioUrl,
            localFilePath = episode.localFilePath,
            artworkUrl = episode.artworkUrl,
            publishedEpochMs = episode.publishedEpochMs,
            durationMs = episode.durationMs,
            positionMs = episode.positionMs,
            isPlayed = episode.isPlayed,
            isStarred = episode.isStarred,
            seasonNumber = episode.seasonNumber,
            episodeNumber = episode.episodeNumber,
            chaptersJson = DatabaseJson.encodeToString(episode.chapters),
        )
    }
}

@Entity(
    tableName = "queue_items",
    foreignKeys = [
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["queueOrder"])],
)
data class QueueItemEntity(
    @PrimaryKey val episodeId: String,
    val queueOrder: Int,
)

data class QueueItemWithEpisode(
    @Embedded val episode: EpisodeEntity,
    val queueOrder: Int,
) {
    fun toDomain(): QueueEntry = QueueEntry(
        episode = episode.toDomain(),
        queueOrder = queueOrder,
    )
}

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["episodeId"]),
        Index(value = ["createdEpochMs"]),
    ],
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val episodeId: String,
    val positionMs: Long,
    val title: String,
    val note: String = "",
    val createdEpochMs: Long = 0L,
) {
    fun toDomain(): Bookmark = Bookmark(
        id = id,
        episodeId = episodeId,
        positionMs = positionMs,
        title = title,
        note = note,
        createdEpochMs = createdEpochMs,
    )
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdEpochMs: Long = 0L,
)

@Entity(
    tableName = "playlist_episodes",
    primaryKeys = ["playlistId", "episodeId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlistId", "position", "addedEpochMs"]),
        Index(value = ["episodeId"]),
    ],
)
data class PlaylistEpisodeEntity(
    val playlistId: String,
    val episodeId: String,
    val addedEpochMs: Long = 0L,
    val position: Int = 0,
)

data class PlaylistEpisodeArtworkRow(
    val playlistId: String,
    val artworkUrl: String,
    val podcastArtworkUrl: String,
)
