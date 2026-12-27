package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
import com.brink.podcast.ui.library.ArtworkStackItem
import com.brink.podcast.ui.library.LibraryCollectionPreviews
import com.brink.podcast.ui.library.LibraryLayoutMode
import com.brink.podcast.ui.library.LibraryQuickCounts
import com.brink.podcast.ui.library.LibraryScreenContent
import com.brink.podcast.ui.library.LibraryUiState
import com.brink.podcast.ui.library.PodcastFolder
import com.brink.podcast.ui.library.PodcastDetailContent
import com.brink.podcast.ui.library.PodcastDetailUiState
import com.brink.podcast.ui.library.ShowSettingsSheetContent
import com.brink.podcast.ui.nowplaying.NowPlayingSheetContent
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingUiState
import com.brink.podcast.ui.search.SearchScreenContent
import com.brink.podcast.ui.search.SearchUiState
import com.brink.podcast.ui.settings.SettingsScreenContent
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.runBlocking
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class BrinkUiScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureSnapshot(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/$fileName",
            roborazziOptions = SnapshotRoborazziOptions,
        )
    }

    @Test
    fun captureLibraryDarkWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_dark.png")
    }

    @Test
    fun captureLibraryLightWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_light.png")
    }

    @Test
    fun captureLibraryShowsGridDark() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(layoutMode = LibraryLayoutMode.Grid)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_shows_dark.png")
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureNowPlayingDark() {
        val sampleState = sampleDecoderNowPlayingState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_now_playing_dark.png")
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureNowPlayingJensenHuangPlaying() {
        val artworkUri = stageAndPreloadTestArtwork("artwork/decoder_jensen_huang.jpg")
        val sampleState = sampleDecoderNowPlayingState(
            artworkUrl = artworkUri,
            status = PlaybackStatus.Playing,
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        settleAsyncArtworkAndPalette()
        captureSnapshot("brink_now_playing_jensen_huang.png")
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureNowPlayingUnhedgedPlaying() {
        val artworkUri = stageAndPreloadTestArtwork("artwork/unhedged_ft.jpg")
        val sampleState = sampleUnhedgedNowPlayingState(artworkUrl = artworkUri)
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        settleAsyncArtworkAndPalette()
        captureSnapshot("brink_now_playing_unhedged.png")
    }

    private fun stageAndPreloadTestArtwork(resourcePath: String): String {
        val bytes = checkNotNull(javaClass.classLoader?.getResourceAsStream(resourcePath)) {
            "Missing test artwork resource: $resourcePath"
        }.use { it.readBytes() }
        val fileName = resourcePath.substringAfterLast('/')
        val cachedFile = File(composeRule.activity.cacheDir, fileName)
        cachedFile.writeBytes(bytes)
        val fileUri = cachedFile.toURI().toString()
        runBlocking {
            val loader = SingletonImageLoader.get(composeRule.activity)
            val request = ImageRequest.Builder(composeRule.activity)
                .data(fileUri)
                .memoryCacheKey(fileUri)
                .allowHardware(false)
                .build()
            loader.execute(request)
        }
        return fileUri
    }

    private fun settleAsyncArtworkAndPalette() {
        repeat(6) {
            composeRule.waitForIdle()
            Thread.sleep(150L)
            composeRule.mainClock.advanceTimeBy(250L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun captureEpisodeDetailFullBleed() {
        val sampleState = sampleRolexEpisodeDetailState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = sampleState,
                    onBack = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onPlayFromPosition = {},
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    onToggleStarred = {},
                    onTogglePlayed = {},
                    onToggleBookmark = {},
                    onAddQuickBookmark = {},
                    onDeleteBookmark = {},
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_episode_detail_fullbleed.png")
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureNowPlayingChaptersDark() {
        val sampleState = sampleNowPlayingState(stageMode = NowPlayingStageMode.Chapters)
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_chapters_dark.png")
    }

    @Test
    fun captureShowSettingsDark() {
        val sampleShow = samplePodcasts().first().copy(
            customPlaybackSpeed = 1.5f,
            customTrimSilence = true,
            customVoiceBoost = null,
            introSkipSeconds = 30,
            outroSkipSeconds = 15,
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                ShowSettingsSheetContent(
                    podcast = sampleShow,
                    onUpdateShowSettings = { _, _, _, _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_show_settings_dark.png")
    }

    @Test
    fun captureSettingsGlassiness() {
        val sampleSettings = UserSettings(
            glassiness = 0.65f,
            themeMode = ThemeMode.Dark,
            defaultPlaybackSpeed = 1.2f,
            skipBackwardSeconds = 15,
            skipForwardSeconds = 30,
            trimSilence = true,
            voiceBoost = true,
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = sampleSettings.glassiness) {
                SettingsScreenContent(
                    settings = sampleSettings,
                    bottomContentPadding = PaddingValues(bottom = 64.dp),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_settings_glassiness.png")
    }

    @Test
    fun capturePodcastDetailDark() {
        val sampleState = samplePodcastDetailState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                PodcastDetailContent(
                    uiState = sampleState,
                    onBack = {},
                    onOpenEpisode = {},
                    onToggleStarred = {},
                    onRefresh = {},
                    onUnsubscribe = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    bottomContentPadding = PaddingValues(bottom = 64.dp),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_podcast_detail_dark.png")
    }

    @Test
    fun captureNowPlayingQueueDark() {
        val episodes = sampleEpisodes()
        val sampleState = NowPlayingUiState(
            snapshot = samplePlaybackSnapshot(playbackSpeed = 1.2f),
            upNext = listOf(
                QueueEntry(episode = episodes[0], queueOrder = 0),
                QueueEntry(episode = episodes[1], queueOrder = 1),
                QueueEntry(episode = episodes[2], queueOrder = 2),
            ),
            stageMode = NowPlayingStageMode.UpNext,
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_player_queue_dark.png")
    }

    @Test
    fun captureLibraryFoldersDark() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(layoutMode = LibraryLayoutMode.Folders)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_folders_dark.png")
    }

    @Test
    fun captureLibraryFoldersLight() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(layoutMode = LibraryLayoutMode.Folders)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_folders_light.png")
    }

    @Test
    fun captureLibraryPlaylistsDark() {
        val baseState = sampleLibraryState()
        val sampleState = baseState.copy(
            selectedFilter = LibraryFilter.Playlists,
            playlists = listOf(
                Playlist(id = "pl-1", name = "Morning Commute", episodeCount = 3),
                Playlist(id = "pl-2", name = "Design Deep Dives", episodeCount = 2),
            ),
            playlistArtworkStacks = mapOf(
                "pl-1" to baseState.collectionPreviews.downloads,
                "pl-2" to baseState.collectionPreviews.bookmarks,
            ),
            quickCounts = baseState.quickCounts.copy(playlists = 2),
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(uiStateOverride = sampleState)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_playlists_dark.png")
    }

    @Test
    fun captureLibraryPlaylistDetailDark() {
        val baseState = sampleLibraryState()
        val episodes = sampleEpisodes()
        val sampleState = baseState.copy(
            selectedFilter = LibraryFilter.Playlists,
            playlists = listOf(
                Playlist(id = "pl-1", name = "Morning Commute", episodeCount = episodes.size),
                Playlist(id = "pl-2", name = "Design Deep Dives", episodeCount = 2),
            ),
            selectedPlaylistId = "pl-1",
            selectedPlaylistEpisodes = episodes,
            playlistArtworkStacks = mapOf(
                "pl-1" to baseState.collectionPreviews.downloads,
                "pl-2" to baseState.collectionPreviews.bookmarks,
            ),
            quickCounts = baseState.quickCounts.copy(playlists = 2),
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(uiStateOverride = sampleState)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_playlist_detail_dark.png")
    }

    @Test
    fun captureLibraryPlaylistDetailLight() {
        val baseState = sampleLibraryState()
        val episodes = sampleEpisodes()
        val sampleState = baseState.copy(
            selectedFilter = LibraryFilter.Playlists,
            playlists = listOf(
                Playlist(id = "pl-1", name = "Morning Commute", episodeCount = episodes.size),
                Playlist(id = "pl-2", name = "Design Deep Dives", episodeCount = 2),
            ),
            selectedPlaylistId = "pl-1",
            selectedPlaylistEpisodes = episodes,
            playlistArtworkStacks = mapOf(
                "pl-1" to baseState.collectionPreviews.downloads,
                "pl-2" to baseState.collectionPreviews.bookmarks,
            ),
            quickCounts = baseState.quickCounts.copy(playlists = 2),
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview(uiStateOverride = sampleState)
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_library_playlist_detail_light.png")
    }

    @Test
    fun captureSearchDirectoryDark() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                SearchDirectoryWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_search_directory_dark.png")
    }

    @Test
    fun captureSearchEmptyDark() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                SearchDirectoryWithFloatingDockPreview(
                    searchState = SearchUiState(),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_search_empty_dark.png")
    }

    @Test
    fun captureSearchEmptyLight() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                SearchDirectoryWithFloatingDockPreview(
                    searchState = SearchUiState(),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_search_empty_light.png")
    }

    @Ignore("Pending brink_home_dark.png baseline refresh after Continue Listening redesign")
    @Test
    fun captureHomeDarkWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                HomeWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_home_dark.png")
    }

    @Ignore("Pending brink_home_light.png baseline refresh after Continue Listening redesign")
    @Test
    fun captureHomeLightWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                HomeWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_home_light.png")
    }


    @Test
    fun captureHomeScrollFramesDark() {
        val decoderArt = stageAndPreloadTestArtwork("artwork/decoder_jensen_huang.jpg")
        val unhedgedArt = stageAndPreloadTestArtwork("artwork/unhedged_ft.jpg")
        val chronologicalEpisodes = sampleHomeChronologicalEpisodes(
            decoderArtwork = decoderArt,
            unhedgedArtwork = unhedgedArt,
        )
        val homeState = HomeUiState(
            upNextCards = chronologicalEpisodes.take(4),
            continueListening = listOf(chronologicalEpisodes[0], chronologicalEpisodes[3]),
            recentReleases = chronologicalEpisodes,
        )
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                HomeWithFloatingDockPreview(homeStateOverride = homeState)
            }
        }
        settleAsyncArtworkAndPalette()
        captureSnapshot("brink_home_scroll_0.png")

        val verticalFeed = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        for (step in 1..7) {
            composeRule.onNode(verticalFeed).performTouchInput {
                swipeUp(
                    startY = bottom * 0.72f,
                    endY = top + (bottom - top) * 0.24f,
                    durationMillis = 220L,
                )
            }
            composeRule.waitForIdle()
            composeRule.mainClock.advanceTimeBy(300L)
            composeRule.waitForIdle()
            captureSnapshot("brink_home_scroll_${step}.png")
        }
    }

    @Test
    fun capturePodcastDetailWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                PodcastDetailWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_podcast_detail_docked_dark.png")
    }

    @Test
    fun capturePodcastDetailUnsubscribedDark() {
        val sampleState = sampleUnsubscribedPodcastDetailState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                PodcastDetailContent(
                    uiState = sampleState,
                    onBack = {},
                    onOpenEpisode = {},
                    onToggleSubscription = {},
                    onToggleStarred = {},
                    onRefresh = {},
                    onUnsubscribe = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    bottomContentPadding = PaddingValues(bottom = 64.dp),
                )
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_podcast_detail_unsubscribed_dark.png")
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun LibraryWithFloatingDockPreview(
    layoutMode: LibraryLayoutMode = LibraryLayoutMode.Folders,
    uiStateOverride: LibraryUiState? = null,
) {
    val libraryState = uiStateOverride ?: sampleLibraryState(layoutMode = layoutMode)
    val snapshot = samplePlaybackSnapshot(playbackSpeed = 1.0f)
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Home, "Home", Icons.Rounded.Home),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Settings, "Settings", Icons.Rounded.Settings),
    )
    val searchTab = LiquidTabItem<BrinkRoute>(BrinkRoute.Search, "Search", Icons.Rounded.Search)

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            LibraryScreenContent(
                uiState = libraryState,
                onOpenPodcast = {},
                onOpenEpisode = {},
                onOpenSearch = {},
                onToggleQuickFilter = {},
                onResetFilter = {},
                onRefresh = {},
                onPlayEpisode = {},
                onEnqueueNext = {},
                onDismissError = {},
                bottomContentPadding = PaddingValues(bottom = 156.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            )

            LiquidBottomChromeScrim(
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            AnimatedVisibility(
                visible = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                LiquidBottomDock(
                    backdrop = backdrop,
                    minimized = false,
                    primaryTabs = primaryTabs,
                    searchTab = searchTab,
                    selectedRoute = BrinkRoute.Library,
                    snapshot = snapshot,
                    onSelectRoute = {},
                    onExpandDock = {},
                    onTogglePlayPause = {},
                    onSkipForward = {},
                    onSkipBackward = {},
                    onOpenNowPlaying = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

private const val SNAPSHOT_DIR = "build/outputs/roborazzi/snapshots"
@OptIn(ExperimentalRoborazziApi::class)
private val SnapshotRoborazziOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)

private fun samplePodcasts(): List<Podcast> = listOf(
    Podcast(
        id = "podcast-99pi",
        feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
        title = "99% Invisible",
        author = "Roman Mars",
        category = "Design",
        isSubscribed = true,
        isStarred = true,
        unplayedCount = 3,
    ),
    Podcast(
        id = "podcast-hardfork",
        feedUrl = "https://feeds.simplecast.com/l2i9YnTd",
        title = "Hard Fork",
        author = "The New York Times",
        category = "Technology",
        isSubscribed = true,
        isStarred = false,
        unplayedCount = 2,
    ),
    Podcast(
        id = "podcast-acquired",
        feedUrl = "https://feeds.transistor.fm/acquired",
        title = "Acquired",
        author = "Ben Gilbert & David Rosenthal",
        category = "Business",
        isSubscribed = true,
        isStarred = true,
        unplayedCount = 1,
    ),
)

private fun sampleHeroEpisode(): Episode = Episode(
    id = "ep-99pi-612",
    podcastId = "podcast-99pi",
    podcastTitle = "99% Invisible",
    title = "The Sound of Glass & Concrete",
    description = "How acoustic architects tune public transit hubs, libraries, and modern concert halls.",
    audioUrl = "https://example.com/99pi-612.mp3",
    localFilePath = "/local/99pi-612.mp3",
    durationMs = 2_640_000L,
    positionMs = 1_440_000L,
    isPlayed = false,
    isStarred = true,
    episodeNumber = 612,
    chapters = listOf(
        Chapter(title = "Opening Notes & Field Recording", startMs = 0L, endMs = 420_000L),
        Chapter(title = "Acoustic Glass in Transit Hubs", startMs = 420_000L, endMs = 1_140_000L),
        Chapter(title = "Reverberation & Calm Spaces", startMs = 1_140_000L, endMs = 1_860_000L),
        Chapter(title = "Designing Quiet Cities", startMs = 1_860_000L, endMs = 2_340_000L),
        Chapter(title = "Credits & Listener Mail", startMs = 2_340_000L, endMs = 2_640_000L),
    ),
)

private fun sampleDecoderNowPlayingState(
    artworkUrl: String = "",
    status: PlaybackStatus = PlaybackStatus.Paused,
): NowPlayingUiState {
    val decoderEpisode = Episode(
        id = "ep-decoder-jensen",
        podcastId = "podcast-decoder",
        podcastTitle = "Decoder with Nilay Patel",
        title = "Jensen Huang is out. What did China want from him?",
        description = "Nilay Patel unpacks export controls, AI compute demand, and what comes next.",
        audioUrl = "https://example.com/decoder-jensen.mp3",
        artworkUrl = artworkUrl,
        durationMs = 1_824_000L,
        positionMs = 959_000L,
        isPlayed = false,
        isStarred = false,
    )
    return NowPlayingUiState(
        snapshot = PlaybackSnapshot(
            currentEpisode = decoderEpisode,
            status = status,
            positionMs = 959_000L,
            durationMs = 1_824_000L,
            playbackSpeed = 2.0f,
            trimSilenceEnabled = false,
            voiceBoostEnabled = false,
        ),
        stageMode = NowPlayingStageMode.Artwork,
        skipBackwardSeconds = 15,
        skipForwardSeconds = 30,
    )
}

private fun sampleUnhedgedNowPlayingState(artworkUrl: String): NowPlayingUiState {
    val unhedgedEpisode = Episode(
        id = "ep-ft-unhedged-robots",
        podcastId = "podcast-ft-unhedged",
        podcastTitle = "Unhedged",
        title = "Do dead robots bounce?",
        description = "Rob Armstrong and Katie Martin unpack markets, rates, and equity volatility.",
        audioUrl = "https://example.com/ft-unhedged-robots.mp3",
        artworkUrl = artworkUrl,
        durationMs = 1_255_000L,
        positionMs = 522_000L,
        isPlayed = false,
        isStarred = false,
    )
    return NowPlayingUiState(
        snapshot = PlaybackSnapshot(
            currentEpisode = unhedgedEpisode,
            status = PlaybackStatus.Playing,
            positionMs = 522_000L,
            durationMs = 1_255_000L,
            playbackSpeed = 1.2f,
            trimSilenceEnabled = false,
            voiceBoostEnabled = false,
        ),
        stageMode = NowPlayingStageMode.Artwork,
        skipBackwardSeconds = 15,
        skipForwardSeconds = 30,
    )
}

private fun sampleRolexEpisodeDetailState(): EpisodeDetailUiState {
    val rolexEpisode = Episode(
        id = "ep-acquired-rolex",
        podcastId = "podcast-acquired",
        podcastTitle = "Acquired",
        title = "Rolex",
        description = "Rolex is a series of paradoxes. They sell obsolete and objectively inferior mechanical " +
            "devices for 10-1000x the price of their superior digital successors... and demand is stronger " +
            "than ever in history! Their products are comparable to a Hermès Birkin bag in price, luxury " +
            "status and waitlist times... yet they produce over 1m units / year (roughly 10x annual Birkin " +
            "production). They make the most universally recognized and desired Swiss watches on earth, " +
            "yet they are owned by a private charitable foundation that never discloses financials, never " +
            "answers to Wall Street, and plans in decades rather than quarters. In this episode, we trace " +
            "Hans Wilsdorf's century-long quest for chronometric precision, the waterproof Oyster case, " +
            "and how Rolex turned scarcity and vertical integration into the most resilient luxury brand " +
            "in modern history.",
        audioUrl = "https://example.com/acquired-rolex.mp3",
        publishedEpochMs = 1_746_230_400_000L,
        durationMs = 17_460_000L,
        positionMs = 0L,
        isPlayed = false,
        isStarred = true,
    )
    return EpisodeDetailUiState(
        episode = rolexEpisode,
        bookmarks = emptyList(),
    )
}

private fun sampleEpisodes(): List<Episode> = listOf(
    sampleHeroEpisode().copy(publishedEpochMs = 1_765_843_200_000L),
    Episode(
        id = "ep-hardfork-140",
        podcastId = "podcast-hardfork",
        podcastTitle = "Hard Fork",
        title = "Ambient Computing & On-Device Intelligence",
        description = "Local-first software, spatial shaders, and why fast offline apps are thriving.",
        audioUrl = "https://example.com/hardfork-140.mp3",
        localFilePath = "/local/hardfork-140.mp3",
        publishedEpochMs = 1_765_238_400_000L,
        durationMs = 3_420_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-acquired-1504",
        podcastId = "podcast-acquired",
        podcastTitle = "Acquired",
        title = "The Complete History of Portable Audio",
        description = "Tracing four decades of hardware, codecs, and open RSS podcasting.",
        audioUrl = "https://example.com/acquired-1504.mp3",
        publishedEpochMs = 1_764_633_600_000L,
        durationMs = 7_200_000L,
        positionMs = 1_500_000L,
        isPlayed = false,
        isStarred = true,
    ),
)

private fun sampleLibraryState(
    layoutMode: LibraryLayoutMode = LibraryLayoutMode.Folders,
): LibraryUiState {
    val podcasts = samplePodcasts()
    val episodes = sampleEpisodes()
    val stacks = podcasts.map { ArtworkStackItem(seedId = it.id, title = it.title, artworkUrl = it.artworkUrl) }
    return LibraryUiState(
        podcasts = podcasts,
        folders = listOf(
            PodcastFolder(
                name = "Technology",
                podcasts = listOf(podcasts[1], podcasts[0], podcasts[2]),
                accentIndex = 0,
            ),
            PodcastFolder(
                name = "Design & Culture",
                podcasts = listOf(podcasts[0], podcasts[2], podcasts[1]),
                accentIndex = 1,
            ),
            PodcastFolder(
                name = "Business",
                podcasts = listOf(podcasts[2], podcasts[1]),
                accentIndex = 2,
            ),
            PodcastFolder(
                name = "Daily Briefings",
                podcasts = listOf(podcasts[0], podcasts[1]),
                accentIndex = 3,
            ),
        ),
        filteredEpisodes = episodes,
        continueListening = listOf(episodes[0], episodes[2]),
        quickCounts = LibraryQuickCounts(
            downloads = 4,
            bookmarks = 7,
            playlists = 2,
            starred = 5,
            inProgress = 2,
        ),
        collectionPreviews = LibraryCollectionPreviews(
            downloads = stacks,
            bookmarks = listOf(stacks[1], stacks[0]),
            playlists = listOf(stacks[2], stacks[0], stacks[1]),
            liked = listOf(stacks[0], stacks[2], stacks[1]),
        ),
        selectedFilter = LibraryFilter.All,
        layoutMode = layoutMode,
    )
}

private fun samplePlaybackSnapshot(playbackSpeed: Float = 1.25f): PlaybackSnapshot {
    val episode = sampleHeroEpisode()
    return PlaybackSnapshot(
        currentEpisode = episode,
        status = PlaybackStatus.Playing,
        positionMs = 1_440_000L,
        durationMs = episode.durationMs,
        playbackSpeed = playbackSpeed,
        trimSilenceEnabled = true,
        voiceBoostEnabled = true,
    )
}

private fun sampleNowPlayingState(stageMode: NowPlayingStageMode): NowPlayingUiState = NowPlayingUiState(
    snapshot = samplePlaybackSnapshot(),
    stageMode = stageMode,
    bookmarks = listOf(
        Bookmark(
            id = "bm-1",
            episodeId = "ep-99pi-612",
            positionMs = 1_275_000L,
            title = "Quiet concrete acoustic baffle quote",
            note = "Great breakdown of why modern concourses feel calmer.",
        ),
    ),
    skipBackwardSeconds = 15,
    skipForwardSeconds = 30,
)

private fun samplePodcastDetailState(): PodcastDetailUiState = PodcastDetailUiState(
    podcast = samplePodcasts().first().copy(
        description = "Design is everywhere in our lives, perhaps most importantly in the places where we've just stopped noticing.",
    ),
    episodes = sampleEpisodes(),
    isSubscribed = true,
    isRefreshing = false,
)

private fun sampleUnsubscribedPodcastDetailState(): PodcastDetailUiState = PodcastDetailUiState(
    podcast = Podcast(
        id = "preview-decoder",
        feedUrl = "https://feeds.megaphone.fm/recodedecode",
        title = "Decoder with Nilay Patel",
        author = "The Verge",
        category = "Technology",
        description = "The Verge's Nilay Patel talks to CEOs, policymakers, and builders about how tech shapes the world.",
        isSubscribed = false,
    ),
    episodes = listOf(
        Episode(
            id = "ep-dec-1",
            podcastId = "preview-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "How Open RSS Podcasts Built an Unkillable Ecosystem",
            description = "Why open standards still matter for independent creators and local-first apps.",
            audioUrl = "https://example.com/decoder-1.mp3",
            publishedEpochMs = 1_765_843_200_000L,
            durationMs = 3_600_000L,
        ),
        Episode(
            id = "ep-dec-2",
            podcastId = "preview-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "Inside Modern Mobile Hardware & Acoustic Design",
            description = "A deep dive into speakers, spatial audio, and battery life trade-offs.",
            audioUrl = "https://example.com/decoder-2.mp3",
            publishedEpochMs = 1_765_238_400_000L,
            durationMs = 2_940_000L,
        ),
    ),
    isSubscribed = false,
    isRefreshing = false,
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SearchDirectoryWithFloatingDockPreview(
    searchState: SearchUiState = SearchUiState(
        query = "design",
        subscribedPodcastIdsByFeedUrl = mapOf("https://feeds.simplecast.com/BqbsxVfO" to "podcast-99pi"),
        directoryResults = listOf(
            DirectoryPodcast(
                feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
                title = "99% Invisible",
                author = "Roman Mars",
                artworkUrl = "",
                category = "Design",
            ),
            DirectoryPodcast(
                feedUrl = "https://feeds.megaphone.fm/recodedecode",
                title = "Decoder with Nilay Patel",
                author = "The Verge",
                artworkUrl = "",
                category = "Technology",
            ),
            DirectoryPodcast(
                feedUrl = "https://feeds.transistor.fm/syntax",
                title = "Syntax - Tasty Web Development",
                author = "Wes Bos & Scott Tolinski",
                artworkUrl = "",
                category = "Technology",
            ),
        ),
    ),
) {
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Home, "Home", Icons.Rounded.Home),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Settings, "Settings", Icons.Rounded.Settings),
    )
    val searchTab = LiquidTabItem<BrinkRoute>(BrinkRoute.Search, "Search", Icons.Rounded.Search)

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            SearchScreenContent(
                uiState = searchState,
                onQueryChange = {},
                onSubmitQuery = {},
                onOpenPodcast = {},
                onOpenDirectoryPodcast = { _, _ -> },
                onOpenEpisode = {},
                onPlayEpisode = {},
                onSubscribe = {},
                onDismissBanner = {},
                bottomContentPadding = PaddingValues(bottom = 112.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            )

            LiquidBottomChromeScrim(
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            AnimatedVisibility(
                visible = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                LiquidBottomDock(
                    backdrop = backdrop,
                    minimized = false,
                    primaryTabs = primaryTabs,
                    searchTab = searchTab,
                    selectedRoute = BrinkRoute.Search,
                    snapshot = PlaybackSnapshot(),
                    onSelectRoute = {},
                    onExpandDock = {},
                    onTogglePlayPause = {},
                    onSkipForward = {},
                    onSkipBackward = {},
                    onOpenNowPlaying = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HomeWithFloatingDockPreview(
    homeStateOverride: HomeUiState? = null,
) {
    val episodes = sampleEpisodes()
    val homeState = homeStateOverride ?: HomeUiState(
        upNextCards = episodes,
        recentReleases = episodes,
        continueListening = listOf(episodes[0], episodes[2]),
    )
    val snapshot = samplePlaybackSnapshot(playbackSpeed = 1.0f)
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Home, "Home", Icons.Rounded.Home),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Settings, "Settings", Icons.Rounded.Settings),
    )
    val searchTab = LiquidTabItem<BrinkRoute>(BrinkRoute.Search, "Search", Icons.Rounded.Search)

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            HomeScreenContent(
                uiState = homeState,
                onOpenPodcast = {},
                onOpenEpisode = {},
                onOpenLibrary = {},
                onOpenSearch = {},
                onRefresh = {},
                onPlayEpisode = {},
                onEnqueueNext = {},
                onDismissError = {},
                bottomContentPadding = PaddingValues(bottom = 172.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            )
            LiquidBottomChromeScrim(modifier = Modifier.align(Alignment.BottomCenter))
            AnimatedVisibility(
                visible = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                LiquidBottomDock(
                    backdrop = backdrop,
                    minimized = false,
                    primaryTabs = primaryTabs,
                    searchTab = searchTab,
                    selectedRoute = BrinkRoute.Home,
                    snapshot = snapshot,
                    onSelectRoute = {},
                    onExpandDock = {},
                    onTogglePlayPause = {},
                    onSkipForward = {},
                    onSkipBackward = {},
                    onOpenNowPlaying = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PodcastDetailWithFloatingDockPreview() {
    val detailState = samplePodcastDetailState()
    val snapshot = samplePlaybackSnapshot(playbackSpeed = 1.0f)
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Home, "Home", Icons.Rounded.Home),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Settings, "Settings", Icons.Rounded.Settings),
    )
    val searchTab = LiquidTabItem<BrinkRoute>(BrinkRoute.Search, "Search", Icons.Rounded.Search)

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            PodcastDetailContent(
                uiState = detailState,
                onBack = {},
                onOpenEpisode = {},
                onToggleStarred = {},
                onRefresh = {},
                onUnsubscribe = {},
                onPlayEpisode = {},
                onEnqueueNext = {},
                onToggleDownload = {},
                bottomContentPadding = PaddingValues(bottom = 172.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            )
            AnimatedVisibility(
                visible = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                LiquidBottomDock(
                    backdrop = backdrop,
                    minimized = false,
                    primaryTabs = primaryTabs,
                    searchTab = searchTab,
                    selectedRoute = BrinkRoute.Home,
                    snapshot = snapshot,
                    onSelectRoute = {},
                    onExpandDock = {},
                    onTogglePlayPause = {},
                    onSkipForward = {},
                    onSkipBackward = {},
                    onOpenNowPlaying = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

private fun sampleHomeChronologicalEpisodes(
    decoderArtwork: String,
    unhedgedArtwork: String,
): List<Episode> = sampleRecentHomeEpisodes(decoderArtwork, unhedgedArtwork) +
    sampleArchiveHomeEpisodes(decoderArtwork, unhedgedArtwork)

private fun sampleRecentHomeEpisodes(
    decoderArtwork: String,
    unhedgedArtwork: String,
): List<Episode> {
    val dayMs = 86_400_000L
    val anchor = 1_798_243_200_000L
    return listOf(
        Episode(
            id = "home-ep-01",
            podcastId = "podcast-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "Jensen Huang is out. What did China want from him?",
            description = "Nilay Patel unpacks export controls, AI compute demand, and what comes next.",
            audioUrl = "https://example.com/home-01.mp3",
            artworkUrl = decoderArtwork,
            publishedEpochMs = anchor,
            durationMs = 3_120_000L,
            positionMs = 960_000L,
        ),
        Episode(
            id = "home-ep-02",
            podcastId = "podcast-ft-unhedged",
            podcastTitle = "Unhedged",
            title = "Do dead robots bounce?",
            description = "Rob Armstrong and Katie Martin unpack markets, rates, and equity volatility.",
            audioUrl = "https://example.com/home-02.mp3",
            artworkUrl = unhedgedArtwork,
            publishedEpochMs = anchor - dayMs,
            durationMs = 1_680_000L,
        ),
        Episode(
            id = "home-ep-03",
            podcastId = "podcast-99pi",
            podcastTitle = "99% Invisible",
            title = "The Sound of Glass & Concrete",
            description = "How acoustic architects tune public transit hubs, libraries, and concert halls.",
            audioUrl = "https://example.com/home-03.mp3",
            publishedEpochMs = anchor - 2 * dayMs,
            durationMs = 2_640_000L,
        ),
        Episode(
            id = "home-ep-04",
            podcastId = "podcast-hardfork",
            podcastTitle = "Hard Fork",
            title = "Ambient Computing & On-Device Intelligence",
            description = "Local-first software, spatial shaders, and why fast offline apps are thriving.",
            audioUrl = "https://example.com/home-04.mp3",
            publishedEpochMs = anchor - 4 * dayMs,
            durationMs = 3_420_000L,
            positionMs = 1_200_000L,
        ),
        Episode(
            id = "home-ep-05",
            podcastId = "podcast-acquired",
            podcastTitle = "Acquired",
            title = "The Complete History of Portable Audio",
            description = "Tracing four decades of hardware, codecs, and open RSS podcasting.",
            audioUrl = "https://example.com/home-05.mp3",
            publishedEpochMs = anchor - 6 * dayMs,
            durationMs = 7_200_000L,
        ),
        Episode(
            id = "home-ep-06",
            podcastId = "podcast-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "Why Mobile OS Design Is Converging on Glass",
            description = "Material surfaces, depth hierarchies, and hardware-accelerated blur on mobile.",
            audioUrl = "https://example.com/home-06.mp3",
            artworkUrl = decoderArtwork,
            publishedEpochMs = anchor - 9 * dayMs,
            durationMs = 2_940_000L,
        ),
        Episode(
            id = "home-ep-07",
            podcastId = "podcast-ft-unhedged",
            podcastTitle = "Unhedged",
            title = "The Quiet Return of Cash-Flow Compounders",
            description = "Why durable unit economics are beating narrative multiples again.",
            audioUrl = "https://example.com/home-07.mp3",
            artworkUrl = unhedgedArtwork,
            publishedEpochMs = anchor - 12 * dayMs,
            durationMs = 1_860_000L,
        ),
    )
}

private fun sampleArchiveHomeEpisodes(
    decoderArtwork: String,
    unhedgedArtwork: String,
): List<Episode> {
    val dayMs = 86_400_000L
    val anchor = 1_798_243_200_000L
    return listOf(
        Episode(
            id = "home-ep-08",
            podcastId = "podcast-99pi",
            podcastTitle = "99% Invisible",
            title = "Wayfinding in Megacities",
            description = "How Tokyo, London, and New York guide millions underground without words.",
            audioUrl = "https://example.com/home-08.mp3",
            publishedEpochMs = anchor - 15 * dayMs,
            durationMs = 2_460_000L,
        ),
        Episode(
            id = "home-ep-09",
            podcastId = "podcast-hardfork",
            podcastTitle = "Hard Fork",
            title = "The Year Open-Weight Models Went Local",
            description = "Running capable reasoning models directly on phones and laptops.",
            audioUrl = "https://example.com/home-09.mp3",
            publishedEpochMs = anchor - 19 * dayMs,
            durationMs = 3_600_000L,
        ),
        Episode(
            id = "home-ep-10",
            podcastId = "podcast-acquired",
            podcastTitle = "Acquired",
            title = "Rolex: The Paradox of Mechanical Luxury",
            description = "How a private charitable foundation built the most resilient watchmaker.",
            audioUrl = "https://example.com/home-10.mp3",
            publishedEpochMs = anchor - 23 * dayMs,
            durationMs = 10_800_000L,
        ),
        Episode(
            id = "home-ep-11",
            podcastId = "podcast-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "Inside Modern Audio Hardware & Spatial Mixes",
            description = "Acoustic engineers explain driver tuning, ANC, and battery trade-offs.",
            audioUrl = "https://example.com/home-11.mp3",
            artworkUrl = decoderArtwork,
            publishedEpochMs = anchor - 27 * dayMs,
            durationMs = 3_180_000L,
        ),
        Episode(
            id = "home-ep-12",
            podcastId = "podcast-99pi",
            podcastTitle = "99% Invisible",
            title = "Paper Maps in a GPS World",
            description = "Cartographers on what digital zoom levels leave behind.",
            audioUrl = "https://example.com/home-12.mp3",
            publishedEpochMs = anchor - 32 * dayMs,
            durationMs = 2_280_000L,
        ),
        Episode(
            id = "home-ep-13",
            podcastId = "podcast-ft-unhedged",
            podcastTitle = "Unhedged",
            title = "Semiconductor Capex & Grid Bottlenecks",
            description = "Power transformers, fabs, and the physical limits of data center buildouts.",
            audioUrl = "https://example.com/home-13.mp3",
            artworkUrl = unhedgedArtwork,
            publishedEpochMs = anchor - 37 * dayMs,
            durationMs = 1_920_000L,
        ),
        Episode(
            id = "home-ep-14",
            podcastId = "podcast-hardfork",
            podcastTitle = "Hard Fork",
            title = "Building Software That Feels Crafted Again",
            description = "Small teams, tactile interfaces, and the return of opinionated tools.",
            audioUrl = "https://example.com/home-14.mp3",
            publishedEpochMs = anchor - 42 * dayMs,
            durationMs = 3_060_000L,
        ),
    )
}
