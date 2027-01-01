package com.brink.podcast.ui.nowplaying

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassModalSheet
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetCloseButton
import com.brink.podcast.ui.designsystem.theme.BrinkAccent
import com.brink.podcast.ui.designsystem.theme.BrinkAccentDeep
import com.brink.podcast.ui.designsystem.theme.BrinkDarkGlassBase
import com.brink.podcast.ui.designsystem.theme.BrinkLightGlassBase
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboGif
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Assert.assertEquals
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
class PlaybackEffectsVisualTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun speedMathHelpersSnapAndFormatAccurately() {
        assertEquals("0.75×", formatFixedSpeedReadout(0.50f))
        assertEquals("0.95×", formatFixedSpeedReadout(0.95f))
        assertEquals("1.00×", formatFixedSpeedReadout(1.0f))
        assertEquals("2.00×", formatFixedSpeedReadout(2.50f))

        assertEquals(0.75f, snapSpeed(0.72f), 0.0001f)
        assertEquals(0.95f, snapSpeed(0.96f), 0.0001f)
        assertEquals(1.00f, snapSpeed(0.98f), 0.0001f)
        assertEquals(2.00f, snapSpeed(2.40f), 0.0001f)

        assertEquals(0.0f, speedToFraction(0.75f), 0.0001f)
        assertEquals(0.2f, speedToFraction(1.00f), 0.0001f)
        assertEquals(0.6f, speedToFraction(1.50f), 0.0001f)
        assertEquals(1.0f, speedToFraction(2.00f), 0.0001f)

        assertEquals(0f, computeSliderTrackInsetPx(0f, 6f), 0.0001f)
        val inset = computeSliderTrackInsetPx(360f, 6f)
        assertEquals((360f - 30f) / 12f, inset, 0.001f)
    }

    @Test
    fun playbackEffectsStaticStatesAndThemeVariantsRenderCleanly() {
        var currentSpeed by mutableFloatStateOf(0.95f)
        var lightArtwork by mutableStateOf(false)
        var trimSilence by mutableStateOf(false)
        var voiceBoost by mutableStateOf(false)

        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.85f) {
                PlaybackEffectsModalPreviewHost(
                    speed = currentSpeed,
                    lightArtwork = lightArtwork,
                    frostedLightSurface = true,
                    trimSilence = trimSilence,
                    voiceBoost = voiceBoost,
                    onSelectSpeed = { currentSpeed = it },
                    onToggleTrimSilence = { trimSilence = !trimSilence },
                    onToggleVoiceBoost = { voiceBoost = !voiceBoost },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("0.95×")

        if (shouldRecordReviewSnapshots()) {
            File(REVIEW_SNAPSHOT_DIR).mkdirs()
            captureReviewFrame("playback_effects_dark_art_095.png")

            currentSpeed = 1.00f
            composeRule.waitForIdle()
            captureReviewFrame("playback_effects_dark_art_100.png")

            currentSpeed = 1.50f
            trimSilence = true
            composeRule.waitForIdle()
            captureReviewFrame("playback_effects_dark_art_150.png")

            currentSpeed = 0.75f
            trimSilence = false
            composeRule.waitForIdle()
            captureReviewFrame("playback_effects_dark_art_075.png")

            currentSpeed = 2.00f
            composeRule.waitForIdle()
            captureReviewFrame("playback_effects_dark_art_200.png")

            lightArtwork = true
            currentSpeed = 1.25f
            composeRule.waitForIdle()
            captureReviewFrame("playback_effects_light_art_125.png")
        }
    }

    @Test
    fun playbackEffectsDarkStageVariantRendersCleanly() {
        var currentSpeed by mutableFloatStateOf(1.25f)
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.85f) {
                PlaybackEffectsModalPreviewHost(
                    speed = currentSpeed,
                    lightArtwork = false,
                    frostedLightSurface = false,
                    trimSilence = true,
                    voiceBoost = false,
                    onSelectSpeed = { currentSpeed = it },
                    onToggleTrimSilence = {},
                    onToggleVoiceBoost = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertIsDisplayed()
            .assertContentDescriptionEquals("1.25×")

        if (shouldRecordReviewSnapshots()) {
            File(REVIEW_SNAPSHOT_DIR).mkdirs()
            captureReviewFrame("playback_effects_dark_stage_125.png")
        }
    }

    @Test
    fun speedIncrementAndDecrementAnimationsRollCleanlyAcrossFrames() {
        var currentSpeed by mutableFloatStateOf(0.95f)
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.85f) {
                PlaybackEffectsModalPreviewHost(
                    speed = currentSpeed,
                    lightArtwork = false,
                    frostedLightSurface = true,
                    trimSilence = false,
                    voiceBoost = false,
                    onSelectSpeed = { currentSpeed = it },
                    onToggleTrimSilence = {},
                    onToggleVoiceBoost = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertContentDescriptionEquals("0.95×")

        val recordReview = shouldRecordReviewSnapshots()
        if (recordReview) {
            File(REVIEW_SNAPSHOT_DIR).mkdirs()
            composeRule.onRoot().captureRoboGif(
                composeRule = composeRule,
                filePath = "$REVIEW_SNAPSHOT_DIR/speed_increment_095_to_100.gif",
                roborazziOptions = ReviewCaptureOptions,
            ) {
                composeRule.mainClock.autoAdvance = false
                captureReviewFrame("speed_inc_t000_095.png")
                composeRule.runOnIdle { currentSpeed = 1.00f }
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(45L)
                captureReviewFrame("speed_inc_t045.png")
                composeRule.mainClock.advanceTimeBy(45L)
                captureReviewFrame("speed_inc_t090.png")
                composeRule.mainClock.advanceTimeBy(50L)
                captureReviewFrame("speed_inc_t140.png")
                composeRule.mainClock.advanceTimeBy(100L)
                captureReviewFrame("speed_inc_t240_100.png")
                composeRule.mainClock.autoAdvance = true
                composeRule.waitForIdle()
            }

            composeRule.onRoot().captureRoboGif(
                composeRule = composeRule,
                filePath = "$REVIEW_SNAPSHOT_DIR/speed_decrement_100_to_095.gif",
                roborazziOptions = ReviewCaptureOptions,
            ) {
                composeRule.mainClock.autoAdvance = false
                captureReviewFrame("speed_dec_t000_100.png")
                composeRule.runOnIdle { currentSpeed = 0.95f }
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.mainClock.advanceTimeBy(45L)
                captureReviewFrame("speed_dec_t045.png")
                composeRule.mainClock.advanceTimeBy(45L)
                captureReviewFrame("speed_dec_t090.png")
                composeRule.mainClock.advanceTimeBy(50L)
                captureReviewFrame("speed_dec_t140.png")
                composeRule.mainClock.advanceTimeBy(100L)
                captureReviewFrame("speed_dec_t240_095.png")
                composeRule.mainClock.autoAdvance = true
                composeRule.waitForIdle()
            }
        } else {
            composeRule.onNodeWithText("1×").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("playback_effects_speed_readout")
                .assertContentDescriptionEquals("1.00×")

            composeRule.onNodeWithText("1.5×").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("playback_effects_speed_readout")
                .assertContentDescriptionEquals("1.50×")
        }
    }

    @Test
    fun speedSliderFastDragAndPresetVideoCapturesSmoothly() {
        var currentSpeed by mutableFloatStateOf(1.00f)
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.85f) {
                PlaybackEffectsModalPreviewHost(
                    speed = currentSpeed,
                    lightArtwork = false,
                    frostedLightSurface = true,
                    trimSilence = false,
                    voiceBoost = false,
                    onSelectSpeed = { currentSpeed = it },
                    onToggleTrimSilence = {},
                    onToggleVoiceBoost = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("playback_effects_speed_readout")
            .assertContentDescriptionEquals("1.00×")

        val sliderNode = composeRule.onNodeWithTag("playback_effects_speed_slider")
        val bounds = sliderNode.fetchSemanticsNode().boundsInRoot
        val centerY = bounds.height / 2f
        val xFor100 = bounds.width * 0.26f
        val xFor175 = bounds.width * 0.74f
        val xFor125 = bounds.width * 0.42f

        if (!shouldRecordReviewSnapshots()) {
            sliderNode.performTouchInput {
                down(Offset(xFor100, centerY))
                moveTo(Offset((xFor100 + xFor175) / 2f, centerY))
                moveTo(Offset(xFor175, centerY))
                up()
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("playback_effects_speed_readout")
                .assertContentDescriptionEquals("1.75×")

            composeRule.onNodeWithText("1.25×").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("playback_effects_speed_readout")
                .assertContentDescriptionEquals("1.25×")
            return
        }

        recordFastDragAndPresetSequence(
            sliderNode = sliderNode,
            xFor100 = xFor100,
            xFor175 = xFor175,
            xFor125 = xFor125,
            centerY = centerY,
        )
    }

    private fun recordFastDragAndPresetSequence(
        sliderNode: androidx.compose.ui.test.SemanticsNodeInteraction,
        xFor100: Float,
        xFor175: Float,
        xFor125: Float,
        centerY: Float,
    ) {
        File("$REVIEW_SNAPSHOT_DIR/fast_drag_frames").mkdirs()
        var frameIdx = 0
        fun recordFrame(alias: String? = null) {
            captureReviewFrame("fast_drag_frames/frame_%03d.png".format(frameIdx++))
            if (alias != null) {
                captureReviewFrame(alias)
            }
        }

        composeRule.mainClock.autoAdvance = false
        repeat(8) {
            recordFrame(if (it == 0) "drag_rest_100.png" else null)
            composeRule.mainClock.advanceTimeBy(33L)
        }

        sliderNode.performTouchInput { down(Offset(xFor100, centerY)) }
        advanceAndRecordFrames(
            count = 2,
            aliases = mapOf(1 to "drag_grab_100.png"),
            recordFrame = ::recordFrame,
        )
        recordSliderDragSteps(
            sliderNode = sliderNode,
            startX = xFor100,
            endX = xFor175,
            centerY = centerY,
            steps = 12,
            aliases = mapOf(
                2 to "drag_fast_t15.png",
                6 to "drag_fast_t50.png",
                10 to "drag_fast_t85.png",
                12 to "drag_fast_end_175.png",
            ),
            recordFrame = ::recordFrame,
        )
        sliderNode.performTouchInput { up() }
        advanceAndRecordFrames(
            count = 12,
            aliases = mapOf(6 to "drag_settled_175.png"),
            recordFrame = ::recordFrame,
        )

        sliderNode.performTouchInput { down(Offset(xFor175, centerY)) }
        advanceAndRecordFrames(count = 1, recordFrame = ::recordFrame)
        recordSliderDragSteps(
            sliderNode = sliderNode,
            startX = xFor175,
            endX = xFor125,
            centerY = centerY,
            steps = 10,
            recordFrame = ::recordFrame,
        )
        sliderNode.performTouchInput { up() }
        advanceAndRecordFrames(count = 10, recordFrame = ::recordFrame)

        recordPresetTapSequence(
            label = "1.75×",
            aliases = mapOf(4 to "preset_tap_mid_to_175.png"),
            recordFrame = ::recordFrame,
        )
        recordPresetTapSequence(
            label = "1.5×",
            aliases = mapOf(
                2 to "preset_tap_7to5_t066.png",
                3 to "preset_tap_7to5_t100.png",
                5 to "preset_tap_7to5_t165.png",
                8 to "preset_tap_7to5_t264.png",
                14 to "preset_tap_7to5_settled.png",
            ),
            recordFrame = ::recordFrame,
        )
        recordPresetTapSequence(
            label = "2×",
            aliases = mapOf(
                1 to "preset_tap_to_200_t066.png",
                3 to "preset_tap_to_200_t100.png",
                5 to "preset_tap_mid_to_200.png",
            ),
            recordFrame = ::recordFrame,
        )
        recordPresetTapSequence(label = "1×", recordFrame = ::recordFrame)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    private fun recordSliderDragSteps(
        sliderNode: androidx.compose.ui.test.SemanticsNodeInteraction,
        startX: Float,
        endX: Float,
        centerY: Float,
        steps: Int,
        aliases: Map<Int, String> = emptyMap(),
        recordFrame: (String?) -> Unit,
    ) {
        for (step in 1..steps) {
            val t = step.toFloat() / steps.toFloat()
            val x = startX + (endX - startX) * t
            sliderNode.performTouchInput { moveTo(Offset(x, centerY)) }
            composeRule.mainClock.advanceTimeBy(28L)
            recordFrame(aliases[step])
        }
    }

    private fun recordPresetTapSequence(
        label: String,
        frameCount: Int = 20,
        aliases: Map<Int, String> = emptyMap(),
        recordFrame: (String?) -> Unit,
    ) {
        composeRule.onNodeWithText(label).performClick()
        advanceAndRecordFrames(
            count = frameCount,
            aliases = aliases,
            recordFrame = recordFrame,
        )
    }

    private fun advanceAndRecordFrames(
        count: Int,
        aliases: Map<Int, String> = emptyMap(),
        recordFrame: (String?) -> Unit,
    ) {
        repeat(count) { idx ->
            composeRule.mainClock.advanceTimeBy(33L)
            recordFrame(aliases[idx])
        }
    }

    private fun captureReviewFrame(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$REVIEW_SNAPSHOT_DIR/$fileName",
            roborazziOptions = ReviewCaptureOptions,
        )
    }

    private fun shouldRecordReviewSnapshots(): Boolean =
        System.getenv(REVIEW_CAPTURE_ENV) == "1"

    private companion object {
        const val REVIEW_CAPTURE_ENV = "BRINK_RECORD_REVIEW_SNAPSHOTS"
        const val REVIEW_SNAPSHOT_DIR = "build/verification/playback_effects"

        @OptIn(ExperimentalRoborazziApi::class)
        val ReviewCaptureOptions = RoborazziOptions(
            taskType = RoborazziTaskType.Record,
        )
    }
}

@Composable
private fun PlaybackEffectsModalPreviewHost(
    speed: Float,
    lightArtwork: Boolean,
    frostedLightSurface: Boolean,
    trimSilence: Boolean,
    voiceBoost: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleTrimSilence: () -> Unit,
    onToggleVoiceBoost: () -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val backgroundBrush = if (lightArtwork) {
        Brush.verticalGradient(
            colors = listOf(BrinkLightGlassBase, Color.White, BrinkAccent.copy(alpha = 0.25f)),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(BrinkDarkGlassBase, BrinkAccentDeep, BrinkDarkGlassBase),
        )
    }
    val palette = ArtworkCanvasPalette(
        topColor = if (lightArtwork) BrinkLightGlassBase else BrinkDarkGlassBase,
        bottomColor = if (lightArtwork) BrinkLightGlassBase else BrinkDarkGlassBase,
        playAccentColor = if (lightArtwork) BrinkAccentDeep else BrinkAccent,
        isLightCanvas = lightArtwork,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(backgroundBrush),
        )
        if (frostedLightSurface) {
            PlaybackEffectsModalView(
                backdrop = backdrop,
                palette = palette,
                speed = speed,
                trimSilence = trimSilence,
                voiceBoost = voiceBoost,
                onSelectSpeed = onSelectSpeed,
                onToggleTrimSilence = onToggleTrimSilence,
                onToggleVoiceBoost = onToggleVoiceBoost,
                onClose = {},
                visible = true,
            )
        } else {
            LiquidGlassModalSheet(
                backdrop = backdrop,
                tintColor = palette.topColor,
                isLightArtwork = palette.isLightCanvas,
                title = "Playback Effects",
                onDismiss = {},
                visible = true,
                floatingInset = true,
                frostedLightSurface = false,
                contentHorizontalPadding = 18.dp,
                headerTrailing = {
                    LiquidSheetCloseButton(
                        contentDescription = "Close playback effects",
                        onClick = {},
                    )
                },
            ) {
                PlaybackEffectsStage(
                    speed = speed,
                    trimSilence = trimSilence,
                    voiceBoost = voiceBoost,
                    onSelectSpeed = onSelectSpeed,
                    onToggleTrimSilence = onToggleTrimSilence,
                    onToggleVoiceBoost = onToggleVoiceBoost,
                )
            }
        }
    }
}
