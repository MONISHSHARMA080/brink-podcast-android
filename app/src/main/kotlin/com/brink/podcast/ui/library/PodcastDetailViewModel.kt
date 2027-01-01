package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.NotificationPermissionRequester
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PodcastDetailUiState(
    val podcast: Podcast? = null,
    val episodes: List<Episode> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val downloadingEpisodeIds: Set<String> = emptySet(),
    val downloadFailureTicks: Map<String, Int> = emptyMap(),
    val isSubscribed: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingPreview: Boolean = false,
    val isUpdatingSubscription: Boolean = false,
    val previewError: String? = null,
    val feedUrl: String? = null,
    val statusMessage: String? = null,
    val statusIsError: Boolean = false,
)

private data class PreviewState(
    val preview: PodcastPreview? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val requestedFeedUrl: String? = null,
)

private data class PodcastHints(
    val feedUrl: String? = null,
    val titleHint: String? = null,
    val authorHint: String? = null,
    val artworkUrlHint: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class PodcastDetailViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PodcastPlaybackController,
    private val notificationPermissionRequester: NotificationPermissionRequester,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val activePodcastId = MutableStateFlow<String?>(null)
    private val hints = MutableStateFlow(PodcastHints())
    private val previewState = MutableStateFlow(PreviewState())
    private val isRefreshing = MutableStateFlow(false)
    private val isUpdatingSubscription = MutableStateFlow(false)
    private val statusBanner = StatusBannerController(viewModelScope)
    private val downloadCoordinator = EpisodeDownloadCoordinator(
        scope = viewModelScope,
        episodeRepository = episodeRepository,
        statusBanner = statusBanner,
    )

    private var refreshJob: Job? = null
    private var previewJob: Job? = null
    private var previewTriggerJob: Job? = null

    val uiState: StateFlow<PodcastDetailUiState> = activePodcastId
        .filterNotNull()
        .flatMapLatest { podcastId ->
            val localEpisodesFlow = episodeRepository.observeEpisodesForPodcast(podcastId)
            val podcastEpisodeIdsFlow = combine(
                localEpisodesFlow,
                previewState,
            ) { localEpisodes, preview ->
                buildSet {
                    localEpisodes.forEach { add(it.id) }
                    preview.preview?.episodes?.forEach { add(it.id) }
                }
            }.distinctUntilChanged()
            val scopedBookmarksFlow = combine(
                podcastEpisodeIdsFlow,
                episodeRepository.observeAllBookmarks(),
            ) { episodeIds, bookmarks ->
                if (episodeIds.isEmpty()) {
                    emptySet()
                } else {
                    bookmarks.mapNotNullTo(HashSet()) { bookmark ->
                        bookmark.episodeId.takeIf { it in episodeIds }
                    }
                }
            }.distinctUntilChanged()
            val baseStateFlow = combine(
                podcastRepository.observePodcast(podcastId),
                localEpisodesFlow,
                scopedBookmarksFlow,
                downloadCoordinator.downloadingEpisodeIds,
                downloadCoordinator.failureTicks,
            ) { localPodcast, localEpisodes, bookmarkedIds, downloadingIds, failureTicks ->
                PodcastDetailUiState(
                    podcast = localPodcast,
                    episodes = localEpisodes,
                    bookmarkedEpisodeIds = bookmarkedIds,
                    downloadingEpisodeIds = downloadingIds,
                    downloadFailureTicks = failureTicks,
                    isSubscribed = localPodcast?.isSubscribed == true,
                )
            }
            combine(
                baseStateFlow,
                hints,
                previewState,
                isRefreshing,
                isUpdatingSubscription,
            ) { base, currentHints, preview, refreshing, updatingSub ->
                mergePreviewAndMeta(
                    base = base,
                    podcastId = podcastId,
                    currentHints = currentHints,
                    preview = preview,
                    refreshing = refreshing,
                    updatingSub = updatingSub,
                )
            }.combine(
                combine(statusBanner.state, playlistRepository.observePlaylists()) { status, playlists ->
                    status to playlists
                },
            ) { state, (status, playlists) ->
                state.copy(
                    playlists = playlists,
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
            initialValue = PodcastDetailUiState(),
        )

    private fun mergePreviewAndMeta(
        base: PodcastDetailUiState,
        podcastId: String,
        currentHints: PodcastHints,
        preview: PreviewState,
        refreshing: Boolean,
        updatingSub: Boolean,
    ): PodcastDetailUiState {
        val localPodcast = base.podcast
        val effectiveFeedUrl = localPodcast?.feedUrl?.takeIf { it.isNotBlank() }?.let(::normalizeFeedUrl)
            ?: currentHints.feedUrl
        val hintArtwork = currentHints.artworkUrlHint?.trim().orEmpty()
        if (localPodcast?.isSubscribed == true) {
            val effectivePodcast = if (localPodcast.artworkUrl.isBlank() && hintArtwork.isNotBlank()) {
                localPodcast.copy(artworkUrl = hintArtwork)
            } else {
                localPodcast
            }
            return base.copy(
                podcast = effectivePodcast,
                isSubscribed = true,
                isRefreshing = refreshing,
                isLoadingPreview = false,
                isUpdatingSubscription = updatingSub,
                previewError = null,
                feedUrl = effectiveFeedUrl,
            )
        }

        val previewPodcast = preview.preview?.podcast?.let { fetched ->
            if (fetched.artworkUrl.isBlank() && hintArtwork.isNotBlank()) {
                fetched.copy(artworkUrl = hintArtwork)
            } else {
                fetched
            }
        }
        return base.copy(
            podcast = previewPodcast ?: currentHints.toPlaceholderPodcast(podcastId) ?: localPodcast,
            episodes = preview.preview?.episodes.orEmpty(),
            isSubscribed = false,
            isRefreshing = refreshing,
            isLoadingPreview = preview.isLoading,
            isUpdatingSubscription = updatingSub,
            previewError = preview.error,
            feedUrl = effectiveFeedUrl,
        )
    }

    private fun PodcastHints.toPlaceholderPodcast(podcastId: String): Podcast? {
        val safeTitle = titleHint?.takeIf { it.isNotBlank() } ?: return null
        return Podcast(
            id = podcastId,
            feedUrl = feedUrl.orEmpty(),
            title = safeTitle,
            author = authorHint.orEmpty(),
            artworkUrl = artworkUrlHint.orEmpty(),
            isSubscribed = false,
        )
    }

    fun loadPodcast(
        podcastId: String,
        feedUrl: String? = null,
        titleHint: String? = null,
        authorHint: String? = null,
        artworkUrlHint: String? = null,
    ) {
        val normalizedFeedUrl = feedUrl?.let(::normalizeFeedUrl)?.takeIf { it.isNotBlank() }
        val isNewPodcast = activePodcastId.value != podcastId
        if (isNewPodcast) {
            refreshJob?.cancel()
            refreshJob = null
            previewJob?.cancel()
            previewJob = null
            previewTriggerJob?.cancel()
            previewTriggerJob = null
            isRefreshing.value = false
            isUpdatingSubscription.value = false
            statusBanner.dismiss()
            previewState.value = PreviewState()
            hints.value = PodcastHints(
                feedUrl = normalizedFeedUrl,
                titleHint = titleHint,
                authorHint = authorHint,
                artworkUrlHint = artworkUrlHint,
            )
        } else {
            hints.value = PodcastHints(
                feedUrl = normalizedFeedUrl ?: hints.value.feedUrl,
                titleHint = titleHint ?: hints.value.titleHint,
                authorHint = authorHint ?: hints.value.authorHint,
                artworkUrlHint = artworkUrlHint ?: hints.value.artworkUrlHint,
            )
        }
        activePodcastId.value = podcastId
        triggerPreviewIfUnsubscribed(podcastId, hints.value.feedUrl)
    }

    private fun triggerPreviewIfUnsubscribed(podcastId: String, feedUrl: String?) {
        previewTriggerJob?.cancel()
        previewTriggerJob = viewModelScope.launch {
            val localPodcast = podcastRepository.observePodcast(podcastId).firstOrNull()
            if (activePodcastId.value != podcastId || localPodcast?.isSubscribed == true) return@launch
            val effectiveUrl = feedUrl?.takeIf { it.isNotBlank() }
                ?: localPodcast?.feedUrl?.takeIf { it.isNotBlank() }
            if (effectiveUrl.isNullOrBlank()) {
                if (localPodcast == null) {
                    previewState.value = PreviewState(
                        error = "Missing RSS feed URL",
                        isLoading = false,
                        requestedFeedUrl = null,
                    )
                }
                return@launch
            }
            ensurePreviewLoaded(effectiveUrl)
        }
    }

    private fun ensurePreviewLoaded(feedUrl: String, force: Boolean = false) {
        val normalized = normalizeFeedUrl(feedUrl)
        if (!force && previewState.value.requestedFeedUrl == normalized) return
        previewJob?.cancel()
        val existingPreview = previewState.value.preview
        previewState.value = PreviewState(
            preview = existingPreview,
            isLoading = true,
            error = null,
            requestedFeedUrl = normalized,
        )
        previewJob = viewModelScope.launch {
            podcastRepository.fetchPodcastPreview(normalized)
                .onSuccess { fetched ->
                    if (previewState.value.requestedFeedUrl == normalized) {
                        previewState.value = PreviewState(
                            preview = fetched,
                            isLoading = false,
                            error = null,
                            requestedFeedUrl = normalized,
                        )
                        if (force && existingPreview != null) {
                            statusBanner.show("Episodes refreshed")
                        }
                    }
                }
                .onFailure { error ->
                    handlePreviewFailure(
                        normalized = normalized,
                        existingPreview = existingPreview,
                        error = error,
                    )
                }
        }
    }

    private fun handlePreviewFailure(
        normalized: String,
        existingPreview: PodcastPreview?,
        error: Throwable,
    ) {
        if (error is CancellationException) throw error
        if (previewState.value.requestedFeedUrl != normalized) return
        val message = error.message ?: "Could not load episodes for this feed"
        previewState.value = PreviewState(
            preview = existingPreview,
            isLoading = false,
            error = if (existingPreview == null) message else null,
            requestedFeedUrl = normalized,
        )
        if (existingPreview != null) {
            statusBanner.show(message, isError = true)
        }
    }

    fun retryPreview() {
        val targetFeedUrl = uiState.value.feedUrl ?: hints.value.feedUrl
        if (targetFeedUrl.isNullOrBlank()) {
            val message = "Missing RSS feed URL"
            if (uiState.value.episodes.isEmpty()) {
                previewState.value = PreviewState(
                    preview = null,
                    isLoading = false,
                    error = message,
                    requestedFeedUrl = null,
                )
            } else {
                statusBanner.show(message, isError = true)
            }
            return
        }
        ensurePreviewLoaded(targetFeedUrl, force = true)
    }

    private suspend fun ensureSubscribedForEpisodeAction(): Boolean {
        val current = uiState.value
        if (current.isSubscribed) return true
        val podcastId = activePodcastId.value
        if (podcastId != null && podcastRepository.observePodcast(podcastId).firstOrNull()?.isSubscribed == true) {
            return true
        }
        val targetFeedUrl = current.feedUrl ?: hints.value.feedUrl ?: current.podcast?.feedUrl
        if (targetFeedUrl.isNullOrBlank()) {
            statusBanner.show("Missing RSS feed URL", isError = true)
            return false
        }
        previewJob?.cancel()
        previewJob = null
        val result = podcastRepository.subscribeByFeedUrl(normalizeFeedUrl(targetFeedUrl))
        return result.fold(
            onSuccess = { true },
            onFailure = { error ->
                statusBanner.show(error.message ?: "Could not follow show", isError = true)
                false
            },
        )
    }

    fun toggleSubscription() {
        val current = uiState.value
        val podcastId = activePodcastId.value ?: return
        if (isUpdatingSubscription.value) return

        viewModelScope.launch {
            isUpdatingSubscription.value = true
            try {
                if (current.isSubscribed) {
                    performUnsubscribe(podcastId, current.podcast, current.episodes)
                } else {
                    previewJob?.cancel()
                    previewJob = null
                    val targetFeedUrl = current.feedUrl ?: hints.value.feedUrl ?: current.podcast?.feedUrl
                    if (targetFeedUrl.isNullOrBlank()) {
                        statusBanner.show("Missing RSS feed URL", isError = true)
                        return@launch
                    }
                    podcastRepository.subscribeByFeedUrl(normalizeFeedUrl(targetFeedUrl))
                        .onSuccess { subscribed ->
                            statusBanner.show("Following ${subscribed.title}")
                            notificationPermissionRequester.requestIfNeeded()
                        }
                        .onFailure { error ->
                            statusBanner.show(error.message ?: "Could not follow show", isError = true)
                        }
                }
            } finally {
                isUpdatingSubscription.value = false
            }
        }
    }

    private suspend fun performUnsubscribe(
        podcastId: String,
        savedPodcast: Podcast?,
        savedEpisodes: List<Episode>,
    ) {
        if (savedPodcast != null) {
            previewState.value = PreviewState(
                preview = PodcastPreview(
                    podcast = savedPodcast.copy(isSubscribed = false),
                    episodes = savedEpisodes,
                ),
                isLoading = false,
                error = null,
                requestedFeedUrl = normalizeFeedUrl(savedPodcast.feedUrl),
            )
        }
        podcastRepository.unsubscribe(podcastId)
        statusBanner.show("Unfollowed ${savedPodcast?.title ?: "show"}")
    }

    fun refresh(force: Boolean = false) {
        val current = uiState.value
        if (!current.isSubscribed) {
            retryPreview()
            return
        }
        val podcastId = activePodcastId.value ?: return
        if (isRefreshing.value && !force) return
        if (force) {
            refreshJob?.cancel()
        }
        refreshJob = viewModelScope.launch {
            val activeJob = currentCoroutineContext()[Job]
            isRefreshing.value = true
            try {
                podcastRepository.refreshPodcast(podcastId)
                    .onSuccess { statusBanner.show("Episodes refreshed") }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        statusBanner.show(error.message ?: "Feed refresh failed", isError = true)
                    }
            } finally {
                if (refreshJob === activeJob) {
                    isRefreshing.value = false
                }
            }
        }
    }

    fun toggleStarred() {
        val podcastId = activePodcastId.value ?: return
        if (!uiState.value.isSubscribed) return
        viewModelScope.launch {
            podcastRepository.toggleStarred(podcastId)
        }
    }

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            val added = episodeRepository.toggleBookmark(episode.id, episode.positionMs)
            statusBanner.show(if (added) "Bookmarked" else "Bookmark removed")
        }
    }

    fun toggleEpisodeStarred(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.toggleStarred(episode.id)
        }
    }

    fun toggleEpisodePlayed(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            episodeRepository.markPlayed(episode.id, !episode.isPlayed)
        }
    }

    fun addEpisodeToPlaylist(episode: Episode, playlistId: String) {
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            playlistRepository.addEpisodeToPlaylist(playlistId, episode.id)
            statusBanner.show("Added to playlist")
        }
    }

    fun createPlaylistAndAddEpisode(episode: Episode, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            episodeRepository.ensureEpisodeStored(episode)
            val playlist = playlistRepository.createPlaylist(trimmed)
            playlistRepository.addEpisodeToPlaylist(playlist.id, episode.id)
            statusBanner.show("Added to ${playlist.name}")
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
        val current = uiState.value
        viewModelScope.launch {
            performUnsubscribe(podcastId, current.podcast, current.episodes)
        }
    }

    fun openEpisode(episodeId: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            if (ensureSubscribedForEpisodeAction()) {
                onReady(episodeId)
            }
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun enqueueNext(episodeId: String) {
        viewModelScope.launch {
            if (!ensureSubscribedForEpisodeAction()) return@launch
            queueRepository.enqueueNext(episodeId)
            statusBanner.show("Added to Up Next")
        }
    }

    fun enqueueLast(episodeId: String) {
        viewModelScope.launch {
            if (!ensureSubscribedForEpisodeAction()) return@launch
            queueRepository.enqueueLast(episodeId)
            statusBanner.show("Added to Play Later")
        }
    }

    fun toggleDownload(episode: Episode) {
        if (downloadCoordinator.isDownloading(episode.id)) {
            downloadCoordinator.toggleDownload(episode)
            return
        }
        viewModelScope.launch {
            if (!ensureSubscribedForEpisodeAction()) return@launch
            downloadCoordinator.toggleDownload(
                episode = episode,
                downloadedMessage = "Downloaded episode",
                deletedMessage = "Removed download",
                isActiveScreen = { activePodcastId.value == episode.podcastId },
                showDownloadedWhenOtherActive = false,
            )
        }
    }
}
