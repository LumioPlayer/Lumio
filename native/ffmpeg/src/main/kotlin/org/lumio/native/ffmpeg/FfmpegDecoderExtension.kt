package org.lumio.nativeffmpeg

import androidx.media3.decoder.ffmpeg.FfmpegLibrary

/**
 * FFmpeg native decoding extension indicator for the extended build variant (ADR-003).
 */
object FfmpegDecoderExtension {

    val isAvailable: Boolean by lazy {
        try {
            FfmpegLibrary.isAvailable()
        } catch (_: Throwable) {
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
