package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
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
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.chip.LumioPillFilterChip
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
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.LumioMotion
import androidx.compose.animation.AnimatedContent
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectBottomDock
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import java.io.File
import javax.inject.Inject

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

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val categories = listOf("All", "Movies", "Shows", "Shorts")

    val allVideos: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { list -> list.filter { it.isVideo } }
        .onEach { _isLoading.value = false }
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

    val videoFolders: StateFlow<List<Folder>> = combine(
        allVideos,
        mediaRepository.getFolders(),
    ) { videos, folders ->
        val videoFolderPaths = videos.mapNotNull {
            val path = it.path.ifBlank { it.uri }
            File(path).parent
        }.toSet()
        folders.filter { folder ->
            folder.path in videoFolderPaths || videos.any { it.path.startsWith(folder.path) }
        }.map { folder ->
            val previews = videos.filter { it.folderId == folder.id || it.path.startsWith(folder.path) }
                .take(3).map { it.uri.ifBlank { it.path } }
            folder.copy(previewUris = previews)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.videoViewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences().library.videoViewMode,
        )

    val filteredVideos: StateFlow<List<MediaItem>> = combine(
        allVideos,
        _selectedCategory,
    ) { videos, category ->
        when (category) {
            "Movies" -> videos.filter { it.durationMs >= 40 * 60 * 1000L }
            "Shorts" -> videos.filter {
                val isShortDuration = it.durationMs in 1L..(120 * 1000L)
                val isVertical = (it.height ?: 0) > (it.width ?: 0) && (it.height ?: 0) > 0
                isShortDuration || isVertical
            }
            "Shows" -> videos.filter {
                val title = it.title.lowercase()
                val path = it.path.lowercase()
                title.contains(Regex("""s\d{1,2}e\d{1,2}""")) ||
                    title.contains(Regex("""\d{1,2}x\d{1,2}""")) ||
                    path.contains("/shows/") ||
                    path.contains("/tv/") ||
                    path.contains("/series/")
            }
            else -> videos
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialVideos,
    )

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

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
    onFolderClick: (Folder) -> Unit,
    onSearchClick: (String?) -> Unit,
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: VideosViewModel = hiltViewModel(),
) {
    val videos by viewModel.filteredVideos.collectAsStateWithLifecycle()
    val videoFolders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val positions by viewModel.positions.collectAsStateWithLifecycle()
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

    VideosScreen(
        fromFolders = fromFolders,
        videos = videos,
        folders = videoFolders,
        positions = positions,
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
        onStreamClick = onStreamClick,
        onSettingsClick = onSettingsClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onPlayAsAudio = onPlayAsAudio,
        onSelectionModeActiveChanged = onSelectionModeActiveChanged,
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
    folders: List<Folder>,
    positions: Map<String, PlaybackPosition>,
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
    onStreamClick: () -> Unit = {},
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onSelectionModeActiveChanged: (Boolean) -> Unit = {},
    onDeleteMediaItem: (MediaItem) -> Unit,
    onDeleteMediaItems: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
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
            onPlayAsAudio = {
                activeBottomSheetItem = null
                onPlayAsAudio(item)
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

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        if (selectedItemIds.isNotEmpty()) {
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
                                "GRID" -> "LIST"
                                "LIST" -> "DETAILED"
                                else -> "GRID"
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

        // Category Filter Chips (YouTube style pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
        ) {
            categories.forEach { category ->
                LumioPillFilterChip(
                    selected = category == selectedCategory,
                    onClick = { onCategorySelect(category) },
                    label = category,
                )
            }
        }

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

        AnimatedContent(
            targetState = selectedCategory,
            transitionSpec = {
                val fromIndex = categories.indexOf(initialState).let { if (it >= 0) it else 0 }
                val toIndex = categories.indexOf(targetState).let { if (it >= 0) it else 0 }
                LumioMotion.subTabTransitionSpec(toIndex >= fromIndex)
            },
            label = "videoCategoryContent",
        ) { category ->
            val isFoldersTab = category == "Folders"

            if (isLoading && displayedVideos.isEmpty() && displayedFolders.isEmpty()) {
                if (isFoldersTab) {
                    FoldersSkeleton(viewMode = viewMode)
                } else {
                    MediaListItemSkeleton()
                }
            } else if (isFoldersTab) {
                if (displayedFolders.isEmpty()) {
                    val emptySubtitle = if (isSearchActive && searchQuery.isNotBlank()) "No folders matching '$searchQuery'" else "No folders containing video files found on this device."
                    EmptyState(
                        title = "No Video Folders",
                        description = emptySubtitle,
                    )
                } else {
                    AnimatedContent(
                        targetState = viewMode,
                        transitionSpec = { LumioMotion.viewModeTransitionSpec },
                        label = "videoFoldersViewMode",
                    ) { mode ->
                        when (mode) {
                            "LIST" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedFolders, key = { it.id }, contentType = { "folder_list_item" }) { folder ->
                                        FolderListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                            modifier = Modifier.animateItem(),
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedFolders, key = { it.id }, contentType = { "folder_detailed_list_item" }) { folder ->
                                        FolderDetailedListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                            modifier = Modifier.animateItem(),
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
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
                                            modifier = Modifier.animateItem(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (displayedVideos.isEmpty()) {
                    val emptySubtitle = if (isSearchActive && searchQuery.isNotBlank()) "No videos matching '$searchQuery'" else "No videos matching '$category' found on this device."
                    EmptyState(
                        title = "No $category Videos",
                        description = emptySubtitle,
                    )
                } else {
                    AnimatedContent(
                        targetState = viewMode,
                        transitionSpec = { LumioMotion.viewModeTransitionSpec },
                        label = "videoItemsViewMode",
                    ) { mode ->
                        when (mode) {
                            "LIST" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedVideos, key = { it.id }, contentType = { "media_list_item" }) { item ->
                                        MediaListItem(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            onMoreClick = { activeBottomSheetItem = item },
                                            position = positions[item.id],
                                            modifier = Modifier.animateItem(),
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(displayedVideos, key = { it.id }, contentType = { "media_detailed_list_item" }) { item ->
                                        MediaDetailedListItem(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            onMoreClick = { activeBottomSheetItem = item },
                                            position = positions[item.id],
                                            modifier = Modifier.animateItem(),
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(160.dp),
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
                                    items(displayedVideos, key = { it.id }, contentType = { "media_card" }) { item ->
                                        MediaCard(
                                            mediaItem = item,
                                            onClick = { clickedItem ->
                                                if (selectedItemIds.isNotEmpty()) {
                                                    selectedItemIds = if (clickedItem.id in selectedItemIds) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                                } else {
                                                    onMediaClick(clickedItem)
                                                }
                                            },
                                            onLongClick = { longClickedItem ->
                                                selectedItemIds = if (longClickedItem.id in selectedItemIds) selectedItemIds - longClickedItem.id else selectedItemIds + longClickedItem.id
                                            },
                                            isSelected = item.id in selectedItemIds,
                                            format = CardFormat.LANDSCAPE,
                                            position = positions[item.id],
                                            modifier = Modifier.animateItem(),
                                        )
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
                    val singleItem = videos.firstOrNull { it.id in selectedItemIds }
                    if (singleItem != null) {
                        val srcFile = java.io.File(singleItem.path.ifBlank { singleItem.uri })
                        renameInputText = if (srcFile.nameWithoutExtension.isNotBlank()) srcFile.nameWithoutExtension else singleItem.title
                        renameDialogItem = singleItem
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
