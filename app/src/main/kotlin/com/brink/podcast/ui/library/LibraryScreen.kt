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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.ArtworkImage
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.BrinkBookmarksAccent
import com.brink.podcast.ui.designsystem.theme.BrinkDownloadsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkPlaylistsAccent
import com.brink.podcast.ui.designsystem.theme.BrinkStarredAccentDark
import com.brink.podcast.ui.designsystem.theme.BrinkStarredAccentLight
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
    LibraryCapsuleFilter(label = "Unplayed", filter = LibraryFilter.Unplayed),
    LibraryCapsuleFilter(label = "In Progress", filter = LibraryFilter.InProgress),
    LibraryCapsuleFilter(label = "Starred", filter = LibraryFilter.Starred),
)

private val LibraryModeOptions = listOf(
    LibraryLayoutMode.List,
    LibraryLayoutMode.Grid,
)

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
        onToggleBookmark = viewModel::toggleBookmark,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onSelectPlaylist = viewModel::selectPlaylist,
        onCreatePlaylist = viewModel::createPlaylist,
        onCreatePlaylistAndAddEpisode = viewModel::createPlaylistAndAddEpisode,
        onRenamePlaylist = viewModel::renamePlaylist,
        onDeletePlaylist = viewModel::deletePlaylist,
        onAddEpisodeToPlaylist = viewModel::addEpisodeToPlaylist,
        onRemoveEpisodeFromPlaylist = viewModel::removeEpisodeFromPlaylist,
        onPlayPlaylist = viewModel::playPlaylist,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
    )
}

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
    modifier: Modifier = Modifier,
    onToggleBookmark: (Episode) -> Unit = {},
    onToggleStarred: (Episode) -> Unit = {},
    onTogglePlayed: (Episode) -> Unit = {},
    onSelectPlaylist: (String?) -> Unit = {},
    onCreatePlaylist: (String) -> Unit = {},
    onCreatePlaylistAndAddEpisode: (String, String) -> Unit = { _, _ -> },
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onAddEpisodeToPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveEpisodeFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onPlayPlaylist: (List<Episode>) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var addToPlaylistEpisodeId by remember { mutableStateOf<String?>(null) }

    LibraryPlaylistDialogs(
        playlists = uiState.playlists,
        showCreatePlaylistDialog = showCreatePlaylistDialog,
        renamingPlaylist = renamingPlaylist,
        addToPlaylistEpisodeId = addToPlaylistEpisodeId,
        onDismissCreate = { showCreatePlaylistDialog = false },
        onCreatePlaylist = { name ->
            onCreatePlaylist(name)
            showCreatePlaylistDialog = false
        },
        onDismissRename = { renamingPlaylist = null },
        onRenamePlaylist = { id, newName ->
            onRenamePlaylist(id, newName)
            renamingPlaylist = null
        },
        onDismissAddToPlaylist = { addToPlaylistEpisodeId = null },
        onAddEpisodeToPlaylist = { playlistId, episodeId ->
            onAddEpisodeToPlaylist(playlistId, episodeId)
            addToPlaylistEpisodeId = null
        },
        onCreatePlaylistAndAddEpisode = { name, episodeId ->
            onCreatePlaylistAndAddEpisode(name, episodeId)
            addToPlaylistEpisodeId = null
        },
    )

    val windowSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val windowWidthDp = with(density) { windowSize.width.toDp() }
    val showColumns = (windowWidthDp / 120.dp).toInt().coerceIn(3, 6)
    val chunkedShows = remember(uiState.podcasts, showColumns, uiState.layoutMode) {
        if (uiState.layoutMode == LibraryLayoutMode.Grid) {
            uiState.podcasts.chunked(showColumns)
        } else {
            emptyList()
        }
    }

    LiquidGlassPullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        isLightCanvas = !isDark,
        indicatorTint = colors.textPrimary,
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

            if (uiState.selectedFilter == LibraryFilter.Playlists) {
                playlistsLazySection(
                    uiState = uiState,
                    callbacks = PlaylistSectionCallbacks(
                        onSelectPlaylist = onSelectPlaylist,
                        onCreatePlaylist = { showCreatePlaylistDialog = true },
                        onRenamePlaylist = { renamingPlaylist = it },
                        onDeletePlaylist = onDeletePlaylist,
                        onPlayPlaylist = onPlayPlaylist,
                        onPlayEpisode = onPlayEpisode,
                        onOpenEpisode = onOpenEpisode,
                        onRemoveEpisodeFromPlaylist = onRemoveEpisodeFromPlaylist,
                    ),
                )
            } else if (uiState.layoutMode == LibraryLayoutMode.Grid) {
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

                    items(
                        items = chunkedShows,
                        key = { row -> "show_row_${row.joinToString("_") { it.id }}" },
                    ) { rowShows ->
                        ShowsShelfRow(
                            shows = rowShows,
                            columns = showColumns,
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
                        val publishedLabel = remember(episode.publishedEpochMs) {
                            formatEditorialDate(episode.publishedEpochMs)
                        }
                        BrinkEpisodeCard(
                            episode = episode,
                            publishedLabel = publishedLabel,
                            showBottomDivider = index < uiState.filteredEpisodes.lastIndex,
                            isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                            onOpenPodcast = { onOpenPodcast(episode.podcastId) },
                            onOpenEpisode = { onOpenEpisode(episode.id) },
                            onPlay = { onPlayEpisode(episode) },
                            onEnqueueNext = { onEnqueueNext(episode.id) },
                            onToggleBookmark = { onToggleBookmark(episode) },
                            onToggleStar = { onToggleStarred(episode) },
                            onTogglePlayed = { onTogglePlayed(episode) },
                            onAddToPlaylist = { addToPlaylistEpisodeId = episode.id },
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
    val glassBg = colors.surfaceGrouped.copy(alpha = if (isDark) 0.85f else 0.90f)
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
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceGrouped)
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
    val starredAccent = if (isDark) BrinkStarredAccentDark else BrinkStarredAccentLight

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
                accentColor = BrinkDownloadsAccent,
                selected = selectedFilter == LibraryFilter.Downloaded,
                onClick = { onToggleFilter(LibraryFilter.Downloaded) },
                modifier = Modifier.weight(1f),
            )
            SmartCollectionTile(
                title = "Bookmarks",
                subtitle = "${counts.bookmarks} notes",
                icon = Icons.Rounded.Bookmark,
                accentColor = BrinkBookmarksAccent,
                selected = selectedFilter == LibraryFilter.Bookmarks,
                onClick = { onToggleFilter(LibraryFilter.Bookmarks) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmartCollectionTile(
                title = "Playlists",
                subtitle = if (counts.playlists == 1) "1 playlist" else "${counts.playlists} playlists",
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                accentColor = BrinkPlaylistsAccent,
                selected = selectedFilter == LibraryFilter.Playlists,
                onClick = { onToggleFilter(LibraryFilter.Playlists) },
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
        onClick = onClick,
        modifier = modifier.heightIn(min = 90.dp),
        shape = shape,
        color = colors.surfaceGrouped,
        border = border,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp)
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
    columns: Int,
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
        repeat((columns - shows.size).coerceAtLeast(0)) {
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
    val capsuleShape = RoundedCornerShape(17.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = LibraryFilterCapsules,
                key = { it.filter.name },
            ) { item ->
                val selected = selectedFilter == item.filter
                val containerColor = when {
                    selected && isDark -> colors.surfaceActiveSegment
                    selected -> colors.textPrimary
                    else -> colors.surfaceGrouped
                }
                val labelColor = if (selected) Color.White else colors.textSecondary
                val border = if (selected) null else BorderStroke(0.5.dp, colors.hairline)

                Surface(
                    onClick = { onSelectFilter(item.filter) },
                    shape = capsuleShape,
                    color = containerColor,
                    border = border,
                    modifier = Modifier.height(34.dp),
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
                    "Subscribe via the podcast directory or paste any RSS feed URL."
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

private fun LibraryFilter.displayLabel(): String = when (this) {
    LibraryFilter.All -> "Recent Releases"
    LibraryFilter.InProgress -> "In Progress"
    LibraryFilter.Downloaded -> "Downloads"
    LibraryFilter.Bookmarks -> "Bookmarks"
    LibraryFilter.Playlists -> "Playlists"
    LibraryFilter.Unplayed -> "Unplayed"
    LibraryFilter.Starred -> "Starred"
}

private data class PlaylistSectionCallbacks(
    val onSelectPlaylist: (String?) -> Unit,
    val onCreatePlaylist: () -> Unit,
    val onRenamePlaylist: (Playlist) -> Unit,
    val onDeletePlaylist: (String) -> Unit,
    val onPlayPlaylist: (List<Episode>) -> Unit,
    val onPlayEpisode: (Episode) -> Unit,
    val onOpenEpisode: (String) -> Unit,
    val onRemoveEpisodeFromPlaylist: (String, String) -> Unit,
)

private fun LazyListScope.playlistsLazySection(
    uiState: LibraryUiState,
    callbacks: PlaylistSectionCallbacks,
) {
    val activePlaylist = uiState.selectedPlaylistId?.let { id ->
        uiState.playlists.firstOrNull { it.id == id }
    }
    if (activePlaylist != null) {
        val playlistEpisodes = uiState.selectedPlaylistEpisodes
        item(key = "playlist_detail_header") {
            PlaylistDetailHeader(
                playlistName = activePlaylist.name,
                hasEpisodes = playlistEpisodes.isNotEmpty(),
                onBack = { callbacks.onSelectPlaylist(null) },
                onPlayAll = { callbacks.onPlayPlaylist(playlistEpisodes) },
            )
            Spacer(Modifier.height(10.dp))
        }
        if (playlistEpisodes.isEmpty()) {
            item(key = "playlist_detail_empty") {
                val colors = LocalBrinkColors.current
                Text(
                    text = "This playlist is empty. Open any episode menu and choose Add to Playlist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        } else {
            itemsIndexed(
                items = playlistEpisodes,
                key = { _, ep -> "pl_ep_${ep.id}" },
            ) { index, episode ->
                PlaylistEpisodeRow(
                    episode = episode,
                    showDivider = index < playlistEpisodes.lastIndex,
                    onClick = { callbacks.onOpenEpisode(episode.id) },
                    onPlay = { callbacks.onPlayEpisode(episode) },
                    onRemove = { callbacks.onRemoveEpisodeFromPlaylist(activePlaylist.id, episode.id) },
                )
            }
        }
        return
    }

    item(key = "playlists_header") {
        PlaylistsHeaderRow(
            playlistCount = uiState.playlists.size,
            onCreatePlaylist = callbacks.onCreatePlaylist,
        )
        Spacer(Modifier.height(6.dp))
    }
    if (uiState.playlists.isEmpty()) {
        item(key = "playlists_empty") {
            PlaylistsEmptyCard(onCreatePlaylist = callbacks.onCreatePlaylist)
        }
    } else {
        itemsIndexed(
            items = uiState.playlists,
            key = { _, playlist -> "playlist_${playlist.id}" },
        ) { _, playlist ->
            PlaylistRowCard(
                playlist = playlist,
                onClick = { callbacks.onSelectPlaylist(playlist.id) },
                onRename = { callbacks.onRenamePlaylist(playlist) },
                onDelete = { callbacks.onDeletePlaylist(playlist.id) },
            )
        }
    }
}
