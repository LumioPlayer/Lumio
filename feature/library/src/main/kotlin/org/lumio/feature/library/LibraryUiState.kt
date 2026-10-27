package org.lumio.feature.library

import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

sealed interface LibraryUiState {
    data object Loading : LibraryUiState

    data class Success(
        val items: List<MediaItem> = emptyList(),
        val selectedCategory: String = "All",
        val categories: List<String> = listOf("All", "Videos", "Audio", "Movies", "Shows", "Shorts", "Files"),
        val folders: List<Folder> = emptyList(),
        val positions: Map<String, PlaybackPosition> = emptyMap(),
    ) : LibraryUiState

    data class Error(val message: String) : LibraryUiState
}
