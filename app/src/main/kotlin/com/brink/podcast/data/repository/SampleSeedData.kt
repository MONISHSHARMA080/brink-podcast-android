package com.brink.podcast.data.repository

import android.app.Application
import androidx.datastore.preferences.core.edit
import com.brink.podcast.data.source.local.EpisodeDao
import com.brink.podcast.data.source.local.EpisodeEntity
import com.brink.podcast.data.source.local.PodcastDao
import com.brink.podcast.data.source.local.PodcastEntity
import com.brink.podcast.data.source.local.QueueDao
import com.brink.podcast.data.source.local.QueueItemEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.stablePodcastId
import com.brink.podcast.model.Chapter
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Podcast
import com.brink.podcast.model.runSuspendCatching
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
            val _ = runSuspendCatching { seedIfEmpty() }
        }
    }

    suspend fun seedIfEmpty() {
        if (completedInProcess) return
        withContext(ioDispatcher) {
            mutex.withLock {
                seedIfEmptyLocked()
            }
        }
    }

    private suspend fun seedIfEmptyLocked() {
        if (completedInProcess) return
        val dataStore = application.brinkSettingsDataStore
        val prefs = dataStore.data.first()
        val alreadySeeded = prefs[DefaultSettingsRepository.KEY_SAMPLE_DATA_SEEDED] == true
        val hasExistingPodcasts = podcastDao.countPodcasts() > 0
        val isFreshOnboardingInstall = prefs[DefaultSettingsRepository.KEY_ONBOARDING_COMPLETED] != true &&
            prefs.asMap().isEmpty()
        if (alreadySeeded || hasExistingPodcasts || isFreshOnboardingInstall) {
            markSeededIfNeeded(alreadySeeded, hasExistingPodcasts)
            completedInProcess = true
            return
        }

        val now = System.currentTimeMillis()
        val podcasts = buildSamplePodcasts(now)
        val episodes = buildSampleEpisodes(now, podcasts)

        podcastDao.upsertPodcasts(podcasts.map(PodcastEntity::fromDomain))
        episodeDao.upsertEpisodes(episodes.map(EpisodeEntity::fromDomain))
        queueDao.replaceQueue(
            listOf(
                QueueItemEntity(episodeId = episodes[0].id, queueOrder = 0),
                QueueItemEntity(episodeId = episodes[2].id, queueOrder = 1),
            ),
        )
        dataStore.edit { it[DefaultSettingsRepository.KEY_SAMPLE_DATA_SEEDED] = true }
        completedInProcess = true
    }

    private suspend fun markSeededIfNeeded(alreadySeeded: Boolean, hasExistingPodcasts: Boolean) {
        if (!alreadySeeded && hasExistingPodcasts) {
            application.brinkSettingsDataStore.edit { it[DefaultSettingsRepository.KEY_SAMPLE_DATA_SEEDED] = true }
        }
    }

    private fun buildSamplePodcasts(now: Long): List<Podcast> {
        val ninetyNineFeed = "https://feeds.simplecast.com/BqbsxVfO"
        val hardForkFeed = "https://feeds.simplecast.com/l2i9YnTd"
        val acquiredFeed = "https://feeds.transistor.fm/acquired"

        return listOf(
            Podcast(
                id = stableId(ninetyNineFeed),
                feedUrl = ninetyNineFeed,
                title = "99% Invisible",
                author = "Roman Mars",
                description = "Design is everywhere in our lives, perhaps most importantly in " +
                    "the places where we've just stopped noticing.",
                artworkUrl = "https://image.simplecastcdn.com/images/" +
                    "7993c49d-a92e-4f10-8102-12a367e4f3f6/3000x3000/99pi.jpg",
                category = "Design",
                isSubscribed = true,
                isStarred = true,
                lastSyncedEpochMs = now,
            ),
            Podcast(
                id = stableId(hardForkFeed),
                feedUrl = hardForkFeed,
                title = "Hard Fork",
                author = "The New York Times",
                description = "Each week, journalists Kevin Roose and Casey Newton explore and " +
                    "make sense of the latest in the rapidly changing world of tech.",
                artworkUrl = "https://image.simplecastcdn.com/images/" +
                    "9988d7c0-6e89-42f0-991e-26e95971f66c/3000x3000/hardfork.jpg",
                category = "Technology",
                isSubscribed = true,
                isStarred = false,
                lastSyncedEpochMs = now,
            ),
            Podcast(
                id = stableId(acquiredFeed),
                feedUrl = acquiredFeed,
                title = "Acquired",
                author = "Ben Gilbert and David Rosenthal",
                description = "Every company has a story. Learn the playbooks that built the " +
                    "world's greatest companies.",
                artworkUrl = "https://images.transistor.fm/file/transistor/images/show/15206/full_acquired.jpg",
                category = "Business",
                isSubscribed = true,
                isStarred = true,
                lastSyncedEpochMs = now,
            ),
        )
    }

    private fun buildSampleEpisodes(now: Long, podcasts: List<Podcast>): List<Episode> {
        val dayMs = 86_400_000L
        val ninetyNine = podcasts[0]
        val hardFork = podcasts[1]
        val acquired = podcasts[2]

        return listOf(
            Episode(
                id = stableId("${ninetyNine.id}|sample-1"),
                podcastId = ninetyNine.id,
                podcastTitle = ninetyNine.title,
                podcastArtworkUrl = ninetyNine.artworkUrl,
                title = "The Sound of Glass & Concrete",
                description = "How acoustic architects tune public transit hubs, libraries, and " +
                    "modern concert halls so noise fades into calm.",
                audioUrl = ninetyNine.feedUrl,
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
                id = stableId("${ninetyNine.id}|sample-2"),
                podcastId = ninetyNine.id,
                podcastTitle = ninetyNine.title,
                podcastArtworkUrl = ninetyNine.artworkUrl,
                title = "Wayfinding in the Dark",
                description = "From tactile paving to luminous signage, the subtle visual " +
                    "language guiding millions through underground stations.",
                audioUrl = ninetyNine.feedUrl,
                publishedEpochMs = now - 8 * dayMs,
                durationMs = 2_280_000L,
                positionMs = 0L,
                isPlayed = false,
                episodeNumber = 611,
            ),
            Episode(
                id = stableId("${hardFork.id}|sample-1"),
                podcastId = hardFork.id,
                podcastTitle = hardFork.title,
                podcastArtworkUrl = hardFork.artworkUrl,
                title = "Ambient Computing & On-Device Intelligence",
                description = "A look at local-first software, spatial shaders, and why fast " +
                    "offline apps are having a renaissance.",
                audioUrl = hardFork.feedUrl,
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
                id = stableId("${acquired.id}|sample-1"),
                podcastId = acquired.id,
                podcastTitle = acquired.title,
                podcastArtworkUrl = acquired.artworkUrl,
                title = "The Complete History of Portable Audio",
                description = "Tracing four decades of hardware, codecs, and distribution from " +
                    "cassette players to open RSS podcasting.",
                audioUrl = acquired.feedUrl,
                publishedEpochMs = now - 5 * dayMs,
                durationMs = 7_200_000L,
                positionMs = 1_500_000L,
                isPlayed = false,
                isStarred = true,
                seasonNumber = 15,
                episodeNumber = 4,
            ),
        )
    }

    private fun stableId(seed: String): String = stablePodcastId(seed)

}
