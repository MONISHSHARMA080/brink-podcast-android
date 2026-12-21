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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class NowPlayingStageMode {
    Artwork,
    Chapters,
    UpNext,
}

enum class NowPlayingActionKind {
    FavoriteAdded,
    FavoriteRemoved,
    BookmarkSaved,
    BookmarkRemoved,
}

data class NowPlayingActionFeedback(
    val id: Long,
    val kind: NowPlayingActionKind,
    val label: String,
    val detail: String? = null,
)

data class NowPlayingUiState(
    val snapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val stageMode: NowPlayingStageMode = NowPlayingStageMode.Artwork,
    val upNext: List<QueueEntry> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val isFavorite: Boolean = false,
    val isBookmarked: Boolean = false,
    val actionFeedback: NowPlayingActionFeedback? = null,
    val skipBackwardSeconds: Int = 15,
    val skipForwardSeconds: Int = 30,
)

private data class EpisodeToggleState(
    val episode: Episode?,
    val bookmarks: List<Bookmark>,
    val optimisticFavorite: Pair<String, Boolean>?,
    val optimisticBookmark: Pair<String, Boolean>?,
    val feedback: NowPlayingActionFeedback?,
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
    private val optimisticFavorite = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val optimisticBookmark = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val actionFeedback = MutableStateFlow<NowPlayingActionFeedback?>(null)
    private var feedbackJob: Job? = null
    private var feedbackCounter: Long = 0L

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

    private val episodeToggleState = combine(
        currentEpisodeFromDb,
        currentBookmarks,
        optimisticFavorite,
        optimisticBookmark,
        actionFeedback,
    ) { dbEpisode, bookmarks, optFav, optBookmark, feedback ->
        EpisodeToggleState(
            episode = dbEpisode,
            bookmarks = bookmarks,
            optimisticFavorite = optFav,
            optimisticBookmark = optBookmark,
            feedback = feedback,
        )
    }

    val uiState: StateFlow<NowPlayingUiState> = combine(
        playbackController.snapshot,
        stageMode,
        queueRepository.observeQueue(),
        episodeToggleState,
        settingsRepository.observeSettings(),
    ) { snapshot, mode, queue, toggleState, settings ->
        val episodeId = snapshot.currentEpisode?.id
        val resolvedFavorite = toggleState.optimisticFavorite
            ?.takeIf { it.first == episodeId }
            ?.second
            ?: toggleState.episode?.isStarred
            ?: (snapshot.currentEpisode?.isStarred == true)
        val resolvedBookmarked = toggleState.optimisticBookmark
            ?.takeIf { it.first == episodeId }
            ?.second
            ?: toggleState.bookmarks.isNotEmpty()
        NowPlayingUiState(
            snapshot = snapshot,
            stageMode = mode,
            upNext = queue,
            bookmarks = toggleState.bookmarks,
            isFavorite = resolvedFavorite,
            isBookmarked = resolvedBookmarked,
            actionFeedback = toggleState.feedback,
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
        val episode = playbackController.snapshot.value.currentEpisode
            ?: uiState.value.snapshot.currentEpisode
            ?: return
        val nextFavorite = !uiState.value.isFavorite
        optimisticFavorite.value = episode.id to nextFavorite
        showActionFeedback(
            kind = if (nextFavorite) NowPlayingActionKind.FavoriteAdded else NowPlayingActionKind.FavoriteRemoved,
            label = if (nextFavorite) "Added to Favorites" else "Removed from Favorites",
            detail = episode.podcastTitle.takeIf { it.isNotBlank() },
        )
        viewModelScope.launch {
            val _ = runCatching {
                episodeRepository.ensureEpisodeStored(episode)
                episodeRepository.toggleStarred(episode.id)
                withTimeoutOrNull(800L) {
                    episodeRepository.observeEpisode(episode.id).first { it?.isStarred == nextFavorite }
                }
            }
            if (optimisticFavorite.value?.first == episode.id) {
                optimisticFavorite.value = null
            }
        }
    }

    fun toggleQuickBookmark() {
        val snapshot = playbackController.snapshot.value
        val episode = snapshot.currentEpisode
            ?: uiState.value.snapshot.currentEpisode
            ?: return
        val nextBookmarked = !uiState.value.isBookmarked
        val timestamp = formatDuration(snapshot.positionMs)
        optimisticBookmark.value = episode.id to nextBookmarked
        showActionFeedback(
            kind = if (nextBookmarked) NowPlayingActionKind.BookmarkSaved else NowPlayingActionKind.BookmarkRemoved,
            label = if (nextBookmarked) "Bookmarked" else "Bookmark removed",
            detail = if (nextBookmarked) "Saved at $timestamp" else null,
        )
        viewModelScope.launch {
            val _ = runCatching {
                episodeRepository.ensureEpisodeStored(episode)
                val added = episodeRepository.toggleBookmark(
                    episodeId = episode.id,
                    positionMs = snapshot.positionMs,
                )
                withTimeoutOrNull(800L) {
                    episodeRepository.observeBookmarks(episode.id).first { it.isNotEmpty() == added }
                }
            }
            if (optimisticBookmark.value?.first == episode.id) {
                optimisticBookmark.value = null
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
        showActionFeedback(
            kind = NowPlayingActionKind.BookmarkSaved,
            label = "Bookmarked",
            detail = "Saved at $timestamp",
        )
        viewModelScope.launch {
            val _ = runCatching {
                episodeRepository.ensureEpisodeStored(episode)
                episodeRepository.addBookmark(
                    episodeId = episode.id,
                    positionMs = positionMs,
                    title = title,
                )
            }
        }
    }

    fun dismissActionFeedback() {
        feedbackJob?.cancel()
        feedbackJob = null
        actionFeedback.value = null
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

    private fun showActionFeedback(
        kind: NowPlayingActionKind,
        label: String,
        detail: String?,
    ) {
        feedbackJob?.cancel()
        feedbackCounter += 1L
        val feedback = NowPlayingActionFeedback(
            id = feedbackCounter,
            kind = kind,
            label = label,
            detail = detail,
        )
        actionFeedback.value = feedback
        feedbackJob = viewModelScope.launch {
            delay(2_200L)
            if (actionFeedback.value?.id == feedback.id) {
                actionFeedback.value = null
            }
        }
    }
}
