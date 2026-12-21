package com.brink.podcast.ui.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NowPlayingStageMode {
    Artwork,
    Chapters,
    UpNext,
}

data class NowPlayingUiState(
    val snapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val stageMode: NowPlayingStageMode = NowPlayingStageMode.Artwork,
    val upNext: List<QueueEntry> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val skipBackwardSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class NowPlayingViewModel(
    private val playbackController: PodcastPlaybackController,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val stageMode = MutableStateFlow(NowPlayingStageMode.Artwork)

    private val currentBookmarks = playbackController.snapshot
        .map { it.currentEpisode?.id }
        .distinctUntilChanged()
        .flatMapLatest { episodeId ->
            if (episodeId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                episodeRepository.observeBookmarks(episodeId)
            }
        }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playbackController.snapshot,
        stageMode,
        queueRepository.observeQueue(),
        currentBookmarks,
        settingsRepository.observeSettings(),
    ) { snapshot, mode, queue, bookmarks, settings ->
        NowPlayingUiState(
            snapshot = snapshot,
            stageMode = mode,
            upNext = queue,
            bookmarks = bookmarks,
            skipBackwardSeconds = settings.skipBackwardSeconds,
            skipForwardSeconds = settings.skipForwardSeconds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NowPlayingUiState(snapshot = playbackController.snapshot.value),
    )

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun skipForward() = playbackController.skipForward(uiState.value.skipForwardSeconds)

    fun skipBackward() = playbackController.skipBackward(uiState.value.skipBackwardSeconds)

    fun setSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)

    fun setSleepTimer(minutes: Int?) = playbackController.setSleepTimer(minutes)

    fun toggleTrimSilence() {
        playbackController.setTrimSilence(!uiState.value.snapshot.trimSilenceEnabled)
    }

    fun toggleVoiceBoost() {
        playbackController.setVoiceBoost(!uiState.value.snapshot.voiceBoostEnabled)
    }

    fun setStageMode(mode: NowPlayingStageMode) {
        stageMode.value = mode
    }

    fun toggleFavoriteEpisode() {
        val episodeId = uiState.value.snapshot.currentEpisode?.id ?: return
        viewModelScope.launch {
            episodeRepository.toggleStarred(episodeId)
        }
    }

    fun addQuickBookmark() {
        val snapshot = uiState.value.snapshot
        val episode = snapshot.currentEpisode ?: return
        val positionMs = snapshot.positionMs
        val title = "Bookmark at ${formatDuration(positionMs)}"
        viewModelScope.launch {
            episodeRepository.addBookmark(
                episodeId = episode.id,
                positionMs = positionMs,
                title = title,
            )
        }
    }

    fun playQueueEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun removeQueueEpisode(episodeId: String) {
        viewModelScope.launch {
            queueRepository.removeFromQueue(episodeId)
        }
    }
}
