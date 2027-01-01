package com.brink.podcast.ui.nowplaying

import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuHost
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.runBlocking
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
class NowPlayingSpeedAndBookmarkTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun bottomSpeedButtonOpensPlaybackEffectsAndTopMenuTogglesBookmark() {
        val artworkUri = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        var uiState by mutableStateOf(
            samplePlayerState(
                artworkUrl = artworkUri,
                speed = 1.0f,
                isBookmarked = false,
                stageMode = NowPlayingStageMode.Artwork,
            ),
        )

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                NowPlayingSheetContent(
                    uiState = uiState,
                    onDismiss = {},
                    onSelectSpeed = { speed ->
                        uiState = uiState.copy(snapshot = uiState.snapshot.copy(playbackSpeed = speed))
                    },
                    onToggleTrimSilence = {
                        uiState = uiState.copy(
                            snapshot = uiState.snapshot.copy(
                                trimSilenceEnabled = !uiState.snapshot.trimSilenceEnabled,
                            ),
                        )
                    },
                    onToggleVoiceBoost = {
                        uiState = uiState.copy(
                            snapshot = uiState.snapshot.copy(
                                voiceBoostEnabled = !uiState.snapshot.voiceBoostEnabled,
                            ),
                        )
                    },
                    onSetStageMode = { mode ->
                        uiState = uiState.copy(stageMode = mode)
                    },
                    onToggleBookmark = {
                        uiState = uiState.copy(isBookmarked = !uiState.isBookmarked)
                    },
                )
            }
        }
        settleAsyncArtworkAndPalette()

        composeRule.onNodeWithTag("player_speed_button")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Playback speed 1×")
        composeRule.onNodeWithContentDescription("Bookmark episode").assertDoesNotExist()

        composeRule.onNodeWithTag("player_speed_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("1.00×")

        composeRule.onNodeWithText("1.5×").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertContentDescriptionEquals("1.50×")

        composeRule.onNodeWithContentDescription("Close playback effects").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_speed_button")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("Playback speed 1.5×")

        composeRule.onNodeWithContentDescription("Playback options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bookmark").assertIsDisplayed()
        composeRule.onNodeWithText("Playback Speed & Effects").assertDoesNotExist()

        composeRule.onNodeWithText("Bookmark").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Playback options").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Remove Bookmark").assertIsDisplayed()
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    private fun samplePlayerState(
        artworkUrl: String,
        podcastTitle: String = "Decoder with Nilay Patel",
        episodeTitle: String = "Jensen Huang is out. What did China want from him?",
        speed: Float = 1.0f,
        isBookmarked: Boolean = false,
        stageMode: NowPlayingStageMode = NowPlayingStageMode.Artwork,
    ): NowPlayingUiState {
        val episode = Episode(
            id = "ep-speed-bookmark-test",
            podcastId = "podcast-test",
            podcastTitle = podcastTitle,
            title = episodeTitle,
            description = "Test episode for playback speed and bookmark placement.",
            audioUrl = "https://example.com/test.mp3",
            artworkUrl = artworkUrl,
            durationMs = 1_824_000L,
            positionMs = 959_000L,
            isPlayed = false,
            isStarred = false,
        )
        return NowPlayingUiState(
            snapshot = PlaybackSnapshot(
                currentEpisode = episode,
                status = PlaybackStatus.Playing,
                positionMs = 959_000L,
                durationMs = 1_824_000L,
                playbackSpeed = speed,
                trimSilenceEnabled = false,
                voiceBoostEnabled = false,
            ),
            stageMode = stageMode,
            isBookmarked = isBookmarked,
            skipBackwardSeconds = 15,
            skipForwardSeconds = 30,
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

    private fun settleAsyncArtworkAndPalette() {
        composeRule.waitForIdle()
        repeat(6) {
            Thread.sleep(60)
            composeRule.waitForIdle()
        }
    }

    private fun captureReviewFrame(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$REVIEW_DIR/$fileName",
            roborazziOptions = ReviewCaptureOptions,
        )
    }

    private fun shouldRecordReviewSnapshots(): Boolean =
        System.getenv(REVIEW_CAPTURE_ENV) == "1"

    private companion object {
        const val REVIEW_CAPTURE_ENV = "BRINK_RECORD_REVIEW_SNAPSHOTS"
        const val REVIEW_DIR = "build/verification/player_speed_bookmark"

        @OptIn(ExperimentalRoborazziApi::class)
        val ReviewCaptureOptions = RoborazziOptions(
            taskType = RoborazziTaskType.Record,
        )
    }
}
