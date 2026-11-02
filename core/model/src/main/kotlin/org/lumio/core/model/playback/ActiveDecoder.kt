package org.lumio.core.model.playback

/**
 * What is really decoding video right now.
 *
 * @property name Decoder implementation name (e.g. `c2.qti.avc.decoder`, `FfmpegVideoDecoder`).
 * @property stage Whether it is a hardware or software decoder.
 * @property fallbackReason Non-null when this is not the stage the user requested.
 */
data class ActiveDecoder(
    val name: String,
    val stage: DecoderPriority,
    val fallbackReason: String? = null,
) {
    val isFallback: Boolean get() = fallbackReason != null
}
