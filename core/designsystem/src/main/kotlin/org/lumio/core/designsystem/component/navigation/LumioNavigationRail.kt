package org.lumio.core.designsystem.component.navigation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun LumioNavigationRail(
    currentDestination: LumioNavDestination,
    onNavigateToDestination: (LumioNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<LumioNavDestination> = DefaultBottomNavDestinations,
    header: @Composable (ColumnScope.() -> Unit)? = null,
) {
    NavigationRail(
        modifier = modifier,
        containerColor = LumioTheme.colors.surfaceContainerLowest,
        contentColor = LumioTheme.colors.onSurface,
        header = header,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        destinations.forEach { destination ->
            val selected = destination == currentDestination
            NavigationRailItem(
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
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = LumioTheme.colors.onPrimaryContainer,
                    selectedTextColor = LumioTheme.colors.primary,
                    indicatorColor = LumioTheme.colors.primaryContainer,
                    unselectedIconColor = LumioTheme.colors.onSurfaceVariant,
                    unselectedTextColor = LumioTheme.colors.onSurfaceVariant,
                ),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
