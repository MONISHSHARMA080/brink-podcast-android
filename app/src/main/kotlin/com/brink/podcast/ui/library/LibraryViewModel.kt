package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryLayoutMode {
    Grid,
    List,
}

data class LibraryQuickCounts(
    val downloads: Int = 0,
    val bookmarks: Int = 0,
    val playlists: Int = 0,
    val starred: Int = 0,
    val inProgress: Int = 0,
)

data class LibraryUiState(
    val podcasts: List<Podcast> = emptyList(),
    val filteredEpisodes: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val selectedPlaylistId: String? = null,
    val selectedPlaylistEpisodes: List<Episode> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val quickCounts: LibraryQuickCounts = LibraryQuickCounts(),
    val selectedFilter: LibraryFilter = LibraryFilter.All,
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.List,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class LibraryViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(LibraryFilter.All)
    private val layoutMode = MutableStateFlow(LibraryLayoutMode.List)
    private val selectedPlaylistId = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val libraryData = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
        playlistRepository.observePlaylists(),
    ) { podcasts, episodes, bookmarks, playlists ->
        LibraryDataSnapshot(podcasts, episodes, bookmarks, playlists)
    }

    private val selectedPlaylistEpisodes = selectedPlaylistId.flatMapLatest { playlistId ->
        if (playlistId == null) flowOf(emptyList())
        else playlistRepository.observeEpisodesForPlaylist(playlistId)
    }

    private val playlistSelectionState = combine(
        selectedPlaylistId,
        selectedPlaylistEpisodes,
    ) { id, episodes -> id to episodes }

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryData,
        selectedFilter,
        layoutMode,
        playlistSelectionState,
        combine(isRefreshing, errorMessage) { r, e -> r to e },
    ) { data, filter, layout, playlistSelection, status ->
        buildLibraryUiState(
            podcasts = data.podcasts,
            allEpisodes = data.episodes,
            allBookmarks = data.bookmarks,
            playlists = data.playlists,
            selectedPlaylistId = playlistSelection.first,
            selectedPlaylistEpisodes = playlistSelection.second,
            filter = filter,
            layout = layout,
            refreshing = status.first,
            error = status.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
        if (filter != LibraryFilter.Playlists) {
            selectedPlaylistId.value = null
        }
    }

    fun toggleQuickFilter(filter: LibraryFilter) {
        val next = if (selectedFilter.value == filter) LibraryFilter.All else filter
        selectedFilter.value = next
        if (next != LibraryFilter.Playlists) {
            selectedPlaylistId.value = null
        }
    }

    fun toggleLayoutMode() {
        layoutMode.value = when (layoutMode.value) {
            LibraryLayoutMode.Grid -> LibraryLayoutMode.List
            LibraryLayoutMode.List -> LibraryLayoutMode.Grid
        }
    }

    fun selectPlaylist(playlistId: String?) {
        selectedPlaylistId.value = playlistId
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name)
        }
    }

    fun createPlaylistAndAddEpisode(name: String, episodeId: String) {
        viewModelScope.launch {
            val created = playlistRepository.createPlaylist(name)
            playlistRepository.addEpisodeToPlaylist(created.id, episodeId)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            if (selectedPlaylistId.value == playlistId) {
                selectedPlaylistId.value = null
            }
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun addEpisodeToPlaylist(playlistId: String, episodeId: String) {
        viewModelScope.launch {
            playlistRepository.addEpisodeToPlaylist(playlistId, episodeId)
        }
    }

    fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String) {
        viewModelScope.launch {
            playlistRepository.removeEpisodeFromPlaylist(playlistId, episodeId)
        }
    }

    fun playPlaylist(episodes: List<Episode>) {
        val first = episodes.firstOrNull() ?: return
        playbackController.playEpisode(first)
        if (episodes.size > 1) {
            viewModelScope.launch {
                episodes.drop(1).forEach { ep ->
                    queueRepository.enqueueLast(ep.id)
                }
            }
        }
    }

    fun refreshAll() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            podcastRepository.refreshAllPodcasts()
                .onFailure { errorMessage.value = it.message ?: "Unable to refresh feeds" }
            isRefreshing.value = false
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun enqueueNext(episodeId: String) {
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
        }
    }

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleBookmark(episode.id, episode.positionMs)
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}

private data class LibraryDataSnapshot(
    val podcasts: List<Podcast>,
    val episodes: List<Episode>,
    val bookmarks: List<Bookmark>,
    val playlists: List<Playlist>,
)

private fun buildLibraryUiState(
    podcasts: List<Podcast>,
    allEpisodes: List<Episode>,
    allBookmarks: List<Bookmark>,
    playlists: List<Playlist>,
    selectedPlaylistId: String?,
    selectedPlaylistEpisodes: List<Episode>,
    filter: LibraryFilter,
    layout: LibraryLayoutMode,
    refreshing: Boolean,
    error: String?,
): LibraryUiState {
    val bookmarkedEpisodeIds = allBookmarks.asSequence().map { it.episodeId }.toSet()
    val inProgressEpisodes = allEpisodes.filter { !it.isPlayed && it.positionMs > 0L }
    val downloadedEpisodes = allEpisodes.filter { it.isDownloaded }
    val starredEpisodes = allEpisodes.filter { it.isStarred }
    val bookmarkedEpisodes = allEpisodes.filter { it.id in bookmarkedEpisodeIds }

    val filteredPodcasts = filterPodcasts(
        podcasts = podcasts,
        downloadedEpisodes = downloadedEpisodes,
        inProgressEpisodes = inProgressEpisodes,
        bookmarkedEpisodes = bookmarkedEpisodes,
        filter = filter,
    )

    val filteredEpisodes = when (filter) {
        LibraryFilter.All -> allEpisodes.take(12)
        LibraryFilter.InProgress -> inProgressEpisodes
        LibraryFilter.Downloaded -> downloadedEpisodes
        LibraryFilter.Bookmarks -> bookmarkedEpisodes
        LibraryFilter.Playlists -> selectedPlaylistEpisodes
        LibraryFilter.Unplayed -> allEpisodes.filter { !it.isPlayed }
        LibraryFilter.Starred -> starredEpisodes
    }

    val continueListening = inProgressEpisodes
        .sortedByDescending { it.publishedEpochMs }
        .take(8)

    val quickCounts = LibraryQuickCounts(
        downloads = downloadedEpisodes.size,
        bookmarks = allBookmarks.size,
        playlists = playlists.size,
        starred = starredEpisodes.size + podcasts.count { it.isStarred },
        inProgress = inProgressEpisodes.size,
    )

    return LibraryUiState(
        podcasts = filteredPodcasts,
        filteredEpisodes = filteredEpisodes,
        continueListening = continueListening,
        playlists = playlists,
        selectedPlaylistId = selectedPlaylistId,
        selectedPlaylistEpisodes = selectedPlaylistEpisodes,
        bookmarkedEpisodeIds = bookmarkedEpisodeIds,
        quickCounts = quickCounts,
        selectedFilter = filter,
        layoutMode = layout,
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

private fun filterPodcasts(
    podcasts: List<Podcast>,
    downloadedEpisodes: List<Episode>,
    inProgressEpisodes: List<Episode>,
    bookmarkedEpisodes: List<Episode>,
    filter: LibraryFilter,
): List<Podcast> = when (filter) {
    LibraryFilter.All, LibraryFilter.Playlists -> podcasts
    LibraryFilter.Starred -> podcasts.filter { it.isStarred }
    LibraryFilter.Unplayed -> podcasts.filter { it.unplayedCount > 0 }
    LibraryFilter.Downloaded -> {
        val ids = downloadedEpisodes.asSequence().map { it.podcastId }.toSet()
        podcasts.filter { it.id in ids }
    }
    LibraryFilter.InProgress -> {
        val ids = inProgressEpisodes.asSequence().map { it.podcastId }.toSet()
        podcasts.filter { it.id in ids }
    }
    LibraryFilter.Bookmarks -> {
        val ids = bookmarkedEpisodes.asSequence().map { it.podcastId }.toSet()
        podcasts.filter { it.id in ids }
    }
}
