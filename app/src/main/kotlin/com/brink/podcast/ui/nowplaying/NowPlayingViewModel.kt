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
    val isFavorite: Boolean = false,
    val isBookmarked: Boolean = false,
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

    private val currentEpisodeId = playbackController.snapshot
        .map { it.currentEpisode?.id }
        .distinctUntilChanged()

    private val currentEpisodeFromDb = currentEpisodeId
        .flatMapLatest { episodeId ->
            if (episodeId.isNullOrBlank()) {
                flowOf(null)
            } else {
                episodeRepository.observeEpisode(episodeId)
            }
        }

    private val currentBookmarks = currentEpisodeId
        .flatMapLatest { episodeId ->
            if (episodeId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                episodeRepository.observeBookmarks(episodeId)
            }
        }

    private val currentEpisodeMetadata = combine(
        currentEpisodeFromDb,
        currentBookmarks,
    ) { dbEpisode, bookmarks ->
        Pair(dbEpisode, bookmarks)
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playbackController.snapshot,
        stageMode,
        queueRepository.observeQueue(),
        currentEpisodeMetadata,
        settingsRepository.observeSettings(),
    ) { snapshot, mode, queue, episodeMetadata, settings ->
        val (dbEpisode, bookmarks) = episodeMetadata
        NowPlayingUiState(
            snapshot = snapshot,
            stageMode = mode,
            upNext = queue,
            bookmarks = bookmarks,
            isFavorite = dbEpisode?.isStarred ?: (snapshot.currentEpisode?.isStarred == true),
            isBookmarked = bookmarks.isNotEmpty(),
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
        val episode = uiState.value.snapshot.currentEpisode ?: return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.toggleStarred(episode.id)
        }
    }

    fun toggleQuickBookmark() {
        val snapshot = uiState.value.snapshot
        val episode = snapshot.currentEpisode ?: return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.toggleBookmark(
                episodeId = episode.id,
                positionMs = snapshot.positionMs,
            )
        }
    }

    fun addQuickBookmark() {
        val snapshot = uiState.value.snapshot
        val episode = snapshot.currentEpisode ?: return
        val positionMs = snapshot.positionMs
        val title = "Bookmark at ${formatDuration(positionMs)}"
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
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

    fun clearUpNext() {
        val currentId = uiState.value.snapshot.currentEpisode?.id
        val allIds = uiState.value.upNext.map { it.episode.id }
        val toRemove = allIds.filterNot { it == currentId }
        if (toRemove.isEmpty()) return
        viewModelScope.launch {
            if (toRemove.size == allIds.size) {
                queueRepository.clearQueue()
            } else {
                toRemove.forEach { episodeId ->
                    queueRepository.removeFromQueue(episodeId)
                }
            }
        }
    }
}
