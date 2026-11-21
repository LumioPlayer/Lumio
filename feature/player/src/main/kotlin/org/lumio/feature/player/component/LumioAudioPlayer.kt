package org.lumio.feature.player.component

import android.content.Context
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material.icons.filled.LibraryMusic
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
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SyncAlt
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
    onTrackSelect: ((Int) -> Unit)? = null,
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

    val activeAudioTrack = uiState.tracksState.selectedAudioTrack ?: uiState.tracksState.audioTracks.firstOrNull()
    val qualityInfo = remember(item, activeAudioTrack) {
        org.lumio.core.model.playback.AudioQualityResolver.resolve(item, activeAudioTrack)
    }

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
    var isSearchOverlayVisible by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.systemVolume) {
        if (!isDraggingVolume) {
            localVolume = uiState.systemVolume
        }
    }

    LaunchedEffect(isVolumeVisible, volumeTouchKey, isDraggingVolume) {
        if (isVolumeVisible && !isDraggingVolume) {
            delay(350)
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
        // Pristine backdrop with subtle ambient glow easing into background
        Brush.verticalGradient(
            0.0f to animatedDominant.copy(alpha = 0.22f),
            0.30f to animatedSecondary.copy(alpha = 0.08f),
            0.65f to LumioTheme.colors.background.copy(alpha = 0.70f),
            1.0f to LumioTheme.colors.background,
        )
    } else {
        Brush.verticalGradient(
            0.0f to animatedDominant.copy(alpha = 0.18f),
            0.30f to animatedSecondary.copy(alpha = 0.06f),
            0.65f to LumioTheme.colors.background.copy(alpha = 0.70f),
            1.0f to LumioTheme.colors.background,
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

    BackHandler(enabled = isSearchOverlayVisible) {
        isSearchOverlayVisible = false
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

                ScreencastButton(modifier = Modifier.size(40.dp))

                IconButton(onClick = { isSearchOverlayVisible = true }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Queue & Library",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            val albumArtCard: @Composable (Modifier) -> Unit = { sizeModifier ->
                val playingScale by animateFloatAsState(
                    targetValue = if (uiState.isPlaying) 1.0f else 0.90f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "artworkPlayingScale",
                )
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
                                    scaleX = 1.35f * playingScale
                                    scaleY = 1.35f * playingScale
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
                                    val artScale = (1f - (dragProgress * 0.18f)).coerceIn(0.80f, 1f) * playingScale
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

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isVolumeVisible,
                                    enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f),
                                    exit = fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 0.85f),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CenteredVolumeHudCard(
                                            volume = if (isDraggingVolume) localVolume else uiState.systemVolume,
                                            isMuted = if (isDraggingVolume) (localVolume <= 0.001f) else uiState.isMuted,
                                        )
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
                            val trackTitle = item?.title.orEmpty().trim()
                            val artistName = item?.artist.orEmpty().trim()
                            val albumName = item?.album.orEmpty().trim()
                            val shouldAppendAlbum = albumName.isNotBlank() &&
                                !albumName.equals(trackTitle, ignoreCase = true) &&
                                !albumName.equals(artistName, ignoreCase = true)
                            if (artistName.isNotBlank() && shouldAppendAlbum) {
                                append(" • ")
                            }
                            if (shouldAppendAlbum) {
                                append(albumName)
                            }
                        }.ifBlank { "Unknown Artist" }

                        Text(
                            text = subtitle,
                            style = LumioTheme.typography.bodyMedium,
                            color = LumioTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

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

                AnimatedContent(
                    targetState = activeInlineTool,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "inlineQuickToolAnim",
                ) { currentTool ->
                    when (currentTool) {
                        InlineQuickTool.NONE -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                // Resting State: clean, 100% borderless, unboxed horizontal Row with 4 spacious action buttons
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // 1. Favorite
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleFavorite()
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = if (uiState.isFavorite) "Favorited" else "Favorite",
                                            tint = if (uiState.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .scale(favoriteScale),
                                        )
                                    }

                                    // 2. Lyrics
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onShowSheet(ActiveSheet.LYRICS)
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lyrics,
                                            contentDescription = "Lyrics",
                                            tint = if (uiState.lyrics != null) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }

                                    // 3. Repeat
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleRepeat()
                                        },
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        val repeatIcon = if (uiState.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                                        val repeatTint = if (uiState.repeatMode != RepeatMode.OFF) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant
                                        Icon(
                                            imageVector = repeatIcon,
                                            contentDescription = "Repeat Mode: ${uiState.repeatMode}",
                                            tint = repeatTint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }

                                    // 4. More Tools
                                    @OptIn(ExperimentalFoundationApi::class)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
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
                                            contentDescription = "More Tools",
                                            tint = if (isMoreExpanded) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer { rotationZ = moreRotation },
                                        )
                                    }
                                }

                                // Expanded Utility Deck (4x2 labeled frosted-glass utility deck)
                                AnimatedVisibility(
                                    visible = isMoreExpanded,
                                    enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(200)) + fadeOut(tween(160)),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.20f)),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            // Row 1 (4 items, horizontalArrangement = SpaceEvenly)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Shuffle,
                                                    label = "Shuffle",
                                                    isActive = uiState.isShuffleEnabled,
                                                    onClick = { onToggleShuffle() },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Speed,
                                                    label = "Speed",
                                                    isActive = uiState.playbackSpeed != 1.0f,
                                                    badge = String.format(java.util.Locale.US, "%.1fx", uiState.playbackSpeed),
                                                    onClick = { activeInlineTool = InlineQuickTool.SPEED },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Timer,
                                                    label = "Sleep",
                                                    isActive = uiState.sleepTimerRemainingMinutes != null,
                                                    badge = uiState.sleepTimerRemainingMinutes?.let { "${it}m" },
                                                    onClick = { activeInlineTool = InlineQuickTool.SLEEP_TIMER },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Tune,
                                                    label = "Equalizer",
                                                    isActive = uiState.equalizerState.isEnabled,
                                                    onClick = { onShowSheet(ActiveSheet.EQUALIZER) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }

                                            // Row 2 (4 items, horizontalArrangement = SpaceEvenly)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Headphones,
                                                    label = "Output",
                                                    isActive = false,
                                                    onClick = { onShowSheet(ActiveSheet.AUDIO_OUTPUT) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.SyncAlt,
                                                    label = "A-B Repeat",
                                                    isActive = false,
                                                    onClick = { onShowSheet(ActiveSheet.AB_REPEAT) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Info,
                                                    label = "Details",
                                                    isActive = false,
                                                    badge = qualityInfo.badgeText.takeIf { it.isNotBlank() },
                                                    onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                UtilityDeckItem(
                                                    icon = Icons.Default.Share,
                                                    label = "Share",
                                                    isActive = false,
                                                    onClick = { item?.let { shareMediaItems(context, listOf(it)) } },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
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

        androidx.compose.animation.AnimatedVisibility(
            visible = isSearchOverlayVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
        ) {
            InPlayerGlassSearchOverlay(
                queue = queue,
                currentIndex = currentIndex,
                onTrackSelect = onTrackSelect,
                onDismiss = { isSearchOverlayVisible = false },
                onSearchLibraryClick = {
                    isSearchOverlayVisible = false
                    onSearchClick()
                },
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
            val timestampStyle = LumioTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
            )
            Text(
                text = formattedElapsed,
                style = timestampStyle,
                color = LumioTheme.colors.onSurfaceVariant,
            )
            Text(
                text = formattedDuration,
                style = timestampStyle,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CenteredVolumeHudCard(
    volume: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
) {
    val effectiveVolume = if (isMuted) 0f else volume
    val isBoost = effectiveVolume > 1.001f
    val volumeColor = when {
        isMuted -> LumioTheme.colors.error
        effectiveVolume > 1.4f -> Color(0xFFFF5252) // Vivid Red for high boost
        effectiveVolume > 1.001f -> Color(0xFFFFB300) // Amber for boost
        else -> LumioTheme.colors.primary
    }
    val volumeIcon = when {
        isMuted || effectiveVolume <= 0.001f -> Icons.AutoMirrored.Filled.VolumeOff
        effectiveVolume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }
    val percent = (effectiveVolume * 100).toInt()

    Surface(
        modifier = modifier.size(116.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = 0.70f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = volumeIcon,
                contentDescription = null,
                tint = volumeColor,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$percent%",
                style = LumioTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
            if (isBoost) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = volumeColor.copy(alpha = 0.25f),
                    border = BorderStroke(0.8.dp, volumeColor.copy(alpha = 0.75f)),
                ) {
                    Text(
                        text = "BOOST",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = volumeColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun InPlayerGlassSearchOverlay(
    queue: List<MediaItem>,
    currentIndex: Int,
    onTrackSelect: ((Int) -> Unit)?,
    onDismiss: () -> Unit,
    onSearchLibraryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
    }

    val trimmedQuery = searchQuery.trim()

    val indexedTracks = remember(queue) {
        queue.mapIndexed { index, item -> index to item }
    }

    val filteredTracks = remember(indexedTracks, trimmedQuery, selectedFilter) {
        if (trimmedQuery.isEmpty()) {
            indexedTracks
        } else {
            indexedTracks.filter { (_, item) ->
                val title = item.title
                val artist = item.artist.orEmpty()
                val album = item.album.orEmpty()
                when (selectedFilter) {
                    "All" -> title.contains(trimmedQuery, ignoreCase = true) ||
                        artist.contains(trimmedQuery, ignoreCase = true) ||
                        album.contains(trimmedQuery, ignoreCase = true)
                    "Artists" -> artist.contains(trimmedQuery, ignoreCase = true)
                    "Albums" -> album.contains(trimmedQuery, ignoreCase = true)
                    else -> true
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0E).copy(alpha = 0.94f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Top Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close Search",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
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
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search tracks, artists, albums...",
                                    style = LumioTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.45f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                singleLine = true,
                                textStyle = LumioTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(LumioTheme.colors.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            )
                        }

                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("All", "Artists", "Albums").forEach { chipLabel ->
                    val isSelected = selectedFilter == chipLabel
                    val chipBgColor by animateColorAsState(
                        targetValue = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.08f),
                        animationSpec = tween(180),
                        label = "filterChipBg",
                    )
                    val chipTextColor by animateColorAsState(
                        targetValue = if (isSelected) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "filterChipText",
                    )
                    Surface(
                        onClick = { selectedFilter = chipLabel },
                        shape = RoundedCornerShape(16.dp),
                        color = chipBgColor,
                        border = if (isSelected) null else BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = chipLabel,
                                style = LumioTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = chipTextColor,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Results List / Empty State
            if (filteredTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = if (trimmedQuery.isNotEmpty()) {
                                "No tracks match '$trimmedQuery'"
                            } else {
                                "Queue is empty"
                            },
                            style = LumioTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.60f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = filteredTracks,
                        key = { (origIdx, track) -> "${track.id}_$origIdx" },
                    ) { (origIdx, track) ->
                        val isCurrentPlaying = origIdx == currentIndex
                        SearchTrackResultRow(
                            track = track,
                            isCurrentPlaying = isCurrentPlaying,
                            onClick = {
                                onTrackSelect?.invoke(origIdx)
                                onDismiss()
                            },
                        )
                    }
                }
            }

            // Subtle Bottom Action: Search Entire Media Library
            Surface(
                onClick = {
                    onDismiss()
                    onSearchLibraryClick()
                },
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Search Entire Media Library",
                        style = LumioTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = LumioTheme.colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchTrackResultRow(
    track: MediaItem,
    isCurrentPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitle = buildString {
        track.artist?.let { append(it) }
        val trackTitle = track.title.trim()
        val artistName = track.artist.orEmpty().trim()
        val albumName = track.album.orEmpty().trim()
        val shouldAppendAlbum = albumName.isNotBlank() &&
            !albumName.equals(trackTitle, ignoreCase = true) &&
            !albumName.equals(artistName, ignoreCase = true)
        if (artistName.isNotBlank() && shouldAppendAlbum) {
            append(" • ")
        }
        if (shouldAppendAlbum) {
            append(albumName)
        }
    }.ifBlank { "Unknown Artist" }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrentPlaying) LumioTheme.colors.primary.copy(alpha = 0.12f) else Color.Transparent,
        border = if (isCurrentPlaying) BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)) else null,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Album Art Thumbnail
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                val thumbUri = track.uri.ifBlank { track.path }
                if (thumbUri.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(thumbUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Title & Subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = LumioTheme.typography.bodyMedium.copy(
                        fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isCurrentPlaying) LumioTheme.colors.primary else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Duration & Equalizer
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isCurrentPlaying) {
                    MiniPlayingEqualizer()
                }
                if (track.durationMs > 0L) {
                    Text(
                        text = TimeFormatter.formatDuration(track.durationMs),
                        style = LumioTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isCurrentPlaying) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UtilityDeckItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .padding(vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) LumioTheme.colors.primary.copy(alpha = 0.18f)
                    else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.50f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            Text(
                text = label,
                style = LumioTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (!badge.isNullOrBlank()) Modifier.weight(1f, fill = false) else Modifier,
            )
            if (!badge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(3.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isActive) LumioTheme.colors.primary.copy(alpha = 0.20f) else LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.80f),
                ) {
                    Text(
                        text = badge,
                        style = LumioTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun shareMediaItems(context: Context, items: List<MediaItem>) {
    val uris = items.mapNotNull { item ->
        try {
            if (item.uri.startsWith("content://")) {
                android.net.Uri.parse(item.uri)
            } else if (item.path.isNotBlank()) {
                val file = java.io.File(item.path)
                if (file.exists()) {
                    try {
                        androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                    } catch (_: Exception) {
                        android.net.Uri.fromFile(file)
                    }
                } else null
            } else if (item.uri.isNotBlank()) {
                android.net.Uri.parse(item.uri)
            } else null
        } catch (_: Exception) {
            null
        }
    }
    if (uris.isEmpty()) return
    val intent = if (uris.size == 1) {
        android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = items.first().mimeType.ifBlank { if (items.first().isAudio) "audio/*" else "*/*" }
            putExtra(android.content.Intent.EXTRA_STREAM, uris.first())
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).apply {
            type = if (items.all { it.isAudio }) "audio/*" else "*/*"
            putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    try {
        context.startActivity(android.content.Intent.createChooser(intent, "Share media").apply {
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {}
}
