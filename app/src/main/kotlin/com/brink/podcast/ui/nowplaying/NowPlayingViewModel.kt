package com.brink.podcast.ui.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.ui.designsystem.components.formatDuration
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.runSuspendCatching
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import java.util.concurrent.ConcurrentHashMap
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadErrorMessage: String? = null,
    val skipBackwardSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
)

private data class DownloadState(
    val downloadingIds: Set<String>,
    val errorByEpisode: Pair<String, String>?,
)

private data class EpisodeMetadataState(
    val episode: Episode?,
    val bookmarks: List<Bookmark>,
    val optimisticFavorite: Pair<String, Boolean>?,
    val optimisticBookmark: Pair<String, Boolean>?,
    val downloadState: DownloadState,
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

    private val stageMode = MutableStateFlow(NowPlayingStageMode.Artwork)
    private val optimisticFavorite = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val optimisticBookmark = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val downloadErrorMessage = MutableStateFlow<Pair<String, String>?>(null)
    private val pendingDownloadIds: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private var downloadErrorJob: Job? = null
    private var downloadErrorSeq: Long = 0L
    private var favoriteRequestSeq: Long = 0L
    private var bookmarkRequestSeq: Long = 0L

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

    private val downloadState = combine(
        episodeRepository.downloadingEpisodeIds,
        downloadErrorMessage,
    ) { downloadingIds, errorByEpisode ->
        DownloadState(
            downloadingIds = downloadingIds,
            errorByEpisode = errorByEpisode,
        )
    }

    private val episodeMetadataState = combine(
        currentEpisodeFromDb,
        currentBookmarks,
        optimisticFavorite,
        optimisticBookmark,
        downloadState,
    ) { dbEpisode, bookmarks, optFav, optBookmark, dlState ->
        EpisodeMetadataState(
            episode = dbEpisode,
            bookmarks = bookmarks,
            optimisticFavorite = optFav,
            optimisticBookmark = optBookmark,
            downloadState = dlState,
        )
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playbackController.snapshot,
        stageMode,
        queueRepository.observeQueue(),
        episodeMetadataState,
        settingsRepository.observeSettings(),
    ) { snapshot, mode, queue, metadata, settings ->
        val episodeId = snapshot.currentEpisode?.id
        val resolvedFavorite = metadata.optimisticFavorite
            ?.takeIf { it.first == episodeId }
            ?.second
            ?: metadata.episode?.isStarred
            ?: (snapshot.currentEpisode?.isStarred == true)
        val resolvedBookmarked = metadata.optimisticBookmark
            ?.takeIf { it.first == episodeId }
            ?.second
            ?: metadata.bookmarks.isNotEmpty()
        val resolvedDownloaded = metadata.episode?.isDownloaded
            ?: (snapshot.currentEpisode?.isDownloaded == true)
        val isDownloading = episodeId != null && episodeId in metadata.downloadState.downloadingIds
        val resolvedDownloadError = metadata.downloadState.errorByEpisode
            ?.takeIf { it.first == episodeId }
            ?.second
        NowPlayingUiState(
            snapshot = snapshot,
            stageMode = mode,
            upNext = queue,
            bookmarks = metadata.bookmarks,
            isFavorite = resolvedFavorite,
            isBookmarked = resolvedBookmarked,
            isDownloaded = resolvedDownloaded,
            isDownloading = isDownloading,
            downloadErrorMessage = resolvedDownloadError,
            skipBackwardSeconds = settings.skipBackwardSeconds,
            skipForwardSeconds = settings.skipForwardSeconds,
        )
    }.flowOn(defaultDispatcher).stateIn(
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
        val episode = currentEpisodeOrNull() ?: return
        val nextFavorite = !resolveOptimisticValue(
            flow = optimisticFavorite,
            episodeId = episode.id,
            uiStateValue = uiState.value.isFavorite,
            fallback = episode.isStarred,
        )
        runOptimisticEpisodeToggle(
            episode = episode,
            nextValue = nextFavorite,
            flow = optimisticFavorite,
            nextSeq = { ++favoriteRequestSeq },
            currentSeq = { favoriteRequestSeq },
        ) {
            episodeRepository.toggleStarred(episode.id)
            episodeRepository.observeEpisode(episode.id).first { it?.isStarred == nextFavorite }
        }
    }

    fun toggleQuickBookmark() {
        val snapshot = playbackController.snapshot.value
        val episode = currentEpisodeOrNull() ?: return
        val nextBookmarked = !resolveOptimisticValue(
            flow = optimisticBookmark,
            episodeId = episode.id,
            uiStateValue = uiState.value.isBookmarked,
            fallback = false,
        )
        runOptimisticEpisodeToggle(
            episode = episode,
            nextValue = nextBookmarked,
            flow = optimisticBookmark,
            nextSeq = { ++bookmarkRequestSeq },
            currentSeq = { bookmarkRequestSeq },
        ) {
            val added = episodeRepository.toggleBookmark(
                episodeId = episode.id,
                positionMs = snapshot.positionMs,
            )
            episodeRepository.observeBookmarks(episode.id).first { it.isNotEmpty() == added }
        }
    }

    private fun currentEpisodeOrNull(): Episode? =
        playbackController.snapshot.value.currentEpisode ?: uiState.value.snapshot.currentEpisode

    private fun resolveOptimisticValue(
        flow: MutableStateFlow<Pair<String, Boolean>?>,
        episodeId: String,
        uiStateValue: Boolean,
        fallback: Boolean,
    ): Boolean = flow.value?.takeIf { it.first == episodeId }?.second
        ?: if (uiState.value.snapshot.currentEpisode?.id == episodeId) uiStateValue else fallback

    private fun runOptimisticEpisodeToggle(
        episode: Episode,
        nextValue: Boolean,
        flow: MutableStateFlow<Pair<String, Boolean>?>,
        nextSeq: () -> Long,
        currentSeq: () -> Long,
        persistAndAwait: suspend () -> Unit,
    ) {
        val requestSeq = nextSeq()
        flow.value = episode.id to nextValue
        viewModelScope.launch {
            val _ = runSuspendCatching {
                episodeRepository.ensureEpisodeStored(episode)
                withTimeoutOrNull(800L) { persistAndAwait() }
            }
            if (currentSeq() == requestSeq && flow.value?.first == episode.id) {
                flow.value = null
            }
        }
    }

    fun addQuickBookmark() {
        val snapshot = playbackController.snapshot.value
        val episode = snapshot.currentEpisode
            ?: uiState.value.snapshot.currentEpisode
            ?: return
        val positionMs = snapshot.positionMs
        val timestamp = formatDuration(positionMs)
        val title = "Bookmark at $timestamp"
        viewModelScope.launch {
            val _ = runSuspendCatching {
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
        if (episode.id in episodeRepository.downloadingEpisodeIds.value) return
        if (!pendingDownloadIds.add(episode.id)) return
        dismissDownloadError()
        viewModelScope.launch {
            try {
                val isCurrentlyDownloaded = episodeRepository.observeEpisode(episode.id).first()?.isDownloaded
                    ?: episode.isDownloaded
                if (isCurrentlyDownloaded) {
                    runSuspendCatching {
                        episodeRepository.deleteDownload(episode.id)
                    }.onFailure { error ->
                        showDownloadError(
                            episodeId = episode.id,
                            message = error.message?.takeIf { it.isNotBlank() } ?: "Couldn't remove download",
                        )
                    }
                    return@launch
                }
                runSuspendCatching {
                    episodeRepository.ensureEpisodeStored(episode)
                }.onFailure { error ->
                    showDownloadError(
                        episodeId = episode.id,
                        message = error.message?.takeIf { it.isNotBlank() } ?: "Couldn't download episode",
                    )
                    return@launch
                }
                if (episode.id in episodeRepository.downloadingEpisodeIds.value) return@launch
                episodeRepository.downloadEpisode(episode.id).onFailure { error ->
                    showDownloadError(
                        episodeId = episode.id,
                        message = error.message?.takeIf { it.isNotBlank() } ?: "Couldn't download episode",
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
        downloadErrorMessage.value = null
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

    private fun showDownloadError(episodeId: String, message: String) {
        if (playbackController.snapshot.value.currentEpisode?.id != episodeId) return
        downloadErrorJob?.cancel()
        val requestSeq = ++downloadErrorSeq
        downloadErrorMessage.value = episodeId to message
        downloadErrorJob = viewModelScope.launch {
            delay(3_500L)
            if (downloadErrorSeq == requestSeq) {
                downloadErrorMessage.value = null
            }
        }
    }
}
