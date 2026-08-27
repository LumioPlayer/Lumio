package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.lumio.core.model.media.Folder

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val path: String,
    val uri: String,
    val parentId: String?,
    val itemCount: Int,
    val totalSizeBytes: Long,
)

fun FolderEntity.asExternalModel(): Folder = Folder(
    id = id,
    name = name,
    path = path,
    uri = uri,
    parentId = parentId,
    itemCount = itemCount,
    totalSizeBytes = totalSizeBytes,
)

fun Folder.asEntity(): FolderEntity = FolderEntity(
    id = id,
    name = name,
    path = path,
    uri = uri,
    parentId = parentId,
    itemCount = itemCount,
    totalSizeBytes = totalSizeBytes,
)
