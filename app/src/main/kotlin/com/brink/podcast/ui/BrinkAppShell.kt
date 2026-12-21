package com.brink.podcast.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.UserSettings
import com.brink.podcast.model.stablePodcastId
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.designsystem.components.prefetchArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.DockEnterTransition
import com.brink.podcast.ui.designsystem.liquid.DockExitTransition
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.home.HomeScreen
import com.brink.podcast.ui.library.EpisodeDetailScreen
import com.brink.podcast.ui.library.LibraryScreen
import com.brink.podcast.ui.library.PodcastDetailScreen
import com.brink.podcast.ui.nowplaying.NowPlayingSheet
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingViewModel
import dev.zacsweers.metrox.viewmodel.metroViewModel
import com.brink.podcast.ui.search.SearchScreen
import com.brink.podcast.ui.settings.SettingsScreen
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay

private val PrimaryDockTabs: List<LiquidTabItem<BrinkRoute>> = listOf(
    LiquidTabItem(
        route = BrinkRoute.Home,
        label = "Home",
        icon = Icons.Rounded.Home,
    ),
    LiquidTabItem(
        route = BrinkRoute.Library,
        label = "Library",
        icon = Icons.Rounded.LibraryMusic,
    ),
    LiquidTabItem(
        route = BrinkRoute.Settings,
        label = "Settings",
        icon = Icons.Rounded.Settings,
    ),
)

private val SearchDockTab = LiquidTabItem<BrinkRoute>(
    route = BrinkRoute.Search,
    label = "Search",
    icon = Icons.Rounded.Search,
)

private enum class TopLevelTab(val route: BrinkRoute) {
    Home(BrinkRoute.Home),
    Library(BrinkRoute.Library),
    Settings(BrinkRoute.Settings),
    Search(BrinkRoute.Search),
    ;

    companion object {
        fun fromRoute(route: BrinkRoute): TopLevelTab =
            entries.firstOrNull { it.route == route } ?: Home
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BrinkAppShell(
    playbackController: PodcastPlaybackController,
    userSettings: UserSettings,
) {
    val context = LocalContext.current
    val playbackSnapshotState = playbackController.snapshot.collectAsStateWithLifecycle()
    val hasNowPlaying by remember {
        derivedStateOf { playbackSnapshotState.value.currentEpisode != null }
    }
    val currentArtworkUrl by remember {
        derivedStateOf { playbackSnapshotState.value.currentEpisode?.effectiveArtworkUrl }
    }
    val nowPlayingViewModel: NowPlayingViewModel = metroViewModel()

    LaunchedEffect(currentArtworkUrl) {
        prefetchArtworkCanvasPalette(context = context, artworkUrl = currentArtworkUrl)
    }

    val homeBackStack = rememberNavBackStack(BrinkRoute.Home)
    val libraryBackStack = rememberNavBackStack(BrinkRoute.Library)
    val settingsBackStack = rememberNavBackStack(BrinkRoute.Settings)
    val searchBackStack = rememberNavBackStack(BrinkRoute.Search)

    var selectedTabKey by rememberSaveable { mutableStateOf(TopLevelTab.Home) }
    var dockMinimized by rememberSaveable { mutableStateOf(false) }
    var nowPlayingExpanded by rememberSaveable { mutableStateOf(false) }
    var scrollAccumulator by remember { mutableFloatStateOf(0f) }
    var isTabSwitch by remember { mutableStateOf(false) }
    var screenModalOverlayVisible by remember { mutableStateOf(false) }

    val selectedTab: BrinkRoute = selectedTabKey.route
    val activeBackStack: NavBackStack<NavKey> = resolveActiveBackStack(
        tab = selectedTabKey,
        homeBackStack = homeBackStack,
        libraryBackStack = libraryBackStack,
        settingsBackStack = settingsBackStack,
        searchBackStack = searchBackStack,
    )

    fun expandDock() {
        dockMinimized = false
        scrollAccumulator = 0f
    }

    fun selectTab(tab: BrinkRoute) {
        expandDock()
        val result = selectBrinkTab(selectedTabKey, tab, activeBackStack)
        isTabSwitch = result.isTabSwitch
        selectedTabKey = result.selectedTab
    }

    fun navigateTo(route: BrinkRoute) {
        expandDock()
        isTabSwitch = false
        if (activeBackStack.lastOrNull() != route) {
            activeBackStack.add(route)
        }
    }

    fun navigateBack() {
        val result = handleBrinkBack(selectedTabKey, activeBackStack)
        if (result != null) {
            isTabSwitch = result.isTabSwitch
            selectedTabKey = result.selectedTab
        }
    }

    BackHandler(enabled = nowPlayingExpanded) {
        nowPlayingExpanded = false
    }

    LaunchedEffect(nowPlayingExpanded) {
        if (!nowPlayingExpanded) {
            delay(450L)
            nowPlayingViewModel.setStageMode(NowPlayingStageMode.Artwork)
        }
    }

    val dockNestedScrollConnection = rememberDockNestedScrollConnection(
        getScrollAccumulator = { scrollAccumulator },
        setScrollAccumulator = { scrollAccumulator = it },
        isMinimized = { dockMinimized },
        isEnabled = { !screenModalOverlayVisible && !nowPlayingExpanded },
        onMinimize = { dockMinimized = true },
        onExpand = { dockMinimized = false },
    )

    val colors = LocalBrinkColors.current
    val canvasColorState = rememberUpdatedState(colors.bgCanvas)
    val contentBackdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasColorState.value)
            drawContent()
        },
    )
    val bottomPadding = rememberBottomDockPadding(
        hasNowPlaying = hasNowPlaying,
        dockMinimized = dockMinimized,
    )
    val showBottomScrim = shouldShowBottomScrim(activeBackStack.lastOrNull())

    SharedTransitionLayout(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas)
                .nestedScroll(dockNestedScrollConnection),
        ) {
            NavDisplay(
                backStack = activeBackStack,
                onBack = ::navigateBack,
                transitionSpec = { navForwardTransition(isTabSwitch) },
                popTransitionSpec = { navPopTransition(isTabSwitch) },
                predictivePopTransitionSpec = { navPopTransition(isTabSwitch) },
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bgCanvas)
                    .layerBackdrop(contentBackdrop),
                entryProvider = entryProvider {
                    entry<BrinkRoute.Home> {
                        HomeScreen(
                            onOpenPodcast = { podcastId ->
                                navigateTo(BrinkRoute.PodcastDetail(podcastId))
                            },
                            onOpenEpisode = { episodeId ->
                                navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            onOpenUpNext = {
                                selectTab(BrinkRoute.Library)
                            },
                            onOpenLibrary = { selectTab(BrinkRoute.Library) },
                            onOpenSearch = { selectTab(BrinkRoute.Search) },
                            bottomContentPadding = bottomPadding,
                        )
                    }

                    entry<BrinkRoute.Library> {
                        LibraryScreen(
                            onOpenPodcast = { podcastId ->
                                navigateTo(BrinkRoute.PodcastDetail(podcastId))
                            },
                            onOpenEpisode = { episodeId ->
                                navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            onOpenSearch = { selectTab(BrinkRoute.Search) },
                            bottomContentPadding = bottomPadding,
                        )
                    }

                    entry<BrinkRoute.Settings> {
                        SettingsScreen(bottomContentPadding = bottomPadding)
                    }

                    entry<BrinkRoute.Search> {
                        SearchScreen(
                            onOpenPodcast = { podcastId ->
                                navigateTo(BrinkRoute.PodcastDetail(podcastId))
                            },
                            onOpenDirectoryPodcast = { directoryPodcast, localId ->
                                navigateTo(directoryPodcast.toDetailRoute(localId))
                            },
                            onOpenEpisode = { episodeId ->
                                navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            bottomContentPadding = bottomPadding,
                        )
                    }

                    entry<BrinkRoute.PodcastDetail> { route ->
                        PodcastDetailScreen(
                            podcastId = route.podcastId,
                            feedUrl = route.feedUrl,
                            titleHint = route.titleHint,
                            authorHint = route.authorHint,
                            artworkUrlHint = route.artworkUrlHint,
                            onBack = ::navigateBack,
                            onOpenEpisode = { episodeId ->
                                navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            bottomContentPadding = bottomPadding,
                            onModalOverlayVisibilityChanged = { screenModalOverlayVisible = it },
                        )
                    }

                    entry<BrinkRoute.EpisodeDetail> { route ->
                        EpisodeDetailScreen(
                            episodeId = route.episodeId,
                            onBack = ::navigateBack,
                            onOpenPodcast = { podcastId ->
                                navigateTo(BrinkRoute.PodcastDetail(podcastId))
                            },
                            bottomContentPadding = bottomPadding,
                        )
                    }
                },
            )

            AnimatedVisibility(
                visible = !screenModalOverlayVisible || nowPlayingExpanded,
                enter = fadeIn(tween(durationMillis = 180)) +
                    slideInVertically(tween(durationMillis = 200)) { it / 3 },
                exit = fadeOut(tween(durationMillis = 120)) +
                    slideOutVertically(tween(durationMillis = 160)) { it / 3 },
                modifier = Modifier.fillMaxSize(),
            ) {
                BrinkBottomChromeAndPlayerOverlay(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    contentBackdrop = contentBackdrop,
                    bottomScrimColor = colors.bgCanvas,
                    showBottomScrim = showBottomScrim,
                    nowPlayingExpanded = nowPlayingExpanded,
                    dockMinimized = dockMinimized,
                    selectedTab = selectedTab,
                    playbackSnapshotProvider = { playbackSnapshotState.value },
                    onSelectTab = ::selectTab,
                    onExpandDock = ::expandDock,
                    onTogglePlayPause = playbackController::togglePlayPause,
                    onSkipForward = {
                        playbackController.skipForward(userSettings.skipForwardSeconds)
                    },
                    onSkipBackward = {
                        playbackController.skipBackward(userSettings.skipBackwardSeconds)
                    },
                    onExpandNowPlaying = {
                        nowPlayingViewModel.setStageMode(NowPlayingStageMode.Artwork)
                        nowPlayingExpanded = true
                    },
                    onDismissNowPlaying = {
                        nowPlayingExpanded = false
                    },
                    nowPlayingViewModel = nowPlayingViewModel,
                    onOpenPodcast = { podcastId ->
                        nowPlayingExpanded = false
                        navigateTo(BrinkRoute.PodcastDetail(podcastId))
                    },
                    onOpenEpisode = { episodeId ->
                        nowPlayingExpanded = false
                        navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BrinkBottomChromeAndPlayerOverlay(
    sharedTransitionScope: SharedTransitionScope,
    contentBackdrop: LayerBackdrop,
    bottomScrimColor: Color,
    showBottomScrim: Boolean,
    nowPlayingExpanded: Boolean,
    dockMinimized: Boolean,
    selectedTab: BrinkRoute,
    playbackSnapshotProvider: () -> PlaybackSnapshot,
    onSelectTab: (BrinkRoute) -> Unit,
    onExpandDock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSkipBackward: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    onDismissNowPlaying: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    nowPlayingViewModel: NowPlayingViewModel,
) {

    AnimatedContent(
        targetState = nowPlayingExpanded,
        transitionSpec = {
            if (targetState) {
                ContentTransform(
                    targetContentEnter = NowPlayingEnterTransition,
                    initialContentExit = DockExitTransition,
                    targetContentZIndex = 1f,
                    sizeTransform = null,
                )
            } else {
                ContentTransform(
                    targetContentEnter = DockEnterTransition,
                    initialContentExit = NowPlayingExitTransition,
                    targetContentZIndex = 0f,
                    sizeTransform = null,
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
        label = "nowPlayingSharedTransition",
    ) { expanded ->
        if (!expanded) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (showBottomScrim) {
                    LiquidBottomChromeScrim(color = bottomScrimColor)
                }
                BrinkBottomDockSlot(
                    contentBackdrop = contentBackdrop,
                    dockMinimized = dockMinimized,
                    selectedTab = selectedTab,
                    playbackSnapshotProvider = playbackSnapshotProvider,
                    onSelectTab = onSelectTab,
                    onExpandDock = onExpandDock,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipForward = onSkipForward,
                    onSkipBackward = onSkipBackward,
                    onOpenNowPlaying = onExpandNowPlaying,
                    sharedTransitionScope = sharedTransitionScope,
                    playerVisibilityScope = this@AnimatedContent,
                )
            }
        } else {
            NowPlayingSheet(
                onDismiss = onDismissNowPlaying,
                onOpenPodcast = onOpenPodcast,
                onOpenEpisode = onOpenEpisode,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = this@AnimatedContent,
                viewModel = nowPlayingViewModel,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BrinkBottomDockSlot(
    contentBackdrop: LayerBackdrop,
    dockMinimized: Boolean,
    selectedTab: BrinkRoute,
    playbackSnapshotProvider: () -> PlaybackSnapshot,
    onSelectTab: (BrinkRoute) -> Unit,
    onExpandDock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSkipBackward: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    playerVisibilityScope: AnimatedVisibilityScope,
) {
    LiquidBottomDock(
        backdrop = contentBackdrop,
        minimized = dockMinimized,
        primaryTabs = PrimaryDockTabs,
        searchTab = SearchDockTab,
        selectedRoute = selectedTab,
        snapshot = playbackSnapshotProvider(),
        onSelectRoute = onSelectTab,
        onExpandDock = onExpandDock,
        onTogglePlayPause = onTogglePlayPause,
        onSkipForward = onSkipForward,
        onSkipBackward = onSkipBackward,
        onOpenNowPlaying = onOpenNowPlaying,
        sharedTransitionScope = sharedTransitionScope,
        playerVisibilityScope = playerVisibilityScope,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
}

@Composable
private fun rememberDockNestedScrollConnection(
    getScrollAccumulator: () -> Float,
    setScrollAccumulator: (Float) -> Unit,
    isMinimized: () -> Boolean,
    isEnabled: () -> Boolean,
    onMinimize: () -> Unit,
    onExpand: () -> Unit,
): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (!isEnabled()) return Offset.Zero
            val dy = available.y
            if (dy < -2f) {
                val updated = (getScrollAccumulator() + dy).coerceAtLeast(-120f)
                setScrollAccumulator(updated)
                if (updated <= -110f && !isMinimized()) {
                    onMinimize()
                }
            } else if (dy > 2f) {
                val updated = (getScrollAccumulator() + dy).coerceAtMost(120f)
                setScrollAccumulator(updated)
                if (updated >= 84f && isMinimized()) {
                    onExpand()
                }
            }
            return Offset.Zero
        }
    }
}

private fun DirectoryPodcast.toDetailRoute(localId: String?): BrinkRoute.PodcastDetail =
    BrinkRoute.PodcastDetail(
        podcastId = localId ?: stablePodcastId(feedUrl),
        feedUrl = feedUrl,
        titleHint = title,
        authorHint = author,
        artworkUrlHint = artworkUrl,
    )

private fun navForwardTransition(isTabSwitch: Boolean): ContentTransform =
    if (isTabSwitch) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        (
            slideInHorizontally(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                initialOffsetX = { it },
            ) + fadeIn(tween(durationMillis = 200))
            ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                targetOffsetX = { -it / 4 },
            ) + fadeOut(tween(durationMillis = 260))
            )
    }

private fun navPopTransition(isTabSwitch: Boolean): ContentTransform =
    if (isTabSwitch) {
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        (
            slideInHorizontally(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                initialOffsetX = { -it / 4 },
            ) + fadeIn(tween(durationMillis = 200))
            ) togetherWith (
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                targetOffsetX = { it },
            ) + fadeOut(tween(durationMillis = 260))
            )
    }

@Composable
private fun rememberBottomDockPadding(
    hasNowPlaying: Boolean,
    dockMinimized: Boolean,
): PaddingValues {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(hasNowPlaying, dockMinimized, navBarBottom) {
        PaddingValues(
            bottom = navBarBottom + when {
                !hasNowPlaying -> 88.dp
                dockMinimized -> 92.dp
                else -> 148.dp
            },
        )
    }
}

private fun shouldShowBottomScrim(route: NavKey?): Boolean =
    route !is BrinkRoute.PodcastDetail && route !is BrinkRoute.EpisodeDetail

private data class TabTransitionResult(
    val selectedTab: TopLevelTab,
    val isTabSwitch: Boolean,
)

private fun resolveActiveBackStack(
    tab: TopLevelTab,
    homeBackStack: NavBackStack<NavKey>,
    libraryBackStack: NavBackStack<NavKey>,
    settingsBackStack: NavBackStack<NavKey>,
    searchBackStack: NavBackStack<NavKey>,
): NavBackStack<NavKey> = when (tab) {
    TopLevelTab.Home -> homeBackStack
    TopLevelTab.Library -> libraryBackStack
    TopLevelTab.Settings -> settingsBackStack
    TopLevelTab.Search -> searchBackStack
}

private fun selectBrinkTab(
    currentTab: TopLevelTab,
    targetRoute: BrinkRoute,
    activeBackStack: NavBackStack<NavKey>,
): TabTransitionResult {
    val target = TopLevelTab.fromRoute(targetRoute)
    return if (currentTab == target) {
        while (activeBackStack.size > 1) {
            activeBackStack.removeAt(activeBackStack.lastIndex)
        }
        TabTransitionResult(selectedTab = currentTab, isTabSwitch = false)
    } else {
        TabTransitionResult(selectedTab = target, isTabSwitch = true)
    }
}

private fun handleBrinkBack(
    currentTab: TopLevelTab,
    activeBackStack: NavBackStack<NavKey>,
): TabTransitionResult? = when {
    activeBackStack.size > 1 -> {
        activeBackStack.removeAt(activeBackStack.lastIndex)
        TabTransitionResult(selectedTab = currentTab, isTabSwitch = false)
    }
    currentTab != TopLevelTab.Home -> TabTransitionResult(selectedTab = TopLevelTab.Home, isTabSwitch = true)
    else -> null
}
