package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerQuickAction
import org.lumio.feature.player.PlayerUiState

@Composable
fun MoreOptionsSheet(
    uiState: PlayerUiState,
    onToggleLock: () -> Unit = {},
    onSelectDecoder: () -> Unit = {},
    onSelectSleepTimer: () -> Unit,
    onSelectMediaInfo: () -> Unit,
    onToggleStats: () -> Unit,
    onDeleteClick: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onToggleQuickAction: (PlayerQuickAction) -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onSelectAudioOutput: () -> Unit = {},
    onCastSampleMp4: () -> Unit = {},
    onSelectSpeed: () -> Unit = {},
    onSelectSubtitleSettings: () -> Unit = {},
    onSelectAudioTracks: () -> Unit = {},
    onSelectEqualizer: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCustomizingBar by remember { mutableStateOf(false) }

    data class OptionTile(
        val label: String,
        val icon: androidx.compose.ui.graphics.vector.ImageVector,
        val isDestructive: Boolean = false,
        val isSelected: Boolean = false,
        val onClick: () -> Unit,
    )

    val tiles = listOf(
        OptionTile(
            label = if (uiState.sleepTimerRemainingMinutes != null) "${uiState.sleepTimerRemainingMinutes}m" else "Sleep",
            icon = Icons.Default.Timer,
            isSelected = uiState.sleepTimerRemainingMinutes != null,
            onClick = {
                onDismiss()
                onSelectSleepTimer()
            },
        ),
        OptionTile(
            label = if (uiState.playbackSpeed != 1.0f) "${uiState.playbackSpeed}x" else "Speed",
            icon = Icons.Default.Speed,
            isSelected = uiState.playbackSpeed != 1.0f,
            onClick = {
                onDismiss()
                onSelectSpeed()
            },
        ),
        OptionTile(
            label = "Equalizer",
            icon = Icons.Default.Tune,
            onClick = {
                onDismiss()
                onSelectEqualizer()
            },
        ),
        OptionTile(
            label = "Audio",
            icon = Icons.Default.Audiotrack,
            isSelected = uiState.tracksState.selectedAudioTrackId != null,
            onClick = {
                onDismiss()
                onSelectAudioTracks()
            },
        ),
        OptionTile(
            label = "Subtitles",
            icon = Icons.Default.ClosedCaption,
            isSelected = uiState.tracksState.selectedSubtitleTrackId != null,
            onClick = {
                onDismiss()
                onSelectSubtitleSettings()
            },
        ),
        OptionTile(
            label = "Output",
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            onClick = {
                onDismiss()
                onSelectAudioOutput()
            },
        ),
        OptionTile(
            label = "Capture",
            icon = Icons.Default.CameraAlt,
            onClick = {
                onDismiss()
                onTakeScreenshot()
            },
        ),
        OptionTile(
            label = "Stats",
            icon = Icons.Default.BugReport,
            isSelected = uiState.debugOverlayEnabled,
            onClick = {
                onDismiss()
                onToggleStats()
            },
        ),
        OptionTile(
            label = "Info",
            icon = Icons.Default.Info,
            onClick = {
                onDismiss()
                onSelectMediaInfo()
            },
        ),
        OptionTile(
            label = "Sample MP4",
            icon = Icons.Default.Cast,
            onClick = {
                onDismiss()
                onCastSampleMp4()
            },
        ),
    )

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        maxHeight = if (isCustomizingBar) 360.dp else 290.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space8),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Playback Tools",
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = if (isCustomizingBar) "Done" else "Customize Bar",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.primary,
                    modifier = Modifier
                        .clip(LumioTheme.customShapes.pill)
                        .clickable { isCustomizingBar = !isCustomizingBar }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            if (isCustomizingBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LumioTheme.customShapes.control)
                        .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.45f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Toggle tools on player bar:",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    PlayerQuickAction.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowItems.forEach { action ->
                                val isSelected = uiState.quickActions.contains(action)
                                Surface(
                                    onClick = { onToggleQuickAction(action) },
                                    shape = LumioTheme.customShapes.pill,
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = action.label,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                tiles.chunked(4).forEachIndexed { rowIndex, rowTiles ->
                    if (rowIndex > 0) Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowTiles.forEach { tile ->
                            Surface(
                                onClick = tile.onClick,
                                shape = LumioTheme.customShapes.control,
                                color = if (tile.isSelected) LumioTheme.colors.primaryContainer.copy(alpha = 0.6f) else LumioTheme.colors.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (tile.isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.2f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = tile.label,
                                        tint = if (tile.isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tile.label,
                                        style = LumioTheme.typography.labelSmall,
                                        color = if (tile.isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
