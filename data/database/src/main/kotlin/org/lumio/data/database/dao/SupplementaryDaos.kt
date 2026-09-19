package org.lumio.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.lumio.data.database.entity.BookmarkEntity
import org.lumio.data.database.entity.FavoriteEntity
import org.lumio.data.database.entity.FolderEntity
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.data.database.entity.ScanLocationEntity
import org.lumio.data.database.entity.TrashEntity
import org.lumio.data.database.entity.VaultEntity
import org.lumio.data.database.entity.WatchHistoryEntity

@Dao
interface HistoryDao {

    @Query("SELECT * FROM watch_history ORDER BY playedAt DESC LIMIT :limit")
    fun getHistory(limit: Int = 500): Flow<List<WatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: WatchHistoryEntity)

    @Query(
        """
        DELETE FROM watch_history WHERE id NOT IN (
            SELECT id FROM watch_history ORDER BY playedAt DESC LIMIT :keepCount
        )
        """,
    )
    suspend fun pruneHistory(keepCount: Int = 500)

    @Query("DELETE FROM watch_history WHERE mediaItemId = :mediaItemId")
    suspend fun deleteHistoryForMedia(mediaItemId: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()
}

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun getAllFolders(): Flow<List<FolderEntity>>

    @Upsert
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Query("SELECT id FROM folders")
    suspend fun getAllFolderIds(): List<String>

    @Query("DELETE FROM folders WHERE id IN (:ids)")
    suspend fun deleteFolders(ids: List<String>)

    @Query("DELETE FROM folders WHERE id NOT IN (:validIds)")
    suspend fun deleteStaleFolders(validIds: List<String>)
}

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaItemId = :mediaItemId)")
    fun isFavorite(mediaItemId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaItemId = :mediaItemId")
    suspend fun removeFavorite(mediaItemId: String)
}

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks WHERE mediaItemId = :mediaItemId ORDER BY timestampMs ASC")
    fun getBookmarks(mediaItemId: String): Flow<List<BookmarkEntity>>

    @Upsert
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)
}

@Dao
interface ScanLocationDao {

    @Query("SELECT * FROM scan_locations WHERE isEnabled = 1")
    fun getEnabledLocations(): Flow<List<ScanLocationEntity>>

    @Upsert
    suspend fun upsertLocation(location: ScanLocationEntity)

    @Query("DELETE FROM scan_locations WHERE id = :id")
    suspend fun deleteLocation(id: String)
}

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash_items ORDER BY trashedAt DESC")
    fun getAllTrashed(): Flow<List<TrashEntity>>

    @Query("SELECT mediaItemId FROM trash_items")
    fun getTrashedIds(): Flow<List<String>>

    @Query("SELECT mediaItemId FROM trash_items")
    suspend fun getTrashedIdList(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrash(item: TrashEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrashAll(items: List<TrashEntity>)

    @Query("DELETE FROM trash_items WHERE mediaItemId = :mediaItemId")
    suspend fun restoreItem(mediaItemId: String)

    @Query("DELETE FROM trash_items WHERE mediaItemId IN (:mediaItemIds)")
    suspend fun restoreItems(mediaItemIds: List<String>)

    @Query("DELETE FROM trash_items")
    suspend fun emptyTrash()

    @Query("SELECT * FROM trash_items WHERE trashedAt < :cutoffTimestamp")
    suspend fun getExpiredTrash(cutoffTimestamp: Long): List<TrashEntity>

    @Query("DELETE FROM trash_items WHERE trashedAt < :cutoffTimestamp")
    suspend fun deleteExpiredTrash(cutoffTimestamp: Long)
}

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_items ORDER BY addedAt DESC")
    fun getAllVaulted(): Flow<List<VaultEntity>>

    @Transaction
    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN vault_items v ON m.id = v.mediaItemId
        ORDER BY v.addedAt DESC
        """,
    )
    fun getVaultedMediaItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT mediaItemId FROM vault_items")
    fun getVaultedIds(): Flow<List<String>>

    @Query("SELECT mediaItemId FROM vault_items")
    suspend fun getVaultedIdList(): List<String>

    @Query("SELECT * FROM vault_items WHERE mediaItemId = :mediaItemId LIMIT 1")
    suspend fun getVaultEntity(mediaItemId: String): VaultEntity?

    @Query("SELECT * FROM vault_items WHERE mediaItemId IN (:mediaItemIds)")
    suspend fun getVaultEntities(mediaItemIds: List<String>): List<VaultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVault(item: VaultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultAll(items: List<VaultEntity>)

    @Query("DELETE FROM vault_items WHERE mediaItemId = :mediaItemId")
    suspend fun removeFromVault(mediaItemId: String)

    @Query("DELETE FROM vault_items WHERE mediaItemId IN (:mediaItemIds)")
    suspend fun removeMultipleFromVault(mediaItemIds: List<String>)

    @Query("DELETE FROM vault_items")
    suspend fun clearVault()
}

