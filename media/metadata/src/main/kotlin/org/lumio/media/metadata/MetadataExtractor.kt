package org.lumio.media.metadata

import android.content.Context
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

private const val TAG = "MetadataExtractor"

data class ExtractedMetadata(
    val durationMs: Long = 0L,
    val width: Int? = null,
    val height: Int? = null,
    val bitrate: Long? = null,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val hdrFormat: String? = null,
    val frameRate: Float? = null,
    val container: String? = null,
    val rotation: Int = 0,
)

@Singleton
class MetadataExtractor @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun extract(uri: Uri): ExtractedMetadata = withContext(ioDispatcher) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)

            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val widthStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val heightStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val bitrateStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
            val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            val rotationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            val frameRateStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)

            val durationMs = durationStr?.toLongOrNull() ?: 0L
            val width = widthStr?.toIntOrNull()
            val height = heightStr?.toIntOrNull()
            val bitrate = bitrateStr?.toLongOrNull()
            val rotation = rotationStr?.toIntOrNull() ?: 0
            val frameRate = frameRateStr?.toFloatOrNull()

            val isHdr = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val colorStandard = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD)
                colorStandard != null && colorStandard != "1" // Standard SDR
            } else {
                false
            }

            ExtractedMetadata(
                durationMs = durationMs,
                width = width,
                height = height,
                bitrate = bitrate,
                videoCodec = mimeType,
                hdrFormat = if (isHdr) "HDR10" else null,
                frameRate = frameRate,
                container = mimeType,
                rotation = rotation,
            )
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to extract metadata for $uri: ${e.message}")
            ExtractedMetadata()
        } finally {
            try {
                retriever.release()
            } catch (e: Exception) {
                // Ignored
            }
        }
    }
}
