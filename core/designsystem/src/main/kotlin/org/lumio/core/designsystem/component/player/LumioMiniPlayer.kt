package org.lumio.core.designsystem.component.player

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Videocam
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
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
    positionStream: StateFlow<Duration>? = null,
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeek: ((Duration) -> Unit)? = null,
    enableContainer: Boolean = true,
    hasBottomBar: Boolean = true,
    expansionFraction: Float = 0f,
) {
    if (mediaItem == null) return

    val livePosition by positionStream?.collectAsState() ?: remember { mutableStateOf(positionProvider()) }

    val progressProvider = {
        val dur = durationProvider()
        val pos = if (positionStream != null) livePosition else positionProvider()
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
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
        enableContainer = enableContainer,
        hasBottomBar = hasBottomBar,
        expansionFraction = expansionFraction,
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
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeek: ((Duration) -> Unit)? = null,
    enableContainer: Boolean = true,
    hasBottomBar: Boolean = true,
    expansionFraction: Float = 0f,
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
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
        enableContainer = enableContainer,
        hasBottomBar = hasBottomBar,
        expansionFraction = expansionFraction,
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
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeekProgress: ((Float) -> Unit)? = null,
    enableContainer: Boolean = true,
    hasBottomBar: Boolean = true,
    expansionFraction: Float = 0f,
) {
    if (mediaItem == null) return

    LumioMiniPlayerLayout(
        item = mediaItem,
        isPlaying = isPlaying,
        progressProvider = { progress },
        onPlayPauseClick = onPlayPauseClick,
        onClick = onClick,
        modifier = modifier,
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onDismissClick = onDismissClick,
        onQueueClick = onQueueClick,
        onSeekProgress = onSeekProgress,
        enableContainer = enableContainer,
        hasBottomBar = hasBottomBar,
        expansionFraction = expansionFraction,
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
    onPreviousClick: (() -> Unit)? = null,
    onNextClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    onQueueClick: (() -> Unit)? = null,
    onSeekProgress: ((Float) -> Unit)? = null,
    enableContainer: Boolean = true,
    hasBottomBar: Boolean = true,
    expansionFraction: Float = 0f,
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "miniPlayerScale",
    )

    if (enableContainer) {
        val cardShape = RoundedCornerShape(0.dp)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    alpha = (1f - (kotlin.math.abs(offsetX.value) / 380f)).coerceIn(0.15f, 1f)
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            if (totalDragY < -30f) {
                                onClick()
                                coroutineScope.launch {
                                    offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                                    offsetX.snapTo(0f)
                                }
                            } else if (kotlin.math.abs(offsetX.value) > 110f) {
                                val target = if (offsetX.value > 0) 600f else -600f
                                coroutineScope.launch {
                                    offsetX.animateTo(target, tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                                    onDismissClick?.invoke()
                                    offsetX.snapTo(0f)
                                    offsetY.snapTo(0f)
                                }
                            } else {
                                coroutineScope.launch {
                                    offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                                    offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                                }
                            }
                            totalDragY = 0f
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                                offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                            }
                            totalDragY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            coroutineScope.launch {
                                offsetX.snapTo(offsetX.value + dragAmount.x)
                            }
                            totalDragY += dragAmount.y
                            if (totalDragY < 0f) {
                                coroutineScope.launch {
                                    offsetY.snapTo((totalDragY * 0.35f).coerceAtLeast(-40f))
                                }
                            }
                        },
                    )
                },
            shape = cardShape,
            color = LumioTheme.colors.surfaceContainerLow,
            border = null,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape),
            ) {
                LumioMiniPlayerContent(
                    item = item,
                    isPlaying = isPlaying,
                    progressProvider = progressProvider,
                    onPlayPauseClick = onPlayPauseClick,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                    onQueueClick = onQueueClick,
                    onSeekProgress = onSeekProgress,
                    hasBottomBar = hasBottomBar,
                    expansionFraction = expansionFraction,
                )
            }
        }
    } else {
        // Embedded mode (inside ExpandableAudioPlayerSheet):
        // Outer ExpandableAudioPlayerSheet controls dismiss and surface geometry so the entire card moves together!
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(64.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            LumioMiniPlayerContent(
                item = item,
                isPlaying = isPlaying,
                progressProvider = progressProvider,
                onPlayPauseClick = onPlayPauseClick,
                onPreviousClick = onPreviousClick,
                onNextClick = onNextClick,
                onQueueClick = onQueueClick,
                onSeekProgress = onSeekProgress,
                hasBottomBar = hasBottomBar,
                expansionFraction = expansionFraction,
            )
        }
    }
}

@Composable
private fun LumioMiniPlayerContent(
    item: MediaItem,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: (() -> Unit)?,
    onNextClick: (() -> Unit)?,
    onQueueClick: (() -> Unit)?,
    onSeekProgress: ((Float) -> Unit)?,
    modifier: Modifier = Modifier,
    hasBottomBar: Boolean = true,
    expansionFraction: Float = 0f,
) {
    val haptic = LocalHapticFeedback.current
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val uri = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }
    val isDark = LumioTheme.colors.background.luminance() < 0.5f
    val scrimColor = if (isDark) Color(0xFF050505).copy(alpha = 0.65f) else Color(0xFFFFFFFF).copy(alpha = 0.75f)

    val isBlurSupported = remember(context) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) {
            false
        } else {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            am?.isLowRamDevice != true
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        // Cover art glass blur background for docked mode
        if (isBlurSupported && uri != null) {
            val blurRequest = remember(uri) {
                ImageRequest.Builder(context)
                    .data(uri)
                    .size(48, 48)
                    .allowHardware(true)
                    .build()
            }
            AsyncImage(
                model = blurRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(20.dp),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(scrimColor),
            )
        } else if (!isBlurSupported) {
            val fallbackBg = if (isDark) {
                Color(0xFF121216).copy(alpha = 0.92f)
            } else {
                Color(0xFFF5F5F7).copy(alpha = 0.92f)
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fallbackBg),
            )
        }

        // Main Content Row (Height 64dp with vertical breathing padding)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Thumbnail: 40x40 with RoundedCornerShape(4.dp)
            if (item.isAudio) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaArtworkPlaceholder(
                        mediaItem = item,
                        modifier = Modifier.fillMaxSize(),
                        isCompact = true,
                    )
                    if (uri != null) {
                        AsyncImage(
                            model = uri,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            } else {
                var videoImageLoaded by remember(uri) { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(LumioTheme.colors.surfaceContainerLow),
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
                            tint = LumioTheme.colors.primary.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Title & Artist Metadata
            AnimatedContent(
                targetState = item,
                transitionSpec = {
                    (slideInHorizontally(
                        initialOffsetX = { (it * 0.35f).toInt() },
                        animationSpec = tween(240, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)),
                    ) + fadeIn(tween(200)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { -(it * 0.35f).toInt() },
                                animationSpec = tween(200, easing = FastOutLinearInEasing),
                            ) + fadeOut(tween(160)),
                        )
                },
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
                label = "miniPlayerMetadata",
            ) { currentItem ->
                Column(
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = currentItem.title,
                        style = LumioTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subtitle: String = when {
                        !currentItem.artist.isNullOrBlank() -> currentItem.artist!!
                        !currentItem.album.isNullOrBlank() -> currentItem.album!!
                        currentItem.formattedResolution != null -> "Video • ${currentItem.formattedResolution}"
                        currentItem.folderName.isNotBlank() -> currentItem.folderName
                        else -> if (currentItem.isAudio) "Audio Track" else "Video"
                    }
                    Text(
                        text = subtitle,
                        style = LumioTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Controls Row: [ Previous 48dp ] [ Play/Pause Hero 48dp ] [ Next 48dp ]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (onPreviousClick != null) {
                    IconButton(
                        onClick = onPreviousClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (uri != null) {
                                LumioTheme.colors.onSurface.copy(alpha = 0.16f)
                            } else {
                                LumioTheme.colors.primary
                            },
                        ),
                ) {
                    PlayPauseMorphIcon(
                        isPlaying = isPlaying,
                        tint = if (uri != null) {
                            LumioTheme.colors.onSurface
                        } else {
                            LumioTheme.colors.onPrimary
                        },
                        iconSize = 22.dp,
                    )
                }

                if (onNextClick != null) {
                    IconButton(
                        onClick = onNextClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // Flush Hairline Progress Bar along the bottom edge
        MiniPlayerHairlineProgressBar(
            progressProvider = progressProvider,
            isScrubbing = isScrubbing,
            scrubFraction = scrubFraction,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Interactive scrubber hit area at bottom edge (height 16dp)
        if (onSeekProgress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .align(Alignment.BottomCenter)
                    .pointerInput(onSeekProgress) {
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
                    },
            )
        }
    }
}

@Composable
private fun MiniPlayerHairlineProgressBar(
    progressProvider: () -> Float,
    isScrubbing: Boolean,
    scrubFraction: Float,
    modifier: Modifier = Modifier,
) {
    val trackColor = LumioTheme.colors.outlineVariant.copy(alpha = 0.25f)
    val progressColor = LumioTheme.colors.primary
    val barHeight = if (isScrubbing) 3.dp else 2.dp

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight),
    ) {
        val progress = if (isScrubbing) {
            scrubFraction.coerceIn(0f, 1f)
        } else {
            progressProvider().coerceIn(0f, 1f)
        }

        drawRect(
            color = trackColor,
            size = size,
        )

        if (progress > 0f) {
            drawRect(
                color = progressColor,
                size = Size(
                    width = size.width * progress,
                    height = size.height,
                ),
            )
        }
    }
}
