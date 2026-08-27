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
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem

@Composable
fun LibraryScreen(
    items: List<MediaItem>,
    folders: List<Folder>,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: String = "All",
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val categories = listOf("All", "Movies", "Shows", "Shorts", "Folders")

    val filteredItems = remember(items, selectedCategory) {
        when (selectedCategory) {
            "Movies" -> items.filter { it.durationMs >= 60 * 60 * 1000L } // > 60 min
            "Shows" -> items.filter { it.title.contains("S0", ignoreCase = true) || it.title.contains("E0", ignoreCase = true) }
            "Shorts" -> items.filter { it.durationMs < 5 * 60 * 1000L } // < 5 min
            else -> items
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(
            title = "Library",
            actions = {
                IconButton(onClick = { /* Sort Sheet */ }) {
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

        if (selectedCategory == "Folders") {
            if (folders.isEmpty()) {
                EmptyState(title = "No folders found", description = "No media folders were discovered on device.")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                ) {
                    items(folders, key = { it.id }) { folder ->
                        FolderCard(folder = folder, onClick = onFolderClick)
                    }
                }
            }
        } else {
            if (filteredItems.isEmpty()) {
                EmptyState(title = "No videos in $selectedCategory", description = "Try selecting a different category.")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                ) {
                    items(filteredItems, key = { it.id }) { item ->
                        MediaCard(
                            mediaItem = item,
                            onClick = onMediaClick,
                            format = CardFormat.LANDSCAPE,
                        )
                    }
                }
            }
        }
    }
}
