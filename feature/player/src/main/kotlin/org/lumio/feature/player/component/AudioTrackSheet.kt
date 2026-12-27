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
fun AudioTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
    audioDelayMs: Long = 0L,
    onAdjustAudioDelay: (Long) -> Unit = {},
    onResetAudioDelay: () -> Unit = {},
    onOpenFloatingSync: (() -> Unit)? = null,
    onTrackSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LumioBottomSheet(
        onDismissRequest = onDismiss,
        maxHeight = 360.dp,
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
                    text = "Audio Tracks",
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = "${tracks.size} stream${if (tracks.size != 1) "s" else ""}",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 130.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(tracks, key = { index, track -> "${track.id}_$index" }) { _, track ->
                    val isSelected = track.id == selectedTrackId
                    val tag = buildString {
                        track.codec?.let { append(it) }
                        track.channels?.let { append(" • ${it}ch") }
                    }.ifBlank { null }

                    Surface(
                        onClick = { onTrackSelect(track.id) },
                        shape = LumioTheme.customShapes.control,
                        color = if (isSelected) LumioTheme.colors.primaryContainer.copy(alpha = 0.5f) else LumioTheme.colors.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.2f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Audiotrack,
                                    contentDescription = null,
                                    tint = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = track.label ?: track.language ?: "Track ${track.id}",
                                    style = LumioTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                )
                            }
                            if (tag != null) {
                                Text(
                                    text = tag,
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            // Inline Lip-Sync Delay Stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(LumioTheme.customShapes.pill)
                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.4f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Lip Sync: ",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Text(
                        text = "${if (audioDelayMs > 0) "+" else ""}${audioDelayMs}ms",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (audioDelayMs != 0L) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenFloatingSync != null) {
                        Surface(
                            onClick = onOpenFloatingSync,
                            shape = RoundedCornerShape(6.dp),
                            color = LumioTheme.colors.primary.copy(alpha = 0.18f),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                Text(
                                    "Float HUD",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = LumioTheme.colors.primary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { onAdjustAudioDelay(-50L) },
                        shape = RoundedCornerShape(6.dp),
                        color = LumioTheme.colors.surfaceContainerHighest,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                            Text(
                                "-50ms",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                    if (audioDelayMs != 0L) {
                        Surface(
                            onClick = onResetAudioDelay,
                            shape = RoundedCornerShape(6.dp),
                            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                Text(
                                    "Reset",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        color = LumioTheme.colors.primary,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { onAdjustAudioDelay(50L) },
                        shape = RoundedCornerShape(6.dp),
                        color = LumioTheme.colors.surfaceContainerHighest,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                            Text(
                                "+50ms",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}
