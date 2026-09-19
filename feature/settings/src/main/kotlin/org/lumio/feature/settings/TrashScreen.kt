package org.lumio.feature.settings

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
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
fun TrashRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val trashItemsWithTimestamps by viewModel.trashItemsWithTimestamps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingConsentDeleteIds by remember { mutableStateOf<List<String>>(emptyList()) }
    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            if (pendingConsentDeleteIds.isNotEmpty()) {
                viewModel.onConsentDeleteMultipleTrashSuccess(pendingConsentDeleteIds)
            }
        }
        pendingConsentDeleteIds = emptyList()
    }

    var itemsToDeletePermanently by remember { mutableStateOf<List<MediaItem>?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    // Permanent delete dialog with translucent gradient & compact typography
    if (itemsToDeletePermanently != null) {
        val targets = itemsToDeletePermanently!!
        val isSingle = targets.size == 1
        val title = if (isSingle) "Delete Permanently?" else "Delete ${targets.size} Items Permanently?"
        val message = if (isSingle) {
            "Permanently delete '${targets.first().title}' from device storage? This cannot be undone."
        } else {
            "Permanently delete ${targets.size} selected files from device storage? This action cannot be undone."
        }

        TrashConfirmationDialog(
            title = title,
            message = message,
            confirmButtonText = "Delete Permanently",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMultiplePermanentlyFromTrash(
                    items = targets,
                    context = context,
                    onConsentRequired = { request ->
                        pendingConsentDeleteIds = targets.map { it.id }
                        consentLauncher.launch(request)
                    },
                )
                itemsToDeletePermanently = null
            },
            onDismiss = { itemsToDeletePermanently = null },
        )
    }

    // Empty Trash confirmation dialog with translucent gradient & compact typography
    if (showEmptyTrashConfirm) {
        TrashConfirmationDialog(
            title = "Empty Trash Permanently?",
            message = "This will permanently erase all ${trashItemsWithTimestamps.size} item(s) from your device storage. This action cannot be undone.",
            confirmButtonText = "Empty Trash",
            isDestructive = true,
            onConfirm = {
                viewModel.emptyTrash()
                showEmptyTrashConfirm = false
            },
            onDismiss = { showEmptyTrashConfirm = false },
        )
    }

    TrashScreen(
        items = trashItemsWithTimestamps,
        onBackClick = onBackClick,
        onRestoreItem = { viewModel.restoreFromTrash(it) },
        onRestoreMultiple = { viewModel.restoreMultipleFromTrash(it) },
        onDeleteItems = { itemsToDeletePermanently = it },
        onEmptyTrash = { showEmptyTrashConfirm = true },
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    items: List<Pair<MediaItem, Long>>,
    onBackClick: () -> Unit,
    onRestoreItem: (MediaItem) -> Unit,
    onRestoreMultiple: (List<MediaItem>) -> Unit,
    onDeleteItems: (List<MediaItem>) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val haptic = LocalHapticFeedback.current
    val now = remember { System.currentTimeMillis() }

    BackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        // TopBar (dedicated screen with top-left back button or selection controls)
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
                        selectedIds = if (allSelected) emptySet() else items.map { it.first.id }.toSet()
                    }) {
                        Icon(
                            imageVector = if (allSelected) Icons.Default.Deselect else Icons.Default.SelectAll,
                            contentDescription = if (allSelected) "Deselect All" else "Select All",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }

                    // Restore selected action
                    IconButton(onClick = {
                        val selectedMedia = items.filter { it.first.id in selectedIds }.map { it.first }
                        if (selectedMedia.isNotEmpty()) {
                            onRestoreMultiple(selectedMedia)
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restore Selected",
                            tint = LumioTheme.colors.primary,
                        )
                    }

                    // Delete selected action
                    IconButton(onClick = {
                        val selectedMedia = items.filter { it.first.id in selectedIds }.map { it.first }
                        if (selectedMedia.isNotEmpty()) {
                            onDeleteItems(selectedMedia)
                            selectedIds = emptySet()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "Delete Permanently",
                            tint = LumioTheme.colors.error,
                        )
                    }
                },
            )
        } else {
            LumioTopBar(
                title = "Trash Bin",
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = LumioTheme.colors.onSurface,
                        )
                    }
                },
                actions = {
                    if (items.size > 1) {
                        TextButton(
                            onClick = { onRestoreMultiple(items.map { it.first }) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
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
                    }

                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = onEmptyTrash,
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
                                text = "Empty Trash",
                                color = LumioTheme.colors.error,
                                style = LumioTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                            )
                        }
                    }
                },
            )
        }

        if (items.isEmpty()) {
            // Empty State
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
                        modifier = Modifier.size(80.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = LumioTheme.colors.outline,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Trash Bin is Empty",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Items you delete stay safely in the Trash Bin for 30 days before being automatically purged from your device storage.",
                        style = LumioTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = LumioTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }
        } else {
            // Informational Safety Net Header
            val totalBytes = remember(items) { items.sumOf { it.first.sizeBytes } }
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
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "30-Day Auto-Purge Safety Net",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = "${items.size} item(s) • $formattedTotalSize total • Restore anytime",
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // Media list with thumbnails, badges, and quick actions
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                items(
                    items = items,
                    key = { it.first.id },
                    contentType = { if (it.first.isVideo) 0 else 1 },
                ) { (item, trashedAt) ->
                    val isSelected = item.id in selectedIds
                    val elapsedDays = ((now - trashedAt) / (1000 * 60 * 60 * 24L)).coerceAtLeast(0)
                    val daysLeft = (30L - elapsedDays).coerceAtLeast(0)

                    TrashMediaListItem(
                        mediaItem = item,
                        daysLeft = daysLeft,
                        isSelectionMode = isSelectionMode,
                        isSelected = isSelected,
                        onClick = {
                            if (isSelectionMode) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            }
                        },
                        onLongClick = {
                            if (!isSelectionMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedIds = setOf(item.id)
                            }
                        },
                        onRestore = { onRestoreItem(item) },
                        onDeletePermanently = { onDeleteItems(listOf(item)) },
                    )
                    HorizontalDivider(
                        color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f),
                        thickness = 0.5.dp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrashMediaListItem(
    mediaItem: MediaItem,
    daysLeft: Long,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUrgent = daysLeft <= 3

    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .background(
                if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.12f)
                else Color.Transparent,
            )
            .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Selection checkbox when in multi-select mode
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) LumioTheme.colors.primary
                        else LumioTheme.colors.surfaceContainerHighest,
                    )
                    .border(
                        BorderStroke(
                            1.5.dp,
                            if (isSelected) LumioTheme.colors.primary
                            else LumioTheme.colors.outline.copy(alpha = 0.5f),
                        ),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = LumioTheme.colors.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        // Rich Thumbnail (88x56dp for video/audio preview)
        Box(
            modifier = Modifier
                .size(width = 88.dp, height = 56.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(LumioTheme.colors.surfaceContainerHighest),
        ) {
            val thumbnailUri = mediaItem.uri.ifBlank { mediaItem.path }
            AsyncImage(
                model = thumbnailUri,
                contentDescription = mediaItem.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (mediaItem.isVideo) {
                // Duration badge on bottom right of video thumbnail
                if (mediaItem.durationMs > 0) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp),
                    ) {
                        Text(
                            text = TimeFormatter.formatDuration(mediaItem.durationMs),
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            } else {
                // Audio badge icon in center if no artwork
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Center Content: Title, metadata, and 30-day countdown pill
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                ),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Metadata row: Size • Type/Resolution
            val meta = buildString {
                if (mediaItem.sizeBytes > 0) append(formatBytes(mediaItem.sizeBytes))
                if (mediaItem.isVideo) {
                    if (isNotEmpty()) append(" • ")
                    if ((mediaItem.height ?: 0) >= 1080) append("1080p")
                    else if ((mediaItem.height ?: 0) >= 720) append("720p")
                    else append("Video")
                } else if (mediaItem.isAudio) {
                    if (isNotEmpty()) append(" • ")
                    append("Audio")
                }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // 30-Day countdown timer badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (isUrgent) LumioTheme.colors.error.copy(alpha = 0.16f)
                else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.7f),
            ) {
                Text(
                    text = if (daysLeft == 1L) "Expires in 1 day" else "$daysLeft days left",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isUrgent) LumioTheme.colors.error
                    else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
        }

        // Quick action buttons when not in multi-select mode
        if (!isSelectionMode) {
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Restore button
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restore",
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Delete permanently button
                IconButton(
                    onClick = onDeletePermanently,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Delete Permanently",
                        tint = LumioTheme.colors.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TrashConfirmationDialog(
    title: String,
    message: String,
    confirmButtonText: String,
    isDestructive: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                Text(
                    text = title,
                    style = LumioTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = LumioTheme.colors.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message,
                    style = LumioTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                )
                Spacer(modifier = Modifier.height(18.dp))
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
                        onClick = onConfirm,
                        modifier = Modifier.height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDestructive) LumioTheme.colors.error else LumioTheme.colors.primary,
                            contentColor = if (isDestructive) LumioTheme.colors.onError else LumioTheme.colors.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = confirmButtonText,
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
