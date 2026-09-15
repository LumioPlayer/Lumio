package org.lumio.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.database.dao.FavoriteDao
import org.lumio.data.database.dao.FolderDao
import org.lumio.data.database.dao.MediaDao
import org.lumio.data.database.dao.PlaybackPositionDao
import org.lumio.data.database.entity.FavoriteEntity
import org.lumio.data.database.entity.asEntity
import org.lumio.data.database.entity.asExternalModel
import org.lumio.data.mediastore.MediaStoreScanner
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

import org.lumio.core.model.playlist.Playlist
import org.lumio.data.database.dao.PlaylistDao
import org.lumio.data.database.entity.PlaylistEntity
import org.lumio.data.database.entity.PlaylistEntryEntity
import java.util.UUID

@Singleton
class DefaultMediaRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val playbackPositionDao: PlaybackPositionDao,
    private val folderDao: FolderDao,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val historyDao: org.lumio.data.database.dao.HistoryDao,
    private val mediaStoreScanner: MediaStoreScanner,
    private val thumbnailCache: org.lumio.data.thumbnail.ThumbnailCache,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : MediaRepository {

    override fun getAllMedia(): Flow<List<MediaItem>> =
        mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } }

    override fun getMediaItem(id: String): Flow<MediaItem?> =
        mediaDao.getMediaItemWithDetails(id).map { it?.item?.asExternalModel() }

    override fun getMediaUri(id: String): Flow<String?> =
        mediaDao.getMediaItemWithDetails(id).map { details ->
            details?.files?.firstOrNull()?.let { file ->
                if (file.uri.isNotBlank()) file.uri else file.path
            }
        }

    override fun getContinueWatching(): Flow<List<MediaItem>> {
        val ninetyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        return mediaDao.getContinueWatching(sinceTimestamp = ninetyDaysAgo)
            .map { list -> list.map { it.asExternalModel() } }
    }

    override fun getWatchHistory(): Flow<List<MediaItem>> =
        mediaDao.getWatchHistory().map { list -> list.map { it.asExternalModel() } }

    override fun getRecentlyAdded(): Flow<List<MediaItem>> =
        mediaDao.getRecentlyAdded(20).map { list -> list.map { it.asExternalModel() } }

    override fun getFolders(): Flow<List<Folder>> =
        folderDao.getAllFolders().map { list -> list.map { it.asExternalModel() } }

    override fun getMediaByFolder(folderId: String): Flow<List<MediaItem>> =
        mediaDao.getMediaItemsByFolder(folderId).map { list -> list.map { it.asExternalModel() } }

    override fun getFavorites(): Flow<List<MediaItem>> =
        mediaDao.getFavorites().map { list -> list.map { it.asExternalModel() } }

    override fun getPlaybackPosition(mediaItemId: String): Flow<PlaybackPosition?> =
        playbackPositionDao.getPosition(mediaItemId).map { it?.asExternalModel() }

    override fun getAllPlaybackPositions(): Flow<Map<String, PlaybackPosition>> =
        playbackPositionDao.getAllPositions().map { list ->
            list.associate { it.mediaItemId to it.asExternalModel() }
        }

    override suspend fun savePlaybackPosition(position: PlaybackPosition) = withContext(ioDispatcher) {
        playbackPositionDao.upsertPosition(position.asEntity())
        val completedPct = if (position.durationMs > 0) {
            (position.positionMs.toFloat() / position.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        historyDao.insertHistory(
            org.lumio.data.database.entity.WatchHistoryEntity(
                mediaItemId = position.mediaItemId,
                playedAt = position.updatedAt,
                durationWatchedMs = position.positionMs,
                completedPercentage = completedPct,
            ),
        )
    }

    override suspend fun clearPlaybackPosition(mediaItemId: String) = withContext(ioDispatcher) {
        playbackPositionDao.deletePosition(mediaItemId)
    }

    override suspend fun deleteMediaItem(id: String) = withContext(ioDispatcher) {
        mediaDao.deleteMediaItem(id)
        playbackPositionDao.deletePosition(id)
        favoriteDao.removeFavorite(id)
        historyDao.deleteHistoryForMedia(id)
        thumbnailCache.remove(id)
    }

    override suspend fun toggleFavorite(mediaItemId: String) = withContext(ioDispatcher) {
        val isFav = favoriteDao.isFavorite(mediaItemId).first()
        if (isFav) {
            favoriteDao.removeFavorite(mediaItemId)
        } else {
            favoriteDao.addFavorite(FavoriteEntity(mediaItemId = mediaItemId))
        }
    }

    override suspend fun rescanMedia() = withContext(ioDispatcher) {
        val result = mediaStoreScanner.performFullScan()
        mediaDao.upsertMediaItems(result.items)
        mediaDao.upsertMediaFiles(result.files)
        folderDao.upsertFolders(result.folders)
    }

    override suspend fun clearWatchHistory() = withContext(ioDispatcher) {
        historyDao.clearHistory()
        playbackPositionDao.clearAllPositions()
    }

    override fun getPlaylists(): Flow<List<Playlist>> =
        playlistDao.getAllPlaylists().map { list -> list.map { it.asExternalModel() } }

    override suspend fun createPlaylist(title: String, description: String?): String = withContext(ioDispatcher) {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = PlaylistEntity(
            id = id,
            title = title,
            description = description,
            createdAt = now,
            updatedAt = now,
        )
        playlistDao.upsertPlaylist(entity)
        id
    }

    override suspend fun deletePlaylist(id: String) = withContext(ioDispatcher) {
        playlistDao.deletePlaylist(id)
    }

    override suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String) = withContext(ioDispatcher) {
        val entry = PlaylistEntryEntity(
            playlistId = playlistId,
            mediaItemId = mediaItemId,
            position = 0,
            addedAt = System.currentTimeMillis(),
        )
        playlistDao.insertEntries(listOf(entry))
    }

    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> =
        playlistDao.getPlaylistItems(playlistId).map { list -> list.map { it.asExternalModel() } }
}
