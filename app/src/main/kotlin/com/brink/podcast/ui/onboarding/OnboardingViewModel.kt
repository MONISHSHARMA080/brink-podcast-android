package com.brink.podcast.ui.onboarding

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.size.Size
import com.brink.podcast.analytics.OnboardingAnalytics
import com.brink.podcast.analytics.OnboardingExperimentAssignment
import com.brink.podcast.data.repository.IoDispatcher
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.resolveDeviceCountryCode
import com.brink.podcast.model.runSuspendCatching
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class OnboardingStep {
    Welcome,
    Topics,
    PickShows,
    SettingUp,
}

data class GenreShowFeedState(
    val allLoadedShows: List<OnboardingShow> = emptyList(),
    val visibleCount: Int = DEFAULT_GENRE_PAGE_SIZE,
    val isLoadingChart: Boolean = false,
    val isLoadingMore: Boolean = false,
    val chartLoaded: Boolean = false,
    val searchOffset: Int = 0,
    val hasMoreRemote: Boolean = true,
) {
    val visibleShows: List<OnboardingShow>
        get() = allLoadedShows.take(visibleCount)

    val isLoading: Boolean
        get() = isLoadingChart || isLoadingMore

    val hasMoreToReveal: Boolean
        get() = visibleCount < allLoadedShows.size || hasMoreRemote
}

internal data class GenreFeedDisplayState(
    val activeTopicId: String?,
    val activeTopic: OnboardingTopic?,
    val shows: List<OnboardingShow>,
    val isLoading: Boolean,
    val hasMore: Boolean,
)

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val topics: List<OnboardingTopic> = OnboardingCatalog.baseTopics,
    val topicsVariantAssignment: OnboardingExperimentAssignment = OnboardingExperimentAssignment(),
    val selectedTopicIds: Set<String> = emptySet(),
    val activePickTopicId: String? = null,
    val expandedTopicId: String? = null,
    val genreShowFeeds: Map<String, GenreShowFeedState> = emptyMap(),
    val enrichedTopicNotes: Map<String, String> = emptyMap(),
    val similarSourceByShowKey: Map<String, String> = emptyMap(),
    val combinedVisibleCount: Int = DEFAULT_GENRE_PAGE_SIZE,
    val selectedShows: List<OnboardingShow> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<DirectoryPodcast> = emptyList(),
    val isSearching: Boolean = false,
    val expandedSearchQuery: String = "",
    val expandedSearchResults: List<DirectoryPodcast> = emptyList(),
    val isExpandedSearching: Boolean = false,
    val statusMessage: String? = null,
) {
    val selectedShowKeys: Set<String>
        get() = selectedShows.mapTo(HashSet()) { it.selectionKey }
}

private const val DEFAULT_GENRE_PAGE_SIZE = 24

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class OnboardingViewModel(
    private val application: Application,
    private val podcastRepository: PodcastRepository,
    private val settingsRepository: SettingsRepository,
    private val onboardingAnalytics: OnboardingAnalytics,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            topicsVariantAssignment = onboardingAnalytics.resolveTopicsVariant(),
        ),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val prewarmedUrls = ConcurrentHashMap.newKeySet<String>()
    private var searchJob: Job? = null
    private var expandedSearchJob: Job? = null
    private var moreLikeThisJob: Job? = null
    private var topicsVariantLocked = false
    private var topicsOutcomeRecorded = false

    init {
        prewarmTopicArtwork(OnboardingCatalog.baseTopics)
        loadLocalizedCatalog()
        onboardingAnalytics.registerFeatureFlagsListener {
            viewModelScope.launch {
                if (!topicsVariantLocked && _uiState.value.step == OnboardingStep.Welcome) {
                    val resolved = onboardingAnalytics.resolveTopicsVariant(emitFlagCalled = false)
                    _uiState.update { it.copy(topicsVariantAssignment = resolved) }
                }
            }
        }
    }

    private fun loadLocalizedCatalog() {
        viewModelScope.launch {
            val deviceCountry = resolveDeviceCountryCode()
            val (localCharts, globalCharts) = fetchRegionalAndGlobalCharts(deviceCountry)
            val merged = OnboardingCatalog.mergeRegionalAndGlobalCharts(
                localCharts = localCharts,
                globalCharts = globalCharts,
            )
            _uiState.update { it.copy(topics = merged) }
            prewarmTopicArtwork(merged)
        }
    }

    private fun prewarmTopicArtwork(topics: List<OnboardingTopic>) {
        val priorityUrls = extractUnseenArtworkUrls(topics.take(PRIORITY_TOPIC_COUNT))
        val backgroundUrls = extractUnseenArtworkUrls(topics.drop(PRIORITY_TOPIC_COUNT))
        if (priorityUrls.isEmpty() && backgroundUrls.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            runSuspendCatching {
                val loader = SingletonImageLoader.get(application)
                if (priorityUrls.isNotEmpty()) {
                    coroutineScope {
                        priorityUrls.map { url ->
                            async { loader.execute(buildPrewarmRequest(url)) }
                        }.awaitAll()
                    }
                }
                backgroundUrls.forEach { url ->
                    loader.enqueue(buildPrewarmRequest(url))
                }
            }
        }
    }

    private fun extractUnseenArtworkUrls(topics: List<OnboardingTopic>): List<String> =
        topics
            .flatMap { topic -> topic.shows }
            .map { it.artworkUrl.trim() }
            .filter { it.isNotBlank() && prewarmedUrls.add(it) }

    private fun buildPrewarmRequest(url: String): ImageRequest =
        ImageRequest.Builder(application)
            .data(url)
            .memoryCacheKey(url)
            .size(Size(PREWARM_ARTWORK_PX, PREWARM_ARTWORK_PX))
            .build()

    private suspend fun fetchRegionalAndGlobalCharts(
        deviceCountry: String,
    ): Pair<List<ChartPodcast>, List<ChartPodcast>> =
        coroutineScope {
            val localDeferred = async { fetchChartsOrEmpty(deviceCountry) }
            val globalDeferred = if (deviceCountry == "us") {
                null
            } else {
                async { fetchChartsOrEmpty("us") }
            }
            localDeferred.await() to globalDeferred?.await().orEmpty()
        }

    private suspend fun fetchChartsOrEmpty(countryCode: String): List<ChartPodcast> =
        podcastRepository.fetchTopPodcasts(countryCode, limit = CHART_FETCH_LIMIT).getOrDefault(emptyList())

    fun onContinueFromWelcome() {
        val assignment = if (!topicsVariantLocked) {
            topicsVariantLocked = true
            onboardingAnalytics.resolveTopicsVariant(emitFlagCalled = true)
        } else {
            _uiState.value.topicsVariantAssignment
        }
        _uiState.update {
            it.copy(
                step = OnboardingStep.Topics,
                topicsVariantAssignment = assignment,
                statusMessage = null,
            )
        }
    }

    fun onBack() {
        _uiState.update { state ->
            when {
                state.step == OnboardingStep.PickShows && state.expandedTopicId != null ->
                    state.copy(
                        expandedTopicId = null,
                        expandedSearchQuery = "",
                        expandedSearchResults = emptyList(),
                        isExpandedSearching = false,
                    )
                state.step == OnboardingStep.PickShows ->
                    state.copy(step = OnboardingStep.Topics, expandedTopicId = null)
                state.step == OnboardingStep.Topics ->
                    state.copy(step = OnboardingStep.Welcome)
                else -> state
            }
        }
    }

    fun onToggleTopic(topicId: String) {
        var added = false
        _uiState.update { state ->
            val updated = state.selectedTopicIds.toMutableSet()
            if (updated.add(topicId)) {
                added = true
            } else {
                updated.remove(topicId)
            }
            state.copy(selectedTopicIds = updated)
        }
        if (added) {
            ensureGenreShowsLoaded(topicId)
        }
    }

    fun onContinueFromTopics() = completeTopicsStep(OUTCOME_CONTINUE)

    fun onSkipToPickShows() = completeTopicsStep(OUTCOME_SKIP)

    private fun completeTopicsStep(action: String) {
        val state = _uiState.value
        if (!topicsOutcomeRecorded) {
            topicsOutcomeRecorded = true
            onboardingAnalytics.recordTopicsOutcome(
                assignment = state.topicsVariantAssignment,
                action = action,
                selectedTopicIds = state.selectedTopicIds,
            )
        }
        val initialActiveTopic = if (state.selectedTopicIds.size == 1) {
            state.selectedTopicIds.first()
        } else {
            null
        }
        _uiState.update {
            it.copy(
                step = OnboardingStep.PickShows,
                activePickTopicId = initialActiveTopic,
                expandedTopicId = null,
                combinedVisibleCount = DEFAULT_GENRE_PAGE_SIZE,
                statusMessage = null,
            )
        }
        val topicsToLoad = state.selectedTopicIds.ifEmpty {
            state.topics.take(PRIORITY_TOPIC_COUNT).map { it.id }
        }
        topicsToLoad.forEach { topicId ->
            ensureGenreShowsLoaded(topicId)
        }
    }

    fun onSelectPickTopicFilter(topicId: String?) {
        _uiState.update {
            it.copy(
                activePickTopicId = topicId,
                combinedVisibleCount = DEFAULT_GENRE_PAGE_SIZE,
            )
        }
        if (topicId != null) {
            ensureGenreShowsLoaded(topicId)
        } else {
            _uiState.value.selectedTopicIds.forEach { ensureGenreShowsLoaded(it) }
        }
    }

    fun onOpenSeeAll(topicId: String) {
        expandedSearchJob?.cancel()
        _uiState.update {
            it.copy(
                expandedTopicId = topicId,
                expandedSearchQuery = "",
                expandedSearchResults = emptyList(),
                isExpandedSearching = false,
            )
        }
        ensureGenreShowsLoaded(topicId)
    }

    fun onExpandedSearchQueryChanged(query: String) {
        _uiState.update { it.copy(expandedSearchQuery = query) }
        expandedSearchJob?.cancel()
        val trimmed = query.trim()
        val topic = _uiState.value.topics.firstOrNull { it.id == _uiState.value.expandedTopicId }
        if (trimmed.length < 2 || topic == null) {
            _uiState.update { it.copy(expandedSearchResults = emptyList(), isExpandedSearching = false) }
            return
        }
        expandedSearchJob = viewModelScope.launch {
            delay(220)
            _uiState.update { it.copy(isExpandedSearching = true) }
            val result = if (topic.appleGenreId > 0) {
                podcastRepository.searchDirectoryByGenre(
                    query = trimmed,
                    genreId = topic.appleGenreId,
                    limit = 30,
                    offset = 0,
                )
            } else {
                podcastRepository.searchDirectory(trimmed)
            }
            result
                .onSuccess { results ->
                    _uiState.update { it.copy(expandedSearchResults = results, isExpandedSearching = false) }
                }
                .onFailure { _ ->
                    _uiState.update { state ->
                        state.copy(expandedSearchResults = emptyList(), isExpandedSearching = false)
                    }
                }
        }
    }

    fun onLoadMoreShows(topicId: String?) {
        if (topicId != null) {
            loadMoreForSingleGenre(topicId)
            return
        }
        val state = _uiState.value
        val selectedIds = state.selectedTopicIds
        if (selectedIds.isEmpty()) return
        val nextCombined = state.combinedVisibleCount + DEFAULT_GENRE_PAGE_SIZE
        _uiState.update { it.copy(combinedVisibleCount = nextCombined) }
        val perTopicTarget = (nextCombined / selectedIds.size) + DEFAULT_GENRE_PAGE_SIZE
        selectedIds.forEach { id ->
            val feed = state.genreShowFeeds[id]
            if (feed == null || !feed.chartLoaded) {
                ensureGenreShowsLoaded(id)
            } else if (feed.allLoadedShows.size < perTopicTarget && feed.hasMoreRemote && !feed.isLoadingMore) {
                fetchNextGenreSearchPage(id)
            }
        }
    }

    private fun loadMoreForSingleGenre(topicId: String) {
        val feed = _uiState.value.genreShowFeeds[topicId]
        if (feed == null || (!feed.chartLoaded && !feed.isLoadingChart)) {
            ensureGenreShowsLoaded(topicId)
            return
        }
        if (feed.visibleCount < feed.allLoadedShows.size) {
            val nextVisible = (feed.visibleCount + DEFAULT_GENRE_PAGE_SIZE)
                .coerceAtMost(feed.allLoadedShows.size)
            updateGenreFeed(topicId) { it.copy(visibleCount = nextVisible) }
            prewarmShowUrls(feed.allLoadedShows.subList(feed.visibleCount, nextVisible))
            if (feed.allLoadedShows.size - nextVisible <= DEFAULT_GENRE_PAGE_SIZE &&
                feed.hasMoreRemote &&
                !feed.isLoadingMore
            ) {
                fetchNextGenreSearchPage(topicId)
            }
            return
        }
        if (feed.hasMoreRemote && !feed.isLoadingMore && !feed.isLoadingChart) {
            fetchNextGenreSearchPage(topicId)
        }
    }

    private fun ensureGenreShowsLoaded(topicId: String) {
        val state = _uiState.value
        val topic = state.topics.firstOrNull { it.id == topicId } ?: return
        val existing = state.genreShowFeeds[topicId]
        if (existing != null && (existing.chartLoaded || existing.isLoadingChart)) return

        val seeded = existing?.allLoadedShows?.ifEmpty { topic.shows } ?: topic.shows
        updateGenreFeed(topicId) {
            it.copy(
                allLoadedShows = seeded,
                visibleCount = maxOf(it.visibleCount, DEFAULT_GENRE_PAGE_SIZE),
                isLoadingChart = true,
            )
        }

        viewModelScope.launch {
            val deviceCountry = resolveDeviceCountryCode()
            val charts = fetchGenreChartsOrEmpty(
                countryCode = deviceCountry,
                genreId = topic.appleGenreId,
            )
            val mergedShows = mergeGenreShows(
                topicId = topic.id,
                curatedShows = topic.shows,
                charts = charts,
            )
            updateGenreFeed(topicId) { current ->
                current.copy(
                    allLoadedShows = mergeUniqueShows(mergedShows, current.allLoadedShows),
                    isLoadingChart = false,
                    chartLoaded = true,
                )
            }
            prewarmShowUrls(mergedShows.take(DEFAULT_GENRE_PAGE_SIZE))
        }
    }

    private fun fetchNextGenreSearchPage(topicId: String) {
        val state = _uiState.value
        val topic = state.topics.firstOrNull { it.id == topicId } ?: return
        val feed = state.genreShowFeeds[topicId] ?: return
        if (feed.isLoadingMore || !feed.hasMoreRemote || topic.appleGenreId <= 0) return

        val offset = feed.searchOffset
        if (offset >= MAX_GENRE_SEARCH_OFFSET) {
            updateGenreFeed(topicId) { it.copy(hasMoreRemote = false) }
            return
        }
        updateGenreFeed(topicId) { it.copy(isLoadingMore = true) }

        viewModelScope.launch {
            val fetched = podcastRepository.searchDirectoryByGenre(
                query = topic.title,
                genreId = topic.appleGenreId,
                limit = GENRE_SEARCH_PAGE_SIZE,
                offset = offset,
            ).getOrDefault(emptyList())

            val mapped = fetched.map { podcast ->
                OnboardingShow(
                    id = podcast.feedUrl,
                    title = podcast.title,
                    author = podcast.author,
                    feedUrl = podcast.feedUrl,
                    artworkUrl = OnboardingCatalog.toOnboardingArtworkUrl(podcast.artworkUrl),
                    topicId = topic.id,
                )
            }

            updateGenreFeed(topicId) { current ->
                val combined = mergeUniqueShows(current.allLoadedShows, mapped)
                val addedCount = combined.size - current.allLoadedShows.size
                val nextOffset = offset + GENRE_SEARCH_PAGE_SIZE
                val hasMore = fetched.size >= GENRE_SEARCH_PAGE_SIZE &&
                    addedCount > 0 &&
                    nextOffset < MAX_GENRE_SEARCH_OFFSET
                current.copy(
                    allLoadedShows = combined,
                    visibleCount = (current.visibleCount + DEFAULT_GENRE_PAGE_SIZE)
                        .coerceAtMost(combined.size.coerceAtLeast(DEFAULT_GENRE_PAGE_SIZE)),
                    isLoadingMore = false,
                    searchOffset = nextOffset,
                    hasMoreRemote = hasMore,
                )
            }
            prewarmShowUrls(mapped.take(DEFAULT_GENRE_PAGE_SIZE))
        }
    }

    private suspend fun fetchGenreChartsOrEmpty(
        countryCode: String,
        genreId: Int,
    ): List<ChartPodcast> =
        podcastRepository.fetchTopPodcastsByGenre(
            countryCode = countryCode,
            genreId = genreId,
            limit = GENRE_CHART_FETCH_LIMIT,
        ).getOrDefault(emptyList())

    private fun updateGenreFeed(
        topicId: String,
        transform: (GenreShowFeedState) -> GenreShowFeedState,
    ) {
        _uiState.update { state ->
            val current = state.genreShowFeeds[topicId] ?: GenreShowFeedState()
            val updatedMap = state.genreShowFeeds.toMutableMap()
            updatedMap[topicId] = transform(current)
            state.copy(genreShowFeeds = updatedMap)
        }
    }

    private fun prewarmShowUrls(shows: List<OnboardingShow>) {
        val urls = shows
            .map { it.artworkUrl.trim() }
            .filter { it.isNotBlank() && prewarmedUrls.add(it) }
        if (urls.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            runSuspendCatching {
                val loader = SingletonImageLoader.get(application)
                urls.forEach { url ->
                    loader.enqueue(buildPrewarmRequest(url))
                }
            }
        }
    }

    fun onToggleShow(show: OnboardingShow) {
        var added = false
        _uiState.update { state ->
            val key = show.selectionKey
            val index = state.selectedShows.indexOfFirst { it.selectionKey == key }
            val updated = if (index >= 0) {
                state.selectedShows.toMutableList().apply { removeAt(index) }
            } else {
                added = true
                state.selectedShows + show
            }
            state.copy(
                selectedShows = updated,
                statusMessage = null,
            )
        }
        if (added) {
            enrichGenreWithSimilarShows(show)
        }
    }

    private fun enrichGenreWithSimilarShows(anchorShow: OnboardingShow) {
        val state = _uiState.value
        val topic = resolveTopicForShow(anchorShow, state.topics) ?: return
        moreLikeThisJob?.cancel()
        moreLikeThisJob = viewModelScope.launch {
            val remoteShows = fetchRemoteSimilarShows(anchorShow, topic)
            if (remoteShows.isEmpty()) return@launch
            var addedShows: List<OnboardingShow> = emptyList()
            updateGenreFeed(topic.id) { current ->
                val base = current.allLoadedShows.ifEmpty { topic.shows }
                val existingKeys = base.mapTo(HashSet()) { it.selectionKey }
                val existingTitles = base.mapTo(HashSet()) { normalizeShowTitleKey(it.title) }
                val distinctNew = remoteShows
                    .filter { show ->
                        show.selectionKey !in existingKeys &&
                            normalizeShowTitleKey(show.title) !in existingTitles
                    }
                    .take(SIMILAR_INJECT_LIMIT)
                addedShows = distinctNew
                if (distinctNew.isEmpty()) {
                    current
                } else {
                    val merged = insertSimilarAfterAnchor(base, anchorShow, distinctNew)
                    current.copy(
                        allLoadedShows = merged,
                        visibleCount = maxOf(current.visibleCount, DEFAULT_GENRE_PAGE_SIZE),
                    )
                }
            }
            if (addedShows.isNotEmpty()) {
                val newMarkers = addedShows.associate { it.selectionKey to anchorShow.title }
                _uiState.update { current ->
                    current.copy(
                        enrichedTopicNotes = current.enrichedTopicNotes + (topic.id to "Similar to ${anchorShow.title}"),
                        similarSourceByShowKey = current.similarSourceByShowKey + newMarkers,
                    )
                }
                prewarmShowUrls(addedShows)
            }
        }
    }

    private suspend fun fetchRemoteSimilarShows(
        anchorShow: OnboardingShow,
        topic: OnboardingTopic?,
    ): List<OnboardingShow> {
        val query = buildSimilarSearchQuery(anchorShow, topic)
        val raw = if (topic != null && topic.appleGenreId > 0) {
            podcastRepository.searchDirectoryByGenre(
                query = query,
                genreId = topic.appleGenreId,
                limit = MORE_LIKE_THIS_FETCH_LIMIT,
                offset = 0,
            ).getOrDefault(emptyList())
        } else {
            podcastRepository.searchDirectory(query).getOrDefault(emptyList())
        }
        val targetTopicId = topic?.id ?: anchorShow.topicId
        val anchorTitleLower = anchorShow.title.trim().lowercase()
        return raw
            .filterNot { it.title.trim().lowercase() == anchorTitleLower }
            .map { podcast ->
                OnboardingShow(
                    id = podcast.feedUrl,
                    title = podcast.title,
                    author = podcast.author,
                    feedUrl = podcast.feedUrl,
                    artworkUrl = OnboardingCatalog.toOnboardingArtworkUrl(podcast.artworkUrl),
                    topicId = targetTopicId,
                )
            }
    }

    fun onToggleDirectoryPodcast(podcast: DirectoryPodcast) {
        onToggleShow(
            OnboardingShow(
                id = podcast.feedUrl,
                title = podcast.title,
                author = podcast.author,
                feedUrl = podcast.feedUrl,
                artworkUrl = podcast.artworkUrl,
                topicId = podcast.category.lowercase(),
            ),
        )
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, statusMessage = null) }
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(280)
            _uiState.update { it.copy(isSearching = true) }
            podcastRepository.searchDirectory(trimmed)
                .onSuccess { results ->
                    _uiState.update { it.copy(searchResults = results, isSearching = false) }
                }
                .onFailure {
                    _uiState.update { state ->
                        state.copy(
                            searchResults = emptyList(),
                            isSearching = false,
                            statusMessage = "Could not search podcasts right now.",
                        )
                    }
                }
        }
    }

    fun onImportOpmlUri(uri: Uri) {
        viewModelScope.launch {
            val content = readOpmlContent(uri)
            if (content.isNullOrBlank()) {
                _uiState.update { it.copy(statusMessage = "Could not read that OPML file.") }
                return@launch
            }
            val feedUrls = parseOpmlFeedUrls(content)
            if (feedUrls.isEmpty()) {
                _uiState.update { it.copy(statusMessage = "No podcast feeds found in that OPML file.") }
                return@launch
            }
            subscribeFeedsAndFinish(feedUrls)
        }
    }

    private suspend fun readOpmlContent(uri: Uri): String? = withContext(ioDispatcher) {
        runSuspendCatching {
            application.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    fun onFinishWithSelectedShows() {
        val selected = _uiState.value.selectedShows
        if (selected.isEmpty()) {
            onSkipAll()
            return
        }
        viewModelScope.launch {
            val resolvedUrls = resolveFeedUrls(selected)
            subscribeFeedsAndFinish(resolvedUrls)
        }
    }

    private suspend fun resolveFeedUrls(shows: List<OnboardingShow>): List<String> = coroutineScope {
        shows.map { show -> async { resolveShowFeedUrl(show) } }
            .awaitAll()
            .filterNotNull()
            .distinct()
    }

    private suspend fun resolveShowFeedUrl(show: OnboardingShow): String? = when {
        show.feedUrl.isNotBlank() -> show.feedUrl
        show.appleId.isNotBlank() -> podcastRepository.lookupPodcastById(show.appleId).getOrNull()?.feedUrl
        else -> null
    }

    fun onSkipAll() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
        }
    }

    private fun subscribeFeedsAndFinish(feedUrls: List<String>) {
        if (feedUrls.isEmpty()) {
            _uiState.update {
                it.copy(
                    step = OnboardingStep.PickShows,
                    statusMessage = "Could not resolve selected podcast feeds. Try again or tap Skip.",
                )
            }
            return
        }
        _uiState.update { it.copy(step = OnboardingStep.SettingUp, statusMessage = null) }
        viewModelScope.launch {
            val anySubscribed = subscribeAllFeeds(feedUrls)
            if (anySubscribed) {
                settingsRepository.setOnboardingCompleted(true)
            } else {
                _uiState.update {
                    it.copy(
                        step = OnboardingStep.PickShows,
                        statusMessage = "Could not subscribe right now. Check your connection or tap Skip.",
                    )
                }
            }
        }
    }

    private suspend fun subscribeAllFeeds(feedUrls: List<String>): Boolean = coroutineScope {
        feedUrls.map { url -> async { podcastRepository.subscribeByFeedUrl(url) } }
            .awaitAll()
            .any { it.isSuccess }
    }

}

private fun mergeGenreShows(
    topicId: String,
    curatedShows: List<OnboardingShow>,
    charts: List<ChartPodcast>,
): List<OnboardingShow> {
    val chartShows = charts.map { it.toOnboardingShow(topicId) }
    if (chartShows.isEmpty()) return curatedShows
    val chartArtByTitle = chartShows
        .filter { it.artworkUrl.isNotBlank() }
        .associateBy({ normalizeShowTitleKey(it.title) }, { it.artworkUrl })
    val refreshedCurated = curatedShows.map { show ->
        val freshArt = chartArtByTitle[normalizeShowTitleKey(show.title)]
        if (!freshArt.isNullOrBlank()) show.copy(artworkUrl = freshArt) else show
    }
    return mergeUniqueShows(chartShows, refreshedCurated)
}

private fun ChartPodcast.toOnboardingShow(topicId: String): OnboardingShow =
    OnboardingShow(
        id = "genre_chart_${topicId}_$appleId",
        title = title,
        author = author,
        appleId = appleId,
        artworkUrl = OnboardingCatalog.toOnboardingArtworkUrl(artworkUrl),
        topicId = topicId,
    )

private fun mergeUniqueShows(
    primary: List<OnboardingShow>,
    secondary: List<OnboardingShow>,
): List<OnboardingShow> {
    val result = ArrayList<OnboardingShow>(primary.size + secondary.size)
    val seenKeys = HashSet<String>()
    val seenTitles = HashSet<String>()
    (primary + secondary).forEach { show ->
        val key = show.selectionKey
        val normalizedTitle = normalizeShowTitleKey(show.title)
        if (seenKeys.add(key) && seenTitles.add(normalizedTitle)) {
            result.add(show)
        }
    }
    return result
}

private fun normalizeShowTitleKey(rawTitle: String): String {
    val lower = rawTitle.trim().lowercase()
    val stripped = lower
        .substringBefore(" from ")
        .substringBefore(" with ")
        .substringBefore(" by ")
        .substringBefore(": ")
        .removePrefix("the ")
        .removeSuffix(" podcast")
        .trim()
    val alphaNum = stripped.filter { it.isLetterOrDigit() }
    return alphaNum.ifEmpty { lower }
}

private fun resolveTopicForShow(
    show: OnboardingShow,
    topics: List<OnboardingTopic>,
): OnboardingTopic? =
    topics.firstOrNull { it.id == show.topicId }
        ?: topics.firstOrNull { topic ->
            val normalized = show.topicId.trim().lowercase()
            normalized.isNotEmpty() && topic.genreKeywords.any { normalized.contains(it) }
        }

private fun insertSimilarAfterAnchor(
    existing: List<OnboardingShow>,
    anchorShow: OnboardingShow,
    similar: List<OnboardingShow>,
): List<OnboardingShow> {
    val anchorIdx = existing.indexOfFirst { it.selectionKey == anchorShow.selectionKey }
    val insertAt = if (anchorIdx >= 0) (anchorIdx + 1).coerceAtMost(existing.size) else existing.size
    val head = existing.subList(0, insertAt)
    val tail = existing.subList(insertAt, existing.size)
    return mergeUniqueShows(head, similar + tail)
}

private fun buildSimilarSearchQuery(
    anchorShow: OnboardingShow,
    topic: OnboardingTopic?,
): String {
    val topicTitle = topic?.title?.trim().orEmpty()
    val showTitle = anchorShow.title.trim()
    return when {
        topicTitle.isNotEmpty() && showTitle.isNotEmpty() -> "$topicTitle $showTitle"
        topicTitle.isNotEmpty() -> topicTitle
        else -> showTitle
    }
}

private const val OUTCOME_CONTINUE = "continue"
private const val OUTCOME_SKIP = "skip"
private const val CHART_FETCH_LIMIT = 100
private const val GENRE_CHART_FETCH_LIMIT = 200
private const val GENRE_SEARCH_PAGE_SIZE = 50
private const val MAX_GENRE_SEARCH_OFFSET = 400
private const val PRIORITY_TOPIC_COUNT = 6
private const val PREWARM_ARTWORK_PX = 300
private const val SIMILAR_INJECT_LIMIT = 4
private const val MORE_LIKE_THIS_FETCH_LIMIT = 20
