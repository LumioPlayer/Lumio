package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
import org.lumio.core.designsystem.component.player.PlayPauseMorphIcon
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.util.rememberArtworkPalette

// Static wave silhouette (compiled once). Used to render the animated progress waveform.
private val QUEUE_WAVE_HEIGHTS = listOf(
    0.35f, 0.50f, 0.40f, 0.65f, 0.85f, 0.70f, 0.45f, 0.60f,
    0.80f, 1.00f, 0.75f, 0.50f, 0.65f, 0.90f, 0.80f, 0.55f,
    0.40f, 0.60f, 0.75f, 0.95f, 0.85f, 0.60f, 0.45f, 0.70f,
    0.90f, 0.80f, 0.50f, 0.40f, 0.65f, 0.85f, 1.00f, 0.75f,
    0.50f, 0.35f, 0.55f, 0.75f, 0.90f, 0.70f, 0.45f, 0.60f,
    0.80f, 0.95f, 0.70f, 0.50f, 0.40f, 0.65f, 0.85f, 0.75f,
    0.55f, 0.40f, 0.60f, 0.80f, 1.00f, 0.85f, 0.65f, 0.45f,
    0.55f, 0.75f, 0.60f, 0.40f,
)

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

@OptIn(ExperimentalMaterial3Api::class)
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
    positionStream: StateFlow<Duration>? = null,
    modifier: Modifier = Modifier,
) {
    val initialScrollIndex = remember(currentIndex, queue.size) {
        (currentIndex - 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val isPlayingOffscreen by remember(currentIndex, queue) {
        derivedStateOf {
            if (currentIndex !in queue.indices) {
                false
            } else {
                val playingKey = "${queue[currentIndex].id}_$currentIndex"
                listState.layoutInfo.visibleItemsInfo.none { it.key == playingKey || it.index == currentIndex }
            }
        }
    }

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val livePosition by (positionStream?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })
    val effectivePosition = livePosition ?: currentPosition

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

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val effectiveMaxHeight = (screenHeightDp * 0.90f).dp

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumioTheme.colors.surfaceContainerLowest,
        maxHeight = effectiveMaxHeight,
        dragHandle = null,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .background(
                    Brush.verticalGradient(
                        0.0f to activePalette.dominantColor.copy(alpha = 0.25f),
                        0.30f to activePalette.dominantColor.copy(alpha = 0.08f),
                        0.65f to Color.Transparent,
                        1.0f to Color.Transparent,
                    ),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LumioTheme.spacing.marginMobile)
                    .padding(top = 12.dp, bottom = 12.dp),
            ) {
                // Hero Docked Player Header
                if (activeItem != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.size(60.dp),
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
                                            contentDescription = activeItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeItem.title,
                                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeItem.artist ?: activeItem.album ?: "Lumio Audio",
                                    style = LumioTheme.typography.bodyMedium,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                shape = CircleShape,
                                color = LumioTheme.colors.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onTogglePlayPause() },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    PlayPauseMorphIcon(
                                        isPlaying = isPlaying,
                                        tint = LumioTheme.colors.onPrimary,
                                        iconSize = 24.dp,
                                    )
                                }
                            }
                        }

                        // Interactive Animated Dense Sound Wave Scrubber with Ongoing Duration
                        if (duration > Duration.ZERO) {
                            var isDraggingProgress by remember { mutableStateOf(false) }
                            var dragProgressFraction by remember { mutableFloatStateOf(0f) }
                            val actualProgress = (effectivePosition.inWholeMilliseconds.toFloat() / duration.inWholeMilliseconds.toFloat()).coerceIn(0f, 1f)
                            val displayProgress = if (isDraggingProgress) dragProgressFraction else actualProgress

                            val baseWaveHeights = QUEUE_WAVE_HEIGHTS

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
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
                                                },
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
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    QueueWaveform(
                                        isPlaying = isPlaying,
                                        progress = displayProgress,
                                        heights = baseWaveHeights,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "${TimeFormatter.formatDuration(effectivePosition.inWholeMilliseconds)} / ${TimeFormatter.formatDuration(duration.inWholeMilliseconds)}",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Up Next Sub-header with Smooth Vertical Expansion Search Bar
            if (!isSearchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LumioTheme.colors.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Up Next",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Text(
                                text = "(${queue.size})",
                                style = LumioTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = LumioTheme.colors.primary,
                            )
                        }
                    }

                    if (queue.isNotEmpty()) {
                        IconButton(
                            onClick = { isSearchActive = true },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Queue",
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isSearchActive,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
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
                                        text = "Search tracks in queue...",
                                        style = LumioTheme.typography.bodyMedium,
                                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                innerTextField()
                            },
                        )
                        IconButton(
                            onClick = {
                                isSearchActive = false
                                searchQuery = ""
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Exit Search",
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f, fill = true),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = filteredQueue,
                        key = { (realIndex, item) -> "${item.id}_$realIndex" },
                    ) { (realIndex, item) ->
                        val isCurrentPlaying = realIndex == currentIndex
                        val isPlayed = realIndex < currentIndex
                        val rowAlpha = if (isPlayed && !isCurrentPlaying) 0.60f else 1.0f

                        val activeBg = activePalette.dominantColor.copy(alpha = 0.16f)

                        if (onRemoveQueueItem != null) {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { dismissValue ->
                                    if (dismissValue == SwipeToDismissBoxValue.StartToEnd || dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                        onRemoveQueueItem(realIndex)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            snackbarHostState.showSnackbar(
                                                message = "Removed '${item.title}' from queue",
                                                actionLabel = "Dismiss",
                                                duration = SnackbarDuration.Short,
                                            )
                                        }
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    val direction = dismissState.dismissDirection
                                    val isSwiping = direction != SwipeToDismissBoxValue.Settled
                                    val alignment = when (direction) {
                                        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                        SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                                        else -> Alignment.Center
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isSwiping) LumioTheme.colors.error.copy(alpha = 0.85f) else Color.Transparent,
                                            )
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = alignment,
                                    ) {
                                        if (isSwiping) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove from queue",
                                                tint = LumioTheme.colors.onError,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                QueueItemRow(
                                    item = item,
                                    realIndex = realIndex,
                                    isCurrentPlaying = isCurrentPlaying,
                                    rowAlpha = rowAlpha,
                                    activeBg = activeBg,
                                    onMoveQueueItem = onMoveQueueItem,
                                    onTrackSelect = onTrackSelect,
                                )
                            }
                        } else {
                            QueueItemRow(
                                item = item,
                                realIndex = realIndex,
                                isCurrentPlaying = isCurrentPlaying,
                                rowAlpha = rowAlpha,
                                activeBg = activeBg,
                                onMoveQueueItem = onMoveQueueItem,
                                onTrackSelect = onTrackSelect,
                            )
                        }
                    }
                }
            }
        }

        // Floating Capsule Pill: Jump to playing track
        androidx.compose.animation.AnimatedVisibility(
            visible = isPlayingOffscreen && queue.isNotEmpty() && snackbarHostState.currentSnackbarData == null,
            enter = fadeIn(tween(200)) + slideInVertically(tween(250)) { it },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(250)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            Surface(
                onClick = {
                    coroutineScope.launch {
                        listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0))
                    }
                },
                shape = CircleShape,
                color = LumioTheme.colors.primary,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = LumioTheme.colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Jump to playing track",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onPrimary,
                    )
                }
            }
        }

        // SnackbarHost for queue item removal feedback
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .padding(horizontal = LumioTheme.spacing.marginMobile),
        ) { snackbarData ->
            Snackbar(
                snackbarData = snackbarData,
                containerColor = LumioTheme.colors.surfaceContainerHighest,
                contentColor = LumioTheme.colors.onSurface,
                actionColor = LumioTheme.colors.primary,
                shape = RoundedCornerShape(12.dp),
            )
        }
    }
}
}

@Composable
private fun QueueItemRow(
    item: MediaItem,
    realIndex: Int,
    isCurrentPlaying: Boolean,
    rowAlpha: Float,
    activeBg: Color,
    onMoveQueueItem: ((fromIndex: Int, toIndex: Int) -> Unit)?,
    onTrackSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                onTrackSelect(realIndex)
            },
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrentPlaying) activeBg else LumioTheme.colors.surfaceContainerLowest,
        border = null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.size(44.dp),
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
                Text(
                    text = item.title,
                    style = LumioTheme.typography.bodyLarge.copy(
                        fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    color = if (isCurrentPlaying) LumioTheme.colors.onSurface else LumioTheme.colors.onSurface.copy(alpha = rowAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val sub = item.artist ?: item.album
                if (!sub.isNullOrBlank()) {
                    Text(
                        text = sub,
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                if (isCurrentPlaying) {
                    MiniPlayingEqualizer()
                }
                if (item.durationMs > 0L) {
                    Text(
                        text = TimeFormatter.formatDuration(item.durationMs),
                        style = LumioTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant.copy(alpha = rowAlpha * 0.75f),
                    )
                }
                if (onMoveQueueItem != null) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Reorder",
                        tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.50f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Animated equalizer bars for the queue's progress scrubber.
 *
 * This owns the [rememberInfiniteTransition] so the per-frame phase read only invalidates these
 * bars. Previously the animation state was read in [QueueSheet]'s scope, which re-composed the
 * entire sheet — including the "Up Next" list — on every animation frame.
 */
@Composable
private fun QueueWaveform(
    isPlaying: Boolean,
    progress: Float,
    heights: List<Float>,
    modifier: Modifier = Modifier,
) {
    val wavePhase by if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "waveTransition")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val barCount = heights.size
        for (i in 0 until barCount) {
            val barFraction = i.toFloat() / barCount
            val isPlayed = barFraction <= progress
            val oscillation = if (isPlaying) {
                kotlin.math.sin(wavePhase - i * 0.30f).toFloat() * 0.18f
            } else {
                0f
            }
            val normalizedH = (heights[i] + oscillation).coerceIn(0.20f, 1.0f)
            val barHeightDp = (normalizedH * 22).dp

            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(barHeightDp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        if (isPlayed) {
                            LumioTheme.colors.primary
                        } else {
                            LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)
                        },
                    ),
            )
        }
    }
}
