package org.lumio.feature.player.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WifiOff
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleColor
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.TracksState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.common.util.TimeFormatter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode


@Composable
fun MoreOptionsSheet(
    uiState: org.lumio.feature.player.PlayerUiState,
    onToggleLock: () -> Unit,
    onSelectDecoder: () -> Unit,
    onSelectSleepTimer: () -> Unit,
    onSelectMediaInfo: () -> Unit,
    onToggleStats: () -> Unit,
    onDeleteClick: () -> Unit,
    onTakeScreenshot: () -> Unit = {},
    onToggleQuickAction: (org.lumio.feature.player.PlayerQuickAction) -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onSelectAudioOutput: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCustomizingBar by remember { mutableStateOf(false) }

    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Playback Options",
                subtitle = "Preferences and tools for active media",
                icon = Icons.Default.Settings,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Audio-Only Mode (Music Mode) Tile
            LumioSheetTile(
                title = if (uiState.forceAudioMode) "Switch to Video Mode" else "Play as Audio (Music Mode)",
                subtitle = if (uiState.forceAudioMode) "Resume video rendering surface" else "Listen with screen off or multitask in background",
                leadingIcon = Icons.Default.Headphones,
                onClick = {
                    onDismiss()
                    onToggleAudioMode()
                },
            )

            // Audio Output Device Destination Tile
            val activeDevice = uiState.audioOutputDevices.firstOrNull { it.isSelected }
            val outputSubtitle = activeDevice?.let { "${it.name} (${it.type.name.lowercase().replace('_', ' ')})" }
                ?: "Switch between phone speaker, Bluetooth, or headphones"
            LumioSheetTile(
                title = "Audio Output Device",
                subtitle = outputSubtitle,
                leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
                onClick = {
                    onDismiss()
                    onSelectAudioOutput()
                },
            )

            // Quick Actions Customization Tile
            LumioSheetTile(
                title = "Customize Quick-Action Bar",
                subtitle = "${uiState.quickActions.size} favorite tools on player bar",
                leadingIcon = Icons.Default.Tune,
                onClick = { isCustomizingBar = !isCustomizingBar },
            )

            if (isCustomizingBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Select tools to show directly on the player bar (up to 5):",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    org.lumio.feature.player.PlayerQuickAction.entries.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            rowItems.forEach { action ->
                                val isSelected = uiState.quickActions.contains(action)
                                Surface(
                                    onClick = { onToggleQuickAction(action) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surface,
                                    border = BorderStroke(1.dp, if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = action.label,
                                        style = LumioTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 0. Capture Frame
            LumioSheetTile(
                title = "Capture Frame",
                subtitle = "Save pristine uncompressed frame to Pictures/Lumio",
                leadingIcon = Icons.Default.CameraAlt,
                onClick = {
                    onDismiss()
                    onTakeScreenshot()
                },
            )

            // 1. Lock Screen Action
            LumioSheetTile(
                title = "Lock Screen",
                subtitle = "Disable gestures and controls during playback",
                leadingIcon = Icons.Default.Lock,
                onClick = {
                    onDismiss()
                    onToggleLock()
                },
            )

            // 2. Decoder
            val decoderSubtitle = when (uiState.decoderPriority) {
                org.lumio.core.model.playback.DecoderPriority.AUTO -> "Auto (Hardware with SW fallback)"
                org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> "Force Hardware (MediaCodec)"
                org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> "Force Software (FFmpeg)"
            }
            LumioSheetTile(
                title = "Decoder Engine",
                subtitle = decoderSubtitle,
                leadingIcon = Icons.Default.Settings,
                onClick = {
                    onDismiss()
                    onSelectDecoder()
                },
            )

            // 3. Sleep Timer
            val timerSubtitle = if (uiState.sleepTimerRemainingMinutes != null) {
                "${uiState.sleepTimerRemainingMinutes} minutes remaining"
            } else {
                "Turn off playback automatically"
            }
            LumioSheetTile(
                title = "Sleep Timer",
                subtitle = timerSubtitle,
                leadingIcon = Icons.Default.Timer,
                onClick = {
                    onDismiss()
                    onSelectSleepTimer()
                },
            )

            // 4. Media Info
            LumioSheetTile(
                title = "Media Information",
                subtitle = "Resolution, codecs, and stream properties",
                leadingIcon = Icons.Default.Info,
                onClick = {
                    onDismiss()
                    onSelectMediaInfo()
                },
            )

            // 5. Stats for Nerds
            LumioSheetTile(
                title = "Stats for Nerds (HUD)",
                subtitle = if (uiState.debugOverlayEnabled) "Enabled" else "Disabled",
                isSelected = uiState.debugOverlayEnabled,
                leadingIcon = Icons.Default.BugReport,
                onClick = {
                    onDismiss()
                    onToggleStats()
                },
            )

            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.3f),
            )

            // 6. Delete File (Destructive)
            LumioSheetTile(
                title = "Delete File",
                subtitle = "Permanently remove this file from your device",
                leadingIcon = Icons.Default.Delete,
                contentColor = LumioTheme.colors.error,
                onClick = {
                    onDismiss()
                    onDeleteClick()
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}
