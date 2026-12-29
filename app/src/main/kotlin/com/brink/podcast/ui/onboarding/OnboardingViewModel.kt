package com.brink.podcast.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.DirectoryPodcast
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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

enum class OnboardingStep {
    Welcome,
    Topics,
    PickShows,
    SettingUp,
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val selectedTopicIds: Set<String> = emptySet(),
    val selectedShows: List<OnboardingShow> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<DirectoryPodcast> = emptyList(),
    val isSearching: Boolean = false,
    val statusMessage: String? = null,
    val isComplete: Boolean = false,
) {
    val selectedFeedUrls: Set<String>
        get() = selectedShows.mapTo(HashSet()) { it.feedUrl }
}

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class OnboardingViewModel(
    private val podcastRepository: PodcastRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun onContinueFromWelcome() {
        _uiState.update { it.copy(step = OnboardingStep.Topics, statusMessage = null) }
    }

    fun onBack() {
        _uiState.update { state ->
            when (state.step) {
                OnboardingStep.Topics -> state.copy(step = OnboardingStep.Welcome)
                OnboardingStep.PickShows -> state.copy(step = OnboardingStep.Topics)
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

    fun onContinueFromTopics() {
        _uiState.update { it.copy(step = OnboardingStep.PickShows, statusMessage = null) }
    }

    fun onSkipToPickShows() {
        _uiState.update { it.copy(step = OnboardingStep.PickShows, statusMessage = null) }
    }

    fun onToggleShow(show: OnboardingShow) {
        _uiState.update { state ->
            val existing = state.selectedShows.any { it.feedUrl == show.feedUrl }
            val updated = if (existing) {
                state.selectedShows.filterNot { it.feedUrl == show.feedUrl }
            } else {
                state.selectedShows + show
            }
            state.copy(selectedShows = updated)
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
            val result = podcastRepository.searchDirectory(trimmed)
            _uiState.update { state ->
                state.copy(
                    searchResults = result.getOrDefault(emptyList()),
                    isSearching = false,
                )
            }
        }
    }

    fun onImportOpmlText(opmlXml: String) {
        val feedUrls = parseOpmlFeedUrls(opmlXml)
        if (feedUrls.isEmpty()) {
            _uiState.update { it.copy(statusMessage = "No podcast feeds found in that OPML file.") }
            return
        }
        subscribeAndFinish(feedUrls)
    }

    fun onFinishWithSelectedShows() {
        val feeds = _uiState.value.selectedShows.map { it.feedUrl }
        subscribeAndFinish(feeds)
    }

    fun onSkipAll() {
        viewModelScope.launch {
            settingsRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(isComplete = true) }
        }
    }

    private fun subscribeAndFinish(feedUrls: List<String>) {
        if (feedUrls.isEmpty()) {
            onSkipAll()
            return
        }
        _uiState.update { it.copy(step = OnboardingStep.SettingUp, statusMessage = null) }
        viewModelScope.launch {
            val minDisplayTime = async { delay(1200) }
            coroutineScope {
                feedUrls.take(16).map { url ->
                    async { podcastRepository.subscribeByFeedUrl(url) }
                }.awaitAll()
            }
            minDisplayTime.await()
            settingsRepository.setOnboardingCompleted(true)
            _uiState.update { it.copy(isComplete = true) }
        }
    }
}
