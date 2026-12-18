package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PodcastDetailUiState(
    val podcast: Podcast? = null,
    val episodes: List<Episode> = emptyList(),
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey(PodcastDetailViewModel::class)
@Inject
class PodcastDetailViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val activePodcastId = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)
    private var refreshJob: Job? = null

    val uiState: StateFlow<PodcastDetailUiState> = activePodcastId
        .filterNotNull()
        .flatMapLatest { podcastId ->
            combine(
                podcastRepository.observePodcast(podcastId),
                episodeRepository.observeEpisodesForPodcast(podcastId),
                isRefreshing,
                statusMessage,
            ) { podcast, episodes, refreshing, message ->
                PodcastDetailUiState(
                    podcast = podcast,
                    episodes = episodes,
                    isRefreshing = refreshing,
                    statusMessage = message,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PodcastDetailUiState(),
        )

    fun loadPodcast(podcastId: String) {
        if (activePodcastId.value != podcastId) {
            refreshJob?.cancel()
            refreshJob = null
            isRefreshing.value = false
            activePodcastId.value = podcastId
            statusMessage.value = null
        }
    }

    fun refresh() {
        val podcastId = activePodcastId.value ?: return
        if (isRefreshing.value) return
        refreshJob = viewModelScope.launch {
            isRefreshing.value = true
            try {
                podcastRepository.refreshPodcast(podcastId)
                    .onFailure { statusMessage.value = it.message ?: "Feed refresh failed" }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun toggleStarred() {
        val podcastId = activePodcastId.value ?: return
        viewModelScope.launch {
            podcastRepository.toggleStarred(podcastId)
        }
    }

    fun updateShowSettings(
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    ) {
        val podcastId = activePodcastId.value ?: return
        viewModelScope.launch {
            podcastRepository.updateShowSettings(
                podcastId = podcastId,
                customPlaybackSpeed = customPlaybackSpeed,
                customTrimSilence = customTrimSilence,
                customVoiceBoost = customVoiceBoost,
                introSkipSeconds = introSkipSeconds,
                outroSkipSeconds = outroSkipSeconds,
            )
        }
    }

    fun unsubscribe() {
        val podcastId = activePodcastId.value ?: return
        viewModelScope.launch {
            podcastRepository.unsubscribe(podcastId)
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun enqueueNext(episodeId: String) {
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
            statusMessage.value = "Added to Up Next"
        }
    }

    fun toggleDownload(episode: Episode) {
        viewModelScope.launch {
            if (episode.isDownloaded) {
                episodeRepository.deleteDownload(episode.id)
                statusMessage.value = "Removed download"
            } else {
                episodeRepository.downloadEpisode(episode.id)
                statusMessage.value = "Downloading episode"
            }
        }
    }

    fun toggleEpisodeStarred(episodeId: String) {
        viewModelScope.launch {
            episodeRepository.toggleStarred(episodeId)
        }
    }

    fun dismissStatus() {
        statusMessage.value = null
    }
}
