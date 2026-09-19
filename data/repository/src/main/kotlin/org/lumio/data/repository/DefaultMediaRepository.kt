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

import kotlinx.coroutines.flow.combine
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.model.storage.StorageAuditResult
import org.lumio.data.database.dao.PlaylistDao
import org.lumio.data.database.dao.TrashDao
import org.lumio.data.database.dao.VaultDao
import org.lumio.data.database.entity.PlaylistEntity
import org.lumio.data.database.entity.PlaylistEntryEntity
import org.lumio.data.database.entity.TrashEntity
import org.lumio.data.database.entity.VaultEntity
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.lumio.core.platform.storage.VaultStorageHelper
import java.util.UUID

@Singleton
class DefaultMediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaDao: MediaDao,
    private val playbackPositionDao: PlaybackPositionDao,
    private val folderDao: FolderDao,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val trashDao: TrashDao,
    private val vaultDao: VaultDao,
    private val historyDao: org.lumio.data.database.dao.HistoryDao,
    private val mediaStoreScanner: MediaStoreScanner,
    private val thumbnailCache: org.lumio.data.thumbnail.ThumbnailCache,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : MediaRepository {

    private fun List<MediaItem>.filterHidden(trashed: List<String>, vaulted: List<String>): List<MediaItem> {
        val hidden = (trashed + vaulted).toHashSet()
        return if (hidden.isEmpty()) this else this.filter { it.id !in hidden }
    }

    override fun getAllMedia(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }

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
        return combine(
            mediaDao.getContinueWatching(sinceTimestamp = ninetyDaysAgo)
                .map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }
    }

    override fun getWatchHistory(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getWatchHistory().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }

    override fun getRecentlyAdded(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getRecentlyAdded(20).map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }

    override fun getFolders(): Flow<List<Folder>> =
        folderDao.getAllFolders().map { list -> list.map { it.asExternalModel() } }

    override fun getMediaByFolder(folderId: String): Flow<List<MediaItem>> =
        combine(
            mediaDao.getMediaItemsByFolder(folderId).map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }

    override fun getFavorites(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getFavorites().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
            vaultDao.getVaultedIds(),
        ) { items, trashed, vaulted ->
            items.filterHidden(trashed, vaulted)
        }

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

    override suspend fun deleteMediaItems(ids: List<String>) = withContext(ioDispatcher) {
        if (ids.isEmpty()) return@withContext
        mediaDao.deleteMediaItems(ids)
        ids.forEach { id ->
            playbackPositionDao.deletePosition(id)
            favoriteDao.removeFavorite(id)
            historyDao.deleteHistoryForMedia(id)
            thumbnailCache.remove(id)
        }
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
        try {
            purgeOldTrash(30)
        } catch (_: Exception) {}
        val existingItems = mediaDao.getAllMediaItems().first()
        val existingLookup = mutableMapOf<String, String>()
        existingItems.forEach { entity ->
            if (entity.uri.isNotBlank()) existingLookup[entity.uri] = entity.id
            if (entity.path.isNotBlank()) existingLookup[entity.path] = entity.id
        }
        val result = mediaStoreScanner.performFullScan(existingLookup)
        mediaDao.upsertMediaItems(result.items)
        mediaDao.upsertMediaFiles(result.files)
        folderDao.upsertFolders(result.folders)

        // Prune deleted items safely avoiding SQLite 999 parameter limit
        val scannedItemIds = result.items.map { it.id }.toSet()
        val existingItemIds = mediaDao.getAllItemIds()
        val vaultedIds = vaultDao.getVaultedIdList().toSet()
        val trashedIds = trashDao.getTrashedIdList().toSet()
        val staleItemIds = existingItemIds.filter { it !in scannedItemIds && it !in vaultedIds && it !in trashedIds }
        if (staleItemIds.isNotEmpty()) {
            staleItemIds.chunked(500).forEach { chunk ->
                mediaDao.deleteMediaItems(chunk)
            }
        }

        // Prune deleted folders
        val scannedFolderIds = result.folders.map { it.id }.toSet()
        val existingFolderIds = folderDao.getAllFolderIds()
        val staleFolderIds = existingFolderIds.filter { it !in scannedFolderIds }
        if (staleFolderIds.isNotEmpty()) {
            staleFolderIds.chunked(500).forEach { chunk ->
                folderDao.deleteFolders(chunk)
            }
        }
    }

    override suspend fun clearWatchHistory() = withContext(ioDispatcher) {
        historyDao.clearHistory()
        playbackPositionDao.clearAllPositions()
    }

    override fun getPlaylists(): Flow<List<Playlist>> =
        playlistDao.getAllPlaylists().map { list -> list.map { it.asExternalModel() } }

    override fun getPlaylist(id: String): Flow<Playlist?> =
        playlistDao.getPlaylist(id).map { it?.asExternalModel() }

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

    override suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String) = withContext(ioDispatcher) {
        playlistDao.removeEntry(playlistId, mediaItemId)
    }

    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> =
        playlistDao.getPlaylistItems(playlistId).map { list -> list.map { it.asExternalModel() } }

    // --- Trash (30-day safety net) ---
    override fun getTrashItems(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            val trashedSet = trashed.toHashSet()
            items.filter { it.id in trashedSet }
        }

    override fun getTrashItemsWithTimestamps(): Flow<List<Pair<MediaItem, Long>>> =
        combine(
            mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
            trashDao.getAllTrashed(),
        ) { items, trashedList ->
            val trashedMap = trashedList.associate { it.mediaItemId to it.trashedAt }
            items.filter { it.id in trashedMap }.map { it to (trashedMap[it.id] ?: System.currentTimeMillis()) }
        }

    override suspend fun moveToTrash(mediaItemId: String) = withContext(ioDispatcher) {
        val item = mediaDao.getMediaItemWithDetails(mediaItemId).first()
        val originalPath = item?.files?.firstOrNull()?.path
        trashDao.insertTrash(
            TrashEntity(
                mediaItemId = mediaItemId,
                trashedAt = System.currentTimeMillis(),
                originalPath = originalPath,
            ),
        )
    }

    override suspend fun moveItemsToTrash(mediaItemIds: List<String>) = withContext(ioDispatcher) {
        if (mediaItemIds.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        val entities = mediaItemIds.map { id ->
            val item = mediaDao.getMediaItemWithDetails(id).first()
            val originalPath = item?.files?.firstOrNull()?.path
            TrashEntity(
                mediaItemId = id,
                trashedAt = now,
                originalPath = originalPath,
            )
        }
        trashDao.insertTrashAll(entities)
    }

    override suspend fun restoreFromTrash(mediaItemId: String) = withContext(ioDispatcher) {
        trashDao.restoreItem(mediaItemId)
    }

    override suspend fun restoreItemsFromTrash(mediaItemIds: List<String>) = withContext(ioDispatcher) {
        if (mediaItemIds.isEmpty()) return@withContext
        trashDao.restoreItems(mediaItemIds)
    }

    override suspend fun emptyTrash() = withContext(ioDispatcher) {
        val trashedIds = trashDao.getTrashedIdList()
        val trashedEntities = trashDao.getExpiredTrash(System.currentTimeMillis() + 86400000L)
        trashedEntities.forEach { entity ->
            entity.originalPath?.let { path ->
                try {
                    val file = java.io.File(path)
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}
            }
        }
        deleteMediaItems(trashedIds)
        trashDao.emptyTrash()
    }

    override suspend fun purgeOldTrash(retentionDays: Int) = withContext(ioDispatcher) {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays.toLong())
        val expired = trashDao.getExpiredTrash(cutoff)
        expired.forEach { item ->
            item.originalPath?.let { path ->
                try {
                    val file = java.io.File(path)
                    if (file.exists()) file.delete()
                } catch (_: Exception) {}
            }
            deleteMediaItem(item.mediaItemId)
        }
        trashDao.deleteExpiredTrash(cutoff)
    }

    // --- Private Vault (Biometric hidden media) ---
    override fun getVaultItems(): Flow<List<MediaItem>> =
        vaultDao.getVaultedMediaItems().map { list -> list.map { it.asExternalModel() } }

    override suspend fun moveToVault(mediaItemId: String) = withContext(ioDispatcher) {
        val details = mediaDao.getMediaItemWithDetails(mediaItemId).first() ?: return@withContext
        val item = details.item
        val primaryFile = details.files.firstOrNull()
        val sourcePath = primaryFile?.path?.ifBlank { item.path } ?: item.path
        val sourceUri = primaryFile?.uri?.ifBlank { item.uri } ?: item.uri

        val vaultPath = VaultStorageHelper.moveToVault(context, sourcePath, sourceUri) ?: return@withContext

        // Update media item and files in DB to point to the hidden vault path
        mediaDao.upsertMediaItem(item.copy(path = vaultPath, uri = "file://$vaultPath"))
        if (primaryFile != null) {
            mediaDao.upsertMediaFiles(listOf(primaryFile.copy(path = vaultPath, uri = "file://$vaultPath")))
        }

        vaultDao.insertVault(
            VaultEntity(
                mediaItemId = mediaItemId,
                addedAt = System.currentTimeMillis(),
                originalPath = sourcePath,
                vaultPath = vaultPath,
            ),
        )
    }

    override suspend fun moveItemsToVault(mediaItemIds: List<String>) = withContext(ioDispatcher) {
        mediaItemIds.forEach { id ->
            moveToVault(id)
        }
    }

    override suspend fun restoreFromVault(mediaItemId: String) = withContext(ioDispatcher) {
        val entity = vaultDao.getVaultEntity(mediaItemId) ?: return@withContext
        val details = mediaDao.getMediaItemWithDetails(mediaItemId).first()
        val isAudio = details?.item?.asExternalModel()?.isAudio ?: false
        val vaultPath = entity.vaultPath ?: details?.files?.firstOrNull()?.path ?: return@withContext

        val restoredPath = VaultStorageHelper.restoreFromVault(
            context = context,
            vaultPath = vaultPath,
            originalPath = entity.originalPath,
            isAudio = isAudio,
        ) ?: return@withContext

        if (details != null) {
            mediaDao.upsertMediaItem(details.item.copy(path = restoredPath, uri = "file://$restoredPath"))
            val primaryFile = details.files.firstOrNull()
            if (primaryFile != null) {
                mediaDao.upsertMediaFiles(listOf(primaryFile.copy(path = restoredPath, uri = "file://$restoredPath")))
            }
        }
        vaultDao.removeFromVault(mediaItemId)
    }

    override suspend fun restoreItemsFromVault(mediaItemIds: List<String>) = withContext(ioDispatcher) {
        mediaItemIds.forEach { id ->
            restoreFromVault(id)
        }
    }

    override suspend fun deletePermanentlyFromVault(mediaItemId: String) = withContext(ioDispatcher) {
        val entity = vaultDao.getVaultEntity(mediaItemId)
        val vaultPath = entity?.vaultPath
        if (!vaultPath.isNullOrBlank()) {
            VaultStorageHelper.deleteFromVault(vaultPath)
        }
        vaultDao.removeFromVault(mediaItemId)
        mediaDao.deleteMediaItem(mediaItemId)
    }

    override suspend fun deleteMultiplePermanentlyFromVault(mediaItemIds: List<String>) = withContext(ioDispatcher) {
        if (mediaItemIds.isEmpty()) return@withContext
        val entities = vaultDao.getVaultEntities(mediaItemIds)
        entities.forEach { entity ->
            entity.vaultPath?.let { path ->
                VaultStorageHelper.deleteFromVault(path)
            }
        }
        vaultDao.removeMultipleFromVault(mediaItemIds)
        mediaDao.deleteMediaItems(mediaItemIds)
    }

    // --- Storage Detective (Duplicates & Ghost cleaner) ---
    override suspend fun auditStorage(): StorageAuditResult = withContext(ioDispatcher) {
        val allEntities = mediaDao.getAllMediaItems().first()
        val allFiles = allEntities.map { it.asExternalModel() }

        val ghostList = mutableListOf<MediaItem>()
        val validFiles = mutableListOf<MediaItem>()

        for (item in allFiles) {
            val filePath = item.path
            val fileObj = if (filePath.isNotBlank()) java.io.File(filePath) else null
            val isZeroByte = item.sizeBytes <= 0L || (fileObj != null && fileObj.exists() && fileObj.length() == 0L)
            val isMissing = fileObj != null && !fileObj.exists() && !item.uri.startsWith("http") && !item.uri.startsWith("content://")

            if (isZeroByte || isMissing) {
                ghostList.add(item)
            } else {
                validFiles.add(item)
            }
        }

        val sizeAndDurationGroups = validFiles
            .filter { it.sizeBytes > 1024L }
            .groupBy { "${it.sizeBytes}_${it.durationMs / 1000}" }
            .values
            .filter { it.size > 1 }

        val duplicateGroups = sizeAndDurationGroups.toList()
        val reclaimableBytes = duplicateGroups.sumOf { group ->
            group.drop(1).sumOf { it.sizeBytes }
        } + ghostList.sumOf { it.sizeBytes }

        StorageAuditResult(
            duplicateGroups = duplicateGroups,
            ghostItems = ghostList,
            reclaimableBytes = reclaimableBytes,
        )
    }

    override suspend fun cleanGhosts() = withContext(ioDispatcher) {
        val audit = auditStorage()
        audit.ghostItems.forEach { ghost ->
            deleteMediaItem(ghost.id)
        }
    }
}
