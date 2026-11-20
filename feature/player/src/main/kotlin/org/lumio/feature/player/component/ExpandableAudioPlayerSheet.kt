package org.lumio.feature.player.component

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.player.LumioMiniPlayer
import org.lumio.core.model.media.MediaItem
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerViewModel
import kotlin.math.roundToInt

@Stable
class AudioPlayerSheetState(
    initialExpanded: Boolean = false,
) {
    val progress = Animatable(if (initialExpanded) 1f else 0f)
    var isExpanded by mutableStateOf(initialExpanded)
        private set

    fun expand(scope: CoroutineScope) {
        isExpanded = true
        scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    fun collapse(scope: CoroutineScope) {
        scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            isExpanded = false
        }
    }

    suspend fun snapTo(fraction: Float) {
        val safeFraction = if (fraction.isNaN() || fraction.isInfinite()) 0f else fraction.coerceIn(0f, 1f)
        progress.snapTo(safeFraction)
        isExpanded = progress.value > 0.5f
    }

    fun settle(velocity: Float = 0f, collapsedDistancePx: Float = 1f, scope: CoroutineScope) {
        scope.launch {
            val target = when {
                velocity < -400f -> 1f
                velocity > 400f -> 0f
                progress.value > 0.40f -> 1f
                else -> 0f
            }
            val initialFractionVelocity = if (collapsedDistancePx > 10f) {
                (-velocity / collapsedDistancePx).coerceIn(-15f, 15f)
            } else 0f
            val safeInitialVelocity = if (initialFractionVelocity.isNaN() || initialFractionVelocity.isInfinite()) 0f else initialFractionVelocity
            progress.animateTo(
                targetValue = target,
                initialVelocity = safeInitialVelocity,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            isExpanded = (target == 1f)
        }
    }
}

@Composable
fun rememberAudioPlayerSheetState(
    initialExpanded: Boolean = false,
): AudioPlayerSheetState {
    return remember { AudioPlayerSheetState(initialExpanded) }
}

/**
 * YouTube Music-style Expandable Player Overlay.
 *
 * Sits at the root of the app hierarchy:
 * - When collapsed (fraction = 0f): Docked mini player resting cleanly above the navigation bar.
 * - When expanded (fraction = 1f): Full-screen audio player with full controls and sheets.
 * - During transition: Continuous 1:1 finger tracking, smooth geometry morphing, and zero navigation route churn.
 */
@Composable
fun ExpandableAudioPlayerSheet(
    sheetState: AudioPlayerSheetState,
    viewModel: PlayerViewModel,
    hasBottomBar: Boolean,
    modifier: Modifier = Modifier,
    useFloatingPill: Boolean = false,
    isVisible: Boolean = true,
    bottomBarHeight: Dp = 49.dp,
    onSearchClick: () -> Unit = {},
    onVideoModeRequested: ((MediaItem) -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val mediaItem = uiState.mediaItem
    val isAudio = uiState.forceAudioMode || (mediaItem != null && mediaItem.isAudio)

    if (mediaItem == null || !isAudio) return

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val targetMiniHeight = 64.dp
    val animatedMiniHeightDp by animateDpAsState(
        targetValue = targetMiniHeight,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerHeight",
    )
    val miniPlayerHeightDp = animatedMiniHeightDp
    val miniPlayerHeightPx = with(density) { miniPlayerHeightDp.toPx() }
    val navBarInsetDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarInsetPx = with(density) { navBarInsetDp.toPx() }

    // Adaptive geometry: Docked Bar (hasBottomBar) ↔ Flush against navigation bar (!hasBottomBar)
    val targetBottomMargin = if (hasBottomBar) bottomBarHeight else 0.dp
    val animatedBottomMargin by animateDpAsState(
        targetValue = targetBottomMargin,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerBottomMargin",
    )

    val targetCornerRadius = 0.dp
    val animatedCornerRadiusDp by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerCornerRadius",
    )

    val targetHorizontalPadding = 0.dp
    val animatedHorizontalPaddingDp by animateDpAsState(
        targetValue = targetHorizontalPadding,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "miniPlayerHorizontalPadding",
    )

    val effectiveBottomMarginDp = animatedBottomMargin.coerceAtLeast(0.dp)
    val effectiveBottomOffsetPx = with(density) { effectiveBottomMarginDp.toPx() } + navBarInsetPx

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val totalHeightPx = constraints.maxHeight.toFloat()
        val totalHeightDp = with(density) { totalHeightPx.toDp() }

        val collapsedY = (totalHeightPx - effectiveBottomOffsetPx - miniPlayerHeightPx).coerceAtLeast(0f)
        val currentFraction = sheetState.progress.value.coerceIn(0f, 1f)

        // Visibility transition: slide smoothly offscreen when route suppresses mini player
        val targetVisibilityOffset = if (isVisible) 0f else (effectiveBottomOffsetPx + miniPlayerHeightPx + 48f)
        val visibilityOffset by animateFloatAsState(
            targetValue = targetVisibilityOffset,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "miniPlayerVisibilityOffset",
        )

        if (!isVisible && currentFraction < 0.01f && visibilityOffset >= targetVisibilityOffset - 4f) {
            return@BoxWithConstraints
        }

        val offsetY = if (currentFraction >= 0.999f) 0f else ((1f - currentFraction) * collapsedY + visibilityOffset)
        val currentSheetHeight = if (currentFraction >= 0.999f) totalHeightDp else (miniPlayerHeightDp + (totalHeightDp - miniPlayerHeightDp) * currentFraction).coerceAtLeast(0.dp)

        val cornerRadius = lerp(animatedCornerRadiusDp.coerceAtLeast(0.dp), 0.dp, currentFraction).coerceAtLeast(0.dp)
        val horizontalPadding = lerp(animatedHorizontalPaddingDp.coerceAtLeast(0.dp), 0.dp, currentFraction).coerceAtLeast(0.dp)
        val startPadding = if (isWideScreen) lerp(80.dp, 0.dp, currentFraction).coerceAtLeast(0.dp) else horizontalPadding
        val baseSurfaceColor = if (LumioTheme.cardGlassmorphism) {
            LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.82f)
        } else {
            LumioTheme.colors.surfaceContainerLow
        }
    val containerColor = lerp(
        baseSurfaceColor,
        LumioTheme.colors.background,
        currentFraction,
    )
    val elevation = 0.dp
    val border: BorderStroke? = null

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }
    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
                sheetState.collapse(coroutineScope)
            }
        } else {
            viewModel.onConsentDeleteCancelled()
        }
        itemPendingConsentDelete = null
    }

    val executeDelete = {
        val item = uiState.mediaItem
        if (item != null) {
            viewModel.deleteCurrentMedia(
                context = context,
                onConsentRequired = { request ->
                    itemPendingConsentDelete = item.id
                    deleteConsentLauncher.launch(request)
                },
                onDeleted = {
                    Toast.makeText(context, "File deleted", Toast.LENGTH_SHORT).show()
                    sheetState.collapse(coroutineScope)
                },
            )
        }
    }

    // Intercept Back button:
    // 1. If an active sheet is open, dismiss the sheet.
    // 2. If full audio player is expanded, collapse to mini player.
    // 3. If already collapsed, let system handle navigation.
    BackHandler(enabled = currentFraction > 0.01f || uiState.activeSheet != ActiveSheet.NONE) {
        if (uiState.activeSheet != ActiveSheet.NONE) {
            viewModel.dismissSheet()
        } else {
            sheetState.collapse(coroutineScope)
        }
    }

    val dismissOffsetX = remember { Animatable(0f) }

    val currentCollapsedY by rememberUpdatedState(collapsedY)
    val velocityTracker = remember { VelocityTracker() }
    val miniPlayerDragModifier = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragStart = {
                velocityTracker.resetTracking()
            },
            onDragEnd = {
                val velocityY = velocityTracker.calculateVelocity().y
                sheetState.settle(velocityY, currentCollapsedY, coroutineScope)
            },
            onDragCancel = {
                sheetState.settle(0f, currentCollapsedY, coroutineScope)
            },
            onVerticalDrag = { change, dragAmount ->
                velocityTracker.addPosition(change.uptimeMillis, change.position)
                if (currentCollapsedY > 10f) {
                    change.consume()
                    val deltaFraction = -dragAmount / currentCollapsedY
                    if (!deltaFraction.isNaN() && !deltaFraction.isInfinite()) {
                        coroutineScope.launch {
                            sheetState.snapTo(sheetState.progress.value + deltaFraction)
                        }
                    }
                }
            },
        )
    }

    val miniPlayerHorizontalDismissModifier = Modifier.pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragEnd = {
                if (kotlin.math.abs(dismissOffsetX.value) > 110f) {
                    val target = if (dismissOffsetX.value > 0) 650f else -650f
                    coroutineScope.launch {
                        dismissOffsetX.animateTo(target, tween(200, easing = FastOutSlowInEasing))
                        viewModel.dismissMedia()
                        sheetState.collapse(coroutineScope)
                        dismissOffsetX.snapTo(0f)
                    }
                } else {
                    coroutineScope.launch {
                        dismissOffsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                    }
                }
            },
            onDragCancel = {
                coroutineScope.launch {
                    dismissOffsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            },
            onHorizontalDrag = { change, dragAmount ->
                change.consume()
                coroutineScope.launch {
                    dismissOffsetX.snapTo(dismissOffsetX.value + dragAmount)
                }
            },
        )
    }

    val containerAlpha = if (currentFraction < 0.2f) {
        (1f - (kotlin.math.abs(dismissOffsetX.value) / 380f)).coerceIn(0f, 1f)
    } else 1f

    Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(currentSheetHeight)
                .padding(start = startPadding, end = horizontalPadding)
                .offset { IntOffset(dismissOffsetX.value.roundToInt(), offsetY.roundToInt()) }
                .graphicsLayer {
                    alpha = containerAlpha
                },
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = border,
            shadowElevation = elevation,
            tonalElevation = 0.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Full Audio Player
                if (currentFraction > 0.05f) {
                    val fullPlayerAlpha = ((currentFraction - 0.12f) / 0.45f).coerceIn(0f, 1f)
                    val fullPlayerTranslationY = (1f - currentFraction) * with(density) { 64.dp.toPx() }
                    val fullPlayerTranslationX = (1f - currentFraction) * with(density) { -28.dp.toPx() }
                    val fullPlayerScale = 0.92f + (0.08f * currentFraction)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = fullPlayerAlpha
                                translationY = fullPlayerTranslationY
                                translationX = fullPlayerTranslationX
                                scaleX = fullPlayerScale
                                scaleY = fullPlayerScale
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 680.dp),
                        ) {
                            LumioAudioPlayer(
                                uiState = uiState,
                                positionStream = viewModel.positionStream,
                                onBackClick = { sheetState.collapse(coroutineScope) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onPlayNext = viewModel::playNext,
                                onPlayPrevious = viewModel::playPrevious,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onToggleRepeat = viewModel::toggleRepeat,
                                onSeekTo = viewModel::seekTo,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShowSheet = viewModel::showSheet,
                                onSetVolume = viewModel::setSystemVolume,
                                onToggleMute = viewModel::toggleMute,
                                onToggleAudioMode = viewModel::toggleAudioMode,
                                onDeleteClick = executeDelete,
                                onSearchClick = onSearchClick,
                                onSetSpeed = viewModel::setSpeed,
                                onSetSleepTimer = viewModel::setSleepTimer,
                                enableBackHandler = false,
                                onDragDown = { dragDelta ->
                                    if (collapsedY > 0f) {
                                        val deltaFraction = dragDelta / collapsedY
                                        coroutineScope.launch {
                                            sheetState.snapTo(sheetState.progress.value - deltaFraction)
                                        }
                                    }
                                },
                                onDragDownEnd = { velocity ->
                                    sheetState.settle(velocity, collapsedY, coroutineScope)
                                },
                                onDragDownCancel = {
                                    sheetState.settle(0f, collapsedY, coroutineScope)
                                },
                            )
                        }
                    }
                }

                // Layer 2: Mini Player
                if (currentFraction < 0.85f) {
                    val miniPlayerAlpha = (1f - (currentFraction / 0.35f)).coerceIn(0f, 1f)
                    val miniPlayerTranslationY = -currentFraction * with(density) { 24.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(miniPlayerHeightDp)
                            .align(Alignment.TopCenter)
                            .then(miniPlayerDragModifier)
                            .then(miniPlayerHorizontalDismissModifier)
                            .graphicsLayer {
                                alpha = miniPlayerAlpha
                                translationY = miniPlayerTranslationY
                            },
                    ) {
                        LumioMiniPlayer(
                            mediaItem = uiState.mediaItem,
                            isPlaying = uiState.isPlaying,
                            positionProvider = { uiState.currentPosition },
                            durationProvider = { uiState.duration },
                            positionStream = viewModel.positionStream,
                            onPlayPauseClick = viewModel::togglePlayPause,
                            onPreviousClick = viewModel::playPrevious,
                            onNextClick = viewModel::playNext,
                            onDismissClick = {
                                viewModel.dismissMedia()
                                sheetState.collapse(coroutineScope)
                            },
                            onQueueClick = { viewModel.showSheet(ActiveSheet.QUEUE) },
                            onSeek = viewModel::seekTo,
                            onClick = { sheetState.expand(coroutineScope) },
                            enableContainer = false,
                            hasBottomBar = hasBottomBar,
                            expansionFraction = currentFraction,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        // Active Bottom Sheets (Queue, Lyrics, Equalizer, etc.)
        if (currentFraction > 0.5f) {
            when (uiState.activeSheet) {
                ActiveSheet.AUDIO_TRACKS -> {
                    AudioTrackSheet(
                        tracks = uiState.tracksState.audioTracks,
                        selectedTrackId = uiState.tracksState.selectedAudioTrackId,
                        audioDelayMs = uiState.audioDelayMs,
                        onAdjustAudioDelay = viewModel::adjustAudioDelay,
                        onResetAudioDelay = viewModel::resetAudioDelay,
                        onTrackSelect = viewModel::selectAudioTrack,
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.SPEED -> {
                    SpeedSheet(
                        currentSpeed = uiState.playbackSpeed,
                        onSpeedSelect = viewModel::setSpeed,
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.MEDIA_INFO -> {
                    MediaInfoSheet(
                        uiState = uiState,
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.SLEEP_TIMER -> {
                    SleepTimerBottomSheet(
                        remainingMinutes = uiState.sleepTimerRemainingMinutes,
                        defaultMinutes = uiState.defaultSleepTimerMinutes,
                        onSetTimer = viewModel::setSleepTimer,
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.QUEUE -> {
                    QueueSheet(
                        queue = uiState.queue,
                        currentIndex = uiState.currentIndex,
                        onTrackSelect = viewModel::playQueueIndex,
                        onDismiss = viewModel::dismissSheet,
                        currentMediaItem = uiState.mediaItem,
                        isPlaying = uiState.isPlaying,
                        currentPosition = uiState.currentPosition,
                        duration = uiState.duration,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onPlayNext = viewModel::playNext,
                        onPlayPrevious = viewModel::playPrevious,
                        onSeekTo = viewModel::seekTo,
                        onMoveQueueItem = viewModel::moveQueueItem,
                        onRemoveQueueItem = viewModel::removeQueueItem,
                        positionStream = viewModel.positionStream,
                    )
                }
                ActiveSheet.LYRICS -> {
                    LyricsSheet(
                        uiState = uiState,
                        onSeekTo = viewModel::seekTo,
                        onRetry = viewModel::retryLyrics,
                        onDismiss = viewModel::dismissSheet,
                        positionStream = viewModel.positionStream,
                    )
                }
                ActiveSheet.EQUALIZER -> {
                    EqualizerSheet(
                        equalizerState = uiState.equalizerState,
                        onToggleEnabled = viewModel::setEqualizerEnabled,
                        onBandLevelChange = viewModel::setEqualizerBandLevel,
                        onSelectPreset = viewModel::selectEqualizerPreset,
                        onReset = viewModel::resetEqualizer,
                        onDismiss = viewModel::dismissSheet,
                        onLoudnessGainChange = viewModel::setLoudnessGain,
                        onBassBoostChange = viewModel::setBassBoost,
                        onVirtualizerChange = viewModel::setVirtualizer,
                        onToggleDialogueClarity = { viewModel.toggleDialogueClarity() },
                        onToggleVolumeLeveling = { viewModel.toggleVolumeLeveling() },
                        mediaItem = uiState.mediaItem,
                    )
                }
                ActiveSheet.DECODER -> {
                    DecoderSheet(
                        currentPriority = uiState.decoderPriority,
                        activeDecoder = uiState.activeDecoder,
                        onPrioritySelect = { viewModel.setDecoderPriority(it) },
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.MORE_OPTIONS -> {
                    MoreOptionsSheet(
                        uiState = uiState,
                        onToggleLock = viewModel::toggleLock,
                        onSelectDecoder = { viewModel.showSheet(ActiveSheet.DECODER) },
                        onSelectSleepTimer = { viewModel.showSheet(ActiveSheet.SLEEP_TIMER) },
                        onSelectMediaInfo = { viewModel.showSheet(ActiveSheet.MEDIA_INFO) },
                        onToggleStats = viewModel::toggleDebugOverlay,
                        onTakeScreenshot = { viewModel.captureScreenshot(context) },
                        onToggleQuickAction = viewModel::toggleQuickAction,
                        onToggleAudioMode = {
                            val wasAudioMode = uiState.forceAudioMode
                            viewModel.toggleAudioMode()
                            if (wasAudioMode && mediaItem != null && !mediaItem.isAudio && onVideoModeRequested != null) {
                                sheetState.collapse(coroutineScope)
                                onVideoModeRequested(mediaItem)
                            }
                        },
                        onSelectAudioOutput = { viewModel.showSheet(ActiveSheet.AUDIO_OUTPUT) },
                        onSelectScreencast = { viewModel.showSheet(ActiveSheet.SCREENCAST) },
                        onDismiss = viewModel::dismissSheet,
                    )
                }
                ActiveSheet.SCREENCAST -> {
                    ScreencastSheet(
                        uiState = uiState,
                        onDismiss = viewModel::dismissSheet,
                        onStartCasting = viewModel::startCastingCurrentMedia,
                        onStopCasting = viewModel::stopCasting,
                    )
                }
                ActiveSheet.AUDIO_OUTPUT -> {
                    AudioOutputSheet(
                        devices = uiState.audioOutputDevices,
                        onSelectDevice = viewModel::selectAudioOutputDevice,
                        onOpenSoundSettings = viewModel::openSoundSettings,
                        onDismiss = viewModel::dismissSheet,
                        mediaItem = uiState.mediaItem,
                    )
                }
                else -> {}
            }
        }
    }
}
