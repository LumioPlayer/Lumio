package org.lumio.feature.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    fabBottomPadding: Dp = 72.dp,
    modifier: Modifier = Modifier,
    viewModel: PlaylistsViewModel = hiltViewModel(),
) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistTitle by remember { mutableStateOf("") }

    if (showCreateDialog) {
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(Unit) {
            delay(150)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Throwable) {}
        }

        val handleCreate = {
            val trimmed = newPlaylistTitle.trim()
            if (trimmed.isNotBlank()) {
                viewModel.createPlaylist(trimmed)
                newPlaylistTitle = ""
                showCreateDialog = false
            }
        }

        AlertDialog(
            onDismissRequest = {
                newPlaylistTitle = ""
                showCreateDialog = false
            },
            title = { Text(text = "Create Playlist", style = LumioTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = newPlaylistTitle,
                    onValueChange = { newPlaylistTitle = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { handleCreate() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = handleCreate,
                ) {
                    Text("Create", color = LumioTheme.colors.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newPlaylistTitle = ""
                    showCreateDialog = false
                }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    PlaylistsScreen(
        playlists = playlists,
        onPlaylistClick = onPlaylistClick,
        onCreatePlaylistClick = { showCreateDialog = true },
        onBackClick = onBackClick,
        onDeletePlaylist = viewModel::deletePlaylist,
        fabBottomPadding = fabBottomPadding,
        modifier = modifier,
    )
}

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onBackClick: () -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    fabBottomPadding: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    var playlistPendingDelete by remember { mutableStateOf<Playlist?>(null) }

    if (playlistPendingDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistPendingDelete = null },
            title = { Text(text = "Delete Playlist?", style = LumioTheme.typography.titleMedium) },
            text = { Text("Are you sure you want to delete \"${playlistPendingDelete?.title}\"? The media files will not be deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        playlistPendingDelete?.id?.let(onDeletePlaylist)
                        playlistPendingDelete = null
                    },
                ) {
                    Text("Delete", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistPendingDelete = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LumioTheme.colors.background,
        topBar = {
            LumioTopBar(
                title = "Playlists",
                onBackClick = onBackClick,
                actions = {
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreatePlaylistClick,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = fabBottomPadding),
                containerColor = LumioTheme.colors.primaryContainer,
                contentColor = LumioTheme.colors.onPrimaryContainer,
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Create Playlist")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (playlists.isEmpty()) {
                EmptyState(
                    title = "No playlists yet",
                    description = "Create custom playlists to organize your favorite movies, songs, or video clips.",
                    actionLabel = "Create Playlist",
                    onActionClick = onCreatePlaylistClick,
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = LumioTheme.spacing.marginMobile,
                        end = LumioTheme.spacing.marginMobile,
                        top = LumioTheme.spacing.marginMobile,
                        bottom = 168.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        var showMenu by remember { mutableStateOf(false) }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = LumioTheme.colors.surfaceContainer,
                            onClick = { onPlaylistClick(playlist) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LumioTheme.colors.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column {
                                        Text(
                                            text = playlist.title,
                                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${playlist.itemCount} ${if (playlist.itemCount == 1) "track" else "tracks"}",
                                            style = LumioTheme.typography.bodySmall,
                                            color = LumioTheme.colors.onSurfaceVariant,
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
