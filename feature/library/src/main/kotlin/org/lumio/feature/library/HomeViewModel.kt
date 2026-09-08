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
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private data class MediaData(
    val continueWatching: List<org.lumio.core.model.media.MediaItem>,
    val recentlyAdded: List<org.lumio.core.model.media.MediaItem>,
    val folders: List<org.lumio.core.model.media.Folder>,
    val allMedia: List<org.lumio.core.model.media.MediaItem>,
    val positionsMap: Map<String, PlaybackPosition>,
)

private data class PlaybackData(
    val queue: List<org.lumio.core.model.media.MediaItem>,
    val currIndex: Int,
    val isPlaying: Boolean,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine? = null,
) : ViewModel() {

    private val isScanning = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")

    private val queueFlow = playbackEngine?.queue ?: MutableStateFlow(emptyList())
    private val currentIndexFlow = playbackEngine?.currentIndex ?: MutableStateFlow(-1)
    private val isPlayingFlow = playbackEngine?.state?.map { (it as? PlaybackState.Ready)?.isPlaying == true }
        ?: MutableStateFlow(false)

    private val mediaFlow = combine(
        mediaRepository.getContinueWatching(),
        mediaRepository.getRecentlyAdded(),
        mediaRepository.getFolders(),
        mediaRepository.getAllMedia(),
        mediaRepository.getAllPlaybackPositions(),
    ) { continueWatching, recentlyAdded, folders, allMedia, positionsMap ->
        MediaData(continueWatching, recentlyAdded, folders, allMedia, positionsMap)
    }

    private val playbackFlow = combine(
        queueFlow,
        currentIndexFlow,
        isPlayingFlow,
    ) { queue, currIndex, isPlaying ->
        PlaybackData(queue, currIndex, isPlaying)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        mediaFlow,
        playbackFlow,
    ) { media, playback ->
        val hero = media.continueWatching.firstOrNull() ?: media.recentlyAdded.firstOrNull() ?: media.allMedia.firstOrNull()
        val heroPosition = hero?.let { media.positionsMap[it.id] }
        val audio = media.allMedia.filter { it.isAudio }
        val video = media.allMedia.filter { it.isVideo }

        HomeUiState.Success(
            heroItem = hero,
            heroPosition = heroPosition,
            continueWatching = media.continueWatching,
            recentlyAdded = media.recentlyAdded,
            audioTracks = audio,
            videoTracks = video,
            folders = media.folders,
            allVideos = media.allMedia,
            positions = media.positionsMap,
            isScanning = false,
            searchQuery = "",
            upNextQueue = playback.queue,
            currentPlayingIndex = playback.currIndex,
            isPlaying = playback.isPlaying,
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

    fun playQueueIndex(index: Int) {
        playbackEngine?.playQueueIndex(index)
    }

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
