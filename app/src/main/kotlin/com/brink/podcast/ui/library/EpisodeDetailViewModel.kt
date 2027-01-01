package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EpisodeDetailUiState(
    val episode: Episode? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val isDownloading: Boolean = false,
    val downloadFailureTick: Int = 0,
    val activePlaybackPositionMs: Long? = null,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class EpisodeDetailViewModel(
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PodcastPlaybackController,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val activeEpisodeId = MutableStateFlow<String?>(null)
    private val statusBanner = StatusBannerController(viewModelScope)
    private val downloadCoordinator = EpisodeDownloadCoordinator(
        scope = viewModelScope,
        episodeRepository = episodeRepository,
        statusBanner = statusBanner,
    )

    val uiState: StateFlow<EpisodeDetailUiState> = activeEpisodeId
        .filterNotNull()
        .flatMapLatest { episodeId ->
            val resolvedEpisodeFlow = combine(
                episodeRepository.observeEpisode(episodeId),
                playbackController.snapshot
                    .map { it.currentEpisode?.takeIf { episode -> episode.id == episodeId } }
                    .distinctUntilChanged(),
            ) { dbEpisode, fallbackEpisode -> dbEpisode ?: fallbackEpisode }
            val activePositionFlow = playbackController.snapshot
                .map { snap -> snap.positionMs.takeIf { snap.currentEpisode?.id == episodeId } }
                .distinctUntilChanged()
            combine(
                combine(resolvedEpisodeFlow, activePositionFlow) { ep, pos -> ep to pos },
                combine(
                    episodeRepository.observeBookmarks(episodeId),
                    playlistRepository.observePlaylists(),
                ) { bookmarks, playlists -> bookmarks to playlists },
                downloadCoordinator.downloadingEpisodeIds
                    .map { episodeId in it }
                    .distinctUntilChanged(),
                downloadCoordinator.failureTicks
                    .map { it[episodeId] ?: 0 }
                    .distinctUntilChanged(),
                statusBanner.state,
            ) { episodeAndPos, bookmarksAndPlaylists, isDownloading, failureTick, status ->
                EpisodeDetailUiState(
                    episode = episodeAndPos.first,
                    bookmarks = bookmarksAndPlaylists.first,
                    playlists = bookmarksAndPlaylists.second,
                    isDownloading = isDownloading,
                    downloadFailureTick = failureTick,
                    activePlaybackPositionMs = episodeAndPos.second,
                    statusMessage = status?.text,
                    statusIsError = status?.isError ?: false,
                )
            }
        }
        .distinctUntilChanged()
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EpisodeDetailUiState(),
        )

    fun loadEpisode(episodeId: String) {
        if (activeEpisodeId.value != episodeId) {
            activeEpisodeId.value = episodeId
            statusBanner.dismiss()
        }
    }

    fun playEpisode() {
        val episode = uiState.value.episode ?: return
        playbackController.playEpisode(episode)
    }

    fun playFromPosition(positionMs: Long) {
        val episode = uiState.value.episode ?: return
        playbackController.playEpisode(episode, startPositionMs = positionMs)
    }

    fun enqueueNext() {
        val episodeId = activeEpisodeId.value ?: return
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
            statusBanner.show("Queued next")
        }
    }

    fun enqueueLast() {
        val episodeId = activeEpisodeId.value ?: return
        viewModelScope.launch {
            queueRepository.enqueueLast(episodeId)
            statusBanner.show("Added to Play Later")
        }
    }

    fun toggleDownload() {
        val episode = uiState.value.episode ?: return
        downloadCoordinator.toggleDownload(
            episode = episode,
            isActiveScreen = { activeEpisodeId.value == episode.id },
        )
    }

    fun toggleStarred() {
        val episode = uiState.value.episode ?: return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.toggleStarred(episode.id)
        }
    }

    fun togglePlayed() {
        val episode = uiState.value.episode ?: return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.markPlayed(episode.id, !episode.isPlayed)
        }
    }

    fun toggleBookmark() {
        val episode = uiState.value.episode ?: return
        val positionMs = currentPositionMs(episode)
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            val added = episodeRepository.toggleBookmark(
                episodeId = episode.id,
                positionMs = positionMs,
            )
            statusBanner.show(if (added) "Bookmarked" else "Bookmark removed")
        }
    }

    fun addQuickBookmark() {
        val episode = uiState.value.episode ?: return
        val positionMs = currentPositionMs(episode)
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.addBookmark(
                episodeId = episode.id,
                positionMs = positionMs,
                title = episode.title.ifBlank { "Bookmark" },
                note = "",
            )
            statusBanner.show("Bookmarked")
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            episodeRepository.deleteBookmark(bookmarkId)
        }
    }

    fun addEpisodeToPlaylist(playlistId: String) = storeAndAddToPlaylist { playlistId }

    fun createPlaylistAndAddEpisode(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        storeAndAddToPlaylist { playlistRepository.createPlaylist(trimmed).id }
    }

    private fun storeAndAddToPlaylist(resolvePlaylistId: suspend () -> String) {
        val episode = uiState.value.episode ?: return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            playlistRepository.addEpisodeToPlaylist(resolvePlaylistId(), episode.id)
            statusBanner.show("Added to playlist")
        }
    }

    private fun currentPositionMs(episode: Episode): Long {
        val snapshot = playbackController.snapshot.value
        return if (snapshot.currentEpisode?.id == episode.id) snapshot.positionMs else episode.positionMs
    }

    fun dismissStatus() = statusBanner.dismiss()
}
