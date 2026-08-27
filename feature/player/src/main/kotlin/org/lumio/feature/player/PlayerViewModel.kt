package org.lumio.feature.player

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val CONTROLS_TIMEOUT_MS = 4000L
private const val POSITION_SAVE_INTERVAL_MS = 5000L

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackEngine: PlaybackEngine,
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controlsHideJob: Job? = null
    private var periodicSaveJob: Job? = null
    private var currentMediaItem: MediaItem? = null

    init {
        // Collect engine state streams
        viewModelScope.launch {
            playbackEngine.state.collect { state ->
                _uiState.update { it.copy(playbackState = state) }
                if (state is PlaybackState.Ready && state.isPlaying) {
                    scheduleControlsHide()
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.tracks.collect { tracks ->
                _uiState.update { it.copy(tracksState = tracks) }
            }
        }

        viewModelScope.launch {
            playbackEngine.position.collect { pos ->
                _uiState.update { it.copy(currentPosition = pos) }
            }
        }

        viewModelScope.launch {
            playbackEngine.duration.collect { dur ->
                _uiState.update { it.copy(duration = dur) }
            }
        }

        viewModelScope.launch {
            playbackEngine.bufferedPosition.collect { buf ->
                _uiState.update { it.copy(bufferedPosition = buf) }
            }
        }

        viewModelScope.launch {
            playbackEngine.errors.collect { err ->
                _uiState.update { it.copy(error = err) }
            }
        }

        startPeriodicPositionSaver()
    }

    fun loadMedia(mediaItemId: String) {
        viewModelScope.launch {
            val item = mediaRepository.getMediaItem(mediaItemId).first()
            if (item != null) {
                currentMediaItem = item
                val savedPos = mediaRepository.getPlaybackPosition(mediaItemId).first()
                val startPos = savedPos?.positionMs?.milliseconds ?: Duration.ZERO

                _uiState.update { it.copy(mediaItem = item) }
                playbackEngine.load(item.id, startPosition = startPos)
                playbackEngine.play()
            }
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            playbackEngine.pause()
            cancelControlsHide()
        } else {
            playbackEngine.play()
            scheduleControlsHide()
        }
    }

    fun seekTo(position: Duration) {
        playbackEngine.seekTo(position)
        scheduleControlsHide()
    }

    fun seekBy(delta: Duration) {
        val newPos = (_uiState.value.currentPosition + delta).coerceIn(Duration.ZERO, _uiState.value.duration)
        seekTo(newPos)
    }

    fun setSpeed(speed: Float) {
        playbackEngine.setSpeed(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun selectAudioTrack(trackId: String) {
        playbackEngine.selectAudioTrack(trackId)
    }

    fun selectSubtitleTrack(trackId: String?) {
        playbackEngine.selectSubtitleTrack(trackId)
    }

    fun toggleControlsVisibility() {
        if (_uiState.value.isLocked) return
        val newVisibility = !_uiState.value.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = newVisibility) }
        if (newVisibility && _uiState.value.isPlaying) {
            scheduleControlsHide()
        } else {
            cancelControlsHide()
        }
    }

    fun toggleLock() {
        val newLocked = !_uiState.value.isLocked
        _uiState.update { it.copy(isLocked = newLocked, isControlsVisible = !newLocked) }
    }

    fun setResizeMode(mode: VideoResizeMode) {
        _uiState.update { it.copy(resizeMode = mode) }
    }

    fun showSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
        cancelControlsHide()
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
        if (_uiState.value.isPlaying) scheduleControlsHide()
    }

    fun onBrightnessChanged(percent: Float?) {
        _uiState.update { it.copy(brightnessPercent = percent) }
    }

    fun onVolumeChanged(percent: Float?) {
        _uiState.update { it.copy(volumePercent = percent) }
    }

    fun onSeekPreview(position: Duration?) {
        _uiState.update { it.copy(seekPreviewPosition = position) }
    }

    private fun scheduleControlsHide() {
        cancelControlsHide()
        controlsHideJob = viewModelScope.launch {
            delay(CONTROLS_TIMEOUT_MS)
            _uiState.update { it.copy(isControlsVisible = false) }
        }
    }

    private fun cancelControlsHide() {
        controlsHideJob?.cancel()
        controlsHideJob = null
    }

    private fun startPeriodicPositionSaver() {
        periodicSaveJob?.cancel()
        periodicSaveJob = viewModelScope.launch {
            while (isActive) {
                delay(POSITION_SAVE_INTERVAL_MS)
                saveCurrentPosition()
            }
        }
    }

    private suspend fun saveCurrentPosition() {
        val item = currentMediaItem ?: return
        val pos = _uiState.value.currentPosition
        val dur = _uiState.value.duration
        if (dur > Duration.ZERO) {
            mediaRepository.savePlaybackPosition(
                PlaybackPosition(
                    mediaItemId = item.id,
                    positionMs = pos.inWholeMilliseconds,
                    durationMs = dur.inWholeMilliseconds,
                    playbackSpeed = _uiState.value.playbackSpeed,
                ),
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            saveCurrentPosition()
            playbackEngine.release()
        }
    }
}
