package org.lumio.core.designsystem.component.sheet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
            MediaActionRow(
                icon = Icons.Default.PlayArrow,
                label = "Play",
                iconTint = LumioTheme.colors.primary,
                onClick = {
                    onDismiss()
                    onPlay()
                },
            )

            // Play as Audio (Music Mode) Action for Videos
            if (!mediaItem.isAudio && onPlayAsAudio != null) {
                MediaActionRow(
                    icon = Icons.Default.Headphones,
                    label = "Play as audio",
                    iconTint = LumioTheme.colors.primary,
                    onClick = {
                        onDismiss()
                        onPlayAsAudio()
                    },
                )
            }

            // Add to Playlist
            if (onAddToPlaylist != null) {
                MediaActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    label = "Add to playlist",
                    onClick = {
                        onDismiss()
                        onAddToPlaylist()
                    },
                )
            }

            // Details Action
            if (onDetails != null) {
                MediaActionRow(
                    icon = Icons.Default.Info,
                    label = "File details",
                    onClick = {
                        onDismiss()
                        onDetails()
                    },
                )
            }

            // Move to Private Vault
            if (onMoveToVault != null) {
                MediaActionRow(
                    icon = Icons.Default.Lock,
                    label = "Move to vault",
                    onClick = {
                        onDismiss()
                        onMoveToVault()
                    },
                )
            }

            // Move to Trash
            if (onMoveToTrash != null) {
                MediaActionRow(
                    icon = Icons.Default.DeleteOutline,
                    label = "Move to trash",
                    onClick = {
                        onDismiss()
                        onMoveToTrash()
                    },
                )
            }

            // Delete Action
            MediaActionRow(
                icon = Icons.Default.Delete,
                label = "Delete permanently",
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
private fun MediaActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = LumioTheme.colors.onSurfaceVariant,
    textColor: Color = LumioTheme.colors.onSurface,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(LumioTheme.customShapes.control)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = textColor,
        )
    }
}
