package com.brink.podcast.ui.library

import com.brink.podcast.model.Bookmark
import com.brink.podcast.model.Episode
import com.brink.podcast.model.LibraryFilter
import com.brink.podcast.model.Playlist
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.QueueEntry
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
        )

        assertEquals(18, state.filteredEpisodes.size)
        assertEquals(3, state.collectionPreviews.downloads.size)
        assertEquals(2, state.collectionPreviews.bookmarks.size)
        assertEquals(3, state.collectionPreviews.playlists.size)
        assertEquals(3, state.collectionPreviews.liked.size)
    }

    @Test
    fun buildLibraryUiStatePopulatesPlayLaterCountPreviewsAndQueueOrder() {
        val podcasts = listOf(
            Podcast(id = "pod-1", feedUrl = "https://example.com/1.xml", title = "Hard Fork", author = "NYT"),
            Podcast(id = "pod-2", feedUrl = "https://example.com/2.xml", title = "Decoder", author = "The Verge"),
        )
        val episodes = listOf(
            Episode(
                id = "ep-a",
                podcastId = "pod-1",
                podcastTitle = "Hard Fork",
                title = "Episode A",
                audioUrl = "https://example.com/a.mp3",
                publishedEpochMs = 1_765_000_000_000L,
                durationMs = 1_800_000L,
            ),
            Episode(
                id = "ep-b",
                podcastId = "pod-2",
                podcastTitle = "Decoder",
                title = "Episode B",
                audioUrl = "https://example.com/b.mp3",
                publishedEpochMs = 1_765_100_000_000L,
                durationMs = 2_400_000L,
            ),
        )
        val queue = listOf(
            QueueEntry(episode = episodes[1], queueOrder = 1),
            QueueEntry(episode = episodes[0], queueOrder = 0),
        )

        val state = buildLibraryUiState(
            data = LibraryDataSnapshot(
                podcasts = podcasts,
                episodes = episodes,
                bookmarks = emptyList(),
                playlists = emptyList(),
                queueEntries = queue,
            ),
            selectedPlaylistId = null,
            selectedPlaylistEpisodes = emptyList(),
            filter = LibraryFilter.PlayLater,
        )

        assertEquals(2, state.quickCounts.playLater)
        assertEquals(2, state.collectionPreviews.playLater.size)
        assertEquals(listOf("ep-a", "ep-b"), state.filteredEpisodes.map { it.id })
    }
}
