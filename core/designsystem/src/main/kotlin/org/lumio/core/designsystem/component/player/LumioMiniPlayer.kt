package org.lumio.core.designsystem.component.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LumioMiniPlayer(
    mediaItem: MediaItem?,
    isPlaying: Boolean,
    positionProvider: () -> Duration,
    durationProvider: () -> Duration,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeek: ((Duration) -> Unit)? = null,
) {
    if (mediaItem == null || !mediaItem.isAudio) return

    val progressProvider = {
        val dur = durationProvider()
        val pos = positionProvider()
        if (dur > Duration.ZERO) {
            (pos.inWholeMilliseconds.toFloat() / dur.inWholeMilliseconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
    }

    val onSeekProgress: ((Float) -> Unit)? = if (onSeek != null) {
        { fraction ->
            val dur = durationProvider()
            if (dur > Duration.ZERO) {
                val targetMs = (dur.inWholeMilliseconds * fraction).toLong()
                onSeek(targetMs.milliseconds)
            }
        }
    } else null

    LumioMiniPlayerLayout(
        item = mediaItem,
        isPlaying = isPlaying,
        progressProvider = progressProvider,
        onPlayPauseClick = onPlayPauseClick,
        onClick = onClick,
        modifier = modifier,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
    )
}

@Composable
fun LumioMiniPlayer(
    mediaItem: MediaItem?,
    isPlaying: Boolean,
    position: Duration,
    duration: Duration,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeek: ((Duration) -> Unit)? = null,
) {
    if (mediaItem == null) return

    val progress = if (duration > Duration.ZERO) {
        (position.inWholeMilliseconds.toFloat() / duration.inWholeMilliseconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val onSeekProgress: ((Float) -> Unit)? = if (onSeek != null) {
        { fraction ->
            if (duration > Duration.ZERO) {
                val targetMs = (duration.inWholeMilliseconds * fraction).toLong()
                onSeek(targetMs.milliseconds)
            }
        }
    } else null

    LumioMiniPlayerLayout(
        item = mediaItem,
        isPlaying = isPlaying,
        progressProvider = { progress },
        onPlayPauseClick = onPlayPauseClick,
        onClick = onClick,
        modifier = modifier,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
    )
}

@Composable
fun LumioMiniPlayer(
    mediaItem: MediaItem?,
    isPlaying: Boolean,
    progress: Float,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeekProgress: ((Float) -> Unit)? = null,
) {
    if (mediaItem == null) return

    LumioMiniPlayerLayout(
        item = mediaItem,
        isPlaying = isPlaying,
        progressProvider = { progress },
        onPlayPauseClick = onPlayPauseClick,
        onClick = onClick,
        modifier = modifier,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
    )
}

@Composable
private fun LumioMiniPlayerLayout(
    item: MediaItem,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onPlayPauseClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeekProgress: ((Float) -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .graphicsLayer {
                alpha = (1f - (kotlin.math.abs(offsetX.value) / 380f)).coerceIn(0.15f, 1f)
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        if (totalDragY < -40f) {
                            coroutineScope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                            onClick()
                        } else if (kotlin.math.abs(offsetX.value) > 110f) {
                            val target = if (offsetX.value > 0) 600f else -600f
                            coroutineScope.launch {
                                offsetX.animateTo(target, tween(180))
                                onDismissClick?.invoke()
                                offsetX.snapTo(0f)
                            }
                        } else {
                            coroutineScope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                        }
                        totalDragY = 0f
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring())
                        }
                        totalDragY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                        }
                        totalDragY += dragAmount.y
                    },
                )
            }
            .clickable(onClick = onClick),
        color = LumioTheme.colors.surfaceContainerHigh,
        tonalElevation = 6.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            androidx.compose.material3.HorizontalDivider(
                color = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f),
                thickness = 0.8.dp,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val uri = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }

                // Differentiated Thumbnail: 48x48 Squircle for Audio, 58x34 16:9 for Video
                if (item.isAudio) {
                    var audioImageLoaded by remember(uri) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumioTheme.colors.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uri != null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                onSuccess = { audioImageLoaded = true },
                                onError = { audioImageLoaded = false },
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        if (!audioImageLoaded) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                } else {
                    var videoImageLoaded by remember(uri) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .width(58.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(LumioTheme.colors.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uri != null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                onSuccess = { videoImageLoaded = true },
                                onError = { videoImageLoaded = false },
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        if (!videoImageLoaded) {
                            Icon(
                                imageVector = Icons.Default.Videocam,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Title & Artist/Metadata
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = item.title,
                        style = LumioTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle: String = when {
                        !item.artist.isNullOrBlank() -> item.artist!!
                        !item.album.isNullOrBlank() -> item.album!!
                        item.formattedResolution != null -> "Video • ${item.formattedResolution}"
                        item.folderName.isNotBlank() -> item.folderName
                        else -> if (item.isAudio) "Audio Track" else "Video"
                    }
                    Text(
                        text = subtitle,
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Play/Pause Action
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(LumioTheme.colors.primary),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = LumioTheme.colors.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                // Next Track Action (for Audio)
                if (item.isAudio && onNextClick != null) {
                    IconButton(
                        onClick = onNextClick,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Queue Action (independent, accessible)
                if (onQueueClick != null) {
                    IconButton(
                        onClick = onQueueClick,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Open Queue",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Dedicated Dismiss / Close Action
                if (onDismissClick != null) {
                    IconButton(
                        onClick = onDismissClick,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close player",
                            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Interactive Accent Scrubber Bar
            var isScrubbing by remember { mutableStateOf(false) }
            var scrubFraction by remember { mutableFloatStateOf(0f) }
            val currentProgress = if (isScrubbing) scrubFraction else progressProvider().coerceIn(0f, 1f)
            val haptic = LocalHapticFeedback.current

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .then(
                        if (onSeekProgress != null) {
                            Modifier.pointerInput(onSeekProgress) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    isScrubbing = true
                                    scrubFraction = (down.position.x / size.width).coerceIn(0f, 1f)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                                    val pointerId = down.id
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) {
                                            onSeekProgress(scrubFraction)
                                            isScrubbing = false
                                            break
                                        }
                                        change.consume()
                                        scrubFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                    }
                                }
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.BottomCenter,
            ) {
                // Background Track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isScrubbing) 4.dp else 2.5.dp)
                        .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.4f))
                ) {
                    // Filled Progress Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(currentProgress)
                            .fillMaxHeight()
                            .background(LumioTheme.colors.primary)
                    )
                }
            }
        }
    }
}
