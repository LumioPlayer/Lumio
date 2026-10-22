@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package org.lumio.feature.playlists

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    onMediaClick: (MediaItem) -> Unit,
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

    PlaylistDetailScreen(
        playlist = playlist,
        items = items,
        allMedia = allMedia,
        onMediaClick = { item ->
            val index = items.indexOfFirst { it.id == item.id }
            viewModel.playQueue(startIndex = if (index >= 0) index else 0)
            onMediaClick(item)
        },
        onPlayAll = {
            viewModel.playQueue(startIndex = 0)
            items.firstOrNull()?.let(onMediaClick)
        },
        onShuffleAll = {
            viewModel.playQueue(shuffle = true)
            items.firstOrNull()?.let(onMediaClick)
        },
        onAddItems = viewModel::addItems,
        onRemoveItem = viewModel::removeItem,
        onRemoveItems = viewModel::removeItems,
        onRenamePlaylist = viewModel::renamePlaylist,
        onMoveItem = viewModel::moveItem,
        onDeletePlaylist = { viewModel.deletePlaylist(onBackClick) },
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
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAll: () -> Unit = { items.firstOrNull()?.let(onMediaClick) },
    onShuffleAll: () -> Unit = { items.shuffled().firstOrNull()?.let(onMediaClick) },
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
) {
    val haptic = LocalHapticFeedback.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTitleInput by remember { mutableStateOf("") }
    var showAddTracksSheet by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf(emptySet<String>()) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
    ) {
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
                        IconButton(onClick = { showAddTracksSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Tracks",
                                tint = LumioTheme.colors.primary,
                            )
                        }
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
                    },
                )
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
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist?.title ?: "Untitled Playlist",
                                            style = LumioTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${items.size} ${if (items.size == 1) "track" else "tracks"} • ${TimeFormatter.formatDuration(totalDurationMs)}",
                                            style = LumioTheme.typography.bodyMedium,
                                            color = LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }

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

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (items.isNotEmpty()) {
                                        Button(
                                            onClick = onPlayAll,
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
                                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onShuffleAll,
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
                                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { showAddTracksSheet = true },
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
                                            style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
                    } else {
                        itemsIndexed(items, key = { index, item -> "${item.id}_$index" }) { index, item ->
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
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedItemIds = if (isSelected) {
                                                selectedItemIds - item.id
                                            } else {
                                                selectedItemIds + item.id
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (index > 0) {
                                            IconButton(
                                                onClick = { onMoveItem(index, index - 1) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowUp,
                                                    contentDescription = "Move Up",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        if (index < items.lastIndex) {
                                            IconButton(
                                                onClick = { onMoveItem(index, index + 1) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Move Down",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onRemoveItem(item.id) },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Remove",
                                                tint = LumioTheme.colors.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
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
                    .heightIn(max = 360.dp),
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
