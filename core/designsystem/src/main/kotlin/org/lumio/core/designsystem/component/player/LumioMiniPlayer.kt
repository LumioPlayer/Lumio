package org.lumio.core.designsystem.component.player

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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.collectAsState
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
                .height(if (hasBottomBar) 64.dp else 52.dp)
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
private fun CapsulePerimeterProgress(
    progress: Float,
    cornerRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    Canvas(modifier = modifier) {
        val rPx = with(density) { cornerRadius.toPx() }
        val strokePx = with(density) { 1.75.dp.toPx() }
        val halfStroke = strokePx / 2f
        val w = size.width - strokePx
        val h = size.height - strokePx
        if (w <= 0f || h <= 0f) return@Canvas

        val composePath = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(
                RoundRect(
                    left = halfStroke,
                    top = halfStroke,
                    right = halfStroke + w,
                    bottom = halfStroke + h,
                    radiusX = rPx,
                    radiusY = rPx,
                )
            )
        }

        drawPath(
            path = composePath,
            color = Color.White.copy(alpha = 0.16f),
            style = Stroke(width = strokePx),
        )

        val currentProgress = progress.coerceIn(0f, 1f)
        if (currentProgress > 0f) {
            val androidPath = composePath.asAndroidPath()
            val measure = android.graphics.PathMeasure(androidPath, false)
            val length = measure.length
            val dst = android.graphics.Path()
            measure.getSegment(0f, length * currentProgress, dst, true)
            drawPath(
                path = dst.asComposePath(),
                color = Color.White,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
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
    val currentProgress = if (isScrubbing) scrubFraction else progressProvider().coerceIn(0f, 1f)

    if (!hasBottomBar) {
        val capsuleShape = RoundedCornerShape(26.dp)
        val density = androidx.compose.ui.platform.LocalDensity.current
        val uri = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(capsuleShape),
        ) {
            if (uri != null) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .blur(18.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(LumioTheme.colors.surfaceContainerHigh),
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Black.copy(0.72f),
                                Color.Black.copy(0.55f),
                                Color.Black.copy(0.70f),
                            )
                        )
                    ),
            )

            CapsulePerimeterProgress(
                progress = currentProgress,
                cornerRadius = 26.dp,
                modifier = Modifier.matchParentSize(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .graphicsLayer {
                            translationX = expansionFraction * with(density) { 56.dp.toPx() }
                            scaleX = 1f + expansionFraction * 0.35f
                            scaleY = 1f + expansionFraction * 0.35f
                        }
                        .clip(CircleShape),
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

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            translationY = expansionFraction * with(density) { 18.dp.toPx() }
                            alpha = (1f - expansionFraction * 1.8f).coerceIn(0f, 1f)
                        },
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = item.title,
                        style = LumioTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subtitle: String = when {
                        !item.artist.isNullOrBlank() -> item.artist!!
                        !item.album.isNullOrBlank() -> item.album!!
                        item.formattedResolution != null -> "Video • ${item.formattedResolution}"
                        item.folderName.isNotBlank() -> item.folderName
                        else -> if (item.isAudio) "Audio Track" else "Video"
                    }
                    Text(
                        text = subtitle,
                        style = LumioTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier
                        .size(36.dp)
                        .graphicsLayer {
                            translationX = -expansionFraction * with(density) { 48.dp.toPx() }
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                ) {
                    PlayPauseMorphIcon(
                        isPlaying = isPlaying,
                        tint = Color.White,
                        iconSize = 20.dp,
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier.fillMaxWidth(),
        ) {
        if (hasBottomBar) {
            // Subtle top hairline divider only when docked on bottom bar
            androidx.compose.material3.HorizontalDivider(
                thickness = 0.5.dp,
                color = LumioTheme.colors.outlineVariant,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }

            // Main Content Row (Height 62dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(start = 8.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val uri = item.uri.ifBlank { item.path }.takeIf { it.isNotBlank() }

                // Thumbnail: 48x48 square for audio, 54x36 for video
                if (item.isAudio) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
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
                            .width(54.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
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

                Spacer(modifier = Modifier.width(12.dp))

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
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Controls Row: [ Previous ] [ Play/Pause Hero 40dp ] [ Next ]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (onPreviousClick != null) {
                        IconButton(
                            onClick = onPreviousClick,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "Previous Track",
                                tint = LumioTheme.colors.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Play/Pause Action Hero Button
                    IconButton(
                        onClick = onPlayPauseClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.primary),
                    ) {
                        PlayPauseMorphIcon(
                            isPlaying = isPlaying,
                            tint = LumioTheme.colors.onPrimary,
                            iconSize = 22.dp,
                        )
                    }

                    // Next Track Action
                    if (onNextClick != null) {
                        IconButton(
                            onClick = onNextClick,
                            modifier = Modifier.size(36.dp),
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

            // YouTube Music Signature: Flush 2.5dp Hairline Progress Bar along the bottom edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isScrubbing) 4.dp else 2.5.dp)
                    .align(Alignment.BottomCenter)
                    .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(currentProgress)
                        .fillMaxHeight()
                        .background(LumioTheme.colors.primary),
                )
            }

            // Interactive scrubber hit area at bottom edge (height 14dp)
            if (onSeekProgress != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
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
}
