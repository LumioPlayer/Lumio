package org.lumio.core.designsystem.component.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.profile.CircularAvatarView
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun LumioNavigationRail(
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
        modifier = modifier
            .width(80.dp)
            .fillMaxHeight(),
        color = navColor,
        tonalElevation = 0.dp,
        border = navBorder,
    ) {
        Row(
            modifier = Modifier.fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top: Lumio Brand Emblem
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    LumioLogo(size = 28.dp)
                }

                // Middle: Nav Destinations
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    destinations.forEach { destination ->
                        val selected = destination == currentDestination
                        val haptic = LocalHapticFeedback.current
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else if (isPressed) 0.94f else 1.0f,
                            animationSpec = tween(180),
                            label = "navRailIconScale",
                        )

                        val iconColor by animateColorAsState(
                            targetValue = if (selected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            animationSpec = tween(180),
                            label = "navRailIconColor",
                        )

                        val indicatorAlpha by animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = tween(180),
                            label = "navRailIndicatorAlpha",
                        )

                        Box(
                            modifier = Modifier
                                .padding(vertical = 6.dp)
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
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
                            if (indicatorAlpha > 0f) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp, 36.dp)
                                        .graphicsLayer { alpha = indicatorAlpha }
                                        .background(
                                            color = LumioTheme.colors.primary.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(12.dp),
                                        ),
                                )
                            }

                            if (destination == LumioNavDestination.PROFILE) {
                                CircularAvatarView(
                                    avatarId = profileAvatarId,
                                    customAvatarUri = profileCustomAvatarUri,
                                    size = 26.dp,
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

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (!isGlass) {
                VerticalDivider(
                    thickness = 0.5.dp,
                    color = LumioTheme.colors.outlineVariant,
                )
            }
        }
    }
}
