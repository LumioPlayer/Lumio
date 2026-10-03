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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import org.lumio.core.designsystem.component.chip.QuickActionChip
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaListItem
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
    onPlayAsAudio: (MediaItem) -> Unit = {},
    onQueueItemClick: (Int) -> Unit = {},
    onDismissContinueWatching: (MediaItem) -> Unit = {},
    onDeleteMedia: (MediaItem) -> Unit = {},
    onAddToPlaylist: (org.lumio.core.model.playlist.Playlist, MediaItem) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, MediaItem) -> Unit = { _, _ -> },
    onMoveToTrash: (MediaItem) -> Unit = {},
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fragmentActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity
    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var addToPlaylistItem by remember { mutableStateOf<MediaItem?>(null) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }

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
                        contentDescription = "Network Stream",
                        tint = LumioTheme.colors.primary,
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
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = LumioTheme.colors.onSurface,
                    )
                }
            },
        )

        // Category Filter Pills: All | Videos | Music
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeFilterChip(
                selected = selectedFilter == HomeFilter.ALL,
                label = "All",
                onClick = { selectedFilter = HomeFilter.ALL },
            )
            HomeFilterChip(
                selected = selectedFilter == HomeFilter.VIDEOS,
                label = "Videos",
                icon = Icons.Default.Videocam,
                onClick = { selectedFilter = HomeFilter.VIDEOS },
            )
            HomeFilterChip(
                selected = selectedFilter == HomeFilter.MUSIC,
                label = "Music",
                icon = Icons.Default.MusicNote,
                onClick = { selectedFilter = HomeFilter.MUSIC },
            )
        }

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
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 168.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // 0. Quick Access Actions Shelf (Favorites, Playlists, History)
                        item(key = "quick_actions_shelf") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = LumioTheme.spacing.marginMobile),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                QuickActionChip(
                                    title = "Favorites",
                                    icon = Icons.Default.Favorite,
                                    onClick = onFavoritesClick,
                                    iconTint = LumioTheme.colors.onSurfaceVariant,
                                )
                                QuickActionChip(
                                    title = "Playlists",
                                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                                    onClick = onPlaylistsClick,
                                    iconTint = LumioTheme.colors.primary,
                                )
                                QuickActionChip(
                                    title = "History",
                                    icon = Icons.Default.History,
                                    onClick = onHistoryClick,
                                    iconTint = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }

                        // 1. Jump Back In / Continue Watching Rail
                        val continueItems = when (selectedFilter) {
                            HomeFilter.ALL -> uiState.continueWatching
                            HomeFilter.VIDEOS -> uiState.continueWatching.filter { !it.isAudio }
                            HomeFilter.MUSIC -> uiState.continueWatching.filter { it.isAudio }
                        }
                        if (continueItems.isNotEmpty()) {
                            item(key = "jump_back_in_rail") {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    HomeSectionHeader(title = "Jump Back In")
                                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    ) {
                                        items(continueItems, key = { it.id }) { item ->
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

                        // 2. Videos Section
                        if (selectedFilter != HomeFilter.MUSIC) {
                            val recentVideos = uiState.recentlyAdded.filter { !it.isAudio }.ifEmpty { uiState.videoTracks }.take(12)
                            if (recentVideos.isNotEmpty()) {
                                item(key = "recently_added_videos") {
                                    MediaRail(
                                        title = if (selectedFilter == HomeFilter.VIDEOS) "Recent Videos" else "Videos",
                                        items = recentVideos,
                                        onItemClick = onMediaClick,
                                        onItemLongClick = { actionSheetItem = it },
                                        onSeeAllClick = { onCategoryClick("Videos") },
                                        positions = uiState.positions,
                                        format = CardFormat.LANDSCAPE,
                                    )
                                }
                            }

                            if (selectedFilter == HomeFilter.VIDEOS && uiState.videoTracks.size > 12) {
                                item(key = "all_videos_header") {
                                    HomeSectionHeader(
                                        title = "All Videos",
                                        onSeeAllClick = { onCategoryClick("Videos") },
                                    )
                                }
                                val moreVideos = uiState.videoTracks.drop(12).take(20)
                                items(moreVideos, key = { "more_vid_${it.id}" }) { video ->
                                    MediaListItem(
                                        mediaItem = video,
                                        onClick = onMediaClick,
                                        position = uiState.positions[video.id] ?: uiState.positions[video.path],
                                        onMoreClick = { actionSheetItem = video },
                                        onLongClick = { actionSheetItem = video },
                                    )
                                }
                            }

                            if (selectedFilter == HomeFilter.VIDEOS && uiState.videoTracks.isEmpty()) {
                                item(key = "no_videos_empty") {
                                    EmptyState(
                                        title = "No videos found",
                                        description = "Video files on your device will appear here.",
                                        actionLabel = "Refresh",
                                        onActionClick = onRefresh,
                                    )
                                }
                            }
                        }

                        // 3. Audio / Music Section
                        if (selectedFilter != HomeFilter.VIDEOS) {
                            if (uiState.audioTracks.isNotEmpty()) {
                                item(key = "quick_tunes") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HomeSectionHeader(
                                            title = if (selectedFilter == HomeFilter.MUSIC) "Recent Music" else "Music",
                                            onSeeAllClick = { onCategoryClick("Audio") },
                                        )
                                        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
                                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                        ) {
                                            items(uiState.audioTracks.take(10), key = { it.id }) { item ->
                                                QuickAudioCard(
                                                    mediaItem = item,
                                                    onClick = onMediaClick,
                                                    onLongClick = { actionSheetItem = item },
                                                )
                                            }
                                        }
                                    }
                                }

                                if (selectedFilter == HomeFilter.MUSIC && uiState.audioTracks.size > 10) {
                                    item(key = "all_audio_header") {
                                        HomeSectionHeader(
                                            title = "All Songs",
                                            onSeeAllClick = { onCategoryClick("Audio") },
                                        )
                                    }
                                    val moreAudio = uiState.audioTracks.drop(10).take(25)
                                    items(moreAudio, key = { "more_audio_${it.id}" }) { audio ->
                                        MediaListItem(
                                            mediaItem = audio,
                                            onClick = onMediaClick,
                                            position = uiState.positions[audio.id] ?: uiState.positions[audio.path],
                                            onMoreClick = { actionSheetItem = audio },
                                            onLongClick = { actionSheetItem = audio },
                                        )
                                    }
                                }
                            } else if (selectedFilter == HomeFilter.MUSIC) {
                                item(key = "no_music_empty") {
                                    EmptyState(
                                        title = "No music found",
                                        description = "Audio files on your device will appear here.",
                                        actionLabel = "Refresh",
                                        onActionClick = onRefresh,
                                    )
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

enum class HomeFilter {
    ALL,
    VIDEOS,
    MUSIC,
}

@Composable
private fun HomeFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "filterChipScale",
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(LumioTheme.customShapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        shape = LumioTheme.customShapes.pill,
        color = if (selected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainer,
        border = if (!selected) BorderStroke(1.dp, LumioTheme.colors.outlineVariant) else null,
        tonalElevation = if (selected) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = LumioTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
            )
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "continueCardScale",
    )

    Surface(
        onClick = { onClick(mediaItem) },
        shape = LumioTheme.customShapes.cardLarge,
        color = LumioTheme.colors.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = modifier
            .width(240.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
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

                // Top scrim for dismiss button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent),
                            ),
                        ),
                )

                // Bottom scrim for progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                            ),
                        ),
                )

                // Play icon in center
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    tint = Color.White,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(6.dp),
                )

                // Dismiss button in top right
                IconButton(
                    onClick = { onDismiss(mediaItem) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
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
                            .height(3.5.dp)
                            .align(Alignment.BottomCenter),
                        color = LumioTheme.colors.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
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
                    if (remainingMin > 0) "$remainingMin min left" else "Almost finished"
                } ?: "Resume"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = posText,
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.primary,
                    )
                    mediaItem.formattedResolution?.let { res ->
                        Text(
                            text = "•",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                        Text(
                            text = res,
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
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
        shape = LumioTheme.customShapes.mediaCard,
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
                    .clip(LumioTheme.customShapes.control)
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
            style = LumioTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            ),
            color = LumioTheme.colors.onSurface,
        )
        if (onSeeAllClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(LumioTheme.customShapes.pill)
                    .clickable { onSeeAllClick() }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "See all",
                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.primary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}
