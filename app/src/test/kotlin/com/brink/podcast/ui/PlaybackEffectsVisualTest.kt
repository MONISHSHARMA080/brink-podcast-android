package com.brink.podcast.ui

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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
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

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun playbackEffectsFlowOpensSheetDragsSliderAndTogglesEffects() {
        val episode = Episode(
            id = "ep-decoder-jensen",
            podcastId = "pod-decoder",
            podcastTitle = "Decoder with Nilay Patel",
            title = "NVIDIA CEO Jensen Huang on AI Infrastructure",
            description = "Deep dive into accelerated computing and custom silicon.",
            audioUrl = "https://example.com/decoder.mp3",
            artworkUrl = "",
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

        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Playback options").performClick()
        composeRule.mainClock.advanceTimeBy(280)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Playback Speed & Effects").assertIsDisplayed()

        composeRule.onNodeWithText("Playback Speed & Effects").performClick()
        composeRule.mainClock.advanceTimeBy(360)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_slider").assertIsDisplayed()
        assertEquals(NowPlayingStageMode.PlaybackEffects, uiState.stageMode)

        composeRule.onNodeWithTag("playback_effects_speed_slider").performTouchInput {
            val y = centerY
            val startX = width * 0.27f
            val endX = width * 0.43f
            down(Offset(startX, y))
            moveTo(Offset((startX + endX) / 2f, y))
            moveTo(Offset(endX, y))
            up()
        }
        composeRule.mainClock.advanceTimeBy(240)
        composeRule.waitForIdle()
        assertEquals(1.25f, uiState.snapshot.playbackSpeed, 0.05f)

        composeRule.onNodeWithText("1.5×").performClick()
        composeRule.onNodeWithTag("playback_effects_voice_boost").performClick()
        composeRule.mainClock.advanceTimeBy(260)
        composeRule.waitForIdle()
        assertEquals(1.5f, uiState.snapshot.playbackSpeed, 0.01f)
        assertEquals(true, uiState.snapshot.voiceBoostEnabled)

        composeRule.onNodeWithContentDescription("Close playback effects").performClick()
        composeRule.mainClock.advanceTimeBy(320)
        composeRule.waitForIdle()
        assertEquals(NowPlayingStageMode.Artwork, uiState.stageMode)
    }
}
