package org.lumio.core.designsystem.component.topbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.lumio.core.designsystem.theme.LumioTheme

/**
 * Top action bar displayed when multi-selection mode is active across library screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectTopBar(
    selectedCount: Int,
    totalCount: Int,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onMoveToVault: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        title = {
            Text(
                text = "$selectedCount selected",
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
            )
        },
        navigationIcon = {
            IconButton(onClick = onClearSelection) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear selection",
                    tint = LumioTheme.colors.onSurface,
                )
            }
        },
        actions = {
            IconButton(onClick = onToggleSelectAll) {
                Icon(
                    imageVector = Icons.Default.SelectAll,
                    contentDescription = if (selectedCount == totalCount) "Deselect all" else "Select all",
                    tint = LumioTheme.colors.onSurface,
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = LumioTheme.colors.onSurface,
                )
            }
            IconButton(onClick = onAddToPlaylist) {
                Icon(
                    imageVector = Icons.Default.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = LumioTheme.colors.onSurface,
                )
            }
            IconButton(onClick = onMoveToVault) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Move to private vault",
                    tint = LumioTheme.colors.onSurface,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete selected",
                    tint = LumioTheme.colors.error,
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = LumioTheme.colors.surfaceContainerHigh,
        ),
        modifier = modifier,
    )
}
