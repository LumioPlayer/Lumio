package org.lumio.media.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.charset.Charset
import javax.inject.Inject
import javax.inject.Singleton

enum class StreamProtocol {
    HTTP,
    HTTPS,
    HLS,
    DASH,
    RTSP,
    SMB,
    WEBDAV,
    M3U_PLAYLIST,
    LOCAL_FILE,
}

data class NetworkStreamInfo(
    val resolvedUri: String,
    val protocol: StreamProtocol,
    val headers: Map<String, String> = emptyMap(),
    val mimeType: String? = null,
    val user: String? = null,
    val host: String? = null,
    val shareOrPath: String? = null,
)

data class StreamValidationResult(
    val isValid: Boolean,
    val directStreamUri: String,
    val title: String? = null,
    val mimeType: String? = null,
    val supportsRangeRequests: Boolean = true,
    val contentLength: Long = -1L,
    val errorMessage: String? = null,
    val isPlaylist: Boolean = false,
    val channelCount: Int = 0,
    val playlist: org.lumio.core.model.media.M3uPlaylist? = null,
)

@Singleton
class MediaSourceProvider @Inject constructor() {

    fun detectProtocol(uri: String): StreamProtocol {
        val clean = uri.substringBefore('?')
        return when {
            clean.endsWith(".m3u", ignoreCase = true) || uri.contains(".m3u?", ignoreCase = true) -> StreamProtocol.M3U_PLAYLIST
            uri.startsWith("webdav://", ignoreCase = true) || uri.startsWith("webdavs://", ignoreCase = true) -> StreamProtocol.WEBDAV
            uri.startsWith("smb://", ignoreCase = true) -> StreamProtocol.SMB
            uri.startsWith("rtsp://", ignoreCase = true) -> StreamProtocol.RTSP
            clean.endsWith(".m3u8", ignoreCase = true) || uri.contains(".m3u8", ignoreCase = true) -> StreamProtocol.HLS
            clean.endsWith(".mpd", ignoreCase = true) || uri.contains(".mpd", ignoreCase = true) -> StreamProtocol.DASH
            uri.startsWith("https://", ignoreCase = true) -> StreamProtocol.HTTPS
            uri.startsWith("http://", ignoreCase = true) -> StreamProtocol.HTTP
            else -> StreamProtocol.LOCAL_FILE
        }
    }

    fun isNetworkStream(uri: String): Boolean {
        val proto = detectProtocol(uri)
        return proto != StreamProtocol.LOCAL_FILE
    }

    /**
     * Converts common sharing and hosting links (Dropbox, Google Drive, OneDrive)
     * into direct streaming / download links.
     */
    fun normalizeDirectDownloadUrl(rawUrl: String): String {
        var url = rawUrl.trim()

        // Dropbox: transform share link (?dl=0) to direct media stream (?raw=1)
        if (url.contains("dropbox.com", ignoreCase = true)) {
            url = if (url.contains("?")) {
                url.replace(Regex("[?&]dl=[01]"), "").let {
                    if (it.contains("?")) "$it&raw=1" else "$it?raw=1"
                }
            } else {
                "$url?raw=1"
            }
        }

        // Google Drive: transform file view/preview link into direct download link
        if (url.contains("drive.google.com", ignoreCase = true)) {
            val fileIdPattern = Regex("/d/([a-zA-Z0-9_-]+)|id=([a-zA-Z0-9_-]+)")
            val match = fileIdPattern.find(url)
            val fileId = match?.groups?.get(1)?.value ?: match?.groups?.get(2)?.value
            if (!fileId.isNullOrBlank()) {
                url = "https://drive.google.com/uc?id=$fileId&export=download"
            }
        }

        return url
    }

    fun extractTitleFromUrl(url: String): String {
        return try {
            val path = URI(url.substringBefore('?')).path
            val filename = path?.substringAfterLast('/')?.ifBlank { null }
            filename?.substringBeforeLast('.')?.replace('_', ' ') ?: "Network Stream"
        } catch (_: Exception) {
            "Network Stream"
        }
    }

    fun extractFilenameFromContentDisposition(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val filenameRegex = Regex("""filename\*?=['"]?(?:UTF-8'')?([^'";]+)['"]?""", RegexOption.IGNORE_CASE)
        val match = filenameRegex.find(disposition)
        return match?.groups?.get(1)?.value?.trim()?.substringBeforeLast('.')
    }

    fun detectMimeFromUrl(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".m3u") -> "application/x-mpegURL"
            clean.endsWith(".m3u8") || url.contains(".m3u8") -> "application/x-mpegURL"
            clean.endsWith(".mpd") || url.contains(".mpd") -> "application/dash+xml"
            clean.endsWith(".mp4") || clean.endsWith(".m4v") -> "video/mp4"
            clean.endsWith(".mkv") -> "video/x-matroska"
            clean.endsWith(".webm") -> "video/webm"
            clean.endsWith(".ts") -> "video/mp2t"
            clean.endsWith(".mp3") -> "audio/mpeg"
            clean.endsWith(".flac") -> "audio/flac"
            clean.endsWith(".aac") -> "audio/aac"
            clean.endsWith(".ogg") || clean.endsWith(".oga") -> "audio/ogg"
            clean.startsWith("rtsp://") -> "application/x-rtsp"
            else -> "video/*"
        }
    }

    suspend fun parsePlaylistFromUrl(url: String): org.lumio.core.model.media.M3uPlaylist = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 15_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 Lumio/1.0 IPTV")
            }
            val charset = runCatching {
                val ct = connection.contentType ?: ""
                val cs = ct.substringAfter("charset=", "").substringBefore(';').trim()
                if (cs.isNotBlank()) Charset.forName(cs) else Charsets.UTF_8
            }.getOrDefault(Charsets.UTF_8)

            val content = connection.inputStream.bufferedReader(charset).use { it.readText() }
            connection.disconnect()
            M3uParser.parse(content, baseUrl = url)
        } catch (_: Exception) {
            org.lumio.core.model.media.M3uPlaylist(title = extractTitleFromUrl(url), channels = emptyList())
        }
    }

    fun parsePlaylist(content: String, baseUrl: String? = null): org.lumio.core.model.media.M3uPlaylist {
        return M3uParser.parse(content, baseUrl)
    }

    /**
     * Resolves high-level NAS protocols (WebDAV / SMB / HTTP) into network stream configurations
     * ready for ExoPlayer consumption.
     */
    fun resolveStreamInfo(rawUri: String): NetworkStreamInfo {
        val normalizedUri = normalizeDirectDownloadUrl(rawUri)
        val protocol = detectProtocol(normalizedUri)
        return when (protocol) {
            StreamProtocol.WEBDAV -> {
                val isSecure = normalizedUri.startsWith("webdavs://", ignoreCase = true)
                val scheme = if (isSecure) "https" else "http"
                val strippedScheme = normalizedUri.substringAfter("://")

                val headers = mutableMapOf<String, String>()
                var resolvedUrl = "$scheme://$strippedScheme"
                var user: String? = null
                var host: String? = null

                try {
                    val parsed = URI(if (isSecure) "https://$strippedScheme" else "http://$strippedScheme")
                    val userInfo = parsed.userInfo
                    host = parsed.host
                    if (!userInfo.isNullOrBlank()) {
                        user = userInfo.substringBefore(':')
                        val authHeader = "Basic " + Base64.encodeToString(userInfo.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                        headers["Authorization"] = authHeader
                        // Clean user info out of public URL for security and HTTP stack compliance
                        val cleanAuthority = if (parsed.port > 0) "$host:${parsed.port}" else host
                        resolvedUrl = "$scheme://$cleanAuthority${parsed.rawPath}${if (parsed.rawQuery != null) "?${parsed.rawQuery}" else ""}"
                    }
                } catch (_: Throwable) {
                    resolvedUrl = if (isSecure) "https://$strippedScheme" else "http://$strippedScheme"
                }

                NetworkStreamInfo(
                    resolvedUri = resolvedUrl,
                    protocol = StreamProtocol.WEBDAV,
                    headers = headers,
                    user = user,
                    host = host,
                    shareOrPath = normalizedUri.substringAfterLast('/'),
                )
            }
            StreamProtocol.SMB -> {
                var user: String? = null
                var host: String? = null
                var shareOrPath: String? = null
                try {
                    val stripped = normalizedUri.removePrefix("smb://").removePrefix("SMB://")
                    if (stripped.contains('@')) {
                        val auth = stripped.substringBefore('@')
                        user = auth.substringBefore(':')
                        val rest = stripped.substringAfter('@')
                        host = rest.substringBefore('/')
                        shareOrPath = rest.substringAfter('/', "")
                    } else {
                        host = stripped.substringBefore('/')
                        shareOrPath = stripped.substringAfter('/', "")
                    }
                } catch (_: Throwable) {}

                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.SMB,
                    user = user,
                    host = host,
                    shareOrPath = shareOrPath,
                )
            }
            StreamProtocol.HLS -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.HLS,
                    headers = mapOf(
                        "Icy-MetaData" to "1",
                        "Accept" to "*/*",
                        "Accept-Language" to "en-US,en;q=0.9",
                    ),
                    mimeType = "application/x-mpegURL",
                )
            }
            StreamProtocol.DASH -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.DASH,
                    headers = mapOf(
                        "Icy-MetaData" to "1",
                        "Accept" to "*/*",
                        "Accept-Language" to "en-US,en;q=0.9",
                    ),
                    mimeType = "application/dash+xml",
                )
            }
            StreamProtocol.RTSP -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.RTSP,
                    mimeType = "application/x-rtsp",
                )
            }
            StreamProtocol.HTTP, StreamProtocol.HTTPS -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = protocol,
                    headers = mapOf(
                        "Icy-MetaData" to "1",
                        "Accept" to "*/*",
                        "Accept-Language" to "en-US,en;q=0.9",
                        "Accept-Encoding" to "identity",
                    ),
                    mimeType = detectMimeFromUrl(normalizedUri),
                )
            }
            StreamProtocol.M3U_PLAYLIST -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.M3U_PLAYLIST,
                    headers = mapOf(
                        "Icy-MetaData" to "1",
                        "Accept" to "*/*",
                        "User-Agent" to "Mozilla/5.0 Lumio/1.0 IPTV",
                    ),
                    mimeType = "application/x-mpegURL",
                )
            }
            StreamProtocol.LOCAL_FILE -> {
                NetworkStreamInfo(
                    resolvedUri = normalizedUri,
                    protocol = StreamProtocol.LOCAL_FILE,
                )
            }
        }
    }

    /**
     * Inspects and resolves network media stream URLs ahead of playback.
     * Follows redirect chains, retains session cookies, extracts embedded HTML5 videos if
     * user pasted a webpage link, and detects server range/seeking support.
     */
    suspend fun inspectAndResolveStream(rawUrl: String): StreamValidationResult = withContext(Dispatchers.IO) {
        val normalized = normalizeDirectDownloadUrl(rawUrl)
        if (detectProtocol(normalized) == StreamProtocol.M3U_PLAYLIST || normalized.substringBefore('?').endsWith(".m3u", ignoreCase = true)) {
            val playlist = parsePlaylistFromUrl(normalized)
            if (playlist.channels.isNotEmpty()) {
                val firstChannel = playlist.channels.first()
                return@withContext StreamValidationResult(
                    isValid = true,
                    directStreamUri = firstChannel.streamUrl,
                    title = firstChannel.title.ifBlank { playlist.title },
                    mimeType = detectMimeFromUrl(firstChannel.streamUrl),
                    supportsRangeRequests = false,
                    contentLength = -1L,
                    isPlaylist = true,
                    channelCount = playlist.channels.size,
                    playlist = playlist,
                )
            }
        }

        if (!normalized.startsWith("http://", ignoreCase = true) && !normalized.startsWith("https://", ignoreCase = true)) {
            val proto = detectProtocol(normalized)
            if (proto == StreamProtocol.SMB) {
                return@withContext StreamValidationResult(
                    isValid = false,
                    directStreamUri = normalized,
                    title = extractTitleFromUrl(normalized),
                    errorMessage = "SMB network streaming is currently unsupported. Please use HTTP, HLS, WebDAV, or RTSP.",
                )
            }
            return@withContext StreamValidationResult(
                isValid = true,
                directStreamUri = normalized,
                title = extractTitleFromUrl(normalized),
                mimeType = when (proto) {
                    StreamProtocol.HLS -> "application/x-mpegURL"
                    StreamProtocol.DASH -> "application/dash+xml"
                    StreamProtocol.RTSP -> "application/x-rtsp"
                    else -> null
                },
            )
        }

        var currentUrl = normalized
        var redirectCount = 0
        val maxRedirects = 10
        var cookies: String? = null

        try {
            while (redirectCount < maxRedirects) {
                val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 12_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36")
                    setRequestProperty("Accept", "video/*, audio/*, application/x-mpegURL, application/dash+xml, */*")
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("Range", "bytes=0-8191")
                    cookies?.let { setRequestProperty("Cookie", it) }
                }

                connection.connect()
                val responseCode = connection.responseCode

                // Collect Set-Cookie headers for redirect continuity
                val setCookies = connection.headerFields["Set-Cookie"]
                if (!setCookies.isNullOrEmpty()) {
                    val newCookies = setCookies.joinToString("; ") { it.substringBefore(';') }
                    cookies = if (cookies == null) newCookies else "$cookies; $newCookies"
                }

                // Handle Redirects (301, 302, 303, 307, 308)
                if (responseCode in 300..399) {
                    val location = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (location.isNullOrBlank()) {
                        break
                    }
                    currentUrl = if (location.startsWith("http://") || location.startsWith("https://")) {
                        location
                    } else {
                        URI(currentUrl).resolve(location).toString()
                    }
                    if (detectProtocol(currentUrl) == StreamProtocol.M3U_PLAYLIST || currentUrl.substringBefore('?').endsWith(".m3u", ignoreCase = true)) {
                        val playlist = parsePlaylistFromUrl(currentUrl)
                        if (playlist.channels.isNotEmpty()) {
                            val firstChannel = playlist.channels.first()
                            return@withContext StreamValidationResult(
                                isValid = true,
                                directStreamUri = firstChannel.streamUrl,
                                title = firstChannel.title.ifBlank { playlist.title },
                                mimeType = detectMimeFromUrl(firstChannel.streamUrl),
                                supportsRangeRequests = false,
                                contentLength = -1L,
                                isPlaylist = true,
                                channelCount = playlist.channels.size,
                                playlist = playlist,
                            )
                        }
                    }
                    redirectCount++
                    continue
                }

                // Terminal response reached
                val contentType = connection.contentType?.lowercase() ?: ""
                val contentDisposition = connection.getHeaderField("Content-Disposition")
                val acceptRanges = connection.getHeaderField("Accept-Ranges")
                val contentRange = connection.getHeaderField("Content-Range")
                val contentLength = connection.contentLengthLong

                val extractedTitle = extractFilenameFromContentDisposition(contentDisposition)
                    ?: extractTitleFromUrl(currentUrl)

                val supportsRanges = responseCode == 206 ||
                    acceptRanges?.equals("bytes", ignoreCase = true) == true ||
                    contentRange != null

                // Detect if server returned an HTML landing page
                if (contentType.contains("text/html")) {
                    val htmlSnippet = try {
                        val stream = connection.inputStream
                        val buffer = ByteArray(16384)
                        val read = stream.read(buffer)
                        connection.disconnect()
                        if (read > 0) String(buffer, 0, read) else ""
                    } catch (_: Exception) {
                        connection.disconnect()
                        ""
                    }

                    // Look for HTML5 <video src="..."> or <source src="...">
                    val videoSrcPattern = Regex("""<(?:video|source)[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    val match = videoSrcPattern.find(htmlSnippet)
                    if (match != null) {
                        val extractedVideoUrl = match.groupValues[1]
                        val resolvedDirect = URI(currentUrl).resolve(extractedVideoUrl).toString()
                        return@withContext StreamValidationResult(
                            isValid = true,
                            directStreamUri = resolvedDirect,
                            title = extractedTitle,
                            mimeType = detectMimeFromUrl(resolvedDirect),
                            supportsRangeRequests = true,
                            contentLength = -1L,
                        )
                    }

                    return@withContext StreamValidationResult(
                        isValid = false,
                        directStreamUri = currentUrl,
                        errorMessage = "This link points to a webpage (HTML), not a direct video stream or download link. Please use a direct link ending in .mp4, .mkv, .m3u8, etc.",
                    )
                }

                connection.disconnect()

                if (responseCode in 200..299) {
                    val resolvedMime = when {
                        contentType.contains("video/mp4") -> "video/mp4"
                        contentType.contains("video/webm") -> "video/webm"
                        contentType.contains("video/x-matroska") -> "video/x-matroska"
                        contentType.contains("application/x-mpegurl") || contentType.contains("application/vnd.apple.mpegurl") -> "application/x-mpegURL"
                        contentType.contains("application/dash+xml") -> "application/dash+xml"
                        contentType.startsWith("video/") -> contentType.substringBefore(';')
                        contentType.startsWith("audio/") -> contentType.substringBefore(';')
                        else -> detectMimeFromUrl(currentUrl)
                    }

                    return@withContext StreamValidationResult(
                        isValid = true,
                        directStreamUri = currentUrl,
                        title = extractedTitle,
                        mimeType = resolvedMime,
                        supportsRangeRequests = supportsRanges,
                        contentLength = contentLength,
                    )
                } else {
                    return@withContext StreamValidationResult(
                        isValid = false,
                        directStreamUri = currentUrl,
                        errorMessage = "Server returned HTTP $responseCode (${connection.responseMessage})",
                    )
                }
            }
        } catch (e: Exception) {
            return@withContext StreamValidationResult(
                isValid = false,
                directStreamUri = currentUrl,
                errorMessage = "Network connection failed: ${e.message ?: "Unable to connect"}",
            )
        }

        return@withContext StreamValidationResult(
            isValid = true,
            directStreamUri = currentUrl,
            title = extractTitleFromUrl(currentUrl),
            mimeType = detectMimeFromUrl(currentUrl),
        )
    }
}
