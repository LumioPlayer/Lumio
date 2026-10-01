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
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.lumio.core.platform.storage.FileDeletionHelper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

@Singleton
class DefaultMediaRepository @Inject constructor(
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
    @ApplicationContext private val context: Context? = null,
) : MediaRepository {

    private fun copyAndRemove(src: File, dest: File): Boolean {
        return try {
            FileInputStream(src).use { inStream ->
                FileOutputStream(dest).use { outStream ->
                    inStream.copyTo(outStream)
                }
            }
            src.delete()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun computeFileHeaderChecksum(path: String): Long? {
        if (path.isBlank()) return null
        return try {
            val file = File(path)
            if (!file.exists() || !file.isFile || file.length() == 0L) return null
            val buffer = ByteArray(8192)
            val bytesRead = FileInputStream(file).use { it.read(buffer) }
            if (bytesRead <= 0) return null
            val crc = java.util.zip.CRC32()
            crc.update(buffer, 0, bytesRead)
            crc.value
        } catch (_: Exception) {
            null
        }
    }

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
        if (context != null) {
            try {
                val entity = mediaDao.getMediaItem(id).first()
                if (entity != null) {
                    if (entity.path.isNotBlank()) {
                        val file = File(entity.path)
                        if (file.exists() && file.isFile) {
                            file.delete()
                        }
                    }
                    if (entity.uri.isNotBlank() && entity.uri.startsWith("content://")) {
                        try {
                            context.contentResolver.delete(Uri.parse(entity.uri), null, null)
                        } catch (_: Exception) {}
                    }
                }
            } catch (_: Exception) {}
        }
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
        try {
            purgeOldTrash(7)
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

        // Prune deleted items safely avoiding SQLite 999 parameter limit & guarding against accidental cascade deletion
        val scannedItemIds = result.items.map { it.id }.toSet()
        val existingItemIds = mediaDao.getAllItemIds()
        if (scannedItemIds.isNotEmpty() || existingItemIds.size < 5) {
            val pathMap = existingItems.associate { it.id to it.path }
            val staleItemIds = existingItemIds.filter { id ->
                if (id in scannedItemIds) return@filter false
                val path = pathMap[id]
                // Only prune if the physical file does not exist on disk
                if (!path.isNullOrBlank() && path.startsWith("/")) {
                    !java.io.File(path).exists()
                } else {
                    true
                }
            }
            if (staleItemIds.isNotEmpty()) {
                staleItemIds.chunked(500).forEach { chunk ->
                    mediaDao.deleteMediaItems(chunk)
                }
            }
        }

        // Prune deleted folders safely
        val scannedFolderIds = result.folders.map { it.id }.toSet()
        val existingFolderIds = folderDao.getAllFolderIds()
        if (scannedFolderIds.isNotEmpty() || existingFolderIds.size < 5) {
            val staleFolderIds = existingFolderIds.filter { it !in scannedFolderIds }
            if (staleFolderIds.isNotEmpty()) {
                staleFolderIds.chunked(500).forEach { chunk ->
                    folderDao.deleteFolders(chunk)
                }
            }
        }
    }

    override suspend fun clearWatchHistory() = withContext(ioDispatcher) {
        historyDao.clearHistory()
        playbackPositionDao.clearAllPositions()
    }

    override suspend fun removeWatchHistoryItem(mediaItemId: String) = withContext(ioDispatcher) {
        historyDao.deleteHistoryForMedia(mediaItemId)
        playbackPositionDao.deletePosition(mediaItemId)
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
        val existing = playlistDao.getEntries(playlistId)
        val nextPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val entry = PlaylistEntryEntity(
            playlistId = playlistId,
            mediaItemId = mediaItemId,
            position = nextPos,
            addedAt = System.currentTimeMillis(),
        )
        playlistDao.insertEntries(listOf(entry))
    }

    override suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String) = withContext(ioDispatcher) {
        playlistDao.removeEntry(playlistId, mediaItemId)
    }

    override suspend fun reorderPlaylistItems(playlistId: String, fromIndex: Int, toIndex: Int) = withContext(ioDispatcher) {
        val entries = playlistDao.getEntries(playlistId).toMutableList()
        if (fromIndex in entries.indices && toIndex in entries.indices && fromIndex != toIndex) {
            val moved = entries.removeAt(fromIndex)
            entries.add(toIndex, moved)
            val updated = entries.mapIndexed { idx, item ->
                item.copy(position = idx)
            }
            playlistDao.insertEntries(updated)
        }
    }

    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> =
        playlistDao.getPlaylistItems(playlistId).map { list -> list.map { it.asExternalModel() } }

    // --- Trash (7-day safety net) ---
    override fun getTrashItems(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            val trashedSet = trashed.toHashSet()
            items.filter { it.id in trashedSet }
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

    override suspend fun restoreFromTrash(mediaItemId: String) = withContext(ioDispatcher) {
        trashDao.restoreItem(mediaItemId)
    }

    override suspend fun emptyTrash() = withContext(ioDispatcher) {
        val trashedIds = trashDao.getTrashedIdList()
        trashedIds.forEach { id ->
            deleteMediaItem(id)
        }
        trashDao.emptyTrash()
    }

    override suspend fun purgeOldTrash(retentionDays: Int) = withContext(ioDispatcher) {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays.toLong())
        val expired = trashDao.getExpiredTrash(cutoff)
        expired.forEach { item ->
            deleteMediaItem(item.mediaItemId)
        }
        trashDao.deleteExpiredTrash(cutoff)
    }

    // --- Private Vault (Biometric hidden media) ---
    override fun getVaultItems(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
            vaultDao.getVaultedIds(),
        ) { items, vaulted ->
            val vaultedSet = vaulted.toHashSet()
            items.filter { it.id in vaultedSet }
        }

    override suspend fun moveToVault(mediaItemId: String) = withContext(ioDispatcher) {
        if (context != null) {
            try {
                val entity = mediaDao.getMediaItem(mediaItemId).first()
                if (entity != null && entity.path.isNotBlank()) {
                    val sourceFile = File(entity.path)
                    if (sourceFile.exists() && sourceFile.isFile) {
                        val vaultDir = File(context.filesDir, ".vault").apply {
                            if (!exists()) {
                                mkdirs()
                                File(this, ".nomedia").createNewFile()
                            }
                        }
                        val destFile = File(vaultDir, "${entity.id}_${sourceFile.name}")
                        val moved = if (sourceFile.renameTo(destFile)) {
                            true
                        } else {
                            copyAndRemove(sourceFile, destFile)
                        }
                        if (moved || destFile.exists()) {
                            mediaDao.upsertMediaItems(listOf(entity.copy(path = destFile.absolutePath, uri = destFile.toURI().toString())))
                            
                            // Delete from MediaStore so it immediately vanishes from gallery/external apps
                            if (entity.uri.isNotBlank() && entity.uri.startsWith("content://")) {
                                try {
                                    context.contentResolver.delete(Uri.parse(entity.uri), null, null)
                                } catch (_: Exception) {}
                            }
                            
                            // Remove original public file
                            if (sourceFile.exists()) {
                                try {
                                    sourceFile.delete()
                                } catch (_: Exception) {}
                            }
                            
                            // Hide on disk if delete was restricted by scoped storage
                            if (sourceFile.exists()) {
                                try {
                                    val hiddenFile = File(sourceFile.parentFile, ".${sourceFile.name}")
                                    sourceFile.renameTo(hiddenFile)
                                } catch (_: Exception) {}
                            }
                            
                            android.media.MediaScannerConnection.scanFile(context, arrayOf(sourceFile.absolutePath), null, null)
                        }
                    }
                }
            } catch (_: Exception) {}
        }
        vaultDao.insertVault(
            VaultEntity(
                mediaItemId = mediaItemId,
                addedAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun restoreFromVault(mediaItemId: String) = withContext(ioDispatcher) {
        var restoredSuccessfully = false
        if (context != null) {
            try {
                val entity = mediaDao.getMediaItem(mediaItemId).first()
                if (entity != null && entity.path.isNotBlank() && entity.path.contains(".vault")) {
                    val vaultFile = File(entity.path)
                    if (vaultFile.exists()) {
                        val originalName = vaultFile.name.substringAfter("${entity.id}_")
                        val isAudio = entity.asExternalModel().isAudio
                        val mimeType = entity.mimeType.ifBlank { if (isAudio) "audio/*" else "video/*" }

                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                            val contentValues = android.content.ContentValues().apply {
                                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, originalName)
                                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType)
                                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, if (isAudio) android.os.Environment.DIRECTORY_MUSIC else android.os.Environment.DIRECTORY_MOVIES)
                                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                            }
                            val collection = if (isAudio) {
                                android.provider.MediaStore.Audio.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            } else {
                                android.provider.MediaStore.Video.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
                            }
                            val insertedUri = context.contentResolver.insert(collection, contentValues)
                            if (insertedUri != null) {
                                context.contentResolver.openOutputStream(insertedUri)?.use { outStream ->
                                    FileInputStream(vaultFile).use { inStream ->
                                        inStream.copyTo(outStream)
                                    }
                                }
                                contentValues.clear()
                                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                                context.contentResolver.update(insertedUri, contentValues, null, null)
                                vaultFile.delete()
                                mediaDao.upsertMediaItems(listOf(entity.copy(path = "", uri = insertedUri.toString())))
                                restoredSuccessfully = true
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            val publicDir = android.os.Environment.getExternalStoragePublicDirectory(
                                if (isAudio) android.os.Environment.DIRECTORY_MUSIC else android.os.Environment.DIRECTORY_MOVIES
                            )
                            if (!publicDir.exists()) publicDir.mkdirs()
                            val destFile = File(publicDir, originalName)
                            if (vaultFile.renameTo(destFile) || copyAndRemove(vaultFile, destFile)) {
                                mediaDao.upsertMediaItems(listOf(entity.copy(path = destFile.absolutePath, uri = destFile.toURI().toString())))
                                android.media.MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), null, null)
                                restoredSuccessfully = true
                            }
                        }
                    } else {
                        restoredSuccessfully = true
                    }
                }
            } catch (_: Exception) {}
        }
        if (restoredSuccessfully) {
            vaultDao.removeFromVault(mediaItemId)
        }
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

        val duplicateGroups = sizeAndDurationGroups.mapNotNull { group ->
            val byChecksum = group.groupBy { item ->
                val checksum = computeFileHeaderChecksum(item.path)
                if (checksum != null) {
                    "${item.sizeBytes}_$checksum"
                } else {
                    item.id
                }
            }
            val trueDuplicates = byChecksum.values.filter { it.size > 1 }
            trueDuplicates.ifEmpty { null }
        }.flatten()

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
