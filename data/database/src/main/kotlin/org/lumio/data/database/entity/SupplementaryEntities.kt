package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.history.WatchHistoryItem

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

