package org.lumio.native.ffmpeg

import androidx.media3.common.MimeTypes
import androidx.media3.decoder.ffmpeg.FfmpegLibrary

object FfmpegDecoderExtension {

    @Volatile
    private var videoLibLoaded = false

    fun loadVideoLibrary(): Boolean {
        if (videoLibLoaded) return true
        return synchronized(this) {
            if (videoLibLoaded) return true
            try {
                System.loadLibrary("avutil")
                System.loadLibrary("swscale")
                System.loadLibrary("avcodec")
                System.loadLibrary("avformat")
                System.loadLibrary("lumio_ffmpeg_video")
                videoLibLoaded = true
                true
            } catch (e: Throwable) {
                videoLibLoaded = false
                false
            }
        }
    }

    val isAvailable: Boolean by lazy {
        try {
            FfmpegLibrary.isAvailable()
        } catch (_: Throwable) {
            false
        }
    }

    val isVideoAvailable: Boolean by lazy {
        loadVideoLibrary()
    }

    fun getFfmpegVideoCodecName(mimeType: String?): String? {
        val codec = when (mimeType) {
            MimeTypes.VIDEO_H265 -> "hevc"
            MimeTypes.VIDEO_H264 -> "h264"
            MimeTypes.VIDEO_VP9 -> "vp9"
            MimeTypes.VIDEO_VP8 -> "vp8"
            MimeTypes.VIDEO_MP4V -> "mpeg4"
            MimeTypes.VIDEO_MPEG, MimeTypes.VIDEO_MPEG2 -> "mpeg2video"
            MimeTypes.VIDEO_VC1 -> "vc1"
            "video/wvc1", "video/x-wmv" -> "wmv3"
            MimeTypes.VIDEO_H263 -> "h263"
            MimeTypes.VIDEO_AV1 -> {
                if (loadVideoLibrary() && runCatching { FfmpegVideoDecoder.nativeIsCodecSupported("libdav1d") }.getOrDefault(false)) {
                    "libdav1d"
                } else {
                    "av1"
                }
            }
            else -> null
        } ?: return null

        if (loadVideoLibrary()) {
            val supported = runCatching { FfmpegVideoDecoder.nativeIsCodecSupported(codec) }.getOrDefault(false)
            if (!supported) return null
        }
        return codec
    }

    val supportedAudioCodecs: List<String> = listOf(
        "audio/ac3",
        "audio/eac3",
        "audio/vnd.dts",
        "audio/vnd.dts.hd",
        "audio/true-hd",
        "audio/flac",
        "audio/opus",
        "audio/alac",
        "audio/vorbis",
        "audio/x-ms-wma",
    )
}
