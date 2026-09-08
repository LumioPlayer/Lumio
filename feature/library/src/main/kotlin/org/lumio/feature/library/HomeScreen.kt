package org.lumio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    onHistoryClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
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

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val currentPerm = PermissionUtils.hasMediaPermission(context)
                if (currentPerm != hasPermission) {
                    hasPermission = currentPerm
                    if (currentPerm) {
                        viewModel.rescan()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (PermissionUtils.hasMediaPermission(context)) {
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
        onHistoryClick = onHistoryClick,
        onCategoryClick = onCategoryClick,
        onPlaylistsClick = onPlaylistsClick,
        onFavoritesClick = onFavoritesClick,
        onQueueItemClick = viewModel::playQueueIndex,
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
    onHistoryClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onQueueItemClick: (Int) -> Unit = {},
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
                IconButton(onClick = onHistoryClick) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "History",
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

                        // 2. Up Next Queue (when media queue is actively loaded)
                        if (uiState.upNextQueue.isNotEmpty()) {
                            item {
                                UpNextQueueSection(
                                    queue = uiState.upNextQueue,
                                    currentIndex = uiState.currentPlayingIndex,
                                    isPlaying = uiState.isPlaying,
                                    onQueueItemClick = { index ->
                                        onQueueItemClick(index)
                                        uiState.upNextQueue.getOrNull(index)?.let(onMediaClick)
                                    },
                                )
                            }
                        }

                        // 3. Quick Category Cards
                        item {
                            QuickCategoryRow(
                                onCategoryClick = onCategoryClick,
                                onPlaylistsClick = onPlaylistsClick,
                                onFavoritesClick = onFavoritesClick,
                            )
                        }

                        // 3. Continue Watching Rail
                        if (uiState.continueWatching.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Continue Watching",
                                    items = uiState.continueWatching,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("Videos") },
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 4. Music & Audio Rail
                        if (uiState.audioTracks.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Music & Audio",
                                    items = uiState.audioTracks,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("Audio") },
                                    positions = uiState.positions,
                                    format = CardFormat.SQUARE,
                                )
                            }
                        }

                        // 5. Videos Rail
                        if (uiState.videoTracks.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Videos",
                                    items = uiState.videoTracks,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("Videos") },
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 6. Recently Added Rail
                        if (uiState.recentlyAdded.isNotEmpty()) {
                            item {
                                MediaRail(
                                    title = "Recently Added",
                                    items = uiState.recentlyAdded,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("All") },
                                    positions = uiState.positions,
                                    format = CardFormat.POSTER,
                                )
                            }
                        }

                        // 7. Folders Rail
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

@Composable
private fun QuickCategoryRow(
    onCategoryClick: (String) -> Unit,
    onPlaylistsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CategoryCard(
            title = "Audio",
            icon = Icons.Default.MusicNote,
            onClick = { onCategoryClick("Audio") },
            modifier = Modifier.weight(1f),
        )
        CategoryCard(
            title = "Videos",
            icon = Icons.Default.Videocam,
            onClick = { onCategoryClick("Videos") },
            modifier = Modifier.weight(1f),
        )
        CategoryCard(
            title = "Playlists",
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            onClick = onPlaylistsClick,
            modifier = Modifier.weight(1f),
        )
        CategoryCard(
            title = "Favorites",
            icon = Icons.Default.Favorite,
            onClick = onFavoritesClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CategoryCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = LumioTheme.colors.surfaceContainer,
        modifier = modifier.height(84.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(LumioTheme.colors.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpNextQueueSection(
    queue: List<MediaItem>,
    currentIndex: Int,
    isPlaying: Boolean,
    onQueueItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Up Next",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )
            Text(
                text = "${queue.size} item${if (queue.size == 1) "" else "s"}",
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(queue, key = { index, item -> "${item.id}_$index" }) { index, item ->
                val isCurrent = index == currentIndex
                Surface(
                    onClick = { onQueueItemClick(index) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCurrent) LumioTheme.colors.primary.copy(alpha = 0.12f) else LumioTheme.colors.surfaceContainer,
                    border = if (isCurrent) androidx.compose.foundation.BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
                    modifier = Modifier
                        .width(190.dp)
                        .height(64.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumioTheme.colors.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            val uri = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
                            if (uri != null) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                            if (isCurrent && isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Equalizer,
                                        contentDescription = "Playing",
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else if (uri == null) {
                                Icon(
                                    imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = item.title,
                                style = LumioTheme.typography.bodySmall.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = item.artist ?: item.album ?: if (item.isAudio) "Audio Track" else "Video"
                            Text(
                                text = subtitle,
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
