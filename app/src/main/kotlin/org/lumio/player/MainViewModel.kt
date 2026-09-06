package org.lumio.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.lumio.core.model.media.MediaItem
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import javax.inject.Inject
import kotlin.time.Duration

@HiltViewModel
class MainViewModel @Inject constructor(
    val playbackEngine: PlaybackEngine,
) : ViewModel() {

    val currentMedia: StateFlow<MediaItem?> = playbackEngine.currentMedia

    val isPlaying: StateFlow<Boolean> = playbackEngine.state.map { state ->
        (state as? PlaybackState.Ready)?.isPlaying == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val position: StateFlow<Duration> = playbackEngine.position
    val duration: StateFlow<Duration> = playbackEngine.duration

    fun togglePlayPause() {
        if (isPlaying.value) {
            playbackEngine.pause()
        } else {
            playbackEngine.play()
        }
    }

    fun playNext() {
        playbackEngine.playNext()
    }
}
