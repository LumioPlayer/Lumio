package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class M3uChannel(
    val id: String,
    val title: String,
    val streamUrl: String,
    val logoUrl: String? = null,
    val groupTitle: String? = null,
    val durationSeconds: Long = -1L,
    val tvgId: String? = null,
)

fun M3uChannel.toMediaItem(): MediaItem {
    val cleanUrl = streamUrl.substringBefore('?')
    val mime = when {
        cleanUrl.endsWith(".m3u8", ignoreCase = true) || streamUrl.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
        cleanUrl.endsWith(".mpd", ignoreCase = true) || streamUrl.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
        cleanUrl.endsWith(".ts", ignoreCase = true) -> "video/mp2t"
        cleanUrl.endsWith(".mp4", ignoreCase = true) || cleanUrl.endsWith(".m4v", ignoreCase = true) -> "video/mp4"
        cleanUrl.endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"
        cleanUrl.endsWith(".webm", ignoreCase = true) -> "video/webm"
        cleanUrl.startsWith("rtsp://", ignoreCase = true) -> "application/x-rtsp"
        else -> "video/*"
    }

    return MediaItem(
        id = id,
        title = title,
        uri = streamUrl,
        path = streamUrl,
        durationMs = if (durationSeconds > 0) durationSeconds * 1000L else 0L,
        mimeType = mime,
        artist = groupTitle,
        album = groupTitle ?: "IPTV Channels",
        folderName = "IPTV",
    )
}
