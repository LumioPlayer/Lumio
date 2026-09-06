package org.lumio.feature.library

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

@Composable
fun SearchRoute(
    initialQuery: String = "",
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsStateWithLifecycle()

    SearchScreen(
        items = items,
        initialQuery = initialQuery,
        onMediaClick = onMediaClick,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@Composable
fun SearchScreen(
    items: List<MediaItem>,
    initialQuery: String,
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf(initialQuery) }
    var selectedFilter by remember { mutableStateOf("All") }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (query.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    val filteredItems = remember(items, query, selectedFilter) {
        val typeFiltered = when (selectedFilter) {
            "Videos" -> items.filter { it.isVideo }
            "Audio" -> items.filter { it.isAudio }
            else -> items
        }

        if (query.isBlank()) {
            typeFiltered
        } else {
            typeFiltered.filter { item ->
                item.title.contains(query, ignoreCase = true) ||
                    item.artist?.contains(query, ignoreCase = true) == true ||
                    item.album?.contains(query, ignoreCase = true) == true
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp),
    ) {
        // Search Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = LumioTheme.colors.onSurface,
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                placeholder = {
                    Text(
                        text = "Search songs, videos, artists...",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumioTheme.colors.primary,
                    unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    focusedContainerColor = LumioTheme.colors.surfaceContainerHigh,
                    unfocusedContainerColor = LumioTheme.colors.surfaceContainerHigh,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
            )
        }

        // Filter chips row
        val filters = listOf("All", "Videos", "Audio")
        LazyRow(
            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filters) { filter ->
                val isSelected = filter == selectedFilter
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = filter },
                    label = { Text(text = filter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primary,
                        selectedLabelColor = Color.Black,
                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                        labelColor = LumioTheme.colors.onSurface,
                    ),
                )
            }
        }

        // Results
        if (filteredItems.isEmpty()) {
            EmptyState(
                title = if (query.isBlank()) "Search your media" else "No results found",
                description = if (query.isBlank()) "Type a title, artist, or album above." else "No media matches \"$query\".",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(
                    horizontal = LumioTheme.spacing.marginMobile,
                    vertical = LumioTheme.spacing.space12,
                ),
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE
                    MediaCard(
                        mediaItem = item,
                        onClick = onMediaClick,
                        format = format,
                    )
                }
            }
        }
    }
}
