package org.lumio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.FoldersSkeleton
import org.lumio.core.designsystem.component.state.MediaListItemSkeleton
import org.lumio.core.designsystem.component.state.SearchSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.HorizontalDivider
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.FolderListItem
import org.lumio.core.designsystem.component.card.FolderDetailedListItem
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.UserDataRepository
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.filled.Settings
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.model.playlist.Playlist
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper

import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val items: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .onEach { _isLoading.value = false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
    val folders: StateFlow<List<Folder>> = combine(
        mediaRepository.getFolders(),
        mediaRepository.getAllMedia(),
    ) { folderList, allMedia ->
        folderList.map { folder ->
            val previews = allMedia.filter { it.folderId == folder.id || it.path.startsWith(folder.path) }
                .take(3).map { it.uri.ifBlank { it.path } }
            folder.copy(previewUris = previews)
        }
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
    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.viewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "GRID",
        )

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(mode)
        }
    }

    fun deleteMediaItem(
        item: MediaItem,
        context: android.content.Context,
        onConsentRequired: (androidx.activity.result.IntentSenderRequest) -> Unit,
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

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItemFromDatabaseOnly(itemId)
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

@Composable
fun LibraryRoute(
    initialCategory: String = "All",
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val positions by viewModel.positions.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        itemPendingConsentDelete = null
    }

    val executeDeleteMedia = { item: MediaItem ->
        viewModel.deleteMediaItem(
            item = item,
            context = context,
            onConsentRequired = { request ->
                itemPendingConsentDelete = item.id
                deleteConsentLauncher.launch(request)
            },
            onComplete = {
                android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
            },
        )
    }

    LibraryScreen(
        items = items,
        folders = folders,
        playlists = playlists,
        positions = positions,
        viewMode = viewMode,
        isLoading = isLoading,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
        onDeleteMedia = executeDeleteMedia,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onCreatePlaylistAndAdd = { title, item -> viewModel.createPlaylistAndAddMedia(title, item.id) },
        onSettingsClick = onSettingsClick,
        initialCategory = initialCategory,
        modifier = modifier,
    )
}

enum class LibrarySortOrder(val label: String) {
    DATE_DESC("Date Added (Newest)"),
    NAME_ASC("Name (A-Z)"),
    DURATION_DESC("Duration (Longest)"),
    SIZE_DESC("File Size (Largest)"),
}

@Composable
fun LibraryScreen(
    items: List<MediaItem>,
    folders: List<Folder>,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: String = "All",
    viewMode: String = "GRID",
    isLoading: Boolean = false,
    positions: Map<String, PlaybackPosition> = emptyMap(),
    onViewModeChange: (String) -> Unit = {},
    onDeleteMedia: (MediaItem) -> Unit = {},
    playlists: List<Playlist> = emptyList(),
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, MediaItem) -> Unit = { _, _ -> },
    onSettingsClick: () -> Unit = {},
) {
    val isVideoTab = initialCategory.equals("Videos", ignoreCase = true)
    val isAudioTab = initialCategory.equals("Audio", ignoreCase = true)

    val screenTitle = when {
        isVideoTab -> "Videos"
        isAudioTab -> "Audio"
        else -> "Library"
    }

    val categories = when {
        isVideoTab -> listOf("All", "Movies", "Shows", "Shorts", "Folders")
        isAudioTab -> listOf("All Songs", "Albums", "Artists", "Folders")
        else -> listOf("All", "Videos", "Audio", "Movies", "Shows", "Shorts", "Files")
    }

    var selectedCategory by remember(initialCategory) {
        mutableStateOf(if (isAudioTab) "All Songs" else if (isVideoTab) "All" else initialCategory)
    }

    androidx.compose.runtime.LaunchedEffect(initialCategory) {
        selectedCategory = if (isAudioTab) "All Songs" else if (isVideoTab) "All" else initialCategory
    }

    var sortOrder by remember { mutableStateOf(LibrarySortOrder.DATE_DESC) }
    var showSortDialog by remember { mutableStateOf(false) }
    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var addToPlaylistItem by remember { mutableStateOf<MediaItem?>(null) }
    var localViewModeOverride by remember { mutableStateOf<String?>(null) }
    val effectiveViewMode = localViewModeOverride ?: if (isAudioTab || selectedCategory == "Audio" || selectedCategory == "All Songs") "LIST" else viewMode
    val context = LocalContext.current

    val categoryFiltered = remember(items, selectedCategory, isVideoTab, isAudioTab) {
        when {
            isVideoTab -> {
                when (selectedCategory) {
                    "Movies" -> items.filter { it.isVideo && it.durationMs >= 60 * 60 * 1000L }
                    "Shows" -> items.filter { it.isVideo && (it.title.contains("S0", ignoreCase = true) || it.title.contains("E0", ignoreCase = true)) }
                    "Shorts" -> items.filter { it.isVideo && it.durationMs < 5 * 60 * 1000L }
                    "Folders" -> emptyList()
                    else -> items.filter { it.isVideo }
                }
            }
            isAudioTab -> {
                when (selectedCategory) {
                    "Albums" -> items.filter { it.isAudio }.sortedBy { it.album ?: "" }
                    "Artists" -> items.filter { it.isAudio }.sortedBy { it.artist ?: "" }
                    "Folders" -> emptyList()
                    else -> items.filter { it.isAudio }
                }
            }
            else -> {
                when (selectedCategory) {
                    "Videos" -> items.filter { it.isVideo }
                    "Audio" -> items.filter { it.isAudio }
                    "Movies" -> items.filter { it.isVideo && it.durationMs >= 60 * 60 * 1000L }
                    "Shows" -> items.filter { it.isVideo && (it.title.contains("S0", ignoreCase = true) || it.title.contains("E0", ignoreCase = true)) }
                    "Shorts" -> items.filter { it.isVideo && it.durationMs < 5 * 60 * 1000L }
                    else -> items
                }
            }
        }
    }

    val filteredItems = remember(categoryFiltered, sortOrder) {
        when (sortOrder) {
            LibrarySortOrder.DATE_DESC -> categoryFiltered.sortedByDescending { it.addedAt }
            LibrarySortOrder.NAME_ASC -> categoryFiltered.sortedBy { it.title.lowercase() }
            LibrarySortOrder.DURATION_DESC -> categoryFiltered.sortedByDescending { it.durationMs }
            LibrarySortOrder.SIZE_DESC -> categoryFiltered.sortedByDescending { it.sizeBytes }
        }
    }

    if (showSortDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(text = "Sort Media By", style = LumioTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (order in LibrarySortOrder.values()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sortOrder = order
                                    showSortDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = order.label,
                                style = LumioTheme.typography.bodyLarge,
                                color = if (sortOrder == order) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            if (sortOrder == order) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showSortDialog = false }) {
                    Text("Close", color = LumioTheme.colors.primary)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(
            title = screenTitle,
            actions = {
                // View Mode Toggle Button
                IconButton(
                    onClick = {
                        val nextMode = when (effectiveViewMode) {
                            "GRID" -> "LIST"
                            "LIST" -> "DETAILED"
                            else -> "GRID"
                        }
                        localViewModeOverride = nextMode
                        onViewModeChange(nextMode)
                    },
                ) {
                    val icon = when (effectiveViewMode) {
                        "LIST" -> Icons.AutoMirrored.Filled.ViewList
                        "DETAILED" -> Icons.Default.ViewStream
                        else -> Icons.Default.GridView
                    }
                    val description = when (effectiveViewMode) {
                        "LIST" -> "View Mode: List"
                        "DETAILED" -> "View Mode: Detailed"
                        else -> "View Mode: Grid"
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = description,
                        tint = LumioTheme.colors.onSurface,
                    )
                }

                IconButton(onClick = { showSortDialog = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Sort",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            },
        )

        // Category Filter Chips
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
        ) {
            items(categories) { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = category },
                    label = { Text(text = category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primaryContainer,
                        selectedLabelColor = LumioTheme.colors.onPrimaryContainer,
                        containerColor = LumioTheme.colors.surfaceContainer,
                        labelColor = LumioTheme.colors.onSurfaceVariant,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

        val listBottomPadding = 168.dp

        val isFoldersCategory = selectedCategory == "Files" || selectedCategory == "Folders"
        val displayedFolders = remember(folders, isAudioTab, isVideoTab, items) {
            if (isAudioTab) {
                val audioFolderIds = items.filter { it.isAudio }.map { it.folderId }.toSet()
                val filtered = folders.filter { it.id in audioFolderIds }
                if (filtered.isNotEmpty()) filtered else folders
            } else if (isVideoTab) {
                val videoFolderIds = items.filter { it.isVideo }.map { it.folderId }.toSet()
                val filtered = folders.filter { it.id in videoFolderIds }
                if (filtered.isNotEmpty()) filtered else folders
            } else {
                folders
            }
        }

        if (isFoldersCategory) {
            if (isLoading && displayedFolders.isEmpty()) {
                FoldersSkeleton(viewMode = effectiveViewMode)
            } else if (displayedFolders.isEmpty()) {
                EmptyState(title = "No folders found", description = "No media folders were discovered on device.")
            } else {
                when (effectiveViewMode) {
                    "LIST" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(displayedFolders, key = { it.id }, contentType = { "folder_item" }) { folder ->
                                FolderListItem(folder = folder, onClick = onFolderClick)
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    "DETAILED" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(displayedFolders, key = { it.id }, contentType = { "folder_detailed_item" }) { folder ->
                                FolderDetailedListItem(folder = folder, onClick = onFolderClick)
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
                                top = LumioTheme.spacing.marginMobile,
                                bottom = listBottomPadding,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        ) {
                            items(displayedFolders, key = { it.id }, contentType = { "folder_card" }) { folder ->
                                FolderCard(folder = folder, onClick = onFolderClick)
                            }
                        }
                    }
                }
            }
        } else {
            if (isAudioTab && filteredItems.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { filteredItems.firstOrNull()?.let(onMediaClick) },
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
                        onClick = { filteredItems.shuffled().firstOrNull()?.let(onMediaClick) },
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
                Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
            }
            if (isLoading && filteredItems.isEmpty()) {
                when (effectiveViewMode) {
                    "LIST", "DETAILED" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(8) {
                                MediaListItemSkeleton()
                            }
                        }
                    }
                    else -> {
                        SearchSkeleton()
                    }
                }
            } else if (filteredItems.isEmpty()) {
                val emptyTitle = when (selectedCategory) {
                    "Audio" -> "No audio files found"
                    "Videos" -> "No videos found"
                    else -> "No media in $selectedCategory"
                }
                val emptyDesc = when (selectedCategory) {
                    "Audio" -> "Scan your device to discover MP3, FLAC, WAV, and M4A audio tracks."
                    "Videos" -> "Scan your device to discover MP4, MKV, WebM, and video files."
                    else -> "Try selecting a different category or rescan media."
                }
                EmptyState(title = emptyTitle, description = emptyDesc)
            } else {
                when (effectiveViewMode) {
                    "LIST" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_item" }) { item ->
                                MediaListItem(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                    position = positions[item.id] ?: positions[item.path],
                                    onMoreClick = { actionSheetItem = item },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    "DETAILED" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_detailed_item" }) { item ->
                                MediaDetailedListItem(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                    position = positions[item.id] ?: positions[item.path],
                                    onMoreClick = { actionSheetItem = item },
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
                                top = LumioTheme.spacing.marginMobile,
                                bottom = listBottomPadding,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_card" }) { item ->
                                MediaCard(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                    onLongClick = { actionSheetItem = it },
                                    position = positions[item.id] ?: positions[item.path],
                                    format = if (item.isAudio) CardFormat.POSTER else CardFormat.LANDSCAPE,
                                )
                            }
                        }
                    }
                }
            }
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
            onShare = {
                actionSheetItem = null
                shareMediaItems(context, listOf(item))
            },
            onOpenWith = {
                actionSheetItem = null
                org.lumio.core.platform.storage.FileOperationsHelper.openMediaWith(context, item)
            },
            onAddToPlaylist = {
                actionSheetItem = null
                addToPlaylistItem = item
            },
            onDetails = {
                actionSheetItem = null
            },
            onDelete = {
                actionSheetItem = null
                onDeleteMedia(item)
            },
        )
    }

    addToPlaylistItem?.let { item ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, item)
                addToPlaylistItem = null
            },
            onCreatePlaylist = { title ->
                onCreatePlaylistAndAdd(title, item)
                addToPlaylistItem = null
            },
            onDismiss = { addToPlaylistItem = null },
        )
    }
}
