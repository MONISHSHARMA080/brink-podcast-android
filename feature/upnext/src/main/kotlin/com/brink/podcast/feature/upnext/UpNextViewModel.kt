package com.brink.podcast.feature.upnext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.core.data.QueueRepository
import com.brink.podcast.core.data.SettingsRepository
import com.brink.podcast.core.model.AppScope
import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.PlaybackSnapshot
import com.brink.podcast.core.model.QueueEntry
import com.brink.podcast.core.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UpNextUiState(
    val entries: List<QueueEntry> = emptyList(),
    val playbackSnapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val effectiveSpeed: Float = 1.0f,
    val totalRemainingMs: Long = 0L,
)

@ContributesIntoMap(AppScope::class)
@ViewModelKey(UpNextViewModel::class)
@Inject
class UpNextViewModel(
    private val queueRepository: QueueRepository,
    private val settingsRepository: SettingsRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    val uiState: StateFlow<UpNextUiState> = combine(
        queueRepository.observeQueue(),
        playbackController.snapshot,
        settingsRepository.observeSettings(),
    ) { entries, snapshot, settings ->
        val effectiveSpeed = if (snapshot.currentEpisode != null) {
            snapshot.playbackSpeed
        } else {
            settings.defaultPlaybackSpeed
        }
        val queueRemainingMs = entries.sumOf { it.episode.remainingMs }
        UpNextUiState(
            entries = entries,
            playbackSnapshot = snapshot,
            effectiveSpeed = effectiveSpeed,
            totalRemainingMs = queueRemainingMs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UpNextUiState(),
    )

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun moveUp(index: Int) {
        if (index <= 0) return
        viewModelScope.launch {
            queueRepository.moveQueueItem(index, index - 1)
        }
    }

    fun moveDown(index: Int) {
        val lastIndex = uiState.value.entries.lastIndex
        if (index < 0 || index >= lastIndex) return
        viewModelScope.launch {
            queueRepository.moveQueueItem(index, index + 1)
        }
    }

    fun removeFromQueue(episodeId: String) {
        viewModelScope.launch {
            queueRepository.removeFromQueue(episodeId)
        }
    }

    fun clearQueue() {
        viewModelScope.launch {
            queueRepository.clearQueue()
        }
    }
}
