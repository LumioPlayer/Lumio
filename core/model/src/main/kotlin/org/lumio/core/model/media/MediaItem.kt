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
    val uri: String = "",
    val path: String = "",
    val mimeType: String = "",
    val artist: String? = null,
    val album: String? = null,
) {
    val isHdr: Boolean
        get() = !hdrFormat.isNullOrBlank()

    val isAudio: Boolean
        get() = when {
            mimeType.startsWith("video/") -> false
            mimeType.startsWith("audio/") -> true
            (width != null && width > 0) || (height != null && height > 0) -> false
            !videoCodec.isNullOrBlank() -> false
            (uri.ifBlank { path }).hasVideoExtension -> false
            (uri.ifBlank { path }).hasAudioExtension -> true
            !audioCodec.isNullOrBlank() -> true
            mimeType.contains("audio") -> true
            else -> false
        }

    val isVideo: Boolean
        get() = !isAudio

    val formattedResolution: String?
        get() = if (width != null && height != null && width > 0 && height > 0) {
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

val String.hasAudioExtension: Boolean
    get() {
        val lower = this.lowercase()
        return lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") ||
            lower.endsWith(".wav") || lower.endsWith(".aac") || lower.endsWith(".ogg") ||
            lower.endsWith(".opus") || lower.contains("/audio/")
    }

val String.hasVideoExtension: Boolean
    get() {
        val lower = this.lowercase()
        return lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm") ||
            lower.endsWith(".avi") || lower.endsWith(".3gp") || lower.endsWith(".ts") ||
            lower.endsWith(".flv") || lower.endsWith(".mov") || lower.endsWith(".m4v") ||
            lower.endsWith(".wmv") || lower.endsWith(".vob") || lower.contains("/video/")
    }
