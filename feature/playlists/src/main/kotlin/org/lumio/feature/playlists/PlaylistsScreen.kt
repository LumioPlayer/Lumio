package org.lumio.feature.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playlist.Playlist

@Composable
fun PlaylistsRoute(
    onPlaylistClick: (Playlist) -> Unit,
    modifier: Modifier = Modifier,
) {
    PlaylistsScreen(
        playlists = emptyList(),
        onPlaylistClick = onPlaylistClick,
        onCreatePlaylistClick = {},
        modifier = modifier,
    )
}

@Composable
fun PlaylistsScreen(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = LumioTheme.colors.background,
        topBar = { LumioTopBar(title = "Playlists") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreatePlaylistClick,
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
                    title = "No playlists",
                    description = "Create custom playlists to organize your favorite movies, series, or video clips.",
                    actionLabel = "Create Playlist",
                    onActionClick = onCreatePlaylistClick,
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(LumioTheme.spacing.marginMobile),
                    verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        Text(text = playlist.title, style = LumioTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
