package com.brink.podcast.data.source.local

import android.app.Application
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.brink.podcast.model.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@Database(
    entities = [
        PodcastEntity::class,
        EpisodeEntity::class,
        QueueItemEntity::class,
        BookmarkEntity::class,
        PlaylistEntity::class,
        PlaylistEpisodeEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class BrinkDatabase : RoomDatabase() {
    abstract fun podcastDao(): PodcastDao
    abstract fun episodeDao(): EpisodeDao
    abstract fun queueDao(): QueueDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun playlistDao(): PlaylistDao
}

@BindingContainer
@ContributesTo(AppScope::class)
object DatabaseProviders {

    @SingleIn(AppScope::class)
    @Provides
    fun provideBrinkDatabase(application: Application): BrinkDatabase =
        Room.databaseBuilder(
            context = application,
            klass = BrinkDatabase::class.java,
            name = "brink_podcast.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun providePodcastDao(database: BrinkDatabase): PodcastDao = database.podcastDao()

    @Provides
    fun provideEpisodeDao(database: BrinkDatabase): EpisodeDao = database.episodeDao()

    @Provides
    fun provideQueueDao(database: BrinkDatabase): QueueDao = database.queueDao()

    @Provides
    fun provideBookmarkDao(database: BrinkDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun providePlaylistDao(database: BrinkDatabase): PlaylistDao = database.playlistDao()
}
