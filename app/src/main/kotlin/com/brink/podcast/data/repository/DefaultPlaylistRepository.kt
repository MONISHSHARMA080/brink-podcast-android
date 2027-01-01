package com.brink.podcast.data.repository

import com.brink.podcast.data.source.local.PlaylistDao
import com.brink.podcast.data.source.local.PlaylistEntity
import com.brink.podcast.model.AppScope
import com.brink.podcast.model.Episode
import com.brink.podcast.model.Playlist
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultPlaylistRepository(
    private val playlistDao: PlaylistDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PlaylistRepository {

    override fun observePlaylists(): Flow<List<Playlist>> = combine(
        playlistDao.observePlaylists(),
        playlistDao.observePlaylistEpisodeArtworks(),
    ) { playlists, artworks ->
        val artworksByPlaylist = artworks.groupBy { it.playlistId }
        playlists.map { entity ->
            val items = artworksByPlaylist[entity.id].orEmpty()
            val artworkUrls = items.asSequence()
                .map { row -> row.artworkUrl.ifBlank { row.podcastArtworkUrl } }
                .filter { it.isNotBlank() }
                .distinct()
                .take(4)
                .toList()
            Playlist(
                id = entity.id,
                name = entity.name,
                createdEpochMs = entity.createdEpochMs,
                episodeCount = items.size,
                coverArtworkUrls = artworkUrls,
            )
        }
    }
        .distinctUntilChanged()
        .flowOn(ioDispatcher)

    override fun observeEpisodesForPlaylist(playlistId: String): Flow<List<Episode>> =
        playlistDao.observeEpisodesForPlaylist(playlistId)
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun createPlaylist(name: String): Playlist = withContext(ioDispatcher) {
        val trimmed = name.trim().ifBlank { "Untitled Playlist" }
        val entity = PlaylistEntity(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            createdEpochMs = System.currentTimeMillis(),
        )
        playlistDao.upsertPlaylist(entity)
        Playlist(
            id = entity.id,
            name = entity.name,
            createdEpochMs = entity.createdEpochMs,
            episodeCount = 0,
            coverArtworkUrls = emptyList(),
        )
    }

    override suspend fun renamePlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        withContext(ioDispatcher) {
            playlistDao.renamePlaylist(playlistId = playlistId, name = trimmed)
        }
    }

    override suspend fun deletePlaylist(playlistId: String) {
        withContext(ioDispatcher) {
            playlistDao.deletePlaylist(playlistId)
        }
    }

    override suspend fun addEpisodeToPlaylist(playlistId: String, episodeId: String) {
        withContext(ioDispatcher) {
            playlistDao.addEpisodeToPlaylistAtomic(
                playlistId = playlistId,
                episodeId = episodeId,
                addedEpochMs = System.currentTimeMillis(),
            )
        }
    }

    override suspend fun removeEpisodeFromPlaylist(playlistId: String, episodeId: String) {
        withContext(ioDispatcher) {
            playlistDao.removeEpisodeFromPlaylist(playlistId = playlistId, episodeId = episodeId)
        }
    }
}
