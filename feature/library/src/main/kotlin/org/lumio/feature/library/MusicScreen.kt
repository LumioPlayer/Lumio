package org.lumio.feature.library

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.FolderCard
import org.lumio.core.designsystem.component.card.FolderDetailedListItem
import org.lumio.core.designsystem.component.card.FolderListItem
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.component.card.MediaDetailedListItem
import org.lumio.core.designsystem.component.card.MediaListItem
import org.lumio.core.designsystem.component.dialog.DeleteConfirmationDialog
import org.lumio.core.designsystem.component.sheet.AddToPlaylistBottomSheet
import org.lumio.core.designsystem.component.sheet.MediaActionBottomSheet
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.state.FoldersSkeleton
import org.lumio.core.designsystem.component.state.MediaListItemSkeleton
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.model.playlist.Playlist
import org.lumio.core.platform.storage.DeletionResult
import org.lumio.core.platform.storage.FileDeletionHelper
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import java.io.File
import javax.inject.Inject

data class AlbumItem(
    val name: String,
    val artist: String?,
    val tracks: List<MediaItem>,
    val coverUri: String?,
)

data class ArtistItem(
    val name: String,
    val tracks: List<MediaItem>,
    val coverUri: String?,
)

@HiltViewModel
class MusicViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All Songs")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    val categories = listOf("All Songs", "Albums", "Artists", "Folders")

    val allSongs: StateFlow<List<MediaItem>> = mediaRepository.getAllMedia()
        .map { list -> list.filter { it.isAudio } }
        .onEach { _isLoading.value = false }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val audioFolders: StateFlow<List<Folder>> = combine(
        allSongs,
        mediaRepository.getFolders(),
    ) { songs, folders ->
        val audioFolderPaths = songs.mapNotNull {
            val path = it.path.ifBlank { it.uri }
            File(path).parent
        }.toSet()
        folders.filter { folder ->
            folder.path in audioFolderPaths || songs.any { it.path.startsWith(folder.path) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val albums: StateFlow<List<AlbumItem>> = allSongs.map { songs ->
        songs.groupBy { it.album?.takeIf { a -> a.isNotBlank() } ?: "Unknown Album" }
            .map { (albumName, tracks) ->
                AlbumItem(
                    name = albumName,
                    artist = tracks.firstOrNull { !it.artist.isNullOrBlank() }?.artist,
                    tracks = tracks,
                    coverUri = tracks.firstOrNull { it.uri.isNotBlank() }?.uri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val artists: StateFlow<List<ArtistItem>> = allSongs.map { songs ->
        songs.groupBy { it.artist?.takeIf { a -> a.isNotBlank() } ?: "Unknown Artist" }
            .map { (artistName, tracks) ->
                ArtistItem(
                    name = artistName,
                    tracks = tracks,
                    coverUri = tracks.firstOrNull { it.uri.isNotBlank() }?.uri,
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val viewMode: StateFlow<String> = userDataRepository.userPreferences
        .map { it.library.viewMode }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = "LIST",
        )

    val hiResCount: StateFlow<Int> = allSongs.map { songs ->
        songs.count {
            val ext = it.path.substringAfterLast('.', "").lowercase()
            val isLosslessExt = ext in setOf("flac", "wav", "alac", "aiff", "dsd")
            val isHighBitrate = (it.bitrate ?: 0) >= 320000
            isLosslessExt || isHighBitrate
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0,
    )

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setViewMode(mode: String) {
        viewModelScope.launch {
            userDataRepository.setViewMode(mode)
        }
    }

    fun moveItemsToTrash(
        items: List<MediaItem>,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            mediaRepository.moveItemsToTrash(items.map { it.id })
            onComplete()
        }
    }

    fun moveToVault(
        item: MediaItem,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            mediaRepository.moveToVault(item.id)
            onComplete()
        }
    }

    fun moveItemsToVault(
        items: List<MediaItem>,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            mediaRepository.moveItemsToVault(items.map { it.id })
            onComplete()
        }
    }

    fun deleteMultipleMediaItems(
        items: List<MediaItem>,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val pairs = items.map { it.uri to it.path }
            when (val res = FileDeletionHelper.deleteMultipleMediaItems(context, pairs)) {
                is DeletionResult.Success -> {
                    mediaRepository.deleteMediaItems(items.map { it.id })
                    onComplete()
                }
                is DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is DeletionResult.Error -> {
                    mediaRepository.deleteMediaItems(items.map { it.id })
                    onComplete()
                }
            }
        }
    }

    fun deleteMediaItem(
        item: MediaItem,
        context: Context,
        onConsentRequired: (IntentSenderRequest) -> Unit,
        onComplete: () -> Unit = {},
    ) {
        deleteMultipleMediaItems(
            items = listOf(item),
            context = context,
            onConsentRequired = onConsentRequired,
            onComplete = onComplete,
        )
    }

    val playlists: StateFlow<List<Playlist>> = mediaRepository.getPlaylists()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {
        viewModelScope.launch {
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }

    fun addMultipleMediaToPlaylist(playlistId: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            mediaItemIds.forEach { mediaItemId ->
                mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
            }
        }
    }

    fun createPlaylistAndAddMedia(title: String, mediaItemId: String) {
        viewModelScope.launch {
            val playlistId = mediaRepository.createPlaylist(title)
            mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
        }
    }

    fun createPlaylistAndAddMultipleMedia(title: String, mediaItemIds: List<String>) {
        viewModelScope.launch {
            val playlistId = mediaRepository.createPlaylist(title)
            mediaItemIds.forEach { mediaItemId ->
                mediaRepository.addMediaToPlaylist(playlistId, mediaItemId)
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItem(itemId)
        }
    }

    fun onConsentDeleteMultipleSuccess(itemIds: List<String>) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItems(itemIds)
        }
    }
}

@Composable
fun MusicRoute(
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MusicViewModel = hiltViewModel(),
) {
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val audioFolders by viewModel.audioFolders.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val hiResCount by viewModel.hiResCount.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var pendingDeleteItems by remember { mutableStateOf<List<MediaItem>?>(null) }
    var pendingConsentDeleteIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            if (pendingConsentDeleteIds.isNotEmpty()) {
                viewModel.onConsentDeleteMultipleSuccess(pendingConsentDeleteIds)
            }
        }
        pendingConsentDeleteIds = emptyList()
    }

    if (pendingDeleteItems != null) {
        val targetItems = pendingDeleteItems!!
        DeleteConfirmationDialog(
            items = targetItems,
            onConfirm = { moveToTrash ->
                if (moveToTrash) {
                    viewModel.moveItemsToTrash(targetItems) {
                        Toast.makeText(
                            context,
                            if (targetItems.size == 1) "Moved '${targetItems.first().title}' to Trash (30 days)"
                            else "Moved ${targetItems.size} items to Trash (30 days)",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                } else {
                    viewModel.deleteMultipleMediaItems(
                        items = targetItems,
                        context = context,
                        onConsentRequired = { request ->
                            pendingConsentDeleteIds = targetItems.map { it.id }
                            consentLauncher.launch(request)
                        },
                        onComplete = {
                            Toast.makeText(
                                context,
                                if (targetItems.size == 1) "Permanently deleted '${targetItems.first().title}'"
                                else "Permanently deleted ${targetItems.size} items",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }
                pendingDeleteItems = null
            },
            onDismiss = { pendingDeleteItems = null },
        )
    }

    MusicScreen(
        songs = songs,
        albums = albums,
        artists = artists,
        folders = audioFolders,
        playlists = playlists,
        categories = viewModel.categories,
        selectedCategory = selectedCategory,
        viewMode = viewMode,
        isLoading = isLoading,
        hiResCount = hiResCount,
        onCategorySelect = viewModel::selectCategory,
        onViewModeChange = viewModel::setViewMode,
        onMediaClick = onMediaClick,
        onFolderClick = onFolderClick,
        onSearchClick = onSearchClick,
        onSettingsClick = onSettingsClick,
        onMediaDetailsClick = onMediaDetailsClick,
        onAddToPlaylist = { playlist, item -> viewModel.addMediaToPlaylist(playlist.id, item.id) },
        onAddMultipleToPlaylist = { playlist, items -> viewModel.addMultipleMediaToPlaylist(playlist.id, items.map { it.id }) },
        onCreatePlaylistAndAdd = { title, item -> viewModel.createPlaylistAndAddMedia(title, item.id) },
        onDeleteMediaItems = { items ->
            pendingDeleteItems = items
        },
        onMoveToVault = { item ->
            viewModel.moveToVault(item) {
                Toast.makeText(context, "Moved '${item.title}' to Private Vault", Toast.LENGTH_SHORT).show()
            }
        },
        onMoveItemsToVault = { items ->
            viewModel.moveItemsToVault(items) {
                Toast.makeText(context, "Moved ${items.size} song(s) to Private Vault", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = modifier,
    )
}

@Composable
fun MusicScreen(
    songs: List<MediaItem>,
    albums: List<AlbumItem>,
    artists: List<ArtistItem>,
    folders: List<Folder>,
    playlists: List<Playlist> = emptyList(),
    categories: List<String>,
    selectedCategory: String,
    viewMode: String,
    isLoading: Boolean,
    hiResCount: Int,
    onCategorySelect: (String) -> Unit,
    onViewModeChange: (String) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onFolderClick: (Folder) -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMediaDetailsClick: (MediaItem) -> Unit,
    onDeleteMediaItems: (List<MediaItem>) -> Unit,
    onMoveToVault: (MediaItem) -> Unit = {},
    onMoveItemsToVault: (List<MediaItem>) -> Unit = {},
    onAddToPlaylist: (Playlist, MediaItem) -> Unit = { _, _ -> },
    onAddMultipleToPlaylist: (Playlist, List<MediaItem>) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, MediaItem) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var activeBottomSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    BackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
    }

    if (playlistTargetItem != null) {
        val target = playlistTargetItem!!
        AddToPlaylistBottomSheet(
            playlists = playlists,
            onSelectPlaylist = { playlist ->
                onAddToPlaylist(playlist, target)
                playlistTargetItem = null
            },
            onCreatePlaylist = { name ->
                onCreatePlaylistAndAdd(name, target)
                playlistTargetItem = null
            },
            onDismiss = { playlistTargetItem = null },
        )
    }

    if (activeBottomSheetItem != null) {
        val item = activeBottomSheetItem!!
        MediaActionBottomSheet(
            mediaItem = item,
            onDismiss = { activeBottomSheetItem = null },
            onPlay = {
                activeBottomSheetItem = null
                onMediaClick(item)
            },
            onAddToPlaylist = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                playlistTargetItem = target
            },
            onMoveToVault = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onMoveToVault(target)
            },
            onDelete = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onDeleteMediaItems(listOf(target))
            },
            onDetails = {
                val target = activeBottomSheetItem
                activeBottomSheetItem = null
                if (target != null) onMediaDetailsClick(target)
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (isSelectionMode) {
            LumioTopBar(
                title = "${selectedIds.size} selected",
                navigationIcon = {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Exit Selection",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
                actions = {
                    val allSelected = selectedIds.size == songs.size && songs.isNotEmpty()
                    IconButton(onClick = {
                        selectedIds = if (allSelected) emptySet() else songs.map { it.id }.toSet()
                    }) {
                        Icon(
                            imageVector = if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                            contentDescription = if (allSelected) "Deselect All" else "Select All",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    IconButton(onClick = {
                        val selectedMedia = songs.filter { it.id in selectedIds }
                        val uris = selectedMedia.mapNotNull { it.uri.takeIf { u -> u.isNotBlank() }?.let { u -> Uri.parse(u) } }
                        if (uris.isNotEmpty()) {
                            val shareIntent = Intent().apply {
                                action = if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
                                type = "audio/*"
                                if (uris.size == 1) {
                                    putExtra(Intent.EXTRA_STREAM, uris.first())
                                } else {
                                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                                }
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share ${selectedMedia.size} song(s)"))
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Selected",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    if (playlists.isNotEmpty()) {
                        IconButton(onClick = {
                            val target = songs.firstOrNull { it.id in selectedIds }
                            if (target != null) {
                                playlistTargetItem = target
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = "Add to Playlist",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }
                    }

                    IconButton(onClick = {
                        val targetMedia = songs.filter { it.id in selectedIds }
                        if (targetMedia.isNotEmpty()) {
                            onMoveItemsToVault(targetMedia)
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Move to Private Vault",
                            tint = LumioTheme.colors.primary,
                        )
                    }

                    IconButton(onClick = {
                        val targetMedia = songs.filter { it.id in selectedIds }
                        if (targetMedia.isNotEmpty()) {
                            onDeleteMediaItems(targetMedia)
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Selected",
                            tint = LumioTheme.colors.error,
                        )
                    }
                },
            )
        } else {
            LumioTopBar(
                title = "Music",
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Music",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    IconButton(
                        onClick = {
                            val nextMode = when (viewMode) {
                                "LIST" -> "DETAILED"
                                "DETAILED" -> "GRID"
                                else -> "LIST"
                            }
                            onViewModeChange(nextMode)
                        },
                    ) {
                        val icon = when (viewMode) {
                            "LIST" -> Icons.AutoMirrored.Filled.ViewList
                            "DETAILED" -> Icons.Default.ViewStream
                            else -> Icons.Default.GridView
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "View Mode",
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
        }

        // Hero Controls Bar: "Play All" and "Shuffle"
        if (songs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { songs.firstOrNull()?.let(onMediaClick) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All", style = LumioTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { songs.shuffled().firstOrNull()?.let(onMediaClick) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(imageVector = Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle", style = LumioTheme.typography.labelLarge)
                }
            }

            // Music Stats info (e.g. tracks count, Hi-Res badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${songs.size} ${if (songs.size == 1) "track" else "tracks"}",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
                if (hiResCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = "HI-RES AUDIO ($hiResCount)",
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
        ) {
            categories.forEach { category ->
                val isSelected = category == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelect(category) },
                    label = {
                        Text(
                            text = category,
                            style = LumioTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LumioTheme.colors.primaryContainer,
                        selectedLabelColor = LumioTheme.colors.primary,
                        containerColor = LumioTheme.colors.surfaceContainerLow,
                        labelColor = LumioTheme.colors.onSurfaceVariant,
                    ),
                    border = null,
                    shape = RoundedCornerShape(8.dp),
                )
            }
        }

        if (isLoading && songs.isEmpty()) {
            MediaListItemSkeleton()
        } else {
            when (selectedCategory) {
                "Albums" -> {
                    if (albums.isEmpty()) {
                        EmptyState(
                            title = "No Albums",
                            description = "No audio albums found on this device.",
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            contentPadding = PaddingValues(
                                start = LumioTheme.spacing.marginMobile,
                                end = LumioTheme.spacing.marginMobile,
                                top = 8.dp,
                                bottom = 168.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(albums, key = { it.name }) { album ->
                                AlbumCard(
                                    album = album,
                                    onClick = { album.tracks.firstOrNull()?.let(onMediaClick) },
                                )
                            }
                        }
                    }
                }
                "Artists" -> {
                    if (artists.isEmpty()) {
                        EmptyState(
                            title = "No Artists",
                            description = "No artists found in audio library.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 168.dp),
                        ) {
                            items(artists, key = { it.name }) { artist ->
                                ArtistListItem(
                                    artist = artist,
                                    onClick = { artist.tracks.firstOrNull()?.let(onMediaClick) },
                                )
                                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
                "Folders" -> {
                    if (folders.isEmpty()) {
                        EmptyState(
                            title = "No Music Folders",
                            description = "No folders containing audio files found on this device.",
                        )
                    } else {
                        when (viewMode) {
                            "LIST" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(folders, key = { it.id }) { folder ->
                                        FolderListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(folders, key = { it.id }) { folder ->
                                        FolderDetailedListItem(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(150.dp),
                                    contentPadding = PaddingValues(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = 8.dp,
                                        bottom = 168.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(folders, key = { it.id }) { folder ->
                                        FolderCard(
                                            folder = folder,
                                            onClick = onFolderClick,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    // "All Songs"
                    if (songs.isEmpty()) {
                        EmptyState(
                            title = "No Music Found",
                            description = "No playable audio tracks found on this device.",
                        )
                    } else {
                        when (viewMode) {
                            "GRID" -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(150.dp),
                                    contentPadding = PaddingValues(
                                        start = LumioTheme.spacing.marginMobile,
                                        end = LumioTheme.spacing.marginMobile,
                                        top = 8.dp,
                                        bottom = 168.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(songs, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedIds
                                        MediaCard(
                                            mediaItem = item,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                                } else {
                                                    onMediaClick(item)
                                                }
                                            },
                                            onLongClick = {
                                                if (!isSelectionMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedIds = setOf(item.id)
                                                }
                                            },
                                            isSelectionMode = isSelectionMode,
                                            isSelected = isSelected,
                                            format = CardFormat.POSTER,
                                            onMoreClick = { activeBottomSheetItem = item },
                                        )
                                    }
                                }
                            }
                            "DETAILED" -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(songs, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedIds
                                        MediaDetailedListItem(
                                            mediaItem = item,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                                } else {
                                                    onMediaClick(item)
                                                }
                                            },
                                            onLongClick = {
                                                if (!isSelectionMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedIds = setOf(item.id)
                                                }
                                            },
                                            isSelectionMode = isSelectionMode,
                                            isSelected = isSelected,
                                            onMoreClick = { activeBottomSheetItem = item },
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
                                    }
                                }
                            }
                            else -> {
                                // LIST (Default for music)
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 168.dp),
                                ) {
                                    items(songs, key = { it.id }) { item ->
                                        val isSelected = item.id in selectedIds
                                        MediaListItem(
                                            mediaItem = item,
                                            onClick = {
                                                if (isSelectionMode) {
                                                    selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                                } else {
                                                    onMediaClick(item)
                                                }
                                            },
                                            onLongClick = {
                                                if (!isSelectionMode) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedIds = setOf(item.id)
                                                }
                                            },
                                            isSelectionMode = isSelectionMode,
                                            isSelected = isSelected,
                                            onMoreClick = { activeBottomSheetItem = item },
                                        )
                                        HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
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
private fun AlbumCard(
    album: AlbumItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LumioTheme.colors.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            if (!album.coverUri.isNullOrBlank()) {
                AsyncImage(
                    model = album.coverUri,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Album,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.name,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = LumioTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = buildString {
                album.artist?.let { append(it) }
                if (isNotEmpty()) append(" • ")
                append("${album.tracks.size} ${if (album.tracks.size == 1) "track" else "tracks"}")
            },
            style = LumioTheme.typography.labelSmall,
            color = LumioTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun ArtistListItem(
    artist: ArtistItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(48.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${artist.tracks.size} ${if (artist.tracks.size == 1) "song" else "songs"}",
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
    }
}
