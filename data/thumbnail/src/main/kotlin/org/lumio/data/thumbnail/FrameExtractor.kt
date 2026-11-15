package org.lumio.data.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.lumio.core.common.PlaybackActivityGate
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FrameExtractor"

@Singleton
class FrameExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    // Every permit is a live hardware decoder plus a MediaMetadataRetriever session. Three at once
    // on a low-end phone saturates the codec service and steals CPU from the UI thread mid-scroll,
    // so scale with the core count and cap at two.
    private val extractionSemaphore = Semaphore(
        permits = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 2),
    )

    /**
     * Extracts a representative video frame at approximately 10% into the duration
     * to avoid opening black screens or title slates.
     *
     * Waiting for the decode slot and frame decoding are cooperatively cancellable,
     * so requests that scrolled away or during active video playback are dropped immediately.
     */
    suspend fun extractFrame(
        uri: Uri,
        // Grid cards top out around 320dp wide; extracting larger only burns decode time and heap.
        targetWidth: Int = 320,
        targetHeight: Int = 180,
        onFrameExtracted: suspend (Bitmap) -> Unit = {},
    ): Bitmap? = withContext(ioDispatcher) extraction@{
        val uriStr = uri.toString()
        if (uriStr.contains("/audio/") || (uri.scheme == "content" && uri.authority == "media" && uri.path?.contains("/audio/") == true)) {
            return@extraction null
        }
        if (PlaybackActivityGate.isVideoPlaybackActive) {
            LumioLog.d(TAG, "Frame extraction skipped: video playback is active for $uri")
            return@extraction null
        }
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
        } catch (_: Exception) {}
        extractionSemaphore.withPermit {
            if (PlaybackActivityGate.isVideoPlaybackActive) {
                LumioLog.d(TAG, "Frame extraction gated during lock acquisition: video playback is active for $uri")
                return@extraction null
            }
            val startTime = System.currentTimeMillis()
            LumioLog.d(TAG, "Frame extraction started for $uri (target: ${targetWidth}x$targetHeight)")
            val bitmap = decodeFrame(uri, targetWidth, targetHeight, startTime)
            if (bitmap != null) {
                try {
                    onFrameExtracted(bitmap)
                } catch (e: Exception) {
                    LumioLog.w(TAG, "Failed to persist extracted frame for $uri: ${e.message}")
                }
            }
            bitmap
        }
    }

    /** Blocking native decode. Callers must already hold [extractionSemaphore]. */
    private fun decodeFrame(uri: Uri, targetWidth: Int, targetHeight: Int, startTime: Long): Bitmap? {
        val uriStr = uri.toString()
        if (uriStr.contains("/audio/") || (uri.scheme == "content" && uri.authority == "media" && uri.path?.contains("/audio/") == true)) {
            return null
        }
        if (PlaybackActivityGate.isVideoPlaybackActive) {
            LumioLog.d(TAG, "Frame extraction aborted: video playback is active for $uri")
            return null
        }

        if (uri.scheme == "content") {
            // Only MediaProvider generates and caches video thumbnails. SAF URIs
            // (com.android.externalstorage.documents and third-party providers) never answer
            // loadThumbnail, so asking them costs a binder round trip per item that is always
            // a miss. Go straight to the retriever for those.
            val isMediaProvider = uri.authority == "media"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q && isMediaProvider) {
                try {
                    val bitmap = context.contentResolver.loadThumbnail(
                        uri,
                        android.util.Size(targetWidth, targetHeight),
                        null,
                    )
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "Frame extracted via ContentResolver in ${duration}ms for $uri")
                    return toRgb565(bitmap)
                } catch (_: Exception) {
                    // Fallback to retriever below
                }
            } else {
                val mediaStoreId = uri.lastPathSegment?.toLongOrNull()
                if (mediaStoreId != null) {
                    try {
                        @Suppress("DEPRECATION")
                        val bitmap = android.provider.MediaStore.Video.Thumbnails.getThumbnail(
                            context.contentResolver,
                            mediaStoreId,
                            android.provider.MediaStore.Video.Thumbnails.MINI_KIND,
                            null,
                        )
                        if (bitmap != null) {
                            val duration = System.currentTimeMillis() - startTime
                            LumioLog.d(TAG, "Frame extracted via MediaStore.Video.Thumbnails in ${duration}ms for $uri")
                            return toRgb565(bitmap)
                        }
                    } catch (_: Exception) {}
                }
            }
        } else if (uri.path != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val filePath = uri.path
            if (filePath != null) {
                try {
                    val projection = arrayOf(android.provider.MediaStore.Video.Media._ID)
                    val cursor = context.contentResolver.query(
                        android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        "${android.provider.MediaStore.Video.Media.DATA} = ?",
                        arrayOf(filePath),
                        null,
                    )
                    cursor?.use {
                        if (it.moveToFirst()) {
                            val id = it.getLong(0)
                            val resolvedContentUri = android.content.ContentUris.withAppendedId(
                                android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                                id,
                            )
                            val bitmap = context.contentResolver.loadThumbnail(
                                resolvedContentUri,
                                android.util.Size(targetWidth, targetHeight),
                                null,
                            )
                            val duration = System.currentTimeMillis() - startTime
                            LumioLog.d(TAG, "Frame resolved via MediaStore path query in ${duration}ms for $uri")
                            return toRgb565(bitmap)
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        if (PlaybackActivityGate.isVideoPlaybackActive) {
            LumioLog.d(TAG, "Frame extraction aborted before retriever setup: video playback is active for $uri")
            return null
        }

        val isVideoFile = isVideo(uri)
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file" || uri.scheme == null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }

            if (PlaybackActivityGate.isVideoPlaybackActive) {
                LumioLog.d(TAG, "Frame extraction aborted after setDataSource: video playback is active for $uri")
                return null
            }

            if (!isVideoFile) {
                // Check for embedded album art (Audio tracks, ID3 tags)
                val embeddedPicture = retriever.embeddedPicture
                if (embeddedPicture != null) {
                    val opts = android.graphics.BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    android.graphics.BitmapFactory.decodeByteArray(embeddedPicture, 0, embeddedPicture.size, opts)
                    val sampleSize = calculateInSampleSize(opts, targetWidth, targetHeight)
                    val decodeOpts = android.graphics.BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                    }
                    val bitmap = android.graphics.BitmapFactory.decodeByteArray(embeddedPicture, 0, embeddedPicture.size, decodeOpts)
                    if (bitmap != null) {
                        val duration = System.currentTimeMillis() - startTime
                        LumioLog.d(TAG, "Embedded artwork extracted in ${duration}ms for $uri")
                        return toRgb565(bitmap)
                    }
                }

                // Check for local folder cover sidecar art (cover.jpg, folder.jpg, albumart.png)
                val sidecarBitmap = findSidecarArtwork(uri, targetWidth, targetHeight)
                if (sidecarBitmap != null) {
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "Sidecar artwork extracted in ${duration}ms for $uri")
                    return toRgb565(sidecarBitmap)
                }

                // Check MediaStore album art URI if available
                val mediaStoreArt = findMediaStoreAlbumArt(uri, targetWidth, targetHeight)
                if (mediaStoreArt != null) {
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "MediaStore album art extracted in ${duration}ms for $uri")
                    return toRgb565(mediaStoreArt)
                }
            }

            if (PlaybackActivityGate.isVideoPlaybackActive) {
                LumioLog.d(TAG, "Frame extraction aborted before video frame decode: video playback is active for $uri")
                return null
            }

            // Extract video frame at 10% duration
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0L
            val targetTimeUs = if (durationMs > 10_000L) {
                (durationMs / 10) * 1000L // 10% into video
            } else {
                1_000_000L // 1 second
            }

            if (PlaybackActivityGate.isVideoPlaybackActive) {
                LumioLog.d(TAG, "Frame extraction aborted before getScaledFrameAtTime: video playback is active for $uri")
                return null
            }

            val frame = grabFrame(retriever, targetTimeUs, targetWidth, targetHeight)
            val duration = System.currentTimeMillis() - startTime
            LumioLog.d(TAG, "Video frame extracted via MediaMetadataRetriever in ${duration}ms for $uri (success=${frame != null})")
            toRgb565(scaleDown(frame, targetWidth, targetHeight))
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            LumioLog.w(TAG, "Frame extraction failed after ${duration}ms for $uri: ${e.message}")
            null
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Ignored
            }
        }
    }

    /**
     * Grabs a sync frame, preferring [MediaMetadataRetriever.getScaledFrameAtTime] (API 27+) because
     * it decodes straight to the target size. It is not available everywhere though — some OEM
     * codec implementations throw on short-GOP or non-square-sample clips — so fall back to a full
     * decode rather than failing the thumbnail entirely.
     */
    private fun grabFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap? {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            try {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    targetWidth,
                    targetHeight,
                )?.let { return it }
            } catch (_: RuntimeException) {
                // Known codec quirk; fall through to a regular frame decode.
            }
        }
        return retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    }

    /** Bilinear downscale for the plain [getFrameAtTime] fallback, which returns full-resolution frames. */
    private fun scaleDown(bitmap: Bitmap?, targetWidth: Int, targetHeight: Int): Bitmap? {
        val bmp = bitmap ?: return null
        if (bmp.width <= targetWidth && bmp.height <= targetHeight) return bmp
        val scale = minOf(
            targetWidth.toFloat() / bmp.width,
            targetHeight.toFloat() / bmp.height,
        )
        val width = (bmp.width * scale).toInt().coerceAtLeast(1)
        val height = (bmp.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bmp, width, height, true)
        if (scaled !== bmp) bmp.recycle()
        return scaled
    }

    /**
     * Thumbnails are only ever shown at small sizes, so re-encode extracted frames as RGB_565
     * (half the heap of ARGB_8888) before caching. Colour fidelity matters far less here than
     * keeping the grid's bitmap working set — and therefore GC pressure — small.
     */
    private fun toRgb565(bitmap: Bitmap?): Bitmap? {
        val bmp = bitmap ?: return null
        if (bmp.config == Bitmap.Config.RGB_565) return bmp
        return try {
            val converted = bmp.copy(Bitmap.Config.RGB_565, false)
            if (converted != null && converted !== bmp) {
                bmp.recycle()
                converted
            } else {
                bmp
            }
        } catch (_: Exception) {
            bmp
        }
    }

    private fun calculateInSampleSize(options: android.graphics.BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun findSidecarArtwork(uri: Uri, targetWidth: Int, targetHeight: Int): Bitmap? {
        val path = resolveFilePath(uri) ?: return null
        val file = java.io.File(path)
        val parent = file.parentFile ?: return null
        if (!parent.exists() || !parent.isDirectory) return null

        val candidateNames = arrayOf(
            "cover.jpg", "cover.png", "cover.jpeg", "cover.webp",
            "folder.jpg", "folder.png", "folder.jpeg", "folder.webp",
            "albumart.jpg", "albumart.png", "albumart.jpeg",
            "album.jpg", "album.png",
            "front.jpg", "front.png", "front.jpeg",
        )

        for (name in candidateNames) {
            val candidate = java.io.File(parent, name)
            if (candidate.exists() && candidate.isFile && candidate.length() > 512) {
                val decoded = decodeSampledBitmapFromFile(candidate.absolutePath, targetWidth, targetHeight)
                if (decoded != null) return decoded
            }
        }
        return null
    }

    private fun resolveFilePath(uri: Uri): String? {
        if (uri.scheme == "file" || uri.scheme == null) {
            return uri.path
        }
        if (uri.scheme == "content") {
            try {
                val projection = arrayOf(android.provider.MediaStore.MediaColumns.DATA)
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val colIdx = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA)
                        if (colIdx != -1) {
                            return cursor.getString(colIdx)
                        }
                    }
                }
            } catch (_: Throwable) {
                // Ignored
            }
        }
        return null
    }

    private fun findMediaStoreAlbumArt(uri: Uri, targetWidth: Int, targetHeight: Int): Bitmap? {
        if (uri.scheme != "content") return null
        return try {
            val projection = arrayOf(android.provider.MediaStore.Audio.Media.ALBUM_ID)
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val albumIdIdx = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.ALBUM_ID)
                    if (albumIdIdx != -1) {
                        val albumId = cursor.getLong(albumIdIdx)
                        if (albumId > 0) {
                            val albumArtUri = Uri.parse("content://media/external/audio/albumart/$albumId")
                            context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                                val opts = android.graphics.BitmapFactory.Options().apply {
                                    inJustDecodeBounds = true
                                }
                                val bytes = stream.readBytes()
                                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                                val sampleSize = calculateInSampleSize(opts, targetWidth, targetHeight)
                                val decodeOpts = android.graphics.BitmapFactory.Options().apply {
                                    inSampleSize = sampleSize
                                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                                }
                                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                            }
                        } else null
                    } else null
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun isVideo(uri: Uri): Boolean {
        val pathOrSegment = uri.lastPathSegment ?: uri.path.orEmpty()
        val ext = pathOrSegment.substringAfterLast('.', "").lowercase()
        if (ext in VIDEO_EXTENSIONS) return true
        if (uri.scheme == "content") {
            val uriStr = uri.toString()
            if (uriStr.contains("/video/") || uriStr.contains("video")) return true
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            if (mime?.startsWith("video/") == true) return true
        }
        return false
    }

    private fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val options = android.graphics.BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            android.graphics.BitmapFactory.decodeFile(path, options)
            val sampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            val decodeOptions = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
            }
            android.graphics.BitmapFactory.decodeFile(path, decodeOptions)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private val VIDEO_EXTENSIONS = setOf(
            "mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "flv", "m4v", "wmv",
        )
    }
}
