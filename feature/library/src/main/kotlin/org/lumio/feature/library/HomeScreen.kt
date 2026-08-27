package org.lumio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.HeroMedia
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.rail.MediaRail
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem

@Composable
fun HomeRoute(
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onRefresh = viewModel::rescan,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
    ) {
        LumioTopBar(
            title = "Lumio",
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Rescan Media",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
                IconButton(onClick = { /* Search */ }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            },
        )

        when (uiState) {
            HomeUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = LumioTheme.colors.primary)
                }
            }
            is HomeUiState.Error -> {
                EmptyState(
                    title = "Failed to load library",
                    description = uiState.message,
                    actionLabel = "Retry",
                    onActionClick = onRefresh,
                )
            }
            is HomeUiState.Success -> {
                if (uiState.allVideos.isEmpty()) {
                    EmptyState(
                        title = "No videos found",
                        description = "Lumio automatically scans your device for videos. Tap below to refresh.",
                        actionLabel = "Scan Device",
                        onActionClick = onRefresh,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space24),
                        contentPadding = PaddingValues(bottom = LumioTheme.spacing.space24),
                    ) {
                        // 1. Hero Showcase
                        uiState.heroItem?.let { hero ->
                            item {
                                Box(
                                    modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile),
                                ) {
                                    HeroMedia(
                                        mediaItem = hero,
                                        position = uiState.heroPosition,
                                        onResumeClick = onMediaClick,
                                        onDetailsClick = onMediaDetailsClick,
                                    )
                                }
                            }
                        }

                        // 2. Continue Watching Rail
                        if (uiState.continueWatching.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Continue Watching",
                                    items = uiState.continueWatching,
                                    onItemClick = onMediaClick,
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 3. Recently Added Rail
                        if (uiState.recentlyAdded.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Recently Added",
                                    items = uiState.recentlyAdded,
                                    onItemClick = onMediaClick,
                                    positions = uiState.positions,
                                    format = CardFormat.POSTER,
                                )
                            }
                        }

                        // 4. Folders Rail
                        if (uiState.folders.isNotEmpty()) {
                            item {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "Folders",
                                        style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = LumioTheme.colors.onSurface,
                                        modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile),
                                    )
                                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    ) {
                                        items(uiState.folders, key = { it.id }) { folder ->
                                            FolderCard(folder = folder, onClick = onFolderClick)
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
