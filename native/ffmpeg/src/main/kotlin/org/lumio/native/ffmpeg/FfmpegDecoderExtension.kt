package org.lumio.nativeffmpeg

/**
 * FFmpeg native decoding extension indicator for the extended build variant (ADR-003).
 */
object FfmpegDecoderExtension {

    val isAvailable: Boolean by lazy {
        try {
            System.loadLibrary("ffmpeg_lumio")
            true
        } catch (e: UnsatisfiedLinkError) {
            false
        }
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
