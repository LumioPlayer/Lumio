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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.PlayArrow
import org.lumio.core.model.playback.PlaybackPosition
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

import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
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

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }
    var itemToDelete by remember { mutableStateOf<MediaItem?>(null) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        itemPendingConsentDelete = null
    }

    val executeDeleteMedia = {
        val item = itemToDelete
        itemToDelete = null
        if (item != null) {
            viewModel.deleteMediaItem(
                item = item,
                context = context,
                onConsentRequired = { request ->
                    itemPendingConsentDelete = item.id
                    deleteConsentLauncher.launch(request)
                },
                onComplete = {
                    android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
                },
            )
        }
    }

    if (itemToDelete != null) {
        val item = itemToDelete
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    text = "Delete file?",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete \"${item?.title ?: "this file"}\" from your device? This action cannot be undone.",
                    style = LumioTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = executeDeleteMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.error,
                        contentColor = LumioTheme.colors.onError,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { itemToDelete = null },
                ) {
                    Text("Cancel")
                }
            },
        )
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
        onDismissContinueWatching = viewModel::dismissContinueWatching,
        onDeleteMedia = { itemToDelete = it },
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
    onDismissContinueWatching: (MediaItem) -> Unit = {},
    onDeleteMedia: (MediaItem) -> Unit = {},
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var showStreamDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
    ) {
        LumioTopBar(
            title = "Lumio",
            showLogo = true,
            actions = {
                IconButton(onClick = { showStreamDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Open Network Stream",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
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
                    var selectedFilter by remember { mutableStateOf("All") }
                    val continueItem = uiState.continueWatching.firstOrNull() ?: uiState.heroItem
                    val continuePos = continueItem?.let { uiState.positions[it.id] }

                    val filteredMedia = when (selectedFilter) {
                        "Videos" -> uiState.videoTracks
                        "Audio" -> uiState.audioTracks
                        else -> uiState.recentlyAdded.ifEmpty { uiState.allVideos }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = 4.dp,
                            bottom = 168.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 1. Compact Continue Watching Card (Active progress) with Swipe-to-Dismiss
                        if (continueItem != null && continuePos != null && continuePos.positionMs > 0L) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "compact_continue_${continueItem.id}") {
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                                            onDismissContinueWatching(continueItem)
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                )

                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = true,
                                    enableDismissFromEndToStart = true,
                                    backgroundContent = {
                                        val alignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                                            Alignment.CenterStart
                                        } else {
                                            Alignment.CenterEnd
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(LumioTheme.colors.surfaceContainerHighest)
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = alignment,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Dismiss",
                                                    tint = LumioTheme.colors.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = "Dismiss",
                                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = LumioTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CompactContinueCard(
                                        mediaItem = continueItem,
                                        position = continuePos,
                                        onClick = onMediaClick,
                                    )
                                }
                            }
                        }

                        // 2. Minimalist Filter Chips Row
                        item(span = { GridItemSpan(maxLineSpan) }, key = "filter_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("All", "Videos", "Audio").forEach { filter ->
                                    val isSelected = filter == selectedFilter
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedFilter = filter },
                                        label = { Text(filter) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = LumioTheme.colors.primary,
                                            selectedLabelColor = LumioTheme.colors.onPrimary,
                                            containerColor = LumioTheme.colors.surfaceContainerHigh,
                                            labelColor = LumioTheme.colors.onSurface,
                                        ),
                                    )
                                }
                            }
                        }

                        // 3. Responsive Media Grid
                        items(filteredMedia, key = { it.id }) { item ->
                            val format = if (item.isAudio) CardFormat.SQUARE else CardFormat.LANDSCAPE
                            MediaCard(
                                mediaItem = item,
                                onClick = onMediaClick,
                                onLongClick = { actionSheetItem = it },
                                position = uiState.positions[item.id],
                                format = format,
                            )
                        }
                    }
                }
            }
        }
    }

    actionSheetItem?.let { item ->
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { actionSheetItem = null },
            onPlay = { onMediaClick(item) },
            onDetails = { onMediaDetailsClick(item) },
            onDelete = { onDeleteMedia(item) },
        )
    }

    if (showStreamDialog) {
        NetworkStreamDialog(
            onDismiss = { showStreamDialog = false },
            onPlayStream = onMediaClick,
        )
    }
}

@Composable
private fun CompactContinueCard(
    mediaItem: MediaItem,
    position: PlaybackPosition?,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    Surface(
        onClick = { onClick(mediaItem) },
        shape = RoundedCornerShape(16.dp),
        color = LumioTheme.colors.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 110.dp, height = 66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumioTheme.colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                val uri = mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = mediaItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(4.dp),
                )
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = LumioTheme.colors.primary,
                        trackColor = Color.Black.copy(alpha = 0.5f),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = LumioTheme.colors.primary.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = "CONTINUE",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = LumioTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = mediaItem.title,
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                val posText = position?.let {
                    val current = org.lumio.core.platform.util.TimeFormatter.formatDuration(it.positionMs)
                    val total = org.lumio.core.platform.util.TimeFormatter.formatDuration(it.durationMs)
                    "$current / $total"
                } ?: mediaItem.formattedResolution ?: if (mediaItem.isAudio) "Audio" else "Video"

                Text(
                    text = posText,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
