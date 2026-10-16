package org.lumio.core.model.playback

import kotlinx.serialization.Serializable
import org.lumio.core.model.media.MediaItem
import java.util.Locale

@Serializable
enum class AudioQualityTier {
    HI_RES_LOSSLESS,
    LOSSLESS,
    HIGH_QUALITY,
    STANDARD,
}

@Serializable
data class AudioQualityInfo(
    val tier: AudioQualityTier,
    val badgeText: String,
    val sampleRateFormatted: String?,
    val bitDepthFormatted: String?,
    val formatFormatted: String,
    val bitrateFormatted: String?,
    val channelLayoutFormatted: String?,
    val fullSummary: String,
) {
    val isHiRes: Boolean get() = tier == AudioQualityTier.HI_RES_LOSSLESS
    val isLossless: Boolean get() = tier == AudioQualityTier.HI_RES_LOSSLESS || tier == AudioQualityTier.LOSSLESS
}

object AudioQualityResolver {

    private val LOSSLESS_EXTENSIONS = setOf("flac", "wav", "alac", "aiff", "aif", "ape", "dsd", "dsf", "dff")
    private val LOSSLESS_CODECS = setOf("flac", "alac", "pcm", "raw", "wav", "dsd", "ape")

    fun resolve(mediaItem: MediaItem?, trackInfo: TrackInfo?): AudioQualityInfo {
        val path = mediaItem?.path.orEmpty()
        val extension = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mimeType = mediaItem?.mimeType.orEmpty().lowercase(Locale.ROOT)
        val itemAudioCodec = mediaItem?.audioCodec.orEmpty().lowercase(Locale.ROOT)
        val trackCodec = trackInfo?.codec.orEmpty().lowercase(Locale.ROOT)

        val format = when {
            extension == "flac" || trackCodec.contains("flac") || mimeType.contains("flac") || itemAudioCodec.contains("flac") -> "FLAC"
            extension == "dsf" || extension == "dsd" || extension == "dff" || trackCodec.contains("dsd") -> "DSD"
            extension == "alac" || trackCodec.contains("alac") || mimeType.contains("alac") -> "ALAC"
            extension == "wav" || trackCodec.contains("wav") || trackCodec.contains("raw") || mimeType.contains("wav") -> "WAV"
            extension == "aiff" || extension == "aif" -> "AIFF"
            extension == "ape" -> "Monkey's Audio"
            extension == "opus" || trackCodec.contains("opus") || mimeType.contains("opus") -> "Opus"
            extension == "ogg" || trackCodec.contains("vorbis") -> "Vorbis"
            extension == "m4a" || extension == "aac" || trackCodec.contains("mp4a") || trackCodec.contains("aac") -> "AAC"
            extension == "mp3" || trackCodec.contains("mp3") || trackCodec.contains("mpeg") -> "MP3"
            trackCodec.contains("true-hd") || trackCodec.contains("truehd") -> "TrueHD"
            trackCodec.contains("eac3") -> "E-AC-3"
            trackCodec.contains("ac3") -> "AC-3"
            trackCodec.contains("dts") -> "DTS"
            mediaItem?.container != null -> mediaItem.container!!.uppercase(Locale.ROOT)
            else -> "Audio"
        }

        val isInherentlyLossless = LOSSLESS_EXTENSIONS.contains(extension) ||
            LOSSLESS_CODECS.any { trackCodec.contains(it) || itemAudioCodec.contains(it) || mimeType.contains(it) }

        val sampleRate = trackInfo?.sampleRate?.takeIf { it > 0 }
        val bitrate = (trackInfo?.bitrate?.takeIf { it > 0 } ?: mediaItem?.bitrate?.takeIf { it > 0 })

        val sampleRateFormatted = sampleRate?.let { rate ->
            if (rate % 1000 == 0) {
                "${rate / 1000} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", rate / 1000.0)
            }
        }

        val bitrateFormatted = bitrate?.let { bits ->
            if (bits >= 1_000_000) {
                String.format(Locale.US, "%.1f Mbps", bits / 1_000_000.0)
            } else {
                "${bits / 1000} kbps"
            }
        }

        val channelLayoutFormatted = when (trackInfo?.channels) {
            1 -> "Mono"
            2 -> "Stereo"
            6 -> "5.1 Surround"
            8 -> "7.1 Surround"
            null -> null
            else -> "${trackInfo.channels} Channels"
        }

        val bitDepthFormatted = when {
            format == "DSD" -> "1-bit"
            isInherentlyLossless && sampleRate != null && bitrate != null && (trackInfo?.channels ?: 2) > 0 -> {
                val channels = trackInfo?.channels ?: 2
                val bits = bitrate / (sampleRate.toLong() * channels)
                when (bits.toInt()) {
                    in 23..25 -> "24-bit"
                    in 31..33 -> "32-bit"
                    in 15..17 -> "16-bit"
                    else -> if (bits > 20) "24-bit" else null
                }
            }
            path.contains("24bit", ignoreCase = true) || path.contains("24-bit", ignoreCase = true) -> "24-bit"
            path.contains("32bit", ignoreCase = true) || path.contains("32-bit", ignoreCase = true) -> "32-bit"
            else -> null
        }

        val isHiRes = isInherentlyLossless && (
            (sampleRate != null && sampleRate >= 88200) ||
                format == "DSD" ||
                bitDepthFormatted == "24-bit" ||
                bitDepthFormatted == "32-bit" ||
                (sampleRate != null && sampleRate >= 48000 && (bitrate ?: 0L) >= 2_000_000L)
        )

        val tier = when {
            isHiRes -> AudioQualityTier.HI_RES_LOSSLESS
            isInherentlyLossless -> AudioQualityTier.LOSSLESS
            (bitrate ?: 0L) >= 256_000L || (format == "Opus" && (bitrate ?: 0L) >= 160_000L) -> AudioQualityTier.HIGH_QUALITY
            else -> AudioQualityTier.STANDARD
        }

        val badgeText = when (tier) {
            AudioQualityTier.HI_RES_LOSSLESS -> "Hi-Res Lossless"
            AudioQualityTier.LOSSLESS -> "Lossless"
            AudioQualityTier.HIGH_QUALITY -> if (format != "Audio") format else "High Quality"
            AudioQualityTier.STANDARD -> if (format != "Audio") format else "Standard"
        }

        val summaryParts = mutableListOf<String>()
        when (tier) {
            AudioQualityTier.HI_RES_LOSSLESS, AudioQualityTier.LOSSLESS -> {
                summaryParts.add(badgeText)
                if (sampleRateFormatted != null) summaryParts.add(sampleRateFormatted)
                if (format != "Audio" && format != "Lossless") summaryParts.add(format)
            }
            AudioQualityTier.HIGH_QUALITY, AudioQualityTier.STANDARD -> {
                if (format != "Audio") {
                    summaryParts.add(format)
                }
                if (bitrateFormatted != null) {
                    summaryParts.add(bitrateFormatted)
                } else if (sampleRateFormatted != null) {
                    summaryParts.add(sampleRateFormatted)
                }
            }
        }

        val fullSummary = if (summaryParts.isNotEmpty()) summaryParts.joinToString(" • ") else badgeText

        return AudioQualityInfo(
            tier = tier,
            badgeText = badgeText,
            sampleRateFormatted = sampleRateFormatted,
            bitDepthFormatted = bitDepthFormatted,
            formatFormatted = format,
            bitrateFormatted = bitrateFormatted,
            channelLayoutFormatted = channelLayoutFormatted,
            fullSummary = fullSummary,
        )
    }
}
