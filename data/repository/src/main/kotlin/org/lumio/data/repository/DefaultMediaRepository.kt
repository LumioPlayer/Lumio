package org.lumio.data.repository

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.lumio.core.model.playlist.M3uHelper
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
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.SharingStarted
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.model.playlist.SMART_PLAYLIST_CONTINUE_WATCHING
import org.lumio.core.model.playlist.SMART_PLAYLIST_RECENTLY_ADDED
import org.lumio.core.model.storage.StorageAuditResult
import org.lumio.data.database.dao.PlaylistDao
import org.lumio.data.database.dao.TrashDao
import org.lumio.data.database.entity.PlaylistEntity
import org.lumio.data.database.entity.PlaylistEntryEntity
import org.lumio.data.database.entity.TrashEntity
import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.logging.LumioLog
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "DefaultMediaRepository"
private const val RESCAN_DEBOUNCE_MS = 10L * 60 * 1000L // 10 minutes

// `watch_history` is a coarse progress log (capped at 500 rows by MediaPruneWorker) with no
// readers in the hot path. The periodic saver runs every 5s, so record at most one snapshot
// per item per interval to cut steady-state writes ~6x.
private const val HISTORY_WRITE_INTERVAL_MS = 30_000L

@Singleton
class DefaultMediaRepository @Inject constructor(
    private val mediaDao: MediaDao,
    private val playbackPositionDao: PlaybackPositionDao,
    private val folderDao: FolderDao,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val trashDao: TrashDao,
    private val historyDao: org.lumio.data.database.dao.HistoryDao,
    private val mediaStoreScanner: MediaStoreScanner,
    private val thumbnailCache: org.lumio.data.thumbnail.ThumbnailCache,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
    private val searchHistoryDao: org.lumio.data.database.dao.SearchHistoryDao? = null,
    @ApplicationContext private val context: Context? = null,
    private val frameExtractor: org.lumio.data.thumbnail.FrameExtractor? = null,
) : MediaRepository {

    // Last time a watch-history snapshot was written, per media item (see HISTORY_WRITE_INTERVAL_MS).
    private val lastHistoryWriteAt = java.util.concurrent.ConcurrentHashMap<String, Long>()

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

    private fun List<MediaItem>.filterHidden(trashed: List<String>): List<MediaItem> {
        val hidden = trashed.toHashSet()
        return if (hidden.isEmpty()) this else this.filter { it.id !in hidden }
    }

    private val repositoryScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + ioDispatcher,
    )

    private val cachedMediaItems = java.util.concurrent.atomic.AtomicReference<List<MediaItem>>(emptyList())
    private var mediaObserverJob: kotlinx.coroutines.Job? = null
    private var prewarmJob: kotlinx.coroutines.Job? = null
    @Volatile
    private var lastRescanTimestampMs = 0L

    init {
        setupMediaStoreObserver()
    }

    private fun setupMediaStoreObserver() {
        val appContext = context ?: return
        try {
            val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    super.onChange(selfChange, uri)
                    mediaObserverJob?.cancel()
                    mediaObserverJob = repositoryScope.launch {
                        delay(1200)
                        try {
                            rescanMedia()
                        } catch (_: Exception) {}
                    }
                }
            }
            appContext.contentResolver.registerContentObserver(
                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
            appContext.contentResolver.registerContentObserver(
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        } catch (_: Throwable) {
            // Permission or restricted environment fallback
        }
    }

    private val hotMediaFlow = combine(
        mediaDao.getAllMediaItems().map { list -> list.map { it.asExternalModel() } },
        trashDao.getTrashedIds(),
    ) { items, trashed ->
        val filtered = items.filterHidden(trashed)
        cachedMediaItems.set(filtered)
        filtered
    }
        .distinctUntilChanged()
        .shareIn(
            scope = repositoryScope,
            started = SharingStarted.WhileSubscribed(5_000),
            replay = 1,
        )

    override fun getAllMedia(): Flow<List<MediaItem>> = hotMediaFlow

    override fun getCachedMedia(): List<MediaItem> = cachedMediaItems.get()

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
        ) { items, trashed ->
            items.filterHidden(trashed)
        }
    }

    override fun getWatchHistory(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getWatchHistory().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            items.filterHidden(trashed)
        }

    override fun getRecentlyAdded(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getRecentlyAdded(20).map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            items.filterHidden(trashed)
        }

    override fun getFolders(): Flow<List<Folder>> =
        folderDao.getAllFolders().map { list -> list.map { it.asExternalModel() } }

    override fun getMediaByFolder(folderId: String): Flow<List<MediaItem>> =
        combine(
            mediaDao.getMediaItemsByFolder(folderId).map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            items.filterHidden(trashed)
        }

    override fun getFavorites(): Flow<List<MediaItem>> =
        combine(
            mediaDao.getFavorites().map { list -> list.map { it.asExternalModel() } },
            trashDao.getTrashedIds(),
        ) { items, trashed ->
            items.filterHidden(trashed)
        }

    override fun getPlaybackPosition(mediaItemId: String): Flow<PlaybackPosition?> =
        playbackPositionDao.getPosition(mediaItemId).map { it?.asExternalModel() }

    override fun getAllPlaybackPositions(): Flow<Map<String, PlaybackPosition>> =
        playbackPositionDao.getAllPositions().map { list ->
            list.associate { it.mediaItemId to it.asExternalModel() }
        }.distinctUntilChanged()

    override suspend fun savePlaybackPosition(position: PlaybackPosition) = withContext(ioDispatcher) {
        // NOTE: intentionally does NOT touch `media_items`. Playback progress is high-frequency
        // (every 5s while playing); writing it into the media table would invalidate the whole
        // library query (SELECT * FROM media_items) and force every library screen to re-query,
        // re-map and recompose. `lastPlayedAt`/`playCount` are updated once per track instead
        // (see MediaRepository.updateLastPlayed, called from the player's media-change hook).
        playbackPositionDao.upsertPosition(position.asEntity())
        val completedPct = if (position.durationMs > 0) {
            (position.positionMs.toFloat() / position.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        // Throttle: the saver runs every 5s, but history is a coarse log — one snapshot per
        // item per interval is enough and avoids a write on every tick.
        val lastWrite = lastHistoryWriteAt[position.mediaItemId]
        if (lastWrite == null || position.updatedAt - lastWrite >= HISTORY_WRITE_INTERVAL_MS) {
            lastHistoryWriteAt[position.mediaItemId] = position.updatedAt
            historyDao.insertHistory(
                org.lumio.data.database.entity.WatchHistoryEntity(
                    mediaItemId = position.mediaItemId,
                    playedAt = position.updatedAt,
                    durationWatchedMs = position.positionMs,
                    completedPercentage = completedPct,
                ),
            )
        }
    }

    override suspend fun clearPlaybackPosition(mediaItemId: String) = withContext(ioDispatcher) {
        playbackPositionDao.deletePosition(mediaItemId)
    }

    override suspend fun updateLastPlayed(mediaItemId: String, timestamp: Long) = withContext(ioDispatcher) {
        mediaDao.updateLastPlayed(mediaItemId, timestamp)
    }

    override suspend fun deleteMediaItem(id: String) = withContext(ioDispatcher) {
        if (context != null) {
            try {
                val entity = mediaDao.getMediaItem(id).first()
                if (entity != null) {
                    val result = FileDeletionHelper.deleteFile(context, entity.uri, entity.path)
                    if (result is DeletionResult.RequiresConsent) {
                        LumioLog.w(TAG, "deleteMediaItem requires user consent for $id; postponing entity removal")
                        return@withContext
                    }
                }
            } catch (e: Exception) {
                LumioLog.w(TAG, "Error deleting file for $id: ${e.message}")
            }
        }
        deleteMediaItemFromDatabaseOnly(id)
    }

    override suspend fun deleteMediaItemFromDatabaseOnly(id: String) = withContext(ioDispatcher) {
        var uri: String? = null
        var path: String? = null
        try {
            val entity = mediaDao.getMediaItem(id).first()
            if (entity != null) {
                uri = entity.uri
                path = entity.path
            }
        } catch (_: Exception) {}
        mediaDao.deleteMediaItem(id)
        playbackPositionDao.deletePosition(id)
        favoriteDao.removeFavorite(id)
        historyDao.deleteHistoryForMedia(id)
        thumbnailCache.remove(id)
        if (!uri.isNullOrBlank()) {
            thumbnailCache.remove(org.lumio.data.thumbnail.ThumbnailCache.buildCacheKey(uri))
        }
        if (!path.isNullOrBlank()) {
            thumbnailCache.remove(org.lumio.data.thumbnail.ThumbnailCache.buildCacheKey(path))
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

    override suspend fun rescanMedia(force: Boolean) = withContext(ioDispatcher) {
        val now = System.currentTimeMillis()
        if (!force && lastRescanTimestampMs > 0L && (now - lastRescanTimestampMs) < RESCAN_DEBOUNCE_MS) {
            org.lumio.core.logging.LumioLog.i(TAG, "rescanMedia: Debounced, skipped. Last scan was ${(now - lastRescanTimestampMs) / 1000}s ago.")
            return@withContext
        }
        lastRescanTimestampMs = now
        try {
            purgeOldTrash(7)
        } catch (_: Exception) {}
        val existingItems = mediaDao.getAllMediaItems().first()
        val existingLookup = mutableMapOf<String, String>()
        val existingMap = existingItems.associateBy { it.id }
        existingItems.forEach { entity ->
            if (entity.uri.isNotBlank()) existingLookup[entity.uri] = entity.id
            if (entity.path.isNotBlank()) existingLookup[entity.path] = entity.id
        }
        val result = mediaStoreScanner.performFullScan(existingLookup)
        val mergedItems = result.items.map { item ->
            val existing = existingMap[item.id]
            if (existing != null) {
                item.copy(
                    durationMs = if (item.durationMs <= 0L && existing.durationMs > 0L) existing.durationMs else item.durationMs,
                    width = item.width ?: existing.width,
                    height = item.height ?: existing.height,
                    videoCodec = existing.videoCodec ?: item.videoCodec,
                    audioCodec = existing.audioCodec ?: item.audioCodec,
                    hdrFormat = existing.hdrFormat ?: item.hdrFormat,
                    frameRate = existing.frameRate ?: item.frameRate,
                    bitrate = item.bitrate ?: existing.bitrate,
                    lastPlayedAt = existing.lastPlayedAt ?: item.lastPlayedAt,
                    playCount = if (existing.playCount > 0) existing.playCount else item.playCount,
                )
            } else {
                item
            }
        }
        mergedItems.chunked(500).forEach { chunk ->
            mediaDao.upsertMediaItems(chunk)
        }
        result.files.chunked(500).forEach { chunk ->
            mediaDao.upsertMediaFiles(chunk)
        }
        result.folders.chunked(500).forEach { chunk ->
            folderDao.upsertFolders(chunk)
        }

        // Prune deleted items safely avoiding SQLite 999 parameter limit & guarding against accidental cascade deletion
        val scannedItemIds = result.items.map { it.id }.toSet()
        val existingItemIds = mediaDao.getAllItemIds()
        if (scannedItemIds.isNotEmpty() || existingItemIds.size < 5) {
            val itemMap = existingItems.associateBy { it.id }
            val staleItemIds = existingItemIds.filter { id ->
                if (id in scannedItemIds) return@filter false
                val item = itemMap[id] ?: return@filter false
                val path = item.path
                val uri = item.uri
                // Never prune network streams or remote URLs
                if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("rtsp://") ||
                    uri.startsWith("http://") || uri.startsWith("https://") || uri.startsWith("rtsp://")
                ) {
                    return@filter false
                }
                // Only prune local files if the file does not exist on disk
                if (path.isNotBlank() && path.startsWith("/")) {
                    !java.io.File(path).exists()
                } else if (uri.startsWith("content://media/")) {
                    // Stale MediaStore content URI that was deleted from device MediaStore
                    true
                } else {
                    // Non-MediaStore content URIs (SAF, downloads) or custom imports
                    false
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

        prewarmVideoThumbnails()
    }

    private fun prewarmVideoThumbnails() {
        val extractor = frameExtractor ?: return
        prewarmJob?.cancel()
        prewarmJob = repositoryScope.launch {
            try {
                val recentItems = mediaDao.getRecentlyAdded(limit = 50).first()
                val videoExtensions = setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "flv", "m4v", "wmv")
                for (item in recentItems) {
                    if (org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive) {
                        break
                    }
                    val targetUriStr = item.uri.ifBlank { item.path }
                    if (targetUriStr.isBlank()) continue

                    val ext = targetUriStr.substringAfterLast('.', "").lowercase()
                    val isVideo = item.width != null || item.mimeType.startsWith("video/") || ext in videoExtensions || targetUriStr.contains("/video/")
                    if (!isVideo) continue

                    val cacheKey = org.lumio.data.thumbnail.ThumbnailCache.buildCacheKey(targetUriStr)
                    if (thumbnailCache.getFromDisk(cacheKey) == null) {
                        val parsedUri = if (targetUriStr.startsWith("/")) {
                            Uri.fromFile(File(targetUriStr))
                        } else {
                            Uri.parse(targetUriStr)
                        }
                        extractor.extractFrame(parsedUri) { bitmap ->
                            thumbnailCache.putInMemory(cacheKey, bitmap)
                            thumbnailCache.saveToDisk(cacheKey, bitmap)
                        }
                        delay(25)
                    }
                }
            } catch (e: Exception) {
                LumioLog.w(TAG, "Thumbnail pre-warming error: ${e.message}")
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
        combine(
            playlistDao.getAllPlaylistsWithStats(),
            playlistDao.getAllPlaylistArtworks(),
            mediaDao.getRecentlyAdded(limit = 20),
            mediaDao.getContinueWatching(
                sinceTimestamp = System.currentTimeMillis() - 30L * 24 * 3600 * 1000L,
                limit = 20,
            ),
        ) { statsList, artworks, recentlyAdded, continueWatching ->
            val userPlaylists = statsList.map { stats ->
                Playlist(
                    id = stats.id,
                    title = stats.title,
                    description = stats.description,
                    createdAt = stats.createdAt,
                    updatedAt = stats.updatedAt,
                    itemCount = stats.itemCount,
                    totalDurationMs = stats.totalDurationMs,
                    isSmart = stats.isSmart,
                    artworkUris = artworks
                        .filter { it.playlistId == stats.id }
                        .map { it.artworkUri }
                        .filter { it.isNotBlank() }
                        .take(4),
                )
            }

            val smartPlaylists = mutableListOf<Playlist>()
            if (continueWatching.isNotEmpty()) {
                smartPlaylists.add(
                    Playlist(
                        id = SMART_PLAYLIST_CONTINUE_WATCHING,
                        title = "Continue Watching",
                        description = "In-progress videos and episodes",
                        itemCount = continueWatching.size,
                        totalDurationMs = continueWatching.sumOf { it.durationMs },
                        isSmart = true,
                        artworkUris = continueWatching.map { it.uri.ifBlank { it.path } }.filter { it.isNotBlank() }.take(4),
                    ),
                )
            }

            smartPlaylists + userPlaylists
        }

    override fun getPlaylist(id: String): Flow<Playlist?> = when (id) {
        SMART_PLAYLIST_RECENTLY_ADDED -> mediaDao.getRecentlyAdded(limit = 50).map { items ->
            Playlist(
                id = SMART_PLAYLIST_RECENTLY_ADDED,
                title = "Recently Added",
                description = "Latest media added to your library",
                itemCount = items.size,
                totalDurationMs = items.sumOf { it.durationMs },
                isSmart = true,
                artworkUris = items.map { it.uri.ifBlank { it.path } }.filter { it.isNotBlank() }.take(4),
            )
        }
        SMART_PLAYLIST_CONTINUE_WATCHING -> mediaDao.getContinueWatching(
            sinceTimestamp = System.currentTimeMillis() - 30L * 24 * 3600 * 1000L,
            limit = 50,
        ).map { items ->
            Playlist(
                id = SMART_PLAYLIST_CONTINUE_WATCHING,
                title = "Continue Watching",
                description = "In-progress videos and episodes",
                itemCount = items.size,
                totalDurationMs = items.sumOf { it.durationMs },
                isSmart = true,
                artworkUris = items.map { it.uri.ifBlank { it.path } }.filter { it.isNotBlank() }.take(4),
            )
        }
        else -> combine(
            playlistDao.getPlaylistWithStats(id),
            playlistDao.getPlaylistArtworks(id),
        ) { stats, artworks ->
            stats?.let {
                Playlist(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt,
                    itemCount = it.itemCount,
                    totalDurationMs = it.totalDurationMs,
                    isSmart = it.isSmart,
                    artworkUris = artworks.filter { uri -> uri.isNotBlank() }.take(4),
                )
            }
        }
    }

    override suspend fun createPlaylist(title: String, description: String?): String =
        createPlaylistWithMedia(title, emptyList(), description)

    override suspend fun createPlaylistWithMedia(title: String, mediaItemIds: List<String>, description: String?): String = withContext(ioDispatcher) {
        val trimmed = title.trim()
        val finalTitle = if (trimmed.isBlank()) "New Playlist" else trimmed
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = PlaylistEntity(
            id = id,
            title = finalTitle,
            description = description,
            createdAt = now,
            updatedAt = now,
        )
        playlistDao.upsertPlaylist(entity)
        if (mediaItemIds.isNotEmpty()) {
            val distinctIds = mediaItemIds.distinct()
            val entries = distinctIds.mapIndexed { idx, mediaId ->
                PlaylistEntryEntity(
                    playlistId = id,
                    mediaItemId = mediaId,
                    position = idx,
                    addedAt = now,
                )
            }
            playlistDao.insertEntries(entries)
        }
        id
    }

    override suspend fun renamePlaylist(id: String, newTitle: String) = withContext(ioDispatcher) {
        if (id == SMART_PLAYLIST_RECENTLY_ADDED || id == SMART_PLAYLIST_CONTINUE_WATCHING) return@withContext
        val trimmed = newTitle.trim()
        if (trimmed.isNotBlank()) {
            playlistDao.renamePlaylist(id, trimmed)
        }
    }

    override suspend fun deletePlaylist(id: String) = withContext(ioDispatcher) {
        if (id == SMART_PLAYLIST_RECENTLY_ADDED || id == SMART_PLAYLIST_CONTINUE_WATCHING) return@withContext
        playlistDao.deletePlaylist(id)
    }

    override suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String) =
        addMediaListToPlaylist(playlistId, listOf(mediaItemId))

    override suspend fun addMediaListToPlaylist(playlistId: String, mediaItemIds: List<String>) = withContext(ioDispatcher) {
        if (mediaItemIds.isEmpty()) return@withContext
        val existing = playlistDao.getEntries(playlistId)
        val existingSet = existing.map { it.mediaItemId }.toSet()
        val newItems = mediaItemIds.distinct().filter { it !in existingSet }
        if (newItems.isEmpty()) return@withContext
        var startPos = (existing.maxOfOrNull { it.position } ?: -1) + 1
        val now = System.currentTimeMillis()
        val entries = newItems.map { mediaId ->
            PlaylistEntryEntity(
                playlistId = playlistId,
                mediaItemId = mediaId,
                position = startPos++,
                addedAt = now,
            )
        }
        playlistDao.insertEntries(entries)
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

    override fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>> = when (playlistId) {
        SMART_PLAYLIST_RECENTLY_ADDED -> mediaDao.getRecentlyAdded(limit = 50).map { list -> list.map { it.asExternalModel() } }
        SMART_PLAYLIST_CONTINUE_WATCHING -> mediaDao.getContinueWatching(
            sinceTimestamp = System.currentTimeMillis() - 30L * 24 * 3600 * 1000L,
            limit = 50,
        ).map { list -> list.map { it.asExternalModel() } }
        else -> playlistDao.getPlaylistItems(playlistId).map { list -> list.map { it.asExternalModel() } }
    }

    override suspend fun importM3uPlaylist(title: String, m3uContent: String): String = withContext(ioDispatcher) {
        val parsed = M3uHelper.parseM3u(m3uContent, fallbackTitle = title)
        val allMediaEntities = mediaDao.getAllMediaItems().first()
        val mediaItemIds = mutableListOf<String>()

        for (track in parsed.tracks) {
            val trackFilename = track.pathOrUrl.substringAfterLast('/')
            val match = allMediaEntities.firstOrNull { media ->
                media.path.equals(track.pathOrUrl, ignoreCase = true) ||
                    media.uri.equals(track.pathOrUrl, ignoreCase = true) ||
                    (trackFilename.isNotBlank() && media.path.substringAfterLast('/').equals(trackFilename, ignoreCase = true)) ||
                    media.title.equals(track.title, ignoreCase = true)
            }
            if (match != null) {
                mediaItemIds.add(match.id)
            }
        }

        createPlaylistWithMedia(
            title = parsed.title.ifBlank { title },
            mediaItemIds = mediaItemIds.distinct(),
            description = "Imported from M3U (${mediaItemIds.size} tracks matched)",
        )
    }

    // --- Trash (Deprecated - direct permanent deletion used) ---
    override fun getTrashItems(): Flow<List<MediaItem>> = kotlinx.coroutines.flow.flowOf(emptyList())

    override suspend fun moveToTrash(mediaItemId: String) = withContext(ioDispatcher) {
        deleteMediaItem(mediaItemId)
    }

    override suspend fun restoreFromTrash(mediaItemId: String) = Unit

    override suspend fun emptyTrash() = Unit

    override suspend fun purgeOldTrash(retentionDays: Int) = Unit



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

    override fun searchMedia(query: String, limit: Int): Flow<List<MediaItem>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            getAllMedia()
        } else {
            mediaDao.searchMediaItems(trimmed, limit).map { entities ->
                entities.map { it.asExternalModel() }
            }
        }
    }

    override fun searchArtists(query: String, limit: Int): Flow<List<Pair<String, Int>>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            mediaDao.searchArtists(trimmed, limit).map { results ->
                results.map { it.artist to it.trackCount }
            }
        }
    }

    override fun searchAlbums(query: String, limit: Int): Flow<List<Triple<String, String?, Int>>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            mediaDao.searchAlbums(trimmed, limit).map { results ->
                results.map { Triple(it.album, it.artist, it.trackCount) }
            }
        }
    }

    override fun searchFolders(query: String, limit: Int): Flow<List<Folder>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            getFolders()
        } else {
            folderDao.searchFolders(trimmed, limit).map { entities ->
                entities.map { it.asExternalModel() }
            }
        }
    }

    override fun searchPlaylists(query: String, limit: Int): Flow<List<Playlist>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            getPlaylists()
        } else {
            playlistDao.searchPlaylists(trimmed, limit).map { entities ->
                entities.map { it.asExternalModel() }
            }
        }
    }

    override fun searchMediaInFolder(folderId: String, query: String): Flow<List<MediaItem>> {
        val trimmed = query.trim()
        return if (trimmed.isBlank()) {
            getMediaByFolder(folderId)
        } else {
            mediaDao.searchMediaInFolder(folderId, trimmed).map { entities ->
                entities.map { it.asExternalModel() }
            }
        }
    }

    override fun getRecentSearches(limit: Int): Flow<List<String>> {
        return searchHistoryDao?.getRecentSearches(limit) ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    override suspend fun saveSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length >= 2 && searchHistoryDao != null) {
            withContext(ioDispatcher) {
                searchHistoryDao.insertSearch(
                    org.lumio.data.database.entity.SearchHistoryEntity(
                        query = trimmed,
                        searchedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    override suspend fun deleteSearchQuery(query: String) {
        val trimmed = query.trim()
        if (searchHistoryDao != null) {
            withContext(ioDispatcher) {
                searchHistoryDao.deleteSearch(trimmed)
            }
        }
    }

    override suspend fun clearSearchHistory() {
        if (searchHistoryDao != null) {
            withContext(ioDispatcher) {
                searchHistoryDao.clearAll()
            }
        }
    }
}
