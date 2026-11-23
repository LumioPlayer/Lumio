package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerQuickAction
import org.lumio.feature.player.PlayerUiState

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

private data class DockTool(
    val id: String,
    val defaultLabel: String,
    val activeLabel: String,
    val icon: ImageVector,
    val isActive: Boolean,
    val onClick: () -> Unit,
)

/**
 * Standalone circular Quick-Tools Dock.
 * - Portrait: Row of separated circular frosted buttons placed below the top bar,
 *   expandable into tidy rows of remaining tools.
 * - Landscape: Horizontal row of separated circular frosted buttons placed in the top bar.
 */
@Composable
fun QuickToolsDock(
    uiState: PlayerUiState,
    isPortrait: Boolean,
    onShowSheet: (ActiveSheet) -> Unit,
    onToggleAudioMode: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onToggleABRepeat: () -> Unit = {},
    onToggleNightMode: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleStats: () -> Unit = {},
    onToggleQuickAction: (PlayerQuickAction) -> Unit = {},
    onUserInteraction: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val accentColor = VideoOverlayAccent

    val toolsList = remember(
        uiState.playbackSpeed,
        uiState.equalizerState.isEnabled,
        uiState.forceAudioMode,
        uiState.abRepeatStart,
        uiState.abRepeatEnd,
        uiState.sleepTimerRemainingMinutes,
        uiState.brightnessPercent,
        uiState.currentBrightness,
        uiState.isMuted,
        uiState.debugOverlayEnabled,
        onShowSheet,
        onToggleAudioMode,
        onTakeScreenshot,
        onToggleABRepeat,
        onToggleNightMode,
        onToggleMute,
        onToggleStats,
    ) {
        val activeBrightness = uiState.brightnessPercent ?: uiState.currentBrightness ?: 0.5f
        listOf(
            DockTool(
                id = "speed",
                defaultLabel = "Speed",
                activeLabel = "${uiState.playbackSpeed}x",
                icon = Icons.Rounded.Speed,
                isActive = uiState.playbackSpeed != 1.0f,
                onClick = { onShowSheet(ActiveSheet.SPEED) },
            ),
            DockTool(
                id = "equalizer",
                defaultLabel = "Equalizer",
                activeLabel = "EQ ON",
                icon = Icons.Rounded.Tune,
                isActive = uiState.equalizerState.isEnabled,
                onClick = { onShowSheet(ActiveSheet.EQUALIZER) },
            ),
            DockTool(
                id = "background_play",
                defaultLabel = "BG Play",
                activeLabel = "BG ON",
                icon = Icons.Rounded.Headphones,
                isActive = uiState.forceAudioMode,
                onClick = onToggleAudioMode,
            ),
            DockTool(
                id = "capture",
                defaultLabel = "Capture",
                activeLabel = "Capture",
                icon = Icons.Rounded.CameraAlt,
                isActive = false,
                onClick = onTakeScreenshot,
            ),
            DockTool(
                id = "ab_loop",
                defaultLabel = "A-B Loop",
                activeLabel = if (uiState.abRepeatEnd != null) "A⇄B" else "A→…",
                icon = Icons.Rounded.Repeat,
                isActive = uiState.abRepeatStart != null,
                onClick = onToggleABRepeat,
            ),
            DockTool(
                id = "sleep_timer",
                defaultLabel = "Sleep",
                activeLabel = "${uiState.sleepTimerRemainingMinutes}m",
                icon = Icons.Rounded.Timer,
                isActive = uiState.sleepTimerRemainingMinutes != null,
                onClick = { onShowSheet(ActiveSheet.SLEEP_TIMER) },
            ),
            DockTool(
                id = "night_mode",
                defaultLabel = "Night",
                activeLabel = "Night ON",
                icon = Icons.Rounded.DarkMode,
                isActive = activeBrightness < 0f,
                onClick = onToggleNightMode,
            ),
            DockTool(
                id = "mute",
                defaultLabel = "Mute",
                activeLabel = "Muted",
                icon = if (uiState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                isActive = uiState.isMuted,
                onClick = onToggleMute,
            ),
            DockTool(
                id = "audio_output",
                defaultLabel = "Output",
                activeLabel = "Output",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                isActive = false,
                onClick = { onShowSheet(ActiveSheet.AUDIO_OUTPUT) },
            ),
            DockTool(
                id = "stats",
                defaultLabel = "Stats",
                activeLabel = "Stats ON",
                icon = Icons.Rounded.BugReport,
                isActive = uiState.debugOverlayEnabled,
                onClick = onToggleStats,
            ),
            DockTool(
                id = "media_info",
                defaultLabel = "Info",
                activeLabel = "Info",
                icon = Icons.Rounded.Info,
                isActive = false,
                onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) },
            ),
            DockTool(
                id = "customize",
                defaultLabel = "Customize",
                activeLabel = "Customize",
                icon = Icons.Rounded.DashboardCustomize,
                isActive = false,
                onClick = { onShowSheet(ActiveSheet.MORE_OPTIONS) },
            ),
        )
    }

    val toolsMap = remember(toolsList) { toolsList.associateBy { it.id } }

    val pinnedIds = remember(uiState.quickActions) {
        val mapped = uiState.quickActions.mapNotNull { action ->
            when (action) {
                PlayerQuickAction.SPEED -> "speed"
                PlayerQuickAction.EQUALIZER -> "equalizer"
                PlayerQuickAction.AUDIO_MODE -> "background_play"
                PlayerQuickAction.SCREENSHOT -> "capture"
                PlayerQuickAction.AB_LOOP -> "ab_loop"
                PlayerQuickAction.SLEEP_TIMER -> "sleep_timer"
                else -> null
            }
        }
        val fallback = listOf("speed", "equalizer", "background_play", "capture", "ab_loop")
        (mapped + fallback).distinct().take(5)
    }

    val pinnedTools = remember(toolsMap, pinnedIds) {
        pinnedIds.mapNotNull { toolsMap[it] }
    }

    val remainingTools = remember(toolsList, pinnedIds) {
        toolsList.filter { it.id !in pinnedIds }
    }

    if (isPortrait) {
        PortraitQuickToolsDock(
            pinnedTools = pinnedTools,
            remainingTools = remainingTools,
            accentColor = accentColor,
            onUserInteraction = onUserInteraction,
            modifier = modifier,
        )
    } else {
        LandscapeQuickToolsDock(
            pinnedTools = pinnedTools,
            remainingTools = remainingTools,
            accentColor = accentColor,
            onUserInteraction = onUserInteraction,
            modifier = modifier,
        )
    }
}

/**
 * Portrait Mode: Separated circular buttons placed below the top bar.
 */
@Composable
private fun PortraitQuickToolsDock(
    pinnedTools: List<DockTool>,
    remainingTools: List<DockTool>,
    accentColor: Color,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "portraitChevronRotation",
    )

    Column(
        modifier = modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pinned Quick Tools Row + Expand Circular Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pinnedTools.forEach { tool ->
                QuickToolIconButton(
                    tool = tool,
                    accentColor = accentColor,
                    onClick = {
                        tool.onClick()
                        onUserInteraction()
                    },
                )
            }

            if (remainingTools.isNotEmpty()) {
                val haptic = LocalHapticFeedback.current
                Surface(
                    shape = CircleShape,
                    color = if (isExpanded) accentColor.copy(alpha = 0.22f) else Color(0xFF141418).copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, if (isExpanded) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isExpanded = !isExpanded
                            onUserInteraction()
                        },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (isExpanded) "Collapse Quick Tools" else "Expand Quick Tools",
                            tint = if (isExpanded) accentColor else Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }
        }

        // Tidy rows of separated circular buttons for remaining tools
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeOut(tween(140)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                remainingTools.chunked(5).forEach { rowTools ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowTools.forEach { tool ->
                            QuickToolIconButton(
                                tool = tool,
                                accentColor = accentColor,
                                onClick = {
                                    tool.onClick()
                                    onUserInteraction()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Landscape Mode: Separated circular frosted buttons aligned to top-right below top bar.
 */
@Composable
private fun LandscapeQuickToolsDock(
    pinnedTools: List<DockTool>,
    remainingTools: List<DockTool>,
    accentColor: Color,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "landscapeChevronRotation",
    )

    Column(
        modifier = modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        ),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pinnedTools.forEach { tool ->
                QuickToolIconButton(
                    tool = tool,
                    accentColor = accentColor,
                    onClick = {
                        tool.onClick()
                        onUserInteraction()
                    },
                )
            }

            if (remainingTools.isNotEmpty()) {
                val haptic = LocalHapticFeedback.current
                Surface(
                    shape = CircleShape,
                    color = if (isExpanded) accentColor.copy(alpha = 0.22f) else Color(0xFF141418).copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, if (isExpanded) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isExpanded = !isExpanded
                            onUserInteraction()
                        },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (isExpanded) "Collapse Quick Tools" else "Expand Quick Tools",
                            tint = if (isExpanded) accentColor else Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) + fadeOut(tween(140)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                remainingTools.chunked(5).forEach { rowTools ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        rowTools.forEach { tool ->
                            QuickToolIconButton(
                                tool = tool,
                                accentColor = accentColor,
                                onClick = {
                                    tool.onClick()
                                    onUserInteraction()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Standalone circular frosted button with 22.dp icon and glowing 5.dp active indicator dot.
 */
@Composable
private fun QuickToolIconButton(
    tool: DockTool,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "dockIconScale",
    )

    Surface(
        shape = CircleShape,
        color = if (tool.isActive) accentColor.copy(alpha = 0.22f) else Color(0xFF141418).copy(alpha = 0.56f),
        border = BorderStroke(1.dp, if (tool.isActive) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .size(44.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = if (tool.isActive) tool.activeLabel else tool.defaultLabel,
                tint = if (tool.isActive) accentColor else Color.White,
                modifier = Modifier.size(22.dp),
            )

            // glowing 5.dp dot in the top right corner
            if (tool.isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(5.dp)
                        .shadow(elevation = 3.dp, shape = CircleShape, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}
