package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.media.MediaFile

@Entity(
    tableName = "media_files",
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
        Index(value = ["uri"], unique = true),
    ],
)
data class MediaFileEntity(
    @PrimaryKey val id: String,
    val mediaItemId: String,
    val uri: String,
    val path: String?,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val isLocal: Boolean = true,
    val mimeType: String? = null,
)

fun MediaFileEntity.asExternalModel(): MediaFile = MediaFile(
    id = id,
    mediaItemId = mediaItemId,
    uri = uri,
    path = path,
    sizeBytes = sizeBytes,
    modifiedAt = modifiedAt,
    isLocal = isLocal,
    mimeType = mimeType,
)

fun MediaFile.asEntity(): MediaFileEntity = MediaFileEntity(
    id = id,
    mediaItemId = mediaItemId,
    uri = uri,
    path = path,
    sizeBytes = sizeBytes,
    modifiedAt = modifiedAt,
    isLocal = isLocal,
    mimeType = mimeType,
)
