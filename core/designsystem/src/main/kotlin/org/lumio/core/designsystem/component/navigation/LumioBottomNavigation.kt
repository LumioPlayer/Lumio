package org.lumio.core.designsystem.component.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.ripple
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme

enum class LumioNavDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String,
) {
    HOME("Home", Icons.Default.Home, "Navigate to Home"),
    LIBRARY("Library", Icons.Default.VideoLibrary, "Navigate to Library"),
    FOLDERS("Files", Icons.Default.Folder, "Navigate to Files"),
    SEARCH("Search", Icons.Default.Search, "Search Media"),
    FAVORITES("Favorites", Icons.Default.Favorite, "Navigate to Favorites"),
    SETTINGS("Settings", Icons.Default.Settings, "Navigate to Settings"),
}

val DefaultBottomNavDestinations = listOf(
    LumioNavDestination.HOME,
    LumioNavDestination.LIBRARY,
    LumioNavDestination.FOLDERS,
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
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LumioTheme.colors.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f),
                thickness = 0.8.dp,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = destination == currentDestination
                    val iconColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(LumioTheme.motion.durationNormal, easing = LumioTheme.motion.curveDecelerate),
                        label = "bottomNavIconColor",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(LumioTheme.motion.durationNormal, easing = LumioTheme.motion.curveDecelerate),
                        label = "bottomNavTextColor",
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary.copy(alpha = 0.16f) else Color.Transparent,
                        animationSpec = tween(LumioTheme.motion.durationNormal, easing = LumioTheme.motion.curveDecelerate),
                        label = "bottomNavIndicatorColor",
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 52.dp else 36.dp,
                        animationSpec = LumioTheme.motion.springSnappyDp,
                        label = "bottomNavIndicatorWidth",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 1.0f,
                        animationSpec = LumioTheme.motion.springSnappy,
                        label = "bottomNavIconScale",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, radius = 28.dp),
                                role = Role.Tab,
                                onClick = { onNavigateToDestination(destination) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(indicatorWidth)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(indicatorColor),
                                contentAlignment = Alignment.Center,
                            ) {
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
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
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
