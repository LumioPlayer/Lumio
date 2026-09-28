package org.lumio.feature.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.SearchSkeleton
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

private val QUICK_SEARCH_TAGS = listOf(
    "Hi-Res Audio",
    "FLAC",
    "Lossless",
    "4K",
    "MP3",
    "WAV",
    "Soundtrack",
    "Downloads",
)

@Composable
fun SearchRoute(
    initialQuery: String = "",
    initialFilter: String? = null,
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()

    LaunchedEffect(initialQuery, initialFilter) {
        if (initialQuery.isNotBlank() && uiState.query.isBlank()) {
            viewModel.onQueryChange(initialQuery)
        }
        if (initialFilter != null) {
            val filterEnum = when (initialFilter.uppercase()) {
                "AUDIO" -> SearchFilter.AUDIO
                "VIDEOS" -> SearchFilter.VIDEOS
                else -> SearchFilter.ALL
            }
            viewModel.onFilterSelect(filterEnum)
        }
    }

    SearchScreen(
        uiState = uiState,
        viewMode = viewMode,
        onQueryChange = viewModel::onQueryChange,
        onFilterSelect = viewModel::onFilterSelect,
        onClearQuery = viewModel::clearQuery,
        onViewModeChange = viewModel::setViewMode,
        onSaveRecent = viewModel::saveSearchQuery,
        onRemoveRecent = viewModel::removeRecentSearch,
        onClearRecent = viewModel::clearRecentSearches,
        onMediaClick = { item ->
            viewModel.saveSearchQuery(uiState.query)
            viewModel.playMediaWithContext(item, uiState.results)
            onMediaClick(item)
        },
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    viewMode: String,
    onQueryChange: (String) -> Unit,
    onFilterSelect: (SearchFilter) -> Unit,
    onClearQuery: () -> Unit,
    onViewModeChange: (String) -> Unit = {},
    onSaveRecent: (String) -> Unit = {},
    onRemoveRecent: (String) -> Unit = {},
    onClearRecent: () -> Unit = {},
    onMediaClick: (MediaItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var localQuery by rememberSaveable { mutableStateOf(uiState.query) }

    LaunchedEffect(uiState.query) {
        if (uiState.query != localQuery && (uiState.query.isEmpty() || localQuery.isEmpty())) {
            localQuery = uiState.query
        }
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (localQuery.isEmpty()) {
            delay(200)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Throwable) {}
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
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
                value = localQuery,
                onValueChange = { newText ->
                    localQuery = newText
                    onQueryChange(newText)
                },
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
                    if (localQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                localQuery = ""
                                onClearQuery()
                            },
                        ) {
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
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                        if (localQuery.isNotBlank()) {
                            onSaveRecent(localQuery)
                        }
                    },
                ),
            )
        }

        // Filter chips row
        val filters = SearchFilter.entries
        LazyRow(
            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filters) { filter ->
                val isSelected = filter == uiState.selectedFilter
                FilterChip(
                    selected = isSelected,
                    onClick = { onFilterSelect(filter) },
                    leadingIcon = {
                        when (filter) {
                            SearchFilter.ALL -> null
                            SearchFilter.VIDEOS -> Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            SearchFilter.AUDIO -> Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    },
                    label = { Text(text = filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primary,
                        selectedLabelColor = LumioTheme.colors.onPrimary,
                        selectedLeadingIconColor = LumioTheme.colors.onPrimary,
                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                        labelColor = LumioTheme.colors.onSurface,
                    ),
                )
            }
        }

        // Spotify-style Dropdown Suggestions
        if (localQuery.isNotBlank() && uiState.suggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LumioTheme.colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    uiState.suggestions.forEachIndexed { index, suggestion ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.15f),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (suggestion.mediaItem != null) {
                                        onMediaClick(suggestion.mediaItem)
                                    } else {
                                        localQuery = suggestion.title
                                        onQueryChange(suggestion.title)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(LumioTheme.colors.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                val icon = when (suggestion.type) {
                                    "VIDEO" -> Icons.Default.Videocam
                                    "ARTIST" -> Icons.Default.Person
                                    "ALBUM" -> Icons.Default.Album
                                    else -> Icons.Default.MusicNote
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = suggestion.title,
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = suggestion.subtitle,
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = "Select suggestion",
                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }
        }

        // Content / Results
        when {
            uiState.isLoading -> {
                SearchSkeleton()
            }
            localQuery.isBlank() -> {
                // Rich Idle / Discovery View
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = LumioTheme.spacing.marginMobile)
                        .padding(bottom = 168.dp),
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Recent Searches Section
                    if (uiState.recentSearches.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Recent Searches",
                                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                )
                            }
                            TextButton(onClick = onClearRecent) {
                                Text("Clear", style = LumioTheme.typography.labelMedium, color = LumioTheme.colors.primary)
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.recentSearches.forEach { term ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    modifier = Modifier.clip(RoundedCornerShape(20.dp)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    ) {
                                        Text(
                                            text = term,
                                            style = LumioTheme.typography.bodyMedium,
                                            color = LumioTheme.colors.onSurface,
                                            modifier = Modifier.clickable {
                                                localQuery = term
                                                onQueryChange(term)
                                            },
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Remove",
                                            tint = LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .clickable { onRemoveRecent(term) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Dynamic Smart Filters & Formats
                    if (uiState.smartFilters.isNotEmpty()) {
                        Text(
                            text = "Smart Filters & Formats",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.smartFilters.forEach { filter ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            localQuery = filter.query
                                            onQueryChange(filter.query)
                                        },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val icon = when (filter.iconType) {
                                            "AUDIO" -> Icons.Default.MusicNote
                                            "VIDEO" -> Icons.Default.Videocam
                                            else -> Icons.Default.Search
                                        }
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = filter.label,
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                                            modifier = Modifier.padding(start = 2.dp),
                                        ) {
                                            Text(
                                                text = "${filter.count}",
                                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = LumioTheme.colors.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top Media Folders
                    if (uiState.topFolders.isNotEmpty()) {
                        Text(
                            text = "Top Media Folders",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.topFolders.forEach { folderFilter ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            localQuery = folderFilter.query
                                            onQueryChange(folderFilter.query)
                                        },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = folderFilter.label,
                                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = LumioTheme.colors.surfaceContainerHighest,
                                            modifier = Modifier.padding(start = 2.dp),
                                        ) {
                                            Text(
                                                text = "${folderFilter.count}",
                                                style = LumioTheme.typography.labelSmall,
                                                color = LumioTheme.colors.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (uiState.smartFilters.isEmpty()) {
                        Text(
                            text = "Quick Formats",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("4K", "1080p", "FLAC", "MP3", "WAV", "MKV").forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            localQuery = tag
                                            onQueryChange(tag)
                                        },
                                ) {
                                    Text(
                                        text = tag,
                                        style = LumioTheme.typography.labelLarge,
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Library Scope Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Column {
                                Text(
                                    text = "Library Overview",
                                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val countText = if (uiState.totalMediaCount > 0) {
                                    "${uiState.totalMediaCount} files indexed. Search by title, artist, album, folder, or format (.flac, .mp4, .mkv)."
                                } else {
                                    "No indexed media files found yet. Check your media folders."
                                }
                                Text(
                                    text = countText,
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            uiState.results.isEmpty() -> {
                EmptyState(
                    title = "No results found",
                    description = "No media matches \"$localQuery\". Check your spelling or try searching by folder or extension.",
                    actionLabel = "Clear Search",
                    onActionClick = {
                        localQuery = ""
                        onClearQuery()
                    },
                )
            }
            else -> {
                // Results Subheader: Count + Layout Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${uiState.results.size} result${if (uiState.results.size != 1) "s" else ""} found",
                        style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )

                    IconButton(
                        onClick = {
                            val nextMode = if (viewMode == "LIST") "GRID" else "LIST"
                            onViewModeChange(nextMode)
                        },
                    ) {
                        Icon(
                            imageVector = if (viewMode == "LIST") Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = "Toggle View Mode",
                            tint = LumioTheme.colors.primary,
                        )
                    }
                }

                if (viewMode == "LIST") {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = 4.dp,
                            bottom = 168.dp,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(uiState.results, key = { it.id }) { item ->
                            MediaListItem(
                                mediaItem = item,
                                onClick = onMediaClick,
                                position = uiState.positions[item.id] ?: uiState.positions[item.path],
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 150.dp),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = 4.dp,
                            bottom = 168.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(uiState.results, key = { it.id }) { item ->
                            val format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE
                            MediaCard(
                                mediaItem = item,
                                onClick = onMediaClick,
                                position = uiState.positions[item.id] ?: uiState.positions[item.path],
                                format = format,
                            )
                        }
                    }
                }
            }
        }
    }
}
