package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.bookmark.Bookmark
import org.lumio.core.model.history.WatchHistoryItem
import org.lumio.core.model.scan.ScanLocation

@Entity(
    tableName = "favorites",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaItemId"], unique = true),
    ],
)
data class FavoriteEntity(
    @PrimaryKey val mediaItemId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "watch_history",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaItemId"]),
        Index(value = ["playedAt"]),
    ],
)
data class WatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaItemId: String,
    val playedAt: Long,
    val durationWatchedMs: Long,
    val completedPercentage: Float,
)

fun WatchHistoryEntity.asExternalModel(): WatchHistoryItem = WatchHistoryItem(
    mediaItemId = mediaItemId,
    playedAt = playedAt,
    durationWatchedMs = durationWatchedMs,
    completedPercentage = completedPercentage,
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaItemId"]),
    ],
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val mediaItemId: String,
    val timestampMs: Long,
    val label: String?,
    val createdAt: Long,
)

fun BookmarkEntity.asExternalModel(): Bookmark = Bookmark(
    id = id,
    mediaItemId = mediaItemId,
    timestampMs = timestampMs,
    label = label,
    createdAt = createdAt,
)

@Entity(tableName = "scan_locations")
data class ScanLocationEntity(
    @PrimaryKey val id: String,
    val uri: String,
    val path: String?,
    val isMediaStore: Boolean,
    val lastScannedAt: Long,
    val isEnabled: Boolean,
)

fun ScanLocationEntity.asExternalModel(): ScanLocation = ScanLocation(
    id = id,
    uri = uri,
    path = path,
    isMediaStore = isMediaStore,
    lastScannedAt = lastScannedAt,
    isEnabled = isEnabled,
)

@Entity(
    tableName = "trash_items",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaItemId"], unique = true),
        Index(value = ["trashedAt"]),
    ],
)
data class TrashEntity(
    @PrimaryKey val mediaItemId: String,
    val trashedAt: Long = System.currentTimeMillis(),
    val originalPath: String? = null,
)

@Entity(
    tableName = "vault_items",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["mediaItemId"], unique = true),
        Index(value = ["addedAt"]),
    ],
)
data class VaultEntity(
    @PrimaryKey val mediaItemId: String,
    val addedAt: Long = System.currentTimeMillis(),
    val originalPath: String? = null,
    val vaultPath: String? = null,
)

