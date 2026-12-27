package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboGif
import com.github.takahirom.roborazzi.captureRoboImage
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
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class HomeHeroSharedTransitionVisualTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun heroCarouselClickTriggersSharedTransitionWithoutHorizontalSlideAndCapturesGif() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episodes = listOf(
            sampleHeroUnhedgedEpisode(unhedgedArt),
            sampleHeroDecoderEpisode(decoderArt),
        )
        val homeState = HomeUiState(
            upNextCards = episodes,
            recentReleases = episodes,
            continueListening = episodes,
        )
        val playbackSnapshot = PlaybackSnapshot(
            currentEpisode = episodes[1],
            status = PlaybackStatus.Paused,
            positionMs = 420_000L,
            durationMs = 1_824_000L,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                HeroSharedTransitionHarness(
                    homeUiState = homeState,
                    episodesById = episodes.associateBy { it.id },
                    playbackSnapshot = playbackSnapshot,
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onAllNodesWithText("Home").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_active_page").assertIsDisplayed()
        val initialContinueLeft = composeRule.onNodeWithText("Continue Listening")
            .getUnclippedBoundsInRoot().left.value

        val recordReview = shouldRecordReviewSnapshots()
        if (recordReview) {
            File(REVIEW_SNAPSHOT_DIR).mkdirs()
            captureReviewFrame("hero_transition_dark_t00_home.png")
            composeRule.onRoot().captureRoboGif(
                composeRule = composeRule,
                filePath = "$REVIEW_SNAPSHOT_DIR/hero_transition_dark.gif",
                roborazziOptions = ReviewCaptureOptions,
            ) {
                composeRule.mainClock.autoAdvance = false
                composeRule.onNodeWithTag("home_hero_active_page").performClick()
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(48L)
                val midContinueLeft = composeRule.onNodeWithText("Continue Listening")
                    .getUnclippedBoundsInRoot().left.value
                assertTrue(
                    "Home content should not slide horizontally during hero shared transition " +
                        "(initial=$initialContinueLeft, mid=$midContinueLeft)",
                    abs(midContinueLeft - initialContinueLeft) < 2f,
                )
                captureReviewFrame("hero_transition_dark_t15.png")
                composeRule.mainClock.advanceTimeBy(80L)
                captureReviewFrame("hero_transition_dark_t50.png")
                composeRule.mainClock.advanceTimeBy(96L)
                captureReviewFrame("hero_transition_dark_t85.png")
                composeRule.mainClock.autoAdvance = true
                composeRule.waitForIdle()
                captureReviewFrame("hero_transition_dark_t100_detail.png")

                composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()

                composeRule.mainClock.autoAdvance = false
                composeRule.onNodeWithContentDescription("Back").performClick()
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(48L)
                composeRule.mainClock.advanceTimeBy(80L)
                captureReviewFrame("hero_transition_dark_pop_t50.png")
                composeRule.mainClock.advanceTimeBy(96L)
                composeRule.mainClock.autoAdvance = true
                composeRule.waitForIdle()
                captureReviewFrame("hero_transition_dark_pop_settled.png")
            }
            assertTrue(File("$REVIEW_SNAPSHOT_DIR/hero_transition_dark.gif").exists())
        } else {
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithTag("home_hero_active_page").performClick()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.mainClock.advanceTimeBy(48L)
            val midContinueLeft = composeRule.onNodeWithText("Continue Listening")
                .getUnclippedBoundsInRoot().left.value
            assertTrue(
                "Home content should not slide horizontally during hero shared transition " +
                    "(initial=$initialContinueLeft, mid=$midContinueLeft)",
                abs(midContinueLeft - initialContinueLeft) < 2f,
            )
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Back").performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText("Home").onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun heroCarouselSharedTransitionLightThemeVisualReview() {
        if (!shouldRecordReviewSnapshots()) return
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episodes = listOf(
            sampleHeroUnhedgedEpisode(unhedgedArt),
            sampleHeroDecoderEpisode(decoderArt),
        )
        val homeState = HomeUiState(
            upNextCards = episodes,
            recentReleases = episodes,
            continueListening = episodes,
        )
        val playbackSnapshot = PlaybackSnapshot(
            currentEpisode = episodes[1],
            status = PlaybackStatus.Paused,
            positionMs = 420_000L,
            durationMs = 1_824_000L,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                HeroSharedTransitionHarness(
                    homeUiState = homeState,
                    episodesById = episodes.associateBy { it.id },
                    playbackSnapshot = playbackSnapshot,
                )
            }
        }
        settleAsyncArtwork()

        File(REVIEW_SNAPSHOT_DIR).mkdirs()
        captureReviewFrame("hero_transition_light_t00_home.png")
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("home_hero_active_page").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(48L)
        composeRule.mainClock.advanceTimeBy(80L)
        captureReviewFrame("hero_transition_light_t50.png")
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        captureReviewFrame("hero_transition_light_t100_detail.png")
    }

    private fun shouldRecordReviewSnapshots(): Boolean =
        System.getenv(REVIEW_CAPTURE_ENV) == "1"

    private fun captureReviewFrame(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$REVIEW_SNAPSHOT_DIR/$fileName",
            roborazziOptions = ReviewCaptureOptions,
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
        repeat(6) {
            composeRule.waitForIdle()
            Thread.sleep(120L)
            composeRule.mainClock.advanceTimeBy(200L)
            composeRule.waitForIdle()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HeroSharedTransitionHarness(
    homeUiState: HomeUiState,
    episodesById: Map<String, Episode>,
    playbackSnapshot: PlaybackSnapshot,
) {
    val colors = LocalBrinkColors.current
    val backStack = rememberNavBackStack(BrinkRoute.Home)
    val backdrop = rememberLayerBackdrop()
    val bottomPadding = PaddingValues(bottom = 148.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            val navSharedScope = this@SharedTransitionLayout
            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                },
                sharedTransitionScope = navSharedScope,
                transitionSpec = { BrinkNavTransitions.forward(isTabSwitch = false) },
                popTransitionSpec = { BrinkNavTransitions.pop(isTabSwitch = false) },
                modifier = Modifier.fillMaxSize(),
                entryProvider = entryProvider<NavKey> {
                    entry<BrinkRoute.Home> {
                        val navVisibilityScope = LocalNavAnimatedContentScope.current
                        HomeScreenContent(
                            uiState = homeUiState,
                            onOpenPodcast = {},
                            onOpenEpisode = { episodeId ->
                                backStack.add(BrinkRoute.EpisodeDetail(episodeId = episodeId))
                            },
                            onOpenHeroEpisode = { episode ->
                                backStack.add(
                                    BrinkRoute.EpisodeDetail(
                                        episodeId = episode.id,
                                        fromHeroCarousel = true,
                                        podcastIdHint = episode.podcastId,
                                        podcastTitleHint = episode.podcastTitle,
                                        titleHint = episode.title,
                                        artworkUrlHint = episode.effectiveArtworkUrl,
                                    ),
                                )
                            },
                            onOpenLibrary = {},
                            onOpenSearch = {},
                            onRefresh = {},
                            onPlayEpisode = {},
                            onEnqueueNext = {},
                            onDismissError = {},
                            bottomContentPadding = bottomPadding,
                            sharedTransitionScope = navSharedScope,
                            animatedVisibilityScope = navVisibilityScope,
                        )
                    }

                    entry<BrinkRoute.EpisodeDetail>(
                        metadata = { route -> heroEpisodeTransitionMetadata(route.fromHeroCarousel) },
                    ) { route ->
                        val navVisibilityScope = LocalNavAnimatedContentScope.current
                        EpisodeDetailContent(
                            uiState = EpisodeDetailUiState(episode = episodesById[route.episodeId]),
                            onBack = {
                                if (backStack.size > 1) {
                                    backStack.removeAt(backStack.lastIndex)
                                }
                            },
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
                            bottomContentPadding = bottomPadding,
                            episodeIdHint = route.episodeId,
                            useHeroSharedTransition = route.fromHeroCarousel,
                            podcastIdHint = route.podcastIdHint,
                            podcastTitleHint = route.podcastTitleHint,
                            titleHint = route.titleHint,
                            artworkUrlHint = route.artworkUrlHint,
                            sharedTransitionScope = navSharedScope,
                            animatedVisibilityScope = navVisibilityScope,
                        )
                    }
                },
            )
        }

        LiquidBottomDock(
            backdrop = backdrop,
            minimized = false,
            primaryTabs = TestDockTabs,
            searchTab = TestSearchTab,
            selectedRoute = BrinkRoute.Home,
            snapshot = playbackSnapshot,
            onSelectRoute = {},
            onExpandDock = {},
            onTogglePlayPause = {},
            onSkipForward = {},
            onSkipBackward = {},
            onOpenNowPlaying = {},
            skipForwardSeconds = 30,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        )
    }
}

private val TestDockTabs: List<LiquidTabItem<BrinkRoute>> = listOf(
    LiquidTabItem(route = BrinkRoute.Home, label = "Home", icon = Icons.Rounded.Home),
    LiquidTabItem(route = BrinkRoute.Library, label = "Library", icon = Icons.Rounded.LibraryMusic),
    LiquidTabItem(route = BrinkRoute.Settings, label = "Settings", icon = Icons.Rounded.Settings),
)

private val TestSearchTab = LiquidTabItem<BrinkRoute>(
    route = BrinkRoute.Search,
    label = "Search",
    icon = Icons.Rounded.Search,
)

private fun sampleHeroUnhedgedEpisode(artworkUrl: String): Episode = Episode(
    id = "ep-unhedged-quiz",
    podcastId = "podcast-ft-unhedged",
    podcastTitle = "Unhedged",
    title = "The Unhedged 2026 year-end quiz",
    description = "Rob Armstrong and Katie Martin test their market memories from the past year, " +
        "looking back at rates, equities, and global surprises.",
    audioUrl = "https://example.com/unhedged-quiz.mp3",
    artworkUrl = artworkUrl,
    publishedEpochMs = 1_766_500_000_000L,
    durationMs = 1_590_000L,
    positionMs = 37_000L,
    isPlayed = false,
)

private fun sampleHeroDecoderEpisode(artworkUrl: String): Episode = Episode(
    id = "ep-decoder-jensen",
    podcastId = "podcast-decoder",
    podcastTitle = "Decoder with Nilay Patel",
    title = "Jensen Huang is out. What did China want from him?",
    description = "Nilay Patel unpacks export controls, AI compute demand, and what comes next.",
    audioUrl = "https://example.com/decoder-jensen.mp3",
    artworkUrl = artworkUrl,
    publishedEpochMs = 1_765_843_200_000L,
    durationMs = 1_824_000L,
    positionMs = 959_000L,
    isPlayed = false,
)

private const val REVIEW_CAPTURE_ENV = "BRINK_VISUAL_REVIEW"
private const val REVIEW_SNAPSHOT_DIR = "build/outputs/roborazzi/review"

@OptIn(ExperimentalRoborazziApi::class)
private val ReviewCaptureOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)
