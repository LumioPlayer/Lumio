package org.lumio.feature.player.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WifiOff
import org.lumio.feature.player.model.SubtitleBackground
import org.lumio.feature.player.model.SubtitleColor
import org.lumio.feature.player.model.SubtitleEdgeType
import org.lumio.feature.player.model.SubtitleHorizontalAlignment
import org.lumio.feature.player.model.SubtitleVerticalPlacement
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.TracksState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.common.util.TimeFormatter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.TrackInfo
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode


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
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialScrollIndex)
    var isReorderMode by remember { mutableStateOf(false) }

    val activeItem = currentMediaItem ?: queue.getOrNull(currentIndex)
    val activeArtUri = activeItem?.let { it.uri.ifBlank { it.path } }
    val activePalette = rememberArtworkPalette(activeArtUri)

    // Intercept overscroll so swiping up / scrolling within the list doesn't dismiss the sheet
    val nestedScrollConnection = remember(listState) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): Offset {
                return Offset(0f, available.y)
            }
        }
    }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = LumioTheme.colors.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8)
                .padding(bottom = LumioTheme.spacing.space12),
        ) {
            // Top Pinned Featured "Now Playing" Card with Artwork Gradient
            if (activeItem != null) {
                val nowPlayingGradient = Brush.horizontalGradient(
                    colors = listOf(
                        activePalette.dominantColor.copy(alpha = 0.40f),
                        activePalette.secondaryColor.copy(alpha = 0.25f),
                        LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.80f),
                    )
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, activePalette.dominantColor.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .background(nowPlayingGradient)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        // Header inside Now Playing card: NOW PLAYING indicator + Close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "NOW PLAYING",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = LumioTheme.colors.primary,
                                )
                                if (isPlaying) {
                                    MiniPlayingEqualizer(modifier = Modifier.padding(start = 6.dp))
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerLow,
                                modifier = Modifier.size(48.dp),
                            ) {
                                val model = activeItem.uri.ifBlank { activeItem.path }.takeIf { it.isNotBlank() }
                                if (model != null) {
                                    AsyncImage(
                                        model = model,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeItem.title,
                                    style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = activeItem.artist ?: activeItem.album ?: "Lumio Music",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = onPlayPrevious,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = LumioTheme.colors.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }

                                IconButton(
                                    onClick = onTogglePlayPause,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LumioTheme.colors.primary,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = LumioTheme.colors.onPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onPlayNext,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next",
                                        tint = LumioTheme.colors.onSurface,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        // Interactive Scrubber Bar
                        if (duration > Duration.ZERO) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val durationMs = duration.inWholeMilliseconds.toFloat()
                            val currentPosMs = currentPosition.inWholeMilliseconds.toFloat()

                            var isScrubbing by remember { mutableStateOf(false) }
                            var scrubPosMs by remember { mutableFloatStateOf(currentPosMs) }

                            val displayPosMs = if (isScrubbing) scrubPosMs else currentPosMs

                            LumioThinSlider(
                                value = displayPosMs.coerceIn(0f, durationMs),
                                onValueChange = { pos ->
                                    isScrubbing = true
                                    scrubPosMs = pos
                                },
                                onValueChangeFinished = {
                                    onSeekTo(scrubPosMs.toLong().milliseconds)
                                    isScrubbing = false
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                                activeTrackColor = LumioTheme.colors.primary,
                                inactiveTrackColor = LumioTheme.colors.surfaceContainerLowest.copy(alpha = 0.5f),
                                thumbColor = LumioTheme.colors.primary,
                                trackHeight = 3.dp,
                                thumbNormalRadius = 5.dp,
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = TimeFormatter.formatDuration(displayPosMs.toLong()),
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                                val remainingMs = (durationMs - displayPosMs).toLong().coerceAtLeast(0L)
                                Text(
                                    text = "-${TimeFormatter.formatDuration(remainingMs)}",
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Up Next Sub-header with Edit/Done Toggle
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
                        text = "•  ${queue.size} track${if (queue.size != 1) "s" else ""}",
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.primary,
                    )
                }

                if (onMoveQueueItem != null || onRemoveQueueItem != null) {
                    TextButton(
                        onClick = { isReorderMode = !isReorderMode },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = if (isReorderMode) "Done" else "Edit",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isReorderMode) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        )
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
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .nestedScroll(nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(queue, key = { index, item -> "${item.id}_$index" }) { realIndex, item ->
                        val isCurrentPlaying = realIndex == currentIndex
                        val isPlayed = realIndex < currentIndex
                        val rowAlpha = if (isPlayed && !isCurrentPlaying) 0.60f else 1.0f

                        val activeGradient = Brush.horizontalGradient(
                            colors = listOf(
                                activePalette.dominantColor.copy(alpha = 0.35f),
                                activePalette.secondaryColor.copy(alpha = 0.20f),
                                LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.60f),
                            ),
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onTrackSelect(realIndex)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrentPlaying) Color.Transparent else Color.Transparent,
                            border = if (isCurrentPlaying) {
                                BorderStroke(1.dp, activePalette.dominantColor.copy(alpha = 0.7f))
                            } else null,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isCurrentPlaying) Modifier.background(activeGradient)
                                        else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = LumioTheme.colors.surfaceContainerHighest,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        val model = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
                                        if (model != null) {
                                            AsyncImage(
                                                model = model,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (item.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = LumioTheme.colors.primary.copy(alpha = 0.8f),
                                                modifier = Modifier.size(20.dp),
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
                                            color = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurface.copy(alpha = rowAlpha),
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

                                if (isReorderMode && (onMoveQueueItem != null || onRemoveQueueItem != null)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 4.dp),
                                    ) {
                                        if (onMoveQueueItem != null) {
                                            if (realIndex > 0) {
                                                IconButton(
                                                    onClick = { onMoveQueueItem(realIndex, realIndex - 1) },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Move Up",
                                                        tint = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.size(28.dp))
                                            }
                                            if (realIndex < queue.lastIndex) {
                                                IconButton(
                                                    onClick = { onMoveQueueItem(realIndex, realIndex + 1) },
                                                    modifier = Modifier.size(28.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowDown,
                                                        contentDescription = "Move Down",
                                                        tint = LumioTheme.colors.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.size(28.dp))
                                            }
                                        }
                                        if (onRemoveQueueItem != null && queue.size > 1) {
                                            IconButton(
                                                onClick = { onRemoveQueueItem(realIndex) },
                                                modifier = Modifier.size(28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove from Queue",
                                                    tint = LumioTheme.colors.error.copy(alpha = 0.85f),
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
        }
    }
}
