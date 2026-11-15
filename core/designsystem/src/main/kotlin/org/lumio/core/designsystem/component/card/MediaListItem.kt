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
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import coil.compose.AsyncImagePainter
import org.lumio.core.common.util.CountLabel
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.Folder
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun formatBytes(bytes: Long): String {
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

internal fun formatDate(timestamp: Long): String {
    if (timestamp <= 0) return ""
    val millis = if (timestamp < 1000000000000L) timestamp * 1000L else timestamp
    return dateFormatThreadLocal.get()?.format(Date(millis)) ?: ""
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.ItemPressScale)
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
        val isNew = remember(mediaItem.id, mediaItem.lastPlayedAt, mediaItem.playCount, mediaItem.addedAt, progress) {
            checkIsNewMedia(mediaItem, progress)
        }
        val hasSubtitles = remember(mediaItem.id, mediaItem.path, position?.subtitleTrackId) {
            checkHasSubtitles(mediaItem, position?.subtitleTrackId)
        }

        // Thumbnail Container: 16:9 for video, 1:1 for audio
        Surface(
            shape = LumioTheme.customShapes.control,
            border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
            modifier = if (mediaItem.isVideo) Modifier.size(width = 68.dp, height = 42.dp) else Modifier.size(46.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val model = mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
                var isImageLoaded by remember(model) { mutableStateOf(false) }

                if (!isImageLoaded) {
                    MediaArtworkPlaceholder(
                        mediaItem = mediaItem,
                        modifier = Modifier.fillMaxSize(),
                        isCompact = true,
                    )
                }

                if (model != null) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    // Tiny, RGB_565 row request. The frame itself is extracted once and shared
                    // with the grid, so this only bounds the row's retained memory.
                    val request = remember(model, mediaItem.isVideo) {
                        coil.request.ImageRequest.Builder(context)
                            .data(model)
                            .size(if (mediaItem.isVideo) 176 else 124)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = mediaItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onState = { state ->
                            isImageLoaded = state is AsyncImagePainter.State.Success
                        },
                    )
                }

                if (isNew) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = Color(0xFFFF2A6D),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(2.5.dp),
                    ) {
                        Text(
                            text = "NEW",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.4.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 2.5.dp, vertical = 0.5.dp),
                        )
                    }
                }

                if (hasSubtitles && !mediaItem.isAudio) {
                    Surface(
                        shape = RoundedCornerShape(2.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(2.5.dp),
                    ) {
                        Text(
                            text = "SRT",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.5.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 2.5.dp, vertical = 0.5.dp),
                        )
                    }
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

        // Title & Subtitle / MX Player Pills
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            if (mediaItem.isVideo && LumioTheme.showTechnicalBadges) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                    if (mediaItem.addedAt > 0) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                            border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = formatDate(mediaItem.addedAt),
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
            } else {
                val subtitle = buildString {
                    mediaItem.artist?.let { append(it) }
                    if (mediaItem.durationMs > 0) {
                        if (isNotEmpty()) append(" • ")
                        append(TimeFormatter.formatDuration(mediaItem.durationMs))
                    }
                }.ifBlank { "Audio Track" }
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurface.copy(alpha = 0.85f),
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.ItemPressScale)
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
        val isNew = remember(mediaItem.id, mediaItem.lastPlayedAt, mediaItem.playCount, mediaItem.addedAt, progress) {
            checkIsNewMedia(mediaItem, progress)
        }
        val hasSubtitles = remember(mediaItem.id, mediaItem.path, position?.subtitleTrackId) {
            checkHasSubtitles(mediaItem, position?.subtitleTrackId)
        }

        // Larger Thumbnail (16:9 for video, 1:1 for audio)
        Surface(
            shape = LumioTheme.customShapes.control,
            border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
            modifier = if (mediaItem.isVideo) Modifier.size(width = 88.dp, height = 52.dp) else Modifier.size(62.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val model = mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
                var isImageLoaded by remember(model) { mutableStateOf(false) }

                if (!isImageLoaded) {
                    MediaArtworkPlaceholder(
                        mediaItem = mediaItem,
                        modifier = Modifier.fillMaxSize(),
                        isCompact = true,
                    )
                }

                if (model != null) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    // Tiny, RGB_565 row request. The frame itself is extracted once and shared
                    // with the grid, so this only bounds the row's retained memory.
                    val request = remember(model, mediaItem.isVideo) {
                        coil.request.ImageRequest.Builder(context)
                            .data(model)
                            .size(if (mediaItem.isVideo) 176 else 124)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = mediaItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onState = { state ->
                            isImageLoaded = state is AsyncImagePainter.State.Success
                        },
                    )
                }

                if (isNew) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = Color(0xFFFF2A6D),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(3.5.dp),
                    ) {
                        Text(
                            text = "NEW",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.4.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                        )
                    }
                }

                if (hasSubtitles && !mediaItem.isAudio) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(3.5.dp),
                    ) {
                        Text(
                            text = "SRT",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 0.5.dp),
                        )
                    }
                }

                if (mediaItem.isVideo && mediaItem.durationMs > 0) {
                    Surface(
                        shape = LumioTheme.customShapes.indicator,
                        color = Color.Black.copy(alpha = 0.8f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.5.dp),
                    ) {
                        Text(
                            text = TimeFormatter.formatDuration(mediaItem.durationMs),
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }

                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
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
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (mediaItem.isVideo && LumioTheme.showTechnicalBadges) {
                // MX Player Style: File Size & Date in sleek rectangular pills
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (mediaItem.sizeBytes > 0) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                            border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = formatBytes(mediaItem.sizeBytes),
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    if (mediaItem.addedAt > 0) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                            border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = formatDate(mediaItem.addedAt),
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    val res = mediaItem.formattedResolution
                    if (!res.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = LumioTheme.colors.primaryContainer.copy(alpha = 0.40f),
                            border = BorderStroke(0.5.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = res,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.2.sp,
                                ),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            } else {
                val artistAlbum = remember(mediaItem.id, mediaItem.artist, mediaItem.album) {
                    buildString {
                        mediaItem.artist?.let { append(it) }
                        if (!mediaItem.artist.isNullOrBlank() && !mediaItem.album.isNullOrBlank()) {
                            append(" • ")
                        }
                        mediaItem.album?.let { append(it) }
                    }.ifBlank { "Audio Track" }
                }

                Text(
                    text = artistAlbum,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(3.dp))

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
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.ItemPressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = LumioTheme.folderColor ?: LumioTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = LumioTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                ),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val relativePath = folder.path.substringAfter("/storage/emulated/0/").ifBlank { "" }
            val subtext = buildString {
                if (folder.itemCount > 0) append(CountLabel.items(folder.itemCount))
                if (relativePath.isNotBlank() && relativePath != folder.name) {
                    if (isNotEmpty()) append(" • ")
                    append(relativePath)
                }
            }.ifBlank { "Folder" }
            Text(
                text = subtext,
                style = LumioTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(12.dp),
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

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.ItemPressScale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = LumioTheme.folderColor ?: LumioTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = LumioTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = folder.path,
                style = LumioTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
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
                    style = LumioTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.55f),
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(12.dp),
        )
    }
}
