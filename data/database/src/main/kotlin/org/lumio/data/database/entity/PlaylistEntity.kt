package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.model.playlist.PlaylistEntry

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val isSmart: Boolean = false,
)

@Entity(
    tableName = "playlist_entries",
    primaryKeys = ["playlistId", "mediaItemId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["mediaItemId"]),
    ],
)
data class PlaylistEntryEntity(
    val playlistId: String,
    val mediaItemId: String,
    val position: Int,
    val addedAt: Long,
)

fun PlaylistEntity.asExternalModel(
    itemCount: Int = 0,
    totalDurationMs: Long = 0L,
    artworkUris: List<String> = emptyList(),
): Playlist = Playlist(
    id = id,
    title = title,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt,
    itemCount = itemCount,
    totalDurationMs = totalDurationMs,
    isSmart = isSmart,
    artworkUris = artworkUris,
)

fun PlaylistEntryEntity.asExternalModel(): PlaylistEntry = PlaylistEntry(
    playlistId = playlistId,
    mediaItemId = mediaItemId,
    position = position,
    addedAt = addedAt,
)
