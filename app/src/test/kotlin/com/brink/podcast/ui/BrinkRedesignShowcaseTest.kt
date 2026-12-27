package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.model.UserSettings
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.home.buildHomeUiState
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
import com.brink.podcast.ui.library.PodcastDetailContent
import com.brink.podcast.ui.library.PodcastDetailUiState
import com.brink.podcast.ui.nowplaying.NowPlayingSheetContent
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingUiState
import com.brink.podcast.ui.settings.DisplaySettingsContent
import com.brink.podcast.ui.settings.SettingsScreenContent
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
class BrinkRedesignShowcaseTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun verifyHomeUiStateSeparatesNewDropsCarouselFromContinueListening() {
        val episodes = showcaseEpisodes("", "")
        val state = buildHomeUiState(
            allEpisodes = episodes,
            bookmarks = emptyList(),
        )

        val heroIds = state.upNextCards.map { it.id }.toSet()
        assertTrue(
            "Hero Carousel must only contain newly dropped unstarted episodes",
            state.upNextCards.isNotEmpty() && state.upNextCards.all { !it.isPlayed && it.positionMs == 0L },
        )
        assertTrue(
            "Hero Carousel must be sorted newest-first",
            state.upNextCards.zipWithNext().all { (a, b) -> a.publishedEpochMs >= b.publishedEpochMs },
        )
        assertFalse(
            "Continue Listening must not duplicate any Hero card",
            state.continueListening.any { it.id in heroIds },
        )
        assertFalse(
            "Quick Listens must not duplicate any Hero card",
            state.quickListens.any { it.id in heroIds },
        )
        val expectedInProgressIds = episodes.filter { !it.isPlayed && it.positionMs > 0L }.map { it.id }.toSet()
        assertTrue(
            "All unfinished episodes must live exclusively in Continue Listening",
            state.continueListening.map { it.id }.toSet() == expectedInProgressIds,
        )
        assertTrue(
            "Quick Listens should contain unstarted episodes sorted shortest-first",
            state.quickListens.isNotEmpty() &&
                state.quickListens.all { !it.isPlayed && it.positionMs == 0L && it.durationMs > 0L } &&
                state.quickListens.zipWithNext().all { (a, b) -> a.durationMs <= b.durationMs },
        )
    }

    @Test
    fun captureImprovement1SettingsAndDisplayLiquidGlassFlow() {
        val framesDir = prepareFramesDir(IMP1_DIR)
        var frameIdx = 0
        fun snap(repeatCount: Int = 1) {
            composeRule.waitForIdle()
            repeat(repeatCount) {
                captureFrame(framesDir, frameIdx++)
            }
        }

        var showDisplaySubpage by mutableStateOf(false)
        var settings by mutableStateOf(
            UserSettings(
                glassiness = 0.72f,
                themeMode = ThemeMode.Dark,
                defaultPlaybackSpeed = 1.2f,
                skipBackwardSeconds = 15,
                skipForwardSeconds = 30,
                trimSilence = true,
                voiceBoost = true,
            ),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = settings.themeMode, glassiness = settings.glassiness) {
                SettingsFlowPreview(
                    settings = settings,
                    showDisplaySubpage = showDisplaySubpage,
                    onOpenDisplay = { showDisplaySubpage = true },
                    onBackFromDisplay = { showDisplaySubpage = false },
                    onSetGlassiness = { settings = settings.copy(glassiness = it) },
                    onSetThemeMode = { settings = settings.copy(themeMode = it) },
                )
            }
        }

        snap(repeatCount = 6)
        captureNamedPng("$REVIEW_DIR/imp1_settings_root_dark.png")

        composeRule.onNodeWithTag("settings_row_display").performClick()
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(80L)
            snap(repeatCount = 1)
        }
        snap(repeatCount = 6)
        captureNamedPng("$REVIEW_DIR/imp1_display_clear_dark.png")

        composeRule.onNodeWithTag("display_preset_tinted").performClick()
        snap(repeatCount = 6)
        captureNamedPng("$REVIEW_DIR/imp1_display_tinted_dark.png")

        composeRule.onNodeWithTag("display_preset_off").performClick()
        snap(repeatCount = 5)

        composeRule.onNodeWithTag("display_preset_clear").performClick()
        settings = settings.copy(themeMode = ThemeMode.Light)
        snap(repeatCount = 6)
        captureNamedPng("$REVIEW_DIR/imp1_display_clear_light.png")

        composeRule.onNodeWithTag("display_fine_tune_toggle").performClick()
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(80L)
            snap(repeatCount = 1)
        }
        snap(repeatCount = 5)

        composeRule.onNodeWithTag("display_settings_back").performClick()
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(80L)
            snap(repeatCount = 1)
        }
        snap(repeatCount = 6)
        captureNamedPng("$REVIEW_DIR/imp1_settings_root_light.png")
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun captureImprovement2HomeRedesignAndNavigationFlow() {
        val framesDir = prepareFramesDir(IMP2_DIR)
        var frameIdx = 0
        fun snap(repeatCount: Int = 1) {
            composeRule.waitForIdle()
            repeat(repeatCount) {
                captureFrame(framesDir, frameIdx++)
            }
        }

        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val shows = showcasePodcasts(decoderArt, unhedgedArt)
        val episodes = showcaseEpisodes(decoderArt, unhedgedArt)
        val homeState = buildHomeUiState(
            allEpisodes = episodes,
            bookmarks = emptyList(),
        )

        var activeScreen by mutableStateOf(ShowcaseScreen.HomeDark)

        composeRule.setContent {
            HomeRedesignShowcaseHost(
                activeScreen = activeScreen,
                homeState = homeState,
                shows = shows,
                episodes = episodes,
                onScreenChange = { activeScreen = it },
            )
        }
        settleAsyncArtwork()

        snap(repeatCount = 7)
        captureNamedPng("$REVIEW_DIR/imp2_home_dark.png")

        swipeHeroAndScrollHome(::snap)

        activeScreen = ShowcaseScreen.HomeLight
        settleAsyncArtwork()
        snap(repeatCount = 7)
        captureNamedPng("$REVIEW_DIR/imp2_home_light.png")

        activeScreen = ShowcaseScreen.PodcastDetail
        snap(repeatCount = 6)

        activeScreen = ShowcaseScreen.EpisodeDetail
        snap(repeatCount = 6)

        activeScreen = ShowcaseScreen.NowPlaying
        settleAsyncArtwork()
        snap(repeatCount = 7)
    }

    private fun swipeHeroAndScrollHome(snap: (Int) -> Unit) {
        val pager = composeRule.onNodeWithTag("home_hero_pager")
        pager.performTouchInput { down(Offset(width * 0.85f, height * 0.35f)) }
        for (step in 1..6) {
            val f = step / 6f
            pager.performTouchInput { moveTo(Offset(width * (0.85f - 0.70f * f), height * 0.35f)) }
            snap(1)
        }
        pager.performTouchInput { up() }
        repeat(3) {
            composeRule.mainClock.advanceTimeBy(70L)
            snap(1)
        }
        snap(5)

        composeRule.onRoot().performTouchInput {
            swipe(
                start = Offset(centerX, centerY),
                end = Offset(centerX, centerY - 620f),
                durationMillis = 320L,
            )
        }
        repeat(3) {
            composeRule.mainClock.advanceTimeBy(80L)
            snap(1)
        }
        snap(6)
        captureNamedPng("$REVIEW_DIR/imp2_home_scrolled_dark.png")
    }

    private fun prepareFramesDir(dirPath: String): File {
        val dir = File(dirPath)
        if (dir.exists()) dir.deleteRecursively()
        dir.mkdirs()
        File(REVIEW_DIR).mkdirs()
        return dir
    }

    private fun captureFrame(dir: File, index: Int) {
        val path = "${dir.path}/frame_%03d.png".format(index)
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = path,
            roborazziOptions = RecordOptions,
        )
    }

    private fun captureNamedPng(path: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = path,
            roborazziOptions = RecordOptions,
        )
    }

    private fun stageAndPreloadArtwork(resourcePath: String): String {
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

    private fun settleAsyncArtwork() {
        repeat(4) {
            composeRule.waitForIdle()
            Thread.sleep(80L)
            composeRule.mainClock.advanceTimeBy(180L)
            composeRule.waitForIdle()
        }
    }
}

private enum class ShowcaseScreen {
    HomeDark,
    HomeLight,
    PodcastDetail,
    EpisodeDetail,
    NowPlaying,
}

@Composable
private fun HomeRedesignShowcaseHost(
    activeScreen: ShowcaseScreen,
    homeState: HomeUiState,
    shows: List<Podcast>,
    episodes: List<Episode>,
    onScreenChange: (ShowcaseScreen) -> Unit,
) {
    val theme = if (activeScreen == ShowcaseScreen.HomeLight) ThemeMode.Light else ThemeMode.Dark
    BrinkTheme(themeMode = theme, glassiness = 0.72f) {
        when (activeScreen) {
            ShowcaseScreen.HomeDark, ShowcaseScreen.HomeLight -> {
                HomeWithDockShowcase(
                    uiState = homeState,
                    activeEpisode = episodes.first(),
                    onOpenPodcast = { onScreenChange(ShowcaseScreen.PodcastDetail) },
                    onOpenEpisode = { onScreenChange(ShowcaseScreen.EpisodeDetail) },
                    onOpenNowPlaying = { onScreenChange(ShowcaseScreen.NowPlaying) },
                )
            }
            ShowcaseScreen.PodcastDetail -> {
                PodcastDetailContent(
                    uiState = PodcastDetailUiState(
                        podcast = shows[2],
                        episodes = episodes,
                        isSubscribed = true,
                        isRefreshing = false,
                    ),
                    onBack = { onScreenChange(ShowcaseScreen.HomeDark) },
                    onOpenEpisode = { onScreenChange(ShowcaseScreen.EpisodeDetail) },
                    onToggleStarred = {},
                    onRefresh = {},
                    onUnsubscribe = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    bottomContentPadding = PaddingValues(bottom = 64.dp),
                )
            }
            ShowcaseScreen.EpisodeDetail -> {
                EpisodeDetailContent(
                    uiState = EpisodeDetailUiState(
                        episode = episodes[1],
                        bookmarks = emptyList(),
                    ),
                    onBack = { onScreenChange(ShowcaseScreen.HomeDark) },
                    onOpenPodcast = { onScreenChange(ShowcaseScreen.PodcastDetail) },
                    onPlayEpisode = { onScreenChange(ShowcaseScreen.NowPlaying) },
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
            ShowcaseScreen.NowPlaying -> {
                NowPlayingSheetContent(
                    uiState = NowPlayingUiState(
                        snapshot = PlaybackSnapshot(
                            currentEpisode = episodes.first(),
                            status = PlaybackStatus.Playing,
                            positionMs = 959_000L,
                            durationMs = episodes.first().durationMs,
                            playbackSpeed = 1.2f,
                        ),
                        stageMode = NowPlayingStageMode.Artwork,
                        skipBackwardSeconds = 15,
                        skipForwardSeconds = 30,
                    ),
                    onDismiss = { onScreenChange(ShowcaseScreen.HomeDark) },
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SettingsFlowPreview(
    settings: UserSettings,
    showDisplaySubpage: Boolean,
    onOpenDisplay: () -> Unit,
    onBackFromDisplay: () -> Unit,
    onSetGlassiness: (Float) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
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
            AnimatedContent(
                targetState = showDisplaySubpage,
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
                label = "settingsShowcaseNav",
            ) { isDisplay ->
                if (isDisplay) {
                    DisplaySettingsContent(
                        settings = settings,
                        onBack = onBackFromDisplay,
                        onSetGlassiness = onSetGlassiness,
                        onSetThemeMode = onSetThemeMode,
                        bottomContentPadding = PaddingValues(bottom = 112.dp),
                    )
                } else {
                    SettingsScreenContent(
                        settings = settings,
                        onOpenDisplaySettings = onOpenDisplay,
                        bottomContentPadding = PaddingValues(bottom = 112.dp),
                    )
                }
            }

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
                    selectedRoute = BrinkRoute.Settings,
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
private fun HomeWithDockShowcase(
    uiState: HomeUiState,
    activeEpisode: Episode,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
) {
    val snapshot = PlaybackSnapshot(
        currentEpisode = activeEpisode,
        status = PlaybackStatus.Playing,
        positionMs = 959_000L,
        durationMs = activeEpisode.durationMs,
        playbackSpeed = 1.0f,
    )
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
                uiState = uiState,
                onOpenPodcast = onOpenPodcast,
                onOpenEpisode = onOpenEpisode,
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
                    onOpenNowPlaying = onOpenNowPlaying,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

private fun showcasePodcasts(decoderArt: String, unhedgedArt: String): List<Podcast> = listOf(
    Podcast(
        id = "podcast-decoder",
        feedUrl = "https://feeds.megaphone.fm/recodedecode",
        title = "Decoder",
        author = "Nilay Patel",
        artworkUrl = decoderArt,
        category = "Technology",
        isSubscribed = true,
        unplayedCount = 2,
    ),
    Podcast(
        id = "podcast-ft-unhedged",
        feedUrl = "https://feeds.acast.com/public/shows/unhedged",
        title = "Unhedged",
        author = "Financial Times",
        artworkUrl = unhedgedArt,
        category = "Business",
        isSubscribed = true,
        unplayedCount = 1,
    ),
    Podcast(
        id = "podcast-99pi",
        feedUrl = "https://feeds.simplecast.com/BqbsxVfO",
        title = "99% Invisible",
        author = "Roman Mars",
        category = "Design",
        isSubscribed = true,
        unplayedCount = 3,
    ),
)

private fun showcaseEpisodes(decoderArt: String, unhedgedArt: String): List<Episode> =
    showcaseInProgressEpisodes(decoderArt) + showcaseNewDropEpisodes(decoderArt, unhedgedArt)

private fun showcaseInProgressEpisodes(decoderArt: String): List<Episode> = listOf(
    Episode(
        id = "ep-decoder-jensen",
        podcastId = "podcast-decoder",
        podcastTitle = "Decoder with Nilay Patel",
        title = "Jensen Huang is out. What did China want from him?",
        description = "Nilay Patel unpacks export controls, AI compute demand, and what comes next.",
        audioUrl = "https://example.com/decoder-jensen.mp3",
        artworkUrl = decoderArt,
        publishedEpochMs = 1_765_843_200_000L,
        durationMs = 1_824_000L,
        positionMs = 959_000L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-99pi-612",
        podcastId = "podcast-99pi",
        podcastTitle = "99% Invisible",
        title = "The Sound of Glass & Concrete",
        description = "How acoustic architects tune public transit hubs, libraries, and modern concert halls.",
        audioUrl = "https://example.com/99pi-612.mp3",
        publishedEpochMs = 1_764_633_600_000L,
        durationMs = 2_640_000L,
        positionMs = 1_440_000L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-acquired-rolex",
        podcastId = "podcast-acquired",
        podcastTitle = "Acquired",
        title = "Rolex: The Complete History",
        description = "How Hans Wilsdorf built the world's most enduring luxury watchmaker.",
        audioUrl = "https://example.com/acquired-rolex.mp3",
        publishedEpochMs = 1_764_400_000_000L,
        durationMs = 3_600_000L,
        positionMs = 1_320_000L,
        isPlayed = false,
    ),
)

private fun showcaseNewDropEpisodes(decoderArt: String, unhedgedArt: String): List<Episode> = listOf(
    Episode(
        id = "ep-ft-unhedged-robots",
        podcastId = "podcast-ft-unhedged",
        podcastTitle = "Unhedged",
        title = "Do dead robots bounce?",
        description = "Rob Armstrong and Katie Martin unpack markets, rates, and equity volatility.",
        audioUrl = "https://example.com/ft-unhedged-robots.mp3",
        artworkUrl = unhedgedArt,
        publishedEpochMs = 1_765_238_400_000L,
        durationMs = 1_255_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-99pi-615",
        podcastId = "podcast-99pi",
        podcastTitle = "99% Invisible",
        title = "Pocket Architecture & Micro-Spaces",
        description = "Why the smallest urban rooms often shape how a city feels.",
        audioUrl = "https://example.com/99pi-615.mp3",
        publishedEpochMs = 1_764_200_000_000L,
        durationMs = 1_440_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-unhedged-brief",
        podcastId = "podcast-ft-unhedged",
        podcastTitle = "Unhedged",
        title = "The Treasury Yield Curve in 15 Minutes",
        description = "A rapid-fire primer on bond volatility and rate expectations.",
        audioUrl = "https://example.com/unhedged-brief.mp3",
        artworkUrl = unhedgedArt,
        publishedEpochMs = 1_764_100_000_000L,
        durationMs = 960_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-decoder-short",
        podcastId = "podcast-decoder",
        podcastTitle = "Decoder",
        title = "Why Smart Glasses Still Need a Killer App",
        description = "A crisp 18-minute breakdown of wearable hardware economics.",
        audioUrl = "https://example.com/decoder-glasses.mp3",
        artworkUrl = decoderArt,
        publishedEpochMs = 1_764_000_000_000L,
        durationMs = 1_080_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-99pi-mini",
        podcastId = "podcast-99pi",
        podcastTitle = "99% Invisible",
        title = "The Secret Geometry of Subway Tiles",
        description = "Why bevels and grout lines shaped a century of underground design.",
        audioUrl = "https://example.com/99pi-tiles.mp3",
        publishedEpochMs = 1_763_900_000_000L,
        durationMs = 1_500_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-unhedged-weekend",
        podcastId = "podcast-ft-unhedged",
        podcastTitle = "Unhedged",
        title = "Weekend Mailbag: AI Capex & Credit Spreads",
        description = "Answering listener questions on hyperscaler debt and earnings season.",
        audioUrl = "https://example.com/unhedged-mailbag.mp3",
        artworkUrl = unhedgedArt,
        publishedEpochMs = 1_763_800_000_000L,
        durationMs = 840_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-decoder-deep",
        podcastId = "podcast-decoder",
        podcastTitle = "Decoder",
        title = "Inside Next-Gen Silicon Packaging",
        description = "A deep dive into advanced foundry bottlenecks and optical interconnects.",
        audioUrl = "https://example.com/decoder-silicon.mp3",
        artworkUrl = decoderArt,
        publishedEpochMs = 1_763_700_000_000L,
        durationMs = 3_120_000L,
        positionMs = 0L,
        isPlayed = false,
    ),
)

private const val IMP1_DIR = "build/outputs/roborazzi/improvement1_frames"
private const val IMP2_DIR = "build/outputs/roborazzi/improvement2_frames"
private const val REVIEW_DIR = "build/outputs/roborazzi/review_pngs"

@OptIn(ExperimentalRoborazziApi::class)
private val RecordOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)
