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
import org.lumio.core.designsystem.component.state.HomeSkeleton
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
            },
        )

        when (uiState) {
            HomeUiState.Loading -> {
                HomeSkeleton()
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeSkeleton()
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 32.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.92f),
                            tonalElevation = 6.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = LumioTheme.colors.primary,
                                )
                                Text(
                                    text = "Scanning device for media...",
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurface,
                                )
                            }
                        }
                    }
                } else if (!hasPermission && uiState.allVideos.isEmpty()) {
                    EmptyState(
                        title = "Storage Permission Needed",
                        description = "Lumio requires permission to read media from your device storage to build your media library.",
                        actionLabel = "Grant Permission",
                        onActionClick = onRequestPermission,
                    )
                } else if (uiState.allVideos.isEmpty()) {
                    EmptyState(
                        title = "No media found",
                        description = "Lumio automatically scans your device for media files. Tap below to refresh.",
                        actionLabel = "Scan Device",
                        onActionClick = onRefresh,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space24),
                        contentPadding = PaddingValues(bottom = LumioTheme.spacing.space24),
                    ) {
                        // 1. Featured Hero Media (Continue Watching / Recent Hero)
                        uiState.heroItem?.let { hero ->
                            item(key = "hero_${hero.id}", contentType = "hero") {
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

                        // 2. Up Next Queue (Active playback queue)
                        if (uiState.upNextQueue.isNotEmpty()) {
                            item(key = "up_next_queue", contentType = "up_next") {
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

                        // 3. Continue Watching Rail (In-progress media)
                        if (uiState.continueWatching.isNotEmpty()) {
                            item(key = "continue_watching_rail", contentType = "rail") {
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
                            item(key = "audio_tracks_rail", contentType = "rail") {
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

                        // 5. Recently Added Rail
                        if (uiState.recentlyAdded.isNotEmpty()) {
                            item(key = "recently_added_rail", contentType = "rail") {
                                MediaRail(
                                    title = "Recently Added",
                                    items = uiState.recentlyAdded,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("All") },
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 6. Videos Rail (if distinct from continue watching)
                        val distinctVideos = if (uiState.continueWatching.isNotEmpty()) {
                            val cwIds = uiState.continueWatching.map { it.id }.toSet()
                            uiState.videoTracks.filter { it.id !in cwIds }
                        } else {
                            uiState.videoTracks
                        }
                        if (distinctVideos.isNotEmpty() && distinctVideos != uiState.recentlyAdded) {
                            item(key = "videos_rail", contentType = "rail") {
                                MediaRail(
                                    title = "Videos",
                                    items = distinctVideos,
                                    onItemClick = onMediaClick,
                                    onSeeAllClick = { onCategoryClick("Videos") },
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }
                    }
                }
            }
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
            itemsIndexed(
                queue,
                key = { index, item -> "${item.id}_$index" },
                contentType = { _, _ -> "up_next_item" },
            ) { index, item ->
                val isCurrent = index == currentIndex
                Surface(
                    onClick = { onQueueItemClick(index) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrent) LumioTheme.colors.primary.copy(alpha = 0.12f) else LumioTheme.colors.surfaceContainer,
                    border = if (isCurrent) androidx.compose.foundation.BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.6f)) else null,
                    modifier = Modifier
                        .width(200.dp)
                        .height(56.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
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
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else if (uri == null) {
                                Icon(
                                    imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(18.dp),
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
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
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
