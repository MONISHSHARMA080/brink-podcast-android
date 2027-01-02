package com.brink.podcast.model

import kotlinx.serialization.Serializable
import java.util.Locale
import java.util.UUID

abstract class AppScope private constructor()

fun normalizeFeedUrl(feedUrl: String): String =
    feedUrl.trim().trimEnd('/')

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

fun normalizeCountryCode(raw: String?): String? =
    raw?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.length == 2 && it.all { c -> c in 'a'..'z' } }

fun resolveDeviceCountryCode(raw: String? = Locale.getDefault().country): String =
    normalizeCountryCode(raw) ?: "us"

fun resolveCountryCodeFromSignals(
    networkCountryIso: String? = null,
    simCountryIso: String? = null,
    timeZoneRegion: String? = null,
    localeCountry: String? = Locale.getDefault().country,
): String =
    normalizeCountryCode(networkCountryIso)
        ?: normalizeCountryCode(simCountryIso)
        ?: normalizeCountryCode(timeZoneRegion)
        ?: normalizeCountryCode(localeCountry)
        ?: "us"

fun countryCodeToFlagEmoji(code: String): String {
    val upper = code.trim().uppercase(Locale.ROOT)
    if (upper.length != 2 || !upper.all { it in 'A'..'Z' }) return "🌐"
    val first = Character.toChars(0x1F1E6 + (upper[0] - 'A'))
    val second = Character.toChars(0x1F1E6 + (upper[1] - 'A'))
    return String(first) + String(second)
}

data class ChartCountry(
    val code: String,
    val displayName: String,
    val flagEmoji: String,
) {
    companion object {
        val INDIA = ChartCountry("in", "India", "🇮🇳")
        val UNITED_STATES = ChartCountry("us", "United States", "🇺🇸")
        val UNITED_KINGDOM = ChartCountry("gb", "United Kingdom", "🇬🇧")
        val CANADA = ChartCountry("ca", "Canada", "🇨🇦")
        val AUSTRALIA = ChartCountry("au", "Australia", "🇦🇺")
        val GERMANY = ChartCountry("de", "Germany", "🇩🇪")
        val JAPAN = ChartCountry("jp", "Japan", "🇯🇵")
        val BRAZIL = ChartCountry("br", "Brazil", "🇧🇷")
        val MEXICO = ChartCountry("mx", "Mexico", "🇲🇽")

        val PRESETS: List<ChartCountry> = listOf(
            UNITED_STATES,
            INDIA,
            UNITED_KINGDOM,
            CANADA,
            AUSTRALIA,
            GERMANY,
            JAPAN,
            BRAZIL,
            MEXICO,
        )

        fun fromCountryCode(countryCode: String?): ChartCountry {
            val normalized = resolveDeviceCountryCode(countryCode)
            PRESETS.firstOrNull { it.code == normalized }?.let { return it }
            val upper = normalized.uppercase(Locale.ROOT)
            val displayName = Locale.Builder()
                .setRegion(upper)
                .build()
                .getDisplayCountry(Locale.ENGLISH)
                .ifBlank { upper }
            return ChartCountry(
                code = normalized,
                displayName = displayName,
                flagEmoji = countryCodeToFlagEmoji(normalized),
            )
        }

        fun chipOptionsFor(selected: ChartCountry): List<ChartCountry> =
            listOf(selected) + PRESETS.filterNot { it.code == selected.code }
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
    PlayLater,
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
    val hasCompletedOnboarding: Boolean = false,
) {
    companion object {
        const val DEFAULT_GLASSINESS = 0.65f
    }
}
