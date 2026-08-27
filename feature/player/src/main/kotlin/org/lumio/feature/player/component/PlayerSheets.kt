package org.lumio.feature.player.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState

@Composable
fun AudioTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
    onTrackSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Audio Tracks",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8)) {
                items(tracks, key = { it.id }) { track ->
                    val isSelected = track.id == selectedTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onTrackSelect(track.id)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = track.label ?: track.language ?: "Track ${track.id}",
                                style = LumioTheme.typography.bodyLarge,
                                color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = buildString {
                                    track.codec?.let { append(it) }
                                    track.channels?.let { append(" • ${it}ch") }
                                },
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitleTrackSheet(
    tracks: List<TrackInfo>,
    selectedTrackId: String?,
    onTrackSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Subtitles",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            // Subtitles OFF option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onTrackSelect(null)
                        onDismiss()
                    }
                    .padding(vertical = LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Off",
                    style = LumioTheme.typography.bodyLarge,
                    color = if (selectedTrackId == null) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                )
                if (selectedTrackId == null) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8)) {
                items(tracks, key = { it.id }) { track ->
                    val isSelected = track.id == selectedTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onTrackSelect(track.id)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = track.label ?: track.language ?: "Subtitle ${track.id}",
                            style = LumioTheme.typography.bodyLarge,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SpeedSheet(
    currentSpeed: Float,
    onSpeedSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Playback Speed",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space4)) {
                items(speeds) { speed ->
                    val isSelected = speed == currentSpeed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSpeedSelect(speed)
                                onDismiss()
                            }
                            .padding(vertical = LumioTheme.spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${speed}x ${if (speed == 1.0f) "(Normal)" else ""}",
                            style = LumioTheme.typography.bodyLarge,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                        )

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaInfoSheet(
    uiState: PlayerUiState,
    onDismiss: () -> Unit,
) {
    val item = uiState.mediaItem ?: return

    LumioBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
        ) {
            Text(
                text = "Media Information",
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            InfoRow(label = "Title", value = item.title)
            InfoRow(label = "Resolution", value = item.formattedResolution ?: "${item.width}x${item.height}")
            InfoRow(label = "Video Codec", value = item.videoCodec ?: "Unknown")
            InfoRow(label = "Audio Codec", value = item.audioCodec ?: "Unknown")
            InfoRow(label = "HDR Format", value = item.hdrFormat ?: "SDR")
            InfoRow(label = "Frame Rate", value = item.frameRate?.let { "%.2f fps".format(it) } ?: "Unknown")
            InfoRow(label = "File Size", value = "%.1f MB".format(item.sizeBytes / (1024.0 * 1024.0)))

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = LumioTheme.typography.bodyMedium, color = LumioTheme.colors.onSurfaceVariant)
        Text(text = value, style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = LumioTheme.colors.onSurface)
    }
}
