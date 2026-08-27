package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

interface MediaRepository {
    fun getAllMedia(): Flow<List<MediaItem>>
    fun getMediaItem(id: String): Flow<MediaItem?>
    fun getContinueWatching(): Flow<List<MediaItem>>
    fun getRecentlyAdded(): Flow<List<MediaItem>>
    fun getFolders(): Flow<List<Folder>>
    fun getMediaByFolder(folderId: String): Flow<List<MediaItem>>
    fun getFavorites(): Flow<List<MediaItem>>
    fun getPlaybackPosition(mediaItemId: String): Flow<PlaybackPosition?>
    suspend fun savePlaybackPosition(position: PlaybackPosition)
    suspend fun toggleFavorite(mediaItemId: String)
    suspend fun rescanMedia()
}
