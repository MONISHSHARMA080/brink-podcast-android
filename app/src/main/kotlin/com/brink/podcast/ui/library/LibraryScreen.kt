package com.brink.podcast.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.BrinkIosSegmentedControl
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import dev.zacsweers.metrox.viewmodel.metroViewModel

private val LibraryModeOptions = listOf(
    LibraryLayoutMode.Folders,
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
        onSelectLayoutMode = viewModel::selectLayoutMode,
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
    onSelectLayoutMode: (LibraryLayoutMode) -> Unit = { onToggleLayout() },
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
    val chunkedShows = remember(uiState.podcasts, showColumns) {
        uiState.podcasts.chunked(showColumns)
    }

    val isSmartCollectionDetail = uiState.selectedFilter == LibraryFilter.Downloaded ||
        uiState.selectedFilter == LibraryFilter.Bookmarks ||
        uiState.selectedFilter == LibraryFilter.Starred
    val isDrilledIn = uiState.selectedFilter == LibraryFilter.Playlists || isSmartCollectionDetail

    val episodeCallbacks = EpisodeRowCallbacks(
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onPlayEpisode = onPlayEpisode,
        onEnqueueNext = onEnqueueNext,
        onToggleBookmark = onToggleBookmark,
        onToggleStarred = onToggleStarred,
        onTogglePlayed = onTogglePlayed,
        onAddToPlaylist = { addToPlaylistEpisodeId = it },
    )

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
            if (!isDrilledIn) {
                item(key = "nav_bar") {
                    LibraryIosNavBar(
                        showCount = uiState.podcasts.size,
                        onAddFeed = onOpenSearch,
                    )
                }

                item(key = "search_bar") {
                    Spacer(Modifier.height(6.dp))
                    LibrarySearchBar(onClick = onOpenSearch)
                    Spacer(Modifier.height(14.dp))
                }
            }

            uiState.errorMessage?.let { error ->
                item(key = "error") {
                    LibraryErrorBanner(error = error, onDismiss = onDismissError)
                    Spacer(Modifier.height(12.dp))
                }
            }

            libraryBodySection(
                uiState = uiState,
                isSmartCollectionDetail = isSmartCollectionDetail,
                chunkedShows = chunkedShows,
                showColumns = showColumns,
                episodeCallbacks = episodeCallbacks,
                playlistCallbacks = PlaylistSectionCallbacks(
                    onBackToLibrary = onResetFilter,
                    onSelectPlaylist = onSelectPlaylist,
                    onCreatePlaylist = { showCreatePlaylistDialog = true },
                    onRenamePlaylist = { renamingPlaylist = it },
                    onDeletePlaylist = onDeletePlaylist,
                    onPlayPlaylist = onPlayPlaylist,
                    onPlayEpisode = onPlayEpisode,
                    onOpenEpisode = onOpenEpisode,
                    onRemoveEpisodeFromPlaylist = onRemoveEpisodeFromPlaylist,
                ),
                navigationCallbacks = LibraryNavigationCallbacks(
                    onSelectLayoutMode = onSelectLayoutMode,
                    onToggleQuickFilter = onToggleQuickFilter,
                    onResetFilter = onResetFilter,
                    onOpenSearch = onOpenSearch,
                    onPlayAllEpisodes = { onPlayPlaylist(uiState.filteredEpisodes) },
                ),
            )
        }
    }
}

private data class EpisodeRowCallbacks(
    val onOpenPodcast: (String) -> Unit,
    val onOpenEpisode: (String) -> Unit,
    val onPlayEpisode: (Episode) -> Unit,
    val onEnqueueNext: (String) -> Unit,
    val onToggleBookmark: (Episode) -> Unit,
    val onToggleStarred: (Episode) -> Unit,
    val onTogglePlayed: (Episode) -> Unit,
    val onAddToPlaylist: (String) -> Unit,
)

private data class LibraryNavigationCallbacks(
    val onSelectLayoutMode: (LibraryLayoutMode) -> Unit,
    val onToggleQuickFilter: (LibraryFilter) -> Unit,
    val onResetFilter: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onPlayAllEpisodes: () -> Unit,
)

private data class PlaylistSectionCallbacks(
    val onBackToLibrary: () -> Unit,
    val onSelectPlaylist: (String?) -> Unit,
    val onCreatePlaylist: () -> Unit,
    val onRenamePlaylist: (Playlist) -> Unit,
    val onDeletePlaylist: (String) -> Unit,
    val onPlayPlaylist: (List<Episode>) -> Unit,
    val onPlayEpisode: (Episode) -> Unit,
    val onOpenEpisode: (String) -> Unit,
    val onRemoveEpisodeFromPlaylist: (String, String) -> Unit,
)

private fun LazyListScope.libraryBodySection(
    uiState: LibraryUiState,
    isSmartCollectionDetail: Boolean,
    chunkedShows: List<List<Podcast>>,
    showColumns: Int,
    episodeCallbacks: EpisodeRowCallbacks,
    playlistCallbacks: PlaylistSectionCallbacks,
    navigationCallbacks: LibraryNavigationCallbacks,
) {
    when {
        uiState.selectedFilter == LibraryFilter.Playlists -> {
            playlistsLazySection(uiState = uiState, callbacks = playlistCallbacks)
        }

        isSmartCollectionDetail -> {
            smartCollectionDetailSection(
                uiState = uiState,
                onBack = navigationCallbacks.onResetFilter,
                onPlayAll = navigationCallbacks.onPlayAllEpisodes,
                onOpenSearch = navigationCallbacks.onOpenSearch,
                episodeCallbacks = episodeCallbacks,
            )
        }

        else -> {
            item(key = "layout_mode_segmented") {
                BrinkIosSegmentedControl(
                    options = LibraryModeOptions,
                    selectedOption = uiState.layoutMode,
                    labelFor = { mode ->
                        when (mode) {
                            LibraryLayoutMode.Folders -> "Collections"
                            LibraryLayoutMode.Grid -> "Shows"
                        }
                    },
                    onSelect = { selected ->
                        if (selected != uiState.layoutMode) {
                            navigationCallbacks.onSelectLayoutMode(selected)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(16.dp))
            }

            when (uiState.layoutMode) {
                LibraryLayoutMode.Folders -> {
                    item(key = "collection_folders_grid") {
                        CollectionFoldersGrid(
                            counts = uiState.quickCounts,
                            previews = uiState.collectionPreviews,
                            onSelectFilter = navigationCallbacks.onToggleQuickFilter,
                        )
                    }
                }

                LibraryLayoutMode.Grid -> showsGridLazySection(
                    chunkedShows = chunkedShows,
                    showColumns = showColumns,
                    selectedFilter = uiState.selectedFilter,
                    onOpenPodcast = episodeCallbacks.onOpenPodcast,
                    onOpenSearch = navigationCallbacks.onOpenSearch,
                    onResetFilter = navigationCallbacks.onResetFilter,
                )
            }
        }
    }
}

private fun LazyListScope.smartCollectionDetailSection(
    uiState: LibraryUiState,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onOpenSearch: () -> Unit,
    episodeCallbacks: EpisodeRowCallbacks,
) {
    item(key = "collection_detail_header") {
        ActiveCollectionHeader(
            title = uiState.selectedFilter.displayLabel(),
            episodeCount = uiState.filteredEpisodes.size,
            onBack = onBack,
            onPlayAll = onPlayAll,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (uiState.filteredEpisodes.isEmpty()) {
        item(key = "collection_empty") {
            LibraryEmptyState(
                selectedFilter = uiState.selectedFilter,
                onOpenSearch = onOpenSearch,
                onResetFilter = onBack,
            )
        }
    } else {
        libraryEpisodeItems(
            episodes = uiState.filteredEpisodes,
            bookmarkedEpisodeIds = uiState.bookmarkedEpisodeIds,
            callbacks = episodeCallbacks,
        )
    }
}

private fun LazyListScope.showsGridLazySection(
    chunkedShows: List<List<Podcast>>,
    showColumns: Int,
    selectedFilter: LibraryFilter,
    onOpenPodcast: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onResetFilter: () -> Unit,
) {
    if (chunkedShows.isEmpty()) {
        item(key = "empty_shows") {
            LibraryEmptyState(
                selectedFilter = selectedFilter,
                onOpenSearch = onOpenSearch,
                onResetFilter = onResetFilter,
            )
        }
        return
    }

    item(key = "shows_section_header") {
        val colors = LocalBrinkColors.current
        Text(
            text = if (selectedFilter == LibraryFilter.All) "Followed Shows" else selectedFilter.displayLabel(),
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

private fun LazyListScope.libraryEpisodeItems(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    callbacks: EpisodeRowCallbacks,
) {
    itemsIndexed(
        items = episodes,
        key = { _, ep -> "ep_${ep.id}" },
    ) { index, episode ->
        val publishedLabel = remember(episode.publishedEpochMs) {
            formatEditorialDate(episode.publishedEpochMs)
        }
        BrinkEpisodeCard(
            episode = episode,
            publishedLabel = publishedLabel,
            showBottomDivider = index < episodes.lastIndex,
            isBookmarked = episode.id in bookmarkedEpisodeIds,
            onOpenPodcast = { callbacks.onOpenPodcast(episode.podcastId) },
            onOpenEpisode = { callbacks.onOpenEpisode(episode.id) },
            onPlay = { callbacks.onPlayEpisode(episode) },
            onEnqueueNext = { callbacks.onEnqueueNext(episode.id) },
            onToggleBookmark = { callbacks.onToggleBookmark(episode) },
            onToggleStar = { callbacks.onToggleStarred(episode) },
            onTogglePlayed = { callbacks.onTogglePlayed(episode) },
            onAddToPlaylist = { callbacks.onAddToPlaylist(episode.id) },
        )
    }
}

private fun LazyListScope.playlistsLazySection(
    uiState: LibraryUiState,
    callbacks: PlaylistSectionCallbacks,
) {
    val activePlaylist = uiState.selectedPlaylistId?.let { id ->
        uiState.playlists.firstOrNull { it.id == id }
    }
    if (activePlaylist != null) {
        val playlistEpisodes = uiState.selectedPlaylistEpisodes
        item(key = "playlist_detail_hero") {
            PlaylistDetailHero(
                playlistName = activePlaylist.name,
                episodes = playlistEpisodes,
                fallbackArtworkItems = uiState.playlistArtworkStacks[activePlaylist.id].orEmpty(),
                onBack = { callbacks.onSelectPlaylist(null) },
                onPlayAll = { callbacks.onPlayPlaylist(playlistEpisodes) },
                onRename = { callbacks.onRenamePlaylist(activePlaylist) },
                onDelete = {
                    callbacks.onDeletePlaylist(activePlaylist.id)
                    callbacks.onSelectPlaylist(null)
                },
            )
            Spacer(Modifier.height(14.dp))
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
            onBackToLibrary = callbacks.onBackToLibrary,
        )
        Spacer(Modifier.height(8.dp))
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
                artworkItems = uiState.playlistArtworkStacks[playlist.id].orEmpty(),
                onClick = { callbacks.onSelectPlaylist(playlist.id) },
                onRename = { callbacks.onRenamePlaylist(playlist) },
                onDelete = { callbacks.onDeletePlaylist(playlist.id) },
            )
        }
    }
}
