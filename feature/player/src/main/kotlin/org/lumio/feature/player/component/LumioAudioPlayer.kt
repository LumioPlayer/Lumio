package org.lumio.feature.player.component

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import org.lumio.core.designsystem.component.player.PlayPauseMorphIcon
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.RepeatMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

enum class InlineQuickTool {
    NONE,
    SPEED,
    SLEEP_TIMER,
}

/**
 * Lumio Music Player Screen.
 * Polished, elegant, and native Android music playback experience.
 *
 * Features:
 * - Perfectly balanced layout hierarchy: Volume slider is naturally visible without scrolling
 * - Slender, elegant 3dp progress and volume sliders with comfortable touch targets
 * - Real-time system media volume control synchronized with hardware buttons
 * - Compact, lightweight Up Next preview bar
 * - Coordinated artwork & track metadata transitions
 * - Action-oriented top-right menu with working Equalizer
 * - Centered brand mark
 */
@Composable
fun LumioAudioPlayer(
    uiState: PlayerUiState,
    onBackClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeekTo: (Duration) -> Unit,
    onToggleFavorite: () -> Unit,
    onShowSheet: (ActiveSheet) -> Unit,
    onSetVolume: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    enableBackHandler: Boolean = true,
    onDragDown: ((Float) -> Unit)? = null,
    onDragDownEnd: ((Float) -> Unit)? = null,
    onDragDownCancel: (() -> Unit)? = null,
    positionStream: StateFlow<Duration>? = null,
    positionProvider: () -> Duration = { uiState.currentPosition },
    onSetSpeed: (Float) -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val item = uiState.mediaItem
    val queue = uiState.queue
    val currentIndex = uiState.currentIndex

    val nextItem: MediaItem? = if (queue.isNotEmpty() && currentIndex + 1 < queue.size) {
        queue[currentIndex + 1]
    } else if (queue.isNotEmpty() && queue.size > 1 && uiState.repeatMode == RepeatMode.ALL) {
        queue[0]
    } else null

    var showActionMenu by remember { mutableStateOf(false) }

    val artUri = item?.uri?.ifBlank { item.path } ?: ""
    val palette = rememberArtworkPalette(artUri)

    val animatedDominant by animateColorAsState(
        targetValue = palette.dominantColor,
        animationSpec = tween(700),
        label = "dominantColorAnim",
    )
    val animatedSecondary by animateColorAsState(
        targetValue = palette.secondaryColor,
        animationSpec = tween(700),
        label = "secondaryColorAnim",
    )

    var isVolumeVisible by remember { mutableStateOf(false) }
    var isDraggingVolume by remember { mutableStateOf(false) }
    var localVolume by remember { mutableFloatStateOf(uiState.systemVolume) }
    var volumeTouchKey by remember { mutableLongStateOf(0L) }

    LaunchedEffect(uiState.systemVolume) {
        if (!isDraggingVolume) {
            localVolume = uiState.systemVolume
        }
    }

    LaunchedEffect(isVolumeVisible, volumeTouchKey, isDraggingVolume) {
        if (isVolumeVisible && !isDraggingVolume) {
            delay(1500)
            isVolumeVisible = false
        }
    }

    val favoriteScale by animateFloatAsState(
        targetValue = if (uiState.isFavorite) 1.2f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "favoriteScale",
    )

    val playPauseScale by animateFloatAsState(
        targetValue = if (uiState.isPlaying) 1.05f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "playPauseScale",
    )

    val isDark = LumioTheme.colors.background.luminance() < 0.5f
    val backgroundBrush = if (isDark) {
        // Pristine OLED backdrop with a soft, subtle ambient tint at the top app bar
        Brush.verticalGradient(
            0.0f to animatedDominant.copy(alpha = 0.16f),
            0.25f to animatedSecondary.copy(alpha = 0.06f),
            0.55f to Color.Transparent,
            1.0f to Color.Transparent,
        )
    } else {
        // Luminous modern light aesthetic with a soft ambient aura
        Brush.verticalGradient(
            0.0f to animatedDominant.copy(alpha = 0.14f),
            0.30f to animatedSecondary.copy(alpha = 0.05f),
            0.60f to Color.Transparent,
            1.0f to Color.Transparent,
        )
    }

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    val dragOffsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    val collapsePlayer: () -> Unit = {
        onBackClick()
    }

    if (enableBackHandler) {
        BackHandler {
            onBackClick()
        }
    }

    val dragProgress = (dragOffsetY.value / screenHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val cardScale = if (onDragDown != null) 1f else (1f - (dragProgress * 0.12f)).coerceIn(0.85f, 1f)
    val cardAlpha = if (onDragDown != null) 1f else (1f - (dragProgress * 0.40f)).coerceIn(0f, 1f)
    val cornerRadius = if (onDragDown != null) 0.dp else (dragProgress * 32f).dp

    val dragVelocityTracker = remember { VelocityTracker() }
    val dragToCollapseModifier = Modifier.pointerInput(screenHeightPx, onDragDown) {
        detectVerticalDragGestures(
            onDragStart = { dragVelocityTracker.resetTracking() },
            onDragEnd = {
                val velocity = dragVelocityTracker.calculateVelocity().y
                if (onDragDownEnd != null) {
                    onDragDownEnd(velocity)
                } else if (dragOffsetY.value > 100f) {
                    onBackClick()
                } else {
                    coroutineScope.launch {
                        dragOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
            },
            onDragCancel = {
                if (onDragDownCancel != null) {
                    onDragDownCancel()
                } else {
                    coroutineScope.launch {
                        dragOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
            },
            onVerticalDrag = { change, dragAmount ->
                dragVelocityTracker.addPosition(change.uptimeMillis, change.position)
                if (onDragDown != null) {
                    if (dragAmount > 0f) {
                        change.consume()
                        onDragDown(dragAmount)
                    }
                } else if (dragAmount > 0f || dragOffsetY.value > 0f) {
                    change.consume()
                    coroutineScope.launch {
                        dragOffsetY.snapTo((dragOffsetY.value + dragAmount).coerceAtLeast(0f))
                    }
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, if (onDragDown != null) 0 else dragOffsetY.value.roundToInt()) }
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                alpha = cardAlpha
                shape = RoundedCornerShape(cornerRadius)
                clip = cornerRadius > 0.dp
            }
            .background(LumioTheme.colors.background)
            .background(backgroundBrush),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Bar: Collapse Button, Clean Spacious Center, Direct Search & Player Actions Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(dragToCollapseModifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = collapsePlayer) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                ScreencastButton(
                    onClick = {
                        if (uiState.isExternalDisplayConnected) {
                            onShowSheet(ActiveSheet.SCREENCAST)
                        } else {
                            val launched = showGoogleCastDialog(context)
                            if (!launched) {
                                onShowSheet(ActiveSheet.SCREENCAST)
                            }
                        }
                    },
                    isExternalConnected = uiState.isExternalDisplayConnected || uiState.isCastConnected,
                    tint = LumioTheme.colors.onSurface,
                    iconSize = 22.dp,
                    buttonSize = 40.dp,
                )

                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Library",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            val albumArtCard: @Composable (Modifier) -> Unit = { sizeModifier ->
                // 2A. Coordinated Album Art Card with Ambient Glow & Floating Side Volume Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                        .then(dragToCollapseModifier),
                    contentAlignment = Alignment.Center,
                ) {
                    var totalArtworkDragX by remember { mutableFloatStateOf(0f) }
                    var totalArtworkDragY by remember { mutableFloatStateOf(0f) }
                    var dragDirection by remember { mutableStateOf<Int?>(null) }

                    // Artwork Container with Ambient Glow & Gesture Zone
                    Box(
                        modifier = sizeModifier
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = {
                                        totalArtworkDragX = 0f
                                        totalArtworkDragY = 0f
                                        dragDirection = null
                                    },
                                    onDragEnd = {
                                        if (dragDirection == 1) {
                                            if (totalArtworkDragX < -80f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlayNext()
                                            } else if (totalArtworkDragX > 80f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPlayPrevious()
                                            }
                                        } else if (dragDirection == 2) {
                                            isDraggingVolume = false
                                            volumeTouchKey = System.currentTimeMillis()
                                        }
                                        totalArtworkDragX = 0f
                                        totalArtworkDragY = 0f
                                        dragDirection = null
                                    },
                                    onDragCancel = {
                                        if (dragDirection == 2) {
                                            isDraggingVolume = false
                                            volumeTouchKey = System.currentTimeMillis()
                                        }
                                        totalArtworkDragX = 0f
                                        totalArtworkDragY = 0f
                                        dragDirection = null
                                    },
                                    onDrag = { change, dragAmount ->
                                        totalArtworkDragX += dragAmount.x
                                        totalArtworkDragY += dragAmount.y

                                        if (dragDirection == null) {
                                            val absX = kotlin.math.abs(totalArtworkDragX)
                                            val absY = kotlin.math.abs(totalArtworkDragY)
                                            if (absX > 15f || absY > 15f) {
                                                dragDirection = if (absX > absY) 1 else 2
                                                if (dragDirection == 2) {
                                                    isDraggingVolume = true
                                                    isVolumeVisible = true
                                                    localVolume = uiState.systemVolume
                                                    volumeTouchKey = System.currentTimeMillis()
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }

                                        if (dragDirection == 1) {
                                            change.consume()
                                        } else if (dragDirection == 2) {
                                            change.consume()
                                            isVolumeVisible = true
                                            volumeTouchKey = System.currentTimeMillis()
                                            val delta = -dragAmount.y / 200f
                                            val maxVolume = (uiState.volumeBoostLimit / 100f).coerceAtLeast(1.0f)
                                            localVolume = (localVolume + delta).coerceIn(0f, maxVolume)
                                            onSetVolume(localVolume)
                                        }
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        // Ambient radial glow blooming organically behind the artwork
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = 1.35f
                                    scaleY = 1.35f
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            animatedDominant.copy(alpha = 0.45f),
                                            animatedSecondary.copy(alpha = 0.18f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )

                        Card(
                            shape = LumioTheme.customShapes.cardLarge,
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val artScale = (1f - (dragProgress * 0.18f)).coerceIn(0.80f, 1f)
                                    scaleX = artScale
                                    scaleY = artScale
                                }
                                .shadow(
                                    elevation = 12.dp,
                                    shape = LumioTheme.customShapes.cardLarge,
                                    spotColor = animatedDominant.copy(alpha = 0.35f),
                                )
                                .clip(LumioTheme.customShapes.cardLarge),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AnimatedContent(
                                    targetState = item?.id,
                                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                                    label = "artworkTransition",
                                ) { _ ->
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary.copy(alpha = 0.45f),
                                            modifier = Modifier.size(80.dp),
                                        )
                                        if (artUri.isNotBlank()) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(LocalContext.current)
                                                    .data(artUri)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = item?.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }

                                if (uiState.isCastingMedia || uiState.isCastConnected) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 12.dp)
                                            .clip(LumioTheme.customShapes.pill),
                                        color = Color.Black.copy(alpha = 0.75f),
                                        shape = LumioTheme.customShapes.pill,
                                        border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.4f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CastConnected,
                                                contentDescription = null,
                                                tint = LumioTheme.colors.primary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "Playing on ${uiState.castDeviceName ?: "TV"}",
                                                color = Color.White,
                                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            )
                                        }
                                    }
                                }

                                if (item?.isVideo == true) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 12.dp)
                                            .clip(LumioTheme.customShapes.pill)
                                            .clickable { onToggleAudioMode() },
                                        color = Color.Black.copy(alpha = 0.70f),
                                        shape = LumioTheme.customShapes.pill,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Videocam,
                                                contentDescription = "Switch to Video",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Watch Video",
                                                color = Color.White,
                                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Floating Vertical Volume Bar overlay on the right edge
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .height(240.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isVolumeVisible,
                            enter = fadeIn(tween(150)) + slideInHorizontally(tween(150)) { it / 2 },
                            exit = fadeOut(tween(250)) + slideOutHorizontally(tween(250)) { it / 2 },
                        ) {
                            VerticalVolumeProgressBar(
                                volume = if (isDraggingVolume) localVolume else uiState.systemVolume,
                                isMuted = if (isDraggingVolume) (localVolume <= 0.001f) else uiState.isMuted,
                            )
                        }
                    }
                }
            }

            val playerControls: @Composable () -> Unit = {
                // 2B. Coordinated Title & Artist Text
                AnimatedContent(
                    targetState = item?.id,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                    label = "textTransition",
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = item?.title ?: "No Media Playing",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        val subtitle = buildString {
                            item?.artist?.let { append(it) }
                            if (!item?.artist.isNullOrBlank() && !item?.album.isNullOrBlank()) {
                                append(" • ")
                            }
                            item?.album?.let { append(it) }
                        }.ifBlank { "Unknown Artist" }

                        Text(
                            text = subtitle,
                            style = LumioTheme.typography.bodyMedium,
                            color = LumioTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

                        val activeAudioTrack = uiState.tracksState.selectedAudioTrack ?: uiState.tracksState.audioTracks.firstOrNull()
                        val qualityInfo = remember(item, activeAudioTrack) {
                            org.lumio.core.model.playback.AudioQualityResolver.resolve(item, activeAudioTrack)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AudioQualityBadge(
                            qualityInfo = qualityInfo,
                            onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) },
                        )
                    }
                }

                // 2C. Thin, Elegant Progress Bar & Timestamps
                AudioTimelineSection(
                    duration = uiState.duration,
                    chapterFractions = uiState.chapterFractions,
                    onSeekTo = onSeekTo,
                    positionStream = positionStream,
                    positionProvider = positionProvider,
                )

                // 2D. Primary Transport Controls: Previous → Play/Pause → Next
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayPrevious()
                        },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(32.dp))

                    // Hero Play/Pause Circular Button
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .scale(playPauseScale)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.primary)
                            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = LumioTheme.colors.primary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayPauseMorphIcon(
                            isPlaying = uiState.isPlaying,
                            tint = LumioTheme.colors.onPrimary,
                            iconSize = 38.dp,
                        )
                    }

                    Spacer(modifier = Modifier.width(32.dp))

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayNext()
                        },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2E. Secondary Controls & Inline Quick Tools
                var isMoreExpanded by remember { mutableStateOf(false) }
                var activeInlineTool by remember { mutableStateOf(InlineQuickTool.NONE) }

                val moreRotation by animateFloatAsState(
                    targetValue = if (isMoreExpanded) -90f else 0f,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "moreRotation",
                )
                val expansionProgress by animateFloatAsState(
                    targetValue = if (isMoreExpanded) 1f else 0f,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "expansionProgress",
                )
                val buttonSize by animateDpAsState(
                    targetValue = if (isMoreExpanded) 34.dp else 40.dp,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "buttonSize",
                )
                val iconSize by animateDpAsState(
                    targetValue = if (isMoreExpanded) 20.dp else 22.dp,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    label = "iconSize",
                )

                AnimatedContent(
                    targetState = activeInlineTool,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "inlineQuickToolAnim",
                ) { currentTool ->
                    when (currentTool) {
                        InlineQuickTool.NONE -> {
                            Layout(
                                content = {
                                    // 0: Favorite
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleFavorite()
                                        },
                                        modifier = Modifier.size(buttonSize),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = if (uiState.isFavorite) "Favorited" else "Favorite",
                                            tint = if (uiState.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(iconSize)
                                                .scale(favoriteScale),
                                        )
                                    }

                                    // 1: Lyrics
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onShowSheet(ActiveSheet.LYRICS)
                                        },
                                        modifier = Modifier.size(buttonSize),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lyrics,
                                            contentDescription = "Lyrics",
                                            tint = if (uiState.lyrics != null) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 2: Repeat
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleRepeat()
                                        },
                                        modifier = Modifier.size(buttonSize),
                                    ) {
                                        val repeatIcon = if (uiState.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                                        val repeatTint = if (uiState.repeatMode != RepeatMode.OFF) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant
                                        Icon(
                                            imageVector = repeatIcon,
                                            contentDescription = "Repeat Mode: ${uiState.repeatMode}",
                                            tint = repeatTint,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 3: Shuffle
                                    IconButton(
                                        onClick = {
                                            if (isMoreExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onToggleShuffle()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .graphicsLayer { alpha = expansionProgress },
                                        enabled = isMoreExpanded,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shuffle,
                                            contentDescription = "Shuffle",
                                            tint = if (uiState.isShuffleEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 4: Speed
                                    IconButton(
                                        onClick = {
                                            if (isMoreExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                activeInlineTool = InlineQuickTool.SPEED
                                            }
                                        },
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .graphicsLayer { alpha = expansionProgress },
                                        enabled = isMoreExpanded,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = "Playback Speed",
                                            tint = if (uiState.playbackSpeed != 1.0f) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 5: Sleep Timer
                                    IconButton(
                                        onClick = {
                                            if (isMoreExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                activeInlineTool = InlineQuickTool.SLEEP_TIMER
                                            }
                                        },
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .graphicsLayer { alpha = expansionProgress },
                                        enabled = isMoreExpanded,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = "Sleep Timer",
                                            tint = if (uiState.sleepTimerRemainingMinutes != null) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 6: Equalizer
                                    IconButton(
                                        onClick = {
                                            if (isMoreExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onShowSheet(ActiveSheet.EQUALIZER)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .graphicsLayer { alpha = expansionProgress },
                                        enabled = isMoreExpanded,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = "Equalizer",
                                            tint = if (uiState.equalizerState.isEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 7: Audio Output
                                    IconButton(
                                        onClick = {
                                            if (isMoreExpanded) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onShowSheet(ActiveSheet.AUDIO_OUTPUT)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .graphicsLayer { alpha = expansionProgress },
                                        enabled = isMoreExpanded,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Headphones,
                                            contentDescription = "Audio Output",
                                            tint = LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(iconSize),
                                        )
                                    }

                                    // 8: More (Three Dots)
                                    @OptIn(ExperimentalFoundationApi::class)
                                    Box(
                                        modifier = Modifier
                                            .size(buttonSize)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    isMoreExpanded = !isMoreExpanded
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showActionMenu = true
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "More Options",
                                            tint = if (isMoreExpanded) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(iconSize)
                                                .graphicsLayer { rotationZ = moreRotation },
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { measurables, constraints ->
                                val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
                                val placeables = measurables.map { it.measure(childConstraints) }
                                val totalWidth = constraints.maxWidth
                                val totalHeight = placeables.maxOfOrNull { it.height } ?: 48.dp.roundToPx()

                                val collapsedPad = 36.dp.roundToPx()
                                val expandedPad = 12.dp.roundToPx()

                                val itemWidth = placeables.firstOrNull()?.width ?: 40.dp.roundToPx()
                                val collapsedSpan = (totalWidth - 2 * collapsedPad - itemWidth).coerceAtLeast(0)
                                val collapsedStep = collapsedSpan / 3f

                                val collapsedPositions = FloatArray(9)
                                collapsedPositions[0] = collapsedPad.toFloat()
                                collapsedPositions[1] = collapsedPad + collapsedStep * 1f
                                collapsedPositions[2] = collapsedPad + collapsedStep * 2f
                                val moreCollapsedX = collapsedPad + collapsedStep * 3f
                                collapsedPositions[8] = moreCollapsedX
                                for (i in 3..7) {
                                    collapsedPositions[i] = moreCollapsedX
                                }

                                val expandedSpan = (totalWidth - 2 * expandedPad - itemWidth).coerceAtLeast(0)
                                val expandedStep = expandedSpan / 8f
                                val expandedPositions = FloatArray(9) { i ->
                                    expandedPad + expandedStep * i
                                }

                                layout(totalWidth, totalHeight) {
                                    val p = expansionProgress.coerceIn(0f, 1f)
                                    placeables.forEachIndexed { index, placeable ->
                                        val startX = collapsedPositions[index]
                                        val endX = expandedPositions[index]
                                        val x = (startX + (endX - startX) * p).roundToInt()
                                        val y = (totalHeight - placeable.height) / 2
                                        placeable.placeRelative(x, y)
                                    }
                                }
                            }
                        }
                        InlineQuickTool.SPEED -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LumioTheme.colors.primary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.2fx", uiState.playbackSpeed),
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.primary,
                                        )
                                    }
                                }

                                val speedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    speedPresets.forEach { speed ->
                                        val isSelected = kotlin.math.abs(uiState.playbackSpeed - speed) < 0.05f
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSetSpeed(speed)
                                            },
                                            shape = CircleShape,
                                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                            modifier = Modifier.height(30.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = "${speed}x",
                                                    style = LumioTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeInlineTool = InlineQuickTool.NONE
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        InlineQuickTool.SLEEP_TIMER -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (uiState.sleepTimerRemainingMinutes != null) LumioTheme.colors.primary.copy(alpha = 0.16f) else LumioTheme.colors.surfaceContainerHighest,
                                    border = if (uiState.sleepTimerRemainingMinutes != null) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)) else null,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = if (uiState.sleepTimerRemainingMinutes != null) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = uiState.sleepTimerRemainingMinutes?.let { "${it}m" } ?: "Off",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (uiState.sleepTimerRemainingMinutes != null) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }

                                val timerPresets = listOf(null to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m")
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    timerPresets.forEach { (minutes, label) ->
                                        val isSelected = uiState.sleepTimerRemainingMinutes == minutes
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSetSleepTimer(minutes)
                                            },
                                            shape = CircleShape,
                                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                                            modifier = Modifier.height(30.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = label,
                                                    style = LumioTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeInlineTool = InlineQuickTool.NONE
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            val upNextPill: @Composable () -> Unit = {
                // 3. Minimal, Clean Floating "Up Next" Capsule Pill (Clean, uncluttered, elegant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = { onShowSheet(ActiveSheet.QUEUE) },
                        shape = CircleShape,
                        color = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
                        shadowElevation = 3.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = "Queue",
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )

                            val nextTitle = nextItem?.title ?: if (queue.isNotEmpty()) "${queue.size} in queue" else "Queue"
                            Text(
                                text = if (nextItem != null) "Next: $nextTitle" else nextTitle,
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 220.dp),
                            )

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(10.dp),
                            )
                        }
                    }
                }
            }

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        albumArtCard(
                            Modifier
                                .fillMaxWidth(0.88f)
                                .widthIn(max = 380.dp)
                                .aspectRatio(1f),
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    val rightScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .verticalScroll(rightScrollState, enabled = !isDraggingVolume),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))
                        playerControls()
                        upNextPill()
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState, enabled = !isDraggingVolume),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(modifier = Modifier.height(14.dp))
                    albumArtCard(
                        Modifier
                            .fillMaxWidth(0.85f)
                            .widthIn(max = 330.dp)
                            .aspectRatio(1f),
                    )
                    playerControls()
                    Spacer(modifier = Modifier.height(12.dp))
                }

                upNextPill()
            }
        }

        if (showActionMenu) {
            AudioActionBottomSheet(
                uiState = uiState,
                onShowSheet = { sheet ->
                    showActionMenu = false
                    onShowSheet(sheet)
                },
                onToggleFavorite = onToggleFavorite,
                onDismiss = { showActionMenu = false },
            )
        }
    }
}

@Composable
private fun VerticalVolumeProgressBar(
    volume: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    val effectiveVolume = if (isMuted) 0f else volume.coerceIn(0f, 2f)
    val animatedProgress by animateFloatAsState(
        targetValue = if (effectiveVolume <= 1.0f) effectiveVolume else (1.0f + (effectiveVolume - 1.0f) * 0.5f),
        animationSpec = tween(60),
        label = "volumeProgressAnim",
    )

    val isBoost = effectiveVolume > 1.001f
    val volumeColor = when {
        isMuted -> LumioTheme.colors.error
        effectiveVolume > 1.4f -> Color(0xFFFF5252) // Vivid Red for high boost
        effectiveVolume > 1.001f -> Color(0xFFFFB300) // Amber for boost
        else -> LumioTheme.colors.primary
    }

    val isDark = LumioTheme.colors.background.luminance() < 0.5f
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        // Discrete Numerical Volume Indicator Pill
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isDark) Color.Black.copy(alpha = 0.85f) else LumioTheme.colors.surfaceContainerHighest,
            border = BorderStroke(0.8.dp, volumeColor.copy(alpha = 0.6f)),
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            val percent = (effectiveVolume * 100).toInt()
            Text(
                text = "${percent}%",
                style = LumioTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = volumeColor,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isDark) Color.Black.copy(alpha = 0.60f) else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.90f),
            modifier = Modifier
                .width(18.dp)
                .height(160.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp, horizontal = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                val volumeIcon = when {
                    isMuted || effectiveVolume <= 0.001f -> Icons.AutoMirrored.Filled.VolumeOff
                    effectiveVolume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                    else -> Icons.AutoMirrored.Filled.VolumeUp
                }
                Icon(
                    imageVector = volumeIcon,
                    contentDescription = null,
                    tint = volumeColor,
                    modifier = Modifier.size(11.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Slender vertical track
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(LumioTheme.colors.onSurface.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction = (animatedProgress / 1.5f).coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(volumeColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioTimelineSection(
    duration: Duration,
    chapterFractions: List<Float>,
    onSeekTo: (Duration) -> Unit,
    positionStream: StateFlow<Duration>? = null,
    positionProvider: () -> Duration = { Duration.ZERO },
    modifier: Modifier = Modifier,
) {
    val livePosition by (positionStream?.collectAsStateWithLifecycle()
        ?: remember(positionProvider) { derivedStateOf { positionProvider() } })
    val currentPosition = livePosition
    val durMs = duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
    val posMs = currentPosition.inWholeMilliseconds.toFloat()

    var isUserSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(posMs, isUserSeeking) {
        if (!isUserSeeking) {
            seekSliderValue = posMs
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
    ) {
        LumioThinSlider(
            value = if (isUserSeeking) seekSliderValue else posMs.coerceIn(0f, durMs),
            onValueChange = {
                isUserSeeking = true
                seekSliderValue = it
            },
            onValueChangeFinished = {
                onSeekTo(seekSliderValue.toLong().milliseconds)
                isUserSeeking = false
            },
            valueRange = 0f..durMs,
            modifier = Modifier.fillMaxWidth(),
            chapterFractions = chapterFractions,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val currentDisplayMs = if (isUserSeeking) seekSliderValue.toLong() else currentPosition.inWholeMilliseconds
            val currentDisplaySec = currentDisplayMs / 1000L
            val formattedElapsed = remember(currentDisplaySec) {
                TimeFormatter.formatDuration(currentDisplayMs)
            }
            val durSec = duration.inWholeSeconds
            val formattedDuration = remember(durSec) {
                TimeFormatter.formatDuration(duration.inWholeMilliseconds)
            }
            Text(
                text = formattedElapsed,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
            Text(
                text = formattedDuration,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
    }
}
