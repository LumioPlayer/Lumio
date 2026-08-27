package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int? = null,
    val height: Int? = null,
    val container: String? = null,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val hdrFormat: String? = null,
    val frameRate: Float? = null,
    val bitrate: Long? = null,
    val addedAt: Long = 0L,
    val modifiedAt: Long = 0L,
    val lastPlayedAt: Long? = null,
    val playCount: Int = 0,
    val folderId: String = "",
    val folderName: String = "",
) {
    val isHdr: Boolean
        get() = !hdrFormat.isNullOrBlank()

    val formattedResolution: String?
        get() = if (width != null && height != null) {
            when {
                width >= 3840 || height >= 2160 -> "4K"
                width >= 2560 || height >= 1440 -> "1440p"
                width >= 1920 || height >= 1080 -> "1080p"
                width >= 1280 || height >= 720 -> "720p"
                else -> "${width}x${height}"
            }
        } else {
            null
        }
}
