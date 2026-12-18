package com.brink.podcast.model

import kotlinx.serialization.Serializable

/**
 * Application-wide Metro DI scope marker shared across all modules.
 */
abstract class AppScope private constructor()

@Serializable
data class Podcast(
    val id: String,
    val feedUrl: String,
    val title: String,
    val author: String,
    val description: String = "",
    val artworkUrl: String = "",
    val category: String = "",
    val isSubscribed: Boolean = true,
    val isStarred: Boolean = false,
    val unplayedCount: Int = 0,
    val lastSyncedEpochMs: Long = 0L,
    val customPlaybackSpeed: Float? = null,
    val customTrimSilence: Boolean? = null,
    val customVoiceBoost: Boolean? = null,
    val introSkipSeconds: Int = 0,
    val outroSkipSeconds: Int = 0,
)

@Serializable
data class Episode(
    val id: String,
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
    val chapters: List<Chapter> = emptyList(),
) {
    val effectiveArtworkUrl: String
        get() = artworkUrl.ifBlank { podcastArtworkUrl }

    val remainingMs: Long
        get() = (durationMs - positionMs).coerceAtLeast(0L)

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isDownloaded: Boolean
        get() = !localFilePath.isNullOrBlank()
}

@Serializable
data class Chapter(
    val title: String,
    val startMs: Long,
    val endMs: Long? = null,
    val artworkUrl: String? = null,
)

@Serializable
data class Bookmark(
    val id: String,
    val episodeId: String,
    val positionMs: Long,
    val title: String,
    val note: String = "",
    val createdEpochMs: Long = 0L,
)

@Serializable
data class QueueEntry(
    val episode: Episode,
    val queueOrder: Int,
)

@Serializable
data class DirectoryPodcast(
    val feedUrl: String,
    val title: String,
    val author: String,
    val artworkUrl: String,
    val category: String = "",
    val episodeCount: Int = 0,
)

enum class PlaybackStatus {
    Idle,
    Buffering,
    Playing,
    Paused,
    Ended,
}

data class PlaybackSnapshot(
    val currentEpisode: Episode? = null,
    val status: PlaybackStatus = PlaybackStatus.Idle,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long? = null,
    val trimSilenceEnabled: Boolean = false,
    val voiceBoostEnabled: Boolean = false,
)

enum class ThemeMode {
    System,
    Light,
    Dark,
}

enum class LibraryFilter {
    All,
    InProgress,
    Downloaded,
    Bookmarks,
    Unplayed,
    Starred,
}

data class UserSettings(
    val glassiness: Float = DEFAULT_GLASSINESS,
    val themeMode: ThemeMode = ThemeMode.System,
    val defaultPlaybackSpeed: Float = 1.0f,
    val skipBackwardSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
    val trimSilence: Boolean = false,
    val voiceBoost: Boolean = false,
) {
    companion object {
        const val DEFAULT_GLASSINESS = 0.65f
    }
}
