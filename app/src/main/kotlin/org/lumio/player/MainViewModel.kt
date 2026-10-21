package org.lumio.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.model.media.MediaItem
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import javax.inject.Inject
import kotlin.time.Duration

@HiltViewModel
class MainViewModel @Inject constructor(
    val playbackEngine: PlaybackEngine,
    val userDataRepository: org.lumio.data.repository.UserDataRepository,
) : ViewModel() {

    val currentMedia: StateFlow<MediaItem?> = playbackEngine.currentMedia

    val isPlaying: StateFlow<Boolean> = playbackEngine.state.map { state ->
        (state as? PlaybackState.Ready)?.isPlaying == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val position: StateFlow<Duration> = playbackEngine.position
    val duration: StateFlow<Duration> = playbackEngine.duration
    val queue: StateFlow<List<MediaItem>> = playbackEngine.queue
    val currentIndex: StateFlow<Int> = playbackEngine.currentIndex

    val isOnboardingCompleted: StateFlow<Boolean?> = userDataRepository.userPreferences
        .map { it.isOnboardingCompleted }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null,
        )

    val userPreferences: StateFlow<org.lumio.data.datastore.model.UserPreferences> = userDataRepository.userPreferences
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            userDataRepository.getCachedPreferences(),
        )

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

    fun playPrevious() {
        playbackEngine.playPrevious()
    }

    fun playQueueIndex(index: Int) {
        playbackEngine.playQueueIndex(index)
    }

    fun dismissMedia() {
        playbackEngine.stop()
    }

    fun seekTo(position: Duration) {
        playbackEngine.seekTo(position)
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            val cached = userDataRepository.getCachedPreferences()
            if (cached.profile.username.isBlank()) {
                userDataRepository.updateProfile("Lumio User", "avatar_1")
            }
            userDataRepository.setOnboardingCompleted(true)
        }
    }
}
