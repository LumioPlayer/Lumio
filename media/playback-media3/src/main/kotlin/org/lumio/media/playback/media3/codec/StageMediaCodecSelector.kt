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
 * - **AUTO:** Hardware decoders are ordered first, followed by platform software decoders.
 * - **HARDWARE:** Strictly hardware decoders only.
 * - **SOFTWARE:** Strictly software decoders only.
 * - **Dolby Vision Fallback:** If [mimeType] is Dolby Vision and no hardware DV decoder matches,
 *   includes `video/hevc` decoders so playback falls back to HEVC HDR10 base layer.
 * - **Hi10P Routing:** If format codecs indicate High 10 / 10-bit H.264, routes to software.
 * - **Known-bad hardware is skipped.** When [hardwareBlocked] is true, hardware decoders are dropped.
 * - **Video only.** Audio decoders are returned untouched so audio never depends on the video stage.
 */
object StageMediaCodecSelector {

    fun create(
        stageProvider: () -> DecoderPriority,
        blockKnownBadHardware: (mimeType: String) -> Boolean = { false },
        base: MediaCodecSelector = MediaCodecSelector.DEFAULT,
        formatCodecsProvider: () -> String? = { null },
    ): MediaCodecSelector = MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        val decoders = base.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
        val fallbackDecoders = if (mimeType == MimeTypes.VIDEO_DOLBY_VISION) {
            base.getDecoderInfos(MimeTypes.VIDEO_H265, requiresSecureDecoder, requiresTunnelingDecoder)
        } else {
            emptyList()
        }
        filterForStage(
            decoders = decoders,
            stage = stageProvider(),
            mimeType = mimeType,
            hardwareBlocked = blockKnownBadHardware(mimeType),
            fallbackDecoders = fallbackDecoders,
            formatCodecs = formatCodecsProvider(),
        )
    }

    fun create(
        stage: DecoderPriority,
        base: MediaCodecSelector = MediaCodecSelector.DEFAULT,
        formatCodecsProvider: () -> String? = { null },
    ): MediaCodecSelector = create(
        stageProvider = { stage },
        base = base,
        formatCodecsProvider = formatCodecsProvider,
    )

    internal fun filterForStage(
        decoders: List<MediaCodecInfo>,
        stage: DecoderPriority,
        mimeType: String,
        hardwareBlocked: Boolean = false,
        fallbackDecoders: List<MediaCodecInfo> = emptyList(),
        formatCodecs: String? = null,
    ): List<MediaCodecInfo> {
        if (!MimeTypes.isVideo(mimeType)) return decoders

        // Hi10P: If format codecs indicate High 10 / 10-bit H.264, route to software.
        val effectiveStage = if (isHi10P(mimeType, formatCodecs)) {
            DecoderPriority.SOFTWARE
        } else {
            stage
        }

        // Dolby Vision: If mimeType == VIDEO_DOLBY_VISION and no hardware DV decoder matches,
        // also include video/hevc decoders so it falls back to HEVC HDR10.
        val hasHwDv = decoders.any { it.isHardwareDecoder() }
        val candidatePool = if (mimeType == MimeTypes.VIDEO_DOLBY_VISION && !hasHwDv) {
            decoders + fallbackDecoders
        } else {
            decoders
        }

        val candidates = candidatePool.map { "${it.name}(hw=${it.isHardwareDecoder()})" }

        // Filter out slow single-threaded platform AV1 decoders to prefer native libdav1d
        val eligible = if (mimeType == MimeTypes.VIDEO_AV1) {
            candidatePool.filterNot { isSlowPlatformAv1(it.name) }
        } else {
            candidatePool
        }

        val (hw, sw) = eligible.partition { it.isHardwareDecoder() }

        val result = when (effectiveStage) {
            DecoderPriority.AUTO -> {
                (if (hardwareBlocked) emptyList() else hw) + sw
            }
            DecoderPriority.HARDWARE -> {
                if (hardwareBlocked) emptyList() else hw
            }
            DecoderPriority.SOFTWARE -> {
                sw
            }
        }

        val filtered = result.map { "${it.name}(hw=${it.isHardwareDecoder()})" }
        LumioLog.d(
            TAG,
            "filterForStage [stage=$stage, effective=$effectiveStage, mime=$mimeType, hardwareBlocked=$hardwareBlocked]: candidates=$candidates -> result=$filtered",
        )

        return result
    }

    private fun isSlowPlatformAv1(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("c2.android.av1") || lower.contains("omx.google.av1")
    }

    internal fun isHi10P(mimeType: String, formatCodecs: String?): Boolean {
        if (formatCodecs == null) return false
        val lower = formatCodecs.lowercase()
        if (lower.contains("hi10p") || lower.contains("high 10") || lower.contains("high10")) {
            return true
        }
        if (mimeType == MimeTypes.VIDEO_H264 || lower.startsWith("avc") || lower.startsWith("h264")) {
            // Profile IDC 110 (0x6e) = High 10, 122 (0x7a) = High 4:2:2, 244 (0xf4) = High 4:4:4
            if (lower.contains("avc1.6e") || lower.contains("avc3.6e") ||
                lower.contains("avc1.7a") || lower.contains("avc3.7a") ||
                lower.contains("avc1.f4") || lower.contains("avc3.f4")
            ) {
                return true
            }
        }
        return false
    }

    internal fun isHardwareDecoderName(name: String): Boolean? {
        val lower = name.lowercase()
        if (lower.contains("c2.android.") ||
            lower.contains("omx.google.") ||
            lower.contains(".sw.") ||
            lower.contains("google.") ||
            lower.contains("ffmpeg")
        ) {
            return false
        }
        if (lower.contains("c2.qti.") ||
            lower.contains("omx.qcom.") ||
            lower.contains("c2.exynos.") ||
            lower.contains("omx.exynos.") ||
            lower.contains("c2.mtk.") ||
            lower.contains("omx.mtk.") ||
            lower.contains("c2.k3v3.")
        ) {
            return true
        }
        return null
    }

    internal fun MediaCodecInfo.isHardwareDecoder(): Boolean {
        return isHardwareDecoderName(name) ?: (hardwareAccelerated && !softwareOnly)
    }
}
