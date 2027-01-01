package com.brink.podcast.data.source.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class BrinkDatabaseSchemaTest {

    private lateinit var database: BrinkDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BrinkDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun multipleUnsubscribedPlaceholderPodcastsWithEmptyFeedUrlCanBeStored() = runTest {
        val podcastDao = database.podcastDao()
        val episodeDao = database.episodeDao()

        podcastDao.upsertPodcast(
            PodcastEntity(
                id = "unsub-pod-1",
                feedUrl = "",
                title = "Preview Show 1",
                author = "",
                isSubscribed = false,
            ),
        )
        podcastDao.upsertPodcast(
            PodcastEntity(
                id = "unsub-pod-2",
                feedUrl = "",
                title = "Preview Show 2",
                author = "",
                isSubscribed = false,
            ),
        )
        episodeDao.upsertEpisode(
            EpisodeEntity(
                id = "ep-1",
                podcastId = "unsub-pod-1",
                podcastTitle = "Preview Show 1",
                title = "Episode 1",
                audioUrl = "https://example.com/1.mp3",
            ),
        )
        episodeDao.upsertEpisode(
            EpisodeEntity(
                id = "ep-2",
                podcastId = "unsub-pod-2",
                podcastTitle = "Preview Show 2",
                title = "Episode 2",
                audioUrl = "https://example.com/2.mp3",
            ),
        )

        assertNotNull(podcastDao.getPodcast("unsub-pod-1"))
        assertNotNull(podcastDao.getPodcast("unsub-pod-2"))
        assertEquals(2, podcastDao.countPodcasts())
    }
}
