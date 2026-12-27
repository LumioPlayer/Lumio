package org.lumio.feature.favorites

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.chip.LumioPillFilterChip
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioSelectionBottomBar
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.tactilePressEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playlist.Playlist
import org.lumio.data.repository.MediaRepository
import org.lumio.media.playback.api.PlaybackEngine
import java.io.File
import javax.inject.Inject
import kotlin.time.Duration

enum class FavoriteMediaFilter {
    ALL,
    VIDEOS,
    AUDIO,
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val playbackEngine: PlaybackEngine,
) : ViewModel() {
    val favorites: StateFlow<List<MediaItem>> = mediaRepository.getFavorites().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val playlists: StateFlow<List<Playlist>> = mediaRepository.getPlaylists().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun playQueue(items: List<MediaItem>, startIndex: Int = 0, shuffle: Boolean = false, onReady: () -> Unit = {}) {
        if (items.isEmpty()) return
        val listToPlay = if (shuffle) items.shuffled() else items
        val targetIndex = if (shuffle) 0 else startIndex.coerceIn(0, listToPlay.lastIndex)
        val targetItem = listToPlay[targetIndex]
        viewModelScope.launch {
            val sameType = listToPlay.filter { if (targetItem.isAudio) it.isAudio else it.isVideo }
            val effectiveTargetIndex = sameType.indexOfFirst { it.id == targetItem.id }.coerceAtLeast(0)
            if (sameType.isNotEmpty()) {
                playbackEngine.load(sameType[effectiveTargetIndex], sameType, Duration.ZERO)
                playbackEngine.play()
            }
            onReady()
        }
    }

    fun toggleFavorite(mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.toggleFavorite(mediaItemId)
        }
    }

    fun batchUnfavorite(ids: Set<String>) {
        viewModelScope.launch {
            ids.forEach { id -> mediaRepository.toggleFavorite(id) }
        }
    }

    fun addMediaListToPlaylist(playlistId: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.addMediaListToPlaylist(playlistId, mediaItemIds)
        }
    }

    fun createPlaylistAndAdd(title: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.createPlaylistWithMedia(title, mediaItemIds)
        }
    }
}

@Composable
fun FavoritesRoute(
    onMediaClick: (MediaItem, List<String>?) -> Unit,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    viewModel: FavoritesViewModel = hiltViewModel(),
) {
    val items by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    FavoritesScreen(
        items = items,
        playlists = playlists,
        onMediaClick = { clickedItem ->
            val idx = items.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
            viewModel.playQueue(items, idx, false) {
                onMediaClick(clickedItem, items.map { it.id })
            }
        },
        onPlayQueue = { list, start, shuffle -> viewModel.playQueue(list, start, shuffle) },
        onToggleFavorite = viewModel::toggleFavorite,
        onBatchUnfavorite = viewModel::batchUnfavorite,
        onAddToPlaylist = { playlist, mediaItems ->
            viewModel.addMediaListToPlaylist(playlist.id, mediaItems.map { it.id })
        },
        onCreatePlaylistAndAdd = { name, mediaItems ->
            viewModel.createPlaylistAndAdd(name, mediaItems.map { it.id })
        },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun FavoritesScreen(
    items: List<MediaItem>,
    playlists: List<Playlist> = emptyList(),
    onMediaClick: (MediaItem) -> Unit,
    onPlayQueue: (List<MediaItem>, Int, Boolean) -> Unit = { _, _, _ -> },
    onToggleFavorite: (String) -> Unit = {},
    onBatchUnfavorite: (Set<String>) -> Unit = {},
    onAddToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, List<MediaItem>) -> Unit = { _, _ -> },
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var viewMode by rememberSaveable { mutableStateOf("GRID") }
    var selectedFilter by remember { mutableStateOf(FavoriteMediaFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf(emptySet<String>()) }
    var batchPlaylistTargetItems by remember { mutableStateOf<List<MediaItem>?>(null) }

    val videoCount = remember(items) { items.count { it.isVideo } }
    val audioCount = remember(items) { items.count { it.isAudio } }

    val filteredItems = remember(items, selectedFilter, searchQuery) {
        items.filter { item ->
            val matchesFilter = when (selectedFilter) {
                FavoriteMediaFilter.ALL -> true
                FavoriteMediaFilter.VIDEOS -> item.isVideo
                FavoriteMediaFilter.AUDIO -> item.isAudio
            }
            val matchesQuery = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                (item.artist?.contains(searchQuery, ignoreCase = true) == true) ||
                (item.album?.contains(searchQuery, ignoreCase = true) == true) ||
                item.folderName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    BackHandler(enabled = selectedItemIds.isNotEmpty()) {
        selectedItemIds = emptySet()
    }

    LumioScreen(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            LumioTopBar(
                title = if (selectedItemIds.isNotEmpty()) "${selectedItemIds.size} Selected" else "Favorites",
                onBackClick = {
                    if (selectedItemIds.isNotEmpty()) {
                        selectedItemIds = emptySet()
                    } else {
                        onBackClick?.invoke()
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        IconButton(onClick = {
                            isSearchVisible = !isSearchVisible
                            if (!isSearchVisible) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search",
                                tint = if (isSearchVisible) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                        }

                        IconButton(
                            onClick = {
                                viewMode = when (viewMode) {
                                    "GRID" -> "LIST"
                                    "LIST" -> "DETAILED"
                                    else -> "GRID"
                                }
                            },
                        ) {
                            val icon = when (viewMode) {
                                "LIST" -> Icons.AutoMirrored.Filled.ViewList
                                "DETAILED" -> Icons.Default.ViewStream
                                else -> Icons.Default.GridView
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Toggle View Mode",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }
                    }
                },
            )

            AnimatedVisibility(visible = isSearchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search favorites...", color = LumioTheme.colors.onSurfaceVariant) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    ),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                )
            }

            if (items.isEmpty()) {
                EmptyState(
                    title = "No favorites yet",
                    description = "Star songs and videos in your library to access them quickly here.",
                    actionLabel = if (onBackClick != null) "Explore Library" else null,
                    onActionClick = onBackClick,
                )
            } else {
                // Category Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LumioPillFilterChip(
                        selected = selectedFilter == FavoriteMediaFilter.ALL,
                        onClick = { selectedFilter = FavoriteMediaFilter.ALL },
                        label = "All (${items.size})",
                    )
                    LumioPillFilterChip(
                        selected = selectedFilter == FavoriteMediaFilter.VIDEOS,
                        onClick = { selectedFilter = FavoriteMediaFilter.VIDEOS },
                        label = "Videos ($videoCount)",
                    )
                    LumioPillFilterChip(
                        selected = selectedFilter == FavoriteMediaFilter.AUDIO,
                        onClick = { selectedFilter = FavoriteMediaFilter.AUDIO },
                        label = "Audio ($audioCount)",
                    )
                }

                // Play All & Shuffle Buttons
                if (filteredItems.isNotEmpty()) {
                    val playAllInteractionSource = remember { MutableInteractionSource() }
                    val shuffleInteractionSource = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val first = filteredItems.firstOrNull() ?: return@Button
                                onPlayQueue(filteredItems, 0, false)
                                onMediaClick(first)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .tactilePressEffect(playAllInteractionSource, pressedScale = LumioMotion.ButtonPressScale),
                            interactionSource = playAllInteractionSource,
                            shape = LumioTheme.customShapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LumioTheme.colors.primary,
                                contentColor = LumioTheme.colors.onPrimary,
                            ),
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Play All",
                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val shuffled = filteredItems.shuffled()
                                val first = shuffled.firstOrNull() ?: return@OutlinedButton
                                onPlayQueue(shuffled, 0, true)
                                onMediaClick(first)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .tactilePressEffect(shuffleInteractionSource, pressedScale = LumioMotion.ButtonPressScale),
                            interactionSource = shuffleInteractionSource,
                            shape = LumioTheme.customShapes.pill,
                            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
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
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shuffle",
                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    EmptyState(
                        title = "No matches found",
                        description = "No favorites match \"$searchQuery\".",
                        actionLabel = "Clear Filter",
                        onActionClick = { searchQuery = "" },
                    )
                } else if (viewMode == "LIST") {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.space8,
                            bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (selectedItemIds.isNotEmpty()) 80.dp else 0.dp,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isSelected = item.id in selectedItemIds
                            MediaListItem(
                                mediaItem = item,
                                onClick = { clickedItem ->
                                    if (selectedItemIds.isNotEmpty()) {
                                        selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                    } else {
                                        onMediaClick(clickedItem)
                                    }
                                },
                                onLongClick = { clickedItem ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                },
                                isSelected = isSelected,
                                onMoreClick = { onToggleFavorite(item.id) },
                            )
                            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                        }
                    }
                } else if (viewMode == "DETAILED") {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.space8,
                            bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (selectedItemIds.isNotEmpty()) 80.dp else 0.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isSelected = item.id in selectedItemIds
                            MediaDetailedListItem(
                                mediaItem = item,
                                onClick = { clickedItem ->
                                    if (selectedItemIds.isNotEmpty()) {
                                        selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                    } else {
                                        onMediaClick(clickedItem)
                                    }
                                },
                                onLongClick = { clickedItem ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                },
                                isSelected = isSelected,
                                onMoreClick = { onToggleFavorite(item.id) },
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.space8,
                            bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + if (selectedItemIds.isNotEmpty()) 80.dp else 0.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isSelected = item.id in selectedItemIds

                            Box(modifier = Modifier.fillMaxWidth()) {
                                MediaCard(
                                    mediaItem = item,
                                    onClick = { clickedItem ->
                                        if (selectedItemIds.isNotEmpty()) {
                                            selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                        } else {
                                            onMediaClick(clickedItem)
                                        }
                                    },
                                    onLongClick = { clickedItem ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedItemIds = if (isSelected) selectedItemIds - clickedItem.id else selectedItemIds + clickedItem.id
                                    },
                                    isSelected = isSelected,
                                    format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                // Direct Unfavorite Star Badge (1-tap unfavorite with haptic response)
                                if (selectedItemIds.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleFavorite(item.id)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = "Remove from Favorites",
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selection Bottom Bar for Batch Operations
        AnimatedVisibility(
            visible = selectedItemIds.isNotEmpty(),
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it },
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
                    onBatchUnfavorite(selectedItemIds)
                    selectedItemIds = emptySet()
                },
            )
        }
    }

    batchPlaylistTargetItems?.let { targetList ->
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onDismiss = { batchPlaylistTargetItems = null },
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, targetList)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, targetList)
                batchPlaylistTargetItems = null
                selectedItemIds = emptySet()
            },
        )
    }
}

private fun shareMediaItems(context: Context, items: List<MediaItem>) {
    val uris = items.mapNotNull {
        try {
            if (it.uri.isNotBlank()) Uri.parse(it.uri)
            else Uri.fromFile(File(it.path))
        } catch (_: Exception) {
            null
        }
    }
    if (uris.isEmpty()) return
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = items.first().mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, uris.first())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
    }
    context.startActivity(Intent.createChooser(intent, "Share Media"))
}
