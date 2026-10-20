package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.SolidColor
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlin.time.Duration
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.util.rememberArtworkPalette

@Composable
fun MiniPlayingEqualizer(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "miniEq")
    val b1 by infiniteTransition.animateFloat(
        initialValue = 4f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by infiniteTransition.animateFloat(
        initialValue = 14f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    Row(
        modifier = modifier.size(width = 16.dp, height = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(modifier = Modifier.width(3.dp).height(b1.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
        Box(modifier = Modifier.width(3.dp).height(b2.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
        Box(modifier = Modifier.width(3.dp).height(b3.dp).clip(RoundedCornerShape(1.dp)).background(LumioTheme.colors.primary))
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<MediaItem>,
    currentIndex: Int,
    onTrackSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    currentMediaItem: MediaItem? = null,
    isPlaying: Boolean = false,
    currentPosition: Duration = Duration.ZERO,
    duration: Duration = Duration.ZERO,
    onTogglePlayPause: () -> Unit = {},
    onPlayNext: () -> Unit = {},
    onPlayPrevious: () -> Unit = {},
    onSeekTo: (Duration) -> Unit = {},
    onMoveQueueItem: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onRemoveQueueItem: ((index: Int) -> Unit)? = null,
) {
    val initialScrollIndex = remember(currentIndex, queue.size) {
        (currentIndex - 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val indexedQueue = remember(queue) {
        queue.mapIndexed { index, item -> Pair(index, item) }
    }

    val filteredQueue = remember(indexedQueue, searchQuery) {
        if (searchQuery.isBlank()) {
            indexedQueue
        } else {
            val q = searchQuery.trim()
            indexedQueue.filter { (_, item) ->
                item.title.contains(q, ignoreCase = true) ||
                    (item.artist?.contains(q, ignoreCase = true) == true) ||
                    (item.album?.contains(q, ignoreCase = true) == true)
            }
        }
    }
    val activeItem = currentMediaItem ?: queue.getOrNull(currentIndex)
    val activeArtUri = activeItem?.let { it.uri.ifBlank { it.path } }
    val activePalette = rememberArtworkPalette(activeArtUri)

    val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
    )

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumioTheme.colors.surfaceContainer,
        maxHeight = (screenHeightDp * 0.80f).dp,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(LumioTheme.colors.outline.copy(alpha = 0.35f)),
                )
            }
            // YT Music style sleek docked mini player
            if (activeItem != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(50.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    MediaArtworkPlaceholder(
                                        mediaItem = activeItem,
                                        modifier = Modifier.fillMaxSize(),
                                        isCompact = true,
                                    )
                                    val model = activeItem.uri.ifBlank { activeItem.path }.takeIf { it.isNotBlank() }
                                    if (model != null) {
                                        AsyncImage(
                                            model = model,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = activeItem.title,
                                        style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (isPlaying) {
                                        MiniPlayingEqualizer(modifier = Modifier.padding(start = 6.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeItem.artist ?: activeItem.album ?: "Lumio Audio",
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Prominent, bigger Play/Pause action button (YT Music style)
                            Surface(
                                shape = CircleShape,
                                color = LumioTheme.colors.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onTogglePlayPause() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = LumioTheme.colors.onPrimary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                        }

                        // Interactive seekable scrub progress bar along the bottom of the card
                        if (duration > Duration.ZERO) {
                            var isDraggingProgress by remember { mutableStateOf(false) }
                            var dragProgressFraction by remember { mutableFloatStateOf(0f) }
                            val actualProgress = (currentPosition.inWholeMilliseconds.toFloat() / duration.inWholeMilliseconds.toFloat()).coerceIn(0f, 1f)
                            val displayProgress = if (isDraggingProgress) dragProgressFraction else actualProgress

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .height(14.dp)
                                    .pointerInput(duration) {
                                        detectTapGestures(
                                            onPress = { offset ->
                                                isDraggingProgress = true
                                                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                dragProgressFraction = fraction
                                                val released = tryAwaitRelease()
                                                if (released) {
                                                    onSeekTo((dragProgressFraction * duration.inWholeMilliseconds).toLong().milliseconds)
                                                }
                                                isDraggingProgress = false
                                            }
                                        )
                                    }
                                    .pointerInput(duration) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { offset ->
                                                isDraggingProgress = true
                                                dragProgressFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                change.consume()
                                                val width = size.width.toFloat()
                                                if (width > 0f) {
                                                    dragProgressFraction = (dragProgressFraction + dragAmount / width).coerceIn(0f, 1f)
                                                }
                                            },
                                            onDragEnd = {
                                                onSeekTo((dragProgressFraction * duration.inWholeMilliseconds).toLong().milliseconds)
                                                isDraggingProgress = false
                                            },
                                            onDragCancel = {
                                                isDraggingProgress = false
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                // Background Track
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (isDraggingProgress) 4.dp else 2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.35f))
                                )
                                // Active Progress Fill
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = displayProgress)
                                        .height(if (isDraggingProgress) 4.dp else 2.5.dp)
                                        .align(Alignment.BottomStart)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(LumioTheme.colors.primary)
                                )
                            }
                        }
                    }
            }

            // Up Next Sub-header with Search Toggle & Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "UP NEXT",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "•  ${filteredQueue.size}/${queue.size} match${if (filteredQueue.size != 1) "es" else ""}"
                        } else {
                            "•  ${queue.size} track${if (queue.size != 1) "s" else ""}"
                        },
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.primary,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (queue.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                isSearchActive = !isSearchActive
                                if (!isSearchActive) searchQuery = ""
                            },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Queue",
                                tint = if (isSearchActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Queue",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isSearchActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = CircleShape,
                    color = LumioTheme.colors.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            textStyle = LumioTheme.typography.bodyMedium.copy(color = LumioTheme.colors.onSurface),
                            cursorBrush = SolidColor(LumioTheme.colors.primary),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Filter queue...",
                                        style = LumioTheme.typography.bodyMedium,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                    )
                                }
                                innerTextField()
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(22.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (queue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Queue is empty",
                        style = LumioTheme.typography.bodyLarge,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            } else if (filteredQueue.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching tracks in queue",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            } else {
                val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = true),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(
                        items = filteredQueue,
                        key = { (realIndex, item) -> "${item.id}_$realIndex" },
                    ) { (realIndex, item) ->
                        val isCurrentPlaying = realIndex == currentIndex
                        val isPlayed = realIndex < currentIndex
                        val rowAlpha = if (isPlayed && !isCurrentPlaying) 0.60f else 1.0f

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onTrackSelect(realIndex)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentPlaying) activePalette.dominantColor.copy(alpha = 0.14f) else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        MediaArtworkPlaceholder(
                                            mediaItem = item,
                                            modifier = Modifier.fillMaxSize(),
                                            isCompact = true,
                                        )
                                        val model = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
                                        if (model != null) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.title,
                                            style = LumioTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (isCurrentPlaying) LumioTheme.colors.onSurface else LumioTheme.colors.onSurface.copy(alpha = rowAlpha),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (isCurrentPlaying) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = LumioTheme.colors.primary,
                                            ) {
                                                Text(
                                                    text = "PLAYING",
                                                    style = LumioTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.5.sp,
                                                    ),
                                                    color = LumioTheme.colors.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }

                                    val sub = item.artist ?: item.album
                                    if (!sub.isNullOrBlank()) {
                                        Text(
                                            text = sub,
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                if (isCurrentPlaying) {
                                    MiniPlayingEqualizer(modifier = Modifier.padding(start = 8.dp))
                                } else if (item.durationMs > 0L) {
                                    Text(
                                        text = TimeFormatter.formatDuration(item.durationMs),
                                        style = LumioTheme.typography.labelSmall,
                                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha * 0.7f),
                                        modifier = Modifier.padding(start = 8.dp),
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
