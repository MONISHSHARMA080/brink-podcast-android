package com.brink.podcast.ui.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.artworkBrushFor
import com.brink.podcast.ui.designsystem.components.formatHeroRemaining
import com.brink.podcast.ui.designsystem.components.formatRemaining
import androidx.compose.ui.unit.sp
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.brink.podcast.ui.designsystem.theme.tabularTextStyle
import dev.zacsweers.metrox.viewmodel.metroViewModel

private val TileDownloadsColor = Color(0xFF0A84FF)
private val TileBookmarksColor = Color(0xFFFF9F0A)
private val TileStarredColor = Color(0xFFAF52DE)
private val TileInProgressColor = Color(0xFF30D158)
private val LightGroupedCanvas = Color(0xFFF2F2F7)
private val LightTileHairline = Color(0x12000000)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 176.dp),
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
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 176.dp),
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val canvasColor = if (isDark) MaterialTheme.colorScheme.background else LightGroupedCanvas

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomContentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "header") {
                LibraryEditorialHeader(
                    layoutMode = uiState.layoutMode,
                    isRefreshing = uiState.isRefreshing,
                    onToggleLayout = onToggleLayout,
                    onRefresh = onRefresh,
                    onAddFeed = onOpenSearch,
                )
            }

            item(key = "quick_access_grid") {
                QuickAccessTileGrid(
                    counts = uiState.quickCounts,
                    selectedFilter = uiState.selectedFilter,
                    onToggleFilter = onToggleQuickFilter,
                )
            }

            uiState.errorMessage?.let { error ->
                item(key = "error") {
                    LibraryErrorBanner(error = error, onDismiss = onDismissError)
                }
            }

            val heroEpisode = uiState.continueListening.firstOrNull()
            if (heroEpisode != null && uiState.selectedFilter == LibraryFilter.All) {
                item(key = "hero_continue_listening") {
                    HeroContinueListeningCard(
                        episode = heroEpisode,
                        onPlay = { onPlayEpisode(heroEpisode) },
                        onOpenEpisode = { onOpenEpisode(heroEpisode.id) },
                    )
                }
            }

            if (uiState.podcasts.isEmpty() && uiState.filteredEpisodes.isEmpty()) {
                item(key = "empty_state") {
                    LibraryEmptyState(
                        selectedFilter = uiState.selectedFilter,
                        onOpenSearch = onOpenSearch,
                        onResetFilter = onResetFilter,
                    )
                }
            } else {
                if (uiState.podcasts.isNotEmpty()) {
                    item(key = "shows_header") {
                        SectionHeading(
                            title = "Shows",
                            subtitle = "${uiState.podcasts.size} subscribed",
                        )
                    }

                    when (uiState.layoutMode) {
                        LibraryLayoutMode.Grid -> {
                            val rows = uiState.podcasts.chunked(3)
                            items(
                                items = rows,
                                key = { row -> "grid_${row.joinToString("_") { it.id }}" },
                            ) { rowPodcasts ->
                                PodcastGridRow(
                                    podcasts = rowPodcasts,
                                    onOpenPodcast = onOpenPodcast,
                                )
                            }
                        }

                        LibraryLayoutMode.List -> {
                            items(
                                items = uiState.podcasts,
                                key = { "list_${it.id}" },
                            ) { podcast ->
                                PodcastListRow(
                                    podcast = podcast,
                                    onOpenPodcast = { onOpenPodcast(podcast.id) },
                                )
                            }
                        }
                    }
                }

                if (uiState.filteredEpisodes.isNotEmpty()) {
                    item(key = "episodes_header") {
                        val heading = if (uiState.selectedFilter == LibraryFilter.All) {
                            "Recent Episodes"
                        } else {
                            "${uiState.selectedFilter.displayLabel()} Episodes"
                        }
                        SectionHeading(
                            title = heading,
                            subtitle = "${uiState.filteredEpisodes.size} episodes",
                        )
                    }
                    items(
                        items = uiState.filteredEpisodes,
                        key = { "ep_${it.id}" },
                    ) { episode ->
                        LibraryEpisodeRow(
                            episode = episode,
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
private fun QuickAccessTileGrid(
    counts: LibraryQuickCounts,
    selectedFilter: LibraryFilter,
    onToggleFilter: (LibraryFilter) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickAccessTile(
                title = "Downloads",
                count = counts.downloads,
                icon = Icons.Rounded.DownloadDone,
                accentColor = TileDownloadsColor,
                selected = selectedFilter == LibraryFilter.Downloaded,
                onClick = { onToggleFilter(LibraryFilter.Downloaded) },
                modifier = Modifier.weight(1f),
            )
            QuickAccessTile(
                title = "Bookmarks",
                count = counts.bookmarks,
                icon = Icons.Rounded.Bookmark,
                accentColor = TileBookmarksColor,
                selected = selectedFilter == LibraryFilter.Bookmarks,
                onClick = { onToggleFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickAccessTile(
                title = "Starred",
                count = counts.starred,
                icon = Icons.Rounded.Star,
                accentColor = TileStarredColor,
                selected = selectedFilter == LibraryFilter.Starred,
                onClick = { onToggleFilter(LibraryFilter.Starred) },
                modifier = Modifier.weight(1f),
            )
            QuickAccessTile(
                title = "In Progress",
                count = counts.inProgress,
                icon = Icons.Rounded.Schedule,
                accentColor = TileInProgressColor,
                selected = selectedFilter == LibraryFilter.InProgress,
                onClick = { onToggleFilter(LibraryFilter.InProgress) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val containerColor = when {
        selected -> accentColor.copy(alpha = 0.16f)
        isDark -> MaterialTheme.colorScheme.surface
        else -> Color.White
    }
    val borderStroke = when {
        selected -> BorderStroke(1.5.dp, accentColor.copy(alpha = 0.65f))
        isDark -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        else -> BorderStroke(1.dp, LightTileHairline)
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = borderStroke,
        tonalElevation = if (selected) 0.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = count.toString(),
                    style = tabularTextStyle(MaterialTheme.typography.titleLarge),
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroContinueListeningCard(
    episode: Episode,
    onPlay: () -> Unit,
    onOpenEpisode: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(artworkBrushFor(episode.podcastId))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.24f),
                        Color.Black.copy(alpha = 0.62f),
                    ),
                ),
            )
            .clickable(onClick = onOpenEpisode),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ArtworkImage(
                    url = episode.effectiveArtworkUrl,
                    seedId = episode.podcastId,
                    contentDescription = episode.title,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    fallbackIconSize = 30.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "CONTINUE LISTENING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.podcastTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { episode.progressFraction },
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                drawStopIndicator = {},
                gapSize = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPlay),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume episode",
                            tint = Color(0xFF141418),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = formatHeroRemaining(episode.remainingMs),
                            style = tabularTextStyle(MaterialTheme.typography.labelLarge),
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF141418),
                        )
                    }
                }
                Text(
                    text = "${(episode.progressFraction * 100).toInt()}% played",
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun LibraryErrorBanner(
    error: String,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun LibraryEditorialHeader(
    layoutMode: LibraryLayoutMode,
    isRefreshing: Boolean,
    onToggleLayout: () -> Unit,
    onRefresh: () -> Unit,
    onAddFeed: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Library",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onRefresh, enabled = !isRefreshing) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh RSS feeds",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleLayout) {
            Icon(
                imageVector = if (layoutMode == LibraryLayoutMode.Grid) {
                    Icons.AutoMirrored.Rounded.ViewList
                } else {
                    Icons.Rounded.GridView
                },
                contentDescription = "Toggle grid or list view",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onAddFeed) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Add podcast or RSS feed",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun PodcastGridRow(
    podcasts: List<Podcast>,
    onOpenPodcast: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        podcasts.forEach { podcast ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenPodcast(podcast.id) },
            ) {
                Box {
                    ArtworkImage(
                        url = podcast.artworkUrl,
                        seedId = podcast.id,
                        contentDescription = podcast.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    if (podcast.unplayedCount > 0) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = podcast.unplayedCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = podcast.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = podcast.author,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        repeat(3 - podcasts.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodcastListRow(
    podcast: Podcast,
    onOpenPodcast: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPodcast),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = podcast.artworkUrl,
                seedId = podcast.id,
                contentDescription = podcast.title,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp)),
                fallbackIconSize = 26.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = podcast.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (podcast.isStarred) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Starred",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = podcast.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (podcast.unplayedCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${podcast.unplayedCount} unplayed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryEpisodeRow(
    episode: Episode,
    onOpenEpisode: () -> Unit,
    onPlay: () -> Unit,
    onEnqueueNext: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenEpisode),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArtworkImage(
                url = episode.effectiveArtworkUrl,
                seedId = episode.podcastId,
                contentDescription = episode.title,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp)),
                fallbackIconSize = 22.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.podcastTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatRemaining(episode.remainingMs),
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEnqueueNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    contentDescription = "Play next",
                )
            }
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play episode",
                    tint = MaterialTheme.colorScheme.primary,
                )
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Your library is quiet"
                } else {
                    "No ${selectedFilter.displayLabel().lowercase()} items"
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = if (selectedFilter == LibraryFilter.All) {
                    "Subscribe via the podcast directory, paste any RSS feed URL, or import an OPML file."
                } else {
                    "Try switching back to All to browse every show in your library."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            if (selectedFilter == LibraryFilter.All) {
                TextButton(onClick = onOpenSearch) {
                    Text("Discover or Add RSS Feed")
                }
            } else {
                TextButton(onClick = onResetFilter) {
                    Text("Show All")
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun LibraryFilter.displayLabel(): String = when (this) {
    LibraryFilter.All -> "All"
    LibraryFilter.InProgress -> "In Progress"
    LibraryFilter.Downloaded -> "Downloads"
    LibraryFilter.Bookmarks -> "Bookmarks"
    LibraryFilter.Unplayed -> "Unplayed"
    LibraryFilter.Starred -> "Starred"
}
