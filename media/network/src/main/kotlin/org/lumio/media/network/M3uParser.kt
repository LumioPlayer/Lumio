package org.lumio.media.network

import org.lumio.core.model.media.M3uChannel
import org.lumio.core.model.media.M3uPlaylist
import java.io.InputStream
import java.net.URI
import java.nio.charset.Charset

object M3uParser {

    private val ATTRIBUTE_REGEX = Regex("""([a-zA-Z0-9_\-:]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|(\S+))""")

    fun isM3uContent(content: String): Boolean {
        val trimmed = content.trimStart()
        return trimmed.startsWith("#EXTM3U", ignoreCase = true) ||
            trimmed.contains("#EXTINF:", ignoreCase = true)
    }

    fun isM3uUrl(url: String): Boolean {
        val clean = url.substringBefore('?').lowercase()
        return clean.endsWith(".m3u") || clean.endsWith(".m3u8")
    }

    fun parse(inputStream: InputStream, baseUrl: String? = null, charset: Charset = Charsets.UTF_8): M3uPlaylist {
        val text = inputStream.bufferedReader(charset).use { it.readText() }
        return parse(text, baseUrl)
    }

    fun parse(content: String, baseUrl: String? = null): M3uPlaylist {
        if (content.isBlank() || !isM3uContent(content)) {
            return M3uPlaylist(title = "Playlist", channels = emptyList())
        }

        val lines = content.lines()
        val channels = mutableListOf<M3uChannel>()

        var playlistTitle = "IPTV Playlist"
        var currentTvgId: String? = null
        var currentTvgName: String? = null
        var currentLogoUrl: String? = null
        var currentGroupTitle: String? = null
        var currentDuration: Long = -1L
        var currentExtGrp: String? = null
        var pendingTitle: String? = null

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("#EXTM3U", ignoreCase = true)) {
                val attrs = parseAttributes(line.removePrefix("#EXTM3U").trim())
                attrs["playlist-name"]?.let { playlistTitle = it }
                continue
            }

            if (line.startsWith("#PLAYLIST:", ignoreCase = true)) {
                val title = line.substringAfter(":").trim()
                if (title.isNotEmpty()) {
                    playlistTitle = title
                }
                continue
            }

            if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                val group = line.substringAfter(":").trim()
                if (group.isNotEmpty()) {
                    currentExtGrp = group
                }
                continue
            }

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val extinfBody = line.substringAfter(":").trim()
                val commaIndex = extinfBody.indexOf(',')

                val durationAndAttrs: String
                val rawTitle: String
                if (commaIndex != -1) {
                    durationAndAttrs = extinfBody.substring(0, commaIndex).trim()
                    rawTitle = extinfBody.substring(commaIndex + 1).trim()
                } else {
                    durationAndAttrs = extinfBody
                    rawTitle = ""
                }

                val spaceIndex = durationAndAttrs.indexOfFirst { it.isWhitespace() }
                val durationToken = if (spaceIndex != -1) {
                    durationAndAttrs.substring(0, spaceIndex).trim()
                } else {
                    durationAndAttrs
                }
                currentDuration = durationToken.toDoubleOrNull()?.toLong() ?: -1L

                val attrString = if (spaceIndex != -1) durationAndAttrs.substring(spaceIndex).trim() else ""
                val attributes = parseAttributes(attrString)

                currentTvgId = attributes["tvg-id"]
                currentTvgName = attributes["tvg-name"]
                currentLogoUrl = attributes["tvg-logo"] ?: attributes["tvg-logo-small"] ?: attributes["logo"]
                currentGroupTitle = attributes["group-title"] ?: attributes["group"] ?: currentExtGrp
                pendingTitle = rawTitle.ifBlank { currentTvgName }
                continue
            }

            if (line.startsWith("#")) {
                continue
            }

            // Stream URL Line
            val streamUrl = resolveUrl(line, baseUrl)
            val channelIndex = channels.size

            val effectiveTitle = pendingTitle?.ifBlank { null }
                ?: currentTvgName?.ifBlank { null }
                ?: extractTitleFromStreamUrl(streamUrl)
                ?: "Channel ${channelIndex + 1}"

            val effectiveId = currentTvgId?.ifBlank { null }
                ?: "m3u_channel_${channelIndex + 1}_${streamUrl.hashCode()}"

            channels.add(
                M3uChannel(
                    id = effectiveId,
                    title = effectiveTitle,
                    streamUrl = streamUrl,
                    logoUrl = currentLogoUrl,
                    groupTitle = currentGroupTitle ?: currentExtGrp,
                    durationSeconds = currentDuration,
                    tvgId = currentTvgId,
                )
            )

            // Reset pending attributes
            currentTvgId = null
            currentTvgName = null
            currentLogoUrl = null
            currentGroupTitle = null
            currentDuration = -1L
            pendingTitle = null
        }

        return M3uPlaylist(
            title = playlistTitle,
            channels = channels,
        )
    }

    private fun parseAttributes(attrString: String): Map<String, String> {
        if (attrString.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        ATTRIBUTE_REGEX.findAll(attrString).forEach { match ->
            val key = match.groups[1]?.value?.lowercase() ?: return@forEach
            val value = match.groups[2]?.value
                ?: match.groups[3]?.value
                ?: match.groups[4]?.value
                ?: ""
            result[key] = value
        }
        return result
    }

    private fun resolveUrl(url: String, baseUrl: String?): String {
        val trimmed = url.trim()
        if (baseUrl.isNullOrBlank()) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("rtsp://", ignoreCase = true) ||
            trimmed.startsWith("smb://", ignoreCase = true) ||
            trimmed.startsWith("webdav://", ignoreCase = true) ||
            trimmed.startsWith("webdavs://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
        ) {
            return trimmed
        }
        return try {
            URI(baseUrl).resolve(trimmed).toString()
        } catch (_: Exception) {
            trimmed
        }
    }

    private fun extractTitleFromStreamUrl(url: String): String? {
        return try {
            val path = URI(url.substringBefore('?')).path
            val filename = path?.substringAfterLast('/')?.ifBlank { null }
            filename?.substringBeforeLast('.')?.replace('_', ' ')?.replace('-', ' ')
        } catch (_: Exception) {
            null
        }
    }
}
