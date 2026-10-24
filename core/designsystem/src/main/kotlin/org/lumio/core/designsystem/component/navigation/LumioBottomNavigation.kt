package org.lumio.core.designsystem.component.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.profile.CircularAvatarView
import org.lumio.core.designsystem.theme.LumioTheme

enum class LumioNavDestination(
    val title: String,
    val icon: ImageVector,
    val contentDescription: String,
) {
    FOLDERS("Files", Icons.Default.Folder, "Navigate to Files"),
    VIDEOS("Videos", Icons.Default.Movie, "Navigate to Videos"),
    AUDIO("Audio", Icons.Default.MusicNote, "Navigate to Audio"),
    PROFILE("Profile", Icons.Default.Person, "Navigate to Profile"),
    HOME("Home", Icons.Default.Home, "Navigate to Home"),
    LIBRARY("Library", Icons.Default.VideoLibrary, "Navigate to Library"),
    SEARCH("Search", Icons.Default.Search, "Search Media"),
    FAVORITES("Favorites", Icons.Default.Favorite, "Navigate to Favorites"),
    SETTINGS("Settings", Icons.Default.Settings, "Navigate to Settings");

    companion object {
        @Deprecated("Use AUDIO instead", ReplaceWith("AUDIO"))
        val MUSIC get() = AUDIO
    }
}

val DefaultBottomNavDestinations = listOf(
    LumioNavDestination.FOLDERS,
    LumioNavDestination.VIDEOS,
    LumioNavDestination.AUDIO,
    LumioNavDestination.PROFILE,
)

@Composable
fun LumioBottomNavigation(
    currentDestination: LumioNavDestination,
    onNavigateToDestination: (LumioNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    destinations: List<LumioNavDestination> = DefaultBottomNavDestinations,
    profileAvatarId: String = "avatar_1",
    profileCustomAvatarUri: String? = null,
) {
    val isGlass = LumioTheme.cardGlassmorphism
    val navColor = if (isGlass) LumioTheme.colors.surfaceContainer.copy(alpha = 0.82f) else LumioTheme.colors.surfaceContainerLow
    val navBorder = if (isGlass) BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)) else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = navColor,
        tonalElevation = 0.dp,
        border = navBorder,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            if (!isGlass) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = LumioTheme.colors.outlineVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = destination == currentDestination
                    val haptic = LocalHapticFeedback.current
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else if (isPressed) 0.94f else 1.0f,
                        animationSpec = tween(180),
                        label = "bottomNavIconScale",
                    )

                    val iconColor by animateColorAsState(
                        targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "bottomNavIconColor",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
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
                        if (destination == LumioNavDestination.PROFILE) {
                            CircularAvatarView(
                                avatarId = profileAvatarId,
                                customAvatarUri = profileCustomAvatarUri,
                                size = 24.dp,
                                showBorderRing = selected,
                                ringColor = LumioTheme.colors.primary,
                                iconTint = iconColor,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                    alpha = if (selected) 1f else 0.72f
                                },
                            )
                        } else {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.contentDescription,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    },
                            )
                        }
                    }
                }
            }
        }
    }
}
