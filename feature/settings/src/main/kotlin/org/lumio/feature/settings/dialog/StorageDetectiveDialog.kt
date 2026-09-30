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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.storage.StorageAuditResult

@Composable
fun StorageDetectiveDialog(
    audit: StorageAuditResult?,
    isAuditing: Boolean,
    onAudit: () -> Unit,
    onCleanGhosts: () -> Unit,
    onDeleteDuplicate: (MediaItem) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Storage Detective", style = LumioTheme.typography.titleLarge)
                if (!isAuditing) {
                    IconButton(onClick = onAudit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-scan",
                            tint = LumioTheme.colors.primary,
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
            ) {
                if (isAuditing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Scanning storage for duplicates & ghost files...",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else if (audit != null) {
                    // Summary Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Reclaimable Storage: ${FileSizeFormatter.formatBytes(audit.reclaimableBytes)}",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${audit.ghostItems.size} zero-byte/missing ghost entries • ${audit.duplicateGroups.size} duplicate sets",
                                style = LumioTheme.typography.bodySmall,
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                    }

                    if (audit.ghostItems.isEmpty() && audit.duplicateGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Storage is healthy!\nNo duplicates or ghost entries detected.",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Ghost items section
                            if (audit.ghostItems.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Ghost Files (${audit.ghostItems.size})",
                                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                        TextButton(onClick = onCleanGhosts) {
                                            Text("Clean All", color = LumioTheme.colors.error, style = LumioTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                items(audit.ghostItems.take(5), key = { "ghost_${it.id}" }) { ghost ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.4f))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ghost.title,
                                                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = LumioTheme.colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (ghost.sizeBytes <= 0) "0-byte file" else "File missing on disk",
                                                style = LumioTheme.typography.labelSmall,
                                                color = LumioTheme.colors.outline,
                                            )
                                        }
                                    }
                                }
                                if (audit.ghostItems.size > 5) {
                                    item {
                                        Text(
                                            text = "+${audit.ghostItems.size - 5} more ghost files",
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.outline,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                }
                            }

                            // Duplicate groups section
                            if (audit.duplicateGroups.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Duplicate Sets (${audit.duplicateGroups.size})",
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.onSurface,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                items(audit.duplicateGroups) { group ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Set of ${group.size} copies (${FileSizeFormatter.formatBytes(group.firstOrNull()?.sizeBytes ?: 0L)} each)",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.primary,
                                        )
                                        group.forEachIndexed { index, copyItem ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = copyItem.title,
                                                        style = LumioTheme.typography.bodySmall,
                                                        color = LumioTheme.colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = copyItem.path,
                                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = LumioTheme.colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (index > 0) {
                                                    IconButton(
                                                        onClick = { onDeleteDuplicate(copyItem) },
                                                        modifier = Modifier.size(28.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete copy",
                                                            tint = LumioTheme.colors.error,
                                                            modifier = Modifier.size(16.dp),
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
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(onClick = onAudit) {
                            Text("Start Storage Audit", color = LumioTheme.colors.primary)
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
