package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EpisodeDetailUiState(
    val episode: Episode? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val isDownloading: Boolean = false,
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class EpisodeDetailViewModel(
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val activeEpisodeId = MutableStateFlow<String?>(null)
    private val isDownloading = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<EpisodeDetailUiState> = activeEpisodeId
        .filterNotNull()
        .flatMapLatest { episodeId ->
            combine(
                episodeRepository.observeEpisode(episodeId),
                episodeRepository.observeBookmarks(episodeId),
                isDownloading,
                statusMessage,
            ) { episode, bookmarks, downloading, message ->
                EpisodeDetailUiState(
                    episode = episode,
                    bookmarks = bookmarks,
                    isDownloading = downloading,
                    statusMessage = message,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EpisodeDetailUiState(),
        )

    fun loadEpisode(episodeId: String) {
        if (activeEpisodeId.value != episodeId) {
            activeEpisodeId.value = episodeId
            isDownloading.value = false
            statusMessage.value = null
        }
    }

    fun playEpisode() {
        val episode = uiState.value.episode ?: return
        playbackController.playEpisode(episode)
    }

    fun playFromPosition(positionMs: Long) {
        val episode = uiState.value.episode ?: return
        playbackController.playEpisode(episode)
        playbackController.seekTo(positionMs)
    }

    fun enqueueNext() {
        val episodeId = activeEpisodeId.value ?: return
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
            statusMessage.value = "Queued next"
        }
    }

    fun toggleDownload() {
        val episode = uiState.value.episode ?: return
        if (episode.isDownloaded) {
            viewModelScope.launch {
                episodeRepository.deleteDownload(episode.id)
                statusMessage.value = "Download deleted"
            }
            return
        }
        if (isDownloading.value) return
        val episodeId = episode.id
        isDownloading.value = true
        statusMessage.value = "Downloading episode"
        viewModelScope.launch {
            try {
                episodeRepository.downloadEpisode(episodeId)
                    .onSuccess { statusMessage.value = "Downloaded episode" }
                    .onFailure { error ->
                        statusMessage.value = error.message ?: "Download failed"
                    }
            } finally {
                if (activeEpisodeId.value == episodeId) {
                    isDownloading.value = false
                }
            }
        }
    }

    fun toggleStarred() {
        val episodeId = activeEpisodeId.value ?: return
        viewModelScope.launch {
            episodeRepository.toggleStarred(episodeId)
        }
    }

    fun togglePlayed() {
        val episode = uiState.value.episode ?: return
        viewModelScope.launch {
            episodeRepository.markPlayed(episode.id, !episode.isPlayed)
        }
    }

    fun toggleBookmark() {
        val episode = uiState.value.episode ?: return
        val currentSnapshot = playbackController.snapshot.value
        val positionMs = if (currentSnapshot.currentEpisode?.id == episode.id) {
            currentSnapshot.positionMs
        } else {
            episode.positionMs
        }
        viewModelScope.launch {
            val added = episodeRepository.toggleBookmark(
                episodeId = episode.id,
                positionMs = positionMs,
            )
            statusMessage.value = if (added) "Bookmarked" else "Bookmark removed"
        }
    }

    fun addQuickBookmark() {
        val episode = uiState.value.episode ?: return
        val currentSnapshot = playbackController.snapshot.value
        val positionMs = if (currentSnapshot.currentEpisode?.id == episode.id) {
            currentSnapshot.positionMs
        } else {
            episode.positionMs
        }
        viewModelScope.launch {
            episodeRepository.addBookmark(
                episodeId = episode.id,
                positionMs = positionMs,
                title = episode.title.ifBlank { "Bookmark" },
                note = "",
            )
            statusMessage.value = "Bookmarked"
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            episodeRepository.deleteBookmark(bookmarkId)
        }
    }

    fun dismissStatus() {
        statusMessage.value = null
    }
}
