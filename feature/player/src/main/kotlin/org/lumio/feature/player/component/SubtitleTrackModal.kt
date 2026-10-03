package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState

@Composable
fun SubtitleTrackModal(
    uiState: PlayerUiState,
    onTrackSelect: (String?) -> Unit,
    onSecondaryTrackSelect: (String?) -> Unit = {},
    onAddSubtitleClick: () -> Unit = {},
    onAdjustDelay: (Long) -> Unit = {},
    onResetDelay: () -> Unit = {},
    onOpenFullSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val selectedTrackId = uiState.tracksState.selectedSubtitleTrackId
    val tracks = uiState.tracksState.subtitleTracks
    val hasActiveSubtitle = selectedTrackId != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 300.dp, max = 400.dp)
                .fillMaxWidth(0.92f)
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF18181C).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LumioTheme.colors.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.ClosedCaption,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Subtitles",
                                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = if (hasActiveSubtitle) {
                                    if (uiState.isExternalSubtitleActive) "External File Loaded" else "Embedded Stream Active"
                                } else {
                                    "Disabled"
                                },
                                style = LumioTheme.typography.labelSmall,
                                color = if (hasActiveSubtitle) LumioTheme.colors.primary else Color.White.copy(alpha = 0.55f),
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Track list (Off + External + Embedded tracks)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Option 1: Off
                    item(key = "sub_off") {
                        val isSelected = selectedTrackId == null
                        Surface(
                            onClick = { onTrackSelect(null) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LumioTheme.colors.primary else Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Off",
                                        style = LumioTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = if (isSelected) LumioTheme.colors.primary else Color.White,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // External Subtitle (if loaded)
                    if (uiState.isExternalSubtitleActive || uiState.activeExternalSubtitleUri != null) {
                        item(key = "sub_external") {
                            val isSelected = selectedTrackId != null && uiState.isExternalSubtitleActive
                            Surface(
                                onClick = { /* already active */ },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) LumioTheme.colors.primary else Color.Transparent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Column {
                                            Text(
                                                text = uiState.activeExternalSubtitleName ?: "External Subtitle",
                                                style = LumioTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = if (isSelected) LumioTheme.colors.primary else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "External File",
                                                style = LumioTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.5f),
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Embedded Subtitle Tracks
                    items(tracks, key = { it.id }) { track ->
                        val isSelected = selectedTrackId == track.id
                        Surface(
                            onClick = { onTrackSelect(track.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) LumioTheme.colors.primary else Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Subtitles,
                                        contentDescription = null,
                                        tint = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column {
                                        Text(
                                            text = track.label ?: track.language ?: "Track ${track.id}",
                                            style = LumioTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (isSelected) LumioTheme.colors.primary else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val codec = track.codec
                                        if (codec != null) {
                                            Text(
                                                text = codec.uppercase(),
                                                style = LumioTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.5f),
                                            )
                                        }
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action: Add External Subtitle File
                Surface(
                    onClick = onAddSubtitleClick,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Subtitle File (.srt, .vtt, .ass)",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = LumioTheme.colors.primary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Timing / Sync delay row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.05f),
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
                            Text(
                                text = "Timing: ",
                                style = LumioTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                            Text(
                                text = "${if (uiState.subtitleDelayMs > 0) "+" else ""}${uiState.subtitleDelayMs}ms",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.subtitleDelayMs != 0L) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { onAdjustDelay(-250L) },
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "-250ms",
                                    style = LumioTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }

                            Surface(
                                onClick = { onAdjustDelay(-50L) },
                                shape = RoundedCornerShape(6.dp),
                                color = LumioTheme.colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = "-50ms",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }

                            if (uiState.subtitleDelayMs != 0L) {
                                Surface(
                                    onClick = onResetDelay,
                                    shape = RoundedCornerShape(6.dp),
                                    color = LumioTheme.colors.primary.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = LumioTheme.typography.labelSmall.copy(
                                            color = LumioTheme.colors.primary,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Surface(
                                onClick = { onAdjustDelay(50L) },
                                shape = RoundedCornerShape(6.dp),
                                color = LumioTheme.colors.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = "+50ms",
                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }

                            Surface(
                                onClick = { onAdjustDelay(250L) },
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = "+250ms",
                                    style = LumioTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Link to full style & advanced settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onDismiss()
                            onOpenFullSettings()
                        }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Customize Appearance & Style Settings",
                        style = LumioTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}
