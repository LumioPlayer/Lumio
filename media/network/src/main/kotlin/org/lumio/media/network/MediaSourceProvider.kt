package org.lumio.media.network

import android.util.Base64
import java.net.URI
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

@Singleton
class MediaSourceProvider @Inject constructor() {

    fun detectProtocol(uri: String): StreamProtocol {
        return when {
            uri.startsWith("webdav://", ignoreCase = true) || uri.startsWith("webdavs://", ignoreCase = true) -> StreamProtocol.WEBDAV
            uri.startsWith("smb://", ignoreCase = true) -> StreamProtocol.SMB
            uri.startsWith("rtsp://", ignoreCase = true) -> StreamProtocol.RTSP
            uri.contains(".m3u8", ignoreCase = true) -> StreamProtocol.HLS
            uri.contains(".mpd", ignoreCase = true) -> StreamProtocol.DASH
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
     * Resolves high-level NAS protocols (WebDAV / SMB / HTTP) into network stream configurations
     * ready for ExoPlayer consumption.
     */
    fun resolveStreamInfo(rawUri: String): NetworkStreamInfo {
        val protocol = detectProtocol(rawUri)
        return when (protocol) {
            StreamProtocol.WEBDAV -> {
                val isSecure = rawUri.startsWith("webdavs://", ignoreCase = true)
                val scheme = if (isSecure) "https" else "http"
                val strippedScheme = rawUri.substringAfter("://")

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
                    // Fallback to direct replacement
                    resolvedUrl = if (isSecure) "https://$strippedScheme" else "http://$strippedScheme"
                }

                NetworkStreamInfo(
                    resolvedUri = resolvedUrl,
                    protocol = StreamProtocol.WEBDAV,
                    headers = headers,
                    user = user,
                    host = host,
                    shareOrPath = rawUri.substringAfterLast('/'),
                )
            }
            StreamProtocol.SMB -> {
                // smb://[user[:pass]@]host[:port]/share/path
                var user: String? = null
                var host: String? = null
                var shareOrPath: String? = null
                try {
                    val stripped = rawUri.removePrefix("smb://").removePrefix("SMB://")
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
                    resolvedUri = rawUri,
                    protocol = StreamProtocol.SMB,
                    user = user,
                    host = host,
                    shareOrPath = shareOrPath,
                )
            }
            StreamProtocol.HLS -> {
                NetworkStreamInfo(
                    resolvedUri = rawUri,
                    protocol = StreamProtocol.HLS,
                    mimeType = "application/x-mpegURL",
                )
            }
            StreamProtocol.DASH -> {
                NetworkStreamInfo(
                    resolvedUri = rawUri,
                    protocol = StreamProtocol.DASH,
                    mimeType = "application/dash+xml",
                )
            }
            StreamProtocol.RTSP -> {
                NetworkStreamInfo(
                    resolvedUri = rawUri,
                    protocol = StreamProtocol.RTSP,
                    mimeType = "application/x-rtsp",
                )
            }
            StreamProtocol.HTTP, StreamProtocol.HTTPS -> {
                NetworkStreamInfo(
                    resolvedUri = rawUri,
                    protocol = protocol,
                    headers = mapOf("Icy-MetaData" to "1"),
                )
            }
            StreamProtocol.LOCAL_FILE -> {
                NetworkStreamInfo(
                    resolvedUri = rawUri,
                    protocol = StreamProtocol.LOCAL_FILE,
                )
            }
        }
    }
}
