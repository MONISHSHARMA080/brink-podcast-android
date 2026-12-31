package com.brink.podcast.ui.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class OnboardingSetupVisualTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onboardingSetupStepRendersOrbitingShowsCleanly() {
        val sampleShows = listOf(
            OnboardingShow(
                id = "acq",
                title = "Acquired",
                author = "Ben Gilbert & David Rosenthal",
                feedUrl = "https://feeds.transistor.fm/acquired",
                topicId = "business",
            ),
            OnboardingShow(
                id = "acq2",
                title = "ACQ2",
                author = "Ben Gilbert & David Rosenthal",
                feedUrl = "https://feeds.transistor.fm/acq2",
                topicId = "business",
            ),
            OnboardingShow(
                id = "hardfork",
                title = "Hard Fork",
                author = "The New York Times",
                feedUrl = "https://feeds.simplecast.com/l2i9YnTd",
                topicId = "tech",
            ),
            OnboardingShow(
                id = "waveform",
                title = "Waveform",
                author = "Vox Media Podcast Network",
                feedUrl = "https://feeds.megaphone.fm/waveform",
                topicId = "tech",
            ),
            OnboardingShow(
                id = "tc",
                title = "Industry News",
                author = "TechCrunch",
                feedUrl = "https://feeds.megaphone.fm/techcrunch",
                topicId = "tech",
            ),
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                OnboardingSetupStep(shows = sampleShows)
            }
        }
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Setting up your podcasts").assertIsDisplayed()
        composeRule.onNodeWithText("Building your feed...").assertIsDisplayed()
        captureSnapshot("brink_onboarding_setup_dark.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureSnapshot(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$SNAPSHOT_DIR/$fileName",
            roborazziOptions = RoborazziOptions(
                taskType = RoborazziTaskType.Record,
            ),
        )
    }

    companion object {
        private const val SNAPSHOT_DIR = "build/outputs/roborazzi/snapshots"
    }
}
