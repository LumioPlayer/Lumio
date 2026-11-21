package org.lumio.core.designsystem.component.sheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.getDefault(), "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.getDefault(), "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.getDefault(), "%.1f KB", kb)
        else -> "$bytes B"
    }
}

private fun formatDate(timestampSec: Long): String {
    if (timestampSec <= 0L) return ""
    val millis = if (timestampSec < 100_000_000_000L) timestampSec * 1000L else timestampSec
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

@Composable
fun MediaActionBottomSheet(
    mediaItem: MediaItem,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onPlayAsAudio: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onRename: (() -> Unit)? = null,
    onOpenWith: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    LumioBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile)
                .padding(bottom = LumioTheme.spacing.space32),
        ) {
            // Media Header with artwork and MX Player style rectangular pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (mediaItem.isAudio) 52.dp else 68.dp, 52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(LumioTheme.colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaArtworkPlaceholder(
                        mediaItem = mediaItem,
                        modifier = Modifier.fillMaxSize(),
                        isCompact = true,
                    )
                    val model = mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = mediaItem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mediaItem.title.ifBlank { "Untitled" },
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = 15.5.sp,
                            lineHeight = 20.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mediaItem.sizeBytes > 0) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                                border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = formatBytes(mediaItem.sizeBytes),
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }

                        val formatPillText = if (!mediaItem.isAudio) {
                            mediaItem.formattedResolution ?: mediaItem.container?.uppercase(Locale.getDefault())
                        } else {
                            val raw = mediaItem.container?.uppercase(Locale.getDefault())
                                ?: mediaItem.mimeType.substringAfterLast('/').uppercase(Locale.getDefault())
                            when {
                                raw.contains("MPEG") || raw.contains("MP3") -> "MP3"
                                raw.contains("FLAC") -> "FLAC"
                                raw.contains("OPUS") -> "OPUS"
                                raw.contains("OGG") || raw.contains("VORBIS") -> "OGG"
                                raw.contains("WAV") -> "WAV"
                                raw.contains("MATROSKA") || raw.contains("MKA") -> "MKA"
                                raw.contains("MP4") || raw.contains("AAC") || raw.contains("M4A") -> "AAC"
                                raw.contains("ALAC") -> "ALAC"
                                else -> raw.removePrefix("AUDIO/").removePrefix("X-").takeIf { it != "*" } ?: "AUDIO"
                            }
                        }
                        if (!formatPillText.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                                border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = formatPillText,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }

                        if (mediaItem.durationMs > 0) {
                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                                border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = TimeFormatter.formatDuration(mediaItem.durationMs),
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Quick actions horizontal row (Play, Share, Favorite, Playlist, Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(vertical = 4.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (mediaItem.isAudio) {
                    QuickActionItem(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        label = "Play Next",
                        onClick = {
                            onDismiss()
                            onPlayNext?.invoke()
                        },
                        enabled = onPlayNext != null,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionItem(
                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                        label = "Queue",
                        onClick = {
                            onDismiss()
                            onAddToQueue?.invoke()
                        },
                        enabled = onAddToQueue != null,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionItem(
                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                        label = "Playlist",
                        onClick = {
                            onDismiss()
                            onAddToPlaylist?.invoke()
                        },
                        enabled = onAddToPlaylist != null,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionItem(
                        icon = Icons.Default.Share,
                        label = "Share",
                        onClick = {
                            onDismiss()
                            onShare?.invoke()
                        },
                        enabled = onShare != null,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    QuickActionItem(
                        icon = Icons.Default.PlayArrow,
                        label = "Play",
                        iconTint = LumioTheme.colors.primary,
                        onClick = {
                            onDismiss()
                            onPlay()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (onShare != null) {
                        QuickActionItem(
                            icon = Icons.Default.Share,
                            label = "Share",
                            onClick = {
                                onDismiss()
                                onShare()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (onToggleFavorite != null) {
                        QuickActionItem(
                            icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            label = if (isFavorite) "Favorited" else "Favorite",
                            iconTint = if (isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            onClick = {
                                onToggleFavorite()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (onAddToPlaylist != null) {
                        QuickActionItem(
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            label = "Playlist",
                            onClick = {
                                onDismiss()
                                onAddToPlaylist()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (onAddToQueue != null) {
                        QuickActionItem(
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            label = "Queue",
                            onClick = {
                                onDismiss()
                                onAddToQueue()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(6.dp))

            // Detailed List Actions
            if (!mediaItem.isAudio && onPlayAsAudio != null) {
                MediaActionRow(
                    icon = Icons.Default.Headphones,
                    label = "Play as audio",
                    subtitle = "Listen in background without video surface",
                    iconTint = LumioTheme.colors.primary,
                    onClick = {
                        onDismiss()
                        onPlayAsAudio()
                    },
                )
            }

            if (onPlayNext != null) {
                MediaActionRow(
                    icon = Icons.Default.SkipNext,
                    label = "Play next",
                    subtitle = "Insert right after currently playing track",
                    onClick = {
                        onDismiss()
                        onPlayNext()
                    },
                )
            }

            if (onAddToQueue != null) {
                MediaActionRow(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = "Add to queue",
                    subtitle = "Append to the end of the current queue",
                    onClick = {
                        onDismiss()
                        onAddToQueue()
                    },
                )
            }

            if (onOpenWith != null) {
                MediaActionRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    label = "Open with...",
                    subtitle = "Play with an external system player",
                    onClick = {
                        onDismiss()
                        onOpenWith()
                    },
                )
            }

            if (onRename != null) {
                MediaActionRow(
                    icon = Icons.Default.Edit,
                    label = "Rename",
                    subtitle = "Change file name",
                    onClick = {
                        onDismiss()
                        onRename()
                    },
                )
            }

            if (onDetails != null) {
                MediaActionRow(
                    icon = Icons.Default.Info,
                    label = "File details",
                    subtitle = if (mediaItem.isAudio) {
                        "Codec, bit rate, sample rate and storage location"
                    } else {
                        "Codec, bit rate, dimensions and storage location"
                    },
                    onClick = {
                        onDismiss()
                        onDetails()
                    },
                )
            }

            MediaActionRow(
                icon = Icons.Default.Delete,
                label = "Delete",
                subtitle = "Permanently remove from device storage",
                iconTint = LumioTheme.colors.error,
                textColor = LumioTheme.colors.error,
                onClick = {
                    onDismiss()
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun QuickActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = LumioTheme.colors.onSurfaceVariant,
    containerColor: Color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f),
    enabled: Boolean = true,
) {
    val alpha = if (enabled) 1f else 0.38f
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(containerColor.copy(alpha = containerColor.alpha * alpha)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint.copy(alpha = iconTint.alpha * alpha),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = LumioTheme.colors.onSurfaceVariant.alpha * alpha),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MediaActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = LumioTheme.colors.onSurfaceVariant,
    textColor: Color = LumioTheme.colors.onSurface,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = LumioTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.5.dp))
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
