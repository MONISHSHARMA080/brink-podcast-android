package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.brink.podcast.model.Episode
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.home.ContinueListeningSection
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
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
@Config(sdk = [32], qualifiers = "w412dp-h520dp-xxhdpi")
class ContinueListeningScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun stageAndPreload(resourcePath: String): String {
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

    private fun sampleContinueEpisodes(): List<Episode> {
        return listOf(
            Episode(
                id = "ep-decoder",
                podcastId = "podcast-decoder",
                podcastTitle = "Decoder with Nilay Patel",
                title = "Jensen Huang is out. What did China want from him?",
                description = "Nilay Patel unpacks export controls and AI compute demand.",
                audioUrl = "https://example.com/decoder.mp3",
                artworkUrl = "",
                durationMs = 1_824_000L,
                positionMs = 959_000L,
            ),
            Episode(
                id = "ep-unhedged",
                podcastId = "podcast-unhedged",
                podcastTitle = "Unhedged",
                title = "Do dead robots bounce?",
                description = "Rob Armstrong and Katie Martin unpack markets and rates.",
                audioUrl = "https://example.com/unhedged.mp3",
                artworkUrl = "",
                durationMs = 1_255_000L,
                positionMs = 522_000L,
            ),
            Episode(
                id = "ep-99pi",
                podcastId = "podcast-99pi",
                podcastTitle = "99% Invisible",
                title = "The Sound of Glass & Concrete in Modern Transit Hubs",
                description = "How acoustic architects tune public transit hubs.",
                audioUrl = "https://example.com/99pi.mp3",
                artworkUrl = "",
                durationMs = 2_640_000L,
                positionMs = 1_920_000L,
            ),
        )
    }

    private fun settle() {
        repeat(6) {
            composeRule.waitForIdle()
            Thread.sleep(150L)
            composeRule.mainClock.advanceTimeBy(250L)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun captureContinueListeningColumnDark() {
        val episodes = sampleContinueEpisodes()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                ContinueListeningPreviewHost(episodes)
            }
        }
        settle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$CL_SNAPSHOT_DIR/brink_continue_listening_dark.png",
            roborazziOptions = ClSnapshotOptions,
        )
    }

    @Test
    fun captureContinueListeningColumnLight() {
        val episodes = sampleContinueEpisodes()
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                ContinueListeningPreviewHost(episodes)
            }
        }
        settle()
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$CL_SNAPSHOT_DIR/brink_continue_listening_light.png",
            roborazziOptions = ClSnapshotOptions,
        )
    }
}

@Composable
private fun ContinueListeningPreviewHost(episodes: List<Episode>) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas)
            .padding(vertical = 20.dp),
    ) {
        ContinueListeningSection(
            episodes = episodes,
            onOpenEpisode = {},
            onPlayEpisode = {},
            onOpenLibrary = {},
        )
    }
}

private const val CL_SNAPSHOT_DIR = "src/test/snapshots"
private val ClSnapshotOptions = RoborazziOptions(
    compareOptions = RoborazziOptions.CompareOptions(
        changeThreshold = 0.003f,
    ),
)
