package org.lumio.feature.settings.dialog

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

@Composable
fun TrashBinDialog(
    items: List<MediaItem>,
    onRestore: (MediaItem) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showConfirmEmpty by remember { mutableStateOf(false) }

    if (showConfirmEmpty) {
        AlertDialog(
            onDismissRequest = { showConfirmEmpty = false },
            title = { Text("Empty Trash Permanently?") },
            text = { Text("This will permanently delete all ${items.size} item(s) from your device storage. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEmptyTrash()
                        showConfirmEmpty = false
                    },
                ) {
                    Text("Empty Trash", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmEmpty = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Trash Bin", style = LumioTheme.typography.titleLarge)
                if (items.isNotEmpty()) {
                    TextButton(onClick = { showConfirmEmpty = true }) {
                        Text("Empty Trash", color = LumioTheme.colors.error, style = LumioTheme.typography.labelMedium)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
            ) {
                Text(
                    text = "Items in trash are automatically purged after 7 days. You can restore them to your library at any time.",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = LumioTheme.colors.outline,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Trash is empty",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildString {
                                        if (item.sizeBytes > 0) append(FileSizeFormatter.formatBytes(item.sizeBytes))
                                        if (item.isVideo) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Video")
                                        } else if (item.isAudio) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Audio")
                                        }
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(onClick = { onRestore(item) }) {
                                    Text("Restore", color = LumioTheme.colors.primary, style = LumioTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LumioTheme.colors.primary)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
    )
}
