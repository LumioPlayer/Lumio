package org.lumio.core.model.playback

import kotlinx.serialization.Serializable

@Serializable
data class PlaybackPosition(
    val mediaItemId: String,
    val positionMs: Long,
    val durationMs: Long,
    val playbackSpeed: Float = 1.0f,
    val audioTrackId: String? = null,
    val subtitleTrackId: String? = null,
    val subtitleDelayMs: Long = 0L,
    val audioDelayMs: Long = 0L,
    val zoomMode: String? = null,
    val updatedAt: Long = 0L,
) {
    val progressPercentage: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()) * 100f else 0f

    val isContinueWatching: Boolean
        get() = durationMs > 0 && progressPercentage in 5.0f..95.0f
}
