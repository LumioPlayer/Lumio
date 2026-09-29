package org.lumio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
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
import org.lumio.core.platform.util.findActivity
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import org.lumio.core.platform.permission.PermissionUtils

@Composable
fun HomeRoute(
    onMediaClick: (MediaItem) -> Unit,
    onStartOverClick: (MediaItem) -> Unit = {},
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onVaultClick: () -> Unit = {},
    onPlayAsAudio: (MediaItem) -> Unit = {},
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

    val executeDeleteMedia = { item: MediaItem ->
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

    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        hasPermission = hasPermission,
        playlists = playlists,
        onMediaClick = onMediaClick,
        onStartOverClick = onStartOverClick,
        onFolderClick = onFolderClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onSearchClick = onSearchClick,
        onSettingsClick = onSettingsClick,
        onHistoryClick = onHistoryClick,
        onCategoryClick = onCategoryClick,
        onPlaylistsClick = onPlaylistsClick,
        onFavoritesClick = onFavoritesClick,
        onVaultClick = onVaultClick,
        onPlayAsAudio = onPlayAsAudio,
        onQueueItemClick = viewModel::playQueueIndex,
        onDismissContinueWatching = viewModel::dismissContinueWatching,
        onDeleteMedia = executeDeleteMedia,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onCreatePlaylistAndAdd = { title, item -> viewModel.createPlaylistAndAddMedia(title, item.id) },
        onMoveToTrash = { item ->
            viewModel.moveToTrash(item)
            android.widget.Toast.makeText(context, "Moved to Trash (safe for 7 days)", android.widget.Toast.LENGTH_SHORT).show()
        },
        onMoveToVault = { item ->
            viewModel.moveToVault(item)
            android.widget.Toast.makeText(context, "Moved to Private Vault", android.widget.Toast.LENGTH_SHORT).show()
        },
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
    playlists: List<org.lumio.core.model.playlist.Playlist> = emptyList(),
    onMediaClick: (MediaItem) -> Unit,
    onStartOverClick: (MediaItem) -> Unit = {},
    onFolderClick: (Folder) -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onPlaylistsClick: () -> Unit = {},
    onFavoritesClick: () -> Unit = {},
    onVaultClick: () -> Unit = {},
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onQueueItemClick: (Int) -> Unit = {},
    onDismissContinueWatching: (MediaItem) -> Unit = {},
    onDeleteMedia: (MediaItem) -> Unit = {},
    onAddToPlaylist: (org.lumio.core.model.playlist.Playlist, MediaItem) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, MediaItem) -> Unit = { _, _ -> },
    onMoveToTrash: (MediaItem) -> Unit = {},
    onMoveToVault: (MediaItem) -> Unit = {},
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fragmentActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var dragOffset by remember { mutableStateOf(0f) }

    val openVault = {
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        onVaultClick()
    }

    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var addToPlaylistItem by remember { mutableStateOf<MediaItem?>(null) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var showTopBarMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 8.dp),
    ) {
        LumioTopBar(
            title = "Lumio",
            showLogo = true,
            onTitleLongClick = openVault,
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
                Box {
                    IconButton(onClick = { showTopBarMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Options",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                    DropdownMenu(
                        expanded = showTopBarMenu,
                        onDismissRequest = { showTopBarMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Network Stream") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.onSurface,
                                )
                            },
                            onClick = {
                                showTopBarMenu = false
                                showStreamDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Private Vault") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.onSurface,
                                )
                            },
                            onClick = {
                                showTopBarMenu = false
                                openVault()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.onSurface,
                                )
                            },
                            onClick = {
                                showTopBarMenu = false
                                onSettingsClick()
                            },
                        )
                    }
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
                    val continuePos = continueItem?.let { uiState.positions[it.id] ?: uiState.positions[it.path] }

                    val filteredMedia = when (selectedFilter) {
                        "Videos" -> uiState.videoTracks
                        "Audio" -> uiState.audioTracks
                        else -> uiState.allVideos.ifEmpty { uiState.recentlyAdded }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 168.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 1. Quick Jump Action Chips
                        item(key = "quick_jump_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AssistChip(
                                    onClick = onPlaylistsClick,
                                    label = { Text("Playlists") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                                        labelColor = LumioTheme.colors.onSurface,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                AssistChip(
                                    onClick = onFavoritesClick,
                                    label = { Text("Favorites") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = Color(0xFFFF5252),
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                                        labelColor = LumioTheme.colors.onSurface,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                AssistChip(
                                    onClick = onHistoryClick,
                                    label = { Text("History") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                                        labelColor = LumioTheme.colors.onSurface,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                AssistChip(
                                    onClick = { showStreamDialog = true },
                                    label = { Text("Stream") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                                        labelColor = LumioTheme.colors.onSurface,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                AssistChip(
                                    onClick = { onCategoryClick("Files") },
                                    label = { Text("Folders") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Folder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = LumioTheme.colors.surfaceContainerHigh,
                                        labelColor = LumioTheme.colors.onSurface,
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                )
                            }
                        }

                        // 2. Continue Watching (if available)
                        if (uiState.continueWatching.isNotEmpty()) {
                            if (uiState.continueWatching.size == 1) {
                                val singleItem = uiState.continueWatching.first()
                                val singlePos = uiState.positions[singleItem.id] ?: uiState.positions[singleItem.path]
                                if (singlePos != null && singlePos.positionMs > 0L) {
                                    item(key = "single_continue_${singleItem.id}") {
                                        Box(modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile)) {
                                            val dismissState = rememberSwipeToDismissBoxState(
                                                confirmValueChange = { value ->
                                                    if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                                                        onDismissContinueWatching(singleItem)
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
                                                HeroMedia(
                                                    mediaItem = singleItem,
                                                    position = singlePos,
                                                    onResumeClick = onMediaClick,
                                                    onStartOverClick = onStartOverClick,
                                                    onDetailsClick = onMediaDetailsClick,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                item(key = "continue_watching_rail") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HomeSectionHeader(title = "Continue Watching")
                                        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                        ) {
                                            items(uiState.continueWatching, key = { it.id }) { item ->
                                                ContinueWatchingCard(
                                                    mediaItem = item,
                                                    position = uiState.positions[item.id] ?: uiState.positions[item.path],
                                                    onClick = onMediaClick,
                                                    onDismiss = onDismissContinueWatching,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Media Folders Shelf (Elevated for effortless navigation)
                        val mediaFolders = uiState.folders.filter { it.itemCount > 0 }.take(10)
                        if (mediaFolders.isNotEmpty()) {
                            item(key = "media_folders") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HomeSectionHeader(
                                        title = "Media Folders",
                                        onSeeAllClick = { onCategoryClick("Files") },
                                    )
                                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    ) {
                                        items(mediaFolders, key = { it.id }) { folder ->
                                            FolderCard(
                                                folder = folder,
                                                onClick = onFolderClick,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Recently Added Videos Rail
                        val recentVideos = uiState.recentlyAdded.filter { !it.isAudio }.ifEmpty { uiState.videoTracks }.take(10)
                        if (recentVideos.isNotEmpty()) {
                            item(key = "recently_added_videos") {
                                MediaRail(
                                    title = "Recently Added Videos",
                                    items = recentVideos,
                                    onItemClick = onMediaClick,
                                    onItemLongClick = { actionSheetItem = it },
                                    onSeeAllClick = { onCategoryClick("Videos") },
                                    positions = uiState.positions,
                                    format = CardFormat.LANDSCAPE,
                                )
                            }
                        }

                        // 5. Quick Tunes / Audio Shelf
                        if (uiState.audioTracks.isNotEmpty()) {
                            item(key = "quick_tunes") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HomeSectionHeader(
                                        title = "Quick Tunes",
                                        onSeeAllClick = { onCategoryClick("Audio") },
                                    )
                                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    ) {
                                        items(uiState.audioTracks.take(8), key = { it.id }) { item ->
                                            QuickAudioCard(
                                                mediaItem = item,
                                                onClick = onMediaClick,
                                                onLongClick = { actionSheetItem = item },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Explore Media Section with Filter Chips
                        item(key = "explore_section_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                            ) {
                                HomeSectionHeader(
                                    title = "Explore Media",
                                    modifier = Modifier.padding(horizontal = 0.dp),
                                )
                                Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
                                Row(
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
                        }

                        // 7. Grid items chunked by 2
                        val chunkedMedia = filteredMedia.chunked(2)
                        items(chunkedMedia, key = { chunk -> "grid_row_${chunk.first().id}" }) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            ) {
                                rowItems.forEach { item ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        val format = when (selectedFilter) {
                                            "Audio" -> CardFormat.SQUARE
                                            else -> CardFormat.LANDSCAPE
                                        }
                                        MediaCard(
                                            mediaItem = item,
                                            onClick = onMediaClick,
                                            onLongClick = { actionSheetItem = item },
                                            position = uiState.positions[item.id] ?: uiState.positions[item.path],
                                            format = format,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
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
            onPlayAsAudio = { onPlayAsAudio(item) },
            onDetails = { onMediaDetailsClick(item) },
            onDelete = { onDeleteMedia(item) },
            onAddToPlaylist = { addToPlaylistItem = item },
            onMoveToTrash = { onMoveToTrash(item) },
            onMoveToVault = { onMoveToVault(item) },
        )
    }

    addToPlaylistItem?.let { item ->
        org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, item)
                addToPlaylistItem = null
                android.widget.Toast.makeText(context, "Added to ${playlist.title}", android.widget.Toast.LENGTH_SHORT).show()
            },
            onCreatePlaylist = { title ->
                onCreatePlaylistAndAdd(title, item)
                addToPlaylistItem = null
                android.widget.Toast.makeText(context, "Created & added to $title", android.widget.Toast.LENGTH_SHORT).show()
            },
            onDismiss = { addToPlaylistItem = null },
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

@Composable
private fun ContinueWatchingCard(
    mediaItem: MediaItem,
    position: PlaybackPosition?,
    onClick: (MediaItem) -> Unit,
    onDismiss: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    Surface(
        onClick = { onClick(mediaItem) },
        shape = RoundedCornerShape(14.dp),
        color = LumioTheme.colors.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = modifier.width(220.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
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
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(6.dp),
                )
                IconButton(
                    onClick = { onDismiss(mediaItem) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f)),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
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

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = mediaItem.title,
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val posText = position?.let {
                    val remainingMs = (it.durationMs - it.positionMs).coerceAtLeast(0L)
                    val remainingMin = remainingMs / 60_000L
                    if (remainingMin > 0) "$remainingMin min left" else "Almost done"
                } ?: "Resume"
                Text(
                    text = posText,
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.primary,
                )
            }
        }
    }
}

@Composable
private fun QuickAudioCard(
    mediaItem: MediaItem,
    onClick: (MediaItem) -> Unit,
    onLongClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { onClick(mediaItem) },
        shape = RoundedCornerShape(12.dp),
        color = LumioTheme.colors.surfaceContainerHigh,
        tonalElevation = 1.dp,
        modifier = modifier.width(200.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(LumioTheme.colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                val uri = mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mediaItem.title,
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = mediaItem.artist ?: if (mediaItem.durationMs > 0) org.lumio.core.platform.util.TimeFormatter.formatDuration(mediaItem.durationMs) else "Audio",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onSeeAllClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = LumioTheme.spacing.marginMobile),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = LumioTheme.colors.onSurface,
        )
        if (onSeeAllClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSeeAllClick() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "See all",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}
