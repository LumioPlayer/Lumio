package org.lumio.core.model.playlist

import org.lumio.core.model.media.MediaItem

data class ParsedM3uTrack(
    val title: String,
    val artist: String? = null,
    val durationSeconds: Long = -1L,
    val pathOrUrl: String,
)

data class ParsedM3u(
    val title: String,
    val tracks: List<ParsedM3uTrack>,
)

object M3uHelper {

    fun generateM3u8(playlistTitle: String, items: List<MediaItem>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#EXTENC:UTF-8")
        sb.appendLine("#PLAYLIST:$playlistTitle")
        sb.appendLine()

        for (item in items) {
            val durationSec = if (item.durationMs > 0L) item.durationMs / 1000L else -1L
            val displayName = if (!item.artist.isNullOrBlank()) {
                "${item.artist} - ${item.title}"
            } else {
                item.title
            }
            sb.appendLine("#EXTINF:$durationSec,$displayName")
            val location = item.path.ifBlank { item.uri }
            sb.appendLine(location)
        }

        return sb.toString()
    }

    fun parseM3u(content: String, fallbackTitle: String = "Imported Playlist"): ParsedM3u {
        var playlistTitle = fallbackTitle
        val tracks = mutableListOf<ParsedM3uTrack>()

        var pendingDuration = -1L
        var pendingTitle: String? = null
        var pendingArtist: String? = null

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            if (line.startsWith("#")) {
                if (line.startsWith("#PLAYLIST:", ignoreCase = true)) {
                    val extracted = line.substringAfter(":").trim()
                    if (extracted.isNotBlank()) playlistTitle = extracted
                } else if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                    val info = line.substringAfter(":").trim()
                    val durationPart = info.substringBefore(",").trim()
                    val titlePart = info.substringAfter(",").trim()

                    pendingDuration = durationPart.substringBefore(" ").toLongOrNull() ?: -1L
                    if (titlePart.contains(" - ")) {
                        pendingArtist = titlePart.substringBefore(" - ").trim()
                        pendingTitle = titlePart.substringAfter(" - ").trim()
                    } else {
                        pendingArtist = null
                        pendingTitle = titlePart.ifBlank { null }
                    }
                }
            } else {
                val pathOrUrl = line
                val title = pendingTitle ?: pathOrUrl.substringAfterLast('/').substringBeforeLast('.')
                tracks.add(
                    ParsedM3uTrack(
                        title = title,
                        artist = pendingArtist,
                        durationSeconds = pendingDuration,
                        pathOrUrl = pathOrUrl,
                    ),
                )
                pendingDuration = -1L
                pendingTitle = null
                pendingArtist = null
            }
        }

        return ParsedM3u(
            title = playlistTitle,
            tracks = tracks,
        )
    }
}
