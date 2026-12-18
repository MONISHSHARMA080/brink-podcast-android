package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Podcast
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryLayoutMode {
    Grid,
    List,
}

data class LibraryQuickCounts(
    val downloads: Int = 0,
    val bookmarks: Int = 0,
    val starred: Int = 0,
    val inProgress: Int = 0,
)

data class LibraryUiState(
    val podcasts: List<Podcast> = emptyList(),
    val filteredEpisodes: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val quickCounts: LibraryQuickCounts = LibraryQuickCounts(),
    val selectedFilter: LibraryFilter = LibraryFilter.All,
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.Grid,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey(LibraryViewModel::class)
@Inject
class LibraryViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(LibraryFilter.All)
    private val layoutMode = MutableStateFlow(LibraryLayoutMode.Grid)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val libraryData = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
    ) { podcasts, episodes, bookmarks ->
        LibraryDataSnapshot(podcasts, episodes, bookmarks)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryData,
        selectedFilter,
        layoutMode,
        isRefreshing,
        errorMessage,
    ) { data, filter, layout, refreshing, error ->
        buildLibraryUiState(
            podcasts = data.podcasts,
            allEpisodes = data.episodes,
            allBookmarks = data.bookmarks,
            filter = filter,
            layout = layout,
            refreshing = refreshing,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
    }

    fun toggleQuickFilter(filter: LibraryFilter) {
        selectedFilter.value = if (selectedFilter.value == filter) {
            LibraryFilter.All
        } else {
            filter
        }
    }

    fun toggleLayoutMode() {
        layoutMode.value = when (layoutMode.value) {
            LibraryLayoutMode.Grid -> LibraryLayoutMode.List
            LibraryLayoutMode.List -> LibraryLayoutMode.Grid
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

    fun toggleStarredPodcast(podcastId: String) {
        viewModelScope.launch {
            podcastRepository.toggleStarred(podcastId)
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
)

private fun buildLibraryUiState(
    podcasts: List<Podcast>,
    allEpisodes: List<Episode>,
    allBookmarks: List<Bookmark>,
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
        LibraryFilter.Unplayed -> allEpisodes.filter { !it.isPlayed }
        LibraryFilter.Starred -> starredEpisodes
    }

    val continueListening = inProgressEpisodes
        .sortedByDescending { it.publishedEpochMs }
        .take(8)

    val quickCounts = LibraryQuickCounts(
        downloads = downloadedEpisodes.size,
        bookmarks = allBookmarks.size,
        starred = starredEpisodes.size + podcasts.count { it.isStarred },
        inProgress = inProgressEpisodes.size,
    )

    return LibraryUiState(
        podcasts = filteredPodcasts,
        filteredEpisodes = filteredEpisodes,
        continueListening = continueListening,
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
    LibraryFilter.All -> podcasts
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
