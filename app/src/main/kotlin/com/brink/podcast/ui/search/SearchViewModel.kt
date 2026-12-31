package com.brink.podcast.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartCountry
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.NotificationPermissionRequester
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class ResolvedChartPodcastEvent(
    val podcast: DirectoryPodcast,
    val localPodcastId: String?,
)

data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val subscribedPodcastIdsByFeedUrl: Map<String, String> = emptyMap(),
    val localPodcasts: List<Podcast> = emptyList(),
    val localEpisodes: List<Episode> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val directoryResults: List<DirectoryPodcast> = emptyList(),
    val isSearchingDirectory: Boolean = false,
    val isSubmittingFeed: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val selectedCountry: ChartCountry = ChartCountry.fromCountryCode(Locale.getDefault().country),
    val topPodcasts: List<ChartPodcast> = emptyList(),
    val isLoadingTopPodcasts: Boolean = false,
    val topPodcastsError: String? = null,
    val resolvingAppleId: String? = null,
) {
    val isRssUrlQuery: Boolean
        get() = query.trim().isHttpUrl()
}

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class SearchViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val settingsRepository: SettingsRepository,
    private val playbackController: PodcastPlaybackController,
    private val notificationPermissionRequester: NotificationPermissionRequester,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val directoryResults = MutableStateFlow<List<DirectoryPodcast>>(emptyList())
    private val isSearchingDirectory = MutableStateFlow(false)
    private val isSubmittingFeed = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val selectedCountry = MutableStateFlow(ChartCountry.fromCountryCode(Locale.getDefault().country))
    private val topPodcasts = MutableStateFlow<List<ChartPodcast>>(emptyList())
    private val isLoadingTopPodcasts = MutableStateFlow(false)
    private val topPodcastsError = MutableStateFlow<String?>(null)
    private val resolvingAppleId = MutableStateFlow<String?>(null)

    private val _navigationEvents = MutableSharedFlow<ResolvedChartPodcastEvent>(extraBufferCapacity = 1)
    val navigationEvents: SharedFlow<ResolvedChartPodcastEvent> = _navigationEvents.asSharedFlow()

    private var directorySearchJob: Job? = null
    private var topChartJob: Job? = null

    private val episodesForQuery = query
        .map { it.trim().isNotEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { hasQuery ->
            if (hasQuery) {
                episodeRepository.observeAllEpisodes()
            } else {
                flowOf(emptyList())
            }
        }

    private val libraryFlow = combine(
        podcastRepository.observePodcasts(),
        episodesForQuery,
        episodeRepository.observeAllBookmarks(),
        settingsRepository.observeRecentSearches(),
    ) { podcasts, episodes, bookmarks, recent ->
        LibrarySearchSnapshot(
            podcasts = podcasts,
            episodes = episodes,
            bookmarkedIds = bookmarks.asSequence().map { it.episodeId }.toSet(),
            recentSearches = recent,
        )
    }

    private val topChartsFlow = combine(
        selectedCountry,
        topPodcasts,
        isLoadingTopPodcasts,
        topPodcastsError,
        resolvingAppleId,
    ) { country, charts, loading, chartErr, resolving ->
        TopChartsSnapshot(country, charts, loading, chartErr, resolving)
    }

    val uiState: StateFlow<SearchUiState> = combine(
        query,
        libraryFlow,
        directoryResults,
        combine(isSearchingDirectory, isSubmittingFeed, statusMessage, errorMessage) { s, sub, msg, err ->
            SearchStatusSnapshot(s, sub, msg, err)
        },
        topChartsFlow,
    ) { currentQuery, library, directory, status, charts ->
        val trimmed = currentQuery.trim()
        val matchingPodcasts = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            library.podcasts.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.author.contains(trimmed, ignoreCase = true) ||
                    it.category.contains(trimmed, ignoreCase = true)
            }
        }
        val matchingEpisodes = if (trimmed.isEmpty()) {
            emptyList()
        } else {
            library.episodes.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.podcastTitle.contains(trimmed, ignoreCase = true)
            }.take(15)
        }

        SearchUiState(
            query = currentQuery,
            recentSearches = library.recentSearches,
            subscribedPodcastIdsByFeedUrl = library.podcasts.associate {
                normalizeFeedUrl(it.feedUrl) to it.id
            },
            localPodcasts = matchingPodcasts,
            localEpisodes = matchingEpisodes,
            bookmarkedEpisodeIds = library.bookmarkedIds,
            directoryResults = directory,
            isSearchingDirectory = status.isSearchingDirectory,
            isSubmittingFeed = status.isSubmittingFeed,
            statusMessage = status.statusMessage,
            errorMessage = status.errorMessage,
            selectedCountry = charts.selectedCountry,
            topPodcasts = charts.topPodcasts,
            isLoadingTopPodcasts = charts.isLoadingTopPodcasts,
            topPodcastsError = charts.topPodcastsError,
            resolvingAppleId = charts.resolvingAppleId,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SearchUiState(),
        )

    init {
        loadTopPodcasts(selectedCountry.value)
    }

    fun selectCountry(country: ChartCountry) {
        if (selectedCountry.value == country && topPodcasts.value.isNotEmpty()) return
        selectedCountry.value = country
        loadTopPodcasts(country)
    }

    fun retryTopPodcasts() {
        loadTopPodcasts(selectedCountry.value)
    }

    fun resolveChartPodcast(item: ChartPodcast) {
        if (resolvingAppleId.value != null) return
        viewModelScope.launch {
            resolvingAppleId.value = item.appleId
            errorMessage.value = null
            podcastRepository.lookupPodcastById(item.appleId)
                .onSuccess { directoryPodcast ->
                    val localId = uiState.value.subscribedPodcastIdsByFeedUrl[
                        normalizeFeedUrl(directoryPodcast.feedUrl),
                    ]
                    _navigationEvents.tryEmit(
                        ResolvedChartPodcastEvent(
                            podcast = directoryPodcast,
                            localPodcastId = localId,
                        ),
                    )
                }
                .onFailure { error ->
                    errorMessage.value = error.message ?: "Could not open ${item.title}"
                }
            resolvingAppleId.value = null
        }
    }

    private fun loadTopPodcasts(country: ChartCountry) {
        topChartJob?.cancel()
        topChartJob = viewModelScope.launch {
            isLoadingTopPodcasts.value = true
            topPodcastsError.value = null
            podcastRepository.fetchTopPodcasts(countryCode = country.code, limit = 25)
                .onSuccess { charts ->
                    topPodcasts.value = charts
                }
                .onFailure { error ->
                    topPodcastsError.value = error.message ?: "Unable to load charts"
                }
            isLoadingTopPodcasts.value = false
        }
    }

    fun updateQuery(newQuery: String) {
        query.value = newQuery
        errorMessage.value = null
        val trimmed = newQuery.trim()
        if (trimmed.isHttpUrl()) {
            directorySearchJob?.cancel()
            directoryResults.value = emptyList()
            isSearchingDirectory.value = false
        } else {
            scheduleDirectorySearch(newQuery)
        }
    }

    fun submitQuery() {
        val trimmed = query.value.trim()
        if (trimmed.isHttpUrl()) {
            subscribeByFeedUrl(trimmed)
        } else {
            recordSearch(trimmed)
            scheduleDirectorySearch(trimmed, immediate = true)
        }
    }

    fun selectRecentSearch(recentQuery: String) {
        val cleaned = recentQuery.trim()
        if (cleaned.isEmpty()) return
        query.value = cleaned
        errorMessage.value = null
        recordSearch(cleaned)
        scheduleDirectorySearch(cleaned, immediate = true)
    }

    fun recordCurrentSearch() {
        recordSearch(query.value.trim())
    }

    fun removeRecentSearch(recentQuery: String) {
        viewModelScope.launch {
            settingsRepository.removeRecentSearch(recentQuery)
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            settingsRepository.clearRecentSearches()
        }
    }

    private fun recordSearch(trimmed: String) {
        if (trimmed.length < 2 || trimmed.isHttpUrl()) return
        viewModelScope.launch {
            settingsRepository.addRecentSearch(trimmed)
        }
    }

    fun subscribeByFeedUrl(feedUrl: String) {
        val cleaned = feedUrl.trim()
        if (cleaned.isEmpty()) {
            errorMessage.value = "Enter a valid RSS feed URL"
            return
        }
        viewModelScope.launch {
            isSubmittingFeed.value = true
            errorMessage.value = null
            statusMessage.value = null
            podcastRepository.subscribeByFeedUrl(cleaned)
                .onSuccess { podcast ->
                    statusMessage.value = "Subscribed to ${podcast.title}"
                    notificationPermissionRequester.requestIfNeeded()
                    if (query.value.trim() == cleaned) {
                        query.value = ""
                    }
                }
                .onFailure { error ->
                    errorMessage.value = error.message ?: "Could not subscribe to RSS feed"
                }
            isSubmittingFeed.value = false
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleBookmark(episode.id, episode.positionMs)
        }
    }

    fun dismissBanner() {
        statusMessage.value = null
        errorMessage.value = null
    }

    private fun scheduleDirectorySearch(rawQuery: String, immediate: Boolean = false) {
        directorySearchJob?.cancel()
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            directoryResults.value = emptyList()
            isSearchingDirectory.value = false
            return
        }
        directorySearchJob = viewModelScope.launch {
            if (!immediate) delay(320L)
            isSearchingDirectory.value = true
            errorMessage.value = null
            podcastRepository.searchDirectory(trimmed)
                .onSuccess { results ->
                    directoryResults.value = results.distinctBy { normalizeFeedUrl(it.feedUrl) }
                }
                .onFailure { error ->
                    errorMessage.value = error.message ?: "Directory search failed"
                }
            isSearchingDirectory.value = false
        }
    }
}

private fun String.isHttpUrl(): Boolean =
    startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)

private data class LibrarySearchSnapshot(
    val podcasts: List<Podcast>,
    val episodes: List<Episode>,
    val bookmarkedIds: Set<String>,
    val recentSearches: List<String>,
)

private data class SearchStatusSnapshot(
    val isSearchingDirectory: Boolean,
    val isSubmittingFeed: Boolean,
    val statusMessage: String?,
    val errorMessage: String?,
)

private data class TopChartsSnapshot(
    val selectedCountry: ChartCountry,
    val topPodcasts: List<ChartPodcast>,
    val isLoadingTopPodcasts: Boolean,
    val topPodcastsError: String?,
    val resolvingAppleId: String?,
)
