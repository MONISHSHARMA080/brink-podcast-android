package com.brink.podcast.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val upNextCards: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val recentReleases: List<Episode> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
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
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val homeData = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
    ) { podcasts, episodes, bookmarks ->
        HomeDataSnapshot(
            subscribedPodcastIds = podcasts.mapTo(HashSet()) { it.id },
            episodes = episodes,
            bookmarks = bookmarks,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        homeData,
        isRefreshing,
        errorMessage,
    ) { data, refreshing, error ->
        buildHomeUiState(
            allEpisodes = data.episodes,
            bookmarks = data.bookmarks,
            subscribedPodcastIds = data.subscribedPodcastIds,
            refreshing = refreshing,
            error = error,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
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
    val subscribedPodcastIds: Set<String>,
    val episodes: List<Episode>,
    val bookmarks: List<Bookmark>,
)

internal fun buildHomeUiState(
    allEpisodes: List<Episode>,
    bookmarks: List<Bookmark>,
    subscribedPodcastIds: Set<String>? = null,
    refreshing: Boolean = false,
    error: String? = null,
): HomeUiState {
    val followedEpisodes = if (subscribedPodcastIds == null) {
        allEpisodes
    } else {
        allEpisodes.filter { it.podcastId in subscribedPodcastIds }
    }
    val sortedTimeline = followedEpisodes
        .sortedByDescending { it.publishedEpochMs }
        .distinctBy { it.id }
    val inProgress = sortedTimeline.filter { !it.isPlayed && it.positionMs > 0L }
    val unstartedNewDrops = sortedTimeline.filter { !it.isPlayed && it.positionMs == 0L }

    return HomeUiState(
        upNextCards = unstartedNewDrops.take(MAX_HERO_CARDS),
        continueListening = inProgress,
        recentReleases = sortedTimeline,
        bookmarkedEpisodeIds = bookmarks.asSequence().map { it.episodeId }.toSet(),
        isLoading = false,
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

private const val MAX_HERO_CARDS = 8
