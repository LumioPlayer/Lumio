package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.chip.LumioSegmentedControl
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.FolderDetailedListItem
import org.lumio.core.designsystem.component.card.FolderListItem
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.FoldersSkeleton
import org.lumio.core.designsystem.component.state.MediaListItemSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.PlaybackEngine
import kotlin.time.Duration
import java.io.File
import javax.inject.Inject

data class AlbumItem(
    val name: String,
    val artist: String?,
    val tracks: List<MediaItem>,
    val coverUri: String?,
)

data class ArtistItem(
    val name: String,
    val tracks: List<MediaItem>,
    val coverUri: String?,
)

typealias MusicViewModel = AudioViewModel

@HiltViewModel
class AudioViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    private val playbackEngine: PlaybackEngine,
) : ViewModel() {

    private val initialSongs = mediaRepository.getCachedMedia().filter { it.isAudio }

    private val _isLoading = MutableStateFlow(initialSongs.isEmpty())
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All Tracks")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val categories = listOf("All Tracks", "Albums", "Artists")

    fun playQueue(items: List<MediaItem>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (items.isEmpty()) return
        val listToPlay = if (shuffle) items.shuffled() else items
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, listToPlay.lastIndex)
        val targetItem = listToPlay[targetIndex]
        viewModelScope.launch {
            playbackEngine.load(targetItem, listToPlay, Duration.ZERO)
            playbackEngine.play()
        }
    }

    val allSongs: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { list -> list.filter { it.isAudio } }
        .onEach { _isLoading.value = false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = initialSongs,
        )

    val audioFolders: StateFlow<List<Folder>> = combine(
        allSongs,
        mediaRepository.getFolders(),
    ) { songs, folders ->
        val audioFolderPaths = songs.mapNotNull {
            val path = it.path.ifBlank { it.uri }
            File(path).parent
        }.toSet()
        folders.filter { folder ->
            folder.path in audioFolderPaths || songs.any { it.path.startsWith(folder.path) }
        }.map { folder ->
            val previews = songs.filter { it.folderId == folder.id || it.path.startsWith(folder.path) }
                .take(3).map { it.uri.ifBlank { it.path } }
            folder.copy(previewUris = previews)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val albums: StateFlow<List<AlbumItem>> = allSongs.map { songs ->
        songs.groupBy { it.album?.takeIf { a -> a.isNotBlank() } ?: "Unknown Album" }
            .map { (albumName, tracks) ->
                AlbumItem(
                    name = albumName,
                    artist = tracks.firstOrNull { !it.artist.isNullOrBlank() }?.artist,
                    tracks = tracks,
                    coverUri = tracks.firstOrNull { it.uri.isNotBlank() }?.uri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val artists: StateFlow<List<ArtistItem>> = allSongs.map { songs ->
        songs.groupBy { it.artist?.takeIf { a -> a.isNotBlank() } ?: "Unknown Artist" }
            .map { (artistName, tracks) ->
                ArtistItem(
                    name = artistName,
                    tracks = tracks,
                    coverUri = tracks.firstOrNull { it.uri.isNotBlank() }?.uri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.musicViewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences().library.musicViewMode,
        )

    val hiResCount: StateFlow<Int> = allSongs.map { songs ->
        songs.count {
            val ext = it.path.substringAfterLast('.', "").lowercase()
            val isLosslessExt = ext in setOf("flac", "wav", "alac", "aiff", "dsd")
            val isHighBitrate = (it.bitrate ?: 0) >= 320000
            isLosslessExt || isHighBitrate
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0,
    )

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setMusicViewMode(mode)
        }
    }

    fun deleteMediaItem(
        item: MediaItem,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            when (val res = FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                is DeletionResult.Success -> {
                    mediaRepository.deleteMediaItem(item.id)
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    android.widget.Toast.makeText(context, "Could not delete: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val playlists: StateFlow<List<Playlist>> = mediaRepository.getPlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }

    fun addMultipleToPlaylist(playlistId: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.addMediaListToPlaylist(playlistId, mediaItemIds)
        }
    }

    fun createPlaylistAndAddMedia(title: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.createPlaylistWithMedia(title, listOf(mediaItemId))
        }
    }

    fun createPlaylistWithMedia(title: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.createPlaylistWithMedia(title, mediaItemIds)
        }
    }

    fun deleteMediaItems(
        items: List<MediaItem>,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val uris = items.mapNotNull { if (it.uri.isNotBlank()) android.net.Uri.parse(it.uri) else null }
            when (val res = FileDeletionHelper.deleteMultipleFiles(context, uris)) {
                is DeletionResult.Success -> {
                    items.forEach { mediaRepository.deleteMediaItem(it.id) }
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    android.widget.Toast.makeText(context, "Could not delete: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItemFromDatabaseOnly(itemId)
        }
    }

    fun onConsentDeleteSuccess(itemIds: List<String>) {
        viewModelScope.launch {
            itemIds.forEach { mediaRepository.deleteMediaItemFromDatabaseOnly(it) }
        }
    }
}

@Composable
fun AudioRoute(
    fromFolders: Boolean = false,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onStreamClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AudioViewModel = hiltViewModel(),
) {
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val audioFolders by viewModel.audioFolders.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onConsentDeleteSuccess(pendingDeleteItems.map { it.id })
        }
        pendingDeleteItems = emptyList()
    }

    AudioScreen(
        fromFolders = fromFolders,
        songs = songs,
        albums = albums,
        artists = artists,
        folders = audioFolders,
        playlists = playlists,
        categories = viewModel.categories,
        selectedCategory = selectedCategory,
        viewMode = viewMode,
        isLoading = isLoading,
        onCategorySelect = viewModel::selectCategory,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
        onSearchClick = onSearchClick,
        onSettingsClick = onSettingsClick,
        onStreamClick = onStreamClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onSelectionModeActiveChanged = onSelectionModeActiveChanged,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onAddMultipleToPlaylist = { playlist, items ->
            viewModel.addMultipleToPlaylist(playlist.id, items.map { it.id })
        },
        onCreatePlaylistAndAdd = { title, items -> viewModel.createPlaylistWithMedia(title, items.map { it.id }) },
        onPlayQueue = viewModel::playQueue,
        onDeleteMediaItem = { item ->
            pendingDeleteItems = listOf(item)
            viewModel.deleteMediaItem(
                item = item,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = { pendingDeleteItems = emptyList() },
            )
        },
        onDeleteMediaItems = { items ->
            pendingDeleteItems = items
            viewModel.deleteMediaItems(
                items = items,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = { pendingDeleteItems = emptyList() },
            )
        },
        modifier = modifier,
    )
}

@Deprecated("Use AudioRoute instead", ReplaceWith("AudioRoute(onMediaClick, onFolderClick, onSearchClick, onSettingsClick, onMediaDetailsClick, onSelectionModeActiveChanged, modifier, viewModel)"))
@Composable
fun MusicRoute(
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AudioViewModel = hiltViewModel(),
) = AudioRoute(
    onMediaClick = onMediaClick,
    onFolderClick = onFolderClick,
    onSearchClick = onSearchClick,
    onSettingsClick = onSettingsClick,
    onMediaDetailsClick = onMediaDetailsClick,
    onSelectionModeActiveChanged = onSelectionModeActiveChanged,
    modifier = modifier,
    viewModel = viewModel,
)

@Composable
fun AudioScreen(
    fromFolders: Boolean = false,
    songs: List<MediaItem>,
    albums: List<AlbumItem>,
    artists: List<ArtistItem>,
    folders: List<Folder>,
    playlists: List<Playlist> = emptyList(),
    categories: List<String>,
    selectedCategory: String,
    viewMode: String,
    isLoading: Boolean,
    onCategorySelect: (String) -> Unit,
    onViewModeChange: (String) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onStreamClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onDeleteMediaItem: (MediaItem) -> Unit,
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    val streamsIconOffsetX = remember(fromFolders) {
        Animatable(if (fromFolders) -48f else 0f)
    }
    LaunchedEffect(fromFolders) {
        if (fromFolders) {
            streamsIconOffsetX.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = 260f, dampingRatio = Spring.DampingRatioNoBouncy),
            )
        }
    }
    var activeBottomSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var selectedItemIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var batchPlaylistTargetItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var activeAlbumDetail by remember { mutableStateOf<AlbumItem?>(null) }
    var activeArtistDetail by remember { mutableStateOf<ArtistItem?>(null) }
    val albumsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val artistsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val artistsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val foldersListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val foldersGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val songsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val songsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val context = LocalContext.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    // Dialog state for Rename
    var renameDialogItem by remember { mutableStateOf<MediaItem?>(null) }
    var renameInputText by remember { mutableStateOf("") }
    var pendingRenameItem by remember { mutableStateOf<Pair<MediaItem, String>?>(null) }

    val renameConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val pending = pendingRenameItem
            if (pending != null) {
                coroutineScope.launch {
                    val res = org.lumio.core.platform.storage.FileOperationsHelper.renameMediaFile(context, pending.first, pending.second)
                    if (res is org.lumio.core.platform.storage.FileOperationResult.Success) {
                        android.widget.Toast.makeText(context, "Renamed successfully", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        pendingRenameItem = null
    }

    val isSelectionActive = selectedItemIds.isNotEmpty()
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val displayedSongs = remember(songs, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            songs.filter {
                it.title.contains(q, ignoreCase = true) ||
                    (it.artist?.contains(q, ignoreCase = true) == true) ||
                    (it.album?.contains(q, ignoreCase = true) == true)
            }
        } else {
            songs
        }
    }
    val displayedAlbums = remember(albums, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            albums.filter {
                it.name.contains(q, ignoreCase = true) ||
                    (it.artist?.contains(q, ignoreCase = true) == true)
            }
        } else {
            albums
        }
    }
    val displayedArtists = remember(artists, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            artists.filter {
                it.name.contains(q, ignoreCase = true)
            }
        } else {
            artists
        }
    }
    val displayedFolders = remember(folders, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            folders.filter {
                it.name.contains(q, ignoreCase = true)
            }
        } else {
            folders
        }
    }

    androidx.compose.runtime.LaunchedEffect(isSelectionActive) {
        onSelectionModeActiveChanged(isSelectionActive)
    }

    BackHandler(enabled = selectedItemIds.isNotEmpty() || activeAlbumDetail != null || activeArtistDetail != null || isSearchActive) {
        when {
            selectedItemIds.isNotEmpty() -> selectedItemIds = emptySet()
            isSearchActive -> {
                isSearchActive = false
                searchQuery = ""
            }
            activeAlbumDetail != null -> activeAlbumDetail = null
            activeArtistDetail != null -> activeArtistDetail = null
        }
    }

    // Rename Dialog
    renameDialogItem?.let { itemToRename ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renameDialogItem = null },
            title = { Text(text = "Rename File", style = LumioTheme.typography.titleMedium) },
            text = {
                Column {
                    Text(
                        text = "Enter new name without extension:",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = renameInputText,
                        onValueChange = { renameInputText = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val trimmed = renameInputText.trim()
                        if (trimmed.isNotBlank()) {
                            coroutineScope.launch {
                                val res = org.lumio.core.platform.storage.FileOperationsHelper.renameMediaFile(context, itemToRename, trimmed)
                                when (res) {
                                    is org.lumio.core.platform.storage.FileOperationResult.Success -> {
                                        android.widget.Toast.makeText(context, "Renamed successfully", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    is org.lumio.core.platform.storage.FileOperationResult.RequiresConsent -> {
                                        pendingRenameItem = itemToRename to trimmed
                                        renameConsentLauncher.launch(res.intentSenderRequest)
                                    }
                                    is org.lumio.core.platform.storage.FileOperationResult.Error -> {
                                        android.widget.Toast.makeText(context, "Rename failed: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            renameDialogItem = null
                            selectedItemIds = emptySet()
                        }
                    },
                ) {
                    Text("Rename", color = LumioTheme.colors.primary)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renameDialogItem = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    batchPlaylistTargetItems?.let { targetItems ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddMultipleToPlaylist(playlist, targetItems)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, targetItems)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
            onDismiss = { batchPlaylistTargetItems = null },
        )
    }

    playlistTargetItem?.let { target ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, target)
                playlistTargetItem = null
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, listOf(target))
                playlistTargetItem = null
            },
            onDismiss = { playlistTargetItem = null },
        )
    }

    activeBottomSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { activeBottomSheetItem = null },
            onPlay = {
                activeBottomSheetItem = null
                onMediaClick(item)
            },
            onShare = {
                activeBottomSheetItem = null
                shareMediaItems(context, listOf(item))
            },
            onAddToPlaylist = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                playlistTargetItem = target
            },
            onRename = {
                activeBottomSheetItem = null
                renameDialogItem = item
                renameInputText = item.title
            },
            onOpenWith = {
                activeBottomSheetItem = null
                org.lumio.core.platform.storage.FileOperationsHelper.openMediaWith(context, item)
            },
            onDelete = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onDeleteMediaItem(target)
            },
            onDetails = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onMediaDetailsClick(target)
            },
        )
    }

    activeAlbumDetail?.let { album ->
        LumioBottomSheet(
            onDismissRequest = { activeAlbumDetail = null },
            maxHeight = 600.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = LumioTheme.spacing.space8),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumioTheme.colors.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Album,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(32.dp),
                        )
                        if (album.coverUri != null) {
                            AsyncImage(
                                model = album.coverUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(LumioTheme.spacing.space16))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = album.name,
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${album.artist ?: "Unknown Artist"} • ${album.tracks.size} tracks",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurface.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                ) {
                    Button(
                        onClick = {
                            val first = album.tracks.firstOrNull() ?: return@Button
                            activeAlbumDetail = null
                            onPlayQueue(album.tracks, 0, false)
                            onMediaClick(first)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primary),
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All")
                    }

                    OutlinedButton(
                        onClick = {
                            val first = album.tracks.shuffled().firstOrNull() ?: return@OutlinedButton
                            activeAlbumDetail = null
                            onPlayQueue(album.tracks, 0, true)
                            onMediaClick(first)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle")
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    itemsIndexed(album.tracks, key = { index, track -> "${track.id}_$index" }) { index, track ->
                        MediaListItem(
                            mediaItem = track,
                            onClick = {
                                activeAlbumDetail = null
                                onPlayQueue(album.tracks, index, false)
                                onMediaClick(track)
                            },
                        )
                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.15f), thickness = 0.5.dp)
                    }
                }
            }
        }
    }

    activeArtistDetail?.let { artist ->
        LumioBottomSheet(
            onDismissRequest = { activeArtistDetail = null },
            maxHeight = 600.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = LumioTheme.spacing.space8),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(32.dp),
                        )
                        if (artist.coverUri != null) {
                            AsyncImage(
                                model = artist.coverUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(LumioTheme.spacing.space16))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = artist.name,
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${artist.tracks.size} tracks",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurface.copy(alpha = 0.85f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                ) {
                    Button(
                        onClick = {
                            val first = artist.tracks.firstOrNull() ?: return@Button
                            activeArtistDetail = null
                            onPlayQueue(artist.tracks, 0, false)
                            onMediaClick(first)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primary),
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All")
                    }

                    OutlinedButton(
                        onClick = {
                            val first = artist.tracks.shuffled().firstOrNull() ?: return@OutlinedButton
                            activeArtistDetail = null
                            onPlayQueue(artist.tracks, 0, true)
                            onMediaClick(first)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle")
                    }
                }

                Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    itemsIndexed(artist.tracks, key = { index, track -> "${track.id}_$index" }) { index, track ->
                        MediaListItem(
                            mediaItem = track,
                            onClick = {
                                activeArtistDetail = null
                                onPlayQueue(artist.tracks, index, false)
                                onMediaClick(track)
                            },
                        )
                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.15f), thickness = 0.5.dp)
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        if (selectedItemIds.isNotEmpty()) {
            MultiSelectTopBar(
                selectedCount = selectedItemIds.size,
                totalCount = songs.size,
                onClearSelection = { selectedItemIds = emptySet() },
                onToggleSelectAll = {
                    selectedItemIds = if (selectedItemIds.size == songs.size) emptySet() else songs.map { it.id }.toSet()
                },
                onShare = {
                    val selected = songs.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = songs.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = songs.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        } else {
            LumioTopBar(
                title = "Audio",
                subtitle = "${songs.size} tracks",
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSearchActiveChange = { isSearchActive = it },
                searchPlaceholder = "Search tracks, albums, artists...",
                onSearchImeAction = {
                    if (searchQuery.isNotBlank()) {
                        onSearchClick(searchQuery)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onStreamClick,
                        modifier = Modifier.offset { IntOffset(streamsIconOffsetX.value.dp.roundToPx(), 0) },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Network Streams",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    IconButton(
                        onClick = { isSearchActive = true },
                        modifier = Modifier.offset { IntOffset(streamsIconOffsetX.value.dp.roundToPx(), 0) },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Audio",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    IconButton(
                        onClick = {
                            val nextMode = when (viewMode) {
                                "LIST" -> "DETAILED"
                                "DETAILED" -> "GRID"
                                else -> "LIST"
                            }
                            onViewModeChange(nextMode)
                        },
                    ) {
                        val icon = when (viewMode) {
                            "LIST" -> Icons.AutoMirrored.Filled.ViewList
                            "DETAILED" -> Icons.Default.ViewStream
                            else -> Icons.Default.GridView
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "View Mode",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
            )
        }

        // Category Segmented Control: [ All Tracks | Albums | Artists ]
        LumioSegmentedControl(
            items = categories,
            selectedItem = selectedCategory,
            onItemSelected = onCategorySelect,
            itemLabel = { it },
            modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        )

        // Search in All Media Library Bridge Banner (VLC style)
        if (isSearchActive && searchQuery.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp)
                    .clickable { onSearchClick(searchQuery) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Search for \"$searchQuery\" in all library",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (isLoading && displayedSongs.isEmpty()) {
            MediaListItemSkeleton()
        } else {
            when (selectedCategory) {
                "Albums" -> {
                    if (displayedAlbums.isEmpty()) {
                        val emptySub = if (isSearchActive && searchQuery.isNotBlank()) "No albums matching '$searchQuery'" else "No audio albums found on this device."
                        EmptyState(
                            title = "No Albums",
                            description = emptySub,
                        )
                    } else {
                        LazyVerticalGrid(
                            state = albumsGridState,
                            columns = GridCells.Adaptive(150.dp),
                            contentPadding = PaddingValues(
                                start = LumioTheme.spacing.marginMobile,
                                end = LumioTheme.spacing.marginMobile,
                                top = 8.dp,
                                bottom = 168.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(displayedAlbums, key = { it.name }, contentType = { "album_card" }) { album ->
                                AlbumCard(
                                    album = album,
                                    onClick = {
                                        activeAlbumDetail = album
                                    },
                                )
                            }
                        }
                    }
                }
                "Artists" -> {
                    if (displayedArtists.isEmpty()) {
                        val emptySub = if (isSearchActive && searchQuery.isNotBlank()) "No artists matching '$searchQuery'" else "No artists found in audio library."
                        EmptyState(
                            title = "No Artists",
                            description = emptySub,
                        )
                    } else {
                        LazyColumn(
                            state = artistsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 168.dp),
                        ) {
                            items(displayedArtists, key = { it.name }, contentType = { "artist_card" }) { artist ->
                                ArtistListItem(
                                    artist = artist,
                                    onClick = {
                                        activeArtistDetail = artist
                                    },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
                "Folders" -> {
                    if (displayedFolders.isEmpty()) {
                        val emptySub = if (isSearchActive && searchQuery.isNotBlank()) "No folders matching '$searchQuery'" else "No folders containing audio files found on this device."
                        EmptyState(
                            title = "No Audio Folders",
                            description = emptySub,
                        )
                    } else {
                        when (viewMode) {
                            "LIST" -> {
                                LazyColumn(
                                    state = foldersListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedFolders, key = { it.id }, contentType = { "folder_item" }) { folder ->
                                        FolderListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    state = foldersListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedFolders, key = { it.id }, contentType = { "folder_detailed_item" }) { folder ->
                                        FolderDetailedListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    state = foldersGridState,
                                    columns = GridCells.Adaptive(150.dp),
                                    contentPadding = PaddingValues(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = 8.dp,
                                        bottom = 168.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(displayedFolders, key = { it.id }, contentType = { "folder_card" }) { folder ->
                                        FolderCard(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    // "All Tracks"
                    if (displayedSongs.isEmpty()) {
                        val emptySub = if (isSearchActive && searchQuery.isNotBlank()) "No tracks matching '$searchQuery'" else "No playable audio tracks found on this device."
                        EmptyState(
                            title = "No Audio Found",
                            description = emptySub,
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Compact Tracks Action Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = 2.dp,
                                        bottom = 6.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${displayedSongs.size} tracks",
                                    style = LumioTheme.typography.labelMedium,
                                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = LumioTheme.colors.surfaceContainerLow,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                val shuffled = displayedSongs.shuffled()
                                                onPlayQueue(shuffled, 0, false)
                                                shuffled.firstOrNull()?.let(onMediaClick)
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = "Shuffle",
                                                tint = LumioTheme.colors.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Shuffle",
                                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = LumioTheme.colors.onSurface,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                onPlayQueue(displayedSongs, 0, false)
                                                displayedSongs.firstOrNull()?.let(onMediaClick)
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Play All",
                                                tint = LumioTheme.colors.onPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                when (viewMode) {
                            "GRID" -> {
                                LazyVerticalGrid(
                                    state = songsGridState,
                                    columns = GridCells.Adaptive(150.dp),
                                    contentPadding = PaddingValues(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = 8.dp,
                                        bottom = 168.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(displayedSongs, key = { it.id }, contentType = { "song_item" }) { item ->
                                        MediaCard(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    val index = displayedSongs.indexOfFirst { it.id == clickedItem.id }
                                                    onPlayQueue(displayedSongs, if (index >= 0) index else 0, false)
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            format = CardFormat.SQUARE,
                                        )
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    state = songsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedSongs, key = { it.id }, contentType = { "song_detailed_item" }) { item ->
                                        MediaDetailedListItem(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    val index = displayedSongs.indexOfFirst { it.id == clickedItem.id }
                                                    onPlayQueue(displayedSongs, if (index >= 0) index else 0, false)
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            onMoreClick = { activeBottomSheetItem = item },
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                // LIST (Default for music)
                                LazyColumn(
                                    state = songsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedSongs, key = { it.id }, contentType = { "song_card" }) { item ->
                                        MediaListItem(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    val index = displayedSongs.indexOfFirst { it.id == clickedItem.id }
                                                    onPlayQueue(displayedSongs, if (index >= 0) index else 0, false)
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            onMoreClick = { activeBottomSheetItem = item },
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
    }

        AnimatedVisibility(
            visible = selectedItemIds.isNotEmpty(),
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            LumioSelectionBottomBar(
                selectedCount = selectedItemIds.size,
                onRename = {
                    val singleItem = songs.firstOrNull { it.id in selectedItemIds }
                    if (singleItem != null) {
                        val srcFile = java.io.File(singleItem.path.ifBlank { singleItem.uri })
                        renameInputText = if (srcFile.nameWithoutExtension.isNotBlank()) srcFile.nameWithoutExtension else singleItem.title
                        renameDialogItem = singleItem
                    }
                },
                onShare = {
                    val selected = songs.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = songs.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = songs.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        }
    }
}

@Composable
private fun AlbumCard(
    album: AlbumItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LumioTheme.colors.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            if (!album.coverUri.isNullOrBlank()) {
                AsyncImage(
                    model = album.coverUri,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.name,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = LumioTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = buildString {
                album.artist?.let { append(it) }
                if (isNotEmpty()) append(" • ")
                append("${album.tracks.size} ${if (album.tracks.size == 1) "track" else "tracks"}")
            },
            style = LumioTheme.typography.labelSmall,
            color = LumioTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun ArtistListItem(
    artist: ArtistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
    }
}
