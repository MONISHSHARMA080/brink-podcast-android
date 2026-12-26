package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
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
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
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
            data = data,
            selectedPlaylistId = playlistSelection.first,
            selectedPlaylistEpisodes = playlistSelection.second,
            filter = filter,
            layout = layout,
            refreshing = status.first,
            error = status.second,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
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

    fun toggleStarred(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleStarred(episode.id)
        }
    }

    fun togglePlayed(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.markPlayed(episode.id, !episode.isPlayed)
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
    data: LibraryDataSnapshot,
    selectedPlaylistId: String?,
    selectedPlaylistEpisodes: List<Episode>,
    filter: LibraryFilter,
    layout: LibraryLayoutMode,
    refreshing: Boolean,
    error: String?,
): LibraryUiState {
    val bookmarkedEpisodeIds = data.bookmarks.mapTo(HashSet()) { it.episodeId }
    var downloadCount = 0
    var starredEpisodeCount = 0
    val matchedEpisodes = mutableListOf<Episode>()
    for (episode in data.episodes) {
        if (episode.isDownloaded) downloadCount++
        if (episode.isStarred) starredEpisodeCount++
        if (matchesEpisodeFilter(episode, filter, bookmarkedEpisodeIds)) {
            matchedEpisodes.add(episode)
        }
    }

    val filteredPodcasts = filterPodcasts(
        podcasts = data.podcasts,
        matchedEpisodes = matchedEpisodes,
        filter = filter,
    )

    val filteredEpisodes = when (filter) {
        LibraryFilter.All -> data.episodes.take(12)
        LibraryFilter.Playlists -> selectedPlaylistEpisodes
        else -> matchedEpisodes
    }

    val quickCounts = LibraryQuickCounts(
        downloads = downloadCount,
        bookmarks = data.bookmarks.size,
        playlists = data.playlists.size,
        starred = starredEpisodeCount + data.podcasts.count { it.isStarred },
    )

    return LibraryUiState(
        podcasts = filteredPodcasts,
        filteredEpisodes = filteredEpisodes,
        playlists = data.playlists,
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

private fun matchesEpisodeFilter(
    episode: Episode,
    filter: LibraryFilter,
    bookmarkedEpisodeIds: Set<String>,
): Boolean = when (filter) {
    LibraryFilter.All, LibraryFilter.Playlists -> false
    LibraryFilter.InProgress -> !episode.isPlayed && episode.positionMs > 0L
    LibraryFilter.Downloaded -> episode.isDownloaded
    LibraryFilter.Bookmarks -> episode.id in bookmarkedEpisodeIds
    LibraryFilter.Unplayed -> !episode.isPlayed
    LibraryFilter.Starred -> episode.isStarred
}

private fun filterPodcasts(
    podcasts: List<Podcast>,
    matchedEpisodes: List<Episode>,
    filter: LibraryFilter,
): List<Podcast> = when (filter) {
    LibraryFilter.All, LibraryFilter.Playlists -> podcasts
    LibraryFilter.Starred -> podcasts.filter { it.isStarred }
    LibraryFilter.Unplayed -> podcasts.filter { it.unplayedCount > 0 }
    LibraryFilter.Downloaded,
    LibraryFilter.InProgress,
    LibraryFilter.Bookmarks,
    -> {
        val ids = matchedEpisodes.mapTo(HashSet()) { it.podcastId }
        podcasts.filter { it.id in ids }
    }
}
