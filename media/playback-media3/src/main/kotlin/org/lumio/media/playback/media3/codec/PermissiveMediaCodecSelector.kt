package org.lumio.media.playback.media3.codec

import android.media.MediaCodecInfo.CodecProfileLevel
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import org.lumio.core.logging.LumioLog
import org.lumio.core.model.playback.DecoderPriority

/**
 * High-performance, resilient MediaCodecSelector implementing Lumio's Multi-Tier Decoding Pipeline.
 *
 * It provides:
 * 1. Strict Hardware Mode (FORCE_HARDWARE): Restricts strictly to SoC hardware decoders without modification.
 * 2. Hardware Plus Mode (FORCE_HARDWARE_PLUS): Permissive Hardware Bypass that unlocks 10-bit HEVC (Main 10)
 *    on hardware VPUs that support it in silicon but lack the advisory XML profile declaration.
 * 3. Software Mode (FORCE_SOFTWARE): Prioritizes platform software decoders (e.g. AOSP c2.android.hevc.decoder)
 *    with augmented profile capabilities.
 * 4. Auto Mode (AUTO): Starts with hardware (augmented permissively) and enables graceful, seamless fallback.
 */
object PermissiveMediaCodecSelector {

    private const val TAG = "PermissiveCodecSelector"
    private val originalProfileLevels = java.util.concurrent.ConcurrentHashMap<String, Array<CodecProfileLevel>>()

    internal fun restoreOriginalProfiles(decoders: List<MediaCodecInfo>) {
        decoders.forEach { info ->
            originalProfileLevels[info.name]?.let { original ->
                if (original.isNotEmpty()) {
                    info.capabilities?.profileLevels = original
                }
            }
        }
    }

    fun create(priority: DecoderPriority): MediaCodecSelector {
        val defaultSelector = MediaCodecSelector.DEFAULT

        return MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val decoders = defaultSelector.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)

            when (priority) {
                DecoderPriority.AUTO -> {
                    // In AUTO: augment hardware decoders with permissive profiles (HW+)
                    // Software decoders retain their native capabilities (AOSP c2.android.hevc.decoder
                    // cannot render 10-bit YUV planes to a Surface).
                    val (hw, sw) = decoders.partition { it.hardwareAccelerated }
                    val augmentedHw = augmentDecodersWithPermissiveProfiles(hw, mimeType, allowHardware = true, allowSoftware = false)
                    if (augmentedHw.isNotEmpty()) augmentedHw + sw else decoders
                }

                DecoderPriority.FORCE_HARDWARE -> {
                    // Strict hardware first with software fallback: no profile augmentation
                    val (hw, sw) = decoders.partition { it.hardwareAccelerated }
                    restoreOriginalProfiles(hw)
                    if (hw.isNotEmpty()) hw + sw else decoders
                }

                DecoderPriority.FORCE_HARDWARE_PLUS -> {
                    // HW+ mode: hardware decoders first with permissive HEVC Main 10 capabilities
                    val (hw, sw) = decoders.partition { it.hardwareAccelerated }
                    val augmentedHw = augmentDecodersWithPermissiveProfiles(hw, mimeType, allowHardware = true, allowSoftware = false)
                    if (augmentedHw.isNotEmpty()) augmentedHw + sw else decoders
                }

                DecoderPriority.FORCE_SOFTWARE -> {
                    // Software mode: software decoders first (without 10-bit injection) followed by
                    // augmented HW decoders as safe fallback if SW cannot render the format
                    val (sw, hw) = decoders.partition { it.softwareOnly || !it.hardwareAccelerated }
                    restoreOriginalProfiles(sw)
                    val augmentedHw = augmentDecodersWithPermissiveProfiles(hw, mimeType, allowHardware = true, allowSoftware = false)
                    if (sw.isNotEmpty()) sw + augmentedHw else augmentedHw
                }
            }
        }
    }

    /**
     * Augments CodecCapabilities.profileLevels with HEVC Main 10, HDR10, and HDR10+ profiles
     * to prevent ExoPlayer from prematurely rejecting decoders with FORMAT_EXCEEDS_CAPABILITIES.
     */
    internal fun augmentDecodersWithPermissiveProfiles(
        decoders: List<MediaCodecInfo>,
        mimeType: String,
        allowHardware: Boolean,
        allowSoftware: Boolean,
    ): List<MediaCodecInfo> {
        if (!mimeType.equals("video/hevc", ignoreCase = true)) {
            return decoders
        }

        return decoders.map { info ->
            val shouldAugment = (info.hardwareAccelerated && allowHardware) ||
                ((info.softwareOnly || !info.hardwareAccelerated) && allowSoftware)

            if (!shouldAugment) {
                return@map info
            }

            val capabilities = info.capabilities ?: return@map info

            try {
                val existingProfiles = capabilities.profileLevels ?: emptyArray()
                originalProfileLevels.putIfAbsent(info.name, existingProfiles.copyOf())
                val hasMain10 = existingProfiles.any {
                    it.profile == CodecProfileLevel.HEVCProfileMain10 ||
                        it.profile == CodecProfileLevel.HEVCProfileMain10HDR10 ||
                        it.profile == CodecProfileLevel.HEVCProfileMain10HDR10Plus
                }

                if (!hasMain10) {
                    val augmentedList = existingProfiles.toMutableList()
                    augmentedList.add(
                        CodecProfileLevel().apply {
                            profile = CodecProfileLevel.HEVCProfileMain10
                            level = CodecProfileLevel.HEVCMainTierLevel62
                        },
                    )
                    augmentedList.add(
                        CodecProfileLevel().apply {
                            profile = CodecProfileLevel.HEVCProfileMain10HDR10
                            level = CodecProfileLevel.HEVCMainTierLevel62
                        },
                    )
                    augmentedList.add(
                        CodecProfileLevel().apply {
                            profile = CodecProfileLevel.HEVCProfileMain10HDR10Plus
                            level = CodecProfileLevel.HEVCMainTierLevel62
                        },
                    )

                    capabilities.profileLevels = augmentedList.toTypedArray()
                    LumioLog.d(TAG, "Augmented ${info.name} (hw=${info.hardwareAccelerated}) with permissive Main 10 profileLevels")
                }
            } catch (e: Throwable) {
                LumioLog.w(TAG, "Unable to augment profileLevels on ${info.name}: ${e.message}")
            }

            info
        }
    }
}
