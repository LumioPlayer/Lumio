package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.input.nestedscroll.nestedScroll
import org.lumio.core.designsystem.component.topbar.TranslucentStatusBarScrim
import org.lumio.core.designsystem.component.topbar.rememberScrollDrivenBarState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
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
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.MediaListItemSkeleton
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository

fun shareMediaItems(context: Context, items: List<MediaItem>) {
    if (items.isEmpty()) return
    val uris = ArrayList<android.net.Uri>()
    items.forEach { item ->
        val uri = if (item.uri.startsWith("content://")) {
            android.net.Uri.parse(item.uri)
        } else if (item.path.isNotBlank()) {
            val file = java.io.File(item.path)
            if (file.exists()) {
                try {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                } catch (_: Exception) {
                    android.net.Uri.fromFile(file)
                }
            } else null
        } else null
        if (uri != null) uris.add(uri)
    }
    if (uris.isEmpty()) return
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).apply {
        type = if (items.all { it.isAudio }) "audio/*" else "video/*"
        putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, uris)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(android.content.Intent.createChooser(intent, "Share media"))
    } catch (_: Exception) {}
}

@HiltViewModel
class VideosViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private val initialVideos = mediaRepository.getCachedMedia().filter { it.isVideo }

    private val _isLoading = MutableStateFlow(initialVideos.isEmpty())
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val allVideos: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { list -> list.filter { it.isVideo } }
        .onEach { _isLoading.value = false }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = initialVideos,
        )

    val positions: StateFlow<Map<String, PlaybackPosition>> = mediaRepository.getAllPlaybackPositions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.videoViewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences().library.videoViewMode,
        )

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setVideoViewMode(mode)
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
fun VideosRoute(
    fromFolders: Boolean = false,
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: ((MediaItem, List<MediaItem>) -> Unit)? = null,
    onSearchClick: (String?) -> Unit,
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: VideosViewModel = hiltViewModel(),
) {
    val videos by viewModel.allVideos.collectAsStateWithLifecycle()
    // Keep playback positions as a State and read it per item, so a position update
    // recomposes only the affected row instead of the whole screen.
    val positions = viewModel.positions.collectAsStateWithLifecycle()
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

    VideosScreen(
        fromFolders = fromFolders,
        videos = videos,
        positions = positions,
        playlists = playlists,
        viewMode = viewMode,
        isLoading = isLoading,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onPlayQueue = onPlayQueue,
        listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
        gridState = rememberSaveable(saver = LazyGridState.Saver) { LazyGridState() },
        onSearchClick = onSearchClick,
        onStreamClick = onStreamClick,
        onSettingsClick = onSettingsClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onPlayAsAudio = onPlayAsAudio,
        onSelectionModeActiveChanged = onSelectionModeActiveChanged,
        onScrollBarsVisibilityChanged = onScrollBarsVisibilityChanged,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onAddMultipleToPlaylist = { playlist, items ->
            viewModel.addMultipleToPlaylist(playlist.id, items.map { it.id })
        },
        onCreatePlaylistAndAdd = { title, items -> viewModel.createPlaylistWithMedia(title, items.map { it.id }) },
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

@Composable
fun VideosScreen(
    fromFolders: Boolean = false,
    videos: List<MediaItem>,
    positions: State<Map<String, PlaybackPosition>>,
    playlists: List<Playlist> = emptyList(),
    viewMode: String,
    isLoading: Boolean,
    onViewModeChange: (String) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: ((MediaItem, List<MediaItem>) -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    onSearchClick: (String?) -> Unit,
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onScrollBarsVisibilityChanged: (Boolean) -> Unit = {},
    onDeleteMediaItem: (MediaItem) -> Unit,
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val isAtTop by remember(viewMode) {
        derivedStateOf {
            if (viewMode == "LIST" || viewMode == "DETAILED") {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            } else {
                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }
        }
    }
    val isScrolled by remember(viewMode) {
        derivedStateOf {
            if (viewMode == "LIST" || viewMode == "DETAILED") {
                listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
            } else {
                gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0
            }
        }
    }

    var selectedItemIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }

    val scrollDrivenState = rememberScrollDrivenBarState(
        forceVisible = isAtTop || selectedItemIds.isNotEmpty() || isSearchActive,
        onVisibilityChange = onScrollBarsVisibilityChanged,
    )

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
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPaddingDp = 16.dp + LumioTheme.miniPlayerPadding + navBarInset

    var activeBottomSheetItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var playlistTargetItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var batchPlaylistTargetItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    val context = LocalContext.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    // Dialog state for Rename
    var renameDialogItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var renameInputText by rememberSaveable { mutableStateOf("") }
    var pendingRenameItem by remember { mutableStateOf<Pair<MediaItem, String>?>(null) }

    val activeBottomSheetItem: MediaItem? = remember(activeBottomSheetItemId, videos) {
        activeBottomSheetItemId?.let { id -> videos.find { it.id == id } }
    }
    val playlistTargetItem: MediaItem? = remember(playlistTargetItemId, videos) {
        playlistTargetItemId?.let { id -> videos.find { it.id == id } }
    }
    val renameDialogItem: MediaItem? = remember(renameDialogItemId, videos) {
        renameDialogItemId?.let { id -> videos.find { it.id == id } }
    }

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

    val displayedVideos = remember(videos, isSearchActive, searchQuery) {
        if (isSearchActive && searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            videos.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true)
            }
        } else {
            videos
        }
    }

    // Stable handlers shared by every row. Reading the mutable selection/bottom-sheet state inside
    // these only when they fire keeps the item composables from capturing screen-level state, so a
    // tap or a position update no longer re-reads and recomposes the whole visible list.
    val latestSelection by rememberUpdatedState(selectedItemIds)
    val latestOnMediaClick by rememberUpdatedState(onMediaClick)
    val latestOnPlayQueue by rememberUpdatedState(onPlayQueue)
    val latestDisplayedVideos by rememberUpdatedState(displayedVideos)
    // Play with the list this tab is actually showing, not the folder the item lives in, so the
    // next button walks every video on screen.
    val playFromList: (MediaItem) -> Unit = remember {
        { clickedItem: MediaItem ->
            val handler = latestOnPlayQueue
            if (handler != null) handler(clickedItem, latestDisplayedVideos) else latestOnMediaClick(clickedItem)
        }
    }
    val onItemClick = remember {
        { clickedItem: MediaItem ->
            val selection = latestSelection
            if (selection.isNotEmpty()) {
                selectedItemIds = if (clickedItem.id in selection) selection - clickedItem.id else selection + clickedItem.id
            } else {
                playFromList(clickedItem)
            }
        }
    }
    val onItemLongClick = remember {
        { longClickedItem: MediaItem ->
            val selection = latestSelection
            selectedItemIds = if (longClickedItem.id in selection) selection - longClickedItem.id else selection + longClickedItem.id
        }
    }
    val onItemMoreClick = remember {
        { item: MediaItem -> activeBottomSheetItemId = item.id }
    }
    val dividerColor = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)

    androidx.compose.runtime.LaunchedEffect(isSelectionActive) {
        onSelectionModeActiveChanged(isSelectionActive)
    }

    BackHandler(enabled = selectedItemIds.isNotEmpty() || isSearchActive) {
        if (selectedItemIds.isNotEmpty()) {
            selectedItemIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        }
    }

    // Rename Dialog
    renameDialogItem?.let { itemToRename ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renameDialogItemId = null },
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
                            renameDialogItemId = null
                            selectedItemIds = emptySet()
                        }
                    },
                ) {
                    Text("Rename", color = LumioTheme.colors.primary)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renameDialogItemId = null }) {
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
                playlistTargetItemId = null
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, listOf(target))
                playlistTargetItemId = null
            },
            onDismiss = { playlistTargetItemId = null },
        )
    }

    activeBottomSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { activeBottomSheetItemId = null },
            onPlay = {
                activeBottomSheetItemId = null
                playFromList(item)
            },
            onPlayAsAudio = {
                activeBottomSheetItemId = null
                onPlayAsAudio(item)
            },
            onShare = {
                activeBottomSheetItemId = null
                shareMediaItems(context, listOf(item))
            },
            onAddToPlaylist = {
                activeBottomSheetItemId = null
                playlistTargetItemId = item.id
            },
            onRename = {
                activeBottomSheetItemId = null
                renameDialogItemId = item.id
                renameInputText = item.title
            },
            onOpenWith = {
                activeBottomSheetItemId = null
                org.lumio.core.platform.storage.FileOperationsHelper.openMediaWith(context, item)
            },
            onDelete = {
                activeBottomSheetItemId = null
                onDeleteMediaItem(item)
            },
            onDetails = {
                activeBottomSheetItemId = null
                onMediaDetailsClick(item)
            },
        )
    }

    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarHeightDp = statusBarTopDp + 64.dp
    val density = LocalDensity.current
    val topBarHeightPx = with(density) { topBarHeightDp.toPx() }

    val isTopBarVisible = scrollDrivenState.isBarsVisible || isSelectionActive || isSearchActive || searchQuery.isNotBlank()
    val topBarTranslationY by animateFloatAsState(
        targetValue = if (isTopBarVisible) 0f else -topBarHeightPx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "topBarTranslation",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollDrivenState.nestedScrollConnection),
    ) {
        // Layer 1: Scrollable content (never remeasures on top bar animation)
        if (isLoading && displayedVideos.isEmpty()) {
            MediaListItemSkeleton(modifier = Modifier.padding(top = topBarHeightDp))
        } else if (displayedVideos.isEmpty()) {
            val emptySubtitle = if (isSearchActive && searchQuery.isNotBlank()) "No videos matching '$searchQuery'" else "No videos found on this device."
            EmptyState(
                title = "No Videos",
                description = emptySubtitle,
                modifier = Modifier.padding(top = topBarHeightDp),
            )
        } else {
            when (viewMode) {
                "LIST" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = topBarHeightDp, bottom = listBottomPaddingDp),
                    ) {
                        items(displayedVideos, key = { it.id }, contentType = { "media_list_item" }) { item ->
                            VideoItemRow(
                                item = item,
                                positions = positions,
                                onClick = onItemClick,
                                onLongClick = onItemLongClick,
                                onMoreClick = onItemMoreClick,
                                isSelected = item.id in selectedItemIds,
                                detailed = false,
                            )
                            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                        }
                    }
                }
                "DETAILED" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(top = topBarHeightDp, bottom = listBottomPaddingDp),
                    ) {
                        items(displayedVideos, key = { it.id }, contentType = { "media_detailed_list_item" }) { item ->
                            VideoItemRow(
                                item = item,
                                positions = positions,
                                onClick = onItemClick,
                                onLongClick = onItemLongClick,
                                onMoreClick = onItemMoreClick,
                                isSelected = item.id in selectedItemIds,
                                detailed = true,
                            )
                            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                        }
                    }
                }
                "GRID_2" -> {
                    val configuration = LocalConfiguration.current
                    LazyVerticalGrid(
                        state = gridState,
                        columns = if (configuration.screenWidthDp >= 600) GridCells.Adaptive(minSize = 200.dp) else GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = topBarHeightDp + 8.dp,
                            bottom = listBottomPaddingDp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(displayedVideos, key = { it.id }, contentType = { "media_card_grid2" }) { item ->
                            VideoItemCard(
                                item = item,
                                positions = positions,
                                onClick = onItemClick,
                                onLongClick = onItemLongClick,
                                onMoreClick = onItemMoreClick,
                                isSelected = item.id in selectedItemIds,
                                format = CardFormat.LANDSCAPE,
                            )
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(
                            top = topBarHeightDp + 2.dp,
                            bottom = listBottomPaddingDp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(displayedVideos, key = { it.id }, contentType = { "media_card" }) { item ->
                            VideoItemCard(
                                item = item,
                                positions = positions,
                                onClick = onItemClick,
                                onLongClick = onItemLongClick,
                                onMoreClick = onItemMoreClick,
                                isSelected = item.id in selectedItemIds,
                                format = CardFormat.SQUARE,
                            )
                        }
                    }
                }
            }
        }

        // Layer 2: Top bar overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { translationY = topBarTranslationY }
                .background(LumioTheme.colors.background),
        ) {
            if (isSelectionActive) {
                MultiSelectTopBar(
                    selectedCount = selectedItemIds.size,
                    totalCount = videos.size,
                    onClearSelection = { selectedItemIds = emptySet() },
                    onToggleSelectAll = {
                        selectedItemIds = if (selectedItemIds.size == videos.size) emptySet() else videos.map { it.id }.toSet()
                    },
                    onShare = {
                        val selected = videos.filter { it.id in selectedItemIds }
                        shareMediaItems(context, selected)
                        selectedItemIds = emptySet()
                    },
                    onAddToPlaylist = {
                        batchPlaylistTargetItems = videos.filter { it.id in selectedItemIds }
                    },
                    onDelete = {
                        val selected = videos.filter { it.id in selectedItemIds }
                        onDeleteMediaItems(selected)
                        selectedItemIds = emptySet()
                    },
                )
            } else {
                LumioTopBar(
                    title = "Videos",
                    subtitle = "${videos.size} videos",
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onSearchActiveChange = { isSearchActive = it },
                    searchPlaceholder = "Search videos & folders...",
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
                                contentDescription = "Search Videos",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }

                        IconButton(
                            onClick = {
                                val nextMode = when (viewMode) {
                                    "GRID" -> "GRID_2"
                                    "GRID_2" -> "LIST"
                                    "LIST" -> "DETAILED"
                                    else -> "GRID"
                                }
                                onViewModeChange(nextMode)
                            },
                        ) {
                            val icon = when (viewMode) {
                                "GRID_2" -> Icons.Default.GridView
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
                    val singleItem = videos.firstOrNull { it.id in selectedItemIds }
                    if (singleItem != null) {
                        val srcFile = java.io.File(singleItem.path.ifBlank { singleItem.uri })
                        renameInputText = if (srcFile.nameWithoutExtension.isNotBlank()) srcFile.nameWithoutExtension else singleItem.title
                        renameDialogItemId = singleItem.id
                    }
                },
                onShare = {
                    val selected = videos.filter { it.id in selectedItemIds }
                    shareMediaItems(context, selected)
                    selectedItemIds = emptySet()
                },
                onAddToPlaylist = {
                    batchPlaylistTargetItems = videos.filter { it.id in selectedItemIds }
                },
                onDelete = {
                    val selected = videos.filter { it.id in selectedItemIds }
                    onDeleteMediaItems(selected)
                    selectedItemIds = emptySet()
                },
            )
        }
    }
}

@Composable
private fun VideoItemRow(
    item: MediaItem,
    positions: State<Map<String, PlaybackPosition>>,
    onClick: (MediaItem) -> Unit,
    onLongClick: ((MediaItem) -> Unit)?,
    onMoreClick: (MediaItem) -> Unit,
    isSelected: Boolean,
    detailed: Boolean = false,
) {
    val position = positions.value[item.id]
    if (detailed) {
        MediaDetailedListItem(
            mediaItem = item,
            onClick = onClick,
            onLongClick = onLongClick,
            isSelected = isSelected,
            onMoreClick = { onMoreClick(item) },
            position = position,
        )
    } else {
        MediaListItem(
            mediaItem = item,
            onClick = onClick,
            onLongClick = onLongClick,
            isSelected = isSelected,
            onMoreClick = { onMoreClick(item) },
            position = position,
        )
    }
}

@Composable
private fun VideoItemCard(
    item: MediaItem,
    positions: State<Map<String, PlaybackPosition>>,
    onClick: (MediaItem) -> Unit,
    onLongClick: ((MediaItem) -> Unit)?,
    onMoreClick: (MediaItem) -> Unit,
    isSelected: Boolean,
    format: CardFormat,
) {
    val position = positions.value[item.id]
    MediaCard(
        mediaItem = item,
        onClick = onClick,
        onLongClick = onLongClick,
        onMoreClick = { onMoreClick(item) },
        isSelected = isSelected,
        format = format,
        position = position,
    )
}
