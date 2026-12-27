@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package org.lumio.feature.playlists

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.model.playlist.M3uHelper
import org.lumio.core.designsystem.component.card.PlaylistArtworkCollage
import org.lumio.core.designsystem.component.screen.LumioScreen
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.common.util.CountLabel
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.topbar.MultiSelectTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playlist.Playlist
import org.lumio.data.repository.MediaRepository
import org.lumio.media.playback.api.PlaybackEngine
import kotlin.time.Duration
import javax.inject.Inject

enum class PlaylistSortOrder(val label: String) {
    MANUAL("Custom Order"),
    TITLE_ASC("Title (A-Z)"),
    TITLE_DESC("Title (Z-A)"),
    ARTIST_ASC("Artist"),
    DURATION_DESC("Duration (Longest)"),
    DURATION_ASC("Duration (Shortest)"),
    DATE_ADDED_DESC("Recently Added"),
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialPlaylistId: String = savedStateHandle.get<String>("playlistId") ?: ""
    private val _playlistId = MutableStateFlow(initialPlaylistId)

    fun setPlaylistId(id: String) {
        if (id.isNotBlank() && _playlistId.value != id) {
            _playlistId.value = id
        }
    }

    val playlist: StateFlow<Playlist?> = _playlistId.flatMapLatest { id ->
        if (id.isBlank()) kotlinx.coroutines.flow.flowOf(null)
        else mediaRepository.getPlaylist(id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    val items: StateFlow<List<MediaItem>> = _playlistId.flatMapLatest { id ->
        if (id.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList())
        else mediaRepository.getPlaylistItems(id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val allMedia: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun playQueue(startIndex: Int = 0, shuffle: Boolean = false) {
        val currentItems = items.value
        if (currentItems.isEmpty()) return
        val listToPlay = if (shuffle) currentItems.shuffled() else currentItems
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, listToPlay.lastIndex)
        val targetItem = listToPlay[targetIndex]
        viewModelScope.launch {
            playbackEngine.load(targetItem, listToPlay, Duration.ZERO)
            playbackEngine.play()
        }
    }

    fun playQueueWithItems(itemsToPlay: List<MediaItem>, startIndex: Int = 0) {
        if (itemsToPlay.isEmpty()) return
        val targetIndex = startIndex.coerceIn(0, itemsToPlay.lastIndex)
        val targetItem = itemsToPlay[targetIndex]
        viewModelScope.launch {
            playbackEngine.load(targetItem, itemsToPlay, Duration.ZERO)
            playbackEngine.play()
        }
    }

    fun addItems(mediaItemIds: List<String>) {
        if (mediaItemIds.isEmpty()) return
        viewModelScope.launch {
            mediaRepository.addMediaListToPlaylist(_playlistId.value, mediaItemIds)
        }
    }

    fun removeItem(mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.removeMediaFromPlaylist(_playlistId.value, mediaItemId)
        }
    }

    fun removeItems(mediaItemIds: Set<String>) {
        if (mediaItemIds.isEmpty()) return
        viewModelScope.launch {
            mediaItemIds.forEach { id ->
                mediaRepository.removeMediaFromPlaylist(_playlistId.value, id)
            }
        }
    }

    fun renamePlaylist(newTitle: String) {
        viewModelScope.launch {
            mediaRepository.renamePlaylist(_playlistId.value, newTitle)
        }
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            mediaRepository.reorderPlaylistItems(_playlistId.value, fromIndex, toIndex)
        }
    }

    fun deletePlaylist(onDeleted: () -> Unit) {
        viewModelScope.launch {
            mediaRepository.deletePlaylist(_playlistId.value)
            onDeleted()
        }
    }
}

@Composable
fun PlaylistDetailRoute(
    playlistId: String,
    onMediaClick: (MediaItem, List<String>?) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlaylistDetailViewModel = hiltViewModel(),
) {
    androidx.compose.runtime.LaunchedEffect(playlistId) {
        if (playlistId.isNotBlank()) {
            viewModel.setPlaylistId(playlistId)
        }
    }

    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/x-mpegurl"),
    ) { uri: Uri? ->
        if (uri != null && playlist != null) {
            try {
                val content = M3uHelper.generateM3u8(playlist!!.title, items)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.bufferedWriter().use { writer ->
                        writer.write(content)
                    }
                }
                Toast.makeText(context, "Exported ${playlist!!.title}.m3u8", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    PlaylistDetailScreen(
        playlist = playlist,
        items = items,
        allMedia = allMedia,
        onMediaClick = { item ->
            val index = items.indexOfFirst { it.id == item.id }
            viewModel.playQueue(startIndex = if (index >= 0) index else 0)
            onMediaClick(item, items.map { it.id })
        },
        onPlayAll = {
            viewModel.playQueue(startIndex = 0)
            items.firstOrNull()?.let { onMediaClick(it, items.map { m -> m.id }) }
        },
        onShuffleAll = {
            val shuffled = items.shuffled()
            val firstItem = shuffled.firstOrNull()
            if (firstItem != null) {
                viewModel.playQueueWithItems(shuffled)
                onMediaClick(firstItem, shuffled.map { it.id })
            }
        },
        onAddItems = viewModel::addItems,
        onRemoveItem = viewModel::removeItem,
        onRemoveItems = viewModel::removeItems,
        onRenamePlaylist = viewModel::renamePlaylist,
        onMoveItem = viewModel::moveItem,
        onDeletePlaylist = { viewModel.deletePlaylist(onBackClick) },
        onExportM3u = {
            exportLauncher.launch("${playlist?.title ?: "playlist"}.m3u8")
        },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun PlaylistDetailScreen(
    playlist: Playlist?,
    items: List<MediaItem>,
    allMedia: List<MediaItem> = emptyList(),
    onMediaClick: (MediaItem) -> Unit,
    onAddItems: (List<String>) -> Unit = {},
    onRemoveItem: (String) -> Unit = {},
    onRemoveItems: (Set<String>) -> Unit = {},
    onRenamePlaylist: (String) -> Unit = {},
    onDeletePlaylist: () -> Unit,
    onExportM3u: () -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAll: () -> Unit = { items.firstOrNull()?.let(onMediaClick) },
    onShuffleAll: () -> Unit = { items.shuffled().firstOrNull()?.let(onMediaClick) },
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
) {
    val haptic = LocalHapticFeedback.current
    val headerArtSize = if (LocalConfiguration.current.screenWidthDp < 360) 56.dp else 72.dp
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTitleInput by remember { mutableStateOf("") }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf(emptySet<String>()) }
    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf(PlaylistSortOrder.MANUAL) }
    var showSortMenu by remember { mutableStateOf(false) }

    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter { item ->
            item.title.contains(searchQuery, ignoreCase = true) ||
                (item.artist?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.album?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    val displayedItems = remember(filteredItems, sortOrder) {
        when (sortOrder) {
            PlaylistSortOrder.MANUAL -> filteredItems
            PlaylistSortOrder.TITLE_ASC -> filteredItems.sortedBy { it.title.lowercase() }
            PlaylistSortOrder.TITLE_DESC -> filteredItems.sortedByDescending { it.title.lowercase() }
            PlaylistSortOrder.ARTIST_ASC -> filteredItems.sortedBy { it.artist.orEmpty().lowercase() }
            PlaylistSortOrder.DURATION_DESC -> filteredItems.sortedByDescending { it.durationMs }
            PlaylistSortOrder.DURATION_ASC -> filteredItems.sortedBy { it.durationMs }
            PlaylistSortOrder.DATE_ADDED_DESC -> filteredItems.sortedByDescending { it.addedAt }
        }
    }

    val isSelectionMode = selectedItemIds.isNotEmpty()

    // Rename Playlist Dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Rename Playlist",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                OutlinedTextField(
                    value = renameTitleInput,
                    onValueChange = { renameTitleInput = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    shape = LumioTheme.customShapes.control,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameTitleInput.trim()
                        if (trimmed.isNotBlank()) {
                            onRenamePlaylist(trimmed)
                            showRenameDialog = false
                        }
                    },
                ) {
                    Text("Rename", color = LumioTheme.colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }

    // Add Tracks to Playlist Sheet
    if (showAddTracksSheet) {
        AddTracksBottomSheet(
            allMedia = allMedia,
            existingItemIds = remember(items) { items.map { it.id }.toSet() },
            onDismiss = { showAddTracksSheet = false },
            onAddSelected = { addedIds ->
                onAddItems(addedIds)
                showAddTracksSheet = false
            },
        )
    }

    LumioScreen(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSelectionMode) {
                MultiSelectTopBar(
                    selectedCount = selectedItemIds.size,
                    totalCount = items.size,
                    onClearSelection = { selectedItemIds = emptySet() },
                    onToggleSelectAll = {
                        selectedItemIds = if (selectedItemIds.size == items.size) {
                            emptySet()
                        } else {
                            items.map { it.id }.toSet()
                        }
                    },
                )
            } else {
                LumioTopBar(
                    title = playlist?.title ?: "Playlist",
                    onBackClick = onBackClick,
                    actions = {
                        IconButton(onClick = {
                            isSearchVisible = !isSearchVisible
                            if (!isSearchVisible) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search tracks",
                                tint = if (isSearchVisible) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                        if (playlist?.isSmart != true) {
                            IconButton(onClick = { showAddTracksSheet = true }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Tracks",
                                    tint = LumioTheme.colors.primary,
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort Options",
                                    tint = if (sortOrder != PlaylistSortOrder.MANUAL) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                            ) {
                                PlaylistSortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = order.label,
                                                    fontWeight = if (sortOrder == order) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (sortOrder == order) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                                )
                                                if (sortOrder == order) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = LumioTheme.colors.primary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            sortOrder = order
                                            showSortMenu = false
                                        },
                                    )
                                }
                            }
                        }
                        if (playlist?.isSmart != true) {
                            IconButton(onClick = {
                                renameTitleInput = playlist?.title.orEmpty()
                                showRenameDialog = true
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Rename Playlist",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Playlist",
                                    tint = LumioTheme.colors.error,
                                )
                            }
                        }
                    },
                )

                AnimatedVisibility(
                    visible = isSearchVisible && !isSelectionMode,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter tracks in playlist...", style = LumioTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = LumioTheme.customShapes.pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LumioTheme.colors.surfaceContainerHigh,
                            unfocusedContainerColor = LumioTheme.colors.surfaceContainerHigh,
                            focusedBorderColor = LumioTheme.colors.primary.copy(alpha = 0.5f),
                            unfocusedBorderColor = Color.Transparent,
                        ),
                    )
                }
            }

            if (playlist == null && items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LumioTheme.colors.primary)
                }
            } else {
                val totalDurationMs = remember(items) { items.sumOf { it.durationMs } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = LumioTheme.spacing.marginMobile,
                        end = LumioTheme.spacing.marginMobile,
                        top = 8.dp,
                        bottom = (if (isSelectionMode) 88.dp else 16.dp) + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Playlist Header Card
                    item(key = "header") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = LumioTheme.customShapes.cardLarge,
                            color = LumioTheme.colors.surfaceContainer,
                            border = if (LumioTheme.cardGlassmorphism) {
                                BorderStroke(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.32f),
                                            Color.White.copy(alpha = 0.08f),
                                        ),
                                    ),
                                )
                            } else null,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PlaylistArtworkCollage(
                                        artworkUris = playlist?.artworkUris?.ifEmpty { null }
                                            ?: items.map { it.uri.ifBlank { it.path } }.filter { it.isNotBlank() }.take(4),
                                        modifier = Modifier.size(headerArtSize),
                                    )

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = playlist?.title ?: "Untitled Playlist",
                                                style = LumioTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                                color = LumioTheme.colors.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (playlist?.isSmart == true) {
                                                Surface(
                                                    color = LumioTheme.colors.primaryContainer.copy(alpha = 0.7f),
                                                    shape = RoundedCornerShape(4.dp),
                                                ) {
                                                    Text(
                                                        text = "Smart",
                                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = LumioTheme.colors.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${CountLabel.tracks(items.size)} • ${TimeFormatter.formatDuration(totalDurationMs)}",
                                            style = LumioTheme.typography.bodyMedium,
                                            color = LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }

                                    if (playlist?.isSmart != true) {
                                        IconButton(
                                            onClick = {
                                                renameTitleInput = playlist?.title.orEmpty()
                                                showRenameDialog = true
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Rename",
                                                tint = LumioTheme.colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (items.isNotEmpty()) {
                                        Button(
                                            onClick = onPlayAll,
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                            shape = LumioTheme.customShapes.pill,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = LumioTheme.colors.primary,
                                                contentColor = LumioTheme.colors.onPrimary,
                                            ),
                                        ) {
                                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Play All",
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onShuffleAll,
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                            shape = LumioTheme.customShapes.pill,
                                            border = null,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = LumioTheme.colors.surfaceContainerHigh,
                                                contentColor = LumioTheme.colors.onSurface,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = LumioTheme.colors.primary,
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Shuffle",
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                        }
                                    }

                                    if (playlist?.isSmart != true) {
                                        OutlinedButton(
                                            onClick = { showAddTracksSheet = true },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier
                                                .weight(if (items.isNotEmpty()) 1f else 2f)
                                                .height(44.dp),
                                            shape = LumioTheme.customShapes.pill,
                                            border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.4f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = LumioTheme.colors.primary.copy(alpha = 0.08f),
                                                contentColor = LumioTheme.colors.primary,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Add Tracks",
                                                modifier = Modifier.weight(1f, fill = false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (items.isNotEmpty()) {
                        item(key = "sort_controls_bar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "Found ${displayedItems.size} of ${items.size} tracks"
                                    } else {
                                        CountLabel.tracks(items.size)
                                    },
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 8.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = LumioTheme.typography.labelMedium,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )

                                Surface(
                                    shape = LumioTheme.customShapes.pill,
                                    color = if (sortOrder != PlaylistSortOrder.MANUAL) LumioTheme.colors.primary.copy(alpha = 0.14f) else LumioTheme.colors.surfaceContainerHigh,
                                    onClick = { showSortMenu = true },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Sort,
                                            contentDescription = null,
                                            tint = if (sortOrder != PlaylistSortOrder.MANUAL) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = sortOrder.label,
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = if (sortOrder != PlaylistSortOrder.MANUAL) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        item(key = "empty") {
                            EmptyState(
                                title = "Playlist is Empty",
                                description = "Add audio or video tracks from your library.",
                                actionLabel = "Add Tracks",
                                onActionClick = { showAddTracksSheet = true },
                            )
                        }
                    } else if (displayedItems.isEmpty()) {
                        item(key = "no_search_results") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "No tracks match \"$searchQuery\"",
                                        style = LumioTheme.typography.titleMedium,
                                        color = LumioTheme.colors.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { searchQuery = "" }) {
                                        Text("Clear search", color = LumioTheme.colors.primary)
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(displayedItems, key = { index, item -> "${item.id}_$index" }) { index, item ->
                            val isSelected = item.id in selectedItemIds

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(LumioTheme.customShapes.mediaCard)
                                    .combinedClickable(
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedItemIds = if (isSelected) {
                                                    selectedItemIds - item.id
                                                } else {
                                                    selectedItemIds + item.id
                                                }
                                            } else {
                                                onMediaClick(item)
                                            }
                                        },
                                        onLongClick = if (playlist?.isSmart == true) null else {
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedItemIds = if (isSelected) {
                                                    selectedItemIds - item.id
                                                } else {
                                                    selectedItemIds + item.id
                                                }
                                            }
                                        },
                                    )
                                    .background(
                                        if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.16f)
                                        else LumioTheme.colors.surfaceContainer,
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                if (isSelectionMode) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (isSelected) "Selected" else "Not selected",
                                        tint = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant,
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .size(22.dp),
                                    )
                                } else {
                                    Text(
                                        text = "${index + 1}",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.width(26.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 40.dp)
                                        .clip(LumioTheme.customShapes.control),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    MediaArtworkPlaceholder(
                                        mediaItem = item,
                                        modifier = Modifier.fillMaxSize(),
                                        isCompact = true,
                                    )
                                    AsyncImage(
                                        model = item.uri.ifBlank { item.path },
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = TimeFormatter.formatDuration(item.durationMs),
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                    )
                                }

                                if (!isSelectionMode) {
                                    val originalIndex = remember(items, item.id) { items.indexOfFirst { it.id == item.id } }
                                    val isManualOrder = playlist?.isSmart != true && sortOrder == PlaylistSortOrder.MANUAL && searchQuery.isBlank()
                                    var showItemMenu by remember { mutableStateOf(false) }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isManualOrder) {
                                            if (originalIndex > 0) {
                                                IconButton(
                                                    onClick = { onMoveItem(originalIndex, originalIndex - 1) },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Move Up",
                                                        tint = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            if (originalIndex in 0 until items.lastIndex) {
                                                IconButton(
                                                    onClick = { onMoveItem(originalIndex, originalIndex + 1) },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Move Down",
                                                        tint = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }

                                        if (playlist?.isSmart != true || isManualOrder) {
                                            Box {
                                                IconButton(
                                                    onClick = { showItemMenu = true },
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.MoreVert,
                                                        contentDescription = "Track Options",
                                                        tint = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }

                                                DropdownMenu(
                                                    expanded = showItemMenu,
                                                    onDismissRequest = { showItemMenu = false },
                                                ) {
                                                    if (isManualOrder && originalIndex > 0) {
                                                        DropdownMenuItem(
                                                            text = { Text("Move to Top") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.KeyboardArrowUp,
                                                                    contentDescription = null,
                                                                )
                                                            },
                                                            onClick = {
                                                                showItemMenu = false
                                                                onMoveItem(originalIndex, 0)
                                                            },
                                                        )
                                                    }
                                                    if (isManualOrder && originalIndex in 0 until items.lastIndex) {
                                                        DropdownMenuItem(
                                                            text = { Text("Move to Bottom") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                                    contentDescription = null,
                                                                )
                                                            },
                                                            onClick = {
                                                                showItemMenu = false
                                                                onMoveItem(originalIndex, items.lastIndex)
                                                            },
                                                        )
                                                    }
                                                    if (playlist?.isSmart != true) {
                                                        DropdownMenuItem(
                                                            text = { Text("Remove from Playlist", color = LumioTheme.colors.error) },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.DeleteOutline,
                                                                    contentDescription = null,
                                                                    tint = LumioTheme.colors.error,
                                                                )
                                                            },
                                                            onClick = {
                                                                showItemMenu = false
                                                                onRemoveItem(item.id)
                                                            },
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
                }
            }
        }

        // Selection Bottom Bar for batch removals
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            LumioSelectionBottomBar(
                selectedCount = selectedItemIds.size,
                onShare = {},
                onAddToPlaylist = {},
                onDelete = {
                    onRemoveItems(selectedItemIds)
                    selectedItemIds = emptySet()
                },
            )
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Delete Playlist?",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                Text(
                    "Are you sure you want to delete '${playlist?.title ?: "this playlist"}'? Files on your device will not be deleted.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePlaylist()
                    },
                ) {
                    Text("Delete", color = LumioTheme.colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }
}

@Composable
private fun AddTracksBottomSheet(
    allMedia: List<MediaItem>,
    existingItemIds: Set<String>,
    onDismiss: () -> Unit,
    onAddSelected: (List<String>) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }

    val filteredList = remember(allMedia, searchQuery) {
        if (searchQuery.isBlank()) allMedia
        else allMedia.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                (it.artist?.contains(searchQuery, ignoreCase = true) == true) ||
                (it.album?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Add Tracks",
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search library...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                },
                singleLine = true,
                shape = LumioTheme.customShapes.control,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumioTheme.colors.primary,
                    unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                ),
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(filteredList, key = { it.id }) { item ->
                    val isAlreadyIn = item.id in existingItemIds
                    val isChecked = item.id in selectedIds

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(LumioTheme.customShapes.control)
                            .combinedClickable(
                                onClick = {
                                    selectedIds = if (isChecked) selectedIds - item.id else selectedIds + item.id
                                },
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) selectedIds + item.id else selectedIds - item.id
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = LumioTheme.colors.primary,
                            ),
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isAlreadyIn) {
                                    Text(
                                        text = "In playlist • ",
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.primary,
                                    )
                                }
                                Text(
                                    text = item.artist ?: TimeFormatter.formatDuration(item.durationMs),
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onAddSelected(selectedIds.toList()) },
                enabled = selectedIds.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = LumioTheme.customShapes.pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primary,
                    contentColor = LumioTheme.colors.onPrimary,
                ),
            ) {
                Text(
                    text = if (selectedIds.isEmpty()) "Select Tracks to Add" else "Add ${selectedIds.size} ${if (selectedIds.size == 1) "Track" else "Tracks"}",
                    style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
