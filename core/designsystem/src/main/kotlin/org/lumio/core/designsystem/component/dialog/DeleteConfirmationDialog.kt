package org.lumio.core.designsystem.component.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun DeleteConfirmationDialog(
    items: List<MediaItem>,
    onConfirm: (moveToTrash: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    var moveToTrash by remember { mutableStateOf(true) }
    val totalBytes = remember(items) { items.sumOf { it.sizeBytes } }
    val formattedSize = remember(totalBytes) { formatBytes(totalBytes) }

    val dialogTitle = if (items.size == 1) "Delete Media File?" else "Delete ${items.size} Files?"
    val dialogSubtitle = if (items.size == 1) {
        val title = items.first().title
        if (formattedSize.isNotBlank()) "$title • $formattedSize" else title
    } else {
        if (formattedSize.isNotBlank()) "${items.size} items selected • $formattedSize" else "${items.size} items selected"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = dialogTitle,
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
                if (dialogSubtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = dialogSubtitle,
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Option 1: Move to Trash (30 Days)
                Surface(
                    onClick = { moveToTrash = true },
                    shape = RoundedCornerShape(12.dp),
                    color = if (moveToTrash) LumioTheme.colors.primary.copy(alpha = 0.12f) else Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (moveToTrash) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = moveToTrash,
                            onClick = { moveToTrash = true },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LumioTheme.colors.primary,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = if (moveToTrash) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Move to Trash",
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "Safe for 30 days before auto-purge. Can be restored to original location anytime.",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Option 2: Delete Permanently
                Surface(
                    onClick = { moveToTrash = false },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!moveToTrash) LumioTheme.colors.error.copy(alpha = 0.12f) else Color.Transparent,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!moveToTrash) LumioTheme.colors.error else LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = !moveToTrash,
                            onClick = { moveToTrash = false },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LumioTheme.colors.error,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = if (!moveToTrash) LumioTheme.colors.error else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete Permanently",
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (!moveToTrash) LumioTheme.colors.error else LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "Erase permanently from device storage now. This action cannot be undone.",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(moveToTrash) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (moveToTrash) LumioTheme.colors.primary else LumioTheme.colors.error,
                    contentColor = if (moveToTrash) LumioTheme.colors.onPrimary else LumioTheme.colors.onError,
                ),
            ) {
                Text(
                    text = if (moveToTrash) "Move to Trash" else "Delete Permanently",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
        modifier = modifier,
    )
}
