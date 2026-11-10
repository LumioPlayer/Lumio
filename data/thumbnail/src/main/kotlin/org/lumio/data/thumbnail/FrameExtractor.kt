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
    private val extractionSemaphore = Semaphore(permits = 1)

    /**
     * Extracts a representative video frame at approximately 10% into the duration
     * to avoid opening black screens or title slates.
     */
    suspend fun extractFrame(uri: Uri, targetWidth: Int = 480, targetHeight: Int = 270): Bitmap? = withContext(ioDispatcher) {
        if (org.lumio.core.common.PlaybackActivityGate.isPlaybackActive) {
            LumioLog.d(TAG, "Frame extraction skipped: PlaybackActivityGate.isPlaybackActive is true for $uri")
            return@withContext null
        }
        val startTime = System.currentTimeMillis()
        LumioLog.d(TAG, "Frame extraction started for $uri (target: ${targetWidth}x$targetHeight)")
        extractionSemaphore.withPermit {
            if (org.lumio.core.common.PlaybackActivityGate.isPlaybackActive) {
                LumioLog.d(TAG, "Frame extraction gated during lock acquisition: playback is active for $uri")
                return@withPermit null
            }
            // 1. Try modern ContentResolver loadThumbnail for API 29+
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                try {
                    val bitmap = context.contentResolver.loadThumbnail(
                        uri,
                        android.util.Size(targetWidth, targetHeight),
                        null,
                    )
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "Frame extracted via ContentResolver in ${duration}ms for $uri")
                    return@withPermit bitmap
                } catch (e: Exception) {
                    // Fallback to retriever below
                }
            }

            // 2. MediaMetadataRetriever fallback for older OS, raw files, or audio embedded artwork
            val retriever = MediaMetadataRetriever()
            try {
                if (uri.scheme == "file" || uri.scheme == null) {
                    retriever.setDataSource(uri.path)
                } else {
                    retriever.setDataSource(context, uri)
                }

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
                        return@withPermit bitmap
                    }
                }

                // 3. Check for local folder cover sidecar art (cover.jpg, folder.jpg, albumart.png)
                val sidecarBitmap = findSidecarArtwork(uri, targetWidth, targetHeight)
                if (sidecarBitmap != null) {
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "Sidecar artwork extracted in ${duration}ms for $uri")
                    return@withPermit sidecarBitmap
                }

                // 4. Check MediaStore album art URI if available
                val mediaStoreArt = findMediaStoreAlbumArt(uri, targetWidth, targetHeight)
                if (mediaStoreArt != null) {
                    val duration = System.currentTimeMillis() - startTime
                    LumioLog.d(TAG, "MediaStore album art extracted in ${duration}ms for $uri")
                    return@withPermit mediaStoreArt
                }

                // Extract video frame at 10% duration
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val durationMs = durationStr?.toLongOrNull() ?: 0L
                val targetTimeUs = if (durationMs > 10_000L) {
                    (durationMs / 10) * 1000L // 10% into video
                } else {
                    1_000_000L // 1 second
                }

                val frame = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        targetTimeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        targetWidth,
                        targetHeight,
                    )
                } else {
                    retriever.getFrameAtTime(targetTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                val duration = System.currentTimeMillis() - startTime
                LumioLog.d(TAG, "Video frame extracted via MediaMetadataRetriever in ${duration}ms for $uri (success=${frame != null})")
                frame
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
}
