package com.brink.podcast.ui.search

import android.os.Looper
import com.brink.podcast.data.DeviceCountryProvider
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.SettingsRepository
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.ChartCountry
import com.brink.podcast.model.ChartPodcast
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.PodcastPreview
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class SearchViewModelFollowEventTest {

    private lateinit var podcastRepo: FakeSearchPodcastRepository
    private lateinit var notificationPermissionRequester: NotificationPermissionRequester
    private lateinit var viewModel: SearchViewModel
    private lateinit var collectorScope: CoroutineScope

    private val feedUrl = "https://example.com/show/feed.xml"
    private val subscribedPodcast = Podcast(
        id = stablePodcastId(feedUrl),
        feedUrl = feedUrl,
        title = "Example Show",
        author = "Host",
        isSubscribed = true,
    )

    @Before
    fun setUp() {
        podcastRepo = FakeSearchPodcastRepository()
        notificationPermissionRequester = NotificationPermissionRequester()
        viewModel = SearchViewModel(
            podcastRepository = podcastRepo,
            episodeRepository = FakeSearchEpisodeRepository(),
            settingsRepository = FakeSearchSettingsRepository(),
            playbackController = FakeSearchPlaybackController(),
            notificationPermissionRequester = notificationPermissionRequester,
            deviceCountryProvider = object : DeviceCountryProvider {
                override fun countryCode(): String = "in"
            },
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
    fun subscribeByFeedUrl_requestsNotificationPermissionOnlyOnSuccess() {
        var requestCount = 0
        collectorScope.launch {
            notificationPermissionRequester.requests.collect { requestCount++ }
        }

        viewModel.subscribeByFeedUrl("   ")
        drainMain()
        assertEquals(0, requestCount)

        podcastRepo.subscribeHandler = { Result.failure(IllegalStateException("Network error")) }
        viewModel.subscribeByFeedUrl(feedUrl)
        drainMain()
        assertEquals(0, requestCount)

        podcastRepo.subscribeHandler = { Result.success(subscribedPodcast) }
        viewModel.subscribeByFeedUrl(feedUrl)
        drainMain()
        assertEquals(1, requestCount)
    }

    @Test
    fun init_defaultsTopPodcastsCountryToDeviceCountryProvider() {
        drainMain()
        assertEquals(ChartCountry.INDIA, viewModel.uiState.value.selectedCountry)
        assertEquals("in", podcastRepo.lastTopPodcastsCountryCode)
    }
}

private class FakeSearchPodcastRepository : PodcastRepository {
    var subscribeHandler: (String) -> Result<Podcast> = { Result.failure(IllegalStateException("No handler")) }
    var lastTopPodcastsCountryCode: String? = null

    override fun observePodcasts(): Flow<List<Podcast>> = flowOf(emptyList())
    override fun observePodcast(podcastId: String): Flow<Podcast?> = flowOf(null)
    override suspend fun fetchPodcastPreview(feedUrl: String): Result<PodcastPreview> =
        Result.failure(IllegalStateException("Unused"))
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
    override suspend fun unsubscribe(podcastId: String) = Unit
    override suspend fun searchDirectory(query: String): Result<List<DirectoryPodcast>> = Result.success(emptyList())
    override suspend fun fetchTopPodcasts(countryCode: String, limit: Int): Result<List<ChartPodcast>> {
        lastTopPodcastsCountryCode = countryCode
        return Result.success(emptyList())
    }
}

private class FakeSearchEpisodeRepository : EpisodeRepository {
    override fun observeEpisodesForPodcast(podcastId: String): Flow<List<Episode>> = flowOf(emptyList())
    override fun observeAllEpisodes(): Flow<List<Episode>> = flowOf(emptyList())
    override fun observeEpisode(episodeId: String): Flow<Episode?> = flowOf(null)
    override fun observeBookmarks(episodeId: String): Flow<List<Bookmark>> = flowOf(emptyList())
    override fun observeAllBookmarks(): Flow<List<Bookmark>> = flowOf(emptyList())
    override suspend fun updatePlaybackProgress(episodeId: String, positionMs: Long, isPlayed: Boolean) = Unit
    override suspend fun markPlayed(episodeId: String, played: Boolean) = Unit
    override suspend fun toggleStarred(episodeId: String) = Unit
    override suspend fun downloadEpisode(episodeId: String): Result<String> = Result.success("")
    override suspend fun deleteDownload(episodeId: String) = Unit
    override suspend fun addBookmark(episodeId: String, positionMs: Long, title: String, note: String) = Unit
    override suspend fun deleteBookmark(bookmarkId: String) = Unit
}

private class FakeSearchSettingsRepository : SettingsRepository {
    override fun observeSettings(): Flow<UserSettings> = flowOf(UserSettings())
    override suspend fun setGlassiness(value: Float) = Unit
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setDefaultPlaybackSpeed(speed: Float) = Unit
    override suspend fun setSkipIntervals(backwardSeconds: Int, forwardSeconds: Int) = Unit
    override suspend fun setTrimSilence(enabled: Boolean) = Unit
    override suspend fun setVoiceBoost(enabled: Boolean) = Unit
}

private class FakeSearchPlaybackController : PodcastPlaybackController {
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
