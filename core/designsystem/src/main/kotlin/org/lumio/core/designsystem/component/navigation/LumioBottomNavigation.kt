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

import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.unit.dp

enum class LumioNavDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String,
) {
    HOME("Home", Icons.Default.Home, "Navigate to Home"),
    LIBRARY("Library", Icons.Default.VideoLibrary, "Navigate to Library"),
    PLAYLISTS("Playlists", Icons.AutoMirrored.Filled.PlaylistPlay, "Navigate to Playlists"),
    SEARCH("Search", Icons.Default.Search, "Search Media"),
    FAVORITES("Favorites", Icons.Default.Favorite, "Navigate to Favorites"),
    SETTINGS("Settings", Icons.Default.Settings, "Navigate to Settings"),
}

val DefaultBottomNavDestinations = listOf(
    LumioNavDestination.HOME,
    LumioNavDestination.LIBRARY,
    LumioNavDestination.PLAYLISTS,
    LumioNavDestination.FAVORITES,
    LumioNavDestination.SETTINGS,
)

@Composable
fun LumioBottomNavigation(
    currentDestination: LumioNavDestination,
    onNavigateToDestination: (LumioNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<LumioNavDestination> = DefaultBottomNavDestinations,
) {
    NavigationBar(
        modifier = modifier,
        containerColor = LumioTheme.colors.surfaceContainer,
        contentColor = LumioTheme.colors.onSurface,
        tonalElevation = 3.dp,
    ) {
        destinations.forEach { destination ->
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
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                        ),
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = LumioTheme.colors.primary,
                    selectedTextColor = LumioTheme.colors.primary,
                    indicatorColor = LumioTheme.colors.primary.copy(alpha = 0.18f),
                    unselectedIconColor = LumioTheme.colors.onSurfaceVariant,
                    unselectedTextColor = LumioTheme.colors.onSurfaceVariant,
                ),
            )
        }
    }
}
