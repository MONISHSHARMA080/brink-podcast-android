package com.brink.podcast.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.core.data.EpisodeRepository
import com.brink.podcast.core.data.PodcastRepository
import com.brink.podcast.core.data.QueueRepository
import com.brink.podcast.core.model.AppScope
import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.LibraryFilter
import com.brink.podcast.core.model.Podcast
import com.brink.podcast.core.playback.PodcastPlaybackController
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

data class LibraryUiState(
    val podcasts: List<Podcast> = emptyList(),
    val filteredEpisodes: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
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

    val uiState: StateFlow<LibraryUiState> = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        selectedFilter,
        layoutMode,
        isRefreshing,
        errorMessage,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val podcasts = values[0] as List<Podcast>
        @Suppress("UNCHECKED_CAST")
        val allEpisodes = values[1] as List<Episode>
        val filter = values[2] as LibraryFilter
        val layout = values[3] as LibraryLayoutMode
        val refreshing = values[4] as Boolean
        val error = values[5] as String?

        val filteredPodcasts = when (filter) {
            LibraryFilter.All -> podcasts
            LibraryFilter.Starred -> podcasts.filter { it.isStarred }
            LibraryFilter.Unplayed -> podcasts.filter { it.unplayedCount > 0 }
            LibraryFilter.Downloaded -> {
                val downloadedIds = allEpisodes.asSequence()
                    .filter { it.isDownloaded }
                    .map { it.podcastId }
                    .toSet()
                podcasts.filter { it.id in downloadedIds }
            }
            LibraryFilter.InProgress -> {
                val inProgressIds = allEpisodes.asSequence()
                    .filter { !it.isPlayed && it.positionMs > 0L }
                    .map { it.podcastId }
                    .toSet()
                podcasts.filter { it.id in inProgressIds }
            }
        }

        val filteredEpisodes = when (filter) {
            LibraryFilter.All -> allEpisodes.take(20)
            LibraryFilter.InProgress -> allEpisodes.filter { !it.isPlayed && it.positionMs > 0L }
            LibraryFilter.Downloaded -> allEpisodes.filter { it.isDownloaded }
            LibraryFilter.Unplayed -> allEpisodes.filter { !it.isPlayed }
            LibraryFilter.Starred -> allEpisodes.filter { it.isStarred }
        }

        val continueListening = allEpisodes
            .filter { !it.isPlayed && it.positionMs > 0L }
            .sortedByDescending { it.publishedEpochMs }
            .take(8)

        LibraryUiState(
            podcasts = filteredPodcasts,
            filteredEpisodes = filteredEpisodes,
            continueListening = continueListening,
            selectedFilter = filter,
            layoutMode = layout,
            isRefreshing = refreshing,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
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
