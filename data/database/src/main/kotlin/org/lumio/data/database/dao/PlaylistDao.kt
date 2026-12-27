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

data class PlaylistWithStats(
    val id: String,
    val title: String,
    val description: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isSmart: Boolean = false,
    val itemCount: Int = 0,
    val totalDurationMs: Long = 0L,
)

data class PlaylistArtworkEntry(
    val playlistId: String,
    val artworkUri: String,
)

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
        SELECT 
            p.id,
            p.title,
            p.description,
            p.createdAt,
            p.updatedAt,
            p.isSmart,
            COUNT(pe.mediaItemId) AS itemCount,
            COALESCE(SUM(m.durationMs), 0) AS totalDurationMs
        FROM playlists p
        LEFT JOIN playlist_entries pe ON p.id = pe.playlistId
        LEFT JOIN media_items m ON pe.mediaItemId = m.id
        GROUP BY p.id
        ORDER BY p.updatedAt DESC
        """
    )
    fun getAllPlaylistsWithStats(): Flow<List<PlaylistWithStats>>

    @Query(
        """
        SELECT 
            p.id,
            p.title,
            p.description,
            p.createdAt,
            p.updatedAt,
            p.isSmart,
            COUNT(pe.mediaItemId) AS itemCount,
            COALESCE(SUM(m.durationMs), 0) AS totalDurationMs
        FROM playlists p
        LEFT JOIN playlist_entries pe ON p.id = pe.playlistId
        LEFT JOIN media_items m ON pe.mediaItemId = m.id
        WHERE p.id = :id
        GROUP BY p.id
        """
    )
    fun getPlaylistWithStats(id: String): Flow<PlaylistWithStats?>

    @Query(
        """
        SELECT pe.playlistId, COALESCE(NULLIF(m.uri, ''), m.path) AS artworkUri
        FROM playlist_entries pe
        INNER JOIN media_items m ON pe.mediaItemId = m.id
        ORDER BY pe.position ASC
        """
    )
    fun getAllPlaylistArtworks(): Flow<List<PlaylistArtworkEntry>>

    @Query(
        """
        SELECT COALESCE(NULLIF(m.uri, ''), m.path)
        FROM playlist_entries pe
        INNER JOIN media_items m ON pe.mediaItemId = m.id
        WHERE pe.playlistId = :playlistId
        ORDER BY pe.position ASC
        LIMIT 4
        """
    )
    fun getPlaylistArtworks(playlistId: String): Flow<List<String>>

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
