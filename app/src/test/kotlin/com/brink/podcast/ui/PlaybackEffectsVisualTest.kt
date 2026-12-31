package com.brink.podcast.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.PlaybackStatus
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuHost
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.nowplaying.NowPlayingSheetContent
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingUiState
import com.brink.podcast.ui.nowplaying.computeSliderTrackInsetPx
import com.brink.podcast.ui.nowplaying.snapSpeed
import com.brink.podcast.ui.nowplaying.speedToFraction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class PlaybackEffectsVisualTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun stageAndPreloadArtwork(resourcePath: String): String {
        val context = composeRule.activity
        val outFile = File(context.cacheDir, File(resourcePath).name)
        javaClass.classLoader?.getResourceAsStream(resourcePath)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        }
        val uri = Uri.fromFile(outFile).toString()
        runBlocking {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .allowHardware(false)
                .build()
            SingletonImageLoader.get(context).execute(request)
        }
        return uri
    }

    @Test
    fun speedSliderMathMatchesPresetGridCenters() {
        val totalWidth = 360f
        val gap = 6f
        val inset = computeSliderTrackInsetPx(totalWidth, gap)
        val expectedPillWidth = (totalWidth - gap * 5f) / 6f
        assertEquals(expectedPillWidth / 2f, inset, 0.01f)

        assertEquals(0.0f, speedToFraction(0.75f), 0.001f)
        assertEquals(0.2f, speedToFraction(1.0f), 0.001f)
        assertEquals(0.4f, speedToFraction(1.25f), 0.001f)
        assertEquals(1.0f, speedToFraction(2.0f), 0.001f)

        assertEquals(0.75f, snapSpeed(0.50f), 0.001f)
        assertEquals(1.25f, snapSpeed(1.26f), 0.001f)
        assertEquals(2.0f, snapSpeed(2.40f), 0.001f)
    }

    @OptIn(ExperimentalSharedTransitionApi::class, ExperimentalRoborazziApi::class)
    @Test
    fun playbackEffectsFlowOpensSheetDragsSliderAndTogglesEffects() {
        val captureVideo = System.getenv("ROBORAZZI_VIDEO_CAPTURE") == "true"
        val outDir = File("/tmp/brink_roborazzi_frames").apply {
            if (captureVideo) mkdirs()
        }
        val manifestLines = mutableListOf<String>()
        var frameIdx = 0

        fun recordFrame(durationSec: Double, keyName: String? = null) {
            if (!captureVideo) return
            val frameFile = File(outDir, "frame_${"%03d".format(frameIdx++)}.png")
            composeRule.onRoot().captureRoboImage(
                filePath = frameFile.absolutePath,
                roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
            )
            manifestLines += "file '${frameFile.absolutePath}'"
            manifestLines += "duration $durationSec"
            if (keyName != null) {
                frameFile.copyTo(File(outDir, "$keyName.png"), overwrite = true)
            }
        }

        val artworkUri = stageAndPreloadArtwork("artwork/decoder_jensen_huang.jpg")
        val episode = Episode(
            id = "ep-decoder-jensen",
            podcastId = "pod-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "NVIDIA CEO Jensen Huang on AI Infrastructure",
            description = "Deep dive into accelerated computing and custom silicon.",
            audioUrl = "https://example.com/decoder.mp3",
            artworkUrl = artworkUri,
            publishedEpochMs = 1_735_600_000_000L,
            durationMs = 4_920_000L,
            positionMs = 1_412_000L,
        )

        var uiState by mutableStateOf(
            NowPlayingUiState(
                snapshot = PlaybackSnapshot(
                    currentEpisode = episode,
                    status = PlaybackStatus.Playing,
                    positionMs = 1_412_000L,
                    durationMs = 4_920_000L,
                    playbackSpeed = 1.0f,
                    trimSilenceEnabled = false,
                    voiceBoostEnabled = false,
                ),
                stageMode = NowPlayingStageMode.Artwork,
            ),
        )

        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 1f) {
                val rootBackdrop = rememberLayerBackdrop()
                LiquidGlassMenuHost(backdrop = rootBackdrop) {
                    Box(modifier = Modifier.fillMaxSize().layerBackdrop(rootBackdrop)) {
                        NowPlayingSheetContent(
                            uiState = uiState,
                            onDismiss = {},
                            onSelectSpeed = { newSpeed ->
                                uiState = uiState.copy(
                                    snapshot = uiState.snapshot.copy(playbackSpeed = newSpeed),
                                )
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
                        )
                    }
                }
            }
        }

        // 1. Real Brink player untouched
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.waitForIdle()
        recordFrame(0.80, "key_01_player")

        // 2. Tap 3 dots -> Liquid Glass menu opens
        composeRule.onNodeWithContentDescription("Playback options").performClick()
        composeRule.mainClock.advanceTimeBy(280)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Playback Speed & Effects").assertIsDisplayed()
        recordFrame(0.80, "key_02_menu_open")

        // 3. Tap Playback Speed & Effects -> sheet slides in
        composeRule.onNodeWithText("Playback Speed & Effects").performClick()
        composeRule.mainClock.advanceTimeBy(90)
        composeRule.waitForIdle()
        recordFrame(0.16, "key_03_sheet_rising")

        composeRule.mainClock.advanceTimeBy(320)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_slider").assertIsDisplayed()
        recordFrame(0.80, "key_04_sheet_settled")

        // 4. Drag slider from 1x to 1.25x (clear Liquid Glass drag lens active + 1.25x pill synced)
        composeRule.onNodeWithTag("playback_effects_speed_slider").performTouchInput {
            val y = centerY
            val startX = width * 0.27f
            val endX = width * 0.43f
            down(Offset(startX, y))
            moveTo(Offset((startX + endX) / 2f, y))
            moveTo(Offset(endX, y))
        }
        composeRule.mainClock.advanceTimeBy(240)
        composeRule.waitForIdle()
        recordFrame(0.90, "key_05_slider_glass_drag")

        // Release drag
        composeRule.onNodeWithTag("playback_effects_speed_slider").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(220)
        composeRule.waitForIdle()
        recordFrame(0.45)

        // 5. Tap 1.5x preset and enable Voice Boost
        composeRule.onNodeWithText("1.5×").performClick()
        composeRule.mainClock.advanceTimeBy(240)
        composeRule.waitForIdle()
        recordFrame(0.45)

        composeRule.onNodeWithTag("playback_effects_voice_boost").performClick()
        composeRule.mainClock.advanceTimeBy(260)
        composeRule.waitForIdle()
        assertEquals(1.5f, uiState.snapshot.playbackSpeed, 0.01f)
        assertEquals(true, uiState.snapshot.voiceBoostEnabled)
        recordFrame(0.95, "key_06_preset_and_toggle")

        // 6. Close sheet -> back to clean player
        composeRule.onNodeWithContentDescription("Close playback effects").performClick()
        composeRule.mainClock.advanceTimeBy(320)
        composeRule.waitForIdle()
        recordFrame(0.60)

        if (captureVideo) {
            File(outDir, "manifest.txt").writeText(manifestLines.joinToString("\n") + "\n")
        }
    }
}
