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
import androidx.compose.material.icons.filled.Settings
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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import org.lumio.core.platform.permission.PermissionUtils

@Composable
fun HomeRoute(
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(PermissionUtils.hasMediaPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val granted = results.values.any { it } || PermissionUtils.hasMediaPermission(context)
        hasPermission = granted
        if (granted) {
            viewModel.rescan()
        }
    }

    val requestPermissionOrRescan = {
        if (!PermissionUtils.hasMediaPermission(context)) {
            permissionLauncher.launch(PermissionUtils.getRequiredMediaPermissions())
        } else {
            hasPermission = true
            viewModel.rescan()
        }
    }

    LaunchedEffect(Unit) {
        if (!PermissionUtils.hasMediaPermission(context)) {
            permissionLauncher.launch(PermissionUtils.getRequiredMediaPermissions())
        } else {
            hasPermission = true
            viewModel.rescan()
        }
    }

    HomeScreen(
        uiState = uiState,
        hasPermission = hasPermission,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onSearchClick = onSearchClick,
        onSettingsClick = onSettingsClick,
        onRefresh = requestPermissionOrRescan,
        onRequestPermission = {
            permissionLauncher.launch(PermissionUtils.getRequiredMediaPermissions())
        },
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hasPermission: Boolean,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
    ) {
        LumioTopBar(
            title = "Lumio",
            showLogo = true,
            actions = {
                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Rescan Media",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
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
                if (uiState.isScanning && uiState.allVideos.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CircularProgressIndicator(color = LumioTheme.colors.primary)
                            Text(
                                text = "Scanning device for videos...",
                                style = LumioTheme.typography.bodyLarge,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else if (!hasPermission && uiState.allVideos.isEmpty()) {
                    EmptyState(
                        title = "Storage Permission Needed",
                        description = "Lumio requires permission to read videos from your device storage to build your media library.",
                        actionLabel = "Grant Permission",
                        onActionClick = onRequestPermission,
                    )
                } else if (uiState.allVideos.isEmpty()) {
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

                        // 3. Music & Audio Rail
                        if (uiState.audioTracks.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Music & Audio",
                                    items = uiState.audioTracks,
                                    onItemClick = onMediaClick,
                                    positions = uiState.positions,
                                    format = CardFormat.SQUARE,
                                )
                            }
                        }

                        // 4. Videos Rail
                        if (uiState.videoTracks.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Videos",
                                    items = uiState.videoTracks,
                                    onItemClick = onMediaClick,
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 5. Recently Added Rail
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
