package com.brink.podcast.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.DeviceCountryProvider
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
import com.brink.podcast.ui.library.StatusBannerController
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
import kotlinx.coroutines.flow.update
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

private data class DirectorySearchState(
    val results: List<DirectoryPodcast> = emptyList(),
    val isSearching: Boolean = false,
    val isSubmittingFeed: Boolean = false,
)

private data class TopChartsState(
    val selectedCountry: ChartCountry = ChartCountry.fromCountryCode(Locale.getDefault().country),
    val items: List<ChartPodcast> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val resolvingAppleId: String? = null,
)

private data class LibrarySearchSnapshot(
    val podcasts: List<Podcast>,
    val episodes: List<Episode>,
    val bookmarkedIds: Set<String>,
    val recentSearches: List<String>,
)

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
    deviceCountryProvider: DeviceCountryProvider,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val initialCountry = ChartCountry.fromCountryCode(deviceCountryProvider.countryCode())
    private val query = MutableStateFlow("")
    private val directoryState = MutableStateFlow(DirectorySearchState())
    private val topChartsState = MutableStateFlow(TopChartsState(selectedCountry = initialCountry))
    private val statusBanner = StatusBannerController(viewModelScope)

    private val _navigationEvents = MutableSharedFlow<ResolvedChartPodcastEvent>(extraBufferCapacity = 1)
    val navigationEvents: SharedFlow<ResolvedChartPodcastEvent> = _navigationEvents.asSharedFlow()

    private var directorySearchJob: Job? = null
    private var topChartJob: Job? = null

    private val episodesForQuery = query
        .map { it.trim().isNotEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { hasQuery ->
            if (hasQuery) episodeRepository.observeAllEpisodes() else flowOf(emptyList())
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

    val uiState: StateFlow<SearchUiState> = combine(
        query,
        libraryFlow,
        directoryState,
        topChartsState,
        statusBanner.state,
    ) { currentQuery, library, directory, charts, banner ->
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
            }.take(MAX_LOCAL_EPISODE_RESULTS)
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
            directoryResults = directory.results,
            isSearchingDirectory = directory.isSearching,
            isSubmittingFeed = directory.isSubmittingFeed,
            statusMessage = banner?.takeUnless { it.isError }?.text,
            errorMessage = banner?.takeIf { it.isError }?.text,
            selectedCountry = charts.selectedCountry,
            topPodcasts = charts.items,
            isLoadingTopPodcasts = charts.isLoading,
            topPodcastsError = charts.error,
            resolvingAppleId = charts.resolvingAppleId,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SearchUiState(selectedCountry = initialCountry),
        )

    init {
        loadTopPodcasts(topChartsState.value.selectedCountry)
    }

    fun selectCountry(country: ChartCountry) {
        val current = topChartsState.value
        if (current.selectedCountry == country && current.items.isNotEmpty()) return
        topChartsState.update { it.copy(selectedCountry = country) }
        loadTopPodcasts(country)
    }

    fun retryTopPodcasts() = loadTopPodcasts(topChartsState.value.selectedCountry)

    fun resolveChartPodcast(item: ChartPodcast) {
        if (topChartsState.value.resolvingAppleId != null) return
        viewModelScope.launch {
            topChartsState.update { it.copy(resolvingAppleId = item.appleId) }
            statusBanner.dismiss()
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
                    statusBanner.show(error.message ?: "Could not open ${item.title}", isError = true)
                }
            topChartsState.update { it.copy(resolvingAppleId = null) }
        }
    }

    private fun loadTopPodcasts(country: ChartCountry) {
        topChartJob?.cancel()
        topChartJob = viewModelScope.launch {
            topChartsState.update { it.copy(isLoading = true, error = null) }
            podcastRepository.fetchTopPodcasts(countryCode = country.code, limit = TOP_CHARTS_LIMIT)
                .onSuccess { charts ->
                    topChartsState.update { it.copy(items = charts, isLoading = false) }
                }
                .onFailure { error ->
                    topChartsState.update {
                        it.copy(error = error.message ?: "Unable to load charts", isLoading = false)
                    }
                }
        }
    }

    fun updateQuery(newQuery: String) {
        query.value = newQuery
        statusBanner.dismiss()
        if (newQuery.trim().isHttpUrl()) {
            directorySearchJob?.cancel()
            directoryState.update { it.copy(results = emptyList(), isSearching = false) }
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
        statusBanner.dismiss()
        recordSearch(cleaned)
        scheduleDirectorySearch(cleaned, immediate = true)
    }

    fun recordCurrentSearch() = recordSearch(query.value.trim())

    fun removeRecentSearch(recentQuery: String) {
        viewModelScope.launch { settingsRepository.removeRecentSearch(recentQuery) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { settingsRepository.clearRecentSearches() }
    }

    private fun recordSearch(trimmed: String) {
        if (trimmed.length < 2 || trimmed.isHttpUrl()) return
        viewModelScope.launch { settingsRepository.addRecentSearch(trimmed) }
    }

    fun subscribeByFeedUrl(feedUrl: String) {
        val cleaned = feedUrl.trim()
        if (cleaned.isEmpty()) {
            statusBanner.show("Enter a valid RSS feed URL", isError = true)
            return
        }
        viewModelScope.launch {
            directoryState.update { it.copy(isSubmittingFeed = true) }
            statusBanner.dismiss()
            podcastRepository.subscribeByFeedUrl(cleaned)
                .onSuccess { podcast ->
                    statusBanner.show("Subscribed to ${podcast.title}")
                    notificationPermissionRequester.requestIfNeeded()
                    if (query.value.trim() == cleaned) {
                        query.value = ""
                    }
                }
                .onFailure { error ->
                    statusBanner.show(error.message ?: "Could not subscribe to RSS feed", isError = true)
                }
            directoryState.update { it.copy(isSubmittingFeed = false) }
        }
    }

    fun playEpisode(episode: Episode) = playbackController.playEpisode(episode)

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch { episodeRepository.toggleBookmark(episode.id, episode.positionMs) }
    }

    fun dismissBanner() = statusBanner.dismiss()

    private fun scheduleDirectorySearch(rawQuery: String, immediate: Boolean = false) {
        directorySearchJob?.cancel()
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            directoryState.update { it.copy(results = emptyList(), isSearching = false) }
            return
        }
        directorySearchJob = viewModelScope.launch {
            if (!immediate) delay(SEARCH_DEBOUNCE_MS)
            directoryState.update { it.copy(isSearching = true) }
            statusBanner.dismiss()
            podcastRepository.searchDirectory(trimmed)
                .onSuccess { results ->
                    directoryState.update {
                        it.copy(
                            results = results.distinctBy { item -> normalizeFeedUrl(item.feedUrl) },
                            isSearching = false,
                        )
                    }
                }
                .onFailure { error ->
                    directoryState.update { it.copy(isSearching = false) }
                    statusBanner.show(error.message ?: "Directory search failed", isError = true)
                }
        }
    }

    private companion object {
        const val MAX_LOCAL_EPISODE_RESULTS = 15
        const val TOP_CHARTS_LIMIT = 25
        const val SEARCH_DEBOUNCE_MS = 320L
    }
}

private fun String.isHttpUrl(): Boolean =
    startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)
