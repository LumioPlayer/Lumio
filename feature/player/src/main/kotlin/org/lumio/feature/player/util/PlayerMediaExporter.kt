package org.lumio.feature.player.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.lumio.core.model.media.MediaItem
import java.io.File
import java.io.FileOutputStream

object PlayerMediaExporter {
    private const val TAG = "PlayerMediaExporter"

    suspend fun captureScreenshot(
        context: Context,
        mediaItem: MediaItem?,
        currentPositionMs: Long,
        onFeedback: (String?) -> Unit,
    ) = withContext(Dispatchers.IO) {
        if (mediaItem == null) {
            onFeedback("No active media")
            return@withContext
        }
        if (mediaItem.isAudio) {
            onFeedback("Screenshot is only available for video")
            delay(2500L)
            onFeedback(null)
            return@withContext
        }

        val appContext = context.applicationContext
        val currentPosUs = currentPositionMs * 1000L
        val retriever = MediaMetadataRetriever()
        var pfd: ParcelFileDescriptor? = null

        try {
            val uriString = mediaItem.uri.ifBlank { mediaItem.path }
            if (uriString.isBlank()) {
                onFeedback("Invalid media path")
                return@withContext
            }

            pfd = setDataSource(retriever, appContext, uriString)

            var bitmap: Bitmap? = try {
                retriever.getFrameAtTime(currentPosUs, MediaMetadataRetriever.OPTION_CLOSEST)
            } catch (_: Throwable) { null }

            if (bitmap == null) {
                bitmap = try {
                    retriever.getFrameAtTime(currentPosUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Throwable) { null }
            }

            if (bitmap == null) {
                bitmap = try {
                    retriever.frameAtTime
                } catch (_: Throwable) { null }
            }

            if (bitmap != null) {
                val filename = "Lumio_${System.currentTimeMillis()}.jpg"
                var saved = false

                // Strategy 1: Modern MediaStore
                try {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Lumio")
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                    }
                    val resolver = appContext.contentResolver
                    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    if (imageUri != null) {
                        resolver.openOutputStream(imageUri)?.use { outStream ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outStream)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            contentValues.clear()
                            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                            resolver.update(imageUri, contentValues, null, null)
                        }
                        saved = true
                        onFeedback("Screenshot saved to Pictures/Lumio")
                    }
                } catch (secEx: Throwable) {
                    Log.w(TAG, "MediaStore insert failed: ${secEx.message}")
                }

                // Strategy 2: Fallback to app external files dir
                if (!saved) {
                    try {
                        val picturesDir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Lumio").apply {
                            if (!exists()) mkdirs()
                        }
                        val destFile = File(picturesDir, filename)
                        FileOutputStream(destFile).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                        }
                        saved = true
                        onFeedback("Screenshot saved to Pictures/Lumio")
                    } catch (ioEx: Throwable) {
                        Log.e(TAG, "Fallback file save failed", ioEx)
                    }
                }

                try { bitmap.recycle() } catch (_: Throwable) {}

                if (!saved) {
                    onFeedback("Failed to save screenshot")
                }
            } else {
                onFeedback("Unable to extract video frame")
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Error capturing screenshot", t)
            onFeedback("Screenshot error: ${t.localizedMessage ?: "extraction failed"}")
        } finally {
            try { pfd?.close() } catch (_: Throwable) {}
            try { retriever.release() } catch (_: Throwable) {}
        }

        delay(2500L)
        onFeedback(null)
    }

    suspend fun recordGif(
        context: Context,
        mediaItem: MediaItem?,
        currentPositionMs: Long,
        onFeedback: (String?) -> Unit,
    ) = withContext(Dispatchers.IO) {
        if (mediaItem == null) return@withContext
        if (mediaItem.isAudio) {
            onFeedback("GIF recording is only available for video")
            delay(2500L)
            onFeedback(null)
            return@withContext
        }

        val appContext = context.applicationContext
        val startPosUs = currentPositionMs * 1000L
        onFeedback("Recording 5s GIF...")
        val retriever = MediaMetadataRetriever()
        var pfd: ParcelFileDescriptor? = null

        try {
            val uriString = mediaItem.uri.ifBlank { mediaItem.path }
            if (uriString.isBlank()) {
                onFeedback("Invalid media path")
                return@withContext
            }

            pfd = setDataSource(retriever, appContext, uriString)

            val encoder = AnimatedGifEncoder()
            encoder.start()
            encoder.setDelay(330)

            val totalFrames = 15
            val stepUs = 333_000L
            for (i in 0 until totalFrames) {
                val frameTimeUs = startPosUs + (i * stepUs)
                val frameBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    try {
                        retriever.getScaledFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST, 480, 270)
                    } catch (_: Throwable) {
                        retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    }
                } else {
                    retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                }
                if (frameBitmap != null) {
                    val scaled = if (frameBitmap.width > 480) {
                        val scale = 480f / frameBitmap.width
                        val s = Bitmap.createScaledBitmap(frameBitmap, 480, (frameBitmap.height * scale).toInt().coerceAtLeast(1), true)
                        frameBitmap.recycle()
                        s
                    } else {
                        frameBitmap
                    }
                    encoder.addFrame(scaled)
                    scaled.recycle()
                    onFeedback("Creating GIF (${i + 1}/$totalFrames frames)...")
                }
            }

            val gifBytes = encoder.finish()
            if (gifBytes.isNotEmpty()) {
                val filename = "Lumio_CLIP_${System.currentTimeMillis()}.gif"
                var saved = false
                try {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/gif")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Lumio")
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                    }

                    val resolver = appContext.contentResolver
                    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    if (imageUri != null) {
                        resolver.openOutputStream(imageUri)?.use { outStream ->
                            outStream.write(gifBytes)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            contentValues.clear()
                            contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                            resolver.update(imageUri, contentValues, null, null)
                        }
                        saved = true
                        onFeedback("GIF saved to Pictures/Lumio")
                    }
                } catch (secEx: Throwable) {
                    Log.w(TAG, "MediaStore GIF save failed: ${secEx.message}")
                }

                if (!saved) {
                    try {
                        val picturesDir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Lumio").apply {
                            if (!exists()) mkdirs()
                        }
                        val destFile = File(picturesDir, filename)
                        destFile.writeBytes(gifBytes)
                        saved = true
                        onFeedback("GIF saved to Pictures/Lumio")
                    } catch (ioEx: Throwable) {
                        Log.e(TAG, "Fallback GIF save failed", ioEx)
                    }
                }

                if (!saved) {
                    onFeedback("Failed to save GIF")
                }
            } else {
                onFeedback("No frames captured for GIF")
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Error creating GIF", t)
            onFeedback("GIF error: ${t.localizedMessage ?: "extraction failed"}")
        } finally {
            try { pfd?.close() } catch (_: Throwable) {}
            try { retriever.release() } catch (_: Throwable) {}
        }

        delay(2500L)
        onFeedback(null)
    }

    private fun setDataSource(
        retriever: MediaMetadataRetriever,
        appContext: Context,
        uriString: String,
    ): ParcelFileDescriptor? {
        return if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            retriever.setDataSource(uriString, emptyMap())
            null
        } else if (uriString.startsWith("content://")) {
            try {
                retriever.setDataSource(appContext, Uri.parse(uriString))
                null
            } catch (_: Throwable) {
                val pfd = appContext.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
                    ?: throw IllegalStateException("Cannot open content URI: $uriString")
                retriever.setDataSource(pfd.fileDescriptor)
                pfd
            }
        } else {
            val cleanPath = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
            retriever.setDataSource(cleanPath)
            null
        }
    }
}
