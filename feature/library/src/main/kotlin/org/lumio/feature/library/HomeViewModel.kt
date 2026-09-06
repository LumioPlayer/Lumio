package org.lumio.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val isScanning = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> = combine(
        mediaRepository.getContinueWatching(),
        mediaRepository.getRecentlyAdded(),
        mediaRepository.getFolders(),
        mediaRepository.getAllMedia(),
        mediaRepository.getAllPlaybackPositions(),
    ) { continueWatching, recentlyAdded, folders, allMedia, positionsMap ->
        val hero = continueWatching.firstOrNull() ?: recentlyAdded.firstOrNull() ?: allMedia.firstOrNull()
        val heroPosition = hero?.let { positionsMap[it.id] }
        val audio = allMedia.filter { it.isAudio }
        val video = allMedia.filter { it.isVideo }

        HomeUiState.Success(
            heroItem = hero,
            heroPosition = heroPosition,
            continueWatching = continueWatching,
            recentlyAdded = recentlyAdded,
            audioTracks = audio,
            videoTracks = video,
            folders = folders,
            allVideos = allMedia,
            positions = positionsMap,
            isScanning = false,
            searchQuery = "",
        )
    }.combine(searchQuery) { state, query ->
        if (query.isBlank()) {
            state.copy(searchQuery = "")
        } else {
            val filtered = state.allVideos.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist?.contains(query, ignoreCase = true) == true
            }
            state.copy(allVideos = filtered, searchQuery = query)
        }
    }.combine(isScanning) { state, scanning ->
        state.copy(isScanning = scanning)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HomeUiState.Loading,
    )

    init {
        rescan()
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun rescan() {
        viewModelScope.launch {
            isScanning.value = true
            try {
                mediaRepository.rescanMedia()
            } catch (e: Exception) {
                // Handled gracefully
            } finally {
                isScanning.value = false
            }
        }
    }
}
