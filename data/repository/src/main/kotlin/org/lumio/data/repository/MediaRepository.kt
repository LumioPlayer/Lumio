package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

import org.lumio.core.model.playlist.Playlist

interface MediaRepository {
    fun getAllMedia(): Flow<List<MediaItem>>
    fun getMediaItem(id: String): Flow<MediaItem?>
    fun getMediaUri(id: String): Flow<String?>
    fun getContinueWatching(): Flow<List<MediaItem>>
    fun getWatchHistory(): Flow<List<MediaItem>>
    fun getRecentlyAdded(): Flow<List<MediaItem>>
    fun getFolders(): Flow<List<Folder>>
    fun getMediaByFolder(folderId: String): Flow<List<MediaItem>>
    fun getFavorites(): Flow<List<MediaItem>>
    fun getPlaybackPosition(mediaItemId: String): Flow<PlaybackPosition?>
    fun getAllPlaybackPositions(): Flow<Map<String, PlaybackPosition>>
    suspend fun savePlaybackPosition(position: PlaybackPosition)
    suspend fun clearPlaybackPosition(mediaItemId: String)
    suspend fun deleteMediaItem(id: String)
    suspend fun deleteMediaItems(ids: List<String>)
    suspend fun toggleFavorite(mediaItemId: String)
    suspend fun rescanMedia()
    suspend fun clearWatchHistory()

    fun getPlaylists(): Flow<List<Playlist>>
    fun getPlaylist(id: String): Flow<Playlist?>
    suspend fun createPlaylist(title: String, description: String? = null): String
    suspend fun deletePlaylist(id: String)
    suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String)
    suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String)
    fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>>

    // Trash (30-day safety net)
    fun getTrashItems(): Flow<List<MediaItem>>
    fun getTrashItemsWithTimestamps(): Flow<List<Pair<MediaItem, Long>>>
    suspend fun moveToTrash(mediaItemId: String)
    suspend fun moveItemsToTrash(mediaItemIds: List<String>)
    suspend fun restoreFromTrash(mediaItemId: String)
    suspend fun restoreItemsFromTrash(mediaItemIds: List<String>)
    suspend fun emptyTrash()
    suspend fun purgeOldTrash(retentionDays: Int = 30)

    // Private Vault (Biometric hidden media)
    fun getVaultItems(): Flow<List<MediaItem>>
    suspend fun moveToVault(mediaItemId: String)
    suspend fun moveItemsToVault(mediaItemIds: List<String>)
    suspend fun restoreFromVault(mediaItemId: String)
    suspend fun restoreItemsFromVault(mediaItemIds: List<String>)
    suspend fun deletePermanentlyFromVault(mediaItemId: String)
    suspend fun deleteMultiplePermanentlyFromVault(mediaItemIds: List<String>)

    // Storage Detective (Duplicates & Ghost cleaner)
    suspend fun auditStorage(): org.lumio.core.model.storage.StorageAuditResult
    suspend fun cleanGhosts()
}
