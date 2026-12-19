package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkInlinePlayCapsule
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.SystemPlatformActions
import com.brink.podcast.ui.designsystem.components.formatCapsuleMinutes
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.components.stripHtmlToPlainText
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel

private data class LibraryCapsuleFilter(
    val label: String,
    val filter: LibraryFilter,
)

private val LibraryFilterCapsules = listOf(
    LibraryCapsuleFilter(label = "Recent Releases", filter = LibraryFilter.All),
    LibraryCapsuleFilter(label = "Queue", filter = LibraryFilter.Unplayed),
    LibraryCapsuleFilter(label = "In Progress", filter = LibraryFilter.InProgress),
    LibraryCapsuleFilter(label = "Completed", filter = LibraryFilter.Starred),
)

private val LibraryModeOptions = listOf(
    LibraryLayoutMode.List,
    LibraryLayoutMode.Grid,
)

private val DownloadsAccent = Color(0xFF0A84FF)
private val InProgressAccent = Color(0xFF5E5CE6)
private val BookmarksAccent = Color(0xFFFF6B35)
private val StarredAccentDark = Color(0xFFFFD60A)
private val StarredAccentLight = Color(0xFFD99400)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    viewModel: LibraryViewModel = metroViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LibraryScreenContent(
        uiState = uiState,
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onOpenSearch = onOpenSearch,
        onToggleQuickFilter = viewModel::toggleQuickFilter,
        onResetFilter = { viewModel.selectFilter(LibraryFilter.All) },
        onToggleLayout = viewModel::toggleLayoutMode,
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryScreenContent(
    uiState: LibraryUiState,
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onToggleQuickFilter: (LibraryFilter) -> Unit,
    onResetFilter: () -> Unit,
    onToggleLayout: () -> Unit,
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val chunkedShows = remember(uiState.podcasts) { uiState.podcasts.chunked(3) }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
        ) {
            item(key = "nav_bar") {
                LibraryIosNavBar(onAddFeed = onOpenSearch)
            }

            item(key = "search_bar") {
                Spacer(Modifier.height(6.dp))
                LibrarySearchBar(onClick = onOpenSearch)
                Spacer(Modifier.height(14.dp))
            }

            item(key = "smart_collection_grid") {
                SmartCollectionGrid(
                    counts = uiState.quickCounts,
                    selectedFilter = uiState.selectedFilter,
                    onToggleFilter = onToggleQuickFilter,
                )
                Spacer(Modifier.height(14.dp))
            }

            item(key = "layout_mode_segmented") {
                BrinkIosSegmentedControl(
                    options = LibraryModeOptions,
                    selectedOption = uiState.layoutMode,
                    labelFor = { mode ->
                        when (mode) {
                            LibraryLayoutMode.List -> "Episodes"
                            LibraryLayoutMode.Grid -> "Shows (${uiState.podcasts.size})"
                        }
                    },
                    onSelect = { selected ->
                        if (selected != uiState.layoutMode) {
                            onToggleLayout()
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(14.dp))
            }

            uiState.errorMessage?.let { error ->
                item(key = "error") {
                    LibraryErrorBanner(error = error, onDismiss = onDismissError)
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (uiState.layoutMode == LibraryLayoutMode.Grid) {
                if (uiState.podcasts.isEmpty()) {
                    item(key = "empty_shows") {
                        LibraryEmptyState(
                            selectedFilter = uiState.selectedFilter,
                            onOpenSearch = onOpenSearch,
                            onResetFilter = onResetFilter,
                        )
                    }
                } else {
                    item(key = "shows_section_header") {
                        Text(
                            text = if (uiState.selectedFilter == LibraryFilter.All) {
                                "Followed Shows"
                            } else {
                                uiState.selectedFilter.displayLabel()
                            },
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    // Hoisted below via remember(uiState.podcasts)
                    itemsIndexed(
                        items = chunkedShows,
                        key = { rowIndex, row -> "show_row_${rowIndex}_${row.firstOrNull()?.id}" },
                    ) { _, rowShows ->
                        ShowsShelfRow(
                            shows = rowShows,
                            onOpenPodcast = onOpenPodcast,
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }
            } else {
                item(key = "filter_capsules") {
                    FilterCapsuleRow(
                        selectedFilter = uiState.selectedFilter,
                        onSelectFilter = { filter ->
                            if (filter == LibraryFilter.All) {
                                onResetFilter()
                            } else {
                                onToggleQuickFilter(filter)
                            }
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                }

                if (uiState.filteredEpisodes.isEmpty()) {
                    item(key = "empty_state") {
                        LibraryEmptyState(
                            selectedFilter = uiState.selectedFilter,
                            onOpenSearch = onOpenSearch,
                            onResetFilter = onResetFilter,
                        )
                    }
                } else {
                    item(key = "date_group_header") {
                        Text(
                            text = if (uiState.selectedFilter == LibraryFilter.All) {
                                "Latest Episodes"
                            } else {
                                uiState.selectedFilter.displayLabel()
                            },
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 25.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }

                    itemsIndexed(
                        items = uiState.filteredEpisodes,
                        key = { _, ep -> "ep_${ep.id}" },
                    ) { index, episode ->
                        BorderlessEpisodeRow(
                            episode = episode,
                            publishedLabel = formatEpisodePublishedLabel(episode.publishedEpochMs),
                            showBottomDivider = index < uiState.filteredEpisodes.lastIndex,
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryIosNavBar(
    onAddFeed: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val glassBg = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f)
    val rimBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.White, Color.Black.copy(alpha = 0.10f)),
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Library",
            style = TextStyle(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
            color = colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(glassBg)
                .border(width = 0.75.dp, brush = rimBrush, shape = CircleShape)
                .clickable(onClick = onAddFeed),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add podcast or RSS feed",
                tint = colors.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun LibrarySearchBar(
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isDark) Color(0xFF1C1C1E) else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "Search podcast episodes",
            style = TextStyle(
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SmartCollectionGrid(
    counts: LibraryQuickCounts,
    selectedFilter: LibraryFilter,
    onToggleFilter: (LibraryFilter) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val starredAccent = if (isDark) StarredAccentDark else StarredAccentLight

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartCollectionTile(
                title = "Downloads",
                subtitle = "${counts.downloads} episodes",
                icon = Icons.Rounded.DownloadForOffline,
                accentColor = DownloadsAccent,
                selected = selectedFilter == LibraryFilter.Downloaded,
                onClick = { onToggleFilter(LibraryFilter.Downloaded) },
                modifier = Modifier.weight(1f),
            )
            SmartCollectionTile(
                title = "In Progress",
                subtitle = "${counts.inProgress} in progress",
                icon = Icons.Rounded.Schedule,
                accentColor = InProgressAccent,
                selected = selectedFilter == LibraryFilter.InProgress,
                onClick = { onToggleFilter(LibraryFilter.InProgress) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartCollectionTile(
                title = "Bookmarks",
                subtitle = "${counts.bookmarks} notes",
                icon = Icons.Rounded.Bookmark,
                accentColor = BookmarksAccent,
                selected = selectedFilter == LibraryFilter.Bookmarks,
                onClick = { onToggleFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
            SmartCollectionTile(
                title = "Starred",
                subtitle = "${counts.starred} items",
                icon = Icons.Rounded.Star,
                accentColor = starredAccent,
                selected = selectedFilter == LibraryFilter.Starred,
                onClick = { onToggleFilter(LibraryFilter.Starred) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SmartCollectionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(20.dp)
    val border = if (selected) {
        BorderStroke(1.25.dp, accentColor)
    } else if (isDark) {
        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.05f))
    } else {
        BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.04f))
    }

    Surface(
        modifier = modifier
            .height(90.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (isDark) Color(0xFF1C1C1E) else Color.White,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(17.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.sp,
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
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ShowsShelfRow(
    shows: List<Podcast>,
    onOpenPodcast: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        shows.forEach { podcast ->
            ShowCoverTile(
                podcast = podcast,
                onClick = { onOpenPodcast(podcast.id) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat((3 - shows.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ShowCoverTile(
    podcast: Podcast,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalBrinkColors.current
    val coverShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(coverShape)
                .border(0.5.dp, colors.hairline, coverShape),
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.id,
                podcastTitle = podcast.title,
                contentDescription = podcast.title,
                modifier = Modifier.fillMaxSize(),
            )
            if (podcast.unplayedCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = podcast.unplayedCount.toString(),
                        style = tabularTextStyle(
                            TextStyle(
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ),
                        color = Color.White,
                    )
                }
            }
        }
        Text(
            text = podcast.title,
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FilterCapsuleRow(
    selectedFilter: LibraryFilter,
    onSelectFilter: (LibraryFilter) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = LocalBrinkColors.current

    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryFilterCapsules.size) { index ->
                val item = LibraryFilterCapsules[index]
                val selected = selectedFilter == item.filter
                val containerColor = when {
                    selected && isDark -> Color(0xFF3A3A3C)
                    selected -> Color(0xFF1C1C1E)
                    else -> colors.surfaceGrouped
                }
                val labelColor = if (selected) Color.White else colors.textSecondary
                val border = if (selected) null else BorderStroke(0.5.dp, colors.hairline)

                Surface(
                    shape = RoundedCornerShape(17.dp),
                    color = containerColor,
                    border = border,
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .clickable { onSelectFilter(item.filter) },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = item.label,
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        val edgeFadeBrush = remember(colors.bgCanvas) {
            Brush.horizontalGradient(
                colors = listOf(
                    colors.bgCanvas.copy(alpha = 0f),
                    colors.bgCanvas,
                ),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(20.dp)
                .height(36.dp)
                .background(edgeFadeBrush),
        )
    }
}

@Composable
private fun BorderlessEpisodeRow(
    episode: Episode,
    publishedLabel: String,
    showBottomDivider: Boolean,
    onOpenPodcast: () -> Unit,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    val remainingLabel = formatCapsuleMinutes(
        ms = if (episode.positionMs > 0L && !episode.isPlayed) episode.remainingMs else episode.durationMs,
    )
    val subtitle = if (publishedLabel.isNotBlank()) {
        "${episode.podcastTitle} · $publishedLabel"
    } else {
        episode.podcastTitle
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    podcastTitle = episode.podcastTitle,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPodcast),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = episode.title,
                        style = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            val plainDescription = remember(episode.description) {
                stripHtmlToPlainText(episode.description)
            }
            if (plainDescription.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plainDescription,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrinkInlinePlayCapsule(
                    durationLabel = remainingLabel,
                    progressFraction = episode.progressFraction,
                    onClick = onPlay,
                )
                Spacer(Modifier.weight(1f))
                CircularRowActionButton(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Play next",
                    onClick = onEnqueueNext,
                )
                Spacer(Modifier.width(8.dp))
                val context = LocalContext.current
                var showRowMenu by remember { mutableStateOf(false) }
                Box {
                    CircularRowActionButton(
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = "Episode options",
                        onClick = { showRowMenu = true },
                    )
                    DropdownMenu(
                        expanded = showRowMenu,
                        onDismissRequest = { showRowMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Episode Details") },
                            onClick = {
                                showRowMenu = false
                                onOpenEpisode()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Share Episode") },
                            onClick = {
                                showRowMenu = false
                                SystemPlatformActions.shareEpisode(context, episode)
                            },
                        )
                    }
                }
            }
        }

        if (showBottomDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = colors.hairlineCanvas,
            )
        }
    }
}

@Composable
private fun CircularRowActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.surfaceGrouped)
            .border(width = 0.5.dp, color = colors.hairline, shape = CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textSecondary,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun LibraryErrorBanner(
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

@Composable
private fun LibraryEmptyState(
    selectedFilter: LibraryFilter,
    onOpenSearch: () -> Unit,
    onResetFilter: () -> Unit,
) {
    val colors = LocalBrinkColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceGrouped,
        border = BorderStroke(0.5.dp, colors.hairline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Your library is quiet"
                } else {
                    "No ${selectedFilter.displayLabel().lowercase()} items"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Subscribe via the podcast directory, paste any RSS feed URL, or import an OPML file."
                } else {
                    "Try switching back to Recent Releases to browse every episode."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            if (selectedFilter == LibraryFilter.All) {
                TextButton(onClick = onOpenSearch) {
                    Text("Discover or Add RSS Feed", color = colors.accentBrink)
                }
            } else {
                TextButton(onClick = onResetFilter) {
                    Text("Show All", color = colors.accentBrink)
                }
            }
        }
    }
}

private fun formatEpisodePublishedLabel(publishedEpochMs: Long): String {
    return formatEditorialDate(publishedEpochMs)
}

private fun LibraryFilter.displayLabel(): String = when (this) {
    LibraryFilter.All -> "Recent Releases"
    LibraryFilter.InProgress -> "In Progress"
    LibraryFilter.Downloaded -> "Downloads"
    LibraryFilter.Bookmarks -> "Bookmarks"
    LibraryFilter.Unplayed -> "Queue"
    LibraryFilter.Starred -> "Starred"
}
