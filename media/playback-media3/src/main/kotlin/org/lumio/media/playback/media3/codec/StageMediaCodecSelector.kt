package org.lumio.media.playback.media3.codec

import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import org.lumio.core.logging.LumioLog
import org.lumio.core.model.playback.DecoderPriority

private const val TAG = "StageMediaCodecSelector"

/**
 * Selects MediaCodec video decoders for a single decoding stage.
 *
 * Design rules:
 * - **Pure.** It only filters and sorts the platform's decoder list. It never modifies a [MediaCodecInfo]
 *   or its capabilities (those objects are cached process-wide by Media3).
 * - **Unbroken Fallback Chain.** In hardware mode, hardware decoders are ordered first, followed by
 *   platform software decoders. This allows Media3's native decoder fallback to function if a vendor
 *   hardware codec fails or runs out of instances.
 * - **Known-bad hardware is skipped.** When [blockKnownBadHardware] reports a format as failed on
 *   hardware, *no* hardware decoder is offered. Keeping other hardware decoders would just retry a
 *   different vendor codec that wraps the same broken driver; the platform software decoder becomes the
 *   first and only candidate, and Media3's own decoder fallback cannot land back on hardware.
 * - **AV1 Quality of Service.** Single-threaded platform AV1 decoders (c2.android.av1) are excluded
 *   so AV1 playback automatically uses multi-threaded FFmpeg/libdav1d.
 * - **Video only.** Audio decoders are returned untouched so audio never depends on the video stage.
 */
object StageMediaCodecSelector {

    fun create(
        stageProvider: () -> DecoderPriority,
        blockKnownBadHardware: (mimeType: String) -> Boolean = { false },
        base: MediaCodecSelector = MediaCodecSelector.DEFAULT,
    ): MediaCodecSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        filterForStage(
            decoders = base.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder),
            stage = stageProvider(),
            mimeType = mimeType,
            hardwareBlocked = blockKnownBadHardware(mimeType),
        )
    }

    fun create(
        stage: DecoderPriority,
        base: MediaCodecSelector = MediaCodecSelector.DEFAULT,
    ): MediaCodecSelector = create(stageProvider = { stage }, base = base)

    internal fun filterForStage(
        decoders: List<MediaCodecInfo>,
        stage: DecoderPriority,
        mimeType: String,
        hardwareBlocked: Boolean = false,
    ): List<MediaCodecInfo> {
        if (!MimeTypes.isVideo(mimeType)) return decoders

        val candidates = decoders.map { "${it.name}(hw=${it.isHardwareDecoder()})" }

        // Filter out slow single-threaded platform AV1 decoders to prefer native libdav1d
        val eligible = if (mimeType == MimeTypes.VIDEO_AV1) {
            decoders.filterNot { isSlowPlatformAv1(it.name) }
        } else {
            decoders
        }

        val result = when (stage) {
            DecoderPriority.HARDWARE -> {
                val (hw, sw) = eligible.partition { it.isHardwareDecoder() }
                (if (hardwareBlocked) emptyList() else hw) + sw
            }
            DecoderPriority.SOFTWARE -> {
                eligible.filterNot { it.isHardwareDecoder() }
            }
        }

        val filtered = result.map { "${it.name}(hw=${it.isHardwareDecoder()})" }
        LumioLog.d(
            TAG,
            "filterForStage [stage=$stage, mime=$mimeType, hardwareBlocked=$hardwareBlocked]: candidates=$candidates -> result=$filtered",
        )

        return result
    }

    private fun isSlowPlatformAv1(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("c2.android.av1") || lower.contains("omx.google.av1")
    }

    private fun MediaCodecInfo.isHardwareDecoder(): Boolean = hardwareAccelerated && !softwareOnly
}
