package org.lumio.data.mediastore

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import org.lumio.data.database.entity.FolderEntity
import org.lumio.data.database.entity.MediaFileEntity
import org.lumio.data.database.entity.MediaItemEntity
import org.lumio.media.metadata.MetadataExtractor
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MediaStoreScanner"

data class ScanResult(
    val items: List<MediaItemEntity>,
    val files: List<MediaFileEntity>,
    val folders: List<FolderEntity>,
)

data class ScanProgress(
    val scanned: Int,
    val total: Int,
    val currentTitle: String,
)

@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val metadataExtractor: MetadataExtractor,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    fun scanMedia(): Flow<ScanProgress> = flow {
        val rawVideos = queryMediaStoreVideos()
        val total = rawVideos.size
        emit(ScanProgress(0, total, "Indexing media store..."))

        rawVideos.forEachIndexed { index, raw ->
            emit(ScanProgress(index + 1, total, raw.title))
        }
    }.flowOn(ioDispatcher)

    suspend fun performFullScan(): ScanResult = withContext(ioDispatcher) {
        val rawVideos = queryMediaStoreVideos()
        val items = mutableListOf<MediaItemEntity>()
        val files = mutableListOf<MediaFileEntity>()
        val folderMap = mutableMapOf<String, FolderEntity>()

        for (raw in rawVideos) {
            val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, raw.mediaStoreId)
            val metadata = metadataExtractor.extract(contentUri)

            val itemId = generateStableId(contentUri.toString(), raw.sizeBytes, raw.modifiedAt)
            val folderId = generateStableId(raw.folderPath, 0L, 0L)

            val item = MediaItemEntity(
                id = itemId,
                title = raw.title,
                durationMs = if (metadata.durationMs > 0) metadata.durationMs else raw.durationMs,
                sizeBytes = raw.sizeBytes,
                width = metadata.width ?: raw.width,
                height = metadata.height ?: raw.height,
                container = metadata.container ?: raw.mimeType,
                videoCodec = metadata.videoCodec,
                audioCodec = metadata.audioCodec,
                hdrFormat = metadata.hdrFormat,
                frameRate = metadata.frameRate,
                bitrate = metadata.bitrate ?: raw.bitrate,
                addedAt = raw.addedAt,
                modifiedAt = raw.modifiedAt,
                lastPlayedAt = null,
                folderId = folderId,
                folderName = raw.folderName,
            )
            items.add(item)

            val file = MediaFileEntity(
                id = "file_$itemId",
                mediaItemId = itemId,
                uri = contentUri.toString(),
                path = raw.path,
                sizeBytes = raw.sizeBytes,
                modifiedAt = raw.modifiedAt,
                isLocal = true,
                mimeType = raw.mimeType,
            )
            files.add(file)

            val existingFolder = folderMap[folderId]
            if (existingFolder != null) {
                folderMap[folderId] = existingFolder.copy(
                    itemCount = existingFolder.itemCount + 1,
                    totalSizeBytes = existingFolder.totalSizeBytes + raw.sizeBytes,
                )
            } else {
                folderMap[folderId] = FolderEntity(
                    id = folderId,
                    name = raw.folderName,
                    path = raw.folderPath,
                    uri = Uri.fromFile(File(raw.folderPath)).toString(),
                    parentId = null,
                    itemCount = 1,
                    totalSizeBytes = raw.sizeBytes,
                )
            }
        }

        ScanResult(
            items = items,
            files = files,
            folders = folderMap.values.toList(),
        )
    }

    private data class RawVideoEntry(
        val mediaStoreId: Long,
        val title: String,
        val path: String?,
        val sizeBytes: Long,
        val durationMs: Long,
        val width: Int?,
        val height: Int?,
        val bitrate: Long?,
        val mimeType: String?,
        val addedAt: Long,
        val modifiedAt: Long,
        val folderPath: String,
        val folderName: String,
    )

    private fun queryMediaStoreVideos(): List<RawVideoEntry> {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.RELATIVE_PATH else MediaStore.Video.Media.DATA,
        )

        val videos = mutableListOf<RawVideoEntry>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_MODIFIED} DESC",
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            val titleColumn = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val durationColumn = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val widthColumn = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightColumn = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val mimeColumn = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
            val addedColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
            val modifiedColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
            val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
                cursor.getColumnIndex(MediaStore.Video.Media.DATA)
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val displayName = if (nameColumn != -1) cursor.getString(nameColumn) else null
                val title = if (titleColumn != -1) cursor.getString(titleColumn) else displayName ?: "Video $id"
                val size = cursor.getLong(sizeColumn)
                val duration = if (durationColumn != -1) cursor.getLong(durationColumn) else 0L
                val width = if (widthColumn != -1) cursor.getInt(widthColumn) else null
                val height = if (heightColumn != -1) cursor.getInt(heightColumn) else null
                val mime = if (mimeColumn != -1) cursor.getString(mimeColumn) else null
                val added = if (addedColumn != -1) cursor.getLong(addedColumn) * 1000L else System.currentTimeMillis()
                val modified = cursor.getLong(modifiedColumn) * 1000L
                val rawPath = if (pathColumn != -1) cursor.getString(pathColumn) else ""

                val folderPath = rawPath ?: "Internal Storage"
                val folderName = folderPath.trimEnd('/').substringAfterLast('/', folderPath)

                videos.add(
                    RawVideoEntry(
                        mediaStoreId = id,
                        title = title.substringBeforeLast('.'),
                        path = rawPath,
                        sizeBytes = size,
                        durationMs = duration,
                        width = width,
                        height = height,
                        bitrate = null,
                        mimeType = mime,
                        addedAt = added,
                        modifiedAt = modified,
                        folderPath = folderPath,
                        folderName = if (folderName.isBlank()) "Root" else folderName,
                    ),
                )
            }
        }
        return videos
    }

    private fun generateStableId(uri: String, sizeBytes: Long, modifiedAt: Long): String {
        val input = "$uri:$sizeBytes:$modifiedAt"
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
