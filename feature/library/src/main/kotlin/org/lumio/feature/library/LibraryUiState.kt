package org.lumio.feature.library

import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Success(
        val heroItem: MediaItem? = null,
        val heroPosition: PlaybackPosition? = null,
        val continueWatching: List<MediaItem> = emptyList(),
        val recentlyAdded: List<MediaItem> = emptyList(),
        val audioTracks: List<MediaItem> = emptyList(),
        val videoTracks: List<MediaItem> = emptyList(),
        val folders: List<Folder> = emptyList(),
        val allVideos: List<MediaItem> = emptyList(),
        val positions: Map<String, PlaybackPosition> = emptyMap(),
        val isScanning: Boolean = false,
        val searchQuery: String = "",
        val upNextQueue: List<MediaItem> = emptyList(),
        val currentPlayingIndex: Int = -1,
        val isPlaying: Boolean = false,
    ) : HomeUiState

    data class Error(val message: String) : HomeUiState
}

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Success(
        val items: List<MediaItem> = emptyList(),
        val selectedCategory: String = "All",
        val categories: List<String> = listOf("All", "Videos", "Audio", "Movies", "Shows", "Shorts", "Folders"),
        val folders: List<Folder> = emptyList(),
        val positions: Map<String, PlaybackPosition> = emptyMap(),
    ) : LibraryUiState

    data class Error(val message: String) : LibraryUiState
}
