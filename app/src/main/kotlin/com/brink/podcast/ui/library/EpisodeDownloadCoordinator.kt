package com.brink.podcast.ui.library

import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.model.Episode
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class EpisodeDownloadCoordinator(
    private val scope: CoroutineScope,
    private val episodeRepository: EpisodeRepository,
    private val statusBanner: StatusBannerController,
) {
    private val _failureTicks = MutableStateFlow<Map<String, Int>>(emptyMap())
    val failureTicks: StateFlow<Map<String, Int>> = _failureTicks.asStateFlow()

    private val _pendingIds = MutableStateFlow<Set<String>>(emptySet())
    private val activeJobs = ConcurrentHashMap<String, Job>()

    val downloadingEpisodeIds: Flow<Set<String>> = combine(
        episodeRepository.downloadingEpisodeIds,
        _pendingIds,
    ) { repoIds, pending -> repoIds + pending }.distinctUntilChanged()

    fun isDownloading(episodeId: String): Boolean =
        episodeId in _pendingIds.value || episodeId in episodeRepository.downloadingEpisodeIds.value

    fun toggleDownload(
        episode: Episode,
        downloadedMessage: String = "Episode downloaded",
        deletedMessage: String = "Download deleted",
        shouldShowBanner: () -> Boolean = { true },
    ) {
        if (episode.isDownloaded) {
            scope.launch {
                episodeRepository.deleteDownload(episode.id)
                statusBanner.show(deletedMessage)
            }
            return
        }
        if (isDownloading(episode.id)) {
            cancelDownload(episode.id)
            return
        }

        _pendingIds.update { it + episode.id }
        val job = scope.launch {
            try {
                episodeRepository.ensureEpisodeStored(episode)
                if (episode.id in episodeRepository.downloadingEpisodeIds.value) return@launch
                statusBanner.show("Downloading episode…", autoDismiss = false)
                episodeRepository.downloadEpisode(episode.id)
                    .onSuccess {
                        if (shouldShowBanner()) {
                            statusBanner.show(downloadedMessage)
                        } else if (episodeRepository.downloadingEpisodeIds.value.isNotEmpty()) {
                            statusBanner.show("Downloading episode…", autoDismiss = false)
                        }
                    }
                    .onFailure { error ->
                        if (error is CancellationException || !currentCoroutineContext().isActive) {
                            return@onFailure
                        }
                        _failureTicks.update { current ->
                            current + (episode.id to ((current[episode.id] ?: 0) + 1))
                        }
                        if (shouldShowBanner()) {
                            val reason = error.message?.takeIf { it.isNotBlank() } ?: "Couldn't download episode"
                            statusBanner.show(reason, isError = true)
                        }
                    }
            } finally {
                _pendingIds.update { it - episode.id }
                activeJobs.remove(episode.id)
            }
        }
        activeJobs[episode.id] = job
    }

    private fun cancelDownload(episodeId: String) {
        _pendingIds.update { it - episodeId }
        activeJobs.remove(episodeId)?.cancel()
        episodeRepository.cancelDownload(episodeId)
        statusBanner.show("Download cancelled")
    }
}
