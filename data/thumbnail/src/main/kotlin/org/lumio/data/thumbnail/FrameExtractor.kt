package org.lumio.data.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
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
    /**
     * Extracts a representative video frame at approximately 10% into the duration
     * to avoid opening black screens or title slates.
     */
    suspend fun extractFrame(uri: Uri, targetWidth: Int = 480, targetHeight: Int = 270): Bitmap? = withContext(ioDispatcher) {
        // 1. Try modern ContentResolver loadThumbnail for API 29+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            try {
                val bitmap = context.contentResolver.loadThumbnail(
                    uri,
                    android.util.Size(targetWidth, targetHeight),
                    null,
                )
                return@withContext bitmap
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
                if (bitmap != null) return@withContext bitmap
            }

            // Extract video frame at 10% duration
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = durationStr?.toLongOrNull() ?: 0L
            val targetTimeUs = if (durationMs > 10_000L) {
                (durationMs / 10) * 1000L // 10% into video
            } else {
                1_000_000L // 1 second
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    targetTimeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    targetWidth,
                    targetHeight,
                )
            } else {
                retriever.getFrameAtTime(targetTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Frame extraction failed for $uri: ${e.message}")
            null
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Ignored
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
}
