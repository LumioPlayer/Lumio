package org.lumio.media.playback.api

import org.lumio.core.model.playback.PlaybackError

sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Buffering : PlaybackState
    data class Ready(val isPlaying: Boolean) : PlaybackState
    data object Ended : PlaybackState
    data class Error(val error: PlaybackError) : PlaybackState
}
