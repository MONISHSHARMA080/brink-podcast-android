package com.brink.podcast.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.normalizeFeedUrl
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
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PodcastDetailUiState(
    val podcast: Podcast? = null,
    val episodes: List<Episode> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val isSubscribed: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingPreview: Boolean = false,
    val isUpdatingSubscription: Boolean = false,
    val previewError: String? = null,
    val feedUrl: String? = null,
    val statusMessage: String? = null,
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
    private val playbackController: PodcastPlaybackController,
) : ViewModel() {

    private val activePodcastId = MutableStateFlow<String?>(null)
    private val hints = MutableStateFlow(PodcastHints())
    private val previewState = MutableStateFlow(PreviewState())
    private val isRefreshing = MutableStateFlow(false)
    private val isUpdatingSubscription = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private var refreshJob: Job? = null
    private var previewJob: Job? = null
    private var previewTriggerJob: Job? = null

    val uiState: StateFlow<PodcastDetailUiState> = activePodcastId
        .filterNotNull()
        .flatMapLatest { podcastId ->
            val localFlow = combine(
                podcastRepository.observePodcast(podcastId),
                episodeRepository.observeEpisodesForPodcast(podcastId),
                episodeRepository.observeAllBookmarks(),
            ) { localPodcast, localEpisodes, bookmarks ->
                Triple(
                    localPodcast,
                    localEpisodes,
                    bookmarks.asSequence().map { it.episodeId }.toSet(),
                )
            }
            val metaFlow = combine(
                hints,
                previewState,
                isRefreshing,
                isUpdatingSubscription,
                statusMessage,
            ) { currentHints, preview, refreshing, updatingSub, message ->
                MetaState(currentHints, preview, refreshing, updatingSub, message)
            }
            combine(localFlow, metaFlow) { (localPodcast, localEpisodes, bookmarkedIds), meta ->
                buildUiState(
                    podcastId = podcastId,
                    localPodcast = localPodcast,
                    localEpisodes = localEpisodes,
                    bookmarkedEpisodeIds = bookmarkedIds,
                    meta = meta,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PodcastDetailUiState(),
        )

    private data class MetaState(
        val hints: PodcastHints,
        val preview: PreviewState,
        val isRefreshing: Boolean,
        val isUpdatingSubscription: Boolean,
        val statusMessage: String?,
    )

    private fun buildUiState(
        podcastId: String,
        localPodcast: Podcast?,
        localEpisodes: List<Episode>,
        bookmarkedEpisodeIds: Set<String>,
        meta: MetaState,
    ): PodcastDetailUiState {
        val effectiveFeedUrl = localPodcast?.feedUrl?.let(::normalizeFeedUrl) ?: meta.hints.feedUrl
        if (localPodcast != null) {
            val hintArtwork = meta.hints.artworkUrlHint?.trim().orEmpty()
            val effectivePodcast = if (localPodcast.artworkUrl.isBlank() && hintArtwork.isNotBlank()) {
                localPodcast.copy(artworkUrl = hintArtwork)
            } else {
                localPodcast
            }
            return PodcastDetailUiState(
                podcast = effectivePodcast,
                episodes = localEpisodes,
                bookmarkedEpisodeIds = bookmarkedEpisodeIds,
                isSubscribed = true,
                isRefreshing = meta.isRefreshing,
                isLoadingPreview = false,
                isUpdatingSubscription = meta.isUpdatingSubscription,
                previewError = null,
                feedUrl = effectiveFeedUrl,
                statusMessage = meta.statusMessage,
            )
        }

        val preview = meta.preview
        val hintArtwork = meta.hints.artworkUrlHint?.trim().orEmpty()
        val previewPodcast = preview.preview?.podcast?.let { fetched ->
            if (fetched.artworkUrl.isBlank() && hintArtwork.isNotBlank()) {
                fetched.copy(artworkUrl = hintArtwork)
            } else {
                fetched
            }
        }
        val fallbackPodcast = previewPodcast ?: meta.hints.toPlaceholderPodcast(podcastId)
        val fallbackEpisodes = preview.preview?.episodes.orEmpty()

        return PodcastDetailUiState(
            podcast = fallbackPodcast,
            episodes = fallbackEpisodes,
            bookmarkedEpisodeIds = bookmarkedEpisodeIds,
            isSubscribed = false,
            isRefreshing = meta.isRefreshing,
            isLoadingPreview = preview.isLoading,
            isUpdatingSubscription = meta.isUpdatingSubscription,
            previewError = preview.error,
            feedUrl = effectiveFeedUrl,
            statusMessage = meta.statusMessage,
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
            statusMessage.value = null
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
        if (feedUrl.isNullOrBlank()) return
        previewTriggerJob?.cancel()
        previewTriggerJob = viewModelScope.launch {
            val localPodcast = podcastRepository.observePodcast(podcastId).firstOrNull()
            if (localPodcast == null && activePodcastId.value == podcastId) {
                ensurePreviewLoaded(feedUrl)
            }
        }
    }

    private fun ensurePreviewLoaded(feedUrl: String, force: Boolean = false) {
        val normalized = normalizeFeedUrl(feedUrl)
        if (!force && previewState.value.requestedFeedUrl == normalized) return
        previewJob?.cancel()
        previewState.value = PreviewState(
            preview = if (force) null else previewState.value.preview,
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
                    }
                }
                .onFailure { error ->
                    if (previewState.value.requestedFeedUrl == normalized) {
                        previewState.value = PreviewState(
                            preview = null,
                            isLoading = false,
                            error = error.message ?: "Could not load episodes for this feed",
                            requestedFeedUrl = normalized,
                        )
                    }
                }
        }
    }

    fun retryPreview() {
        val targetFeedUrl = uiState.value.feedUrl ?: hints.value.feedUrl ?: return
        ensurePreviewLoaded(targetFeedUrl, force = true)
    }

    private suspend fun ensureSubscribedForEpisodeAction(): Boolean {
        val current = uiState.value
        if (current.isSubscribed) return true
        val podcastId = activePodcastId.value
        if (podcastId != null && podcastRepository.observePodcast(podcastId).firstOrNull() != null) {
            return true
        }
        val targetFeedUrl = current.feedUrl ?: hints.value.feedUrl ?: current.podcast?.feedUrl
        if (targetFeedUrl.isNullOrBlank()) {
            statusMessage.value = "Missing RSS feed URL"
            return false
        }
        previewJob?.cancel()
        previewJob = null
        val result = podcastRepository.subscribeByFeedUrl(normalizeFeedUrl(targetFeedUrl))
        return result.fold(
            onSuccess = { true },
            onFailure = { error ->
                statusMessage.value = error.message ?: "Could not follow show"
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
                        statusMessage.value = "Missing RSS feed URL"
                        return@launch
                    }
                    podcastRepository.subscribeByFeedUrl(normalizeFeedUrl(targetFeedUrl))
                        .onSuccess { subscribed ->
                            statusMessage.value = "Following ${subscribed.title}"
                        }
                        .onFailure { error ->
                            statusMessage.value = error.message ?: "Could not follow show"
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
        statusMessage.value = "Unfollowed ${savedPodcast?.title ?: "show"}"
    }

    fun refresh() {
        val current = uiState.value
        if (!current.isSubscribed) {
            retryPreview()
            return
        }
        val podcastId = activePodcastId.value ?: return
        if (isRefreshing.value) return
        refreshJob = viewModelScope.launch {
            isRefreshing.value = true
            try {
                podcastRepository.refreshPodcast(podcastId)
                    .onSuccess { statusMessage.value = "Episodes refreshed" }
                    .onFailure { statusMessage.value = it.message ?: "Feed refresh failed" }
            } finally {
                isRefreshing.value = false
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
            statusMessage.value = if (added) "Bookmarked" else "Bookmark removed"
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
            statusMessage.value = "Added to Up Next"
        }
    }

    fun toggleDownload(episode: Episode) {
        viewModelScope.launch {
            if (!ensureSubscribedForEpisodeAction()) return@launch
            if (episode.isDownloaded) {
                episodeRepository.deleteDownload(episode.id)
                statusMessage.value = "Removed download"
            } else {
                episodeRepository.downloadEpisode(episode.id)
                    .onSuccess { statusMessage.value = "Downloaded episode" }
                    .onFailure { error ->
                        statusMessage.value = error.message ?: "Download failed"
                    }
            }
        }
    }

    fun toggleEpisodeStarred(episodeId: String) {
        viewModelScope.launch {
            if (!ensureSubscribedForEpisodeAction()) return@launch
            episodeRepository.toggleStarred(episodeId)
        }
    }

    fun dismissStatus() {
        statusMessage.value = null
    }
}
