package com.brink.podcast.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import com.brink.podcast.ui.designsystem.liquid.LocalAdaptiveBottomScrimSetter
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.animateColorAsState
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
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.liquid.MiniPlayerEnterTransition
import com.brink.podcast.ui.designsystem.liquid.MiniPlayerExitTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.home.HomeScreen
import com.brink.podcast.ui.library.EpisodeDetailScreen
import com.brink.podcast.ui.library.LibraryScreen
import com.brink.podcast.ui.library.PodcastDetailScreen
import com.brink.podcast.ui.nowplaying.NowPlayingSheet
import com.brink.podcast.ui.search.SearchScreen
import com.brink.podcast.ui.settings.SettingsScreen
import com.brink.podcast.ui.upnext.UpNextScreen
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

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
        route = BrinkRoute.UpNext,
        label = "Up Next",
        icon = Icons.AutoMirrored.Rounded.QueueMusic,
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
    UpNext(BrinkRoute.UpNext),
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
    val playbackSnapshot by playbackController.snapshot.collectAsStateWithLifecycle()

    val homeBackStack = rememberNavBackStack(BrinkRoute.Home)
    val libraryBackStack = rememberNavBackStack(BrinkRoute.Library)
    val upNextBackStack = rememberNavBackStack(BrinkRoute.UpNext)
    val settingsBackStack = rememberNavBackStack(BrinkRoute.Settings)
    val searchBackStack = rememberNavBackStack(BrinkRoute.Search)

    var selectedTabKey by rememberSaveable { mutableStateOf(TopLevelTab.Home) }
    var dockMinimized by rememberSaveable { mutableStateOf(false) }
    var nowPlayingExpanded by rememberSaveable { mutableStateOf(false) }
    var scrollAccumulator by remember { mutableFloatStateOf(0f) }
    var isTabSwitch by remember { mutableStateOf(false) }

    val selectedTab: BrinkRoute = selectedTabKey.route
    val activeBackStack: NavBackStack<NavKey> = when (selectedTabKey) {
        TopLevelTab.Home -> homeBackStack
        TopLevelTab.Library -> libraryBackStack
        TopLevelTab.UpNext -> upNextBackStack
        TopLevelTab.Settings -> settingsBackStack
        TopLevelTab.Search -> searchBackStack
    }

    fun expandDock() {
        dockMinimized = false
        scrollAccumulator = 0f
    }

    fun selectTab(tab: BrinkRoute) {
        expandDock()
        val target = TopLevelTab.fromRoute(tab)
        if (selectedTabKey == target) {
            isTabSwitch = false
            while (activeBackStack.size > 1) {
                activeBackStack.removeAt(activeBackStack.lastIndex)
            }
        } else {
            isTabSwitch = true
            selectedTabKey = target
        }
    }

    fun navigateTo(route: BrinkRoute) {
        expandDock()
        isTabSwitch = false
        if (activeBackStack.lastOrNull() != route) {
            activeBackStack.add(route)
        }
    }

    fun navigateBack() {
        if (activeBackStack.size > 1) {
            isTabSwitch = false
            activeBackStack.removeAt(activeBackStack.lastIndex)
        } else if (selectedTabKey != TopLevelTab.Home) {
            isTabSwitch = true
            selectedTabKey = TopLevelTab.Home
        }
    }

    BackHandler(enabled = nowPlayingExpanded) {
        nowPlayingExpanded = false
    }

    val dockNestedScrollConnection = rememberDockNestedScrollConnection(
        getScrollAccumulator = { scrollAccumulator },
        setScrollAccumulator = { scrollAccumulator = it },
        isMinimized = { dockMinimized },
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
    val bottomPadding = computeBottomPadding(
        hasNowPlaying = playbackSnapshot.currentEpisode != null,
        dockMinimized = dockMinimized,
    )
    val bottomScrimState = rememberAdaptiveBottomScrimState(
        currentRoute = activeBackStack.lastOrNull(),
        defaultCanvasColor = colors.bgCanvas,
    )

    CompositionLocalProvider(
        LocalAdaptiveBottomScrimSetter provides bottomScrimState.setAdaptiveColor,
    ) {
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
                            onOpenUpNext = { selectTab(BrinkRoute.UpNext) },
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

                    entry<BrinkRoute.UpNext> {
                        UpNextScreen(
                            onOpenEpisode = { episodeId ->
                                navigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            onOpenNowPlaying = { nowPlayingExpanded = true },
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

            BrinkBottomChromeAndPlayerOverlay(
                sharedTransitionScope = this@SharedTransitionLayout,
                contentBackdrop = contentBackdrop,
                bottomScrimColor = bottomScrimState.color,
                showBottomScrim = bottomScrimState.visible,
                nowPlayingExpanded = nowPlayingExpanded,
                dockMinimized = dockMinimized,
                selectedTab = selectedTab,
                playbackSnapshot = playbackSnapshot,
                onSelectTab = ::selectTab,
                onExpandDock = ::expandDock,
                onTogglePlayPause = playbackController::togglePlayPause,
                onSkipForward = {
                    playbackController.skipForward(userSettings.skipForwardSeconds)
                },
                onSkipBackward = {
                    playbackController.skipBackward(userSettings.skipBackwardSeconds)
                },
                onExpandNowPlaying = { nowPlayingExpanded = true },
                onDismissNowPlaying = { nowPlayingExpanded = false },
                onOpenPodcast = { podcastId ->
                    nowPlayingExpanded = false
                    navigateTo(BrinkRoute.PodcastDetail(podcastId))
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
    playbackSnapshot: PlaybackSnapshot,
    onSelectTab: (BrinkRoute) -> Unit,
    onExpandDock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSkipBackward: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    onDismissNowPlaying: () -> Unit,
    onOpenPodcast: (String) -> Unit,
) {
    AnimatedContent(
        targetState = nowPlayingExpanded,
        transitionSpec = {
            if (targetState) {
                ContentTransform(
                    targetContentEnter = NowPlayingEnterTransition,
                    initialContentExit = MiniPlayerExitTransition,
                    targetContentZIndex = 1f,
                    sizeTransform = SizeTransform(clip = false),
                )
            } else {
                ContentTransform(
                    targetContentEnter = MiniPlayerEnterTransition,
                    initialContentExit = NowPlayingExitTransition,
                    targetContentZIndex = 0f,
                    sizeTransform = SizeTransform(clip = false),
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
                LiquidBottomDock(
                    backdrop = contentBackdrop,
                    minimized = dockMinimized,
                    primaryTabs = PrimaryDockTabs,
                    searchTab = SearchDockTab,
                    selectedRoute = selectedTab,
                    snapshot = playbackSnapshot,
                    onSelectRoute = onSelectTab,
                    onExpandDock = onExpandDock,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipForward = onSkipForward,
                    onSkipBackward = onSkipBackward,
                    onOpenNowPlaying = onExpandNowPlaying,
                    sharedTransitionScope = sharedTransitionScope,
                    playerVisibilityScope = this@AnimatedContent,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
        } else {
            NowPlayingSheet(
                onDismiss = onDismissNowPlaying,
                onOpenPodcast = onOpenPodcast,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = this@AnimatedContent,
            )
        }
    }
}

@Composable
private fun rememberDockNestedScrollConnection(
    getScrollAccumulator: () -> Float,
    setScrollAccumulator: (Float) -> Unit,
    isMinimized: () -> Boolean,
    onMinimize: () -> Unit,
    onExpand: () -> Unit,
): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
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

private fun computeBottomPadding(
    hasNowPlaying: Boolean,
    dockMinimized: Boolean,
): PaddingValues = PaddingValues(
    bottom = when {
        !hasNowPlaying -> 112.dp
        dockMinimized -> 116.dp
        else -> 172.dp
    },
)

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


private data class BottomScrimState(
    val color: Color,
    val visible: Boolean,
    val setAdaptiveColor: (Color?) -> Unit,
)

@Composable
private fun rememberAdaptiveBottomScrimState(
    currentRoute: Any?,
    defaultCanvasColor: Color,
): BottomScrimState {
    val isAdaptiveDetailRoute = currentRoute is BrinkRoute.PodcastDetail ||
        currentRoute is BrinkRoute.EpisodeDetail
    var adaptiveScrimColor by remember { mutableStateOf<Color?>(null) }
    LaunchedEffect(isAdaptiveDetailRoute) {
        if (!isAdaptiveDetailRoute) {
            adaptiveScrimColor = null
        }
    }
    val resolvedColor by animateColorAsState(
        targetValue = if (isAdaptiveDetailRoute) {
            adaptiveScrimColor ?: Color.Transparent
        } else {
            defaultCanvasColor
        },
        animationSpec = tween(durationMillis = 220),
        label = "adaptiveBottomScrimColor",
    )
    return BottomScrimState(
        color = resolvedColor,
        visible = !isAdaptiveDetailRoute,
        setAdaptiveColor = { color -> adaptiveScrimColor = color },
    )
}
