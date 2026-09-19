package org.lumio.core.designsystem.component.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    val haptic = LocalHapticFeedback.current

    val dialogTitle = if (items.size == 1) "Delete Media File?" else "Delete ${items.size} Files?"
    val dialogSubtitle = if (items.size == 1) {
        val title = items.first().title
        if (formattedSize.isNotBlank()) "$title • $formattedSize" else title
    } else {
        if (formattedSize.isNotBlank()) "${items.size} items selected • $formattedSize" else "${items.size} items selected"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.04f),
                    ),
                ),
            ),
            modifier = modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xE61A1E29),
                            Color(0xF50D0F14),
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                // Header (matching playback sheets: smaller, semi-bold typography)
                Text(
                    text = dialogTitle,
                    style = LumioTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = LumioTheme.colors.onSurface,
                )
                if (dialogSubtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dialogSubtitle,
                        style = LumioTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Option 1: Move to Trash (30 Days)
                Surface(
                    onClick = {
                        if (!moveToTrash) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            moveToTrash = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (moveToTrash) LumioTheme.colors.primary.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.03f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (moveToTrash) LumioTheme.colors.primary.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.07f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = moveToTrash,
                            onClick = {
                                if (!moveToTrash) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    moveToTrash = true
                                }
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LumioTheme.colors.primary,
                            ),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = if (moveToTrash) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Move to Trash",
                                style = LumioTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "Kept safe for 30 days before auto-purge. Can be restored anytime.",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Option 2: Delete Permanently
                Surface(
                    onClick = {
                        if (moveToTrash) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            moveToTrash = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!moveToTrash) LumioTheme.colors.error.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.03f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!moveToTrash) LumioTheme.colors.error.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.07f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = !moveToTrash,
                            onClick = {
                                if (moveToTrash) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    moveToTrash = false
                                }
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LumioTheme.colors.error,
                            ),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = if (!moveToTrash) LumioTheme.colors.error else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete Permanently",
                                style = LumioTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (!moveToTrash) LumioTheme.colors.error else LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "Immediately erases from phone storage. Cannot be undone.",
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons: compact height (36dp) matching sheet action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(moveToTrash) },
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (moveToTrash) LumioTheme.colors.primary else LumioTheme.colors.error,
                            contentColor = if (moveToTrash) LumioTheme.colors.onPrimary else LumioTheme.colors.onError,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = if (moveToTrash) "Move to Trash" else "Delete Permanently",
                            style = LumioTheme.typography.labelMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}
