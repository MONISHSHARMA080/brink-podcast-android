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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.library.LibraryLayoutMode
import com.brink.podcast.ui.library.LibraryQuickCounts
import com.brink.podcast.ui.library.LibraryScreenContent
import com.brink.podcast.ui.library.LibraryUiState
import com.brink.podcast.ui.library.PodcastDetailContent
import com.brink.podcast.ui.library.PodcastDetailUiState
import com.brink.podcast.ui.nowplaying.NowPlayingSheetContent
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingUiState
import com.brink.podcast.ui.settings.SettingsScreenContent
import com.brink.podcast.ui.upnext.UpNextScreenContent
import com.brink.podcast.ui.upnext.UpNextUiState
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class BrinkUiScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureLibraryDarkWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_library_dark.png",
        )
    }

    @Test
    fun captureLibraryLightWithFloatingDock() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                LibraryWithFloatingDockPreview()
            }
        }
        composeRule.waitForIdle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_library_light.png",
        )
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureNowPlayingChaptersDark() {
        val sampleState = sampleNowPlayingChaptersState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = sampleState,
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_chapters_dark.png",
        )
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
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_settings_glassiness.png",
        )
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
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_podcast_detail_dark.png",
        )
    }

    @Test
    fun captureUpNextDark() {
        val sampleState = sampleUpNextState()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                UpNextScreenContent(
                    uiState = sampleState,
                    onOpenEpisode = {},
                    onOpenNowPlaying = {},
                    onClearQueue = {},
                    onPlayEpisode = {},
                    onMoveUp = {},
                    onMoveDown = {},
                    onRemoveFromQueue = {},
                    bottomContentPadding = PaddingValues(bottom = 64.dp),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/brink_upnext_dark.png",
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun LibraryWithFloatingDockPreview() {
    val libraryState = sampleLibraryState()
    val snapshot = samplePlaybackSnapshot(playbackSpeed = 1.0f)
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.UpNext, "Up Next", Icons.AutoMirrored.Rounded.QueueMusic),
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
                onToggleLayout = {},
                onRefresh = {},
                onPlayEpisode = {},
                onEnqueueNext = {},
                onDismissError = {},
                bottomContentPadding = PaddingValues(bottom = 176.dp),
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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

private const val SNAPSHOT_DIR = "src/test/snapshots"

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

private fun sampleEpisodes(): List<Episode> = listOf(
    sampleHeroEpisode(),
    Episode(
        id = "ep-hardfork-140",
        podcastId = "podcast-hardfork",
        podcastTitle = "Hard Fork",
        title = "Ambient Computing & On-Device Intelligence",
        description = "Local-first software, spatial shaders, and why fast offline apps are thriving.",
        audioUrl = "https://example.com/hardfork-140.mp3",
        localFilePath = "/local/hardfork-140.mp3",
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
        durationMs = 7_200_000L,
        positionMs = 1_500_000L,
        isPlayed = false,
        isStarred = true,
    ),
)

private fun sampleLibraryState(): LibraryUiState {
    val episodes = sampleEpisodes()
    return LibraryUiState(
        podcasts = samplePodcasts(),
        filteredEpisodes = episodes,
        continueListening = listOf(episodes[0], episodes[2]),
        quickCounts = LibraryQuickCounts(
            downloads = 4,
            bookmarks = 7,
            starred = 5,
            inProgress = 2,
        ),
        selectedFilter = LibraryFilter.All,
        layoutMode = LibraryLayoutMode.Grid,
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

private fun sampleNowPlayingChaptersState(): NowPlayingUiState = NowPlayingUiState(
    snapshot = samplePlaybackSnapshot(),
    stageMode = NowPlayingStageMode.Chapters,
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
    isRefreshing = false,
)

private fun sampleUpNextState(): UpNextUiState {
    val episodes = sampleEpisodes()
    val entries = listOf(
        QueueEntry(episode = episodes[1], queueOrder = 0),
        QueueEntry(episode = episodes[2], queueOrder = 1),
    )
    return UpNextUiState(
        entries = entries,
        playbackSnapshot = samplePlaybackSnapshot(playbackSpeed = 1.2f),
        effectiveSpeed = 1.2f,
        totalRemainingMs = entries.sumOf { it.episode.remainingMs },
    )
}
