package com.brink.podcast.ui.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.runSuspendCatching
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.designsystem.components.formatDuration
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class NowPlayingStageMode {
    Artwork,
    Chapters,
    UpNext,
    PlaybackEffects,
}

data class NowPlayingUiState(
    val snapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val stageMode: NowPlayingStageMode = NowPlayingStageMode.Artwork,
    val upNext: List<QueueEntry> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val isFavorite: Boolean = false,
    val isBookmarked: Boolean = false,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadErrorMessage: String? = null,
    val skipBackwardSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
)

private data class OptimisticToggle(
    val episodeId: String,
    val value: Boolean,
    val seq: Long,
)

private data class NowPlayingTransientState(
    val stageMode: NowPlayingStageMode = NowPlayingStageMode.Artwork,
    val optimisticFavorite: OptimisticToggle? = null,
    val optimisticBookmark: OptimisticToggle? = null,
    val downloadErrorByEpisode: Pair<String, String>? = null,
)

private data class EpisodeMetadataState(
    val episode: Episode?,
    val bookmarks: List<Bookmark>,
    val downloadingIds: Set<String>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class NowPlayingViewModel(
    private val playbackController: PodcastPlaybackController,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    settingsRepository: SettingsRepository,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val transientState = MutableStateFlow(NowPlayingTransientState())
    private val pendingDownloadIds: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val requestSeq = AtomicLong(0L)
    private var downloadErrorJob: Job? = null

    private val currentEpisodeId = playbackController.snapshot
        .map { it.currentEpisode?.id }
        .distinctUntilChanged()

    private val episodeMetadataState = combine(
        currentEpisodeId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else episodeRepository.observeEpisode(id)
        },
        currentEpisodeId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else episodeRepository.observeBookmarks(id)
        },
        episodeRepository.downloadingEpisodeIds,
    ) { dbEpisode, bookmarks, downloadingIds ->
        EpisodeMetadataState(dbEpisode, bookmarks, downloadingIds)
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playbackController.snapshot,
        transientState,
        queueRepository.observeQueue(),
        episodeMetadataState,
        settingsRepository.observeSettings(),
    ) { snapshot, transient, queue, metadata, settings ->
        val episodeId = snapshot.currentEpisode?.id
        NowPlayingUiState(
            snapshot = snapshot,
            stageMode = transient.stageMode,
            upNext = queue,
            bookmarks = metadata.bookmarks,
            isFavorite = transient.optimisticFavorite?.takeIf { it.episodeId == episodeId }?.value
                ?: metadata.episode?.isStarred
                ?: (snapshot.currentEpisode?.isStarred == true),
            isBookmarked = transient.optimisticBookmark?.takeIf { it.episodeId == episodeId }?.value
                ?: metadata.bookmarks.isNotEmpty(),
            isDownloaded = metadata.episode?.isDownloaded
                ?: (snapshot.currentEpisode?.isDownloaded == true),
            isDownloading = episodeId != null && episodeId in metadata.downloadingIds,
            downloadErrorMessage = transient.downloadErrorByEpisode
                ?.takeIf { it.first == episodeId }
                ?.second,
            skipBackwardSeconds = settings.skipBackwardSeconds,
            skipForwardSeconds = settings.skipForwardSeconds,
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(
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

    fun toggleTrimSilence() =
        playbackController.setTrimSilence(!uiState.value.snapshot.trimSilenceEnabled)

    fun toggleVoiceBoost() =
        playbackController.setVoiceBoost(!uiState.value.snapshot.voiceBoostEnabled)

    fun setStageMode(mode: NowPlayingStageMode) {
        transientState.update { it.copy(stageMode = mode) }
    }

    fun toggleFavoriteEpisode() {
        val episode = currentEpisodeOrNull() ?: return
        val current = transientState.value.optimisticFavorite
            ?.takeIf { it.episodeId == episode.id }
            ?.value
            ?: if (uiState.value.snapshot.currentEpisode?.id == episode.id) {
                uiState.value.isFavorite
            } else {
                episode.isStarred
            }
        val next = !current
        runOptimisticToggle(
            episode = episode,
            nextValue = next,
            apply = { state, toggle -> state.copy(optimisticFavorite = toggle) },
            matches = { state, seq ->
                state.optimisticFavorite?.seq == seq && state.optimisticFavorite.episodeId == episode.id
            },
            persistAndAwait = {
                episodeRepository.toggleStarred(episode.id)
                episodeRepository.observeEpisode(episode.id).first { it?.isStarred == next }
            },
        )
    }

    fun toggleQuickBookmark() {
        val snapshot = playbackController.snapshot.value
        val episode = currentEpisodeOrNull() ?: return
        val current = transientState.value.optimisticBookmark
            ?.takeIf { it.episodeId == episode.id }
            ?.value
            ?: if (uiState.value.snapshot.currentEpisode?.id == episode.id) {
                uiState.value.isBookmarked
            } else {
                false
            }
        runOptimisticToggle(
            episode = episode,
            nextValue = !current,
            apply = { state, toggle -> state.copy(optimisticBookmark = toggle) },
            matches = { state, seq ->
                state.optimisticBookmark?.seq == seq && state.optimisticBookmark.episodeId == episode.id
            },
            persistAndAwait = {
                val added = episodeRepository.toggleBookmark(
                    episodeId = episode.id,
                    positionMs = snapshot.positionMs,
                )
                episodeRepository.observeBookmarks(episode.id).first { it.isNotEmpty() == added }
            },
        )
    }

    private fun runOptimisticToggle(
        episode: Episode,
        nextValue: Boolean,
        apply: (NowPlayingTransientState, OptimisticToggle?) -> NowPlayingTransientState,
        matches: (NowPlayingTransientState, Long) -> Boolean,
        persistAndAwait: suspend () -> Unit,
    ) {
        val seq = requestSeq.incrementAndGet()
        transientState.update { apply(it, OptimisticToggle(episode.id, nextValue, seq)) }
        viewModelScope.launch {
            runSuspendCatching {
                episodeRepository.ensureEpisodeStored(episode)
                withTimeoutOrNull(OPTIMISTIC_SETTLE_TIMEOUT_MS) { persistAndAwait() }
            }
            transientState.update { state ->
                if (matches(state, seq)) apply(state, null) else state
            }
        }
    }

    fun addQuickBookmark() {
        val snapshot = playbackController.snapshot.value
        val episode = currentEpisodeOrNull() ?: return
        val positionMs = snapshot.positionMs
        val title = "Bookmark at ${formatDuration(positionMs)}"
        viewModelScope.launch {
            runSuspendCatching {
                episodeRepository.ensureEpisodeStored(episode)
                episodeRepository.addBookmark(
                    episodeId = episode.id,
                    positionMs = positionMs,
                    title = title,
                )
            }
        }
    }

    fun toggleDownloadCurrentEpisode() {
        val episode = playbackController.snapshot.value.currentEpisode ?: return
        if (episode.id in episodeRepository.downloadingEpisodeIds.value) {
            episodeRepository.cancelDownload(episode.id)
            pendingDownloadIds.remove(episode.id)
            return
        }
        if (!pendingDownloadIds.add(episode.id)) return
        dismissDownloadError()
        viewModelScope.launch {
            var isRemoving = false
            try {
                runSuspendCatching {
                    isRemoving = episodeRepository.observeEpisode(episode.id).first()?.isDownloaded
                        ?: episode.isDownloaded
                    if (isRemoving) {
                        episodeRepository.deleteDownload(episode.id)
                    } else {
                        episodeRepository.ensureEpisodeStored(episode)
                        if (episode.id !in episodeRepository.downloadingEpisodeIds.value) {
                            episodeRepository.downloadEpisode(episode.id).onFailure { throw it }
                        }
                    }
                }.onFailure { error ->
                    val fallback = if (isRemoving) "Couldn't remove download" else "Couldn't download episode"
                    showDownloadError(
                        episodeId = episode.id,
                        message = error.message?.takeIf { it.isNotBlank() } ?: fallback,
                    )
                }
            } finally {
                pendingDownloadIds.remove(episode.id)
            }
        }
    }

    fun dismissDownloadError() {
        downloadErrorJob?.cancel()
        downloadErrorJob = null
        transientState.update { it.copy(downloadErrorByEpisode = null) }
    }

    fun playQueueEpisode(episode: Episode) = playbackController.playEpisode(episode)

    fun removeQueueEpisode(episodeId: String) {
        viewModelScope.launch {
            queueRepository.removeFromQueue(episodeId)
        }
    }

    fun clearUpNext() {
        val currentId = uiState.value.snapshot.currentEpisode?.id
        if (uiState.value.upNext.none { it.episode.id != currentId }) return
        viewModelScope.launch {
            queueRepository.clearQueueExcept(currentId)
        }
    }

    private fun currentEpisodeOrNull(): Episode? =
        playbackController.snapshot.value.currentEpisode ?: uiState.value.snapshot.currentEpisode

    private fun showDownloadError(episodeId: String, message: String) {
        if (playbackController.snapshot.value.currentEpisode?.id != episodeId) return
        downloadErrorJob?.cancel()
        val entry = episodeId to message
        transientState.update { it.copy(downloadErrorByEpisode = entry) }
        downloadErrorJob = viewModelScope.launch {
            delay(DOWNLOAD_ERROR_DURATION_MS)
            transientState.update { state ->
                if (state.downloadErrorByEpisode == entry) state.copy(downloadErrorByEpisode = null) else state
            }
        }
    }

    private companion object {
        const val OPTIMISTIC_SETTLE_TIMEOUT_MS = 800L
        const val DOWNLOAD_ERROR_DURATION_MS = 3_500L
    }
}
