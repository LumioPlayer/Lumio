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

    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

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
            focusManager.clearFocus()
            keyboardController?.hide()
            viewModel.saveSearchQuery(uiState.query)
            viewModel.playMediaWithContext(item, uiState.results) {
                onMediaClick(item)
            }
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
            delay(320)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Throwable) {}
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background)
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
                shape = LumioTheme.customShapes.pill,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumioTheme.colors.primary,
                    unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    focusedContainerColor = LumioTheme.colors.surfaceContainer,
                    unfocusedContainerColor = LumioTheme.colors.surfaceContainer,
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
                    shape = LumioTheme.customShapes.pill,
                    border = BorderStroke(1.dp, if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant),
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
                            SearchFilter.ARTISTS -> Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            SearchFilter.ALBUMS -> Icon(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            SearchFilter.FOLDERS -> Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    },
                    label = {
                        Text(
                            text = filter.label,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primary,
                        selectedLabelColor = LumioTheme.colors.onPrimary,
                        selectedLeadingIconColor = LumioTheme.colors.onPrimary,
                        containerColor = LumioTheme.colors.surfaceContainer,
                        labelColor = LumioTheme.colors.onSurface,
                    ),
                )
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
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.recentSearches.forEach { term ->
                                Surface(
                                    shape = LumioTheme.customShapes.pill,
                                    color = LumioTheme.colors.surfaceContainer,
                                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                    modifier = Modifier.clip(LumioTheme.customShapes.pill),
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

                    // Curated Quick Searches & Formats
                    val suggestionsToDisplay = (uiState.smartFilters.take(6).map { it.query to it.label } +
                        listOf("4K" to "4K", "1080p" to "1080p", "FLAC" to "FLAC", "Lossless" to "Lossless"))
                        .distinctBy { it.first }
                        .take(8)

                    if (suggestionsToDisplay.isNotEmpty()) {
                        Text(
                            text = "Explore & Formats",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            suggestionsToDisplay.forEach { (query, label) ->
                                Surface(
                                    shape = LumioTheme.customShapes.control,
                                    color = LumioTheme.colors.surfaceContainer,
                                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                    modifier = Modifier
                                        .clip(LumioTheme.customShapes.control)
                                        .clickable {
                                            localQuery = query
                                            onQueryChange(query)
                                        },
                                ) {
                                    Text(
                                        text = label,
                                        style = LumioTheme.typography.labelLarge,
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.topFolders.isNotEmpty()) {
                        Text(
                            text = "Browse Folders",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.topFolders.forEach { folder ->
                                Surface(
                                    shape = LumioTheme.customShapes.pill,
                                    color = LumioTheme.colors.surfaceContainer,
                                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                    modifier = Modifier
                                        .clip(LumioTheme.customShapes.pill)
                                        .clickable {
                                            localQuery = folder.query
                                            onQueryChange(folder.query)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${folder.label} (${folder.count})",
                                            style = LumioTheme.typography.labelMedium,
                                            color = LumioTheme.colors.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Library Scope Card
                    Card(
                        shape = LumioTheme.customShapes.cardLarge,
                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainer),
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

                if (uiState.selectedFilter == SearchFilter.ALL && (uiState.matchingArtists.isNotEmpty() || uiState.matchingAlbums.isNotEmpty())) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(uiState.matchingArtists) { (artist, count) ->
                            Surface(
                                shape = LumioTheme.customShapes.pill,
                                color = LumioTheme.colors.surfaceContainerHigh,
                                border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(LumioTheme.customShapes.pill)
                                    .clickable {
                                        localQuery = artist
                                        onQueryChange(artist)
                                        onFilterSelect(SearchFilter.ARTISTS)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = artist,
                                        style = LumioTheme.typography.labelMedium,
                                        color = LumioTheme.colors.onSurface,
                                    )
                                    Text(
                                        text = "($count)",
                                        style = LumioTheme.typography.labelSmall,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        items(uiState.matchingAlbums) { (album, artist, _) ->
                            Surface(
                                shape = LumioTheme.customShapes.pill,
                                color = LumioTheme.colors.surfaceContainerHigh,
                                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                                modifier = Modifier
                                    .clip(LumioTheme.customShapes.pill)
                                    .clickable {
                                        localQuery = album
                                        onQueryChange(album)
                                        onFilterSelect(SearchFilter.ALBUMS)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Album,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = album,
                                        style = LumioTheme.typography.labelMedium,
                                        color = LumioTheme.colors.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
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
