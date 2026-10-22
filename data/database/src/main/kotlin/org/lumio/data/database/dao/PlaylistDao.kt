package org.lumio.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.PlaylistEntity
import org.lumio.data.database.entity.PlaylistEntryEntity

@Dao
interface PlaylistDao {

    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE title LIKE '%' || :query || '%' ORDER BY title COLLATE NOCASE ASC LIMIT :limit")
    fun searchPlaylists(query: String, limit: Int = 10): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun getPlaylist(id: String): Flow<PlaylistEntity?>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_entries pe ON m.id = pe.mediaItemId
        WHERE pe.playlistId = :playlistId
        ORDER BY pe.position ASC
        """,
    )
    fun getPlaylistItems(playlistId: String): Flow<List<MediaItemEntity>>

    @Upsert
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET title = :newTitle, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renamePlaylist(id: String, newTitle: String, updatedAt: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<PlaylistEntryEntity>)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId AND mediaItemId = :mediaItemId")
    suspend fun removeEntry(playlistId: String, mediaItemId: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getEntries(playlistId: String): List<PlaylistEntryEntity>
}
