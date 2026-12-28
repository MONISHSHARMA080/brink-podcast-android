package com.brink.podcast.ui.library

import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.home.buildHomeUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChapterAndDownloadCancelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun clickingChapterPassesStartPositionAtomicallyToPlaybackController() = runTest {
        val episode = sampleChapterEpisode()
        val episodeRepo = FakeCancellableEpisodeRepository(episode)
        val playbackController = RecordingPlaybackController()
        val viewModel = EpisodeDetailViewModel(
            episodeRepository = episodeRepo,
            queueRepository = NoOpQueueRepository(),
            playlistRepository = NoOpPlaylistRepository(),
            playbackController = playbackController,
        )

        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.loadEpisode(episode.id)
        advanceUntilIdle()

        val chapterStartMs = 270_000L
        viewModel.playFromPosition(chapterStartMs)
        advanceUntilIdle()

        assertEquals(1, playbackController.playCalls.size)
        assertEquals(episode.id, playbackController.playCalls.first().first.id)
        assertEquals(chapterStartMs, playbackController.playCalls.first().second)
        assertEquals(0, playbackController.seekCalls.size)
        assertEquals(chapterStartMs, viewModel.uiState.value.activePlaybackPositionMs)

        collectJob.cancel()
    }

    @Test
    fun tappingDownloadAgainWhileDownloadingCancelsImmediately() = runTest {
        val episode = sampleChapterEpisode()
        val episodeRepo = FakeCancellableEpisodeRepository(episode)
        val playbackController = RecordingPlaybackController()
        val viewModel = EpisodeDetailViewModel(
            episodeRepository = episodeRepo,
            queueRepository = NoOpQueueRepository(),
            playlistRepository = NoOpPlaylistRepository(),
            playbackController = playbackController,
        )

        val collectJob = backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.loadEpisode(episode.id)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDownloading)

        // First tap starts download (suspends in repository until cancelled or completed)
        viewModel.toggleDownload()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isDownloading)
        assertEquals("Downloading episode…", viewModel.uiState.value.statusMessage)

        // Second tap while still downloading cancels immediately without waiting
        viewModel.toggleDownload()
        runCurrent()
        assertFalse(viewModel.uiState.value.isDownloading)
        assertEquals(listOf(episode.id), episodeRepo.cancelledEpisodeIds)
        assertEquals("Download cancelled", viewModel.uiState.value.statusMessage)
        assertEquals(0, viewModel.uiState.value.downloadFailureTick)

        collectJob.cancel()
    }

    @Test
    fun homeUiStateDefaultsToLoadingAndClearsAfterFirstBuild() {
        assertTrue(HomeUiState().isLoading)
        val built = buildHomeUiState(allEpisodes = emptyList(), bookmarks = emptyList())
        assertFalse(built.isLoading)
    }
}

private fun sampleChapterEpisode(): Episode = Episode(
    id = "ep-chapters-1",
    podcastId = "pod-1",
    podcastTitle = "Subversive",
    title = "How BrightCanary Converts 22% of Installs to Subscribers",
    description = "Deep dive into growth loops, chapter navigation, and offline downloads.",
    audioUrl = "https://example.com/audio.mp3",
    publishedEpochMs = 1_766_534_400_000L,
    durationMs = 3_480_000L,
    chapters = listOf(
        Chapter(startMs = 0L, title = "Intro & Background"),
        Chapter(startMs = 270_000L, title = "Onboarding Conversion Funnel"),
        Chapter(startMs = 735_000L, title = "Paywall & Retention Loops"),
    ),
)

private class RecordingPlaybackController : PodcastPlaybackController {
    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()
    val playCalls = mutableListOf<Pair<Episode, Long?>>()
    val seekCalls = mutableListOf<Long>()

    override fun playEpisode(episode: Episode, startPositionMs: Long?) {
        playCalls += episode to startPositionMs
        _snapshot.value = PlaybackSnapshot(
            currentEpisode = episode,
            status = PlaybackStatus.Playing,
            positionMs = startPositionMs ?: episode.positionMs,
            durationMs = episode.durationMs,
        )
    }

    override fun togglePlayPause() = Unit

    override fun seekTo(positionMs: Long) {
        seekCalls += positionMs
        _snapshot.update { it.copy(positionMs = positionMs) }
    }

    override fun skipForward(seconds: Int) = Unit
    override fun skipBackward(seconds: Int) = Unit
    override fun setPlaybackSpeed(speed: Float) = Unit
    override fun setSleepTimer(minutes: Int?) = Unit
    override fun setTrimSilence(enabled: Boolean) = Unit
    override fun setVoiceBoost(enabled: Boolean) = Unit
}

private class FakeCancellableEpisodeRepository(
    episode: Episode,
) : EpisodeRepository {
    private val episodeFlow = MutableStateFlow<Episode?>(episode)
    private val _downloadingEpisodeIds = MutableStateFlow<Set<String>>(emptySet())
    override val downloadingEpisodeIds: StateFlow<Set<String>> = _downloadingEpisodeIds.asStateFlow()
    private val activeGate = mutableMapOf<String, CompletableDeferred<Unit>>()
    val cancelledEpisodeIds = mutableListOf<String>()

    override fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>> =
        flowOf(listOfNotNull(episodeFlow.value))

    override fun observeAllEpisodes(): Flow<List<Episode>> =
        flowOf(listOfNotNull(episodeFlow.value))

    override fun observeEpisode(episodeId: String): Flow<Episode?> = episodeFlow
    override fun observeBookmarks(episodeId: String): Flow<List<Bookmark>> = flowOf(emptyList())
    override fun observeAllBookmarks(): Flow<List<Bookmark>> = flowOf(emptyList())
    override suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean) = Unit
    override suspend fun markPlayed(episodeId: String, played: Boolean) = Unit
    override suspend fun toggleStarred(episodeId: String) = Unit

    override suspend fun downloadEpisode(episodeId: String): Result<String> {
        val gate = CompletableDeferred<Unit>()
        activeGate[episodeId] = gate
        _downloadingEpisodeIds.update { it + episodeId }
        return try {
            gate.await()
            Result.success("/tmp/$episodeId.mp3")
        } finally {
            activeGate.remove(episodeId)
            _downloadingEpisodeIds.update { it - episodeId }
        }
    }

    override fun cancelDownload(episodeId: String) {
        cancelledEpisodeIds += episodeId
        _downloadingEpisodeIds.update { it - episodeId }
        activeGate.remove(episodeId)?.cancel()
    }

    override suspend fun deleteDownload(episodeId: String) = Unit
    override suspend fun addBookmark(episodeId: String, positionMs: Long, title: String, note: String) = Unit
    override suspend fun deleteBookmark(bookmarkId: String) = Unit
}

private class NoOpQueueRepository : QueueRepository {
    override fun observeQueue(): Flow<List<QueueEntry>> = flowOf(emptyList())
    override suspend fun enqueueNext(episodeId: String) = Unit
    override suspend fun enqueueLast(episodeId: String) = Unit
    override suspend fun removeFromQueue(episodeId: String) = Unit
    override suspend fun moveQueueItem(fromIndex: Int, toIndex: Int) = Unit
    override suspend fun clearQueue() = Unit
}

private class NoOpPlaylistRepository : PlaylistRepository {
    override fun observePlaylists(): Flow<List<Playlist>> = flowOf(emptyList())
    override fun observeEpisodesForPlaylist(playlistId: String): Flow<List<Episode>> = flowOf(emptyList())
    override suspend fun createPlaylist(name: String): Playlist = Playlist(id = "pl-1", name = name)
    override suspend fun renamePlaylist(playlistId: String, newName: String) = Unit
    override suspend fun deletePlaylist(playlistId: String) = Unit
    override suspend fun addEpisodeToPlaylist(playlistId: String, episodeId: String) = Unit
    override suspend fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String) = Unit
}
