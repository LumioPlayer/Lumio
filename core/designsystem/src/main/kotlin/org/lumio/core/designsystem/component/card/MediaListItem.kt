package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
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

private val dateFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
}

private fun formatDate(timestamp: Long): String {
    if (timestamp <= 0) return ""
    return dateFormatThreadLocal.get()?.format(Date(timestamp)) ?: ""
}

/**
 * Compact single-row item with small thumbnail, title, subtitle, duration, and trailing action.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaListItem(
    mediaItem: MediaItem,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    position: PlaybackPosition? = null,
    onMoreClick: (() -> Unit)? = null,
    onLongClick: ((MediaItem) -> Unit)? = null,
    isSelected: Boolean = false,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "mediaListItemScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isSelected) {
                    Modifier.background(LumioTheme.colors.primaryContainer.copy(alpha = 0.35f))
                } else Modifier
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(mediaItem) },
                onLongClick = onLongClick?.let { { it(mediaItem) } },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Thumbnail Container
        Surface(
            shape = LumioTheme.customShapes.control,
            border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
            color = LumioTheme.colors.surfaceContainerHighest,
            modifier = Modifier.size(46.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (mediaItem.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(22.dp),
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

                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .align(Alignment.BottomCenter),
                        color = LumioTheme.colors.primary,
                        trackColor = Color.Black.copy(alpha = 0.5f),
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LumioTheme.colors.primary.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = LumioTheme.colors.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Title & Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle = buildString {
                mediaItem.artist?.let { append(it) }
                if (mediaItem.durationMs > 0) {
                    if (isNotEmpty()) append(" • ")
                    append(TimeFormatter.formatDuration(mediaItem.durationMs))
                }
            }.ifBlank {
                if (mediaItem.isVideo) "Video" else "Audio Track"
            }
            Text(
                text = subtitle,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (onMoreClick != null) {
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Detailed expanded row with larger thumbnail, title, artist/album, format badge, file size, date, duration.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaDetailedListItem(
    mediaItem: MediaItem,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    position: PlaybackPosition? = null,
    onMoreClick: (() -> Unit)? = null,
    onLongClick: ((MediaItem) -> Unit)? = null,
    isSelected: Boolean = false,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "mediaDetailedListItemScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isSelected) {
                    Modifier.background(LumioTheme.colors.primaryContainer.copy(alpha = 0.35f))
                } else Modifier
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(mediaItem) },
                onLongClick = onLongClick?.let { { it(mediaItem) } },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Larger Thumbnail
        Surface(
            shape = LumioTheme.customShapes.control,
            border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
            color = LumioTheme.colors.surfaceContainerHighest,
            modifier = Modifier.size(62.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (mediaItem.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp),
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

                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = LumioTheme.colors.primary,
                        trackColor = Color.Black.copy(alpha = 0.5f),
                    )
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LumioTheme.colors.primary.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = LumioTheme.colors.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = mediaItem.title,
                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                // Format badge (e.g. FLAC, MP3, 1080p, MP4)
                val formatBadge = when {
                    !mediaItem.formattedResolution.isNullOrBlank() -> mediaItem.formattedResolution
                    !mediaItem.container.isNullOrBlank() -> mediaItem.container?.uppercase()
                    mediaItem.path.contains(".") -> mediaItem.path.substringAfterLast(".").uppercase().take(4)
                    else -> null
                }
                if (formatBadge != null) {
                    Surface(
                        shape = LumioTheme.customShapes.indicator,
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 2.dp),
                    ) {
                        Text(
                            text = formatBadge,
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = LumioTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val artistAlbum = remember(mediaItem.id, mediaItem.artist, mediaItem.album) {
                buildString {
                    mediaItem.artist?.let { append(it) }
                    if (!mediaItem.artist.isNullOrBlank() && !mediaItem.album.isNullOrBlank()) {
                        append(" • ")
                    }
                    mediaItem.album?.let { append(it) }
                }.ifBlank {
                    if (mediaItem.isVideo) "Video" else "Audio Track"
                }
            }

            Text(
                text = artistAlbum,
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(3.dp))

            // Metadata row: size • date • duration
            val metaFormatted = remember(mediaItem.id, mediaItem.sizeBytes, mediaItem.addedAt, mediaItem.durationMs) {
                val metaParts = mutableListOf<String>()
                if (mediaItem.sizeBytes > 0) metaParts.add(formatBytes(mediaItem.sizeBytes))
                if (mediaItem.addedAt > 0) metaParts.add(formatDate(mediaItem.addedAt))
                if (mediaItem.durationMs > 0) metaParts.add(TimeFormatter.formatDuration(mediaItem.durationMs))
                metaParts.joinToString("  •  ")
            }

            if (metaFormatted.isNotEmpty()) {
                Text(
                    text = metaFormatted,
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (onMoreClick != null) {
            IconButton(onClick = onMoreClick, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Compact single-row folder item.
 */
@Composable
fun FolderListItem(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "folderListItemScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = LumioTheme.customShapes.control,
            border = null,
            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.size(44.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = getFolderCategoryIcon(folder.name),
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val relativePath = folder.path.substringAfter("/storage/emulated/0/").ifBlank { "" }
            val subtext = buildString {
                if (folder.itemCount > 0) append("${folder.itemCount} ${if (folder.itemCount == 1) "item" else "items"}")
                if (relativePath.isNotBlank() && relativePath != folder.name) {
                    if (isNotEmpty()) append(" • ")
                    append(relativePath)
                }
            }.ifBlank { "Folder" }
            Text(
                text = subtext,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
    }
}

/**
 * Detailed expanded row folder item.
 */
@Composable
fun FolderDetailedListItem(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "folderDetailedListItemScale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = LumioTheme.customShapes.control,
            border = null,
            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(54.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = getFolderCategoryIcon(folder.name),
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = folder.path,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val meta = remember(folder.id, folder.itemCount, folder.totalSizeBytes) {
                buildString {
                    if (folder.itemCount > 0) append("${folder.itemCount} items")
                    if (folder.totalSizeBytes > 0) {
                        if (isNotEmpty()) append("  •  ")
                        append(formatBytes(folder.totalSizeBytes))
                    }
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.outline,
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(14.dp),
        )
    }
}
