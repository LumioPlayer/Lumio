package org.lumio.feature.playlists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.lumio.core.common.util.CountLabel
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.PlaylistArtworkCollage
import org.lumio.core.designsystem.component.chip.LumioPillFilterChip
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playlist.Playlist
import org.lumio.data.repository.MediaRepository
import javax.inject.Inject

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
) : ViewModel() {
    val playlists: StateFlow<List<Playlist>> = mediaRepository.getPlaylists().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun createPlaylist(title: String) {
        viewModelScope.launch {
            mediaRepository.createPlaylist(title)
        }
    }

    fun renamePlaylist(playlistId: String, newTitle: String) {
        viewModelScope.launch {
            mediaRepository.renamePlaylist(playlistId, newTitle)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            mediaRepository.deletePlaylist(playlistId)
        }
    }
}

@Composable
fun PlaylistsRoute(
    onPlaylistClick: (Playlist) -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistTitle by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Create Playlist",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistTitle,
                    onValueChange = { newPlaylistTitle = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    shape = LumioTheme.customShapes.control,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newPlaylistTitle.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.createPlaylist(trimmed)
                            newPlaylistTitle = ""
                            showCreateDialog = false
                        }
                    },
                ) {
                    Text("Create", color = LumioTheme.colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }

    PlaylistsScreen(
        playlists = playlists,
        onPlaylistClick = onPlaylistClick,
        onCreatePlaylistClick = { showCreateDialog = true },
        onRenamePlaylist = viewModel::renamePlaylist,
        onBackClick = onBackClick,
        onDeletePlaylist = viewModel::deletePlaylist,
        modifier = modifier,
    )
}

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onRenamePlaylist: (String, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var viewMode by rememberSaveable { mutableStateOf("GRID") }
    var selectedFilter by rememberSaveable { mutableStateOf("All Playlists") }
    var playlistPendingDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistPendingRename by remember { mutableStateOf<Playlist?>(null) }
    var renameTitleInput by remember { mutableStateOf("") }

    val filteredPlaylists = remember(playlists, selectedFilter) {
        when (selectedFilter) {
            "Smart Playlists" -> playlists.filter { it.isSmart }
            else -> playlists
        }
    }

    if (playlistPendingRename != null) {
        AlertDialog(
            onDismissRequest = { playlistPendingRename = null },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Rename Playlist",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                OutlinedTextField(
                    value = renameTitleInput,
                    onValueChange = { renameTitleInput = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    shape = LumioTheme.customShapes.control,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameTitleInput.trim()
                        if (trimmed.isNotBlank()) {
                            playlistPendingRename?.let { onRenamePlaylist(it.id, trimmed) }
                            playlistPendingRename = null
                        }
                    },
                ) {
                    Text("Rename", color = LumioTheme.colors.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistPendingRename = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }

    if (playlistPendingDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistPendingDelete = null },
            shape = LumioTheme.customShapes.cardLarge,
            title = {
                Text(
                    text = "Delete Playlist?",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                Text(
                    "Are you sure you want to delete \"${playlistPendingDelete?.title}\"? The media files will not be deleted.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        playlistPendingDelete?.id?.let(onDeletePlaylist)
                        playlistPendingDelete = null
                    },
                ) {
                    Text("Delete", color = LumioTheme.colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistPendingDelete = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        )
    }

    LumioScreen(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                LumioTopBar(
                    title = "Playlists",
                    onBackClick = onBackClick,
                    actions = {
                        IconButton(
                            onClick = {
                                viewMode = if (viewMode == "GRID") "LIST" else "GRID"
                            },
                        ) {
                            Icon(
                                imageVector = if (viewMode == "GRID") Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                contentDescription = "Toggle View Mode",
                                tint = LumioTheme.colors.onSurface,
                            )
                        }
                        IconButton(onClick = onCreatePlaylistClick) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Create Playlist",
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
                ) {
                    LumioPillFilterChip(
                        selected = selectedFilter == "All Playlists",
                        onClick = { selectedFilter = "All Playlists" },
                        label = "All Playlists",
                    )
                    LumioPillFilterChip(
                        selected = selectedFilter == "Smart Playlists",
                        onClick = { selectedFilter = "Smart Playlists" },
                        label = "Smart Playlists",
                    )
                }

                if (filteredPlaylists.isEmpty()) {
                    EmptyState(
                        title = "No playlists yet",
                        description = "Create custom playlists to organize your favorite movies, songs, or video clips.",
                        actionLabel = "Create Playlist",
                        onActionClick = onCreatePlaylistClick,
                    )
                } else if (viewMode == "GRID") {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(160.dp),
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.space8,
                            bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    ) {
                        items(filteredPlaylists, key = { it.id }) { playlist ->
                            PlaylistGridCard(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = LumioTheme.spacing.marginMobile,
                            bottom = 16.dp + LumioTheme.miniPlayerPadding + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                    ) {
                        items(filteredPlaylists, key = { it.id }) { playlist ->
                            var showMenu by remember { mutableStateOf(false) }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = LumioTheme.customShapes.mediaCard,
                                color = LumioTheme.colors.surfaceContainer,
                                border = if (LumioTheme.cardGlassmorphism) {
                                    BorderStroke(
                                        1.dp,
                                        Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.32f),
                                                Color.White.copy(alpha = 0.08f),
                                            ),
                                        ),
                                    )
                                } else null,
                                onClick = { onPlaylistClick(playlist) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        PlaylistArtworkCollage(
                                            artworkUris = playlist.artworkUris,
                                            modifier = Modifier.size(52.dp),
                                        )

                                        Spacer(modifier = Modifier.width(14.dp))

                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = playlist.title,
                                                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = LumioTheme.colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (playlist.isSmart) {
                                                    Surface(
                                                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.7f),
                                                        shape = RoundedCornerShape(4.dp),
                                                    ) {
                                                        Text(
                                                            text = "Smart",
                                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = LumioTheme.colors.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            val countText = CountLabel.tracks(playlist.itemCount)
                                            val subtitleText = if (playlist.totalDurationMs > 0L) {
                                                "$countText • ${TimeFormatter.formatDuration(playlist.totalDurationMs)}"
                                            } else {
                                                countText
                                            }
                                            Text(
                                                text = subtitleText,
                                                style = LumioTheme.typography.bodySmall,
                                                color = LumioTheme.colors.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Box {
                                        IconButton(onClick = { showMenu = true }) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = "Options",
                                                tint = LumioTheme.colors.onSurfaceVariant,
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showMenu,
                                            onDismissRequest = { showMenu = false },
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Open Playlist") },
                                                leadingIcon = {
                                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    onPlaylistClick(playlist)
                                                },
                                            )
                                            if (!playlist.isSmart) {
                                                DropdownMenuItem(
                                                    text = { Text("Rename") },
                                                    leadingIcon = {
                                                        Icon(imageVector = Icons.Default.Edit, contentDescription = null)
                                                    },
                                                    onClick = {
                                                        showMenu = false
                                                        renameTitleInput = playlist.title
                                                        playlistPendingRename = playlist
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Delete Playlist", color = LumioTheme.colors.error) },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Default.DeleteOutline,
                                                            contentDescription = null,
                                                            tint = LumioTheme.colors.error,
                                                        )
                                                    },
                                                    onClick = {
                                                        showMenu = false
                                                        playlistPendingDelete = playlist
                                                    },
                                                )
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
}

@Composable
private fun PlaylistGridCard(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = LumioTheme.customShapes.mediaCard,
        color = LumioTheme.colors.surfaceContainer,
        border = if (LumioTheme.cardGlassmorphism) {
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
            )
        } else {
            BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f))
        },
        modifier = modifier
            .fillMaxWidth()
            .clip(LumioTheme.customShapes.mediaCard)
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                PlaylistArtworkCollage(
                    artworkUris = playlist.artworkUris,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.6f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.65f),
                            ),
                        ),
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = CountLabel.tracks(playlist.itemCount),
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (playlist.isSmart) {
                    Surface(
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "Smart",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = LumioTheme.colors.primary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClick),
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = LumioTheme.colors.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = playlist.title,
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (playlist.totalDurationMs > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = TimeFormatter.formatDuration(playlist.totalDurationMs),
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
