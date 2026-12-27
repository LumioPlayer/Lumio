package org.lumio.core.model.media

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val formattedDuration: String = formatDurationMs(durationMs),
    val formattedFileSize: String = formatSizeBytes(sizeBytes),
    val formattedDate: String = formatDateMs(addedAt),
    val isNew: Boolean = run {
        val hasNotBeenPlayed = (lastPlayedAt == null || lastPlayedAt <= 0L) && playCount == 0
        val isRecent = if (addedAt > 0L) {
            val addedMs = if (addedAt < 1000000000000L) addedAt * 1000L else addedAt
            System.currentTimeMillis() - addedMs < 14L * 24 * 60 * 60 * 1000L
        } else false
        hasNotBeenPlayed && isRecent
    },
    val hasSubtitles: Boolean = path.endsWith(".mkv", ignoreCase = true),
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

private val dateFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
}

private fun formatDateMs(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val millis = if (timestamp < 1000000000000L) timestamp * 1000L else timestamp
    return dateFormatThreadLocal.get()?.format(Date(millis)) ?: ""
}

private fun formatSizeBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.getDefault(), "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.getDefault(), "%.1f KB", kb)
        else -> "$bytes B"
    }
}

private fun formatDurationMs(durationMs: Long): String {
    if (durationMs <= 0L) return "00:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L

    val m10 = (minutes / 10).toInt()
    val m1 = (minutes % 10).toInt()
    val s10 = (seconds / 10).toInt()
    val s1 = (seconds % 10).toInt()

    return if (hours > 0) {
        buildString(8) {
            if (hours < 10) append('0')
            append(hours)
            append(':')
            append(m10)
            append(m1)
            append(':')
            append(s10)
            append(s1)
        }
    } else {
        buildString(5) {
            append(m10)
            append(m1)
            append(':')
            append(s10)
            append(s1)
        }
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
