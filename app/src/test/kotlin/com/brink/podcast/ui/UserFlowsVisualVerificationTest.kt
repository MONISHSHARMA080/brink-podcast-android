package com.brink.podcast.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.home.buildHomeUiState
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class UserFlowsVisualVerificationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun chapterClickUpdatesPlaybackPositionAndHighlightsChapter() {
        val artworkUri = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episode = sampleDecoderChapterEpisode(artworkUri)
        val jumpedPositions = mutableListOf<Long>()
        var detailState by mutableStateOf(EpisodeDetailUiState(episode = episode))

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = detailState,
                    onBack = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onPlayFromPosition = { posMs ->
                        jumpedPositions += posMs
                        detailState = detailState.copy(activePlaybackPositionMs = posMs)
                    },
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    onToggleStarred = {},
                    onTogglePlayed = {},
                    onToggleBookmark = {},
                    onAddQuickBookmark = {},
                    onDeleteBookmark = {},
                    onAddEpisodeToPlaylist = {},
                    onCreatePlaylistAndAddEpisode = {},
                    onDismissStatus = {},
                    bottomContentPadding = PaddingValues(bottom = 32.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("Paywall & Retention Loops"))
        composeRule.waitForIdle()
        captureIfReview("chapter_flow_01_initial.png")

        composeRule.onNodeWithText("Onboarding Conversion Funnel").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(270_000L), jumpedPositions)
        assertEquals(270_000L, detailState.activePlaybackPositionMs)
        captureIfReview("chapter_flow_02_chapter2_active.png")

        composeRule.onNodeWithText("Paywall & Retention Loops").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(270_000L, 735_000L), jumpedPositions)
        assertEquals(735_000L, detailState.activePlaybackPositionMs)
        captureIfReview("chapter_flow_03_chapter3_active.png")
    }

    @Test
    fun downloadButtonStartsAndCancelsImmediatelyOnSecondTap() {
        val artworkUri = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episode = sampleUnhedgedDownloadEpisode(artworkUri)
        var cancelCount by mutableIntStateOf(0)
        var detailState by mutableStateOf(EpisodeDetailUiState(episode = episode))

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = detailState,
                    onBack = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onPlayFromPosition = {},
                    onEnqueueNext = {},
                    onToggleDownload = {
                        if (detailState.isDownloading) {
                            cancelCount += 1
                            detailState = detailState.copy(
                                isDownloading = false,
                                statusMessage = "Download cancelled",
                            )
                        } else {
                            detailState = detailState.copy(
                                isDownloading = true,
                                statusMessage = "Downloading episode…",
                            )
                        }
                    },
                    onToggleStarred = {},
                    onTogglePlayed = {},
                    onToggleBookmark = {},
                    onAddQuickBookmark = {},
                    onDeleteBookmark = {},
                    onAddEpisodeToPlaylist = {},
                    onCreatePlaylistAndAddEpisode = {},
                    onDismissStatus = {},
                    bottomContentPadding = PaddingValues(bottom = 32.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNodeWithContentDescription("Download episode").assertIsDisplayed()
        captureIfReview("download_flow_01_idle.png")

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Download episode").performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()
        assertTrue(detailState.isDownloading)
        composeRule.onNodeWithContentDescription("Cancel download").assertIsDisplayed()
        captureIfReview("download_flow_02_downloading_a.png")

        composeRule.mainClock.advanceTimeBy(260L)
        captureIfReview("download_flow_03_downloading_b.png")

        composeRule.mainClock.advanceTimeBy(260L)
        captureIfReview("download_flow_04_downloading_c.png")

        composeRule.onNodeWithContentDescription("Cancel download").performClick()
        composeRule.mainClock.advanceTimeBy(240L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertFalse(detailState.isDownloading)
        assertEquals(1, cancelCount)
        composeRule.onNodeWithContentDescription("Download episode").assertIsDisplayed()
        composeRule.onNodeWithText("Download cancelled").assertIsDisplayed()
        captureIfReview("download_flow_05_cancelled.png")
    }

    @Test
    fun homeScreenHasNoWelcomeToBrinkOnStartupOrEmptyState() {
        var homeState by mutableStateOf(HomeUiState(isLoading = true))

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                HomeScreenContent(
                    uiState = homeState,
                    onRefresh = {},
                    onOpenEpisode = {},
                    onOpenHeroEpisode = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleBookmark = {},
                    onOpenContinueListening = {},
                    onOpenLibrary = {},
                    onOpenSearch = {},
                    onDismissError = {},
                    bottomContentPadding = PaddingValues(bottom = 96.dp),
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome to Brink").assertDoesNotExist()
        composeRule.onNodeWithText("Discover Podcasts").assertDoesNotExist()
        captureIfReview("home_clean_01_loading_dark.png")

        homeState = HomeUiState(isLoading = false)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome to Brink").assertDoesNotExist()
        composeRule.onNodeWithText("Discover Podcasts").assertDoesNotExist()
        composeRule.onNodeWithText("No Episodes Yet").assertIsDisplayed()
        captureIfReview("home_clean_02_empty_dark.png")
    }

    @Test
    fun homeScreenEmptyStateLightThemeVisualReview() {
        if (!shouldRecordReviewSnapshots()) return
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                HomeScreenContent(
                    uiState = HomeUiState(isLoading = false),
                    onRefresh = {},
                    onOpenEpisode = {},
                    onOpenHeroEpisode = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleBookmark = {},
                    onOpenContinueListening = {},
                    onOpenLibrary = {},
                    onOpenSearch = {},
                    onDismissError = {},
                    bottomContentPadding = PaddingValues(bottom = 96.dp),
                )
            }
        }
        composeRule.waitForIdle()
        captureIfReview("home_clean_03_empty_light.png")
    }

    @Test
    fun episodeDetailNoTopShadowAndReadableHtmlFooter() {
        val artworkUri = stageRedEconomistArtwork()
        val episode = sampleEconomistHtmlFooterEpisode(artworkUri)

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = EpisodeDetailUiState(episode = episode),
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
                    onAddEpisodeToPlaylist = {},
                    onCreatePlaylistAndAddEpisode = {},
                    onDismissStatus = {},
                    bottomContentPadding = PaddingValues(bottom = 32.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Play episode").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Download episode").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More episode options").assertIsDisplayed()
        composeRule.onNodeWithText("Hosted on Acast.", substring = true).assertIsDisplayed()
        captureIfReview("episode_detail_red_clean.png")
    }

    @Test
    fun homeScreenDateGroupedStreamShowsTodayYesterdayWeekdayAndDate() {
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val economistArt = stageRedEconomistArtwork()
        val today = LocalDate.of(2026, 12, 28)
        val utc = ZoneOffset.UTC
        fun epochAt(date: LocalDate, hour: Int): Long =
            date.atTime(hour, 0).toInstant(utc).toEpochMilli()

        val episodes = listOf(
            Episode(
                id = "ep-today",
                podcastId = "pod-economist",
                podcastTitle = "The World in Brief",
                title = "EU to reset ties with Israel; More Hizbullah protests in Lebanon",
                audioUrl = "https://example.com/e1.mp3",
                artworkUrl = economistArt,
                publishedEpochMs = epochAt(today, 14),
                durationMs = 240_000L,
            ),
            Episode(
                id = "ep-yesterday",
                podcastId = "pod-unhedged",
                podcastTitle = "Unhedged",
                title = "The Unhedged 2026 year-end quiz",
                audioUrl = "https://example.com/e2.mp3",
                artworkUrl = unhedgedArt,
                publishedEpochMs = epochAt(today.minusDays(1), 16),
                durationMs = 1_620_000L,
            ),
            Episode(
                id = "ep-thursday",
                podcastId = "pod-decoder",
                podcastTitle = "Decoder with Nilay Patel",
                title = "Jensen Huang is out. What did China want from him?",
                audioUrl = "https://example.com/e3.mp3",
                artworkUrl = decoderArt,
                publishedEpochMs = epochAt(LocalDate.of(2026, 12, 24), 21),
                durationMs = 3_480_000L,
            ),
            Episode(
                id = "ep-prev-week",
                podcastId = "pod-economist",
                podcastTitle = "Economist Podcasts",
                title = "Perfect pitch: top stories of the week",
                audioUrl = "https://example.com/e4.mp3",
                artworkUrl = economistArt,
                publishedEpochMs = epochAt(LocalDate.of(2026, 12, 21), 21),
                durationMs = 1_800_000L,
            ),
        )
        val groupedState = buildHomeUiState(
            allEpisodes = episodes,
            bookmarks = emptyList(),
            today = today,
            zoneId = utc,
            locale = Locale.US,
        ).copy(upNextCards = emptyList())

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                HomeScreenContent(
                    uiState = groupedState,
                    onRefresh = {},
                    onOpenEpisode = {},
                    onOpenHeroEpisode = {},
                    onOpenPodcast = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleBookmark = {},
                    onOpenContinueListening = {},
                    onOpenLibrary = {},
                    onOpenSearch = {},
                    onDismissError = {},
                    bottomContentPadding = PaddingValues(bottom = 32.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("Yesterday").assertIsDisplayed()
        composeRule.onNodeWithText("Thursday").assertIsDisplayed()
        composeRule.onNodeWithText("Mon, 21 Dec").assertIsDisplayed()
        captureIfReview("home_date_grouped_stream.png")
    }

    private fun shouldRecordReviewSnapshots(): Boolean =
        System.getenv(REVIEW_CAPTURE_ENV) == "1"

    private fun captureIfReview(fileName: String) {
        if (!shouldRecordReviewSnapshots()) return
        File(REVIEW_SNAPSHOT_DIR).mkdirs()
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
        preloadCoilImage(fileUri)
        return fileUri
    }

    private fun stageRedEconomistArtwork(): String {
        val bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(ECONOMIST_RED_ARGB)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE_ARGB }
        canvas.drawCircle(116f, 116f, 52f, badgePaint)
        val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BLACK_ARGB
            style = Paint.Style.STROKE
            strokeWidth = 26f
        }
        canvas.drawCircle(300f, 300f, 155f, emblemPaint)
        val cachedFile = File(composeRule.activity.cacheDir, "economist_red_test.png")
        cachedFile.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
        val fileUri = cachedFile.toURI().toString()
        preloadCoilImage(fileUri)
        return fileUri
    }

    private fun preloadCoilImage(fileUri: String) {
        runBlocking {
            val loader = SingletonImageLoader.get(composeRule.activity)
            val request = ImageRequest.Builder(composeRule.activity)
                .data(fileUri)
                .build()
            loader.execute(request)
        }
    }

    private fun settleAsyncArtwork() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.waitForIdle()
    }
}

private fun sampleDecoderChapterEpisode(artworkUri: String): Episode = Episode(
    id = "ep-decoder-chapters",
    podcastId = "pod-decoder",
    podcastTitle = "Decoder with Nilay Patel",
    title = "Jensen Huang is out. What did China want from him?",
    description = "Nilay Patel breaks down chip export rules, AI supply chains, " +
        "and what comes next for global semiconductor leadership.",
    audioUrl = "https://example.com/decoder.mp3",
    artworkUrl = artworkUri,
    publishedEpochMs = 1_766_534_400_000L,
    durationMs = 3_480_000L,
    chapters = listOf(
        Chapter(startMs = 0L, title = "Intro & Background"),
        Chapter(startMs = 270_000L, title = "Onboarding Conversion Funnel"),
        Chapter(startMs = 735_000L, title = "Paywall & Retention Loops"),
        Chapter(startMs = 1_440_000L, title = "Q&A and Future Roadmap"),
    ),
)

private fun sampleUnhedgedDownloadEpisode(artworkUri: String): Episode = Episode(
    id = "ep-unhedged-download",
    podcastId = "pod-unhedged",
    podcastTitle = "Unhedged",
    title = "The Unhedged 2026 year-end quiz",
    description = "Rob Armstrong and Katie Martin test their market memories " +
        "from the past year, looking back at rates, equities, and global surprises.",
    audioUrl = "https://example.com/unhedged.mp3",
    artworkUrl = artworkUri,
    publishedEpochMs = 1_766_448_000_000L,
    durationMs = 1_620_000L,
    chapters = listOf(
        Chapter(startMs = 0L, title = "Rates & Central Banks"),
        Chapter(startMs = 300_000L, title = "Equities & AI Capex"),
        Chapter(startMs = 840_000L, title = "Global Macro Surprises"),
    ),
)

private fun sampleEconomistHtmlFooterEpisode(artworkUri: String): Episode = Episode(
    id = "ep-economist-brief",
    podcastId = "pod-economist",
    podcastTitle = "The World in Brief from The Economist",
    title = "EU to “reset” ties with Israel; More Hizbullah protests in Lebanon, and more",
    description = """<p>The EU moved to “reset” ties with Israel after officials met Gadi Eisenkot, """ +
        """the country’s new prime minister.</p>""" +
        """<p style="color:grey; font-size:0.85em;">Hosted on Acast. See """ +
        """<a style="color:grey;" href="https://acast.com/privacy">acast.com/privacy</a> """ +
        """for more information.</p>""",
    audioUrl = "https://example.com/economist.mp3",
    artworkUrl = artworkUri,
    publishedEpochMs = 1_766_534_400_000L,
    durationMs = 240_000L,
)

private const val ECONOMIST_RED_ARGB = -0x14c1cb
private const val WHITE_ARGB = -0x1
private const val BLACK_ARGB = -0x1000000
private const val REVIEW_CAPTURE_ENV = "BRINK_VISUAL_REVIEW"
private const val REVIEW_SNAPSHOT_DIR = "build/outputs/roborazzi/review"
@OptIn(ExperimentalRoborazziApi::class)
private val ReviewCaptureOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)
