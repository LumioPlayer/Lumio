package org.lumio.media.playback.media3.codec

import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import org.lumio.core.model.playback.DecoderPriority

/**
 * Selects MediaCodec video decoders for a single decoding stage.
 *
 * Design rules:
 * - **Pure.** It only filters the platform's decoder list. It never modifies a [MediaCodecInfo] or its
 *   capabilities (those objects are cached process-wide by Media3, so mutating them leaks into every
 *   later player).
 * - **Strict per stage.** [DecoderPriority.HARDWARE] returns hardware decoders only and
 *   [DecoderPriority.SOFTWARE] returns software decoders only. Moving between stages is the playback
 *   engine's job (so it can recreate the surface), never a silent tail of the decoder list.
 * - **Video only.** Audio decoders are returned untouched so audio never depends on the video stage.
 *
 * A hardware decoder that does not advertise a profile is still returned: Media3 then reports
 * "exceeds capabilities" and attempts initialisation anyway, so the decoder is verified by actually
 * running it instead of by trusting (or faking) its capability table.
 */
object StageMediaCodecSelector {

    fun create(
        stage: DecoderPriority,
        base: MediaCodecSelector = MediaCodecSelector.DEFAULT,
    ): MediaCodecSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        filterForStage(
            decoders = base.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder),
            stage = stage,
            mimeType = mimeType,
        )
    }

    internal fun filterForStage(
        decoders: List<MediaCodecInfo>,
        stage: DecoderPriority,
        mimeType: String,
    ): List<MediaCodecInfo> {
        if (!MimeTypes.isVideo(mimeType)) return decoders
        return when (stage) {
            DecoderPriority.HARDWARE -> decoders.filter { it.isHardwareDecoder() }
            DecoderPriority.SOFTWARE -> decoders.filterNot { it.isHardwareDecoder() }
        }
    }

    private fun MediaCodecInfo.isHardwareDecoder(): Boolean = hardwareAccelerated && !softwareOnly
}
