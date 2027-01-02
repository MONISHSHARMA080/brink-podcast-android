package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuHost
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
import com.brink.podcast.ui.library.ArtworkStackItem
import com.brink.podcast.ui.library.LibraryCollectionPreviews
import com.brink.podcast.ui.library.LibraryQuickCounts
import com.brink.podcast.ui.library.LibraryScreenContent
import com.brink.podcast.ui.library.LibraryUiState
import com.brink.podcast.ui.library.PodcastDetailContent
import com.brink.podcast.ui.library.PodcastDetailUiState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class EpisodeMenuAndHeroVisualTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun libraryTripleDotMenuDisplaysUnifiedEpisodeOptions() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episode = sampleUnhedgedEpisode(unhedgedArt)
        var starredClicked = false
        val uiState = LibraryUiState(
            filteredEpisodes = listOf(episode),
            playlists = listOf(Playlist(id = "pl-1", name = "Morning Commute", episodeCount = 2)),
            selectedFilter = LibraryFilter.Starred,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryScreenContent(
                    uiState = uiState,
                    onOpenPodcast = {},
                    onOpenEpisode = {},
                    onOpenSearch = {},
                    onToggleQuickFilter = {},
                    onResetFilter = {},
                    onRefresh = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onDismissError = {},
                    onToggleStarred = { starredClicked = true },
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onAllNodesWithContentDescription("Episode actions").onFirst().performClick()
        composeRule.waitForIdle()

        UNIFIED_MENU_LABELS.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        composeRule.onNodeWithText("Episode Details").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_library_menu_open.png", popupOverlay = true)
        }

        composeRule.onNodeWithText("Star Episode").performClick()
        composeRule.waitForIdle()
        assertTrue(starredClicked)
    }

    @Test
    fun episodeDetailTripleDotMenuDisplaysUnifiedEpisodeOptions() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episode = sampleUnhedgedEpisode(unhedgedArt)
        val uiState = EpisodeDetailUiState(
            episode = episode,
            playlists = listOf(Playlist(id = "pl-1", name = "Morning Commute", episodeCount = 2)),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = uiState,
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
        settleAsyncArtwork()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_morph_00_closed.png")
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithContentDescription("More episode options").performClick()
            listOf(32L, 32L, 32L, 48L, 48L, 64L, 96L).forEachIndexed { idx, stepMs ->
                composeRule.mainClock.advanceTimeBy(stepMs)
                val frameNum = idx + 1
                captureReviewImage("review_morph_0${frameNum}.png")
                if (frameNum == 2) captureReviewImage("review_menu_morph_t15.png")
                if (frameNum == 4) captureReviewImage("review_menu_morph_t50.png")
            }
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            captureReviewImage("review_morph_08_open.png")
            captureReviewImage("review_episode_detail_menu_open.png")
        } else {
            composeRule.onNodeWithContentDescription("More episode options").performClick()
            composeRule.waitForIdle()
        }

        UNIFIED_MENU_LABELS.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun podcastDetailTripleDotMenuDisplaysUnifiedEpisodeOptions() {
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episode = sampleDecoderEpisode(decoderArt)
        val podcast = Podcast(
            id = episode.podcastId,
            feedUrl = "https://example.com/decoder.xml",
            title = episode.podcastTitle,
            author = "Nilay Patel",
            artworkUrl = decoderArt,
            isSubscribed = true,
        )
        val uiState = PodcastDetailUiState(
            podcast = podcast,
            episodes = listOf(episode),
            playlists = listOf(Playlist(id = "pl-1", name = "Morning Commute", episodeCount = 2)),
            isSubscribed = true,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                PodcastDetailContent(
                    uiState = uiState,
                    onBack = {},
                    onOpenEpisode = {},
                    onToggleStarred = {},
                    onRefresh = {},
                    onUnsubscribe = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onToggleDownload = {},
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onAllNodesWithContentDescription("Episode actions").onFirst().performClick()
        composeRule.waitForIdle()

        UNIFIED_MENU_LABELS.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        composeRule.onNodeWithText("Episode Details").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_podcast_detail_menu_open.png", popupOverlay = true)
        }
    }

    @Test
    fun playlistEpisodeTripleDotMenuDisplaysUnifiedOptionsAndRemove() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episode = sampleUnhedgedEpisode(unhedgedArt)
        val playlist = Playlist(id = "pl-1", name = "Morning Commute", episodeCount = 1)
        val uiState = LibraryUiState(
            playlists = listOf(playlist),
            selectedPlaylistId = playlist.id,
            selectedPlaylistEpisodes = listOf(episode),
            selectedFilter = LibraryFilter.Playlists,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryScreenContent(
                    uiState = uiState,
                    onOpenPodcast = {},
                    onOpenEpisode = {},
                    onOpenSearch = {},
                    onToggleQuickFilter = {},
                    onResetFilter = {},
                    onRefresh = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onDismissError = {},
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onAllNodesWithContentDescription("Episode actions").onFirst().performClick()
        composeRule.waitForIdle()

        UNIFIED_MENU_LABELS.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
        composeRule.onNodeWithText("Remove from Playlist").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_playlist_episode_menu_open.png", popupOverlay = true)
        }
    }

    @Test
    fun addToPlaylistLiquidGlassSheetRendersInDarkTheme() {
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val episode = sampleDecoderEpisode(decoderArt)
        val uiState = EpisodeDetailUiState(
            episode = episode,
            playlists = listOf(
                Playlist(
                    id = "pl-1",
                    name = "Morning Commute",
                    episodeCount = 3,
                    coverArtworkUrls = listOf(decoderArt, unhedgedArt),
                ),
                Playlist(
                    id = "pl-2",
                    name = "Deep Dives",
                    episodeCount = 1,
                    coverArtworkUrls = listOf(unhedgedArt),
                ),
            ),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = uiState,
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
        settleAsyncArtwork()

        composeRule.onNodeWithContentDescription("More episode options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add to Playlist").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Add to Playlist").assertIsDisplayed()
        composeRule.onNodeWithText("Morning Commute").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_new_trigger").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_picker_add_pl-1").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_add_to_playlist_sheet_dark.png")
        }

        composeRule.onNodeWithTag("dialog_playlist_new_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New Playlist").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_back").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_confirm").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_input").performTextInput("Weekend Walks")
        composeRule.waitForIdle()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_add_to_playlist_morphed_dark.png")
        }
    }

    @Test
    fun addToPlaylistLiquidGlassSheetRendersInLightTheme() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episode = sampleUnhedgedEpisode(unhedgedArt)
        val uiState = EpisodeDetailUiState(
            episode = episode,
            playlists = listOf(
                Playlist(
                    id = "pl-1",
                    name = "Morning Commute",
                    episodeCount = 3,
                    coverArtworkUrls = listOf(unhedgedArt, decoderArt),
                ),
                Playlist(
                    id = "pl-2",
                    name = "Deep Dives",
                    episodeCount = 1,
                    coverArtworkUrls = listOf(decoderArt),
                ),
            ),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = uiState,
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
        settleAsyncArtwork()

        composeRule.onNodeWithContentDescription("More episode options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Add to Playlist").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Add to Playlist").assertIsDisplayed()
        composeRule.onNodeWithText("Morning Commute").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_new_trigger").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_add_to_playlist_sheet_light.png")
        }

        composeRule.onNodeWithTag("dialog_playlist_new_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New Playlist").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_input").performTextInput("Weekend Walks")
        composeRule.waitForIdle()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_add_to_playlist_morphed_light.png")
        }
    }

    @Test
    fun episodeDetailDownloadButtonShowsCancelableRingWhileDownloading() {
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episode = sampleDecoderEpisode(decoderArt)
        val uiState = EpisodeDetailUiState(
            episode = episode,
            isDownloading = true,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                EpisodeDetailContent(
                    uiState = uiState,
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
        settleAsyncArtwork()

        composeRule.onNodeWithContentDescription("Cancel download").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_episode_detail_downloading.png")
        }
    }

    @Test
    fun homeHeroCarouselRendersSeamlessTopPaddingLikePlayer() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episodes = listOf(
            sampleUnhedgedEpisode(unhedgedArt),
            sampleDecoderEpisode(decoderArt),
        )
        val uiState = HomeUiState(
            upNextCards = episodes,
            recentReleases = episodes,
            continueListening = episodes,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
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
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onAllNodesWithText("The Unhedged 2026 year-end quiz").onFirst().assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_home_unhedged_dark.png")
        }
    }

    @Test
    fun homeHeroTripleDotMenuMorphsSmoothlyOverCarousel() {
        val unhedgedArt = stageAndPreloadArtwork("artwork/unhedged_ft.jpg")
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episodes = listOf(
            sampleUnhedgedEpisode(unhedgedArt),
            sampleDecoderEpisode(decoderArt),
        )
        val uiState = HomeUiState(
            upNextCards = episodes,
            recentReleases = episodes,
            continueListening = episodes,
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                val backdrop = rememberLayerBackdrop(
                    onDraw = {
                        drawRect(Color(0xFF0E1117))
                        drawContent()
                    },
                )
                LiquidGlassMenuHost(
                    backdrop = backdrop,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .layerBackdrop(backdrop),
                    ) {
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
                            bottomContentPadding = PaddingValues(bottom = 24.dp),
                        )
                    }
                }
            }
        }
        settleAsyncArtwork()

        val heroTrigger = composeRule.onNode(
            hasContentDescription("Episode actions") and
                hasAnyAncestor(hasTestTag("home_hero_active_page")),
        )

        if (shouldRecordVideoFrames()) {
            val videoDir = File(VIDEO_FRAMES_DIR)
            videoDir.mkdirs()
            var frameIdx = 0
            fun snap() {
                val name = "frame_%03d.png".format(frameIdx++)
                composeRule.activity.window.decorView.captureRoboImage(
                    filePath = "$VIDEO_FRAMES_DIR/$name",
                    roborazziOptions = ReviewCaptureOptions,
                )
            }
            repeat(6) { snap() }
            composeRule.mainClock.autoAdvance = false
            heroTrigger.performClick()
            repeat(22) {
                composeRule.mainClock.advanceTimeBy(33L)
                snap()
            }
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            repeat(12) { snap() }
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithText("Play Next").performClick()
            repeat(16) {
                composeRule.mainClock.advanceTimeBy(33L)
                snap()
            }
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            repeat(6) { snap() }
            heroTrigger.performClick()
            composeRule.waitForIdle()
        } else {
            heroTrigger.performClick()
            composeRule.waitForIdle()
        }

        UNIFIED_MENU_LABELS.forEach { label ->
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    private fun shouldRecordVideoFrames(): Boolean =
        System.getenv(VIDEO_CAPTURE_ENV) == "1"


    @Test
    fun libraryCollectionsGridDisplaysPlayLaterTileAndNavigates() {
        val decoderArt = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        var selectedFilter: LibraryFilter? = null
        val uiState = LibraryUiState(
            selectedFilter = LibraryFilter.All,
            quickCounts = LibraryQuickCounts(playLater = 1),
            collectionPreviews = LibraryCollectionPreviews(
                playLater = listOf(
                    ArtworkStackItem(
                        seedId = "podcast-decoder",
                        title = "Decoder with Nilay Patel",
                        artworkUrl = decoderArt,
                    ),
                ),
            ),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryScreenContent(
                    uiState = uiState,
                    onOpenPodcast = {},
                    onOpenEpisode = {},
                    onOpenSearch = {},
                    onToggleQuickFilter = { selectedFilter = it },
                    onResetFilter = {},
                    onRefresh = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onDismissError = {},
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        settleAsyncArtwork()

        composeRule.onNodeWithText("5 COLLECTIONS").assertIsDisplayed()
        composeRule.onNodeWithTag("library_tile_play_later").assertIsDisplayed()
        composeRule.onNodeWithText("Play Later").assertIsDisplayed()
        composeRule.onNodeWithText("1 episode").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_library_play_later_dark.png")
        }

        composeRule.onNodeWithTag("library_tile_play_later").performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryFilter.PlayLater, selectedFilter)
    }

    @Test
    fun newPlaylistLiquidGlassSheetRendersAndNotifiesShellModalVisibility() {
        val modalVisibilityHistory = mutableListOf<Boolean>()
        val uiState = LibraryUiState(selectedFilter = LibraryFilter.Playlists)

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                LibraryScreenContent(
                    uiState = uiState,
                    onOpenPodcast = {},
                    onOpenEpisode = {},
                    onOpenSearch = {},
                    onToggleQuickFilter = {},
                    onResetFilter = {},
                    onRefresh = {},
                    onPlayEpisode = {},
                    onEnqueueNext = {},
                    onDismissError = {},
                    onModalOverlayVisibilityChanged = { modalVisibilityHistory.add(it) },
                    bottomContentPadding = PaddingValues(bottom = 24.dp),
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Create Playlist").performClick()
        composeRule.waitForIdle()

        assertTrue(modalVisibilityHistory.last())
        composeRule.onNodeWithTag("dialog_playlist_name").assertIsDisplayed()
        composeRule.onNodeWithText("New Playlist").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_input").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_cancel").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_playlist_confirm").assertIsDisplayed()

        if (shouldRecordReviewSnapshots()) {
            captureReviewImage("review_new_playlist_sheet_dark.png")
        }

        composeRule.onNodeWithTag("dialog_playlist_cancel").performClick()
        composeRule.waitForIdle()
        assertFalse(modalVisibilityHistory.last())
    }

    private fun shouldRecordReviewSnapshots(): Boolean =
        System.getenv(REVIEW_CAPTURE_ENV) == "1"

    private fun captureReviewImage(fileName: String, popupOverlay: Boolean = false) {
        val outDir = File(REVIEW_SNAPSHOT_DIR)
        outDir.mkdirs()
        if (popupOverlay) {
            composeRule.onNode(isPopup()).captureRoboImage(
                filePath = "$REVIEW_SNAPSHOT_DIR/$fileName",
                roborazziOptions = ReviewCaptureOptions,
            )
        } else {
            composeRule.activity.window.decorView.captureRoboImage(
                filePath = "$REVIEW_SNAPSHOT_DIR/$fileName",
                roborazziOptions = ReviewCaptureOptions,
            )
        }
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

private fun sampleUnhedgedEpisode(artworkUrl: String): Episode = Episode(
    id = "ep-unhedged-quiz",
    podcastId = "podcast-ft-unhedged",
    podcastTitle = "Unhedged",
    title = "The Unhedged 2026 year-end quiz",
    description = "Rob Armstrong and Katie Martin test their market memories from the past year.",
    audioUrl = "https://example.com/unhedged-quiz.mp3",
    artworkUrl = artworkUrl,
    publishedEpochMs = 1_766_500_000_000L,
    durationMs = 1_590_000L,
    positionMs = 37_000L,
    isPlayed = false,
)

private fun sampleDecoderEpisode(artworkUrl: String): Episode = Episode(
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

private val UNIFIED_MENU_LABELS = listOf(
    "Play Next",
    "Play Later",
    "Bookmark",
    "Add to Playlist",
    "Star Episode",
    "Mark Played",
    "Download",
    "Share Episode",
)

private const val REVIEW_CAPTURE_ENV = "BRINK_VISUAL_REVIEW"
private const val REVIEW_SNAPSHOT_DIR = "build/outputs/roborazzi/review"
private const val VIDEO_CAPTURE_ENV = "BRINK_VIDEO_CAPTURE"
private const val VIDEO_FRAMES_DIR = "build/outputs/roborazzi/video_frames"

@OptIn(ExperimentalRoborazziApi::class)
private val ReviewCaptureOptions = RoborazziOptions(
    taskType = RoborazziTaskType.Record,
)
