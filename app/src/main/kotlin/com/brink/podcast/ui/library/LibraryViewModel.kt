package com.brink.podcast.ui.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brink.podcast.data.repository.DefaultDispatcher
import com.brink.podcast.data.repository.EpisodeRepository
import com.brink.podcast.data.repository.PlaylistRepository
import com.brink.podcast.data.repository.PodcastRepository
import com.brink.podcast.data.repository.QueueRepository
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.playback.PodcastPlaybackController
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibraryLayoutMode {
    Grid,
    List,
    Folders,
}

@Immutable
data class ArtworkStackItem(
    val seedId: String,
    val title: String,
    val artworkUrl: String = "",
)

@Immutable
data class LibraryCollectionPreviews(
    val downloads: List<ArtworkStackItem> = emptyList(),
    val bookmarks: List<ArtworkStackItem> = emptyList(),
    val playlists: List<ArtworkStackItem> = emptyList(),
    val liked: List<ArtworkStackItem> = emptyList(),
)

@Immutable
data class PodcastFolder(
    val name: String,
    val podcasts: List<Podcast>,
    val accentIndex: Int,
)

@Immutable
data class LibraryQuickCounts(
    val downloads: Int = 0,
    val bookmarks: Int = 0,
    val playlists: Int = 0,
    val starred: Int = 0,
    val inProgress: Int = 0,
)

data class LibraryUiState(
    val podcasts: List<Podcast> = emptyList(),
    val folders: List<PodcastFolder> = emptyList(),
    val selectedFolderName: String? = null,
    val filteredEpisodes: List<Episode> = emptyList(),
    val continueListening: List<Episode> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val playlistArtworkStacks: Map<String, List<ArtworkStackItem>> = emptyMap(),
    val selectedPlaylistId: String? = null,
    val selectedPlaylistEpisodes: List<Episode> = emptyList(),
    val bookmarkedEpisodeIds: Set<String> = emptySet(),
    val quickCounts: LibraryQuickCounts = LibraryQuickCounts(),
    val collectionPreviews: LibraryCollectionPreviews = LibraryCollectionPreviews(),
    val selectedFilter: LibraryFilter = LibraryFilter.All,
    val layoutMode: LibraryLayoutMode = LibraryLayoutMode.List,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class LibraryViewModel(
    private val podcastRepository: PodcastRepository,
    private val episodeRepository: EpisodeRepository,
    private val queueRepository: QueueRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackController: PodcastPlaybackController,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(LibraryFilter.All)
    private val layoutMode = MutableStateFlow(LibraryLayoutMode.List)
    private val selectedFolderName = MutableStateFlow<String?>(null)
    private val selectedPlaylistId = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private val libraryData = combine(
        podcastRepository.observePodcasts(),
        episodeRepository.observeAllEpisodes(),
        episodeRepository.observeAllBookmarks(),
        playlistRepository.observePlaylists(),
    ) { podcasts, episodes, bookmarks, playlists ->
        LibraryDataSnapshot(podcasts, episodes, bookmarks, playlists)
    }

    private val selectedPlaylistEpisodes = selectedPlaylistId.flatMapLatest { playlistId ->
        if (playlistId == null) flowOf(emptyList())
        else playlistRepository.observeEpisodesForPlaylist(playlistId)
    }

    private val navigationState = combine(
        selectedFilter,
        layoutMode,
        selectedFolderName,
        selectedPlaylistId,
        selectedPlaylistEpisodes,
    ) { filter, layout, folder, playlistId, playlistEpisodes ->
        LibraryNavigationState(filter, layout, folder, playlistId, playlistEpisodes)
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        libraryData,
        navigationState,
        combine(isRefreshing, errorMessage) { r, e -> r to e },
    ) { data, nav, status ->
        buildLibraryUiState(
            data = data,
            selectedPlaylistId = nav.selectedPlaylistId,
            selectedPlaylistEpisodes = nav.selectedPlaylistEpisodes,
            filter = nav.filter,
            layout = nav.layout,
            selectedFolderName = nav.selectedFolderName,
            refreshing = status.first,
            error = status.second,
        )
    }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LibraryUiState(),
        )

    fun selectFilter(filter: LibraryFilter) {
        selectedFilter.value = filter
        if (filter != LibraryFilter.Playlists) {
            selectedPlaylistId.value = null
        }
        if (filter != LibraryFilter.All) {
            selectedFolderName.value = null
        }
    }

    fun toggleQuickFilter(filter: LibraryFilter) {
        val next = if (selectedFilter.value == filter) LibraryFilter.All else filter
        selectFilter(next)
    }

    fun selectLayoutMode(mode: LibraryLayoutMode) {
        layoutMode.value = mode
        if (mode != LibraryLayoutMode.Folders) {
            selectedFolderName.value = null
        }
    }

    fun toggleLayoutMode() {
        val next = when (layoutMode.value) {
            LibraryLayoutMode.List -> LibraryLayoutMode.Grid
            LibraryLayoutMode.Grid -> LibraryLayoutMode.Folders
            LibraryLayoutMode.Folders -> LibraryLayoutMode.List
        }
        selectLayoutMode(next)
    }

    fun selectFolder(folderName: String?) {
        selectedFolderName.value = folderName
    }

    fun selectPlaylist(playlistId: String?) {
        selectedPlaylistId.value = playlistId
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name)
        }
    }

    fun createPlaylistAndAddEpisode(name: String, episodeId: String) {
        viewModelScope.launch {
            val created = playlistRepository.createPlaylist(name)
            playlistRepository.addEpisodeToPlaylist(created.id, episodeId)
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            if (selectedPlaylistId.value == playlistId) {
                selectedPlaylistId.value = null
            }
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun addEpisodeToPlaylist(playlistId: String, episodeId: String) {
        viewModelScope.launch {
            playlistRepository.addEpisodeToPlaylist(playlistId, episodeId)
        }
    }

    fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String) {
        viewModelScope.launch {
            playlistRepository.removeEpisodeFromPlaylist(playlistId, episodeId)
        }
    }

    fun playPlaylist(episodes: List<Episode>) {
        val first = episodes.firstOrNull() ?: return
        playbackController.playEpisode(first)
        if (episodes.size > 1) {
            viewModelScope.launch {
                episodes.drop(1).forEach { ep ->
                    queueRepository.enqueueLast(ep.id)
                }
            }
        }
    }

    fun refreshAll() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            podcastRepository.refreshAllPodcasts()
                .onFailure { errorMessage.value = it.message ?: "Unable to refresh feeds" }
            isRefreshing.value = false
        }
    }

    fun playEpisode(episode: Episode) {
        playbackController.playEpisode(episode)
    }

    fun enqueueNext(episodeId: String) {
        viewModelScope.launch {
            queueRepository.enqueueNext(episodeId)
        }
    }

    fun toggleBookmark(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleBookmark(episode.id, episode.positionMs)
        }
    }

    fun toggleStarred(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.toggleStarred(episode.id)
        }
    }

    fun togglePlayed(episode: Episode) {
        viewModelScope.launch {
            episodeRepository.markPlayed(episode.id, !episode.isPlayed)
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}

internal data class LibraryDataSnapshot(
    val podcasts: List<Podcast>,
    val episodes: List<Episode>,
    val bookmarks: List<Bookmark>,
    val playlists: List<Playlist>,
)

private data class LibraryNavigationState(
    val filter: LibraryFilter,
    val layout: LibraryLayoutMode,
    val selectedFolderName: String?,
    val selectedPlaylistId: String?,
    val selectedPlaylistEpisodes: List<Episode>,
)

internal fun buildLibraryUiState(
    data: LibraryDataSnapshot,
    selectedPlaylistId: String?,
    selectedPlaylistEpisodes: List<Episode>,
    filter: LibraryFilter,
    layout: LibraryLayoutMode,
    selectedFolderName: String? = null,
    refreshing: Boolean = false,
    error: String? = null,
): LibraryUiState {
    val bookmarkedEpisodeIds = data.bookmarks.mapTo(HashSet()) { it.episodeId }
    val sortedEpisodes = data.episodes.sortedByDescending { it.publishedEpochMs }
    val downloadedEpisodes = mutableListOf<Episode>()
    val bookmarkedEpisodes = mutableListOf<Episode>()
    val starredEpisodes = mutableListOf<Episode>()
    val matchedEpisodes = mutableListOf<Episode>()

    for (episode in sortedEpisodes) {
        if (episode.isDownloaded) downloadedEpisodes.add(episode)
        if (episode.id in bookmarkedEpisodeIds) bookmarkedEpisodes.add(episode)
        if (episode.isStarred) starredEpisodes.add(episode)
        if (matchesEpisodeFilter(episode, filter, bookmarkedEpisodeIds)) {
            matchedEpisodes.add(episode)
        }
    }

    val filteredPodcasts = filterPodcasts(
        podcasts = data.podcasts,
        matchedEpisodes = matchedEpisodes,
        filter = filter,
    )

    val filteredEpisodes = when (filter) {
        LibraryFilter.All -> sortedEpisodes
        LibraryFilter.Playlists -> selectedPlaylistEpisodes
        else -> matchedEpisodes
    }

    val quickCounts = LibraryQuickCounts(
        downloads = downloadedEpisodes.size,
        bookmarks = data.bookmarks.size,
        playlists = data.playlists.size,
        starred = starredEpisodes.size + data.podcasts.count { it.isStarred },
    )

    val podcastsByArtwork = data.podcasts
        .filter { it.artworkUrl.isNotBlank() }
        .associateBy { it.artworkUrl }

    val playlistArtworkStacks = data.playlists.associate { playlist ->
        playlist.id to buildPlaylistArtworkStack(playlist, podcastsByArtwork)
    }

    val likedPreviews = buildLikedPreviews(
        starredEpisodes = starredEpisodes,
        starredPodcasts = data.podcasts.filter { it.isStarred },
    )

    val playlistCollectionPreviews = data.playlists
        .asSequence()
        .flatMap { playlistArtworkStacks[it.id].orEmpty().asSequence() }
        .distinctBy { it.seedId }
        .take(MAX_PREVIEW_ARTWORKS)
        .toList()

    val collectionPreviews = LibraryCollectionPreviews(
        downloads = extractDistinctEpisodeArtworks(downloadedEpisodes),
        bookmarks = extractDistinctEpisodeArtworks(bookmarkedEpisodes),
        playlists = playlistCollectionPreviews,
        liked = likedPreviews,
    )

    val folders = buildPodcastFolders(filteredPodcasts)
    val resolvedFolder = selectedFolderName?.takeIf { name -> folders.any { it.name == name } }

    return LibraryUiState(
        podcasts = filteredPodcasts,
        folders = folders,
        selectedFolderName = resolvedFolder,
        filteredEpisodes = filteredEpisodes,
        playlists = data.playlists,
        playlistArtworkStacks = playlistArtworkStacks,
        selectedPlaylistId = selectedPlaylistId,
        selectedPlaylistEpisodes = selectedPlaylistEpisodes,
        bookmarkedEpisodeIds = bookmarkedEpisodeIds,
        quickCounts = quickCounts,
        collectionPreviews = collectionPreviews,
        selectedFilter = filter,
        layoutMode = layout,
        isRefreshing = refreshing,
        errorMessage = error,
    )
}

internal fun extractDistinctEpisodeArtworks(
    episodes: List<Episode>,
    limit: Int = MAX_PREVIEW_ARTWORKS,
): List<ArtworkStackItem> = episodes
    .asSequence()
    .distinctBy { it.podcastId }
    .take(limit)
    .map { episode ->
        ArtworkStackItem(
            seedId = episode.podcastId,
            title = episode.podcastTitle.ifBlank { episode.title },
            artworkUrl = episode.effectiveArtworkUrl,
        )
    }
    .toList()

private fun buildLikedPreviews(
    starredEpisodes: List<Episode>,
    starredPodcasts: List<Podcast>,
): List<ArtworkStackItem> {
    val fromEpisodes = extractDistinctEpisodeArtworks(starredEpisodes)
    if (fromEpisodes.size >= MAX_PREVIEW_ARTWORKS) return fromEpisodes
    val usedSeeds = fromEpisodes.mapTo(HashSet()) { it.seedId }
    val fromPodcasts = starredPodcasts
        .asSequence()
        .filter { it.id !in usedSeeds }
        .take(MAX_PREVIEW_ARTWORKS - fromEpisodes.size)
        .map { podcast ->
            ArtworkStackItem(
                seedId = podcast.id,
                title = podcast.title,
                artworkUrl = podcast.artworkUrl,
            )
        }
        .toList()
    return fromEpisodes + fromPodcasts
}

private fun buildPlaylistArtworkStack(
    playlist: Playlist,
    podcastsByArtwork: Map<String, Podcast>,
): List<ArtworkStackItem> = playlist.coverArtworkUrls
    .asSequence()
    .filter { it.isNotBlank() }
    .distinct()
    .take(MAX_PREVIEW_ARTWORKS)
    .mapIndexed { index, url ->
        val matched = podcastsByArtwork[url]
        ArtworkStackItem(
            seedId = matched?.id ?: "${playlist.id}_$index",
            title = matched?.title ?: playlist.name,
            artworkUrl = url,
        )
    }
    .toList()

internal fun buildPodcastFolders(podcasts: List<Podcast>): List<PodcastFolder> {
    if (podcasts.isEmpty()) return emptyList()
    return podcasts
        .groupBy { podcast ->
            podcast.category.trim().ifBlank { "General" }
        }
        .entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<Podcast>>> { it.value.size }
                .thenBy { it.key.lowercase() },
        )
        .mapIndexed { index, (category, shows) ->
            PodcastFolder(
                name = category,
                podcasts = shows,
                accentIndex = index,
            )
        }
}

private fun matchesEpisodeFilter(
    episode: Episode,
    filter: LibraryFilter,
    bookmarkedEpisodeIds: Set<String>,
): Boolean = when (filter) {
    LibraryFilter.All, LibraryFilter.Playlists -> false
    LibraryFilter.InProgress -> !episode.isPlayed && episode.positionMs > 0L
    LibraryFilter.Downloaded -> episode.isDownloaded
    LibraryFilter.Bookmarks -> episode.id in bookmarkedEpisodeIds
    LibraryFilter.Unplayed -> !episode.isPlayed
    LibraryFilter.Starred -> episode.isStarred
}

private fun filterPodcasts(
    podcasts: List<Podcast>,
    matchedEpisodes: List<Episode>,
    filter: LibraryFilter,
): List<Podcast> = when (filter) {
    LibraryFilter.All, LibraryFilter.Playlists -> podcasts
    LibraryFilter.Starred -> podcasts.filter { it.isStarred }
    LibraryFilter.Unplayed -> podcasts.filter { it.unplayedCount > 0 }
    LibraryFilter.Downloaded,
    LibraryFilter.InProgress,
    LibraryFilter.Bookmarks,
    -> {
        val ids = matchedEpisodes.mapTo(HashSet()) { it.podcastId }
        podcasts.filter { it.id in ids }
    }
}

private const val MAX_PREVIEW_ARTWORKS = 3
