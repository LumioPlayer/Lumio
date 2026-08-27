package org.lumio.core.model.playback

import kotlinx.serialization.Serializable

@Serializable
sealed interface PlaybackError {
    @Serializable
    data object FileNotFound : PlaybackError

    @Serializable
    data class UnsupportedFormat(
        val mimeType: String? = null,
        val codec: String? = null,
    ) : PlaybackError

    @Serializable
    data class DecoderFailure(
        val decoderName: String,
        val isHardware: Boolean,
    ) : PlaybackError

    @Serializable
    data class NetworkFailure(
        val httpCode: Int? = null,
        val message: String,
    ) : PlaybackError

    @Serializable
    data object PermissionDenied : PlaybackError

    @Serializable
    data class Unknown(
        val message: String,
    ) : PlaybackError
}
