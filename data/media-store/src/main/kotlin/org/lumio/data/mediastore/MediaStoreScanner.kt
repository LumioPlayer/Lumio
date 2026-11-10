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
import org.lumio.media.metadata.ExtractedMetadata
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
    private val failedMetadataUris = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun scanMedia(): Flow<ScanProgress> = flow {
        val rawVideos = queryMediaStoreVideos()
        val rawAudios = queryMediaStoreAudio()
        val total = rawVideos.size + rawAudios.size
        emit(ScanProgress(0, total, "Indexing media store..."))

        var count = 0
        rawVideos.forEach { raw ->
            count++
            emit(ScanProgress(count, total, raw.title))
        }
        rawAudios.forEach { raw ->
            count++
            emit(ScanProgress(count, total, raw.title))
        }
    }.flowOn(ioDispatcher)

    suspend fun performFullScan(existingIdLookup: Map<String, String> = emptyMap()): ScanResult = withContext(ioDispatcher) {
        val rawVideos = queryMediaStoreVideos()
        val rawAudios = queryMediaStoreAudio()
        val items = mutableListOf<MediaItemEntity>()
        val files = mutableListOf<MediaFileEntity>()
        val folderMap = mutableMapOf<String, FolderEntity>()

        for (raw in rawVideos) {
            try {
                val contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, raw.mediaStoreId)
                val uriStr = contentUri.toString()
                val pathStr = raw.path ?: ""
                val isExisting = uriStr in existingIdLookup || (pathStr.isNotBlank() && pathStr in existingIdLookup)
                val metadata = if (!isExisting && uriStr !in failedMetadataUris && (raw.durationMs <= 0 || raw.width == null)) {
                    try {
                        val extracted = metadataExtractor.extract(contentUri)
                        if (extracted.durationMs <= 0L) {
                            failedMetadataUris.add(uriStr)
                        }
                        extracted
                    } catch (e: Exception) {
                        failedMetadataUris.add(uriStr)
                        ExtractedMetadata()
                    }
                } else {
                    ExtractedMetadata()
                }

                val itemId = existingIdLookup[uriStr]
                    ?: (if (pathStr.isNotBlank()) existingIdLookup[pathStr] else null)
                    ?: generateStableId(uriStr, raw.sizeBytes, 0L)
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
                    uri = contentUri.toString(),
                    path = raw.path ?: "",
                    mimeType = raw.mimeType ?: "video/*",
                    artist = null,
                    album = null,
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
                    val folderUri = if (raw.folderPath.startsWith("/")) {
                        Uri.fromFile(File(raw.folderPath)).toString()
                    } else {
                        raw.folderPath
                    }
                    folderMap[folderId] = FolderEntity(
                        id = folderId,
                        name = raw.folderName,
                        path = raw.folderPath,
                        uri = folderUri,
                        parentId = null,
                        itemCount = 1,
                        totalSizeBytes = raw.sizeBytes,
                    )
                }
            } catch (e: Exception) {
                LumioLog.w(TAG, "Skipping unreadable video item: ${e.message}")
            }
        }

        for (raw in rawAudios) {
            try {
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, raw.mediaStoreId)
                val uriStr = contentUri.toString()
                val pathStr = raw.path ?: ""
                val itemId = existingIdLookup[uriStr]
                    ?: (if (pathStr.isNotBlank()) existingIdLookup[pathStr] else null)
                    ?: generateStableId(uriStr, raw.sizeBytes, 0L)
                val folderId = generateStableId(raw.folderPath, 0L, 0L)

                val item = MediaItemEntity(
                    id = itemId,
                    title = raw.title,
                    durationMs = raw.durationMs,
                    sizeBytes = raw.sizeBytes,
                    width = null,
                    height = null,
                    container = raw.mimeType,
                    videoCodec = null,
                    audioCodec = raw.mimeType?.substringAfter('/') ?: "audio",
                    hdrFormat = null,
                    frameRate = null,
                    bitrate = null,
                    addedAt = raw.addedAt,
                    modifiedAt = raw.modifiedAt,
                    lastPlayedAt = null,
                    folderId = folderId,
                    folderName = raw.folderName,
                    uri = contentUri.toString(),
                    path = raw.path ?: "",
                    mimeType = raw.mimeType ?: "audio/*",
                    artist = raw.artist,
                    album = raw.album,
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
                    val folderUri = if (raw.folderPath.startsWith("/")) {
                        Uri.fromFile(File(raw.folderPath)).toString()
                    } else {
                        raw.folderPath
                    }
                    folderMap[folderId] = FolderEntity(
                        id = folderId,
                        name = raw.folderName,
                        path = raw.folderPath,
                        uri = folderUri,
                        parentId = null,
                        itemCount = 1,
                        totalSizeBytes = raw.sizeBytes,
                    )
                }
            } catch (e: Exception) {
                LumioLog.w(TAG, "Skipping unreadable audio item: ${e.message}")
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
        val projection = mutableListOf(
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
            @Suppress("DEPRECATION")
            MediaStore.Video.Media.DATA,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val videos = mutableListOf<RawVideoEntry>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Video.Media._ID)
                val nameColumn = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val titleColumn = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val sizeColumn = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val durationColumn = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val widthColumn = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightColumn = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
                val addedColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val modifiedColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                @Suppress("DEPRECATION")
                val dataColumn = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    if (idColumn == -1) continue
                    val id = cursor.getLong(idColumn)
                    val displayName = if (nameColumn != -1) cursor.getString(nameColumn) else null
                    val titleStr = if (titleColumn != -1) cursor.getString(titleColumn) else null
                    val rawTitle = titleStr?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "Video $id"

                    val size = if (sizeColumn != -1 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else 0L
                    val duration = if (durationColumn != -1 && !cursor.isNull(durationColumn)) cursor.getLong(durationColumn) else 0L
                    val width = if (widthColumn != -1 && !cursor.isNull(widthColumn)) cursor.getInt(widthColumn) else null
                    val height = if (heightColumn != -1 && !cursor.isNull(heightColumn)) cursor.getInt(heightColumn) else null
                    val mime = if (mimeColumn != -1) cursor.getString(mimeColumn) else "video/*"
                    val added = if (addedColumn != -1 && !cursor.isNull(addedColumn)) cursor.getLong(addedColumn) * 1000L else System.currentTimeMillis()
                    val modified = if (modifiedColumn != -1 && !cursor.isNull(modifiedColumn)) cursor.getLong(modifiedColumn) * 1000L else added

                    val rawData = if (dataColumn != -1 && !cursor.isNull(dataColumn)) cursor.getString(dataColumn) else null
                    val rawRel = if (relativePathColumn != -1 && !cursor.isNull(relativePathColumn)) cursor.getString(relativePathColumn) else null

                    val filePath = rawData ?: rawRel ?: ""
                    val folderPath = when {
                        !rawData.isNullOrBlank() -> File(rawData).parent ?: "Internal Storage"
                        !rawRel.isNullOrBlank() -> rawRel.trim('/')
                        else -> "Internal Storage"
                    }
                    val folderName = when {
                        !rawData.isNullOrBlank() -> File(folderPath).name.ifBlank { "Videos" }
                        !rawRel.isNullOrBlank() -> folderPath.substringAfterLast('/').ifBlank { "Videos" }
                        else -> "Videos"
                    }

                    videos.add(
                        RawVideoEntry(
                            mediaStoreId = id,
                            title = rawTitle,
                            path = filePath,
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
        } catch (e: Exception) {
            LumioLog.e(TAG, "Failed to query MediaStore: ${e.message}", e)
        }
        return videos
    }

    private data class RawAudioEntry(
        val mediaStoreId: Long,
        val title: String,
        val artist: String?,
        val album: String?,
        val path: String?,
        val sizeBytes: Long,
        val durationMs: Long,
        val mimeType: String?,
        val addedAt: Long,
        val modifiedAt: Long,
        val folderPath: String,
        val folderName: String,
        val albumId: Long?,
    )

    private fun queryMediaStoreAudio(): List<RawAudioEntry> {
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.ALBUM_ID,
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val audios = mutableListOf<RawAudioEntry>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        try {
            // Filter out system tones/notifications, require music or non-zero duration
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 5000"
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val nameColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleColumn = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val sizeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val durationColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val mimeColumn = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val addedColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val modifiedColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val albumIdColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                @Suppress("DEPRECATION")
                val dataColumn = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    if (idColumn == -1) continue
                    val id = cursor.getLong(idColumn)
                    val displayName = if (nameColumn != -1) cursor.getString(nameColumn) else null
                    val titleStr = if (titleColumn != -1) cursor.getString(titleColumn) else null
                    val rawTitle = titleStr?.takeIf { it.isNotBlank() }
                        ?: displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                        ?: "Audio $id"

                    val artist = if (artistColumn != -1) cursor.getString(artistColumn)?.takeIf { it != "<unknown>" } else null
                    val album = if (albumColumn != -1) cursor.getString(albumColumn)?.takeIf { it != "<unknown>" } else null
                    val size = if (sizeColumn != -1 && !cursor.isNull(sizeColumn)) cursor.getLong(sizeColumn) else 0L
                    val duration = if (durationColumn != -1 && !cursor.isNull(durationColumn)) cursor.getLong(durationColumn) else 0L
                    val mime = if (mimeColumn != -1) cursor.getString(mimeColumn) else "audio/*"
                    val added = if (addedColumn != -1 && !cursor.isNull(addedColumn)) cursor.getLong(addedColumn) * 1000L else System.currentTimeMillis()
                    val modified = if (modifiedColumn != -1 && !cursor.isNull(modifiedColumn)) cursor.getLong(modifiedColumn) * 1000L else added
                    val albumId = if (albumIdColumn != -1 && !cursor.isNull(albumIdColumn)) cursor.getLong(albumIdColumn) else null

                    val rawData = if (dataColumn != -1 && !cursor.isNull(dataColumn)) cursor.getString(dataColumn) else null
                    val rawRel = if (relativePathColumn != -1 && !cursor.isNull(relativePathColumn)) cursor.getString(relativePathColumn) else null

                    val filePath = rawData ?: rawRel ?: ""
                    val folderPath = when {
                        !rawData.isNullOrBlank() -> File(rawData).parent ?: "Music"
                        !rawRel.isNullOrBlank() -> rawRel.trim('/')
                        else -> "Music"
                    }
                    val folderName = when {
                        !rawData.isNullOrBlank() -> File(folderPath).name.ifBlank { "Music" }
                        !rawRel.isNullOrBlank() -> folderPath.substringAfterLast('/').ifBlank { "Music" }
                        else -> "Music"
                    }

                    audios.add(
                        RawAudioEntry(
                            mediaStoreId = id,
                            title = rawTitle,
                            artist = artist,
                            album = album,
                            path = filePath,
                            sizeBytes = size,
                            durationMs = duration,
                            mimeType = mime,
                            addedAt = added,
                            modifiedAt = modified,
                            folderPath = folderPath,
                            folderName = if (folderName.isBlank()) "Music" else folderName,
                            albumId = albumId,
                        ),
                    )
                }
            }
        } catch (e: Exception) {
            LumioLog.e(TAG, "Failed to query MediaStore Audio: ${e.message}", e)
        }
        return audios
    }

    private fun generateStableId(uri: String, sizeBytes: Long, modifiedAt: Long): String {
        val input = if (modifiedAt > 0L) "$uri:$sizeBytes:$modifiedAt" else "$uri:$sizeBytes"
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
