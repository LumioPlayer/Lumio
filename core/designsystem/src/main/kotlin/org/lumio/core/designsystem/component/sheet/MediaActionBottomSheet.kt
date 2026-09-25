package org.lumio.core.designsystem.component.sheet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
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

@Composable
fun MediaActionBottomSheet(
    mediaItem: MediaItem,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onPlayAsAudio: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onMoveToTrash: (() -> Unit)? = null,
    onMoveToVault: (() -> Unit)? = null,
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
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val durationText = if (mediaItem.durationMs > 0) TimeFormatter.formatDuration(mediaItem.durationMs) else null
            val sizeText = if (mediaItem.sizeBytes > 0) formatBytes(mediaItem.sizeBytes) else null
            val containerText = mediaItem.container?.takeIf { it.isNotBlank() }
                ?: mediaItem.mimeType.substringAfterLast('/').takeIf { it.isNotBlank() && it != "*" }

            val details = listOfNotNull(
                durationText,
                sizeText,
                mediaItem.formattedResolution?.takeIf { !mediaItem.isAudio },
                containerText?.uppercase(Locale.getDefault()),
            ).joinToString(" • ")

            if (details.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = details,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // Play Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onPlay()
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                )
                Text(
                    text = "Play",
                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurface,
                )
            }

            // Play as Audio (Music Mode) Action for Videos
            if (!mediaItem.isAudio && onPlayAsAudio != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onPlayAsAudio()
                        }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                    Column {
                        Text(
                            text = "Play as Audio (Music Mode)",
                            style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Listen in background with screen off",
                            style = LumioTheme.typography.labelSmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Details Action (Optional)
            if (onDetails != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onDetails()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                    Text(
                        text = "File Details",
                        style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurface,
                    )
                }
            }

            // Add to Playlist
            if (onAddToPlaylist != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onAddToPlaylist()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                    Text(
                        text = "Add to Playlist",
                        style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurface,
                    )
                }
            }

            // Move to Trash (7-Day Safety Net)
            if (onMoveToTrash != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onMoveToTrash()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = "Move to Trash",
                            style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Safe for 7 days before auto-purge",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Move to Private Vault
            if (onMoveToVault != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onMoveToVault()
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                    )
                    Column {
                        Text(
                            text = "Move to Private Vault",
                            style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "Hidden behind biometric security",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Delete Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onDismiss()
                        onDelete()
                    }
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = LumioTheme.colors.error,
                )
                Text(
                    text = "Delete File",
                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.error,
                )
            }
        }
    }
}
