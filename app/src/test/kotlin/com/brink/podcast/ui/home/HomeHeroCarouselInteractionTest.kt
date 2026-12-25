package com.brink.podcast.ui.home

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.runBlocking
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
class HomeHeroCarouselInteractionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var frameCounter = 0

    @Test
    fun scrollThroughPopulatedHomeCarouselAndCaptureFrames() {
        val recordFrames = System.getenv(VIDEO_CAPTURE_ENV) == "1"
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episodes = populatedCarouselEpisodes(
            decoderArtUrl = decoderArt,
            unhedgedArtUrl = unhedgedArt,
        )
        val uiState = HomeUiState(
            upNextCards = episodes,
            recentReleases = episodes,
            continueListening = listOf(episodes[0], episodes[2]),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                PopulatedHomePreview(uiState = uiState)
            }
        }
        settleAsyncArtwork()

        assertTrue(
            composeRule.onAllNodesWithText("Up Next", substring = true).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("In Progress ·", substring = true).fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onAllNodesWithText(episodes[0].title).onFirst().assertIsDisplayed()

        if (recordFrames) {
            prepareVideoDir()
            repeat(8) { captureVideoFrame() }
        }

        swipeHeroPageLeft(recordFrames = recordFrames)
        composeRule.onAllNodesWithText(episodes[1].title).onFirst().assertIsDisplayed()
        if (recordFrames) {
            repeat(8) { captureVideoFrame() }
        }

        swipeHeroPageLeft(recordFrames = recordFrames)
        composeRule.onAllNodesWithText(episodes[2].title).onFirst().assertIsDisplayed()
        if (recordFrames) {
            repeat(8) { captureVideoFrame() }
        }

        swipeHeroPageLeft(recordFrames = recordFrames)
        composeRule.onAllNodesWithText(episodes[0].title).onFirst().assertIsDisplayed()
        if (recordFrames) {
            repeat(8) { captureVideoFrame() }
        }
    }

    private fun swipeHeroPageLeft(recordFrames: Boolean) {
        val pager = composeRule.onNodeWithTag("home_hero_pager")
        val steps = 10
        pager.performTouchInput {
            val startX = width * 0.86f
            val endX = width * 0.14f
            val y = height * 0.35f
            down(Offset(startX, y))
        }
        val stepCount = steps
        for (step in 1..stepCount) {
            val fraction = step.toFloat() / stepCount.toFloat()
            pager.performTouchInput {
                val x = width * (0.86f - 0.72f * fraction)
                val y = height * 0.35f
                moveTo(Offset(x, y))
            }
            composeRule.waitForIdle()
            if (recordFrames) {
                captureVideoFrame()
            }
        }
        pager.performTouchInput { up() }
        repeat(4) {
            composeRule.mainClock.advanceTimeBy(60L)
            composeRule.waitForIdle()
            if (recordFrames) {
                captureVideoFrame()
            }
        }
    }

    private fun prepareVideoDir() {
        val dir = File(VIDEO_FRAMES_DIR)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        dir.mkdirs()
        frameCounter = 0
    }

    private fun captureVideoFrame() {
        val fileName = "frame_%03d.png".format(frameCounter++)
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$VIDEO_FRAMES_DIR/$fileName",
            roborazziOptions = VideoCaptureOptions,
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
        repeat(5) {
            composeRule.waitForIdle()
            Thread.sleep(100L)
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PopulatedHomePreview(uiState: HomeUiState) {
    val snapshot = PlaybackSnapshot(
        currentEpisode = uiState.upNextCards.first(),
        status = PlaybackStatus.Playing,
        positionMs = 959_000L,
        durationMs = uiState.upNextCards.first().durationMs,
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

private fun populatedCarouselEpisodes(
    decoderArtUrl: String,
    unhedgedArtUrl: String,
): List<Episode> = listOf(
    Episode(
        id = "ep-decoder-jensen",
        podcastId = "podcast-decoder",
        podcastTitle = "Decoder with Nilay Patel",
        title = "Jensen Huang is out. What did China want from him?",
        description = "Nilay Patel unpacks export controls, AI compute demand, and what comes next.",
        audioUrl = "https://example.com/decoder-jensen.mp3",
        artworkUrl = decoderArtUrl,
        publishedEpochMs = 1_765_843_200_000L,
        durationMs = 1_824_000L,
        positionMs = 959_000L,
        isPlayed = false,
    ),
    Episode(
        id = "ep-ft-unhedged-robots",
        podcastId = "podcast-ft-unhedged",
        podcastTitle = "Unhedged",
        title = "Do dead robots bounce?",
        description = "Rob Armstrong and Katie Martin unpack markets, rates, and equity volatility.",
        audioUrl = "https://example.com/ft-unhedged-robots.mp3",
        artworkUrl = unhedgedArtUrl,
        publishedEpochMs = 1_765_238_400_000L,
        durationMs = 1_255_000L,
        positionMs = 0L,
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
)

private const val VIDEO_CAPTURE_ENV = "BRINK_CAPTURE_CAROUSEL_VIDEO"
private const val VIDEO_FRAMES_DIR = "build/outputs/roborazzi/home_carousel_video"
@OptIn(ExperimentalRoborazziApi::class)
private val VideoCaptureOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)
