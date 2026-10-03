package org.lumio.core.platform.util

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.media.hasAudioExtension
import org.lumio.core.model.media.hasVideoExtension
import java.io.File

data class ResolvedExternalMedia(
    val mediaItem: MediaItem,
    val siblingQueue: List<MediaItem> = emptyList(),
    val potentialSubtitlePaths: List<String> = emptyList(),
)

object UriMetadataResolver {

    private val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "webm", "avi", "3gp", "ts", "flv", "mov", "m4v", "wmv", "vob", "ogv",
    )

    private val AUDIO_EXTENSIONS = setOf(
        "mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "alac", "wma", "aiff", "dts",
    )

    private val SUBTITLE_EXTENSIONS = setOf("srt", "ass", "ssa", "vtt", "sub")

    fun resolve(
        context: Context,
        rawUriString: String,
        callerMimeType: String? = null,
    ): ResolvedExternalMedia {
        val isDirectPath = rawUriString.startsWith("/")
        val effectiveUriString = if (isDirectPath) "file://$rawUriString" else rawUriString
        val parsedUri = try {
            Uri.parse(effectiveUriString)
        } catch (_: Exception) {
            null
        }

        val scheme = parsedUri?.scheme?.lowercase() ?: if (isDirectPath) "file" else ""

        return when (scheme) {
            "content" -> resolveContentUri(context, parsedUri!!, rawUriString, callerMimeType)
            "file" -> resolveFileUri(context, parsedUri!!, rawUriString, isDirectPath, callerMimeType)
            "http", "https", "rtsp" -> resolveNetworkUri(rawUriString, parsedUri!!)
            else -> resolveFallback(rawUriString)
        }
    }

    private fun resolveContentUri(
        context: Context,
        uri: Uri,
        originalId: String,
        callerMimeType: String? = null,
    ): ResolvedExternalMedia {
        var displayName: String? = null
        var sizeBytes: Long = 0L
        var localPath: String? = null
        var bucketId: String? = null
        var bucketName: String? = null
        var durationMs: Long = 0L
        var width: Int? = null
        var height: Int? = null
        var artist: String? = null
        var album: String? = null
        var detectedMime = context.contentResolver.getType(uri).orEmpty()
        if (detectedMime.isBlank() && !callerMimeType.isNullOrBlank()) {
            detectedMime = callerMimeType
        }

        // 1. Try querying OpenableColumns & MediaColumns
        try {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.BUCKET_ID,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.DURATION,
                MediaStore.MediaColumns.WIDTH,
                MediaStore.MediaColumns.HEIGHT,
                MediaStore.MediaColumns.MIME_TYPE,
                MediaStore.MediaColumns.ARTIST,
                MediaStore.MediaColumns.ALBUM,
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx)

                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)

                    val dataIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (dataIdx >= 0) localPath = cursor.getString(dataIdx)

                    val bucketIdIdx = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
                    if (bucketIdIdx >= 0) bucketId = cursor.getString(bucketIdIdx)

                    val bucketNameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    if (bucketNameIdx >= 0) bucketName = cursor.getString(bucketNameIdx)

                    val durIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
                    if (durIdx >= 0) durationMs = cursor.getLong(durIdx)

                    val wIdx = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                    if (wIdx >= 0) width = cursor.getInt(wIdx).takeIf { it > 0 }

                    val hIdx = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                    if (hIdx >= 0) height = cursor.getInt(hIdx).takeIf { it > 0 }

                    val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                    if (mimeIdx >= 0) {
                        val m = cursor.getString(mimeIdx)
                        if (!m.isNullOrBlank() && detectedMime.isBlank()) detectedMime = m
                    }

                    val artistIdx = cursor.getColumnIndex(MediaStore.MediaColumns.ARTIST)
                    if (artistIdx >= 0) artist = cursor.getString(artistIdx)

                    val albumIdx = cursor.getColumnIndex(MediaStore.MediaColumns.ALBUM)
                    if (albumIdx >= 0) album = cursor.getString(albumIdx)
                }
            }
        } catch (_: Exception) {
            // Fall back to OpenableColumns only if MediaColumns fail (e.g., custom file provider)
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx)

                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. If MIME type or video presence is still ambiguous, use MediaMetadataRetriever
        if (detectedMime.isBlank() || detectedMime == "application/octet-stream" || detectedMime == "*/*") {
            try {
                val mmr = android.media.MediaMetadataRetriever()
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    mmr.setDataSource(pfd.fileDescriptor)
                    val hasVideo = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                    val w = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                    val h = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                    val dur = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    val extractedMime = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_MIMETYPE)

                    if (width == null && w != null && w > 0) width = w
                    if (height == null && h != null && h > 0) height = h
                    if (durationMs <= 0L && dur != null && dur > 0L) durationMs = dur
                    if (!extractedMime.isNullOrBlank()) {
                        detectedMime = extractedMime
                    } else if (hasVideo == "yes" || (w != null && w > 0)) {
                        detectedMime = "video/*"
                    }
                }
                mmr.release()
            } catch (_: Throwable) {}
        }

        // If localPath is valid and exists on disk, check for subtitles
        val potentialSubs = mutableListOf<String>()
        if (!localPath.isNullOrBlank()) {
            try {
                val f = File(localPath)
                if (f.exists()) {
                    val base = f.nameWithoutExtension.lowercase()
                    f.parentFile?.listFiles { sibling ->
                        sibling.isFile && SUBTITLE_EXTENSIONS.contains(sibling.extension.lowercase()) &&
                            sibling.nameWithoutExtension.lowercase().startsWith(base)
                    }?.forEach { potentialSubs.add(it.absolutePath) }
                }
            } catch (_: Exception) {}
        }

        val effectiveName = displayName?.ifBlank { null }
            ?: (localPath?.substringAfterLast('/')?.ifBlank { null })
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: "Media"

        val title = if (effectiveName.contains('.')) effectiveName.substringBeforeLast('.') else effectiveName

        val isAudio = when {
            callerMimeType?.startsWith("video/") == true -> false
            callerMimeType?.startsWith("audio/") == true -> true
            detectedMime.startsWith("video/") -> false
            detectedMime.startsWith("audio/") -> true
            (width != null && width > 0) || (height != null && height > 0) -> false
            effectiveName.hasVideoExtension -> false
            effectiveName.hasAudioExtension -> true
            AUDIO_EXTENSIONS.contains(effectiveName.substringAfterLast('.', "").lowercase()) -> true
            VIDEO_EXTENSIONS.contains(effectiveName.substringAfterLast('.', "").lowercase()) -> false
            else -> false
        }

        val finalMime = if (detectedMime.isNotBlank()) {
            detectedMime
        } else if (isAudio) {
            "audio/*"
        } else {
            "video/*"
        }

        val primaryItem = MediaItem(
            id = originalId,
            title = if (title.isNotBlank()) title else effectiveName,
            uri = uri.toString(),
            path = localPath ?: "",
            mimeType = finalMime,
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            width = width,
            height = height,
            folderName = bucketName ?: (localPath?.let { File(it).parentFile?.name } ?: ""),
            artist = artist,
            album = album,
        )

        // External intent playback acts as a standalone player: isolate queue strictly to this item
        return ResolvedExternalMedia(
            mediaItem = primaryItem,
            siblingQueue = listOf(primaryItem),
            potentialSubtitlePaths = potentialSubs,
        )
    }

    private fun resolveFileUri(
        context: Context,
        uri: Uri,
        originalId: String,
        isDirectPath: Boolean,
        callerMimeType: String? = null,
    ): ResolvedExternalMedia {
        val path = if (isDirectPath) originalId else uri.path ?: originalId.removePrefix("file://")
        val file = File(path)
        val fileName = file.name
        val title = file.nameWithoutExtension.ifBlank { fileName }
        val ext = file.extension.lowercase()
        val isAudio = when {
            callerMimeType?.startsWith("video/") == true -> false
            callerMimeType?.startsWith("audio/") == true -> true
            AUDIO_EXTENSIONS.contains(ext) || originalId.hasAudioExtension -> true
            VIDEO_EXTENSIONS.contains(ext) || originalId.hasVideoExtension -> false
            else -> false
        }
        val mimeType = if (!callerMimeType.isNullOrBlank()) {
            callerMimeType
        } else if (isAudio) {
            "audio/*"
        } else {
            "video/*"
        }

        val potentialSubs = mutableListOf<String>()
        if (file.exists() && file.parentFile != null) {
            val parent = file.parentFile
            try {
                parent?.listFiles()?.forEach { sibling ->
                    if (sibling.isFile && !sibling.name.startsWith(".")) {
                        val sibExt = sibling.extension.lowercase()
                        if (SUBTITLE_EXTENSIONS.contains(sibExt) &&
                            sibling.nameWithoutExtension.lowercase().startsWith(title.lowercase())
                        ) {
                            potentialSubs.add(sibling.absolutePath)
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        val primaryItem = MediaItem(
            id = originalId,
            title = title,
            uri = if (originalId.startsWith("file://")) originalId else "file://${file.absolutePath}",
            path = file.absolutePath,
            mimeType = mimeType,
            sizeBytes = if (file.exists()) file.length() else 0L,
            folderName = file.parentFile?.name ?: "",
        )

        return ResolvedExternalMedia(
            mediaItem = primaryItem,
            siblingQueue = listOf(primaryItem),
            potentialSubtitlePaths = potentialSubs,
        )
    }

    private fun resolveNetworkUri(rawUriString: String, uri: Uri): ResolvedExternalMedia {
        val cleanUri = rawUriString.substringBefore('?')
        val lastSegment = uri.lastPathSegment?.substringBefore('?') ?: "Network Stream"
        val displayName = if (lastSegment.contains('.')) lastSegment.substringBeforeLast('.') else lastSegment

        val detectedMime = when {
            cleanUri.endsWith(".m3u8", ignoreCase = true) || rawUriString.contains(".m3u8") -> "application/x-mpegURL"
            cleanUri.endsWith(".mpd", ignoreCase = true) || rawUriString.contains(".mpd") -> "application/dash+xml"
            cleanUri.startsWith("rtsp://", ignoreCase = true) -> "application/x-rtsp"
            cleanUri.hasAudioExtension -> "audio/*"
            else -> "video/*"
        }

        val item = MediaItem(
            id = rawUriString,
            title = if (displayName.isNotBlank()) displayName else "Stream",
            uri = rawUriString,
            mimeType = detectedMime,
        )

        return ResolvedExternalMedia(
            mediaItem = item,
            siblingQueue = listOf(item),
        )
    }

    private fun resolveFallback(rawUriString: String): ResolvedExternalMedia {
        val item = MediaItem(
            id = rawUriString,
            title = rawUriString.substringAfterLast('/').substringBeforeLast('.').ifBlank { "Media" },
            uri = rawUriString,
        )
        return ResolvedExternalMedia(
            mediaItem = item,
            siblingQueue = listOf(item),
        )
    }
}
