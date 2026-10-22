package org.lumio.core.model.playback

import kotlinx.serialization.Serializable

@Serializable
enum class TrackType {
    VIDEO,
    AUDIO,
    SUBTITLE,
}

@Serializable
data class TrackInfo(
    val id: String,
    val type: TrackType,
    val language: String? = null,
    val label: String? = null,
    val codec: String? = null,
    val channels: Int? = null,
    val sampleRate: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val frameRate: Float? = null,
    val bitrate: Long? = null,
    val isForced: Boolean = false,
    val isDefault: Boolean = false,
    val isExternal: Boolean = false,
) {
    val formatLabel: String?
        get() = when {
            codec?.contains("subrip", ignoreCase = true) == true || codec?.contains("srt", ignoreCase = true) == true -> "SRT"
            codec?.contains("vtt", ignoreCase = true) == true -> "VTT"
            codec?.contains("ssa", ignoreCase = true) == true || codec?.contains("ass", ignoreCase = true) == true -> "ASS"
            codec?.contains("pgs", ignoreCase = true) == true -> "PGS"
            codec?.contains("dvb", ignoreCase = true) == true -> "DVB"
            codec?.contains("ttml", ignoreCase = true) == true -> "TTML"
            codec?.contains("tx3g", ignoreCase = true) == true -> "TX3G"
            else -> null
        }

    val isBitmap: Boolean
        get() = codec?.let { c ->
            c.contains("pgs", ignoreCase = true) ||
            c.contains("vobsub", ignoreCase = true) ||
            c.contains("dvb", ignoreCase = true)
        } == true

    val displayTitle: String
        get() = when {
            !label.isNullOrBlank() -> label
            !language.isNullOrBlank() -> language.uppercase()
            else -> "Track $id"
        }
}
