package com.brink.podcast.data.repository

import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

const val DEFAULT_ONBOARDING_SUBSCRIBE_WAIT_MS: Long = 1_200L

private val emptyDownloadingEpisodeIds: StateFlow<Set<String>> = MutableStateFlow(emptySet())

interface PodcastRepository {
    fun observePodcasts(): Flow<List<Podcast>>
    fun observePodcast(podcastId: String): Flow<Podcast?>
    suspend fun fetchPodcastPreview(feedUrl: String): Result<PodcastPreview>
    suspend fun subscribeByFeedUrl(feedUrl: String): Result<Podcast>
    suspend fun subscribeFeedsForOnboarding(
        feedUrls: List<String>,
        maxWaitMs: Long = DEFAULT_ONBOARDING_SUBSCRIBE_WAIT_MS,
    ): Boolean {
        val uniqueUrls = feedUrls.filter { it.isNotBlank() }.distinct()
        if (uniqueUrls.isEmpty()) return false
        return coroutineScope {
            uniqueUrls.map { url -> async { subscribeByFeedUrl(url) } }
                .awaitAll()
                .any { it.isSuccess }
        }
    }
    suspend fun refreshPodcast(podcastId: String): Result<Unit>
    suspend fun refreshAllPodcasts(): Result<Unit>
    suspend fun toggleStarred(podcastId: String)
    suspend fun updateShowSettings(
        podcastId: String,
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    )
    suspend fun unsubscribe(podcastId: String)
    suspend fun searchDirectory(query: String): Result<List<DirectoryPodcast>>
    suspend fun fetchTopPodcasts(countryCode: String, limit: Int = 25): Result<List<ChartPodcast>> =
        Result.success(emptyList())
    suspend fun fetchTopPodcastsByGenre(
        countryCode: String,
        genreId: Int,
        limit: Int = 200,
    ): Result<List<ChartPodcast>> = Result.success(emptyList())
    suspend fun searchDirectoryByGenre(
        query: String,
        genreId: Int,
        limit: Int = 50,
        offset: Int = 0,
    ): Result<List<DirectoryPodcast>> = Result.success(emptyList())
    suspend fun lookupPodcastById(appleId: String): Result<DirectoryPodcast> =
        Result.failure(UnsupportedOperationException("Podcast lookup unavailable"))
}

interface EpisodeRepository {
    val downloadingEpisodeIds: StateFlow<Set<String>>
        get() = emptyDownloadingEpisodeIds
    fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>>
    fun observeAllEpisodes(): Flow<List<Episode>>
    fun observeEpisode(episodeId: String): Flow<Episode?>
    fun observeBookmarks(episodeId: String): Flow<List<Bookmark>>
    fun observeAllBookmarks(): Flow<List<Bookmark>>
    suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean)
    suspend fun markPlayed(episodeId: String, played: Boolean)
    suspend fun toggleStarred(episodeId: String)
    suspend fun downloadEpisode(episodeId: String): Result<String>
    fun cancelDownload(episodeId: String) {}
    suspend fun deleteDownload(episodeId: String)
    suspend fun addBookmark(episodeId: String, positionMs: Long, title: String, note: String = "")
    suspend fun toggleBookmark(episodeId: String, positionMs: Long = 0L): Boolean = false
    suspend fun ensureEpisodeStored(episode: Episode) {}
    suspend fun deleteBookmark(bookmarkId: String)
}

interface QueueRepository {
    fun observeQueue(): Flow<List<QueueEntry>>
    suspend fun enqueueNext(episodeId: String)
    suspend fun enqueueLast(episodeId: String)
    suspend fun removeFromQueue(episodeId: String)
    suspend fun clearQueue()
    suspend fun clearQueueExcept(episodeId: String?) {
        clearQueue()
    }
}

interface SettingsRepository {
    fun observeSettings(): Flow<UserSettings>
    fun setGlassinessPreview(glassiness: Float?) {}
    suspend fun setGlassiness(value: Float)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDefaultPlaybackSpeed(speed: Float)
    suspend fun setSkipIntervals(backwardSeconds: Int, forwardSeconds: Int)
    suspend fun setTrimSilence(enabled: Boolean)
    suspend fun setVoiceBoost(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean) {}
    suspend fun getLastPlayedEpisodeId(): String? = null
    suspend fun setLastPlayedEpisodeId(episodeId: String?) {}
    fun observeRecentSearches(): Flow<List<String>> = flowOf(emptyList())
    suspend fun addRecentSearch(query: String) {}
    suspend fun removeRecentSearch(query: String) {}
    suspend fun clearRecentSearches() {}
}

interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observeEpisodesForPlaylist(playlistId: String): Flow<List<Episode>>
    suspend fun createPlaylist(name: String): Playlist
    suspend fun renamePlaylist(playlistId: String, newName: String)
    suspend fun deletePlaylist(playlistId: String)
    suspend fun addEpisodeToPlaylist(playlistId: String, episodeId: String)
    suspend fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String)
}
