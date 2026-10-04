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
    val audioTracks: List<org.lumio.core.model.media.MediaItem>,
    val videoTracks: List<org.lumio.core.model.media.MediaItem>,
    val folders: List<org.lumio.core.model.media.Folder>,
    val allMedia: List<org.lumio.core.model.media.MediaItem>,
    val positionsMap: Map<String, PlaybackPosition>,
)

private data class CatalogData(
    val continueWatching: List<org.lumio.core.model.media.MediaItem>,
    val recentlyAdded: List<org.lumio.core.model.media.MediaItem>,
    val audioTracks: List<org.lumio.core.model.media.MediaItem>,
    val videoTracks: List<org.lumio.core.model.media.MediaItem>,
    val folders: List<org.lumio.core.model.media.Folder>,
    val allMedia: List<org.lumio.core.model.media.MediaItem>,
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

    private val catalogFlow = combine(
        mediaRepository.getContinueWatching(),
        mediaRepository.getRecentlyAdded(),
        mediaRepository.getFolders(),
        mediaRepository.getAllMedia(),
    ) { continueWatching, recentlyAdded, folders, allMedia ->
        val audio = allMedia.filter { it.isAudio }
        val video = allMedia.filter { it.isVideo }
        val itemsByFolderId = allMedia.groupBy { it.folderId }
        val enrichedFolders = folders.map { folder ->
            val directItems = itemsByFolderId[folder.id] ?: emptyList()
            val previews = if (directItems.isNotEmpty()) {
                directItems.take(3).map { it.uri.ifBlank { it.path } }
            } else {
                allMedia.asSequence()
                    .filter { it.path.isNotBlank() && it.path.startsWith(folder.path) }
                    .take(3)
                    .map { it.uri.ifBlank { it.path } }
                    .toList()
            }
            folder.copy(previewUris = previews)
        }
        CatalogData(
            continueWatching = continueWatching,
            recentlyAdded = recentlyAdded,
            audioTracks = audio,
            videoTracks = video,
            folders = enrichedFolders,
            allMedia = allMedia,
        )
    }

    private val mediaFlow = combine(
        catalogFlow,
        mediaRepository.getAllPlaybackPositions(),
    ) { catalog, positionsMap ->
        MediaData(
            continueWatching = catalog.continueWatching,
            recentlyAdded = catalog.recentlyAdded,
            audioTracks = catalog.audioTracks,
            videoTracks = catalog.videoTracks,
            folders = catalog.folders,
            allMedia = catalog.allMedia,
            positionsMap = positionsMap,
        )
    }

    private val playbackFlow = combine(
        queueFlow,
        currentIndexFlow,
        isPlayingFlow,
    ) { queue, currIndex, isPlaying ->
        PlaybackData(queue, currIndex, isPlaying)
    }

    private val dismissedContinueIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<HomeUiState> = combine(
        mediaFlow,
        playbackFlow,
        isScanning,
        dismissedContinueIds,
    ) { media, playback, scanning, dismissedIds ->
        val activeContinue = media.continueWatching.filter { it.id !in dismissedIds }
        val hero = activeContinue.firstOrNull()
        val heroPosition = hero?.let { media.positionsMap[it.id] }

        HomeUiState.Success(
            heroItem = hero,
            heroPosition = heroPosition,
            continueWatching = activeContinue,
            recentlyAdded = media.recentlyAdded,
            audioTracks = media.audioTracks,
            videoTracks = media.videoTracks,
            folders = media.folders,
            allVideos = media.allMedia,
            positions = media.positionsMap,
            isScanning = scanning,
            searchQuery = "",
            upNextQueue = playback.queue,
            currentPlayingIndex = playback.currIndex,
            isPlaying = playback.isPlaying,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = run {
            val cached = mediaRepository.getCachedMedia()
            if (cached.isNotEmpty()) {
                val audio = cached.filter { it.isAudio }
                val video = cached.filter { it.isVideo }
                HomeUiState.Success(
                    heroItem = null,
                    heroPosition = null,
                    continueWatching = emptyList(),
                    recentlyAdded = cached.take(10),
                    audioTracks = audio,
                    videoTracks = video,
                    folders = emptyList(),
                    allVideos = cached,
                    positions = emptyMap(),
                    isScanning = false,
                    searchQuery = "",
                    upNextQueue = emptyList(),
                    currentPlayingIndex = -1,
                    isPlaying = false,
                )
            } else {
                HomeUiState.Loading
            }
        },
    )

    fun dismissContinueWatching(mediaItem: org.lumio.core.model.media.MediaItem) {
        dismissedContinueIds.value = dismissedContinueIds.value + mediaItem.id
        viewModelScope.launch {
            mediaRepository.clearPlaybackPosition(mediaItem.id)
        }
    }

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

    fun deleteMediaItem(
        item: org.lumio.core.model.media.MediaItem,
        context: android.content.Context,
        onConsentRequired: (androidx.activity.result.IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            if (playbackEngine?.currentMedia?.value?.id == item.id) {
                playbackEngine.stop()
            }
            when (val res = org.lumio.core.platform.storage.FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                is org.lumio.core.platform.storage.DeletionResult.Success -> {
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
                is org.lumio.core.platform.storage.DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is org.lumio.core.platform.storage.DeletionResult.Error -> {
                    android.widget.Toast.makeText(context, "Could not delete: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItem(itemId)
        }
    }

    fun moveToTrash(item: org.lumio.core.model.media.MediaItem) {
        viewModelScope.launch {
            if (playbackEngine?.currentMedia?.value?.id == item.id) {
                playbackEngine.stop()
            }
            mediaRepository.moveToTrash(item.id)
        }
    }

    val playlists: StateFlow<List<org.lumio.core.model.playlist.Playlist>> = mediaRepository.getPlaylists().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }

    fun createPlaylistAndAddMedia(title: String, mediaItemId: String) {
        viewModelScope.launch {
            val playlistId = mediaRepository.createPlaylist(title)
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }
}
