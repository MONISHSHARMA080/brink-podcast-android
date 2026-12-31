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

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val topics: List<OnboardingTopic> = OnboardingCatalog.baseTopics,
    val topicsVariantAssignment: OnboardingExperimentAssignment = OnboardingExperimentAssignment(),
    val selectedTopicIds: Set<String> = emptySet(),
    val expandedTopicId: String? = null,
    val selectedShows: List<OnboardingShow> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<DirectoryPodcast> = emptyList(),
    val isSearching: Boolean = false,
    val statusMessage: String? = null,
) {
    val selectedShowKeys: Set<String>
        get() = selectedShows.mapTo(HashSet()) { it.selectionKey }
}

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
                    state.copy(expandedTopicId = null)
                state.step == OnboardingStep.PickShows ->
                    state.copy(step = OnboardingStep.Topics, expandedTopicId = null)
                state.step == OnboardingStep.Topics ->
                    state.copy(step = OnboardingStep.Welcome)
                else -> state
            }
        }
    }

    fun onToggleTopic(topicId: String) {
        _uiState.update { state ->
            val updated = state.selectedTopicIds.toMutableSet()
            if (!updated.add(topicId)) {
                updated.remove(topicId)
            }
            state.copy(selectedTopicIds = updated)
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
        _uiState.update {
            it.copy(step = OnboardingStep.PickShows, expandedTopicId = null, statusMessage = null)
        }
    }

    fun onOpenSeeAll(topicId: String) {
        _uiState.update { it.copy(expandedTopicId = topicId) }
    }

    fun onToggleShow(show: OnboardingShow) {
        _uiState.update { state ->
            val key = show.selectionKey
            val index = state.selectedShows.indexOfFirst { it.selectionKey == key }
            val updated = if (index >= 0) {
                state.selectedShows.toMutableList().apply { removeAt(index) }
            } else {
                state.selectedShows + show
            }
            state.copy(selectedShows = updated, statusMessage = null)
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

    private companion object {
        const val OUTCOME_CONTINUE = "continue"
        const val OUTCOME_SKIP = "skip"
        const val CHART_FETCH_LIMIT = 100
        const val PRIORITY_TOPIC_COUNT = 6
        const val PREWARM_ARTWORK_PX = 300
    }
}
