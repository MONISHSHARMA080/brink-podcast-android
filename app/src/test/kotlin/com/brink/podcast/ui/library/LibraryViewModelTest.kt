package com.brink.podcast.ui.library

import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryViewModelTest {

    @Test
    fun buildLibraryUiStateExtractsDistinctPodcastArtworksForCollectionsAndFolders() {
        val podcasts = listOf(
            Podcast(
                id = "pod-1",
                feedUrl = "https://example.com/1.xml",
                title = "99% Invisible",
                author = "Roman Mars",
                category = "Design",
                isStarred = true,
            ),
            Podcast(
                id = "pod-2",
                feedUrl = "https://example.com/2.xml",
                title = "Hard Fork",
                author = "NYT",
                category = "Technology",
            ),
            Podcast(
                id = "pod-3",
                feedUrl = "https://example.com/3.xml",
                title = "Decoder",
                author = "The Verge",
                category = "Technology",
                isStarred = true,
            ),
        )
        val episodes = (1..18).map { idx ->
            val pod = podcasts[idx % podcasts.size]
            Episode(
                id = "ep-$idx",
                podcastId = pod.id,
                podcastTitle = pod.title,
                title = "Episode $idx",
                audioUrl = "https://example.com/$idx.mp3",
                localFilePath = if (idx <= 5) "/local/$idx.mp3" else null,
                publishedEpochMs = 1_765_000_000_000L - idx * 86_400_000L,
                durationMs = 2_400_000L,
                isStarred = idx % 2 == 0,
            )
        }
        val bookmarks = listOf(
            Bookmark(id = "b1", episodeId = "ep-1", positionMs = 10_000L, title = "Note 1"),
            Bookmark(id = "b2", episodeId = "ep-2", positionMs = 20_000L, title = "Note 2"),
        )
        val playlists = listOf(
            Playlist(
                id = "pl-1",
                name = "Commute",
                episodeCount = 3,
                coverArtworkUrls = listOf(
                    "https://example.com/a.jpg",
                    "https://example.com/b.jpg",
                    "https://example.com/c.jpg",
                ),
            ),
        )

        val state = buildLibraryUiState(
            data = LibraryDataSnapshot(
                podcasts = podcasts,
                episodes = episodes,
                bookmarks = bookmarks,
                playlists = playlists,
            ),
            selectedPlaylistId = null,
            selectedPlaylistEpisodes = emptyList(),
            filter = LibraryFilter.All,
            layout = LibraryLayoutMode.Folders,
        )

        assertEquals(18, state.filteredEpisodes.size)
        assertEquals(3, state.collectionPreviews.downloads.size)
        assertEquals(2, state.collectionPreviews.bookmarks.size)
        assertEquals(3, state.collectionPreviews.playlists.size)
        assertEquals(3, state.collectionPreviews.liked.size)
        assertEquals(listOf("Technology", "Design"), state.folders.map { it.name })
        assertEquals(2, state.folders.first().podcasts.size)
    }
}
