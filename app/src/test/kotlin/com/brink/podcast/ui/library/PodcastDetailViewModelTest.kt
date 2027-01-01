package com.brink.podcast.ui.library

import android.os.Looper
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.normalizeFeedUrl
import com.brink.podcast.model.stablePodcastId
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.NotificationPermissionRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class PodcastDetailViewModelTest {

    private lateinit var podcastRepo: FakePodcastRepository
    private lateinit var episodeRepo: FakeEpisodeRepository
    private lateinit var queueRepo: FakeQueueRepository
    private lateinit var playlistRepo: FakePlaylistRepository
    private lateinit var playbackController: FakePlaybackController
    private lateinit var notificationPermissionRequester: NotificationPermissionRequester
    private lateinit var viewModel: PodcastDetailViewModel
    private lateinit var collectorScope: CoroutineScope

    private val feedUrlA = "https://example.com/show-a/feed.xml"
    private val idA = stablePodcastId(feedUrlA)
    private val podcastA = Podcast(
        id = idA,
        feedUrl = feedUrlA,
        title = "Show A",
        author = "Host A",
        artworkUrl = "https://example.com/a.jpg",
        isSubscribed = false,
    )
    private val episodeA1 = Episode(
        id = "ep-a-1",
        podcastId = idA,
        podcastTitle = "Show A",
        title = "Episode A1",
        audioUrl = "https://example.com/a1.mp3",
    )

    private val feedUrlB = "https://example.com/show-b/feed.xml"
    private val idB = stablePodcastId(feedUrlB)
    private val podcastB = Podcast(
        id = idB,
        feedUrl = feedUrlB,
        title = "Show B",
        author = "Host B",
        artworkUrl = "https://example.com/b.jpg",
        isSubscribed = false,
    )

    @Before
    fun setUp() {
        podcastRepo = FakePodcastRepository()
        episodeRepo = FakeEpisodeRepository()
        queueRepo = FakeQueueRepository()
        playlistRepo = FakePlaylistRepository()
        playbackController = FakePlaybackController()
        notificationPermissionRequester = NotificationPermissionRequester()
        viewModel = PodcastDetailViewModel(
            podcastRepository = podcastRepo,
            episodeRepository = episodeRepo,
            queueRepository = queueRepo,
            playlistRepository = playlistRepo,
            playbackController = playbackController,
            notificationPermissionRequester = notificationPermissionRequester,
            defaultDispatcher = Dispatchers.Main.immediate,
        )
        collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect() }
    }

    @After
    fun tearDown() {
        collectorScope.cancel()
    }

    private fun drainMain() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun loadUnsubscribedPodcast_fetchesPreviewAndSupportsRetry() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.failure(IllegalStateException("Network down"))

        viewModel.loadPodcast(
            podcastId = idA,
            feedUrl = "$feedUrlA/",
            titleHint = "Hint A",
            authorHint = "Author Hint A",
            artworkUrlHint = "https://example.com/hint-a.jpg",
        )
        drainMain()

        val failedState = viewModel.uiState.value
        assertFalse(failedState.isSubscribed)
        assertEquals("Hint A", failedState.podcast?.title)
        assertEquals("Network down", failedState.previewError)
        assertTrue(failedState.episodes.isEmpty())

        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        viewModel.retryPreview()
        drainMain()

        val successState = viewModel.uiState.value
        assertNull(successState.previewError)
        assertEquals("Show A", successState.podcast?.title)
        assertEquals(listOf(episodeA1), successState.episodes)
    }

    @Test
    fun switchingPodcasts_clearsPreviousHintsAndPreviewState() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlB)] = Result.failure(IllegalStateException("Offline"))

        viewModel.loadPodcast(
            podcastId = idA,
            feedUrl = feedUrlA,
            titleHint = "Hint A",
            authorHint = "Host A",
            artworkUrlHint = "https://example.com/a.jpg",
        )
        drainMain()
        assertEquals("Show A", viewModel.uiState.value.podcast?.title)
        assertEquals(1, viewModel.uiState.value.episodes.size)

        viewModel.loadPodcast(
            podcastId = idB,
            feedUrl = feedUrlB,
            titleHint = null,
            authorHint = null,
            artworkUrlHint = null,
        )
        drainMain()

        val stateB = viewModel.uiState.value
        assertNull(stateB.podcast)
        assertTrue(stateB.episodes.isEmpty())
        assertEquals("Offline", stateB.previewError)
        assertEquals(feedUrlB, stateB.feedUrl)
    }

    @Test
    fun toggleSubscription_followUnfollowRefollow_updatesStateAndMessages() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.subscribeHandler = { normalized ->
            val subscribed = podcastA.copy(feedUrl = normalized, isSubscribed = true)
            podcastRepo.upsertPodcast(subscribed)
            episodeRepo.setEpisodes(idA, listOf(episodeA1))
            Result.success(subscribed)
        }

        viewModel.loadPodcast(podcastId = idA, feedUrl = feedUrlA, titleHint = "Show A")
        drainMain()
        assertFalse(viewModel.uiState.value.isSubscribed)

        viewModel.toggleSubscription()
        drainMain()
        assertTrue(viewModel.uiState.value.isSubscribed)
        assertEquals("Following Show A", viewModel.uiState.value.statusMessage)

        viewModel.toggleSubscription()
        drainMain()
        assertFalse(viewModel.uiState.value.isSubscribed)
        assertEquals("Unfollowed Show A", viewModel.uiState.value.statusMessage)
        assertEquals(1, viewModel.uiState.value.episodes.size)

        viewModel.toggleSubscription()
        drainMain()
        assertTrue(viewModel.uiState.value.isSubscribed)
        assertEquals("Following Show A", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun enqueueNext_whenUnsubscribed_autoSubscribesAndEnqueues() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.subscribeHandler = { normalized ->
            val subscribed = podcastA.copy(feedUrl = normalized, isSubscribed = true)
            podcastRepo.upsertPodcast(subscribed)
            episodeRepo.setEpisodes(idA, listOf(episodeA1))
            Result.success(subscribed)
        }

        viewModel.loadPodcast(podcastId = idA, feedUrl = feedUrlA, titleHint = "Show A")
        drainMain()

        viewModel.enqueueNext(episodeA1.id)
        drainMain()

        assertTrue(viewModel.uiState.value.isSubscribed)
        assertEquals(listOf(episodeA1.id), queueRepo.enqueuedNextIds)
        assertEquals("Added to Up Next", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun enqueueLast_andCreatePlaylist_storeAndRouteActions() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.subscribeHandler = { normalized ->
            val subscribed = podcastA.copy(feedUrl = normalized, isSubscribed = true)
            podcastRepo.upsertPodcast(subscribed)
            episodeRepo.setEpisodes(idA, listOf(episodeA1))
            Result.success(subscribed)
        }

        viewModel.loadPodcast(podcastId = idA, feedUrl = feedUrlA, titleHint = "Show A")
        drainMain()

        viewModel.enqueueLast(episodeA1.id)
        drainMain()

        assertEquals(listOf(episodeA1.id), queueRepo.enqueuedLastIds)
        assertEquals("Added to Play Later", viewModel.uiState.value.statusMessage)

        viewModel.createPlaylistAndAddEpisode(episodeA1, "Deep Dives")
        drainMain()

        assertEquals(1, viewModel.uiState.value.playlists.size)
        assertEquals("Deep Dives", viewModel.uiState.value.playlists.first().name)
        assertEquals(listOf(episodeA1.id), playlistRepo.addedEpisodes.values.flatten())
        assertEquals("Added to Deep Dives", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun toggleDownload_whenUnsubscribed_autoSubscribesAndReportsResult() {
        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.subscribeHandler = { normalized ->
            val subscribed = podcastA.copy(feedUrl = normalized, isSubscribed = true)
            podcastRepo.upsertPodcast(subscribed)
            episodeRepo.setEpisodes(idA, listOf(episodeA1))
            Result.success(subscribed)
        }

        viewModel.loadPodcast(podcastId = idA, feedUrl = feedUrlA, titleHint = "Show A")
        drainMain()

        episodeRepo.downloadResult = Result.failure(IllegalStateException("Disk full"))
        viewModel.toggleDownload(episodeA1)
        drainMain()
        assertTrue(viewModel.uiState.value.isSubscribed)
        assertEquals("Disk full", viewModel.uiState.value.statusMessage)

        episodeRepo.downloadResult = Result.success("/tmp/a1.mp3")
        viewModel.toggleDownload(episodeA1)
        drainMain()
        assertEquals("Downloaded episode", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun loadSubscribedPodcastWithBlankArtwork_fallsBackToArtworkUrlHint() {
        val subscribedWithoutArt = podcastA.copy(artworkUrl = "", isSubscribed = true)
        podcastRepo.upsertPodcast(subscribedWithoutArt)

        viewModel.loadPodcast(
            podcastId = idA,
            feedUrl = feedUrlA,
            titleHint = "Show A",
            artworkUrlHint = "https://is1-ssl.mzstatic.com/image/thumb/600x600bb.jpg",
        )
        drainMain()

        assertTrue(viewModel.uiState.value.isSubscribed)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/600x600bb.jpg",
            viewModel.uiState.value.podcast?.artworkUrl,
        )
    }

    @Test
    fun toggleSubscription_requestsNotificationPermissionOnlyWhenFollowSucceeds() {
        var requestCount = 0
        collectorScope.launch {
            notificationPermissionRequester.requests.collect { requestCount++ }
        }

        podcastRepo.previewResults[normalizeFeedUrl(feedUrlA)] = Result.success(
            PodcastPreview(podcast = podcastA, episodes = listOf(episodeA1)),
        )
        podcastRepo.subscribeHandler = { Result.failure(IllegalStateException("Network error")) }

        viewModel.loadPodcast(podcastId = idA, feedUrl = feedUrlA, titleHint = "Show A")
        drainMain()

        viewModel.toggleSubscription()
        drainMain()
        assertEquals(0, requestCount)

        podcastRepo.subscribeHandler = { normalized ->
            val subscribed = podcastA.copy(feedUrl = normalized, isSubscribed = true)
            podcastRepo.upsertPodcast(subscribed)
            episodeRepo.setEpisodes(idA, listOf(episodeA1))
            Result.success(subscribed)
        }

        viewModel.toggleSubscription()
        drainMain()
        assertEquals(1, requestCount)

        viewModel.toggleSubscription()
        drainMain()
        assertEquals(1, requestCount)

        viewModel.toggleSubscription()
        drainMain()
        assertEquals(2, requestCount)
    }
}

private class FakePodcastRepository : PodcastRepository {
    private val podcasts = MutableStateFlow<Map<String, Podcast>>(emptyMap())
    val previewResults = mutableMapOf<String, Result<PodcastPreview>>()
    var subscribeHandler: (String) -> Result<Podcast> = { Result.failure(IllegalStateException("No handler")) }

    fun upsertPodcast(podcast: Podcast) {
        podcasts.value = podcasts.value + (podcast.id to podcast)
    }

    override fun observePodcasts(): Flow<List<Podcast>> = podcasts.map { it.values.toList() }

    override fun observePodcast(podcastId: String): Flow<Podcast?> = podcasts.map { it[podcastId] }

    override suspend fun fetchPodcastPreview(feedUrl: String): Result<PodcastPreview> =
        previewResults[normalizeFeedUrl(feedUrl)] ?: Result.failure(IllegalStateException("Missing preview"))

    override suspend fun subscribeByFeedUrl(feedUrl: String): Result<Podcast> =
        subscribeHandler(normalizeFeedUrl(feedUrl))

    override suspend fun refreshPodcast(podcastId: String): Result<Unit> = Result.success(Unit)
    override suspend fun refreshAllPodcasts(): Result<Unit> = Result.success(Unit)
    override suspend fun toggleStarred(podcastId: String) = Unit
    override suspend fun updateShowSettings(
        podcastId: String,
        customPlaybackSpeed: Float?,
        customTrimSilence: Boolean?,
        customVoiceBoost: Boolean?,
        introSkipSeconds: Int,
        outroSkipSeconds: Int,
    ) = Unit

    override suspend fun unsubscribe(podcastId: String) {
        podcasts.value = podcasts.value - podcastId
    }

    override suspend fun searchDirectory(query: String): Result<List<DirectoryPodcast>> = Result.success(emptyList())
}

private class FakeEpisodeRepository : EpisodeRepository {
    private val episodesByPodcast = MutableStateFlow<Map<String, List<Episode>>>(emptyMap())
    var downloadResult: Result<String> = Result.success("/tmp/ep.mp3")

    fun setEpisodes(podcastId: String, episodes: List<Episode>) {
        episodesByPodcast.value = episodesByPodcast.value + (podcastId to episodes)
    }

    override fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>> =
        episodesByPodcast.map { it[podcastId].orEmpty() }

    override fun observeAllEpisodes(): Flow<List<Episode>> =
        episodesByPodcast.map { it.values.flatten() }

    override fun observeEpisode(episodeId: String): Flow<Episode?> =
        episodesByPodcast.map { map -> map.values.flatten().find { it.id == episodeId } }

    override fun observeBookmarks(episodeId: String): Flow<List<Bookmark>> = MutableStateFlow(emptyList())
    override fun observeAllBookmarks(): Flow<List<Bookmark>> = MutableStateFlow(emptyList())
    override suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean) = Unit
    override suspend fun markPlayed(episodeId: String, played: Boolean) = Unit
    override suspend fun toggleStarred(episodeId: String) = Unit
    override suspend fun downloadEpisode(episodeId: String): Result<String> = downloadResult
    override suspend fun deleteDownload(episodeId: String) = Unit
    override suspend fun addBookmark(episodeId: String, positionMs: Long, title: String, note: String) = Unit
    override suspend fun deleteBookmark(bookmarkId: String) = Unit
}

private class FakeQueueRepository : QueueRepository {
    val enqueuedNextIds = mutableListOf<String>()
    val enqueuedLastIds = mutableListOf<String>()

    override fun observeQueue(): Flow<List<QueueEntry>> = MutableStateFlow(emptyList())
    override suspend fun enqueueNext(episodeId: String) {
        enqueuedNextIds.add(episodeId)
    }

    override suspend fun enqueueLast(episodeId: String) {
        enqueuedLastIds.add(episodeId)
    }

    override suspend fun removeFromQueue(episodeId: String) = Unit
    override suspend fun clearQueue() = Unit
}

private class FakePlaylistRepository : PlaylistRepository {
    private val playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val addedEpisodes = mutableMapOf<String, MutableList<String>>()

    override fun observePlaylists(): Flow<List<Playlist>> = playlists
    override fun observeEpisodesForPlaylist(playlistId: String): Flow<List<Episode>> = MutableStateFlow(emptyList())
    override suspend fun createPlaylist(name: String): Playlist {
        val created = Playlist(id = "pl-${playlists.value.size + 1}", name = name)
        playlists.value = playlists.value + created
        return created
    }

    override suspend fun renamePlaylist(playlistId: String, newName: String) = Unit
    override suspend fun deletePlaylist(playlistId: String) = Unit
    override suspend fun addEpisodeToPlaylist(playlistId: String, episodeId: String) {
        addedEpisodes.getOrPut(playlistId) { mutableListOf() }.add(episodeId)
    }

    override suspend fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String) = Unit
}

private class FakePlaybackController : PodcastPlaybackController {
    override val snapshot: StateFlow<PlaybackSnapshot> = MutableStateFlow(PlaybackSnapshot())
    override fun playEpisode(episode: Episode, startPositionMs: Long?) = Unit
    override fun togglePlayPause() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun skipForward(seconds: Int) = Unit
    override fun skipBackward(seconds: Int) = Unit
    override fun setPlaybackSpeed(speed: Float) = Unit
    override fun setSleepTimer(minutes: Int?) = Unit
    override fun setTrimSilence(enabled: Boolean) = Unit
    override fun setVoiceBoost(enabled: Boolean) = Unit
}
