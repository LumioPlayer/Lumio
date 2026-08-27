package org.lumio.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        mediaRepository.getContinueWatching(),
        mediaRepository.getRecentlyAdded(),
        mediaRepository.getFolders(),
        mediaRepository.getAllMedia(),
    ) { continueWatching, recentlyAdded, folders, allMedia ->
        val hero = continueWatching.firstOrNull() ?: recentlyAdded.firstOrNull()
        HomeUiState.Success(
            heroItem = hero,
            heroPosition = null,
            continueWatching = continueWatching,
            recentlyAdded = recentlyAdded,
            folders = folders,
            allVideos = allMedia,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState.Loading,
    )

    init {
        rescan()
    }

    fun rescan() {
        viewModelScope.launch {
            mediaRepository.rescanMedia()
        }
    }
}
