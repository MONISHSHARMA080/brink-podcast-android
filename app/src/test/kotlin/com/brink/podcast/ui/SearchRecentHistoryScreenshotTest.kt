package com.brink.podcast.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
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
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.ThemeMode
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.theme.BrinkTheme
import com.brink.podcast.ui.search.SearchScreenContent
import com.brink.podcast.ui.search.SearchUiState
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [32], qualifiers = "w412dp-h915dp-xxhdpi")
class SearchRecentHistoryScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun captureSnapshot(fileName: String) {
        composeRule.activity.window.decorView.captureRoboImage(
            filePath = "$RECENT_SNAPSHOT_DIR/$fileName",
            roborazziOptions = RecentSnapshotOptions,
        )
    }

    @Test
    fun captureSearchRecentHistoryDark() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Dark, glassiness = 0.65f) {
                SearchRecentHistoryPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_search_recent_dark.png")
    }

    @Test
    fun captureSearchRecentHistoryLight() {
        composeRule.setContent {
            BrinkTheme(themeMode = ThemeMode.Light, glassiness = 0.65f) {
                SearchRecentHistoryPreview()
            }
        }
        composeRule.waitForIdle()
        captureSnapshot("brink_search_recent_light.png")
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SearchRecentHistoryPreview() {
    val searchState = SearchUiState(
        query = "",
        recentSearches = listOf(
            "Decoder with Nilay Patel",
            "99% Invisible",
            "Acquired NVIDIA",
            "Hard Fork AI",
            "The Vergecast",
        ),
    )
    val backdrop = rememberLayerBackdrop()
    val primaryTabs = listOf(
        LiquidTabItem<BrinkRoute>(BrinkRoute.Home, "Home", Icons.Rounded.Home),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Library, "Library", Icons.Rounded.LibraryMusic),
        LiquidTabItem<BrinkRoute>(BrinkRoute.Settings, "Settings", Icons.Rounded.Settings),
    )
    val searchTab = LiquidTabItem<BrinkRoute>(BrinkRoute.Search, "Search", Icons.Rounded.Search)

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            SearchScreenContent(
                uiState = searchState,
                onQueryChange = {},
                onSubmitQuery = {},
                onOpenPodcast = {},
                onOpenDirectoryPodcast = { _, _ -> },
                onOpenEpisode = {},
                onPlayEpisode = {},
                onSubscribe = {},
                onDismissBanner = {},
                initialSearchFocused = true,
                bottomContentPadding = PaddingValues(bottom = 112.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop),
            )

            LiquidBottomChromeScrim(
                modifier = Modifier.align(Alignment.BottomCenter),
            )

            AnimatedVisibility(
                visible = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            ) {
                LiquidBottomDock(
                    backdrop = backdrop,
                    minimized = false,
                    primaryTabs = primaryTabs,
                    searchTab = searchTab,
                    selectedRoute = BrinkRoute.Search,
                    snapshot = PlaybackSnapshot(),
                    onSelectRoute = {},
                    onExpandDock = {},
                    onTogglePlayPause = {},
                    onSkipForward = {},
                    onSkipBackward = {},
                    onOpenNowPlaying = {},
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerVisibilityScope = this@AnimatedVisibility,
                )
            }
        }
    }
}

private const val RECENT_SNAPSHOT_DIR = "src/test/snapshots"
private val RecentSnapshotOptions = RoborazziOptions(
    compareOptions = RoborazziOptions.CompareOptions(
        changeThreshold = 0.003f,
    ),
)
