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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Intelligent, collapsible, adaptive Quick-Tools Dock.
 * - Portrait: Sleek horizontal frosted glass capsule strip placed right below the top bar.
 *   Expands into a tidy 2-row frosted floating glass tray revealing remaining tools with crisp short labels.
 * - Landscape & Tablets: Sleek vertical frosted glass capsule rail docked on the right side of the screen.
 *   Expands smoothly into a compact 2-column translucent glass tool palette directly to the left of the rail.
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
            allTools = toolsList,
            accentColor = accentColor,
            onUserInteraction = onUserInteraction,
            modifier = modifier,
        )
    }
}

/**
 * Portrait Mode: Sleek horizontal frosted glass capsule strip placed right below the top bar.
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

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141418).copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .widthIn(max = 380.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            // Pinned Quick Tools Row + Expand Chevron
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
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

                // Expand Chevron (>) button at the end
                IconButton(
                    onClick = {
                        isExpanded = !isExpanded
                        onUserInteraction()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = if (isExpanded) "Collapse Quick Tools" else "Expand Quick Tools",
                        tint = if (isExpanded) accentColor else Color.White.copy(alpha = 0.70f),
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            // Tidy 2-row frosted floating glass tray revealing all remaining tools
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
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )

                    val firstRow = remainingTools.take(4)
                    val secondRow = remainingTools.drop(4)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        firstRow.forEach { tool ->
                            TrayToolTile(
                                tool = tool,
                                accentColor = accentColor,
                                onClick = {
                                    tool.onClick()
                                    onUserInteraction()
                                },
                            )
                        }
                    }

                    if (secondRow.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            secondRow.forEach { tool ->
                                TrayToolTile(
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
}

/**
 * Landscape Mode: Sleek vertical frosted glass capsule rail docked on the right side of the screen.
 * Tapping expand (<) smoothly opens a compact 2-column translucent glass tool palette directly to the left.
 */
@Composable
private fun LandscapeQuickToolsDock(
    pinnedTools: List<DockTool>,
    allTools: List<DockTool>,
    accentColor: Color,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPaletteOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.wrapContentSize(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        // Outside tap scrim to collapse flyout palette
        if (isPaletteOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures {
                            isPaletteOpen = false
                            onUserInteraction()
                        }
                    },
            )
        }

        // Compact 2-column translucent glass tool palette docked directly left of the rail
        AnimatedVisibility(
            visible = isPaletteOpen,
            enter = fadeIn(tween(180)) + slideInHorizontally(
                initialOffsetX = { it / 3 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
            exit = fadeOut(tween(140)) + slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = tween(140),
            ) + scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(140),
            ),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 68.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF141418).copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .width(268.dp)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            // Consume taps inside palette
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Playback Tools",
                            style = LumioTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            ),
                            color = Color.White,
                        )
                        IconButton(
                            onClick = {
                                isPaletteOpen = false
                                onUserInteraction()
                            },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Palette",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.12f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )

                    allTools.chunked(2).forEach { rowTools ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowTools.forEach { tool ->
                                PaletteGridTile(
                                    tool = tool,
                                    accentColor = accentColor,
                                    onClick = {
                                        tool.onClick()
                                        onUserInteraction()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vertical Frosted Glass Capsule Rail (52.dp width, 26.dp corner radius)
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF141418).copy(alpha = 0.70f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .width(52.dp)
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(26.dp)),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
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

                // Hairline divider before expand chevron
                Box(
                    modifier = Modifier
                        .padding(vertical = 3.dp)
                        .width(22.dp)
                        .height(0.8.dp)
                        .background(Color.White.copy(alpha = 0.14f)),
                )

                // Expand chevron (<) at bottom of the rail
                val chevronRotation by animateFloatAsState(
                    targetValue = if (isPaletteOpen) 180f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "landscapeChevronRotation",
                )

                IconButton(
                    onClick = {
                        isPaletteOpen = !isPaletteOpen
                        onUserInteraction()
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = if (isPaletteOpen) "Collapse Tools Palette" else "Expand Tools Palette",
                        tint = if (isPaletteOpen) accentColor else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }
        }
    }
}

/**
 * Compact Icon Button with tactile spring press feedback and 4.dp glowing indicator dot.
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
        color = if (tool.isActive) accentColor.copy(alpha = 0.22f) else Color.Transparent,
        border = if (tool.isActive) BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)) else null,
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
                tint = if (tool.isActive) accentColor else Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(20.dp),
            )

            // 4.dp glowing active indicator dot
            if (tool.isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(4.dp)
                        .shadow(elevation = 3.dp, shape = CircleShape, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}

/**
 * Portrait Expanded Tray Tool Tile with short label underneath.
 */
@Composable
private fun TrayToolTile(
    tool: DockTool,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "trayTileScale",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .width(62.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 4.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = if (tool.isActive) accentColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
            border = if (tool.isActive) {
                BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
            } else {
                BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
            },
            modifier = Modifier.size(38.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = if (tool.isActive) accentColor else Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(19.dp),
                )

                if (tool.isActive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 4.dp)
                            .size(4.dp)
                            .shadow(elevation = 3.dp, shape = CircleShape, spotColor = accentColor)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                }
            }
        }

        Text(
            text = if (tool.isActive) tool.activeLabel else tool.defaultLabel,
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (tool.isActive) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (tool.isActive) accentColor else Color.White.copy(alpha = 0.80f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Landscape Flyout Palette Grid Tile (2-column layout).
 */
@Composable
private fun PaletteGridTile(
    tool: DockTool,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "paletteTileScale",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (tool.isActive) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f),
        border = if (tool.isActive) {
            BorderStroke(1.dp, accentColor.copy(alpha = 0.60f))
        } else {
            BorderStroke(0.6.dp, Color.White.copy(alpha = 0.08f))
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                tint = if (tool.isActive) accentColor else Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(19.dp),
            )

            Text(
                text = if (tool.isActive) tool.activeLabel else tool.defaultLabel,
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = if (tool.isActive) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                ),
                color = if (tool.isActive) accentColor else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (tool.isActive) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .shadow(elevation = 3.dp, shape = CircleShape, spotColor = accentColor)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}
