package com.brink.podcast.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.brink.podcast.model.DirectoryPodcast
import com.brink.podcast.model.Episode
import com.brink.podcast.model.PlaybackSnapshot
import com.brink.podcast.model.stablePodcastId
import com.brink.podcast.navigation.BrinkRoute
import com.brink.podcast.playback.PodcastPlaybackController
import com.brink.podcast.ui.designsystem.components.prefetchArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.liquid.DockEnterTransition
import com.brink.podcast.ui.designsystem.liquid.DockExitTransition
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomChromeScrim
import com.brink.podcast.ui.designsystem.liquid.LiquidBottomDock
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.LiquidTabItem
import com.brink.podcast.ui.designsystem.liquid.NowPlayingEnterTransition
import com.brink.podcast.ui.designsystem.liquid.NowPlayingExitTransition
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassMenuHost
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.brink.podcast.ui.home.ContinueListeningScreen
import com.brink.podcast.ui.home.HomeScreen
import com.brink.podcast.ui.library.EpisodeDetailScreen
import com.brink.podcast.ui.library.LibraryScreen
import com.brink.podcast.ui.library.PodcastDetailScreen
import com.brink.podcast.ui.nowplaying.NowPlayingSheet
import com.brink.podcast.ui.nowplaying.NowPlayingStageMode
import com.brink.podcast.ui.nowplaying.NowPlayingViewModel
import com.brink.podcast.ui.search.SearchScreen
import com.brink.podcast.ui.settings.DisplaySettingsScreen
import com.brink.podcast.ui.settings.SettingsScreen
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlin.math.roundToLong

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
    skipBackwardSeconds: Int,
    skipForwardSeconds: Int,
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

    val dockNestedScrollController = remember {
        DockNestedScrollController(
            isMinimized = { dockMinimized },
            isEnabled = { !screenModalOverlayVisible && !nowPlayingExpanded },
            onMinimize = { dockMinimized = true },
            onExpand = { dockMinimized = false },
        )
    }

    fun expandDock() {
        dockMinimized = false
        dockNestedScrollController.reset()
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

    val colors = LocalBrinkColors.current
    val canvasColorState = rememberUpdatedState(colors.bgCanvas)
    val contentBackdrop = rememberLayerBackdrop(
        onDraw = {
            drawRect(canvasColorState.value)
            drawContent()
        },
    )
    val bottomPadding = rememberBottomDockPadding(hasNowPlaying = hasNowPlaying)
    val showBottomScrim = shouldShowBottomScrim(activeBackStack.lastOrNull())
    val playerTransition = updateTransition(
        targetState = nowPlayingExpanded,
        label = "nowPlayingSharedTransition",
    )
    LaunchedEffect(playerTransition.currentState, playerTransition.targetState) {
        if (!playerTransition.currentState && !playerTransition.targetState) {
            nowPlayingViewModel.setStageMode(NowPlayingStageMode.Artwork)
        }
    }
    val dockVisibleOrTransitioning by remember(playerTransition) {
        derivedStateOf { !playerTransition.currentState || !playerTransition.targetState }
    }

    SharedTransitionLayout(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LiquidGlassMenuHost(
            backdrop = contentBackdrop.takeIf { dockVisibleOrTransitioning && !screenModalOverlayVisible },
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(dockNestedScrollController),
        ) {
            BackdropCaptureHost(
                contentBackdrop = contentBackdrop,
                enabled = dockVisibleOrTransitioning && !screenModalOverlayVisible,
                modifier = Modifier.fillMaxSize(),
            ) {
                BrinkNavContentHost(
                    activeBackStack = activeBackStack,
                    isTabSwitch = isTabSwitch,
                    canvasColor = colors.bgCanvas,
                    bottomPadding = bottomPadding,
                    onBack = ::navigateBack,
                    onNavigateTo = ::navigateTo,
                    onSelectTab = ::selectTab,
                    onModalOverlayVisibilityChanged = { screenModalOverlayVisible = it },
                )
            }

            AnimatedVisibility(
                visible = !screenModalOverlayVisible || nowPlayingExpanded,
                enter = BrinkNavTransitions.DockOverlayEnter,
                exit = BrinkNavTransitions.DockOverlayExit,
                modifier = Modifier.fillMaxSize(),
            ) {
                BrinkBottomChromeAndPlayerOverlay(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    contentBackdrop = contentBackdrop,
                    bottomScrimColor = colors.bgCanvas,
                    showBottomScrim = showBottomScrim,
                    playerTransition = playerTransition,
                    dockMinimized = dockMinimized,
                    selectedTab = selectedTab,
                    skipForwardSeconds = skipForwardSeconds,
                    playbackSnapshotProvider = { playbackSnapshotState.value },
                    onSelectTab = ::selectTab,
                    onExpandDock = ::expandDock,
                    onTogglePlayPause = playbackController::togglePlayPause,
                    onSkipForward = {
                        playbackController.skipForward(skipForwardSeconds)
                    },
                    onSkipBackward = {
                        playbackController.skipBackward(skipBackwardSeconds)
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
private fun BrinkNavContentHost(
    activeBackStack: NavBackStack<NavKey>,
    isTabSwitch: Boolean,
    canvasColor: Color,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onNavigateTo: (BrinkRoute) -> Unit,
    onSelectTab: (BrinkRoute) -> Unit,
    onModalOverlayVisibilityChanged: (Boolean) -> Unit,
) {
    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        val navSharedTransitionScope = this@SharedTransitionLayout
        NavDisplay(
            backStack = activeBackStack,
            onBack = onBack,
            sharedTransitionScope = navSharedTransitionScope,
            transitionSpec = { BrinkNavTransitions.forward(isTabSwitch = isTabSwitch) },
            popTransitionSpec = { BrinkNavTransitions.pop(isTabSwitch = isTabSwitch) },
            predictivePopTransitionSpec = {
                BrinkNavTransitions.predictivePop(
                    isTabSwitch = BrinkNavTransitions.isPredictivePopTabSwitch(activeBackStack.size),
                )
            },
            modifier = Modifier.fillMaxSize(),
            entryProvider = entryProvider {
                entry<BrinkRoute.Home> {
                    val navVisibilityScope = LocalNavAnimatedContentScope.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(canvasColor),
                    ) {
                        HomeScreen(
                            onOpenPodcast = { podcastId ->
                                onNavigateTo(BrinkRoute.PodcastDetail(podcastId))
                            },
                            onOpenEpisode = { episodeId ->
                                onNavigateTo(BrinkRoute.EpisodeDetail(episodeId))
                            },
                            onOpenHeroEpisode = { episode ->
                                onNavigateTo(episode.toHeroDetailRoute())
                            },
                            onOpenLibrary = { onSelectTab(BrinkRoute.Library) },
                            onOpenContinueListening = { onNavigateTo(BrinkRoute.ContinueListening) },
                            onOpenSearch = { onSelectTab(BrinkRoute.Search) },
                            bottomContentPadding = bottomPadding,
                            sharedTransitionScope = navSharedTransitionScope,
                            animatedVisibilityScope = navVisibilityScope,
                        )
                    }
                }

                entry<BrinkRoute.ContinueListening> {
                    ContinueListeningScreen(
                        onBack = onBack,
                        onOpenPodcast = { podcastId ->
                            onNavigateTo(BrinkRoute.PodcastDetail(podcastId))
                        },
                        onOpenEpisode = { episodeId ->
                            onNavigateTo(BrinkRoute.EpisodeDetail(episodeId))
                        },
                        bottomContentPadding = bottomPadding,
                    )
                }

                entry<BrinkRoute.Library> {
                    LibraryScreen(
                        onOpenPodcast = { podcastId ->
                            onNavigateTo(BrinkRoute.PodcastDetail(podcastId))
                        },
                        onOpenEpisode = { episodeId ->
                            onNavigateTo(BrinkRoute.EpisodeDetail(episodeId))
                        },
                        onOpenSearch = { onSelectTab(BrinkRoute.Search) },
                        bottomContentPadding = bottomPadding,
                    )
                }

                entry<BrinkRoute.Settings> {
                    SettingsScreen(
                        onOpenDisplaySettings = { onNavigateTo(BrinkRoute.DisplaySettings) },
                        bottomContentPadding = bottomPadding,
                    )
                }

                entry<BrinkRoute.DisplaySettings> {
                    DisplaySettingsScreen(
                        onBack = onBack,
                        bottomContentPadding = bottomPadding,
                    )
                }

                entry<BrinkRoute.Search> {
                    SearchScreen(
                        onOpenPodcast = { podcastId ->
                            onNavigateTo(BrinkRoute.PodcastDetail(podcastId))
                        },
                        onOpenDirectoryPodcast = { directoryPodcast, localId ->
                            onNavigateTo(directoryPodcast.toDetailRoute(localId))
                        },
                        onOpenEpisode = { episodeId ->
                            onNavigateTo(BrinkRoute.EpisodeDetail(episodeId))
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
                        onBack = onBack,
                        onOpenEpisode = { episodeId ->
                            onNavigateTo(BrinkRoute.EpisodeDetail(episodeId))
                        },
                        bottomContentPadding = bottomPadding,
                        onModalOverlayVisibilityChanged = onModalOverlayVisibilityChanged,
                    )
                }

                entry<BrinkRoute.EpisodeDetail>(
                    metadata = { route -> heroEpisodeTransitionMetadata(route.fromHeroCarousel) },
                ) { route ->
                    val navVisibilityScope = LocalNavAnimatedContentScope.current
                    EpisodeDetailScreen(
                        episodeId = route.episodeId,
                        onBack = onBack,
                        onOpenPodcast = { podcastId ->
                            onNavigateTo(BrinkRoute.PodcastDetail(podcastId))
                        },
                        bottomContentPadding = bottomPadding,
                        useHeroSharedTransition = route.fromHeroCarousel,
                        podcastIdHint = route.podcastIdHint,
                        podcastTitleHint = route.podcastTitleHint,
                        titleHint = route.titleHint,
                        artworkUrlHint = route.artworkUrlHint,
                        sharedTransitionScope = navSharedTransitionScope,
                        animatedVisibilityScope = navVisibilityScope,
                    )
                }
            },
        )
    }
}

internal fun heroEpisodeTransitionMetadata(fromHeroCarousel: Boolean): Map<String, Any> {
    if (!fromHeroCarousel) return emptyMap()
    return NavDisplay.transitionSpec {
        BrinkNavTransitions.forward(
            isTabSwitch = false,
            isHeroSharedTransition = true,
        )
    } + NavDisplay.popTransitionSpec {
        BrinkNavTransitions.pop(
            isTabSwitch = false,
            isHeroSharedTransition = true,
        )
    } + NavDisplay.predictivePopTransitionSpec {
        BrinkNavTransitions.predictivePop(
            isTabSwitch = false,
            isHeroSharedTransition = true,
        )
    }
}

@Composable
private fun BackdropCaptureHost(
    contentBackdrop: LayerBackdrop,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val captureDockBackdrop = enabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(LocalLiquidGlassLevel.current)
    val hostModifier = if (captureDockBackdrop) {
        modifier.layerBackdrop(contentBackdrop)
    } else {
        modifier
    }
    Box(modifier = hostModifier) {
        content()
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BrinkBottomChromeAndPlayerOverlay(
    sharedTransitionScope: SharedTransitionScope,
    contentBackdrop: LayerBackdrop,
    bottomScrimColor: Color,
    showBottomScrim: Boolean,
    playerTransition: Transition<Boolean>,
    dockMinimized: Boolean,
    selectedTab: BrinkRoute,
    skipForwardSeconds: Int,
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
    playerTransition.AnimatedContent(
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
    ) { expanded ->
        if (!expanded) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                AnimatedVisibility(
                    visible = showBottomScrim,
                    enter = BrinkNavTransitions.BottomScrimEnter,
                    exit = BrinkNavTransitions.BottomScrimExit,
                ) {
                    LiquidBottomChromeScrim(color = bottomScrimColor)
                }
                BrinkBottomDockSlot(
                    contentBackdrop = contentBackdrop,
                    dockMinimized = dockMinimized,
                    selectedTab = selectedTab,
                    skipForwardSeconds = skipForwardSeconds,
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
    skipForwardSeconds: Int,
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
    val latestSnapshotProvider by rememberUpdatedState(playbackSnapshotProvider)
    val dockSnapshot by remember {
        derivedStateOf { normalizeDockSnapshot(latestSnapshotProvider()) }
    }
    LiquidBottomDock(
        backdrop = contentBackdrop,
        minimized = dockMinimized,
        primaryTabs = PrimaryDockTabs,
        searchTab = SearchDockTab,
        selectedRoute = selectedTab,
        snapshot = dockSnapshot,
        onSelectRoute = onSelectTab,
        onExpandDock = onExpandDock,
        onTogglePlayPause = onTogglePlayPause,
        onSkipForward = onSkipForward,
        onSkipBackward = onSkipBackward,
        onOpenNowPlaying = onOpenNowPlaying,
        skipForwardSeconds = skipForwardSeconds,
        sharedTransitionScope = sharedTransitionScope,
        playerVisibilityScope = playerVisibilityScope,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
    )
}

private fun normalizeDockSnapshot(raw: PlaybackSnapshot): PlaybackSnapshot {
    val normalizedPositionMs = if (raw.durationMs <= 0L) {
        0L
    } else {
        val rawRemainingMs = (raw.durationMs - raw.positionMs).coerceAtLeast(0L)
        val safeSpeed = raw.playbackSpeed.coerceAtLeast(0.25f)
        val adjustedSeconds = ((rawRemainingMs / safeSpeed).roundToLong() / 1_000L).coerceAtLeast(0L)
        val targetAdjustedMs = when {
            adjustedSeconds <= 0L -> 0L
            adjustedSeconds < 60L -> adjustedSeconds * 1_000L + 500L
            else -> ((adjustedSeconds + 30L) / 60L) * 60_000L
        }
        val normalizedRemainingMs = (targetAdjustedMs * safeSpeed).roundToLong().coerceIn(0L, raw.durationMs)
        (raw.durationMs - normalizedRemainingMs).coerceIn(0L, raw.durationMs)
    }
    return raw.copy(
        positionMs = normalizedPositionMs,
        sleepTimerRemainingMs = null,
    )
}

private class DockNestedScrollController(
    private val isMinimized: () -> Boolean,
    private val isEnabled: () -> Boolean,
    private val onMinimize: () -> Unit,
    private val onExpand: () -> Unit,
) : NestedScrollConnection {
    private var scrollAccumulator: Float = 0f

    fun reset() {
        scrollAccumulator = 0f
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (!isEnabled()) return Offset.Zero
        val dy = available.y
        if (dy < -2f) {
            scrollAccumulator = (scrollAccumulator + dy).coerceAtLeast(-120f)
            if (scrollAccumulator <= -110f && !isMinimized()) {
                onMinimize()
            }
        } else if (dy > 2f) {
            scrollAccumulator = (scrollAccumulator + dy).coerceAtMost(120f)
            if (scrollAccumulator >= 84f && isMinimized()) {
                onExpand()
            }
        }
        return Offset.Zero
    }
}

private fun Episode.toHeroDetailRoute(): BrinkRoute.EpisodeDetail =
    BrinkRoute.EpisodeDetail(
        episodeId = id,
        fromHeroCarousel = true,
        podcastIdHint = podcastId,
        podcastTitleHint = podcastTitle,
        titleHint = title,
        artworkUrlHint = effectiveArtworkUrl,
    )

private fun DirectoryPodcast.toDetailRoute(localId: String?): BrinkRoute.PodcastDetail =
    BrinkRoute.PodcastDetail(
        podcastId = localId ?: stablePodcastId(feedUrl),
        feedUrl = feedUrl,
        titleHint = title,
        authorHint = author,
        artworkUrlHint = artworkUrl,
    )

@Composable
private fun rememberBottomDockPadding(hasNowPlaying: Boolean): PaddingValues {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(hasNowPlaying, navBarBottom) {
        PaddingValues(
            bottom = navBarBottom + if (hasNowPlaying) 148.dp else 88.dp,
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
