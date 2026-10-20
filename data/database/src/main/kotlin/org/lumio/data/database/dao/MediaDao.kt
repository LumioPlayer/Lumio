package org.lumio.data.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.lumio.data.database.entity.MediaFileEntity
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.PlaybackPositionEntity

data class ArtistSearchResult(
    val artist: String,
    val trackCount: Int,
)

data class AlbumSearchResult(
    val album: String,
    val artist: String?,
    val trackCount: Int,
)

data class MediaItemWithDetails(
    @Embedded val item: MediaItemEntity,
    @Relation(parentColumn = "id", entityColumn = "mediaItemId")
    val files: List<MediaFileEntity>,
    @Relation(parentColumn = "id", entityColumn = "mediaItemId")
    val position: PlaybackPositionEntity?,
)

@Dao
interface MediaDao {

    @Query("SELECT * FROM media_items ORDER BY addedAt DESC")
    fun getAllMediaItems(): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE (
            title LIKE '%' || :query || '%'
            OR artist LIKE '%' || :query || '%'
            OR album LIKE '%' || :query || '%'
            OR folderName LIKE '%' || :query || '%'
        )
        ORDER BY
            CASE
                WHEN LOWER(title) = LOWER(:query) THEN 1
                WHEN LOWER(title) LIKE LOWER(:query) || '%' THEN 2
                WHEN LOWER(artist) LIKE LOWER(:query) || '%' THEN 3
                WHEN LOWER(album) LIKE LOWER(:query) || '%' THEN 4
                ELSE 5
            END,
            title COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    fun searchMediaItems(query: String, limit: Int = 100): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT artist, COUNT(*) as trackCount
        FROM media_items
        WHERE artist IS NOT NULL AND TRIM(artist) != ''
          AND artist LIKE '%' || :query || '%'
        GROUP BY artist
        ORDER BY trackCount DESC, artist COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    fun searchArtists(query: String, limit: Int = 10): Flow<List<ArtistSearchResult>>

    @Query(
        """
        SELECT album, artist, COUNT(*) as trackCount
        FROM media_items
        WHERE album IS NOT NULL AND TRIM(album) != ''
          AND (album LIKE '%' || :query || '%' OR (artist IS NOT NULL AND artist LIKE '%' || :query || '%'))
        GROUP BY album, artist
        ORDER BY trackCount DESC, album COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    fun searchAlbums(query: String, limit: Int = 10): Flow<List<AlbumSearchResult>>

    @Query(
        """
        SELECT * FROM media_items
        WHERE folderId = :folderId
          AND (
            title LIKE '%' || :query || '%'
            OR artist LIKE '%' || :query || '%'
            OR album LIKE '%' || :query || '%'
          )
        ORDER BY title COLLATE NOCASE ASC
        """
    )
    fun searchMediaInFolder(folderId: String, query: String): Flow<List<MediaItemEntity>>

    @Transaction
    @Query("SELECT * FROM media_items WHERE id = :id")
    fun getMediaItemWithDetails(id: String): Flow<MediaItemWithDetails?>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    fun getMediaItem(id: String): Flow<MediaItemEntity?>

    @Query("SELECT uri FROM media_files WHERE mediaItemId = :id LIMIT 1")
    fun getMediaUri(id: String): Flow<String?>

    @Query("SELECT * FROM media_items WHERE folderId = :folderId ORDER BY title ASC")
    fun getMediaItemsByFolder(folderId: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items ORDER BY addedAt DESC LIMIT :limit")
    fun getRecentlyAdded(limit: Int = 20): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playback_positions p ON m.id = p.mediaItemId
        WHERE p.updatedAt >= :sinceTimestamp
        AND (
            CASE
                WHEN p.durationMs > 0 THEN (CAST(p.positionMs AS FLOAT) / CAST(p.durationMs AS FLOAT)) BETWEEN :minRatio AND :maxRatio
                ELSE p.positionMs >= 5000
            END
        )
        ORDER BY p.updatedAt DESC
        LIMIT :limit
        """,
    )
    fun getContinueWatching(
        sinceTimestamp: Long,
        minRatio: Float = 0.05f,
        maxRatio: Float = 0.95f,
        limit: Int = 20,
    ): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playback_positions p ON m.id = p.mediaItemId
        ORDER BY p.updatedAt DESC
        LIMIT :limit
        """,
    )
    fun getWatchHistory(limit: Int = 100): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN favorites f ON m.id = f.mediaItemId
        ORDER BY f.addedAt DESC
        """,
    )
    fun getFavorites(): Flow<List<MediaItemEntity>>

    @Upsert
    suspend fun upsertMediaItems(items: List<MediaItemEntity>)

    @Upsert
    suspend fun upsertMediaItem(item: MediaItemEntity)

    @Upsert
    suspend fun upsertMediaFiles(files: List<MediaFileEntity>)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaItem(id: String)

    @Query("SELECT id FROM media_items")
    suspend fun getAllItemIds(): List<String>

    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deleteMediaItems(ids: List<String>)

    @Query("DELETE FROM media_items WHERE id NOT IN (:validIds)")
    suspend fun deleteStaleItems(validIds: List<String>)

    @Query("UPDATE media_items SET lastPlayedAt = :timestamp, playCount = playCount + 1 WHERE id = :id OR uri = :id OR path = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)
}
