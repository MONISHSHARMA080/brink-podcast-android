package com.brink.podcast.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.SeamlessArtworkTopOffset
import com.brink.podcast.ui.designsystem.liquid.HeroHomeFeedEnter
import com.brink.podcast.ui.designsystem.liquid.HeroHomeFeedExit
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.liquid.computeHeroStageHeight
import com.brink.podcast.ui.designsystem.liquid.optionalAnimateEnterExit
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.library.LiquidAddToPlaylistOverlay
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenContinueListening: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHeroEpisode: (Episode) -> Unit = { onOpenEpisode(it.id) },
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    viewModel: HomeViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onOpenLibrary = onOpenLibrary,
        onOpenSearch = onOpenSearch,
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onDismissError = viewModel::dismissError,
        onOpenHeroEpisode = onOpenHeroEpisode,
        onOpenContinueListening = onOpenContinueListening,
        onEnqueueLast = viewModel::enqueueLast,
        onToggleBookmark = viewModel::toggleBookmark,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onToggleDownload = viewModel::toggleDownload,
        onAddEpisodeToPlaylist = viewModel::addEpisodeToPlaylist,
        onCreatePlaylistAndAddEpisode = viewModel::createPlaylistAndAddEpisode,
        bottomContentPadding = bottomContentPadding,
        onModalOverlayVisibilityChanged = onModalOverlayVisibilityChanged,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenHeroEpisode: (Episode) -> Unit = { onOpenEpisode(it.id) },
    onOpenContinueListening: () -> Unit = onOpenLibrary,
    onEnqueueLast: (String) -> Unit = {},
    onToggleBookmark: (Episode) -> Unit = {},
    onToggleStarred: (Episode) -> Unit = {},
    onTogglePlayed: (Episode) -> Unit = {},
    onToggleDownload: (Episode) -> Unit = {},
    onAddEpisodeToPlaylist: (String, String) -> Unit = { _, _ -> },
    onCreatePlaylistAndAddEpisode: (String, String) -> Unit = { _, _ -> },
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
    initialHeroPage: Int = 0,
    initialHeroPageOffsetFraction: Float = 0f,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val screenBackdrop = rememberLayerBackdrop()
    var addToPlaylistEpisode by remember { mutableStateOf<Episode?>(null) }
    val showModalOverlay = addToPlaylistEpisode != null
    val latestOnModalOverlayVisibilityChanged by rememberUpdatedState(onModalOverlayVisibilityChanged)
    LaunchedEffect(showModalOverlay) {
        latestOnModalOverlayVisibilityChanged(showModalOverlay)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnModalOverlayVisibilityChanged(false) }
    }
    BackHandler(enabled = showModalOverlay) {
        addToPlaylistEpisode = null
    }
    val pagerState = rememberLoopingHeroPagerState(
        cardCount = uiState.upNextCards.size,
        initialRealPage = initialHeroPage,
        initialPageOffsetFraction = initialHeroPageOffsetFraction,
    )
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val maxWidth = with(density) { containerSize.width.toDp() }
    val maxHeight = with(density) { containerSize.height.toDp() }
    val topSafePadding = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
        .asPaddingValues()
        .calculateTopPadding()
    val artworkTop = topSafePadding + SeamlessArtworkTopOffset
    val heroStageHeight = computeHeroStageHeight(
        windowWidth = maxWidth,
        windowHeight = maxHeight,
        artworkTop = artworkTop,
    )
    val listState = rememberLazyListState()
    val feedTransitionModifier = Modifier.optionalAnimateEnterExit(
        animatedVisibilityScope = animatedVisibilityScope,
        enter = HeroHomeFeedEnter,
        exit = HeroHomeFeedExit,
    )
    val releaseGroups = remember(uiState.recentReleaseGroups, uiState.recentReleases) {
        if (uiState.recentReleaseGroups.isNotEmpty() || uiState.recentReleases.isEmpty()) {
            uiState.recentReleaseGroups
        } else {
            groupEpisodesByDate(uiState.recentReleases)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LiquidGlassPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            isLightCanvas = !isDark,
            indicatorTint = if (uiState.upNextCards.isNotEmpty()) Color.White else colors.textPrimary,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
            ) {
                if (uiState.upNextCards.isNotEmpty()) {
                    item(key = "up_next_hero_stage") {
                        AppleTvHeroStage(
                            episodes = uiState.upNextCards,
                            bookmarkedEpisodeIds = uiState.bookmarkedEpisodeIds,
                            pagerState = pagerState,
                            stageHeight = heroStageHeight,
                            artworkTop = artworkTop,
                            onOpenEpisode = onOpenHeroEpisode,
                            onOpenPodcast = onOpenPodcast,
                            onPlayEpisode = onPlayEpisode,
                            onEnqueueNext = onEnqueueNext,
                            onToggleBookmark = onToggleBookmark,
                            downloadingEpisodeIds = uiState.downloadingEpisodeIds,
                            onEnqueueLast = onEnqueueLast,
                            onAddToPlaylist = { addToPlaylistEpisode = it },
                            onToggleStarred = onToggleStarred,
                            onTogglePlayed = onTogglePlayed,
                            onToggleDownload = onToggleDownload,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                } else {
                    item(key = "home_header") {
                        HomeTopBar()
                    }
                }

                homeStatusSections(
                    uiState = uiState,
                    hasReleaseGroups = releaseGroups.isNotEmpty(),
                    onDismissError = onDismissError,
                    onOpenSearch = onOpenSearch,
                )

                if (uiState.continueListening.isNotEmpty()) {
                    item(key = "continue_listening_section") {
                        Box(modifier = feedTransitionModifier) {
                            ContinueListeningSection(
                                episodes = uiState.continueListening,
                                onOpenEpisode = onOpenEpisode,
                                onPlayEpisode = onPlayEpisode,
                                onSeeAll = onOpenContinueListening,
                            )
                        }
                        Spacer(Modifier.height(22.dp))
                    }
                }

                homeRecentReleasesSection(
                    releaseGroups = releaseGroups,
                    bookmarkedEpisodeIds = uiState.bookmarkedEpisodeIds,
                    downloadingEpisodeIds = uiState.downloadingEpisodeIds,
                    feedTransitionModifier = feedTransitionModifier,
                    actions = HomeFeedActions(
                        onOpenLibrary = onOpenLibrary,
                        onOpenPodcast = onOpenPodcast,
                        onOpenEpisode = onOpenEpisode,
                        onPlayEpisode = onPlayEpisode,
                        onEnqueueNext = onEnqueueNext,
                        onEnqueueLast = onEnqueueLast,
                        onToggleBookmark = onToggleBookmark,
                        onToggleStarred = onToggleStarred,
                        onTogglePlayed = onTogglePlayed,
                        onToggleDownload = onToggleDownload,
                        onAddToPlaylist = { addToPlaylistEpisode = it },
                    ),
                )
            }
        }

        LiquidAddToPlaylistOverlay(
            visible = addToPlaylistEpisode != null,
            backdrop = screenBackdrop,
            tintColor = colors.bgCanvas,
            isLightArtwork = !isDark,
            playlists = uiState.playlists,
            episodeTitle = addToPlaylistEpisode?.title,
            episodeArtworkUrl = addToPlaylistEpisode?.effectiveArtworkUrl,
            onDismiss = { addToPlaylistEpisode = null },
            onSelectPlaylist = { playlistId ->
                addToPlaylistEpisode?.let { onAddEpisodeToPlaylist(playlistId, it.id) }
                addToPlaylistEpisode = null
            },
            onCreateAndAdd = { name ->
                addToPlaylistEpisode?.let { onCreatePlaylistAndAddEpisode(name, it.id) }
                addToPlaylistEpisode = null
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

private fun LazyListScope.homeStatusSections(
    uiState: HomeUiState,
    hasReleaseGroups: Boolean,
    onDismissError: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    uiState.errorMessage?.let { error ->
        item(key = "home_error") {
            HomeErrorBanner(error = error, onDismiss = onDismissError)
            Spacer(Modifier.height(12.dp))
        }
    }

    val hasNoContent = uiState.upNextCards.isEmpty() &&
        uiState.continueListening.isEmpty() &&
        !hasReleaseGroups
    if (uiState.isLoading && hasNoContent) {
        item(key = "home_loading") {
            val colors = LocalBrinkColors.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 72.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = colors.textSecondary.copy(alpha = 0.65f),
                )
            }
        }
    } else if (!uiState.isLoading && hasNoContent) {
        item(key = "home_empty") {
            HomeEmptyStatePrompt(onOpenSearch = onOpenSearch)
            Spacer(Modifier.height(16.dp))
        }
    }
}

private data class HomeFeedActions(
    val onOpenLibrary: () -> Unit,
    val onOpenPodcast: (String) -> Unit,
    val onOpenEpisode: (String) -> Unit,
    val onPlayEpisode: (Episode) -> Unit,
    val onEnqueueNext: (String) -> Unit,
    val onEnqueueLast: (String) -> Unit,
    val onToggleBookmark: (Episode) -> Unit,
    val onToggleStarred: (Episode) -> Unit,
    val onTogglePlayed: (Episode) -> Unit,
    val onToggleDownload: (Episode) -> Unit,
    val onAddToPlaylist: (Episode) -> Unit,
)

private fun LazyListScope.homeRecentReleasesSection(
    releaseGroups: List<HomeDateGroup>,
    bookmarkedEpisodeIds: Set<String>,
    downloadingEpisodeIds: Set<String>,
    feedTransitionModifier: Modifier,
    actions: HomeFeedActions,
) {
    if (releaseGroups.isEmpty()) return

    item(key = "recent_header") {
        HomeLatestReleasesHeader(
            onOpenLibrary = actions.onOpenLibrary,
            modifier = feedTransitionModifier,
        )
        Spacer(Modifier.height(4.dp))
    }

    releaseGroups.forEachIndexed { groupIndex, group ->
        item(
            key = "home_date_header_${group.dayEpochDay}",
            contentType = "home_date_header",
        ) {
            HomeDateSectionHeader(
                label = group.label,
                isFirst = groupIndex == 0,
                modifier = feedTransitionModifier,
            )
        }

        itemsIndexed(
            items = group.episodes,
            key = { _, ep -> "home_recent_${ep.id}" },
            contentType = { _, _ -> "home_episode_card" },
        ) { index, episode ->
            BrinkEpisodeCard(
                episode = episode,
                modifier = feedTransitionModifier,
                showBottomDivider = index < group.episodes.lastIndex,
                isBookmarked = episode.id in bookmarkedEpisodeIds,
                isDownloading = episode.id in downloadingEpisodeIds,
                onOpenPodcast = { actions.onOpenPodcast(episode.podcastId) },
                onOpenEpisode = { actions.onOpenEpisode(episode.id) },
                onPlay = { actions.onPlayEpisode(episode) },
                onEnqueueNext = { actions.onEnqueueNext(episode.id) },
                onEnqueueLast = { actions.onEnqueueLast(episode.id) },
                onToggleBookmark = { actions.onToggleBookmark(episode) },
                onToggleDownload = { actions.onToggleDownload(episode) },
                onToggleStar = { actions.onToggleStarred(episode) },
                onTogglePlayed = { actions.onTogglePlayed(episode) },
                onAddToPlaylist = { actions.onAddToPlaylist(episode) },
            )
        }
    }
}

@Composable
private fun HomeLatestReleasesHeader(
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Latest Releases",
            style = TextStyle(
                fontSize = 20.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            ),
            color = colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenLibrary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all latest releases",
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun HomeDateSectionHeader(
    label: String,
    isFirst: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current

    Text(
        text = label,
        style = TextStyle(
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
        ),
        color = colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (isFirst) 10.dp else 20.dp,
                bottom = 4.dp,
            ),
    )
}

@Composable
private fun HomeTopBar() {
    val colors = LocalBrinkColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Home",
            style = TextStyle(
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun HomeEmptyStatePrompt(onOpenSearch: () -> Unit) {
    val colors = LocalBrinkColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "No Episodes Yet",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Text(
            text = "Search to follow shows and fill your feed.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Surface(
            onClick = onOpenSearch,
            shape = CircleShape,
            color = colors.surfacePill,
            border = BorderStroke(0.5.dp, colors.hairline),
        ) {
            Text(
                text = "Search Podcasts",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun HomeErrorBanner(
    error: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.accentBrink.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = colors.accentBrink)
            }
        }
    }
}
