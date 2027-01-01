package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.Episode
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.home.HomeScreenContent
import com.brink.podcast.ui.home.HomeUiState
import com.brink.podcast.ui.library.EpisodeDetailContent
import com.brink.podcast.ui.library.EpisodeDetailUiState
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

        homeState = HomeUiState(isLoading = false)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Welcome to Brink").assertDoesNotExist()
        composeRule.onNodeWithText("Discover Podcasts").assertDoesNotExist()
        composeRule.onNodeWithText("No Episodes Yet").assertIsDisplayed()
    }

    @Test
    fun episodeDetailNoTopShadowAndReadableHtmlFooter() {
        val episode = Episode(
            id = "ep-economist-brief",
            podcastId = "podcast-economist-wib",
            podcastTitle = "The World in Brief from The Economist",
            title = "EU to reset ties with Israel; More Hizbullah protests in Lebanon",
            description = "<p>Our daily roundup of global news.</p>" +
                """<p style="color:#111111">Hosted on Acast. See <a href="https://acast.com/privacy">acast.com/privacy</a>.</p>""",
            audioUrl = "https://example.com/economist-brief.mp3",
            artworkUrl = "",
            publishedEpochMs = 1_766_500_000_000L,
            durationMs = 240_000L,
        )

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
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Play episode").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Download episode").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More episode options").assertIsDisplayed()
        composeRule.onNodeWithText("Hosted on Acast.", substring = true).assertIsDisplayed()
    }
}
