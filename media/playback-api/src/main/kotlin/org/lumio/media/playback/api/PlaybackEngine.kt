package org.lumio.media.playback.api

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.lumio.core.model.playback.PlaybackError
import kotlin.time.Duration

/**
 * Universal abstraction for video/audio playback engines (Media3, libVLC, or Mock for tests).
 * Application layer and ViewModels communicate exclusively through this interface.
 *
 * Implements ADR-001 (Media3 as primary) and ADR-004 (Granular StateFlow streams).
 */
interface PlaybackEngine {
    val state: StateFlow<PlaybackState>
    val tracks: StateFlow<TracksState>
    val position: StateFlow<Duration>
    val duration: StateFlow<Duration>
    val bufferedPosition: StateFlow<Duration>
    val errors: SharedFlow<PlaybackError>

    suspend fun load(uri: String, startPosition: Duration = Duration.ZERO)
    fun play()
    fun pause()
    fun seekTo(position: Duration)

    fun setSpeed(speed: Float)
    fun selectAudioTrack(trackId: String)
    fun selectSubtitleTrack(trackId: String?)
    fun setSubtitleDelay(delayMs: Long)
    fun setAudioDelay(delayMs: Long)

    fun attachVideoOutput(output: Any)
    fun detachVideoOutput()

    fun release()
}
