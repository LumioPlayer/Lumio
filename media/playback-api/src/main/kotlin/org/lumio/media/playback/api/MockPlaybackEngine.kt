package org.lumio.media.playback.api

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lumio.core.model.playback.PlaybackError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-memory test implementation of [PlaybackEngine] for fast, hermetic JVM unit testing.
 */
class MockPlaybackEngine : PlaybackEngine {

    val mutableState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val state: StateFlow<PlaybackState> = mutableState.asStateFlow()

    val mutableTracks = MutableStateFlow(TracksState())
    override val tracks: StateFlow<TracksState> = mutableTracks.asStateFlow()

    val mutablePosition = MutableStateFlow(Duration.ZERO)
    override val position: StateFlow<Duration> = mutablePosition.asStateFlow()

    val mutableDuration = MutableStateFlow(Duration.ZERO)
    override val duration: StateFlow<Duration> = mutableDuration.asStateFlow()

    val mutableBufferedPosition = MutableStateFlow(Duration.ZERO)
    override val bufferedPosition: StateFlow<Duration> = mutableBufferedPosition.asStateFlow()

    val mutableErrors = MutableSharedFlow<PlaybackError>()
    override val errors: SharedFlow<PlaybackError> = mutableErrors.asSharedFlow()

    var lastLoadedUri: String? = null
        private set
    var playbackSpeed: Float = 1.0f
        private set
    var audioDelayMs: Long = 0L
        private set
    var subtitleDelayMs: Long = 0L
        private set
    var isReleased: Boolean = false
        private set

    override suspend fun load(uri: String, startPosition: Duration) {
        lastLoadedUri = uri
        mutablePosition.value = startPosition
        mutableState.value = PlaybackState.Buffering
    }

    override fun play() {
        mutableState.value = PlaybackState.Ready(isPlaying = true)
    }

    override fun pause() {
        mutableState.value = PlaybackState.Ready(isPlaying = false)
    }

    override fun seekTo(position: Duration) {
        mutablePosition.value = position
    }

    override fun setSpeed(speed: Float) {
        playbackSpeed = speed
    }

    override fun selectAudioTrack(trackId: String) {
        mutableTracks.value = mutableTracks.value.copy(selectedAudioTrackId = trackId)
    }

    override fun selectSubtitleTrack(trackId: String?) {
        mutableTracks.value = mutableTracks.value.copy(selectedSubtitleTrackId = trackId)
    }

    override fun setSubtitleDelay(delayMs: Long) {
        subtitleDelayMs = delayMs
    }

    override fun setAudioDelay(delayMs: Long) {
        audioDelayMs = delayMs
    }

    var attachedOutput: Any? = null
        private set

    override fun attachVideoOutput(output: Any) {
        attachedOutput = output
    }

    override fun detachVideoOutput() {
        attachedOutput = null
    }

    override fun release() {
        isReleased = true
        attachedOutput = null
        mutableState.value = PlaybackState.Idle
    }

    // Helper functions for test manipulation
    fun simulateReady(duration: Duration = 120_000.milliseconds) {
        mutableDuration.value = duration
        mutableState.value = PlaybackState.Ready(isPlaying = true)
    }

    fun simulatePositionTick(currentPosition: Duration) {
        mutablePosition.value = currentPosition
    }

    suspend fun simulateError(error: PlaybackError) {
        mutableState.value = PlaybackState.Error(error)
        mutableErrors.emit(error)
    }
}
