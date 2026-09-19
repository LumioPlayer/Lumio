package org.lumio.feature.settings

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import java.io.File
import java.util.Locale

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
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
fun VaultRoute(
    onBackClick: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()

    var itemsToDeletePermanently by remember { mutableStateOf<List<MediaItem>?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    // Glass translucent delete confirmation dialog
    if (itemsToDeletePermanently != null) {
        val targets = itemsToDeletePermanently!!
        val isSingle = targets.size == 1
        val title = if (isSingle) "Delete Permanently?" else "Delete ${targets.size} Items Permanently?"
        val message = if (isSingle) {
            "Permanently delete '${targets.first().title}' from the vault and device storage? This cannot be undone."
        } else {
            "Permanently delete ${targets.size} selected files from the vault and device storage? This cannot be undone."
        }

        VaultConfirmationDialog(
            title = title,
            message = message,
            confirmButtonText = "Delete Permanently",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMultiplePermanentlyFromVault(targets)
                itemsToDeletePermanently = null
            },
            onDismiss = { itemsToDeletePermanently = null },
        )
    }

    if (showDeleteAllConfirm) {
        VaultConfirmationDialog(
            title = "Delete All Vault Items?",
            message = "This will permanently erase all ${vaultItems.size} file(s) from your private vault and device storage. This action cannot be undone.",
            confirmButtonText = "Delete All",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMultiplePermanentlyFromVault(vaultItems)
                showDeleteAllConfirm = false
            },
            onDismiss = { showDeleteAllConfirm = false },
        )
    }

    VaultScreen(
        items = vaultItems,
        onBackClick = onBackClick,
        onMediaClick = onMediaClick,
        onRestoreItem = { viewModel.restoreFromVault(it) },
        onRestoreMultiple = { viewModel.restoreMultipleFromVault(it) },
        onDeleteItems = { itemsToDeletePermanently = it },
        onDeleteAll = { showDeleteAllConfirm = true },
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultScreen(
    items: List<MediaItem>,
    onBackClick: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onRestoreItem: (MediaItem) -> Unit,
    onRestoreMultiple: (List<MediaItem>) -> Unit,
    onDeleteItems: (List<MediaItem>) -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val haptic = LocalHapticFeedback.current

    BackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        // Dedicated TopBar with top-left back button or contextual selection actions
        if (isSelectionMode) {
            LumioTopBar(
                title = "${selectedIds.size} selected",
                navigationIcon = {
                    IconButton(onClick = { selectedIds = emptySet() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Exit Selection",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
                actions = {
                    val allSelected = selectedIds.size == items.size && items.isNotEmpty()
                    IconButton(onClick = {
                        selectedIds = if (allSelected) emptySet() else items.map { it.id }.toSet()
                    }) {
                        Icon(
                            imageVector = if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                            contentDescription = if (allSelected) "Deselect All" else "Select All",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    // Batch Restore
                    TextButton(
                        onClick = {
                            val selectedItems = items.filter { it.id in selectedIds }
                            onRestoreMultiple(selectedItems)
                            selectedIds = emptySet()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Restore (${selectedIds.size})",
                            color = LumioTheme.colors.primary,
                            style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        )
                    }

                    // Batch Permanent Delete
                    TextButton(
                        onClick = {
                            val selectedItems = items.filter { it.id in selectedIds }
                            onDeleteItems(selectedItems)
                            selectedIds = emptySet()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = LumioTheme.colors.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Delete (${selectedIds.size})",
                            color = LumioTheme.colors.error,
                            style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                        )
                    }
                },
            )
        } else {
            LumioTopBar(
                title = "Private Vault",
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Settings",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = { onRestoreMultiple(items) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Restore All",
                                color = LumioTheme.colors.primary,
                                style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            )
                        }

                        TextButton(
                            onClick = onDeleteAll,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = LumioTheme.colors.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete All",
                                color = LumioTheme.colors.error,
                                style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            )
                        }
                    }
                },
            )
        }

        if (items.isEmpty()) {
            // Clean Empty State
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                        modifier = Modifier.size(88.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Private Vault is Empty",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Media placed here is moved into an isolated, protected vault with .nomedia shielding. Other apps (Gallery, VLC, Files) cannot scan or view these files.",
                        style = LumioTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = LumioTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }
        } else {
            // Information Header
            val totalBytes = remember(items) { items.sumOf { it.sizeBytes } }
            val formattedTotalSize = remember(totalBytes) { formatBytes(totalBytes) }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.surfaceContainerLow,
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${items.size} Protected Items • Total $formattedTotalSize",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
                            color = LumioTheme.colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Hidden from public library & other apps. Tap any item to play inside Lumio.",
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = LumioTheme.spacing.marginMobile,
                    vertical = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = items,
                    key = { it.id },
                    contentType = { "vault_item" },
                ) { item ->
                    val isSelected = selectedIds.contains(item.id)

                    VaultItemRow(
                        item = item,
                        isSelected = isSelected,
                        isSelectionMode = isSelectionMode,
                        onItemClick = {
                            if (isSelectionMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                onMediaClick(item)
                            }
                        },
                        onItemLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                        },
                        onPlayClick = { onMediaClick(item) },
                        onRestoreClick = { onRestoreItem(item) },
                        onDeleteClick = { onDeleteItems(listOf(item)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultItemRow(
    item: MediaItem,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onItemClick: () -> Unit,
    onItemLongClick: () -> Unit,
    onPlayClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isAudio = item.isAudio
    val formattedDuration = remember(item.durationMs) {
        if (item.durationMs > 0) TimeFormatter.formatDuration(item.durationMs) else ""
    }
    val formattedSize = remember(item.sizeBytes) { formatBytes(item.sizeBytes) }

    val resolutionText = remember(item.width, item.height) {
        val w = item.width
        val h = item.height
        if (w != null && h != null && w > 0 && h > 0) {
            when {
                h >= 2160 || w >= 3840 -> "4K"
                h >= 1080 || w >= 1920 -> "1080p"
                h >= 720 || w >= 1280 -> "720p"
                h >= 480 || w >= 640 -> "480p"
                else -> "${w}x${h}"
            }
        } else null
    }

    val formatBadge = remember(item.container, item.mimeType) {
        item.container?.uppercase()
            ?: item.mimeType.substringAfterLast('/', "").uppercase().ifBlank { null }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.12f)
        else LumioTheme.colors.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.5f)
            else LumioTheme.colors.outlineVariant.copy(alpha = 0.15f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onItemClick,
                onLongClick = onItemLongClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Thumbnail preview
            Box(
                modifier = Modifier
                    .size(width = 88.dp, height = 56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(LumioTheme.colors.surfaceContainerHighest),
            ) {
                if (isAudio) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                } else {
                    val imageSource = remember(item.path, item.uri) {
                        if (item.path.isNotBlank()) File(item.path) else item.uri
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageSource)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Duration badge on video thumbnail
                if (formattedDuration.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = formattedDuration,
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White,
                        )
                    }
                }

                // Selection indicator overlay
                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) LumioTheme.colors.primary
                                else Color.Black.copy(alpha = 0.55f),
                            )
                            .border(
                                1.5.dp,
                                if (isSelected) LumioTheme.colors.primary else Color.White,
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.Black,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Center: Metadata
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = item.title,
                    style = LumioTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(3.dp))

                // Format & Size Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (formatBadge != null) {
                        Box(
                            modifier = Modifier
                                .background(
                                    LumioTheme.colors.surfaceContainerHighest,
                                    RoundedCornerShape(4.dp),
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = formatBadge,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }

                    if (resolutionText != null) {
                        Box(
                            modifier = Modifier
                                .background(
                                    LumioTheme.colors.primary.copy(alpha = 0.15f),
                                    RoundedCornerShape(4.dp),
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = resolutionText,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = LumioTheme.colors.primary,
                            )
                        }
                    }

                    if (formattedSize != "0 B") {
                        Text(
                            text = formattedSize,
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // Vaulted protected pill
                Box(
                    modifier = Modifier
                        .background(
                            LumioTheme.colors.primary.copy(alpha = 0.1f),
                            RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(10.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Shielded in Vault",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = LumioTheme.colors.primary,
                        )
                    }
                }
            }

            // Right: Quick actions (Play, Restore, Delete Permanently)
            if (!isSelectionMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    // Play icon button
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    // Restore icon button
                    IconButton(
                        onClick = onRestoreClick,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Restore",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Delete permanently icon button
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "Delete Permanently",
                            tint = LumioTheme.colors.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Translucent glass-gradient dialog with compact typography matching video playback sheets
 */
@Composable
private fun VaultConfirmationDialog(
    title: String,
    message: String,
    confirmButtonText: String,
    isDestructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val glassBrush = remember {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xE61A1E29),
                    Color(0xF50D0F14),
                ),
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .fillMaxWidth()
                .background(glassBrush, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (isDestructive) Icons.Default.DeleteForever else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isDestructive) LumioTheme.colors.error else LumioTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = title,
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        ),
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = message,
                    style = LumioTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    ),
                    color = Color.White.copy(alpha = 0.8f),
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDestructive) LumioTheme.colors.error else LumioTheme.colors.primary,
                            contentColor = if (isDestructive) LumioTheme.colors.onError else LumioTheme.colors.onPrimary,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            text = confirmButtonText,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                            ),
                        )
                    }
                }
            }
        }
    }
}
