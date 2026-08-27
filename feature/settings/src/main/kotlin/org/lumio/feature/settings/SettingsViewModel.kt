package org.lumio.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    val userPreferences: StateFlow<UserPreferences> = userDataRepository.userPreferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences(),
    )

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

    fun setDebugOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            userDataRepository.setDebugOverlayEnabled(enabled)
        }
    }
}
