package com.brink.podcast.ui.library

import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.model.Episode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class EpisodeDownloadCoordinator(
    private val scope: CoroutineScope,
    private val episodeRepository: EpisodeRepository,
    private val statusBanner: StatusBannerController,
) {
    private val _failureTicks = MutableStateFlow<Map<String, Int>>(emptyMap())
    val failureTicks: StateFlow<Map<String, Int>> = _failureTicks.asStateFlow()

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
        if (episode.id in episodeRepository.downloadingEpisodeIds.value) {
            episodeRepository.cancelDownload(episode.id)
            statusBanner.show("Download cancelled")
            return
        }

        scope.launch {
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
                    _failureTicks.update { current ->
                        current + (episode.id to ((current[episode.id] ?: 0) + 1))
                    }
                    if (shouldShowBanner()) {
                        val reason = error.message?.takeIf { it.isNotBlank() } ?: "Couldn't download episode"
                        statusBanner.show(reason, isError = true)
                    }
                }
        }
    }
}
