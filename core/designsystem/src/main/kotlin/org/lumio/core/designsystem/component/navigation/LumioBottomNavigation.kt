package org.lumio.core.designsystem.component.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme

enum class LumioNavDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String,
) {
    HOME("Home", Icons.Default.Home, "Navigate to Home"),
    VIDEOS("Videos", Icons.Default.VideoLibrary, "Navigate to Videos"),
    MUSIC("Music", Icons.Default.MusicNote, "Navigate to Music"),
    FOLDERS("Files", Icons.Default.Folder, "Navigate to Files"),
    LIBRARY("Library", Icons.Default.VideoLibrary, "Navigate to Library"),
    SEARCH("Search", Icons.Default.Search, "Search Media"),
    FAVORITES("Favorites", Icons.Default.Favorite, "Navigate to Favorites"),
    SETTINGS("Settings", Icons.Default.Settings, "Navigate to Settings"),
}

val DefaultBottomNavDestinations = listOf(
    LumioNavDestination.HOME,
    LumioNavDestination.VIDEOS,
    LumioNavDestination.MUSIC,
    LumioNavDestination.FOLDERS,
)

@Composable
fun LumioBottomNavigation(
    currentDestination: LumioNavDestination,
    onNavigateToDestination: (LumioNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<LumioNavDestination> = DefaultBottomNavDestinations,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LumioTheme.colors.surfaceContainerLow.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = destination == currentDestination
                    val haptic = LocalHapticFeedback.current
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.10f else if (isPressed) 0.92f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "bottomNavIconScale",
                    )

                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 54.dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "bottomNavIndicatorWidth",
                    )

                    val iconColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "bottomNavIconColor",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "bottomNavTextColor",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!selected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onNavigateToDestination(destination)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(30.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (indicatorWidth > 0.dp) {
                                    Box(
                                        modifier = Modifier
                                            .width(indicatorWidth)
                                            .height(30.dp)
                                            .clip(CircleShape)
                                            .background(LumioTheme.colors.primary.copy(alpha = 0.14f))
                                            .border(
                                                width = 0.6.dp,
                                                color = LumioTheme.colors.primary.copy(alpha = 0.22f),
                                                shape = CircleShape,
                                            ),
                                    )
                                }

                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.contentDescription,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            Text(
                                text = destination.title,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
