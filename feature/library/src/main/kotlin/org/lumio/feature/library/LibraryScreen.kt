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
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
import org.lumio.data.repository.UserDataRepository
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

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
    val folders: StateFlow<List<Folder>> = mediaRepository.getFolders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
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
}

@Composable
fun LibraryRoute(
    initialCategory: String = "All",
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    LibraryScreen(
        items = items,
        folders = folders,
        viewMode = viewMode,
        isLoading = isLoading,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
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
    onViewModeChange: (String) -> Unit = {},
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var sortOrder by remember { mutableStateOf(LibrarySortOrder.DATE_DESC) }
    var showSortDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Videos", "Audio", "Movies", "Shows", "Shorts", "Files")

    val categoryFiltered = remember(items, selectedCategory) {
        when (selectedCategory) {
            "Videos" -> items.filter { it.isVideo }
            "Audio" -> items.filter { it.isAudio }
            "Movies" -> items.filter { it.isVideo && it.durationMs >= 60 * 60 * 1000L }
            "Shows" -> items.filter { it.isVideo && (it.title.contains("S0", ignoreCase = true) || it.title.contains("E0", ignoreCase = true)) }
            "Shorts" -> items.filter { it.isVideo && it.durationMs < 5 * 60 * 1000L }
            else -> items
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
            title = "Library",
            actions = {
                // View Mode Toggle Button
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
                    val description = when (viewMode) {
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

        if (selectedCategory == "Files") {
            if (isLoading && folders.isEmpty()) {
                FoldersSkeleton(viewMode = viewMode)
            } else if (folders.isEmpty()) {
                EmptyState(title = "No files found", description = "No media files were discovered on device.")
            } else {
                when (viewMode) {
                    "LIST" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(folders, key = { it.id }, contentType = { "folder_item" }) { folder ->
                                FolderListItem(folder = folder, onClick = onFolderClick, modifier = Modifier.animateItem())
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    "DETAILED" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(folders, key = { it.id }, contentType = { "folder_detailed_item" }) { folder ->
                                FolderDetailedListItem(folder = folder, onClick = onFolderClick, modifier = Modifier.animateItem())
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        ) {
                            items(folders, key = { it.id }, contentType = { "folder_card" }) { folder ->
                                FolderCard(folder = folder, onClick = onFolderClick, modifier = Modifier.animateItem())
                            }
                        }
                    }
                }
            }
        } else {
            if (isLoading && filteredItems.isEmpty()) {
                when (viewMode) {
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
                when (viewMode) {
                    "LIST" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_item" }) { item ->
                                MediaListItem(mediaItem = item, onClick = onMediaClick, modifier = Modifier.animateItem())
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    "DETAILED" -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 80.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_detailed_item" }) { item ->
                                MediaDetailedListItem(mediaItem = item, onClick = onMediaClick, modifier = Modifier.animateItem())
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(160.dp),
                            contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        ) {
                            items(filteredItems, key = { it.id }, contentType = { "media_card" }) { item ->
                                MediaCard(
                                    mediaItem = item,
                                    onClick = onMediaClick,
                                    format = if (item.isAudio) CardFormat.POSTER else CardFormat.LANDSCAPE,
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
