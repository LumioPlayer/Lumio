package org.lumio.core.designsystem.component.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import org.lumio.core.designsystem.theme.LumioTheme

enum class LumioNavDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String,
) {
    HOME("Home", Icons.Default.Home, "Navigate to Home"),
    LIBRARY("Library", Icons.Default.VideoLibrary, "Navigate to Library"),
    PLAYLISTS("Playlists", Icons.AutoMirrored.Filled.PlaylistPlay, "Navigate to Playlists"),
    FAVORITES("Favorites", Icons.Default.Favorite, "Navigate to Favorites"),
    SETTINGS("Settings", Icons.Default.Settings, "Navigate to Settings"),
}

@Composable
fun LumioBottomNavigation(
    currentDestination: LumioNavDestination,
    onNavigateToDestination: (LumioNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = LumioTheme.colors.surfaceContainerLowest,
        contentColor = LumioTheme.colors.onSurface,
    ) {
        LumioNavDestination.values().forEach { destination ->
            val selected = destination == currentDestination
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigateToDestination(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.contentDescription,
                    )
                },
                label = {
                    Text(
                        text = destination.title,
                        style = LumioTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = LumioTheme.colors.onPrimaryContainer,
                    selectedTextColor = LumioTheme.colors.primary,
                    indicatorColor = LumioTheme.colors.primaryContainer,
                    unselectedIconColor = LumioTheme.colors.onSurfaceVariant,
                    unselectedTextColor = LumioTheme.colors.onSurfaceVariant,
                ),
            )
        }
    }
}
