package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.input.nestedscroll.nestedScroll
import org.lumio.core.designsystem.component.topbar.TranslucentStatusBarScrim
import org.lumio.core.designsystem.component.topbar.rememberScrollDrivenBarState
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.chip.LumioSegmentedControl
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.MediaListItemSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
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
import org.lumio.core.common.util.CountLabel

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

    fun playNext(item: MediaItem) { playbackEngine.playNext(item) }
    fun addToQueue(item: MediaItem) { playbackEngine.addToQueue(item) }

    val allSongs: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { list -> list.filter { it.isAudio } }
        .onEach { _isLoading.value = false }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = initialSongs,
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
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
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
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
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
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onStreamClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AudioViewModel = hiltViewModel(),
) {
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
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
        playlists = playlists,
        categories = viewModel.categories,
        selectedCategory = selectedCategory,
        viewMode = viewMode,
        isLoading = isLoading,
        onCategorySelect = viewModel::selectCategory,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onSearchClick = onSearchClick,
        onSettingsClick = onSettingsClick,
        onStreamClick = onStreamClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onSelectionModeActiveChanged = onSelectionModeActiveChanged,
        onScrollBarsVisibilityChanged = onScrollBarsVisibilityChanged,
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
        onPlayNext = viewModel::playNext,
        onAddToQueue = viewModel::addToQueue,
        modifier = modifier,
    )
}

@Deprecated("Use AudioRoute instead", ReplaceWith("AudioRoute(onMediaClick, onSearchClick, onSettingsClick, onMediaDetailsClick, onSelectionModeActiveChanged, modifier, viewModel)"))
@Composable
fun MusicRoute(
    onMediaClick: (MediaItem) -> Unit,
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AudioViewModel = hiltViewModel(),
) = AudioRoute(
    onMediaClick = onMediaClick,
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
    playlists: List<Playlist> = emptyList(),
    categories: List<String>,
    selectedCategory: String,
    viewMode: String,
    isLoading: Boolean,
    onCategorySelect: (String) -> Unit,
    onViewModeChange: (String) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onSearchClick: (String?) -> Unit,
    onSettingsClick: () -> Unit,
    onStreamClick: () -> Unit = {},
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    onDeleteMediaItem: (MediaItem) -> Unit,
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    onPlayNext: ((MediaItem) -> Unit)? = null,
    onAddToQueue: ((MediaItem) -> Unit)? = null,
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
    val songsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val songsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val context = LocalContext.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    // Dialog state for Rename
    var renameDialogItem by remember { mutableStateOf<MediaItem?>(null) }
    var renameInputText by rememberSaveable { mutableStateOf("") }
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

    val isAtTop by remember(selectedCategory, viewMode) {
        derivedStateOf {
            when (selectedCategory) {
                "Albums" -> albumsGridState.firstVisibleItemIndex == 0 && albumsGridState.firstVisibleItemScrollOffset == 0
                "Artists" -> artistsListState.firstVisibleItemIndex == 0 && artistsListState.firstVisibleItemScrollOffset == 0
                else -> if (viewMode == "GRID") {
                    songsGridState.firstVisibleItemIndex == 0 && songsGridState.firstVisibleItemScrollOffset == 0
                } else {
                    songsListState.firstVisibleItemIndex == 0 && songsListState.firstVisibleItemScrollOffset == 0
                }
            }
        }
    }
    val isScrolled by remember(selectedCategory, viewMode) {
        derivedStateOf {
            when (selectedCategory) {
                "Albums" -> albumsGridState.firstVisibleItemIndex > 0 || albumsGridState.firstVisibleItemScrollOffset > 0
                "Artists" -> artistsListState.firstVisibleItemIndex > 0 || artistsListState.firstVisibleItemScrollOffset > 0
                else -> if (viewMode == "GRID") {
                    songsGridState.firstVisibleItemIndex > 0 || songsGridState.firstVisibleItemScrollOffset > 0
                } else {
                    songsListState.firstVisibleItemIndex > 0 || songsListState.firstVisibleItemScrollOffset > 0
                }
            }
        }
    }

    val scrollDrivenState = rememberScrollDrivenBarState(
        forceVisible = isAtTop || isSelectionActive || isSearchActive,
        onVisibilityChange = onScrollBarsVisibilityChanged,
    )

    LaunchedEffect(selectedCategory) {
        scrollDrivenState.showBars()
    }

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
            onPlayNext = {
                activeBottomSheetItem = null
                onPlayNext?.invoke(item)
            },
            onAddToQueue = {
                activeBottomSheetItem = null
                onAddToQueue?.invoke(item)
            },
            onShare = {
                activeBottomSheetItem = null
                shareMediaItems(context, listOf(item))
            },
            onAddToPlaylist = {
                activeBottomSheetItem = null
                playlistTargetItem = item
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
                activeBottomSheetItem = null
                onDeleteMediaItem(item)
            },
            onDetails = {
                activeBottomSheetItem = null
                onMediaDetailsClick(item)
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
                            val context = LocalContext.current
                            val albumImageRequest = remember(album.coverUri) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(album.coverUri)
                                    .size(160, 160)
                                    .allowHardware(true)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = albumImageRequest,
                                contentDescription = album.name,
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
                            if (album.tracks.isEmpty()) return@Button
                            activeAlbumDetail = null
                            onPlayQueue(album.tracks, 0, false)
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
                            if (album.tracks.isEmpty()) return@OutlinedButton
                            activeAlbumDetail = null
                            onPlayQueue(album.tracks, 0, true)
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
                            val context = LocalContext.current
                            val artistImageRequest = remember(artist.coverUri) {
                                coil.request.ImageRequest.Builder(context)
                                    .data(artist.coverUri)
                                    .size(160, 160)
                                    .allowHardware(true)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = artistImageRequest,
                                contentDescription = artist.name,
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
                            if (artist.tracks.isEmpty()) return@Button
                            activeArtistDetail = null
                            onPlayQueue(artist.tracks, 0, false)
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
                            if (artist.tracks.isEmpty()) return@OutlinedButton
                            activeArtistDetail = null
                            onPlayQueue(artist.tracks, 0, true)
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
                            },
                        )
                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.15f), thickness = 0.5.dp)
                    }
                }
            }
        }
    }

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val density = LocalDensity.current
    var topAssemblyHeightPx by remember { mutableFloatStateOf(0f) }

    val isTopAssemblyVisible = scrollDrivenState.isBarsVisible || isSelectionActive || isSearchActive || searchQuery.isNotBlank()
    val topAssemblyTranslationY by animateFloatAsState(
        targetValue = if (isTopAssemblyVisible) 0f else -topAssemblyHeightPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "audioTopAssemblyTranslation",
    )

    val fallbackTopPadding: androidx.compose.ui.unit.Dp = if (isSelectionActive) {
        statusBarTopDp + 64.dp
    } else if (selectedCategory == "All Tracks") {
        statusBarTopDp + 168.dp
    } else {
        statusBarTopDp + 120.dp
    }
    val topContentPadding: androidx.compose.ui.unit.Dp = if (topAssemblyHeightPx > 0f) with(density) { topAssemblyHeightPx.toDp() } else fallbackTopPadding
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPaddingDp = 16.dp + LumioTheme.miniPlayerPadding + navBarInset + 120.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollDrivenState.nestedScrollConnection),
    ) {
        // Layer 1: Full-screen scrollable content
        if (isLoading && displayedSongs.isEmpty()) {
            MediaListItemSkeleton(modifier = Modifier.padding(top = topContentPadding))
        } else {
            when (selectedCategory) {
                "Albums" -> {
                    if (displayedAlbums.isEmpty()) {
                        val emptySub = if (isSearchActive && searchQuery.isNotBlank()) "No albums matching '$searchQuery'" else "No audio albums found on this device."
                        EmptyState(
                            title = "No Albums",
                            description = emptySub,
                            modifier = Modifier.padding(top = topContentPadding),
                        )
                    } else {
                        LazyVerticalGrid(
                            state = albumsGridState,
                            columns = GridCells.Adaptive(150.dp),
                            contentPadding = PaddingValues(
                                start = LumioTheme.spacing.marginMobile,
                                end = LumioTheme.spacing.marginMobile,
                                top = topContentPadding + 8.dp,
                                bottom = listBottomPaddingDp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(displayedAlbums, key = { "${it.name}_${it.artist.orEmpty()}" }, contentType = { "album_card" }) { album ->
                                AlbumCard(
                                    album = album,
                                    onClick = { activeAlbumDetail = album },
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
                            modifier = Modifier.padding(top = topContentPadding),
                        )
                    } else {
                        LazyColumn(
                            state = artistsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = topContentPadding, bottom = listBottomPaddingDp),
                        ) {
                            items(displayedArtists, key = { it.name }, contentType = { "artist_card" }) { artist ->
                                ArtistListItem(
                                    artist = artist,
                                    onClick = { activeArtistDetail = artist },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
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
                            modifier = Modifier.padding(top = topContentPadding),
                        )
                    } else {
                        when (viewMode) {
                            "GRID" -> {
                                LazyVerticalGrid(
                                    state = songsGridState,
                                    columns = GridCells.Adaptive(150.dp),
                                    contentPadding = PaddingValues(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = topContentPadding + 8.dp,
                                        bottom = listBottomPaddingDp,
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
                                    contentPadding = PaddingValues(top = topContentPadding, bottom = listBottomPaddingDp),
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
                                LazyColumn(
                                    state = songsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = topContentPadding, bottom = listBottomPaddingDp),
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

        // Layer 2: Top assembly overlay (TopBar + SegmentedControl + Action Bar push together)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = topAssemblyTranslationY }
                .background(LumioTheme.colors.background)
                .onGloballyPositioned { coordinates ->
                    if (coordinates.size.height > 0) {
                        topAssemblyHeightPx = coordinates.size.height.toFloat()
                    }
                },
        ) {
            if (isSelectionActive) {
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

            // Category Segmented Control
            LumioSegmentedControl(
                items = categories,
                selectedItem = selectedCategory,
                onItemSelected = onCategorySelect,
                itemLabel = { it },
                modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
            )

            // Search Bridge Banner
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

            // Action Bar ("Shuffle All" and "Play Next")
            if (selectedCategory == "All Tracks" && displayedSongs.isNotEmpty() && !isSelectionActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = 4.dp,
                            bottom = 8.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LumioTheme.colors.surfaceContainerHigh,
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val shuffled = displayedSongs.shuffled()
                                onPlayQueue(shuffled, 0, false)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Shuffle All",
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Shuffle All",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LumioTheme.colors.surfaceContainerHigh,
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onPlayQueue(displayedSongs, 0, false)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play All",
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Play All",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Layer 3: TranslucentStatusBarScrim pinned at TopCenter
        TranslucentStatusBarScrim(
            isScrolled = isScrolled,
            modifier = Modifier.align(Alignment.TopCenter),
        )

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
                val context = LocalContext.current
                val albumImageRequest = remember(album.coverUri) {
                    coil.request.ImageRequest.Builder(context)
                        .data(album.coverUri)
                        .size(160, 160)
                        .allowHardware(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = albumImageRequest,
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
                append(CountLabel.tracks(album.tracks.size))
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
                text = CountLabel.songs(artist.tracks.size),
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
