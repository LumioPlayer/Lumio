package org.lumio.media.network

import javax.inject.Inject
import javax.inject.Singleton

enum class StreamProtocol {
    HTTP,
    HTTPS,
    HLS,
    DASH,
    RTSP,
    SMB,
    LOCAL_FILE,
}

@Singleton
class MediaSourceProvider @Inject constructor() {

    fun detectProtocol(uri: String): StreamProtocol {
        return when {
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
}
