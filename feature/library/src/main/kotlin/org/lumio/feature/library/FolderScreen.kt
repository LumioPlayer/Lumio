package org.lumio.feature.library

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.MediaCardSkeleton
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import org.lumio.media.playback.api.PlaybackEngine
import kotlin.time.Duration
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Alignment
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FolderViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val folderIdFlow = MutableStateFlow(savedStateHandle.get<String>("folderId") ?: "")

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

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

    val items: StateFlow<List<MediaItem>> = folderIdFlow.flatMapLatest { id ->
        _isLoading.value = true
        (if (id.isBlank()) mediaRepository.getAllMedia() else mediaRepository.getMediaByFolder(id))
            .onEach { _isLoading.value = false }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val positions: StateFlow<Map<String, PlaybackPosition>> = mediaRepository.getAllPlaybackPositions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    fun setFolderId(id: String) {
        if (id.isNotBlank()) folderIdFlow.value = id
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
fun FolderRoute(
    folderId: String,
    folderTitle: String,
    onMediaClick: (MediaItem, List<String>?) -> Unit,
    onBackClick: () -> Unit,
    onPlayAsAudio: (MediaItem, List<String>?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: FolderViewModel = hiltViewModel(),
) {
    LaunchedEffect(folderId) {
        viewModel.setFolderId(folderId)
    }

    // Every folder reuses this composable and its saveable state, so the scroll position would
    // otherwise carry over from the last folder opened. Keying on the folder id gives each
    // folder its own position and drops the previous one.
    val gridState = rememberSaveable(folderId, saver = LazyGridState.Saver) {
        LazyGridState(firstVisibleItemIndex = 0, firstVisibleItemScrollOffset = 0)
    }

    val items by viewModel.items.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    // Read positions per item so a position update recomposes only the affected row.
    val positions = viewModel.positions.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onConsentDeleteSuccess(pendingDeleteItems.map { it.id })
            Toast.makeText(context, "Deleted", Toast.LENGTH_SHORT).show()
        }
        pendingDeleteItems = emptyList()
    }

    FolderScreen(
        folderTitle = folderTitle,
        items = items,
        isLoading = isLoading,
        positions = positions,
        playlists = playlists,
        onMediaClick = { item -> onMediaClick(item, items.map { it.id }) },
        onPlayAsAudio = { item -> onPlayAsAudio(item, items.map { it.id }) },
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onAddMultipleToPlaylist = { playlist, mediaItems ->
            viewModel.addMultipleToPlaylist(playlist.id, mediaItems.map { it.id })
        },
        onCreatePlaylistAndAdd = { title, items -> viewModel.createPlaylistWithMedia(title, items.map { it.id }) },
        onPlayQueue = viewModel::playQueue,
        gridState = gridState,
        onDeleteMedia = { item ->
            pendingDeleteItems = listOf(item)
            viewModel.deleteMediaItem(
                item = item,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = {
                    pendingDeleteItems = emptyList()
                    Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
                },
            )
        },
        onDeleteMediaItems = { deleteItems ->
            pendingDeleteItems = deleteItems
            viewModel.deleteMediaItems(
                items = deleteItems,
                context = context,
                onConsentRequired = { consentLauncher.launch(it) },
                onComplete = {
                    pendingDeleteItems = emptyList()
                    Toast.makeText(context, "Files deleted", Toast.LENGTH_SHORT).show()
                },
            )
        },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun FolderScreen(
    folderTitle: String,
    items: List<MediaItem>,
    isLoading: Boolean,
    onMediaClick: (MediaItem) -> Unit,
    onDeleteMedia: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    positions: State<Map<String, PlaybackPosition>>,
    playlists: List<Playlist> = emptyList(),
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    gridState: LazyGridState = rememberLazyGridState(),
) {
    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var selectedItemIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var batchPlaylistTargetItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    BackHandler(enabled = selectedItemIds.isNotEmpty() || isSearchActive) {
        if (selectedItemIds.isNotEmpty()) {
            selectedItemIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        }
    }

    val displayedItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) {
            items
        } else {
            val q = searchQuery.trim().lowercase()
            items.filter {
                it.title.lowercase().contains(q) ||
                    it.artist?.lowercase()?.contains(q) == true ||
                    it.album?.lowercase()?.contains(q) == true
            }
        }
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

    LumioScreen(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        if (selectedItemIds.isNotEmpty()) {
            MultiSelectTopBar(
                selectedCount = selectedItemIds.size,
                totalCount = items.size,
                onClearSelection = { selectedItemIds = emptySet() },
                onToggleSelectAll = {
                    selectedItemIds = if (selectedItemIds.size == items.size) emptySet() else items.map { it.id }.toSet()
                },
                onShare = {
                    val selected = items.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = items.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = items.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        } else {
            LumioTopBar(
                title = folderTitle,
                subtitle = if (isLoading) "Loading..." else "${items.size} items",
                onBackClick = onBackClick,
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onSearchActiveChange = { isSearchActive = it },
                searchPlaceholder = "Search in $folderTitle...",
                actions = {
                    IconButton(onClick = { isSearchActive = true }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search in folder",
                            tint = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        if (!isLoading && items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = {
                        val playList = if (items.firstOrNull()?.isAudio == true) items.filter { it.isAudio } else items.filter { it.isVideo }
                        onPlayQueue(playList, 0, false)
                        playList.firstOrNull()?.let(onMediaClick)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All", style = LumioTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        val playList = if (items.firstOrNull()?.isAudio == true) items.filter { it.isAudio } else items.filter { it.isVideo }
                        val shuffled = playList.shuffled()
                        onPlayQueue(shuffled, 0, false)
                        shuffled.firstOrNull()?.let(onMediaClick)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle", style = LumioTheme.typography.labelLarge)
                }
            }
        }

        val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomListPadding = 16.dp + LumioTheme.miniPlayerPadding + navBarInset

        if (isLoading) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = 4.dp,
                    bottom = bottomListPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(8) {
                    MediaCardSkeleton(format = CardFormat.LANDSCAPE)
                }
            }
        } else if (items.isEmpty()) {
            EmptyState(
                title = "Folder is empty",
                description = "No playable media files found in this folder.",
            )
        } else if (displayedItems.isEmpty()) {
            EmptyState(
                title = "No matches found",
                description = "No files match \"$searchQuery\" in this folder.",
                actionLabel = "Clear Filter",
                onActionClick = { searchQuery = "" },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                state = gridState,
                contentPadding = PaddingValues(
                    start = LumioTheme.spacing.marginMobile,
                    end = LumioTheme.spacing.marginMobile,
                    top = 4.dp,
                    bottom = bottomListPadding,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
            ) {
                items(displayedItems, key = { it.id }, contentType = { "media_card" }) { item ->
                    MediaCard(
                        mediaItem = item,
                        onClick = { clickedItem ->
                            if (selectedItemIds.isNotEmpty()) {
                                selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                            } else {
                                val sameTypeItems = if (clickedItem.isAudio) displayedItems.filter { it.isAudio } else displayedItems.filter { it.isVideo }
                                val index = sameTypeItems.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
                                onPlayQueue(sameTypeItems, index, false)
                                onMediaClick(clickedItem)
                            }
                        },
                        onLongClick = { clickedItem ->
                            selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                        },
                        isSelected = item.id in selectedItemIds,
                        position = positions.value[item.id] ?: positions.value[item.path],
                        format = CardFormat.LANDSCAPE,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
                onShare = {
                    val selected = items.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = items.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = items.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        }
    }

    actionSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { actionSheetItem = null },
            onPlay = {
                actionSheetItem = null
                onMediaClick(item)
            },
            onPlayAsAudio = if (!item.isAudio) {
                {
                    actionSheetItem = null
                    onPlayAsAudio(item)
                }
            } else null,
            onShare = {
                actionSheetItem = null
                shareMediaItems(context, listOf(item))
            },
            onAddToPlaylist = {
                val target = actionSheetItem
                actionSheetItem = null
                playlistTargetItem = target
            },
            onOpenWith = {
                actionSheetItem = null
                org.lumio.core.platform.storage.FileOperationsHelper.openMediaWith(context, item)
            },
            onDetails = { },
            onDelete = {
                val target = actionSheetItem
                actionSheetItem = null
                if (target != null) onDeleteMedia(target)
            },
        )
    }
}
