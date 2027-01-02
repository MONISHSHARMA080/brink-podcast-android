package com.brink.podcast.ui.library

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.rememberArtworkCanvasPalette
import com.brink.podcast.ui.designsystem.components.stripHtmlToPlainText
import com.brink.podcast.ui.designsystem.liquid.LiquidActivityIndicator
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassModalSheet
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassTokens
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetDonePill
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetEnter
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetExit
import com.brink.podcast.ui.designsystem.liquid.LiquidSheetScrim
import com.brink.podcast.ui.designsystem.liquid.liquidSheetBackdropBrush
import com.brink.podcast.ui.designsystem.liquid.liquidSheetBackdropStage
import com.brink.podcast.ui.designsystem.liquid.rememberLiquidSheetBackdropMotion
import com.brink.podcast.ui.designsystem.theme.BrinkLightCanvasInk
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.LocalLiquidGlassLevel
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

private enum class ShowEpisodeFilter(val label: String) {
    Episodes("Episodes"),
    InProgress("In Progress"),
    Bookmarks("Bookmarks"),
    Completed("Completed"),
}

@Composable
fun PodcastDetailScreen(
    podcastId: String,
    onBack: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    feedUrl: String? = null,
    titleHint: String? = null,
    authorHint: String? = null,
    artworkUrlHint: String? = null,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
    viewModel: PodcastDetailViewModel = metroViewModel(key = "podcast_detail_$podcastId"),
) {
    LaunchedEffect(podcastId, feedUrl, titleHint, authorHint, artworkUrlHint) {
        viewModel.loadPodcast(
            podcastId = podcastId,
            feedUrl = feedUrl,
            titleHint = titleHint,
            authorHint = authorHint,
            artworkUrlHint = artworkUrlHint,
        )
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val glassiness = LocalLiquidGlassLevel.current.coerceIn(0f, 1f)
    var showSettingsSheet by remember { mutableStateOf(false) }
    var addToPlaylistEpisode by remember { mutableStateOf<Episode?>(null) }
    var lastPodcast by remember { mutableStateOf(uiState.podcast) }
    LaunchedEffect(uiState.podcast) {
        uiState.podcast?.let { lastPodcast = it }
    }
    val sheetPodcast = uiState.podcast ?: lastPodcast
    val showSettingsOverlay = showSettingsSheet && sheetPodcast != null
    val showOverlay = showSettingsOverlay || addToPlaylistEpisode != null
    val latestOnModalOverlayVisibilityChanged by rememberUpdatedState(onModalOverlayVisibilityChanged)

    LaunchedEffect(showOverlay) {
        latestOnModalOverlayVisibilityChanged(showOverlay)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnModalOverlayVisibilityChanged(false) }
    }

    BackHandler(enabled = showOverlay) {
        showSettingsSheet = false
        addToPlaylistEpisode = null
    }

    val screenBackdrop = rememberLayerBackdrop()
    val palette = rememberArtworkCanvasPalette(
        artworkUrl = sheetPodcast?.artworkUrl,
        fallbackTitle = sheetPodcast?.title.orEmpty(),
        seedId = sheetPodcast?.id ?: "podcast",
    )
    val backdropBrush = remember(
        palette.heroTopEdgeColor,
        palette.heroBottomEdgeColor,
        palette.isLightBottomEdge,
    ) {
        liquidSheetBackdropBrush(
            topColor = palette.heroTopEdgeColor,
            bottomColor = palette.heroBottomEdgeColor,
            isLightBottom = palette.isLightBottomEdge,
        )
    }
    val motion = rememberLiquidSheetBackdropMotion(
        visible = showOverlay,
        glassiness = glassiness,
        isDark = isDark,
    )
    val showBackdropStage by remember(showOverlay, motion) {
        derivedStateOf { showOverlay || motion.scrimAlpha > 0.01f }
    }
    val skipBackgroundBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        LiquidGlassTokens.isShaderActive(glassiness)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquidSheetBackdropStage(
                    active = showBackdropStage,
                    backdropBrush = backdropBrush,
                    backdrop = screenBackdrop,
                    captureLayer = showBackdropStage,
                ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = motion.scale
                        scaleY = motion.scale
                        val cornerPx = motion.cornerRadius.toPx()
                        if (cornerPx > 0.5f) {
                            shape = RoundedCornerShape(cornerPx)
                            clip = true
                        }
                    }
                    .then(
                        if (!skipBackgroundBlur && motion.blurRadius > 0.5.dp) {
                            Modifier.blur(motion.blurRadius)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                PodcastDetailContent(
                    uiState = uiState,
                    onBack = onBack,
                    onOpenEpisode = { episodeId -> viewModel.openEpisode(episodeId, onOpenEpisode) },
                    onToggleSubscription = viewModel::toggleSubscription,
                    onToggleStarred = viewModel::toggleStarred,
                    onRefresh = { viewModel.refresh() },
                    onRetryPreview = { viewModel.refresh(force = true) },
                    onUnsubscribe = {
                        viewModel.unsubscribe()
                        onBack()
                    },
                    onPlayEpisode = viewModel::playEpisode,
                    onEnqueueNext = viewModel::enqueueNext,
                    onEnqueueLast = viewModel::enqueueLast,
                    onToggleDownload = viewModel::toggleDownload,
                    onToggleBookmark = viewModel::toggleBookmark,
                    onToggleEpisodeStarred = viewModel::toggleEpisodeStarred,
                    onToggleEpisodePlayed = viewModel::toggleEpisodePlayed,
                    onAddToPlaylist = { addToPlaylistEpisode = it },
                    onSharePodcast = { podcast -> SystemPlatformActions.sharePodcast(context, podcast) },
                    onShareEpisode = { episode -> SystemPlatformActions.shareEpisode(context, episode) },
                    onOpenShowSettings = { showSettingsSheet = true },
                    palette = palette,
                    bottomContentPadding = bottomContentPadding,
                )
            }
        }

        if (showBackdropStage) {
            LiquidSheetScrim(
                alphaProvider = { motion.scrimAlpha },
                dismissible = showOverlay,
                onDismiss = {
                    showSettingsSheet = false
                    addToPlaylistEpisode = null
                },
            )
        }

        AnimatedVisibility(
            visible = showSettingsOverlay,
            enter = LiquidSheetEnter,
            exit = LiquidSheetExit,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (sheetPodcast != null) {
                LiquidGlassModalSheet(
                    backdrop = screenBackdrop,
                    tintColor = palette.topColor,
                    isLightArtwork = palette.isLightCanvas,
                    title = "Show Settings",
                    onDismiss = { showSettingsSheet = false },
                    visible = showSettingsOverlay,
                    topPadding = 24.dp,
                    contentHorizontalPadding = 0.dp,
                    headerTrailing = {
                        LiquidSheetDonePill(onClick = { showSettingsSheet = false })
                    },
                ) {
                    ShowSettingsSheetContent(
                        podcast = sheetPodcast,
                        onUpdateShowSettings = viewModel::updateShowSettings,
                    )
                }
            }
        }

        LiquidAddToPlaylistOverlay(
            visible = addToPlaylistEpisode != null,
            backdrop = screenBackdrop,
            tintColor = palette.topColor,
            isLightArtwork = palette.isLightCanvas,
            playlists = uiState.playlists,
            episodeTitle = addToPlaylistEpisode?.title,
            episodeArtworkUrl = addToPlaylistEpisode?.effectiveArtworkUrl,
            showScrim = false,
            onDismiss = { addToPlaylistEpisode = null },
            onSelectPlaylist = { playlistId ->
                addToPlaylistEpisode?.let { viewModel.addEpisodeToPlaylist(it, playlistId) }
                addToPlaylistEpisode = null
            },
            onCreateAndAdd = { name ->
                addToPlaylistEpisode?.let { viewModel.createPlaylistAndAddEpisode(it, name) }
                addToPlaylistEpisode = null
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
internal fun PodcastDetailContent(
    uiState: PodcastDetailUiState,
    onBack: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    onToggleStarred: () -> Unit,
    onRefresh: () -> Unit,
    onUnsubscribe: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleDownload: (Episode) -> Unit,
    modifier: Modifier = Modifier,
    onEnqueueLast: (String) -> Unit = {},
    onToggleBookmark: (Episode) -> Unit = {},
    onToggleEpisodeStarred: (Episode) -> Unit = {},
    onToggleEpisodePlayed: (Episode) -> Unit = {},
    onAddToPlaylist: (Episode) -> Unit = {},
    onToggleSubscription: () -> Unit = {},
    onRetryPreview: () -> Unit = {},
    onSharePodcast: (Podcast) -> Unit = {},
    onShareEpisode: (Episode) -> Unit = {},
    onOpenShowSettings: () -> Unit = {},
    palette: ArtworkCanvasPalette = rememberArtworkCanvasPalette(
        artworkUrl = uiState.podcast?.artworkUrl,
        fallbackTitle = uiState.podcast?.title.orEmpty(),
        seedId = uiState.podcast?.id ?: "podcast",
    ),
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
) {
    val podcast = uiState.podcast
    val latestEpisode = uiState.episodes.firstOrNull()
    var selectedFilter by remember { mutableStateOf(ShowEpisodeFilter.Episodes) }
    var sortNewestFirst by remember { mutableStateOf(true) }
    var searchExpanded by remember { mutableStateOf(false) }
    val searchFieldState = rememberTextFieldState()
    val searchQuery by remember(searchFieldState) {
        derivedStateOf { searchFieldState.text.toString() }
    }

    val detailTheme = remember(palette) {
        buildPodcastDetailTheme(palette)
    }
    val plainDescriptionCache = remember(uiState.episodes) {
        HashMap<String, String>()
    }

    val filteredEpisodes = remember(
        uiState.episodes,
        uiState.bookmarkedEpisodeIds,
        selectedFilter,
        searchQuery,
        sortNewestFirst,
        plainDescriptionCache,
    ) {
        filterShowEpisodes(
            episodes = uiState.episodes,
            bookmarkedEpisodeIds = uiState.bookmarkedEpisodeIds,
            filter = selectedFilter,
            query = searchQuery,
            sortNewestFirst = sortNewestFirst,
            plainDescriptionCache = plainDescriptionCache,
        )
    }

    val backgroundBrush = remember(detailTheme.canvasTop, detailTheme.canvasBottom) {
        Brush.verticalGradient(
            0.0f to detailTheme.canvasTop,
            0.55f to detailTheme.canvasTop,
            1.0f to detailTheme.canvasBottom,
        )
    }

    val indicatorRefreshing = uiState.isRefreshing ||
        (uiState.isLoadingPreview && uiState.episodes.isNotEmpty())
    val emptyState = resolvePodcastEmptyState(
        uiState = uiState,
        filteredEmpty = filteredEpisodes.isEmpty(),
        searchQuery = searchQuery,
        selectedFilter = selectedFilter,
    )
    val refreshIndicatorTint = if (detailTheme.isLightHeroTop) BrinkLightCanvasInk else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush),
    ) {
        LiquidGlassPullToRefreshBox(
            isRefreshing = indicatorRefreshing,
            onRefresh = onRefresh,
            isLightCanvas = detailTheme.isLightHeroTop,
            indicatorTint = refreshIndicatorTint,
            modifier = Modifier.fillMaxSize(),
        ) {
            PodcastDetailEpisodeList(
                uiState = uiState,
                podcast = podcast,
                palette = palette,
                detailTheme = detailTheme,
                latestEpisode = latestEpisode,
                filteredEpisodes = filteredEpisodes,
                emptyState = emptyState,
                selectedFilter = selectedFilter,
                sortNewestFirst = sortNewestFirst,
                searchExpanded = searchExpanded,
                searchFieldState = searchFieldState,
                bottomContentPadding = bottomContentPadding,
                onBack = onBack,
                onSharePodcast = onSharePodcast,
                onToggleSubscription = onToggleSubscription,
                onToggleStarred = onToggleStarred,
                onRefresh = onRefresh,
                onRetryPreview = onRetryPreview,
                onUnsubscribe = onUnsubscribe,
                onOpenShowSettings = onOpenShowSettings,
                onSelectFilter = { selectedFilter = it },
                onToggleSort = { sortNewestFirst = !sortNewestFirst },
                onToggleSearch = {
                    searchExpanded = !searchExpanded
                    if (!searchExpanded) searchFieldState.clearText()
                },
                onClearSearch = { searchFieldState.clearText() },
                onResetFilter = { selectedFilter = ShowEpisodeFilter.Episodes },
                onOpenEpisode = onOpenEpisode,
                onPlayEpisode = onPlayEpisode,
                onEnqueueNext = onEnqueueNext,
                onEnqueueLast = onEnqueueLast,
                onToggleBookmark = onToggleBookmark,
                onToggleEpisodeStarred = onToggleEpisodeStarred,
                onToggleEpisodePlayed = onToggleEpisodePlayed,
                onAddToPlaylist = onAddToPlaylist,
                onToggleDownload = onToggleDownload,
                onShareEpisode = onShareEpisode,
            )
        }

        AnimatedVisibility(
            visible = uiState.statusMessage != null,
            enter = fadeIn(tween(durationMillis = 180)) +
                slideInVertically(tween(durationMillis = 200)) { it / 2 },
            exit = fadeOut(tween(durationMillis = 140)) +
                slideOutVertically(tween(durationMillis = 160)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .padding(bottom = bottomContentPadding.calculateBottomPadding() + 12.dp),
        ) {
            uiState.statusMessage?.let { message ->
                PodcastStatusCard(
                    message = message,
                    theme = detailTheme,
                    isError = uiState.statusIsError,
                )
            }
        }
    }
}

private fun filterShowEpisodes(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    filter: ShowEpisodeFilter,
    query: String,
    sortNewestFirst: Boolean,
    plainDescriptionCache: MutableMap<String, String>,
): List<Episode> {
    val base = when (filter) {
        ShowEpisodeFilter.Episodes -> episodes
        ShowEpisodeFilter.InProgress -> episodes.filter { it.positionMs > 0L && !it.isPlayed }
        ShowEpisodeFilter.Bookmarks -> episodes.filter { it.id in bookmarkedEpisodeIds }
        ShowEpisodeFilter.Completed -> episodes.filter { it.isPlayed }
    }
    val trimmed = query.trim()
    val matched = if (trimmed.isEmpty()) {
        base
    } else {
        base.filter { episode ->
            if (episode.title.contains(trimmed, ignoreCase = true)) {
                true
            } else {
                val plainDescription = plainDescriptionCache.getOrPut(episode.id) {
                    stripHtmlToPlainText(episode.description)
                }
                plainDescription.contains(trimmed, ignoreCase = true)
            }
        }
    }
    return if (sortNewestFirst) {
        matched.sortedByDescending { it.publishedEpochMs }
    } else {
        matched.sortedBy { it.publishedEpochMs }
    }
}

private sealed interface PodcastEmptyState {
    data object Loading : PodcastEmptyState
    data class Error(val key: String, val message: String) : PodcastEmptyState
    data class ClearSearch(val query: String) : PodcastEmptyState
    data class ResetFilter(val filterLabel: String) : PodcastEmptyState
}

private fun resolvePodcastEmptyState(
    uiState: PodcastDetailUiState,
    filteredEmpty: Boolean,
    searchQuery: String,
    selectedFilter: ShowEpisodeFilter,
): PodcastEmptyState? = when {
    uiState.isLoadingPreview && uiState.episodes.isEmpty() -> PodcastEmptyState.Loading
    uiState.previewError != null && uiState.episodes.isEmpty() -> {
        PodcastEmptyState.Error("preview_error", uiState.previewError)
    }
    uiState.podcast == null && uiState.episodes.isEmpty() -> {
        PodcastEmptyState.Error("podcast_missing", "Show could not be loaded")
    }
    !filteredEmpty -> null
    searchQuery.isNotBlank() -> PodcastEmptyState.ClearSearch(searchQuery)
    selectedFilter != ShowEpisodeFilter.Episodes -> PodcastEmptyState.ResetFilter(selectedFilter.label)
    uiState.episodes.isEmpty() -> PodcastEmptyState.Error("feed_empty", "No episodes found in this feed")
    else -> null
}

@Composable
private fun PodcastDetailEpisodeList(
    uiState: PodcastDetailUiState,
    podcast: Podcast?,
    palette: ArtworkCanvasPalette,
    detailTheme: PodcastDetailTheme,
    latestEpisode: Episode?,
    filteredEpisodes: List<Episode>,
    emptyState: PodcastEmptyState?,
    selectedFilter: ShowEpisodeFilter,
    sortNewestFirst: Boolean,
    searchExpanded: Boolean,
    searchFieldState: TextFieldState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onSharePodcast: (Podcast) -> Unit,
    onToggleSubscription: () -> Unit,
    onToggleStarred: () -> Unit,
    onRefresh: () -> Unit,
    onRetryPreview: () -> Unit,
    onUnsubscribe: () -> Unit,
    onOpenShowSettings: () -> Unit,
    onSelectFilter: (ShowEpisodeFilter) -> Unit,
    onToggleSort: () -> Unit,
    onToggleSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onResetFilter: () -> Unit,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onEnqueueLast: (String) -> Unit,
    onToggleBookmark: (Episode) -> Unit,
    onToggleEpisodeStarred: (Episode) -> Unit,
    onToggleEpisodePlayed: (Episode) -> Unit,
    onAddToPlaylist: (Episode) -> Unit,
    onToggleDownload: (Episode) -> Unit,
    onShareEpisode: (Episode) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
    ) {
        item(key = "hero") {
            PodcastHeroHeader(
                podcast = podcast,
                palette = palette,
                theme = detailTheme,
                isSubscribed = uiState.isSubscribed,
                isUpdatingSubscription = uiState.isUpdatingSubscription,
                isRefreshing = uiState.isRefreshing,
                latestEpisode = latestEpisode,
                onBack = onBack,
                onSharePodcast = { podcast?.let(onSharePodcast) },
                onToggleSubscription = onToggleSubscription,
                onToggleStarred = onToggleStarred,
                onRefresh = onRefresh,
                onUnsubscribe = onUnsubscribe,
                onPlayLatest = { latestEpisode?.let(onPlayEpisode) },
                onOpenShowSettings = onOpenShowSettings,
            )
        }

        item(key = "metadata_strip") {
            PodcastMetadataStrip(
                podcast = podcast,
                episodes = uiState.episodes,
                theme = detailTheme,
            )
        }

        item(key = "filter_row") {
            PodcastFilterRow(
                selectedFilter = selectedFilter,
                sortNewestFirst = sortNewestFirst,
                searchExpanded = searchExpanded,
                theme = detailTheme,
                onSelectFilter = onSelectFilter,
                onToggleSort = onToggleSort,
                onToggleSearch = onToggleSearch,
            )
        }

        item(key = "inline_search") {
            AnimatedVisibility(visible = searchExpanded) {
                InlineEpisodeSearchField(
                    state = searchFieldState,
                    theme = detailTheme,
                )
            }
        }

        if (emptyState != null) {
            item(key = if (emptyState is PodcastEmptyState.Error) emptyState.key else "empty_state") {
                PodcastEmptyStateSlot(
                    emptyState = emptyState,
                    theme = detailTheme,
                    onRetry = onRetryPreview,
                    onBack = onBack,
                    onClearSearch = onClearSearch,
                    onResetFilter = onResetFilter,
                )
            }
        } else {
            itemsIndexed(
                items = filteredEpisodes,
                key = { _, ep -> ep.id },
            ) { index, episode ->
                BorderlessPodcastEpisodeRow(
                    episode = episode,
                    podcastTitle = podcast?.title.orEmpty(),
                    podcastArtworkUrl = podcast?.artworkUrl.orEmpty(),
                    theme = detailTheme,
                    showDivider = index < filteredEpisodes.lastIndex,
                    isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                    isDownloading = episode.id in uiState.downloadingEpisodeIds,
                    failureTick = uiState.downloadFailureTicks[episode.id] ?: 0,
                    onOpenEpisode = { onOpenEpisode(episode.id) },
                    onPlay = { onPlayEpisode(episode) },
                    onEnqueueNext = { onEnqueueNext(episode.id) },
                    onEnqueueLast = { onEnqueueLast(episode.id) },
                    onToggleBookmark = { onToggleBookmark(episode) },
                    onAddToPlaylist = { onAddToPlaylist(episode) },
                    onToggleStar = { onToggleEpisodeStarred(episode) },
                    onTogglePlayed = { onToggleEpisodePlayed(episode) },
                    onToggleDownload = { onToggleDownload(episode) },
                    onShareEpisode = { onShareEpisode(episode) },
                )
            }
        }
    }
}

@Composable
private fun PodcastEmptyStateSlot(
    emptyState: PodcastEmptyState,
    theme: PodcastDetailTheme,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onClearSearch: () -> Unit,
    onResetFilter: () -> Unit,
) {
    when (emptyState) {
        PodcastEmptyState.Loading -> PreviewLoadingIndicator(theme = theme)
        is PodcastEmptyState.Error -> PreviewErrorCard(
            error = emptyState.message,
            theme = theme,
            onRetry = onRetry,
            onBack = onBack,
        )
        is PodcastEmptyState.ClearSearch -> PodcastEmptyStateMessage(
            message = "No episodes matching \"${emptyState.query}\"",
            actionLabel = "Clear search",
            theme = theme,
            onAction = onClearSearch,
        )
        is PodcastEmptyState.ResetFilter -> PodcastEmptyStateMessage(
            message = "No episodes in ${emptyState.filterLabel}",
            actionLabel = "Show all episodes",
            theme = theme,
            onAction = onResetFilter,
        )
    }
}

@Composable
private fun PodcastEmptyStateMessage(
    message: String,
    actionLabel: String,
    theme: PodcastDetailTheme,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.inkSecondary,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onAction) {
            Text(actionLabel, color = theme.inkPrimary)
        }
    }
}

@Composable
private fun PreviewLoadingIndicator(theme: PodcastDetailTheme) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidActivityIndicator(
            color = theme.inkPrimary,
            size = 24.dp,
        )
    }
}

@Composable
private fun PreviewErrorCard(
    error: String,
    theme: PodcastDetailTheme,
    onRetry: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = theme.surfaceTonal,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Couldn't load episodes",
                style = MaterialTheme.typography.titleSmall,
                color = theme.inkPrimary,
            )
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = theme.inkSecondary,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry) {
                    Text("Retry", color = theme.inkPrimary)
                }
                if (onBack != null) {
                    TextButton(onClick = onBack) {
                        Text("Go Back", color = theme.inkSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun PodcastFilterRow(
    selectedFilter: ShowEpisodeFilter,
    sortNewestFirst: Boolean,
    searchExpanded: Boolean,
    theme: PodcastDetailTheme,
    onSelectFilter: (ShowEpisodeFilter) -> Unit,
    onToggleSort: () -> Unit,
    onToggleSearch: () -> Unit,
) {
    val activeFill = theme.inkPrimary.copy(alpha = 0.92f)
    val inactiveFill = theme.inkPrimary.copy(alpha = 0.14f)
    val inactiveInk = theme.inkPrimary.copy(alpha = 0.85f)

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "search_btn") {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (searchExpanded) activeFill else inactiveFill)
                    .clickable(onClick = onToggleSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = if (searchExpanded) "Close episode search" else "Search show episodes",
                    tint = if (searchExpanded) theme.inkInverted else inactiveInk,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        items(items = ShowEpisodeFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(if (selected) activeFill else inactiveFill)
                    .clickable { onSelectFilter(filter) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = filter.label,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (selected) theme.inkInverted else inactiveInk,
                )
            }
        }
        item(key = "sort_btn") {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(inactiveFill)
                    .clickable(onClick = onToggleSort)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = "Sort order",
                    tint = inactiveInk,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (sortNewestFirst) "Newest" else "Oldest",
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = inactiveInk,
                )
            }
        }
    }
}

@Composable
private fun InlineEpisodeSearchField(
    state: TextFieldState,
    theme: PodcastDetailTheme,
) {
    val hasText = state.text.isNotEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(40.dp)
            .clip(CircleShape)
            .background(theme.inkPrimary.copy(alpha = 0.14f))
            .padding(start = 14.dp, end = if (hasText) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = theme.inkSecondary,
            modifier = Modifier.size(16.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            if (!hasText) {
                Text(
                    text = "Filter episodes by title or description",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.inkSecondary,
                )
            }
            BasicTextField(
                state = state,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = theme.inkPrimary),
                cursorBrush = SolidColor(theme.inkPrimary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (hasText) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { state.clearText() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear filter",
                    tint = theme.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
