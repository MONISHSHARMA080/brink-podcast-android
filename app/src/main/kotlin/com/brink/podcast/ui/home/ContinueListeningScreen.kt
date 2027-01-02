package com.brink.podcast.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import com.brink.podcast.ui.library.LiquidAddToPlaylistOverlay
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

private val ContinuePageTitleStyle = TextStyle(
    fontSize = 30.sp,
    lineHeight = 36.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.45).sp,
)

private val ContinuePageCountStyle = tabularTextStyle(
    TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun ContinueListeningScreen(
    onBack: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
    viewModel: HomeViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ContinueListeningScreenContent(
        episodes = uiState.continueListening,
        bookmarkedEpisodeIds = uiState.bookmarkedEpisodeIds,
        isRefreshing = uiState.isRefreshing,
        onBack = onBack,
        onRefresh = viewModel::refreshAll,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleBookmark = viewModel::toggleBookmark,
        playlists = uiState.playlists,
        downloadingEpisodeIds = uiState.downloadingEpisodeIds,
        onEnqueueLast = viewModel::enqueueLast,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onToggleDownload = viewModel::toggleDownload,
        onAddEpisodeToPlaylist = viewModel::addEpisodeToPlaylist,
        onCreatePlaylistAndAddEpisode = viewModel::createPlaylistAndAddEpisode,
        bottomContentPadding = bottomContentPadding,
        onModalOverlayVisibilityChanged = onModalOverlayVisibilityChanged,
    )
}

@Composable
internal fun ContinueListeningScreenContent(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onToggleBookmark: (Episode) -> Unit,
    modifier: Modifier = Modifier,
    playlists: List<Playlist> = emptyList(),
    downloadingEpisodeIds: Set<String> = emptySet(),
    onEnqueueLast: (String) -> Unit = {},
    onToggleStarred: (Episode) -> Unit = {},
    onTogglePlayed: (Episode) -> Unit = {},
    onToggleDownload: (Episode) -> Unit = {},
    onAddEpisodeToPlaylist: (String, String) -> Unit = { _, _ -> },
    onCreatePlaylistAndAddEpisode: (String, String) -> Unit = { _, _ -> },
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 148.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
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

    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            isLightCanvas = !isDark,
            indicatorTint = colors.textPrimary,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop)
                .background(colors.bgCanvas),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding()),
            ) {
                item(key = "continue_nav_header") {
                    ContinueListeningHeader(
                        episodeCount = episodes.size,
                        onBack = onBack,
                    )
                }

                if (episodes.isEmpty()) {
                    item(key = "continue_empty") {
                        ContinueListeningEmptyCard()
                    }
                } else {
                    itemsIndexed(
                        items = episodes,
                        key = { _, ep -> "continue_all_${ep.id}" },
                    ) { index, episode ->
                        val publishedLabel = remember(episode.publishedEpochMs) {
                            formatEditorialDate(episode.publishedEpochMs)
                        }
                        BrinkEpisodeCard(
                            episode = episode,
                            publishedLabel = publishedLabel,
                            showBottomDivider = index < episodes.lastIndex,
                            isBookmarked = episode.id in bookmarkedEpisodeIds,
                            isDownloading = episode.id in downloadingEpisodeIds,
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                            onEnqueueLast = { onEnqueueLast(episode.id) },
                            onToggleBookmark = { onToggleBookmark(episode) },
                            onToggleDownload = { onToggleDownload(episode) },
                            onToggleStar = { onToggleStarred(episode) },
                            onTogglePlayed = { onTogglePlayed(episode) },
                            onAddToPlaylist = { addToPlaylistEpisode = episode },
                        )
                    }
                }
            }
        }

        LiquidAddToPlaylistOverlay(
            visible = addToPlaylistEpisode != null,
            backdrop = screenBackdrop,
            tintColor = colors.bgCanvas,
            isLightArtwork = !isDark,
            playlists = playlists,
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

@Composable
private fun ContinueListeningHeader(
    episodeCount: Int,
    onBack: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val buttonBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val countLabel = if (episodeCount == 1) "1 episode in progress" else "$episodeCount episodes in progress"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceGrouped)
                .border(width = 0.75.dp, color = buttonBorder, shape = CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Back",
                    onClick = onBack,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Back",
                tint = colors.textPrimary,
                modifier = Modifier.size(26.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Continue Listening",
            style = ContinuePageTitleStyle,
            color = colors.textPrimary,
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = countLabel,
            style = ContinuePageCountStyle,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ContinueListeningEmptyCard() {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "All caught up",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Episodes you start listening to will appear here until you finish them.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
    }
}
