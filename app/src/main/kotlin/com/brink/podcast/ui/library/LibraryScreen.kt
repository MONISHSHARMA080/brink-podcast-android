package com.brink.podcast.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.ui.designsystem.components.BrinkEpisodeCard
import com.brink.podcast.ui.designsystem.components.formatEditorialDate
import com.brink.podcast.ui.designsystem.liquid.LiquidGlassPullToRefreshBox
import com.brink.podcast.ui.designsystem.theme.LocalBrinkColors
import com.brink.podcast.ui.designsystem.theme.LocalIsDarkTheme
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun LibraryScreen(
    onOpenPodcast: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onOpenSearch: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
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
        onRefresh = viewModel::refreshAll,
        onPlayEpisode = viewModel::playEpisode,
        onEnqueueNext = viewModel::enqueueNext,
        onEnqueueLast = viewModel::enqueueLast,
        onToggleDownload = viewModel::toggleDownload,
        onToggleBookmark = viewModel::toggleBookmark,
        onToggleStarred = viewModel::toggleStarred,
        onTogglePlayed = viewModel::togglePlayed,
        onSelectPlaylist = viewModel::selectPlaylist,
        onOpenPlaylist = viewModel::openPlaylist,
        onCreatePlaylist = viewModel::createPlaylist,
        onCreatePlaylistAndAddEpisode = viewModel::createPlaylistAndAddEpisode,
        onRenamePlaylist = viewModel::renamePlaylist,
        onDeletePlaylist = viewModel::deletePlaylist,
        onAddEpisodeToPlaylist = viewModel::addEpisodeToPlaylist,
        onRemoveEpisodeFromPlaylist = viewModel::removeEpisodeFromPlaylist,
        onPlayPlaylist = viewModel::playPlaylist,
        onDismissError = viewModel::dismissError,
        bottomContentPadding = bottomContentPadding,
        onModalOverlayVisibilityChanged = onModalOverlayVisibilityChanged,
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
    onRefresh: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onEnqueueNext: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onEnqueueLast: (String) -> Unit = {},
    onToggleDownload: (Episode) -> Unit = {},
    onToggleBookmark: (Episode) -> Unit = {},
    onToggleStarred: (Episode) -> Unit = {},
    onTogglePlayed: (Episode) -> Unit = {},
    onSelectPlaylist: (String?) -> Unit = {},
    onOpenPlaylist: (String) -> Unit = { onSelectPlaylist(it) },
    onCreatePlaylist: (String) -> Unit = {},
    onCreatePlaylistAndAddEpisode: (String, String) -> Unit = { _, _ -> },
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onAddEpisodeToPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveEpisodeFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onPlayPlaylist: (List<Episode>) -> Unit = {},
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 156.dp),
    onModalOverlayVisibilityChanged: (Boolean) -> Unit = {},
) {
    val colors = LocalBrinkColors.current
    val isDark = LocalIsDarkTheme.current
    val screenBackdrop = rememberLayerBackdrop()
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var addToPlaylistEpisode by remember { mutableStateOf<Episode?>(null) }

    val showModalOverlay = showCreatePlaylistDialog || renamingPlaylist != null || addToPlaylistEpisode != null
    val latestOnModalOverlayVisibilityChanged by rememberUpdatedState(onModalOverlayVisibilityChanged)
    LaunchedEffect(showModalOverlay) {
        latestOnModalOverlayVisibilityChanged(showModalOverlay)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnModalOverlayVisibilityChanged(false) }
    }
    BackHandler(enabled = showModalOverlay) {
        showCreatePlaylistDialog = false
        renamingPlaylist = null
        addToPlaylistEpisode = null
    }

    val isSmartCollectionDetail = uiState.selectedFilter == LibraryFilter.PlayLater ||
        uiState.selectedFilter == LibraryFilter.Downloaded ||
        uiState.selectedFilter == LibraryFilter.Bookmarks ||
        uiState.selectedFilter == LibraryFilter.Starred
    val isDrilledIn = uiState.selectedFilter == LibraryFilter.Playlists || isSmartCollectionDetail

    val episodeCallbacks = EpisodeRowCallbacks(
        onOpenPodcast = onOpenPodcast,
        onOpenEpisode = onOpenEpisode,
        onPlayEpisode = onPlayEpisode,
        onEnqueueNext = onEnqueueNext,
        onEnqueueLast = onEnqueueLast,
        onToggleDownload = onToggleDownload,
        onToggleBookmark = onToggleBookmark,
        onToggleStarred = onToggleStarred,
        onTogglePlayed = onTogglePlayed,
        onAddToPlaylist = { addToPlaylistEpisode = it },
    )

    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassPullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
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
                contentPadding = PaddingValues(
                    bottom = bottomContentPadding.calculateBottomPadding(),
                ),
            ) {
                if (!isDrilledIn) {
                    item(key = "nav_bar") {
                        LibraryIosNavBar(
                            collectionCount = 4 + maxOf(1, uiState.playlists.size),
                            onAddFeed = onOpenSearch,
                        )
                        Spacer(Modifier.height(12.dp))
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
                    episodeCallbacks = episodeCallbacks,
                    playlistCallbacks = PlaylistSectionCallbacks(
                        onBackToLibrary = onResetFilter,
                        onSelectPlaylist = onSelectPlaylist,
                        onOpenPlaylist = onOpenPlaylist,
                        onCreatePlaylist = { showCreatePlaylistDialog = true },
                        onRenamePlaylist = { renamingPlaylist = it },
                        onDeletePlaylist = onDeletePlaylist,
                        onPlayPlaylist = onPlayPlaylist,
                        onPlayEpisode = onPlayEpisode,
                        onOpenEpisode = onOpenEpisode,
                        onRemoveEpisodeFromPlaylist = onRemoveEpisodeFromPlaylist,
                    ),
                    navigationCallbacks = LibraryNavigationCallbacks(
                        onToggleQuickFilter = onToggleQuickFilter,
                        onResetFilter = onResetFilter,
                        onOpenSearch = onOpenSearch,
                        onPlayAllEpisodes = { onPlayPlaylist(uiState.filteredEpisodes) },
                    ),
                )
            }
        }

        val nameSheetTarget = renamingPlaylist
        val isNameSheetVisible = showCreatePlaylistDialog || nameSheetTarget != null
        LiquidPlaylistNameOverlay(
            visible = isNameSheetVisible,
            backdrop = screenBackdrop,
            tintColor = colors.bgCanvas,
            isLightArtwork = !isDark,
            title = if (nameSheetTarget != null) "Rename Playlist" else "New Playlist",
            confirmLabel = if (nameSheetTarget != null) "Save" else "Create",
            initialName = nameSheetTarget?.name.orEmpty(),
            onDismiss = {
                showCreatePlaylistDialog = false
                renamingPlaylist = null
            },
            onConfirm = { name ->
                if (nameSheetTarget != null) {
                    onRenamePlaylist(nameSheetTarget.id, name)
                    renamingPlaylist = null
                } else {
                    onCreatePlaylist(name)
                    showCreatePlaylistDialog = false
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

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

private data class EpisodeRowCallbacks(
    val onOpenPodcast: (String) -> Unit,
    val onOpenEpisode: (String) -> Unit,
    val onPlayEpisode: (Episode) -> Unit,
    val onEnqueueNext: (String) -> Unit,
    val onEnqueueLast: (String) -> Unit,
    val onToggleDownload: (Episode) -> Unit,
    val onToggleBookmark: (Episode) -> Unit,
    val onToggleStarred: (Episode) -> Unit,
    val onTogglePlayed: (Episode) -> Unit,
    val onAddToPlaylist: (Episode) -> Unit,
)

private data class LibraryNavigationCallbacks(
    val onToggleQuickFilter: (LibraryFilter) -> Unit,
    val onResetFilter: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onPlayAllEpisodes: () -> Unit,
)

private data class PlaylistSectionCallbacks(
    val onBackToLibrary: () -> Unit,
    val onSelectPlaylist: (String?) -> Unit,
    val onOpenPlaylist: (String) -> Unit,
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
    episodeCallbacks: EpisodeRowCallbacks,
    playlistCallbacks: PlaylistSectionCallbacks,
    navigationCallbacks: LibraryNavigationCallbacks,
) {
    when {
        uiState.selectedFilter == LibraryFilter.Playlists -> {
            playlistsLazySection(
                uiState = uiState,
                callbacks = playlistCallbacks,
                episodeCallbacks = episodeCallbacks,
            )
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
            item(key = "collection_folders_grid") {
                CollectionFoldersGrid(
                    counts = uiState.quickCounts,
                    previews = uiState.collectionPreviews,
                    onSelectFilter = navigationCallbacks.onToggleQuickFilter,
                    playlists = uiState.playlists,
                    playlistArtworkStacks = uiState.playlistArtworkStacks,
                    onOpenPlaylist = playlistCallbacks.onOpenPlaylist,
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
            downloadingEpisodeIds = uiState.downloadingEpisodeIds,
            callbacks = episodeCallbacks,
        )
    }
}

private fun LazyListScope.libraryEpisodeItems(
    episodes: List<Episode>,
    bookmarkedEpisodeIds: Set<String>,
    downloadingEpisodeIds: Set<String>,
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
            isDownloading = episode.id in downloadingEpisodeIds,
            onOpenPodcast = { callbacks.onOpenPodcast(episode.podcastId) },
            onOpenEpisode = { callbacks.onOpenEpisode(episode.id) },
            onPlay = { callbacks.onPlayEpisode(episode) },
            onEnqueueNext = { callbacks.onEnqueueNext(episode.id) },
            onEnqueueLast = { callbacks.onEnqueueLast(episode.id) },
            onToggleBookmark = { callbacks.onToggleBookmark(episode) },
            onToggleDownload = { callbacks.onToggleDownload(episode) },
            onToggleStar = { callbacks.onToggleStarred(episode) },
            onTogglePlayed = { callbacks.onTogglePlayed(episode) },
            onAddToPlaylist = { callbacks.onAddToPlaylist(episode) },
        )
    }
}

private fun LazyListScope.playlistsLazySection(
    uiState: LibraryUiState,
    callbacks: PlaylistSectionCallbacks,
    episodeCallbacks: EpisodeRowCallbacks,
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
                onBack = callbacks.onBackToLibrary,
                onPlayAll = { callbacks.onPlayPlaylist(playlistEpisodes) },
                onRename = { callbacks.onRenamePlaylist(activePlaylist) },
                onDelete = {
                    callbacks.onDeletePlaylist(activePlaylist.id)
                    callbacks.onBackToLibrary()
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
                    isBookmarked = episode.id in uiState.bookmarkedEpisodeIds,
                    isDownloading = episode.id in uiState.downloadingEpisodeIds,
                    onClick = { callbacks.onOpenEpisode(episode.id) },
                    onPlay = { callbacks.onPlayEpisode(episode) },
                    onEnqueueNext = { episodeCallbacks.onEnqueueNext(episode.id) },
                    onEnqueueLast = { episodeCallbacks.onEnqueueLast(episode.id) },
                    onToggleBookmark = { episodeCallbacks.onToggleBookmark(episode) },
                    onAddToPlaylist = { episodeCallbacks.onAddToPlaylist(episode) },
                    onToggleStar = { episodeCallbacks.onToggleStarred(episode) },
                    onTogglePlayed = { episodeCallbacks.onTogglePlayed(episode) },
                    onToggleDownload = { episodeCallbacks.onToggleDownload(episode) },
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
