package org.lumio.feature.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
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

    fun removeItem(mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.removeMediaFromPlaylist(_playlistId.value, mediaItemId)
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

    PlaylistDetailScreen(
        playlist = playlist,
        items = items,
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
        onRemoveItem = viewModel::removeItem,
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
    onMediaClick: (MediaItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAll: () -> Unit = { items.firstOrNull()?.let(onMediaClick) },
    onShuffleAll: () -> Unit = { items.shuffled().firstOrNull()?.let(onMediaClick) },
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        LumioTopBar(
            title = playlist?.title ?: "Playlist",
            onBackClick = onBackClick,
            actions = {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Playlist",
                        tint = LumioTheme.colors.error,
                    )
                }
            },
        )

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
                    bottom = 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Playlist Header Card
                item(key = "header") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = LumioTheme.customShapes.cardLarge,
                        color = LumioTheme.colors.surfaceContainer,
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                        ) {
                            Text(
                                text = playlist?.title ?: "Untitled Playlist",
                                style = LumioTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${items.size} tracks • ${TimeFormatter.formatDuration(totalDurationMs)}",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )

                            if (items.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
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
                                        Spacer(modifier = Modifier.width(6.dp))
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
                                        border = BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.5f),
                                            contentColor = LumioTheme.colors.onSurface,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Shuffle",
                                            style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (items.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = "Playlist is Empty",
                            description = "Add media items from your library or folder browser using the item action menu.",
                        )
                    }
                } else {
                    itemsIndexed(items, key = { index, item -> "${item.id}_$index" }) { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(LumioTheme.customShapes.mediaCard)
                                .clickable { onMediaClick(item) }
                                .background(LumioTheme.colors.surfaceContainer.copy(alpha = 0.6f))
                                .border(BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)), LumioTheme.customShapes.mediaCard)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.width(26.dp),
                            )

                            Box(
                                modifier = Modifier
                                    .size(width = 56.dp, height = 40.dp)
                                    .clip(LumioTheme.customShapes.control)
                                    .background(LumioTheme.colors.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp),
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
