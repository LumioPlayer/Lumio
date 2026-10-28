package org.lumio.core.model.media

import kotlinx.serialization.Serializable

@Serializable
data class SavedStream(
    val url: String,
    val title: String = "",
    val protocol: String = "HTTP",
    val isFavorite: Boolean = false,
    val lastStreamedAt: Long = System.currentTimeMillis(),
) {
    val displayTitle: String
        get() = title.ifBlank { deriveTitle(url) }

    val sanitizedHost: String
        get() = try {
            val clean = url.substringBefore('?')
            val host = java.net.URI(clean).host
            if (!host.isNullOrBlank()) {
                host.removePrefix("www.")
            } else {
                val h = clean.substringAfter("://").substringBefore('/')
                h.ifBlank { "Stream" }
            }
        } catch (_: Exception) {
            "Stream"
        }

    val isLiveFeed: Boolean
        get() = protocol in listOf("HLS", "DASH", "RTSP", "RTMP")

    val isIptvPlaylist: Boolean
        get() = protocol.contains("IPTV", ignoreCase = true) || url.contains(".m3u", ignoreCase = true)

    fun toSerializedString(): String {
        return "$url|||$title|||$protocol|||$isFavorite|||$lastStreamedAt"
    }

    companion object {
        private const val DELIMITER = "|||"

        fun deriveProtocol(url: String): String {
            val clean = url.substringBefore('?')
            return when {
                clean.endsWith(".m3u8", ignoreCase = true) || url.contains(".m3u8", ignoreCase = true) -> "HLS"
                clean.endsWith(".mpd", ignoreCase = true) || url.contains(".mpd", ignoreCase = true) -> "DASH"
                clean.endsWith(".m3u", ignoreCase = true) || url.contains(".m3u", ignoreCase = true) -> "IPTV M3U"
                clean.startsWith("rtsp://", ignoreCase = true) -> "RTSP"
                clean.startsWith("rtmp://", ignoreCase = true) -> "RTMP"
                clean.endsWith(".mp4", ignoreCase = true) || clean.endsWith(".m4v", ignoreCase = true) -> "MP4"
                clean.endsWith(".mkv", ignoreCase = true) -> "MKV"
                clean.endsWith(".webm", ignoreCase = true) -> "WEBM"
                else -> "HTTP"
            }
        }

        fun deriveTitle(url: String): String {
            return try {
                val clean = url.substringBefore('?')
                val lastSegment = clean.substringAfterLast('/')
                if (lastSegment.isNotBlank() && lastSegment.contains('.')) {
                    lastSegment.substringBeforeLast('.').ifBlank { "Stream" }
                } else if (lastSegment.isNotBlank()) {
                    lastSegment
                } else {
                    val host = url.substringAfter("://").substringBefore('/')
                    host.ifBlank { "Stream" }
                }
            } catch (_: Throwable) {
                "Stream"
            }
        }

        fun fromSerialized(raw: String): SavedStream {
            if (!raw.contains(DELIMITER)) {
                return SavedStream(
                    url = raw,
                    title = deriveTitle(raw),
                    protocol = deriveProtocol(raw),
                    isFavorite = false,
                )
            }
            val parts = raw.split(DELIMITER)
            val url = parts.getOrNull(0) ?: ""
            val title = parts.getOrNull(1)?.ifBlank { deriveTitle(url) } ?: deriveTitle(url)
            val protocol = parts.getOrNull(2)?.ifBlank { deriveProtocol(url) } ?: deriveProtocol(url)
            val isFavorite = parts.getOrNull(3)?.toBooleanStrictOrNull() ?: false
            val lastStreamedAt = parts.getOrNull(4)?.toLongOrNull() ?: System.currentTimeMillis()
            return SavedStream(
                url = url,
                title = title,
                protocol = protocol,
                isFavorite = isFavorite,
                lastStreamedAt = lastStreamedAt,
            )
        }
    }
}
