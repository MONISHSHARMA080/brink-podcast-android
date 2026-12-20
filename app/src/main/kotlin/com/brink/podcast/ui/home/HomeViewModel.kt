package com.brink.podcast.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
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

data class HomeUiState(
    val upNextCards: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val recentReleases: List<Episode> = emptyList(),
    val followedShows: List<Podcast> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class HomeViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val homeData = combine(
        queueRepository.observeQueue(),
        episodeRepository.observeAllEpisodes(),
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllBookmarks(),
    ) { queue, episodes, podcasts, bookmarks ->
        HomeDataSnapshot(queue = queue, episodes = episodes, podcasts = podcasts, bookmarks = bookmarks)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        homeData,
        isRefreshing,
        errorMessage,
    ) { data, refreshing, error ->
        buildHomeUiState(
            queue = data.queue,
            allEpisodes = data.episodes,
            podcasts = data.podcasts,
            bookmarks = data.bookmarks,
            refreshing = refreshing,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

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

private data class HomeDataSnapshot(
    val queue: List<QueueEntry>,
    val episodes: List<Episode>,
    val podcasts: List<Podcast>,
    val bookmarks: List<Bookmark>,
)

private fun buildHomeUiState(
    queue: List<QueueEntry>,
    allEpisodes: List<Episode>,
    podcasts: List<Podcast>,
    bookmarks: List<Bookmark>,
    refreshing: Boolean,
    error: String?,
): HomeUiState {
    val inProgress = allEpisodes
        .filter { !it.isPlayed && it.positionMs > 0L }
        .sortedByDescending { it.publishedEpochMs }

    val unplayedLatest = allEpisodes
        .filter { !it.isPlayed }
        .sortedByDescending { it.publishedEpochMs }

    val upNextCards = buildList {
        val seen = HashSet<String>()
        queue.forEach { entry ->
            if (seen.add(entry.episode.id)) add(entry.episode)
        }
        inProgress.forEach { episode ->
            if (size < MAX_HERO_CARDS && seen.add(episode.id)) add(episode)
        }
        unplayedLatest.forEach { episode ->
            if (size < MAX_HERO_CARDS && seen.add(episode.id)) add(episode)
        }
        if (isEmpty()) {
            allEpisodes.take(MAX_HERO_CARDS).forEach { episode ->
                if (seen.add(episode.id)) add(episode)
            }
        }
    }

    return HomeUiState(
        upNextCards = upNextCards,
        continueListening = inProgress.take(8),
        recentReleases = allEpisodes.sortedByDescending { it.publishedEpochMs }.take(10),
        followedShows = podcasts.take(12),
        bookmarkedEpisodeIds = bookmarks.asSequence().map { it.episodeId }.toSet(),
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

private const val MAX_HERO_CARDS = 10
