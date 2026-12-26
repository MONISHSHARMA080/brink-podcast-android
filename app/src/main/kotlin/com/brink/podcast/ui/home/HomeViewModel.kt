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
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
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
    val quickListens: List<Episode> = emptyList(),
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
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val homeData = combine(
        queueRepository.observeQueue(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
        podcastRepository.observePodcasts(),
    ) { queue, episodes, bookmarks, podcasts ->
        HomeDataSnapshot(
            queue = queue,
            episodes = episodes,
            bookmarks = bookmarks,
            podcasts = podcasts,
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        homeData,
        isRefreshing,
        errorMessage,
    ) { data, refreshing, error ->
        buildHomeUiState(
            queue = data.queue,
            allEpisodes = data.episodes,
            bookmarks = data.bookmarks,
            podcasts = data.podcasts,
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
    val queue: List<QueueEntry>,
    val episodes: List<Episode>,
    val bookmarks: List<Bookmark>,
    val podcasts: List<Podcast>,
)

internal fun buildHomeUiState(
    queue: List<QueueEntry>,
    allEpisodes: List<Episode>,
    bookmarks: List<Bookmark>,
    podcasts: List<Podcast> = emptyList(),
    refreshing: Boolean = false,
    error: String? = null,
): HomeUiState {
    val inProgress = allEpisodes.filter { !it.isPlayed && it.positionMs > 0L }
    val unplayedLatest = allEpisodes.filter { !it.isPlayed }

    val upNextCards = buildUpNextCards(
        queue = queue,
        inProgress = inProgress,
        unplayedLatest = unplayedLatest,
        allEpisodes = allEpisodes,
    )

    val heroIds = upNextCards.asSequence().map { it.id }.toSet()
    val deduplicatedContinueListening = inProgress.filter { it.id !in heroIds }
    val continueIds = deduplicatedContinueListening.asSequence().map { it.id }.toSet()

    val quickListens = unplayedLatest
        .filter { ep ->
            ep.id !in heroIds &&
                ep.id !in continueIds &&
                ep.durationMs in 1L..QUICK_LISTEN_MAX_DURATION_MS
        }
        .sortedBy { it.durationMs }
        .take(MAX_QUICK_LISTENS)

    val subscribedShows = podcasts.filter { it.isSubscribed }

    return HomeUiState(
        upNextCards = upNextCards,
        continueListening = deduplicatedContinueListening,
        quickListens = quickListens,
        recentReleases = allEpisodes.take(10),
        followedShows = subscribedShows,
        bookmarkedEpisodeIds = bookmarks.asSequence().map { it.episodeId }.toSet(),
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

private const val MAX_HERO_CARDS = 3
private const val MAX_QUICK_LISTENS = 6
private const val QUICK_LISTEN_MAX_DURATION_MS = 45L * 60_000L

private fun buildUpNextCards(
    queue: List<QueueEntry>,
    inProgress: List<Episode>,
    unplayedLatest: List<Episode>,
    allEpisodes: List<Episode>,
): List<Episode> {
    val unstartedLatest = unplayedLatest.filter { it.positionMs == 0L }
    val candidates = sequence {
        yieldAll(queue.map { it.episode })
        inProgress.firstOrNull()?.let { yield(it) }
        yieldAll(unstartedLatest)
        yieldAll(inProgress.drop(1))
        yieldAll(allEpisodes)
    }
    return candidates
        .distinctBy { it.id }
        .take(MAX_HERO_CARDS)
        .toList()
}
