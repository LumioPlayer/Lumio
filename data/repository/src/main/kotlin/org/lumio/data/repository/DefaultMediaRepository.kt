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

@Singleton
class DefaultMediaRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val playbackPositionDao: PlaybackPositionDao,
    private val folderDao: FolderDao,
    private val favoriteDao: FavoriteDao,
    private val mediaStoreScanner: MediaStoreScanner,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : MediaRepository {

    override fun getAllMedia(): Flow<List<MediaItem>> =
        mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } }

    override fun getMediaItem(id: String): Flow<MediaItem?> =
        mediaDao.getMediaItemWithDetails(id).map { it?.item?.asExternalModel() }

    override fun getContinueWatching(): Flow<List<MediaItem>> {
        val ninetyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        return mediaDao.getContinueWatching(sinceTimestamp = ninetyDaysAgo)
            .map { list -> list.map { it.asExternalModel() } }
    }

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

    override suspend fun savePlaybackPosition(position: PlaybackPosition) = withContext(ioDispatcher) {
        playbackPositionDao.upsertPosition(position.asEntity())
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
}
