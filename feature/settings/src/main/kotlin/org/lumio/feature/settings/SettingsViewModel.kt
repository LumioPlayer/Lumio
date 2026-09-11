package org.lumio.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userDataRepository.userPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences(),
    )

    private val _isRescanning = MutableStateFlow(false)
    val isRescanning: StateFlow<Boolean> = _isRescanning.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    fun dismissFeedback() {
        _actionFeedback.value = null
    }

    fun setTheme(theme: ThemeConfig) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDynamicColor(enabled)
        }
    }

    fun setDecoderPriority(priority: DecoderPriority) {
        viewModelScope.launch {
            userDataRepository.setDecoderPriority(priority)
        }
    }

    fun setEnginePreference(preference: org.lumio.core.model.playback.EnginePreference) {
        viewModelScope.launch {
            userDataRepository.setEnginePreference(preference)
        }
    }

    fun setDebugOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDebugOverlayEnabled(enabled)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        viewModelScope.launch {
            userDataRepository.setPlaybackSpeed(speed)
        }
    }

    fun setDefaultAspectRatio(aspectRatio: String) {
        viewModelScope.launch {
            userDataRepository.setDefaultAspectRatio(aspectRatio)
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        viewModelScope.launch {
            userDataRepository.setSleepTimerMinutes(minutes)
        }
    }

    fun setDoubleTapSeekSeconds(seconds: Int) {
        viewModelScope.launch {
            userDataRepository.setDoubleTapSeekSeconds(seconds)
        }
    }

    fun setEdgeGesturesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setEdgeGesturesEnabled(enabled)
        }
    }

    fun setBrightnessGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setBrightnessGestureEnabled(enabled)
        }
    }

    fun setVolumeGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setVolumeGestureEnabled(enabled)
        }
    }

    fun setSeekGestureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setSeekGestureEnabled(enabled)
        }
    }

    fun setSubtitleFontSize(sizeSp: Int) {
        viewModelScope.launch {
            userDataRepository.setSubtitleFontSize(sizeSp)
        }
    }

    fun setSubtitleEncoding(encoding: String) {
        viewModelScope.launch {
            userDataRepository.setSubtitleEncoding(encoding)
        }
    }

    fun setVolumeBoostLimit(limit: Int) {
        viewModelScope.launch {
            userDataRepository.setVolumeBoostLimit(limit)
        }
    }

    fun setDefaultAudioDelayMs(delayMs: Long) {
        viewModelScope.launch {
            userDataRepository.setDefaultAudioDelayMs(delayMs)
        }
    }

    fun setAudioNormalization(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setAudioNormalization(enabled)
        }
    }

    fun setViewMode(viewMode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(viewMode)
        }
    }

    fun setWatchHistoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setWatchHistoryEnabled(enabled)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            mediaRepository.clearWatchHistory()
            _actionFeedback.value = "Watch history cleared"
        }
    }

    fun rescanMedia() {
        viewModelScope.launch {
            _isRescanning.value = true
            try {
                mediaRepository.rescanMedia()
                _actionFeedback.value = "Media library scan completed"
            } catch (e: Exception) {
                _actionFeedback.value = "Failed to rescan: ${e.message}"
            } finally {
                _isRescanning.value = false
            }
        }
    }
}
