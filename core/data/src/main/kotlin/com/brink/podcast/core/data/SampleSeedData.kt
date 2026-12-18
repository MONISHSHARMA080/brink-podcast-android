package com.brink.podcast.core.data

import android.app.Application
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.brink.podcast.core.database.EpisodeDao
import com.brink.podcast.core.database.EpisodeEntity
import com.brink.podcast.core.database.PodcastDao
import com.brink.podcast.core.database.PodcastEntity
import com.brink.podcast.core.database.QueueDao
import com.brink.podcast.core.database.QueueItemEntity
import com.brink.podcast.core.model.AppScope
import com.brink.podcast.core.model.Chapter
import com.brink.podcast.core.model.Episode
import com.brink.podcast.core.model.Podcast
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

@SingleIn(AppScope::class)
@Inject
class SampleSeedData(
    private val application: Application,
    private val podcastDao: PodcastDao,
    private val episodeDao: EpisodeDao,
    private val queueDao: QueueDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private val startupScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    @Volatile
    private var completedInProcess: Boolean = false

    fun seedOnStartup() {
        if (completedInProcess) return
        startupScope.launch {
            runCatching { seedIfEmpty() }
        }
    }

    suspend fun seedIfEmpty() {
        if (completedInProcess) return
        withContext(ioDispatcher) {
            mutex.withLock {
                if (completedInProcess) return@withLock

                val dataStore = application.brinkSettingsDataStore
                val alreadySeeded = dataStore.data.first()[KEY_SAMPLE_DATA_SEEDED] == true
                if (alreadySeeded || podcastDao.countPodcasts() > 0) {
                    if (!alreadySeeded) {
                        dataStore.edit { it[KEY_SAMPLE_DATA_SEEDED] = true }
                    }
                    completedInProcess = true
                    return@withLock
                }

                val now = System.currentTimeMillis()
                val dayMs = 86_400_000L

                val ninetyNineFeed = "https://feeds.simplecast.com/BqbsxVfO"
                val hardForkFeed = "https://feeds.simplecast.com/l2i9YnTd"
                val acquiredFeed = "https://feeds.transistor.fm/acquired"

                val ninetyNineId = stableId(ninetyNineFeed)
                val hardForkId = stableId(hardForkFeed)
                val acquiredId = stableId(acquiredFeed)

                val podcasts = listOf(
                    Podcast(
                        id = ninetyNineId,
                        feedUrl = ninetyNineFeed,
                        title = "99% Invisible",
                        author = "Roman Mars",
                        description = "Design is everywhere in our lives, perhaps most importantly in the places where we've just stopped noticing.",
                        artworkUrl = "https://image.simplecastcdn.com/images/7993c49d-a92e-4f10-8102-12a367e4f3f6/3000x3000/99pi.jpg",
                        category = "Design",
                        isSubscribed = true,
                        isStarred = true,
                        lastSyncedEpochMs = now,
                    ),
                    Podcast(
                        id = hardForkId,
                        feedUrl = hardForkFeed,
                        title = "Hard Fork",
                        author = "The New York Times",
                        description = "Each week, journalists Kevin Roose and Casey Newton explore and make sense of the latest in the rapidly changing world of tech.",
                        artworkUrl = "https://image.simplecastcdn.com/images/9988d7c0-6e89-42f0-991e-26e95971f66c/3000x3000/hardfork.jpg",
                        category = "Technology",
                        isSubscribed = true,
                        isStarred = false,
                        lastSyncedEpochMs = now,
                    ),
                    Podcast(
                        id = acquiredId,
                        feedUrl = acquiredFeed,
                        title = "Acquired",
                        author = "Ben Gilbert and David Rosenthal",
                        description = "Every company has a story. Learn the playbooks that built the world's greatest companies.",
                        artworkUrl = "https://images.transistor.fm/file/transistor/images/show/15206/full_acquired.jpg",
                        category = "Business",
                        isSubscribed = true,
                        isStarred = true,
                        lastSyncedEpochMs = now,
                    ),
                )

                val episodes = listOf(
                    Episode(
                        id = stableId("$ninetyNineId|sample-1"),
                        podcastId = ninetyNineId,
                        podcastTitle = "99% Invisible",
                        podcastArtworkUrl = podcasts[0].artworkUrl,
                        title = "The Sound of Glass & Concrete",
                        description = "How acoustic architects tune public transit hubs, libraries, and modern concert halls so noise fades into calm.",
                        audioUrl = "https://feeds.simplecast.com/BqbsxVfO",
                        publishedEpochMs = now - dayMs,
                        durationMs = 2_640_000L,
                        positionMs = 780_000L,
                        isPlayed = false,
                        isStarred = true,
                        episodeNumber = 612,
                        chapters = listOf(
                            Chapter(title = "Opening Notes", startMs = 0L),
                            Chapter(title = "Reverberation & Calm", startMs = 600_000L),
                            Chapter(title = "Designing Quiet Cities", startMs = 1_680_000L),
                        ),
                    ),
                    Episode(
                        id = stableId("$ninetyNineId|sample-2"),
                        podcastId = ninetyNineId,
                        podcastTitle = "99% Invisible",
                        podcastArtworkUrl = podcasts[0].artworkUrl,
                        title = "Wayfinding in the Dark",
                        description = "From tactile paving to luminous signage, the subtle visual language guiding millions through underground stations.",
                        audioUrl = "https://feeds.simplecast.com/BqbsxVfO",
                        publishedEpochMs = now - 8 * dayMs,
                        durationMs = 2_280_000L,
                        positionMs = 0L,
                        isPlayed = false,
                        episodeNumber = 611,
                    ),
                    Episode(
                        id = stableId("$hardForkId|sample-1"),
                        podcastId = hardForkId,
                        podcastTitle = "Hard Fork",
                        podcastArtworkUrl = podcasts[1].artworkUrl,
                        title = "Ambient Computing & On-Device Intelligence",
                        description = "A look at local-first software, spatial shaders, and why fast offline apps are having a renaissance.",
                        audioUrl = "https://feeds.simplecast.com/l2i9YnTd",
                        publishedEpochMs = now - 2 * dayMs,
                        durationMs = 3_420_000L,
                        positionMs = 0L,
                        isPlayed = false,
                        chapters = listOf(
                            Chapter(title = "This Week in Tech", startMs = 0L),
                            Chapter(title = "Local-First Renaissance", startMs = 1_200_000L),
                        ),
                    ),
                    Episode(
                        id = stableId("$acquiredId|sample-1"),
                        podcastId = acquiredId,
                        podcastTitle = "Acquired",
                        podcastArtworkUrl = podcasts[2].artworkUrl,
                        title = "The Complete History of Portable Audio",
                        description = "Tracing four decades of hardware, codecs, and distribution from cassette players to open RSS podcasting.",
                        audioUrl = "https://feeds.transistor.fm/acquired",
                        publishedEpochMs = now - 5 * dayMs,
                        durationMs = 7_200_000L,
                        positionMs = 1_500_000L,
                        isPlayed = false,
                        isStarred = true,
                        seasonNumber = 15,
                        episodeNumber = 4,
                    ),
                )

                podcastDao.upsertPodcasts(podcasts.map(PodcastEntity::fromDomain))
                episodeDao.upsertEpisodes(episodes.map(EpisodeEntity::fromDomain))
                queueDao.replaceQueue(
                    listOf(
                        QueueItemEntity(episodeId = episodes[0].id, queueOrder = 0),
                        QueueItemEntity(episodeId = episodes[2].id, queueOrder = 1),
                    )
                )
                dataStore.edit { it[KEY_SAMPLE_DATA_SEEDED] = true }
                completedInProcess = true
            }
        }
    }

    private fun stableId(seed: String): String =
        UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()

    private companion object {
        val KEY_SAMPLE_DATA_SEEDED = booleanPreferencesKey("sample_data_seeded")
    }
}
