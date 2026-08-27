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
) {
    val displayTitle: String
        get() = when {
            !label.isNullOrBlank() -> label
            !language.isNullOrBlank() -> language.uppercase()
            else -> "Track $id"
        }
}
