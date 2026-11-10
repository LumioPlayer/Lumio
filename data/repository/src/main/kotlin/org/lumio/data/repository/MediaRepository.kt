package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

import org.lumio.core.model.playlist.Playlist

interface MediaRepository {
    fun getAllMedia(): Flow<List<MediaItem>>
    fun getCachedMedia(): List<MediaItem> = emptyList()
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
    suspend fun updateLastPlayed(mediaItemId: String, timestamp: Long = System.currentTimeMillis()) {}
    suspend fun deleteMediaItem(id: String)
    suspend fun deleteMediaItemFromDatabaseOnly(id: String)
    suspend fun toggleFavorite(mediaItemId: String)
    suspend fun rescanMedia(force: Boolean = false)
    suspend fun clearWatchHistory()
    suspend fun removeWatchHistoryItem(mediaItemId: String)

    fun getPlaylists(): Flow<List<Playlist>>
    fun getPlaylist(id: String): Flow<Playlist?>
    suspend fun createPlaylist(title: String, description: String? = null): String
    suspend fun createPlaylistWithMedia(title: String, mediaItemIds: List<String>, description: String? = null): String
    suspend fun renamePlaylist(id: String, newTitle: String)
    suspend fun deletePlaylist(id: String)
    suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String)
    suspend fun addMediaListToPlaylist(playlistId: String, mediaItemIds: List<String>)
    suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String)
    suspend fun reorderPlaylistItems(playlistId: String, fromIndex: Int, toIndex: Int)
    fun getPlaylistItems(playlistId: String): Flow<List<MediaItem>>
    suspend fun importM3uPlaylist(title: String, m3uContent: String): String = ""

    // Trash (7-day safety net)
    fun getTrashItems(): Flow<List<MediaItem>>
    suspend fun moveToTrash(mediaItemId: String)
    suspend fun restoreFromTrash(mediaItemId: String)
    suspend fun emptyTrash()
    suspend fun purgeOldTrash(retentionDays: Int = 7)

    // Storage Detective (Duplicates & Ghost cleaner)
    suspend fun auditStorage(): org.lumio.core.model.storage.StorageAuditResult
    suspend fun cleanGhosts()

    // Unified Deep Search & History
    fun searchMedia(query: String, limit: Int = 100): Flow<List<MediaItem>>
    fun searchArtists(query: String, limit: Int = 10): Flow<List<Pair<String, Int>>>
    fun searchAlbums(query: String, limit: Int = 10): Flow<List<Triple<String, String?, Int>>>
    fun searchFolders(query: String, limit: Int = 10): Flow<List<Folder>>
    fun searchPlaylists(query: String, limit: Int = 10): Flow<List<Playlist>>
    fun searchMediaInFolder(folderId: String, query: String): Flow<List<MediaItem>>
    fun getRecentSearches(limit: Int = 10): Flow<List<String>>
    suspend fun saveSearchQuery(query: String)
    suspend fun deleteSearchQuery(query: String)
    suspend fun clearSearchHistory()
}
