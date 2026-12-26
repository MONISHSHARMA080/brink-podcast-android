package com.brink.podcast.ui.library

import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.model.Episode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class EpisodeDownloadController(
    private val episodeRepository: EpisodeRepository,
    private val statusBanner: StatusBannerController,
    private val scope: CoroutineScope,
) {
    private val _failureTicks = MutableStateFlow<Map<String, Int>>(emptyMap())
    val failureTicks: StateFlow<Map<String, Int>> = _failureTicks.asStateFlow()

    fun toggleDownload(
        episode: Episode,
        beforeDelete: suspend () -> Boolean = { true },
        beforeDownload: suspend () -> Boolean = { true },
        deletedMessage: String = "Removed download",
        onSuccess: () -> Unit = {
            if (episodeRepository.downloadingEpisodeIds.value.isEmpty()) {
                statusBanner.show("Downloaded episode")
            } else {
                statusBanner.show("Downloading episode…", autoDismiss = false)
            }
        },
        shouldShowFailureBanner: () -> Boolean = { true },
    ) {
        if (episode.isDownloaded) {
            scope.launch {
                if (!beforeDelete()) return@launch
                episodeRepository.deleteDownload(episode.id)
                statusBanner.show(deletedMessage)
            }
            return
        }
        if (episode.id in episodeRepository.downloadingEpisodeIds.value) return

        scope.launch {
            if (!beforeDownload()) return@launch
            if (episode.id in episodeRepository.downloadingEpisodeIds.value) return@launch
            statusBanner.show("Downloading episode…", autoDismiss = false)
            episodeRepository.downloadEpisode(episode.id)
                .onSuccess { onSuccess() }
                .onFailure { error ->
                    _failureTicks.update { current ->
                        current + (episode.id to ((current[episode.id] ?: 0) + 1))
                    }
                    if (shouldShowFailureBanner()) {
                        val reason = error.message?.takeIf { it.isNotBlank() }
                            ?: "Couldn't download episode"
                        statusBanner.show(reason, isError = true)
                    }
                }
        }
    }
}
