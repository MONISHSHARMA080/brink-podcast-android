package com.brink.podcast.ui.library

import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeDownloadCoordinatorTest {

    @Test
    fun failureBannerIsShownEvenWhileAnotherEpisodeIsStillDownloading() = runTest {
        val repo = FakeDownloadEpisodeRepository()
        val banner = StatusBannerController(backgroundScope)
        val coordinator = EpisodeDownloadCoordinator(
            scope = backgroundScope,
            episodeRepository = repo,
            statusBanner = banner,
        )
        val ep1 = sampleEpisode("ep-1")
        val ep2 = sampleEpisode("ep-2")
        val ep1Gate = CompletableDeferred<Result<String>>()
        val ep2Gate = CompletableDeferred<Result<String>>()
        repo.gates["ep-1"] = ep1Gate
        repo.gates["ep-2"] = ep2Gate

        coordinator.toggleDownload(ep1, showDownloadedWhenOtherActive = false)
        coordinator.toggleDownload(ep2, showDownloadedWhenOtherActive = false)
        runCurrent()

        ep1Gate.complete(Result.failure(IllegalStateException("Network timeout")))
        runCurrent()

        assertEquals("Network timeout", banner.state.value?.text)
        assertTrue(banner.state.value?.isError == true)
        assertEquals(1, coordinator.failureTicks.value["ep-1"])

        ep2Gate.complete(Result.success("/tmp/ep-2.mp3"))
        runCurrent()
    }

    @Test
    fun navigatingAwayPreventsStaleBannerFromOverwritingCurrentScreen() = runTest {
        val repo = FakeDownloadEpisodeRepository()
        val banner = StatusBannerController(backgroundScope)
        val coordinator = EpisodeDownloadCoordinator(
            scope = backgroundScope,
            episodeRepository = repo,
            statusBanner = banner,
        )
        val ep1 = sampleEpisode("ep-1")
        val gate = CompletableDeferred<Result<String>>()
        repo.gates["ep-1"] = gate
        var activeEpisodeId = "ep-1"

        coordinator.toggleDownload(
            episode = ep1,
            isActiveScreen = { activeEpisodeId == ep1.id },
        )
        runCurrent()

        activeEpisodeId = "ep-other"
        banner.dismiss()
        gate.complete(Result.success("/tmp/ep-1.mp3"))
        runCurrent()

        assertNull(banner.state.value)
        assertFalse(repo.downloadingEpisodeIds.value.contains("ep-1"))
    }

    private fun sampleEpisode(id: String): Episode = Episode(
        id = id,
        podcastId = "pod-1",
        podcastTitle = "Show",
        title = "Episode $id",
        audioUrl = "https://example.com/$id.mp3",
    )

    private class FakeDownloadEpisodeRepository : EpisodeRepository {
        private val _downloading = MutableStateFlow<Set<String>>(emptySet())
        override val downloadingEpisodeIds: StateFlow<Set<String>> = _downloading.asStateFlow()
        val gates = HashMap<String, CompletableDeferred<Result<String>>>()

        override fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>> = flowOf(emptyList())
        override fun observeAllEpisodes(): Flow<List<Episode>> = flowOf(emptyList())
        override fun observeEpisode(episodeId: String): Flow<Episode?> = flowOf(null)
        override fun observeBookmarks(episodeId: String): Flow<List<Bookmark>> = flowOf(emptyList())
        override fun observeAllBookmarks(): Flow<List<Bookmark>> = flowOf(emptyList())
        override suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean) = Unit
        override suspend fun markPlayed(episodeId: String, played: Boolean) = Unit
        override suspend fun toggleStarred(episodeId: String) = Unit
        override suspend fun deleteDownload(episodeId: String) = Unit
        override fun cancelDownload(episodeId: String) {
            _downloading.update { it - episodeId }
        }
        override suspend fun addBookmark(episodeId: String, positionMs: Long, title: String, note: String) = Unit
        override suspend fun toggleBookmark(episodeId: String, positionMs: Long): Boolean = false
        override suspend fun ensureEpisodeStored(episode: Episode) = Unit
        override suspend fun deleteBookmark(bookmarkId: String) = Unit

        override suspend fun downloadEpisode(episodeId: String): Result<String> {
            _downloading.update { it + episodeId }
            return try {
                gates.getValue(episodeId).await()
            } finally {
                _downloading.update { it - episodeId }
            }
        }
    }
}
