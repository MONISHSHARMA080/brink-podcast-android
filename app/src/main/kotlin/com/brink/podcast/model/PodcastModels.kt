package com.brink.podcast.model

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Application-wide Metro DI scope marker shared across all modules.
 */
abstract class AppScope private constructor()

/**
 * Normalizes an RSS feed URL by trimming whitespace and stripping trailing slashes
 * while preserving scheme, host, and path.
 */
fun normalizeFeedUrl(feedUrl: String): String =
    feedUrl.trim().trimEnd('/')

/**
 * Canonical deterministic podcast ID derived from a normalized RSS feed URL.
 * Used identically for directory previews and subscribed Room entities.
 */
fun stablePodcastId(feedUrl: String): String =
    UUID.nameUUIDFromBytes(normalizeFeedUrl(feedUrl).toByteArray(Charsets.UTF_8)).toString()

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
data class Playlist(
    val id: String,
    val name: String,
    val createdEpochMs: Long = 0L,
    val episodeCount: Int = 0,
    val coverArtworkUrls: List<String> = emptyList(),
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

enum class ChartCountry(
    val code: String,
    val displayName: String,
    val flagEmoji: String,
) {
    INDIA("in", "India", "🇮🇳"),
    UNITED_STATES("us", "United States", "🇺🇸"),
    UNITED_KINGDOM("gb", "United Kingdom", "🇬🇧"),
    CANADA("ca", "Canada", "🇨🇦"),
    AUSTRALIA("au", "Australia", "🇦🇺"),
    GERMANY("de", "Germany", "🇩🇪"),
    JAPAN("jp", "Japan", "🇯🇵"),
    BRAZIL("br", "Brazil", "🇧🇷"),
    MEXICO("mx", "Mexico", "🇲🇽"),
    ;

    companion object {
        fun fromCountryCode(countryCode: String?): ChartCountry {
            val normalized = countryCode?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.code == normalized } ?: INDIA
        }
    }
}

@Serializable
data class ChartPodcast(
    val rank: Int,
    val appleId: String,
    val title: String,
    val author: String,
    val artworkUrl: String,
    val category: String = "",
    val isExplicit: Boolean = false,
)

data class PodcastPreview(
    val podcast: Podcast,
    val episodes: List<Episode>,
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
    Playlists,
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
