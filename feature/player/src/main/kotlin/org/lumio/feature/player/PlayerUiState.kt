package org.lumio.feature.player

import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackError
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState
import kotlin.time.Duration

enum class VideoResizeMode {
    FIT,
    FILL,
    ZOOM,
    STRETCH,
}

enum class ActiveSheet {
    NONE,
    AUDIO_TRACKS,
    SUBTITLE_TRACKS,
    SPEED,
    SLEEP_TIMER,
    MEDIA_INFO,
}

data class PlayerUiState(
    val mediaItem: MediaItem? = null,
    val playbackState: PlaybackState = PlaybackState.Idle,
    val tracksState: TracksState = TracksState(),
    val currentPosition: Duration = Duration.ZERO,
    val duration: Duration = Duration.ZERO,
    val bufferedPosition: Duration = Duration.ZERO,
    val playbackSpeed: Float = 1.0f,
    val isControlsVisible: Boolean = true,
    val isLocked: Boolean = false,
    val resizeMode: VideoResizeMode = VideoResizeMode.FIT,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val error: PlaybackError? = null,
    val brightnessPercent: Float? = null,
    val volumePercent: Float? = null,
    val seekPreviewPosition: Duration? = null,
) {
    val isPlaying: Boolean
        get() = (playbackState as? PlaybackState.Ready)?.isPlaying == true

    val isBuffering: Boolean
        get() = playbackState is PlaybackState.Buffering
}
