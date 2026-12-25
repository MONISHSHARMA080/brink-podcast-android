package com.brink.podcast.ui.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    viewModel: HomeViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onOpenUpNext = onOpenUpNext,
        onOpenLibrary = onOpenLibrary,
        onOpenSearch = onOpenSearch,
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onToggleBookmark = viewModel::toggleBookmark,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
    )
}

@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenUpNext: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleBookmark: (Episode) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 172.dp),
    initialHeroPage: Int = 0,
    initialHeroPageOffsetFraction: Float = 0f,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val pagerState = rememberLoopingHeroPagerState(
        cardCount = uiState.upNextCards.size,
        initialRealPage = initialHeroPage,
        initialPageOffsetFraction = initialHeroPageOffsetFraction,
    )
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val maxWidth = with(density) { containerSize.width.toDp() }
    val maxHeight = with(density) { containerSize.height.toDp() }
    val heroStageHeight = (maxWidth + 156.dp).coerceIn(480.dp, (maxHeight * 0.63f).coerceAtLeast(480.dp))
    val continueCardWidth = (maxWidth * 0.68f).coerceIn(220.dp, 300.dp)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val scrollToEpisodesBelow: () -> Unit = {
        val targetIndex = computeBelowEpisodesItemIndex(uiState)
        if (targetIndex != null) {
            coroutineScope.launch {
                listState.animateScrollToItem(targetIndex)
            }
        } else {
            onOpenUpNext()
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
            modifier = Modifier.fillMaxSize(),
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
                            onScrollToUpNext = scrollToEpisodesBelow,
                            onOpenEpisode = onOpenEpisode,
                            onOpenPodcast = onOpenPodcast,
                            onPlayEpisode = onPlayEpisode,
                            onEnqueueNext = onEnqueueNext,
                            onToggleBookmark = onToggleBookmark,
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                } else {
                    item(key = "home_header") {
                        HomeTopBar()
                    }
                }

                uiState.errorMessage?.let { error ->
                    item(key = "home_error") {
                        HomeErrorBanner(error = error, onDismiss = onDismissError)
                        Spacer(Modifier.height(10.dp))
                    }
                }

                if (uiState.upNextCards.isEmpty()) {
                    item(key = "home_empty") {
                        HomeEmptyCard(onOpenSearch = onOpenSearch)
                        Spacer(Modifier.height(20.dp))
                    }
                }

                item(key = "quick_stacks") {
                    val recentArtwork = uiState.recentReleases.firstOrNull()
                    val inProgressArtwork = uiState.continueListening.firstOrNull {
                        it.podcastId != recentArtwork?.podcastId
                    } ?: uiState.continueListening.firstOrNull()
                    HomeQuickStackRow(
                        recentCount = uiState.recentReleases.size,
                        inProgressCount = uiState.continueListening.size,
                        recentArtwork = recentArtwork,
                        inProgressArtwork = inProgressArtwork,
                        onOpenLibrary = onOpenLibrary,
                    )
                    Spacer(Modifier.height(20.dp))
                }

                if (uiState.continueListening.isNotEmpty()) {
                    item(key = "continue_header") {
                        Text(
                            text = "Continue Listening",
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    item(key = "continue_shelf") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = uiState.continueListening,
                                key = { "continue_${it.id}" },
                            ) { episode ->
                                ContinueListeningCard(
                                    episode = episode,
                                    cardWidth = continueCardWidth,
                                    onOpenEpisode = { onOpenEpisode(episode.id) },
                                    onPlay = { onPlayEpisode(episode) },
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                    }
                }

                if (uiState.recentReleases.isNotEmpty()) {
                    item(key = "recent_header") {
                        Row(
                            modifier = Modifier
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
                        Spacer(Modifier.height(4.dp))
                    }

                    itemsIndexed(
                        items = uiState.recentReleases,
                        key = { _, ep -> "home_recent_${ep.id}" },
                    ) { index, episode ->
                        BrinkEpisodeCard(
                            episode = episode,
                            showBottomDivider = index < uiState.recentReleases.lastIndex,
                            isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                            onToggleBookmark = { onToggleBookmark(episode) },
                        )
                    }
                }
            }
        }
    }
}

private fun computeBelowEpisodesItemIndex(uiState: HomeUiState): Int? {
    var index = 1
    if (uiState.errorMessage != null) index += 1
    if (uiState.upNextCards.isEmpty()) index += 1
    index += 1
    if (uiState.continueListening.isNotEmpty()) {
        val continueHeaderIndex = index
        index += 2
        if (uiState.recentReleases.isEmpty()) return continueHeaderIndex
    }
    return if (uiState.recentReleases.isNotEmpty()) index else null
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
private fun HomeQuickStackRow(
    recentCount: Int,
    inProgressCount: Int,
    recentArtwork: Episode?,
    inProgressArtwork: Episode?,
    onOpenLibrary: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeStackCard(
            title = "Recent Releases",
            subtitle = "$recentCount episodes",
            episode = recentArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
        HomeStackCard(
            title = "In Progress",
            subtitle = "$inProgressCount episodes",
            episode = inProgressArtwork,
            onClick = onOpenLibrary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeStackCard(
    title: String,
    subtitle: String,
    episode: Episode?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(20.dp)
    val containerColor = colors.surfaceGrouped
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (episode != null) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = title,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = tabularTextStyle(
                        TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                    ),
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ContinueListeningCard(
    episode: Episode,
    cardWidth: Dp,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val shape = RoundedCornerShape(18.dp)
    val remainingLabel = remember(episode.remainingMs) { formatCapsuleMinutes(ms = episode.remainingMs) }

    Surface(
        modifier = Modifier
            .width(cardWidth)
            .clip(shape)
            .clickable(onClick = onOpenEpisode),
        shape = shape,
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.podcastTitle,
                        style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            BrinkInlinePlayCapsule(
                durationLabel = "$remainingLabel left",
                progressFraction = episode.progressFraction,
                onClick = onPlay,
            )
        }
    }
}

@Composable
private fun HomeEmptyCard(onOpenSearch: () -> Unit) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Welcome to Brink",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "Follow a few shows to fill your Up Next carousel and latest releases.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            TextButton(onClick = onOpenSearch) {
                Text("Discover Podcasts", color = colors.accentBrink)
            }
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
