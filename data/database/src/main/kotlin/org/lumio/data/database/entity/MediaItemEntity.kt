package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.media.MediaItem

@Entity(
    tableName = "media_items",
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["addedAt"]),
        Index(value = ["lastPlayedAt"]),
    ],
)
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int?,
    val height: Int?,
    val container: String?,
    val videoCodec: String?,
    val audioCodec: String?,
    val hdrFormat: String?,
    val frameRate: Float?,
    val bitrate: Long?,
    val addedAt: Long,
    val modifiedAt: Long,
    val lastPlayedAt: Long?,
    val playCount: Int = 0,
    val folderId: String,
    val folderName: String = "",
)

fun MediaItemEntity.asExternalModel(): MediaItem = MediaItem(
    id = id,
    title = title,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    width = width,
    height = height,
    container = container,
    videoCodec = videoCodec,
    audioCodec = audioCodec,
    hdrFormat = hdrFormat,
    frameRate = frameRate,
    bitrate = bitrate,
    addedAt = addedAt,
    modifiedAt = modifiedAt,
    lastPlayedAt = lastPlayedAt,
    playCount = playCount,
    folderId = folderId,
    folderName = folderName,
)

fun MediaItem.asEntity(): MediaItemEntity = MediaItemEntity(
    id = id,
    title = title,
    durationMs = durationMs,
    sizeBytes = sizeBytes,
    width = width,
    height = height,
    container = container,
    videoCodec = videoCodec,
    audioCodec = audioCodec,
    hdrFormat = hdrFormat,
    frameRate = frameRate,
    bitrate = bitrate,
    addedAt = addedAt,
    modifiedAt = modifiedAt,
    lastPlayedAt = lastPlayedAt,
    playCount = playCount,
    folderId = folderId,
    folderName = folderName,
)
