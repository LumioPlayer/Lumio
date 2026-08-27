package org.lumio.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.lumio.core.model.playback.PlaybackPosition

@Entity(
    tableName = "playback_positions",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaItemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["updatedAt"]),
    ],
)
data class PlaybackPositionEntity(
    @PrimaryKey val mediaItemId: String,
    val positionMs: Long,
    val durationMs: Long,
    val playbackSpeed: Float = 1.0f,
    val audioTrackId: String? = null,
    val subtitleTrackId: String? = null,
    val subtitleDelayMs: Long = 0L,
    val audioDelayMs: Long = 0L,
    val zoomMode: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

fun PlaybackPositionEntity.asExternalModel(): PlaybackPosition = PlaybackPosition(
    mediaItemId = mediaItemId,
    positionMs = positionMs,
    durationMs = durationMs,
    playbackSpeed = playbackSpeed,
    audioTrackId = audioTrackId,
    subtitleTrackId = subtitleTrackId,
    subtitleDelayMs = subtitleDelayMs,
    audioDelayMs = audioDelayMs,
    zoomMode = zoomMode,
    updatedAt = updatedAt,
)

fun PlaybackPosition.asEntity(): PlaybackPositionEntity = PlaybackPositionEntity(
    mediaItemId = mediaItemId,
    positionMs = positionMs,
    durationMs = durationMs,
    playbackSpeed = playbackSpeed,
    audioTrackId = audioTrackId,
    subtitleTrackId = subtitleTrackId,
    subtitleDelayMs = subtitleDelayMs,
    audioDelayMs = audioDelayMs,
    zoomMode = zoomMode,
    updatedAt = updatedAt,
)
