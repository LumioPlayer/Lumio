package org.lumio.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.repository.UserDataRepository
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    val currentTheme: StateFlow<ThemeConfig> = userDataRepository.userPreferences
        .map { it.appearance.theme }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeConfig.BLACK,
        )

    fun selectTheme(theme: ThemeConfig) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
        }
    }

    fun completeOnboarding(theme: ThemeConfig = currentTheme.value) {
        viewModelScope.launch {
            userDataRepository.setTheme(theme)
            userDataRepository.setOnboardingCompleted(true)
        }
    }
}
