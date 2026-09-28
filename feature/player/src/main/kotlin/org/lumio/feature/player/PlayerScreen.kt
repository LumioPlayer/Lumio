@file:OptIn(androidx.media3.common.util.UnstableApi::class)
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)

package org.lumio.feature.player

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.state.ErrorRecoveryCard
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.media.playback.api.PlaybackState
import org.lumio.feature.player.component.AspectRatioSheet
import org.lumio.feature.player.component.AudioQualityBadge
import org.lumio.feature.player.component.AudioTrackSheet
import org.lumio.feature.player.component.GestureOverlay
import org.lumio.feature.player.component.LumioAudioPlayer
import org.lumio.feature.player.component.LyricsSheet
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.component.PlaybackControls
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.player.component.SleepTimerBottomSheet
import org.lumio.core.model.playback.AudioQualityResolver
import org.lumio.feature.player.component.SpeedSheet
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.ui.CaptionStyleCompat
import org.lumio.feature.player.component.SubtitleOverlay
import org.lumio.feature.player.component.SubtitleTrackSheet
import kotlin.time.Duration.Companion.milliseconds

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

@Composable
fun PlayerRoute(
    mediaItemId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialIsAudio: Boolean? = null,
    isVault: Boolean = false,
    onSearchClick: () -> Unit = {},
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mediaItemId, initialIsAudio, isVault) {
        if (initialIsAudio == true) {
            viewModel.setAudioMode(true)
        } else if (initialIsAudio == false) {
            viewModel.setAudioMode(false)
        }
        viewModel.loadMedia(mediaItemId, isVault = isVault)
    }

    val isMediaMatch = uiState.mediaItem?.let {
        it.id == mediaItemId || it.uri == mediaItemId || it.path == mediaItemId
    } ?: false

    val isAudio = if (initialIsAudio == false) {
        uiState.forceAudioMode && isMediaMatch
    } else if (initialIsAudio == true) {
        true
    } else if (isMediaMatch && uiState.mediaItem != null) {
        uiState.mediaItem?.isAudio == true || uiState.forceAudioMode
    } else {
        val lower = mediaItemId.lowercase()
        val isExtAudio = lower.endsWith(".mp3") || lower.endsWith(".m4a") || lower.endsWith(".flac") ||
            lower.endsWith(".wav") || lower.endsWith(".aac") || lower.endsWith(".ogg") ||
            lower.endsWith(".opus") || lower.contains("/audio/")
        isExtAudio || (uiState.forceAudioMode && isMediaMatch)
    }

    val handleBack = {
        onBackClick()
    }

    var dragStartPosMs by remember { mutableStateOf<Long?>(null) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var itemPendingConsentDelete by remember { mutableStateOf<String?>(null) }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            itemPendingConsentDelete?.let { id ->
                viewModel.onConsentDeleteSuccess(id)
                android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
                handleBack()
            }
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
                    android.widget.Toast.makeText(context, "File deleted", android.widget.Toast.LENGTH_SHORT).show()
                    handleBack()
                },
            )
        }
    }

    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadExternalSubtitle(context, uri)
        }
    }

    LaunchedEffect(uiState.subtitleNotificationMessage) {
        uiState.subtitleNotificationMessage?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearSubtitleNotification()
        }
    }

    LaunchedEffect(Unit) {
        val act = context as? android.app.Activity
        val winBrightness = act?.window?.attributes?.screenBrightness ?: -1f
        if (winBrightness in 0.01f..1.0f) {
            viewModel.onBrightnessChanged(winBrightness)
            viewModel.onBrightnessChanged(null)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (uiState.mediaItem == null && initialIsAudio == null && !isAudio) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LumioTheme.colors.background),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.material3.CircularProgressIndicator(color = LumioTheme.colors.primary)
            }
        } else if (isAudio) {
            LumioAudioPlayer(
                uiState = uiState,
                onBackClick = onBackClick,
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
            )
        } else {
            PlayerScreen(
                uiState = uiState,
                onBackClick = handleBack,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSeekBy = viewModel::seekBy,
                onSeekToFast = viewModel::seekTo,
                onSeekByFast = viewModel::seekBy,
                onPlayNext = viewModel::playNext,
                onPlayPrevious = viewModel::playPrevious,
                onToggleLock = viewModel::toggleLock,
                onShowSheet = viewModel::showSheet,
                onDismissSheet = viewModel::dismissSheet,
                onSelectAudioTrack = viewModel::selectAudioTrack,
                onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
                onSetSpeed = viewModel::setSpeed,
                onSetResizeMode = viewModel::setResizeMode,
                onSetSleepTimer = viewModel::setSleepTimer,
                onAttachVideoOutput = viewModel::attachVideoOutput,
                onDetachVideoOutput = viewModel::detachVideoOutput,
                onSingleTap = viewModel::toggleControlsVisibility,
                onBrightnessDrag = { delta ->
                    val current = uiState.brightnessPercent ?: uiState.currentBrightness
                    val next = (current + delta).coerceIn(0.01f, 1f)
                    if ((next <= 0.02f && current > 0.02f) || (next >= 0.98f && current < 0.98f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    viewModel.onBrightnessChanged(next)
                },
                onVolumeDrag = { delta ->
                    val current = uiState.volumePercent ?: uiState.systemVolume
                    val maxVolume = (uiState.volumeBoostLimit / 100f).coerceAtLeast(1.0f)
                    val next = (current + delta).coerceIn(0f, maxVolume)
                    if ((next <= 0.01f && current > 0.01f) ||
                        (current <= 1.0f && next > 1.0f) ||
                        (current > 1.0f && next <= 1.0f) ||
                        (next >= maxVolume - 0.01f && current < maxVolume - 0.01f)) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    viewModel.onVolumeChanged(next)
                },
                onSeekDrag = { totalDeltaMs ->
                    val startPos = dragStartPosMs ?: uiState.currentPosition.inWholeMilliseconds.also { dragStartPosMs = it }
                    val newPos = (startPos + totalDeltaMs).coerceIn(0L, uiState.duration.inWholeMilliseconds)
                    viewModel.onSeekPreview(newPos.milliseconds, totalDeltaMs, liveFrame = true)
                },
                onDragEnd = {
                    uiState.seekPreviewPosition?.let { viewModel.seekTo(it, fastSync = false) }
                    viewModel.onBrightnessChanged(null)
                    viewModel.onVolumeChanged(null)
                    viewModel.onSeekPreview(null)
                    dragStartPosMs = null
                },
                onDragCancel = {
                    dragStartPosMs?.let { viewModel.seekTo(it.milliseconds, fastSync = false) }
                    viewModel.onBrightnessChanged(null)
                    viewModel.onVolumeChanged(null)
                    viewModel.onSeekPreview(null)
                    dragStartPosMs = null
                },
                onToggleDebugOverlay = viewModel::toggleDebugOverlay,
                onToggleAudioMode = viewModel::toggleAudioMode,
                onDeleteClick = executeDelete,
                onToggleABRepeat = viewModel::toggleABRepeat,
                onResumePlayback = viewModel::resumePlayback,
                onStartOver = viewModel::startOverPlayback,
                onEnterPip = viewModel::prepareForPip,
                onPipModeChanged = viewModel::setPipMode,
                onStepFrame = viewModel::stepFrame,
                onTakeScreenshot = { viewModel.captureScreenshot(context) },
                onRecordGif = { viewModel.recordGif(context) },
                onToggleMute = viewModel::toggleMute,
                onSeekToPreviousSubtitleCue = viewModel::seekToPreviousSubtitleCue,
                onSeekToNextSubtitleCue = viewModel::seekToNextSubtitleCue,
            )
        }

        // Shared Sheet Overlay
        if (!uiState.isInPipMode) {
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
            ActiveSheet.SUBTITLE_TRACKS -> {
                SubtitleTrackSheet(
                    uiState = uiState,
                    onTrackSelect = viewModel::selectSubtitleTrack,
                    onSecondaryTrackSelect = viewModel::selectSecondarySubtitleTrack,
                    onAddSubtitleClick = {
                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onSetFontSize = viewModel::setSubtitleFontSize,
                    onSetScale = viewModel::setSubtitleScale,
                    onSetColor = viewModel::setSubtitleColor,
                    onSetOpacity = viewModel::setSubtitleOpacity,
                    onSetBackground = viewModel::setSubtitleBackground,
                    onSetEdgeType = viewModel::setSubtitleEdgeType,
                    onSetHorizontalAlignment = viewModel::setSubtitleHorizontalAlignment,
                    onSetVerticalPlacement = viewModel::setSubtitleVerticalPlacement,
                    onSetVerticalOffset = viewModel::setSubtitleVerticalOffset,
                    onAdjustDelay = viewModel::adjustSubtitleDelay,
                    onSetSubtitleDelay = viewModel::setSubtitleDelay,
                    onResetDelay = viewModel::resetSubtitleDelay,
                    onSetSubtitleSpeed = viewModel::setSubtitleSpeed,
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
                    onDeleteClick = executeDelete,
                )
            }
            ActiveSheet.ASPECT_RATIO -> {
                AspectRatioSheet(
                    currentMode = uiState.resizeMode,
                    onModeSelect = viewModel::setResizeMode,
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
                )
            }
            ActiveSheet.LYRICS -> {
                LyricsSheet(
                    uiState = uiState,
                    onSeekTo = viewModel::seekTo,
                    onRetry = viewModel::retryLyrics,
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.EQUALIZER -> {
                org.lumio.feature.player.component.EqualizerSheet(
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
                )
            }
            ActiveSheet.DECODER -> {
                org.lumio.feature.player.component.DecoderSheet(
                    currentPriority = uiState.decoderPriority,
                    onPrioritySelect = viewModel::setDecoderPriority,
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.MORE_OPTIONS -> {
                org.lumio.feature.player.component.MoreOptionsSheet(
                    uiState = uiState,
                    onToggleLock = viewModel::toggleLock,
                    onSelectDecoder = { viewModel.showSheet(ActiveSheet.DECODER) },
                    onSelectSleepTimer = { viewModel.showSheet(ActiveSheet.SLEEP_TIMER) },
                    onSelectMediaInfo = { viewModel.showSheet(ActiveSheet.MEDIA_INFO) },
                    onToggleStats = viewModel::toggleDebugOverlay,
                    onTakeScreenshot = { viewModel.captureScreenshot(context) },
                    onToggleQuickAction = viewModel::toggleQuickAction,
                    onToggleAudioMode = viewModel::toggleAudioMode,
                    onSelectAudioOutput = { viewModel.showSheet(ActiveSheet.AUDIO_OUTPUT) },
                    onDeleteClick = executeDelete,
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.AUDIO_OUTPUT -> {
                org.lumio.feature.player.component.AudioOutputSheet(
                    devices = uiState.audioOutputDevices,
                    onSelectDevice = viewModel::selectAudioOutputDevice,
                    onOpenSoundSettings = viewModel::openSoundSettings,
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.NONE -> {}
        }
    }
}
}

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    onBackClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (kotlin.time.Duration) -> Unit,
    onSeekBy: (kotlin.time.Duration) -> Unit,
    onSeekToFast: (kotlin.time.Duration, Boolean) -> Unit = { pos, _ -> onSeekTo(pos) },
    onSeekByFast: (kotlin.time.Duration, Boolean) -> Unit = { delta, _ -> onSeekBy(delta) },
    onPlayNext: () -> Unit = {},
    onPlayPrevious: () -> Unit = {},
    onToggleLock: () -> Unit,
    onShowSheet: (ActiveSheet) -> Unit,
    onDismissSheet: () -> Unit,
    onSelectAudioTrack: (String) -> Unit,
    onSelectSubtitleTrack: (String?) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetResizeMode: (VideoResizeMode) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onAttachVideoOutput: (Any) -> Unit,
    onDetachVideoOutput: () -> Unit,
    onSingleTap: () -> Unit,
    onBrightnessDrag: (Float) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onSeekDrag: (Long) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit = {},
    onToggleDebugOverlay: () -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onToggleABRepeat: () -> Unit = {},
    onResumePlayback: () -> Unit = {},
    onStartOver: () -> Unit = {},
    onEnterPip: () -> Unit = {},
    onPipModeChanged: (Boolean) -> Unit = {},
    onStepFrame: (Int) -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onRecordGif: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onSeekToPreviousSubtitleCue: () -> Unit = {},
    onSeekToNextSubtitleCue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val componentActivity = context as? androidx.activity.ComponentActivity
    val isActivityInPip = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        activity?.isInPictureInPictureMode == true
    } else false
    val isInPip = uiState.isInPipMode || isActivityInPip

    DisposableEffect(componentActivity) {
        if (componentActivity == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            return@DisposableEffect onDispose {}
        }
        val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
            onPipModeChanged(info.isInPictureInPictureMode)
        }
        componentActivity.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            componentActivity.removeOnPictureInPictureModeChangedListener(listener)
        }
    }

    val coroutineScope = rememberCoroutineScope()

    var doubleTapFeedback by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    var doubleTapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isFastForwardingActive by remember { mutableStateOf(false) }
    var speedBeforeFastForward by remember { mutableStateOf(1.0f) }

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomIndicatorVisible by remember { mutableStateOf(false) }
    var zoomIndicatorJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var twoFingerMuteFeedback by remember { mutableStateOf<Boolean?>(null) }
    var twoFingerMuteJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val animatedZoomScale by animateFloatAsState(
        targetValue = zoomScale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "zoomAnimation",
    )
    val animatedPanOffset by animateOffsetAsState(
        targetValue = panOffset,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "panAnimation",
    )

    LaunchedEffect(uiState.zoomResetTrigger, uiState.resizeMode, uiState.mediaItem?.id) {
        zoomScale = 1.0f
        panOffset = Offset.Zero
    }

    // Auto orientation detection based on video dimensions and rotation metadata
    var lastOrientedMediaId by remember { mutableStateOf<String?>(null) }
    val rawW = uiState.videoWidth?.takeIf { it > 0 } ?: uiState.mediaItem?.width ?: 0
    val rawH = uiState.videoHeight?.takeIf { it > 0 } ?: uiState.mediaItem?.height ?: 0
    val rotation = uiState.videoRotation ?: 0
    val (effW, effH) = if (rotation == 90 || rotation == 270) (rawH to rawW) else (rawW to rawH)
    val currentMediaId = uiState.mediaItem?.id

    var showOrientationOverridePill by remember { mutableStateOf(false) }
    var orientationPillJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(currentMediaId, effW, effH) {
        if (uiState.mediaItem?.isAudio != true && currentMediaId != null && effW > 0 && effH > 0 && lastOrientedMediaId != currentMediaId) {
            lastOrientedMediaId = currentMediaId
            val ratio = effW.toFloat() / effH.toFloat()
            try {
                if (!isInPip && activity?.isInPictureInPictureMode != true) {
                    activity?.requestedOrientation = when {
                        ratio > 1.2f -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ratio < 0.83f -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER
                    }
                }
            } catch (_: Throwable) {}

            val isPortrait = activity?.resources?.configuration?.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
            if (ratio > 1.2f && isPortrait) {
                showOrientationOverridePill = true
                orientationPillJob?.cancel()
                orientationPillJob = coroutineScope.launch {
                    delay(3500L)
                    showOrientationOverridePill = false
                }
            }
        }
    }

    var isUnlockButtonVisible by remember { mutableStateOf(false) }
    var unlockHideJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    LaunchedEffect(uiState.isLocked) {
        if (uiState.isLocked) {
            isUnlockButtonVisible = true
            unlockHideJob?.cancel()
            unlockHideJob = coroutineScope.launch {
                delay(2500L)
                isUnlockButtonVisible = false
            }
        } else {
            isUnlockButtonVisible = false
            unlockHideJob?.cancel()
        }
    }

    val haptic = LocalHapticFeedback.current

    BackHandler(enabled = true) {
        if (uiState.isLocked) {
            isUnlockButtonVisible = true
            unlockHideJob?.cancel()
            unlockHideJob = coroutineScope.launch {
                delay(2500L)
                isUnlockButtonVisible = false
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            onBackClick()
        }
    }

    // Synchronize actual window screen brightness
    LaunchedEffect(uiState.currentBrightness) {
        activity?.window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.screenBrightness = uiState.currentBrightness.coerceIn(0.01f, 1.0f)
            window.attributes = layoutParams
        }
    }

    // Keep screen on during video playback, release when paused
    DisposableEffect(uiState.isPlaying, uiState.mediaItem?.isAudio) {
        val window = activity?.window
        if (uiState.isPlaying && uiState.mediaItem?.isAudio != true) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Restore system brightness, orientation & system bars when leaving player
    DisposableEffect(Unit) {
        onDispose {
            try {
                activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } catch (_: Throwable) {}
            activity?.window?.let { window ->
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val layoutParams = window.attributes
                layoutParams.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = layoutParams
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Auto immersive mode for video playback
    LaunchedEffect(uiState.isControlsVisible, uiState.mediaItem?.isAudio, isInPip) {
        if (uiState.mediaItem?.isAudio != true && !isInPip) {
            activity?.window?.let { window ->
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (uiState.isControlsVisible) {
                    insetsController.show(WindowInsetsCompat.Type.systemBars())
                } else {
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Layer 1: Media Surface (Audio Artwork only when forceAudioMode is explicitly requested, else Video PlayerView)
        if (uiState.mediaItem?.isAudio == true && uiState.forceAudioMode) {
            AudioPlaybackSurface(
                mediaItem = uiState.mediaItem,
                isPlaying = uiState.isPlaying,
                trackInfo = uiState.tracksState.selectedAudioTrack ?: uiState.tracksState.audioTracks.firstOrNull(),
                onShowInfo = { onShowSheet(ActiveSheet.MEDIA_INFO) },
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                // Layer 0.8: Ambilight Dynamic Edge Glow
                if (!isInPip && animatedZoomScale <= 1.05f) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1E293B).copy(alpha = 0.75f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color(0xFF1E293B).copy(alpha = 0.75f),
                                ),
                                startY = 0f,
                                endY = h,
                            )
                        )
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0F172A).copy(alpha = 0.55f),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color(0xFF0F172A).copy(alpha = 0.55f),
                                ),
                                startX = 0f,
                                endX = w,
                            )
                        )
                    }
                }

                val videoModifier = when (uiState.resizeMode) {
                    VideoResizeMode.RATIO_16_9 -> Modifier.fillMaxSize().aspectRatio(16f / 9f)
                    VideoResizeMode.RATIO_4_3 -> Modifier.fillMaxSize().aspectRatio(4f / 3f)
                    VideoResizeMode.ORIGINAL -> {
                        val w = uiState.mediaItem?.width ?: uiState.tracksState.videoTracks.firstOrNull()?.width
                        val h = uiState.mediaItem?.height ?: uiState.tracksState.videoTracks.firstOrNull()?.height
                        if (w != null && h != null && h > 0) {
                            Modifier.fillMaxSize().aspectRatio(w.toFloat() / h.toFloat())
                        } else {
                            Modifier.fillMaxSize()
                        }
                    }
                    else -> Modifier.fillMaxSize()
                }

                val scaledVideoModifier = videoModifier.graphicsLayer {
                    scaleX = animatedZoomScale
                    scaleY = animatedZoomScale
                    translationX = animatedPanOffset.x
                    translationY = animatedPanOffset.y
                }

                var lastResizeMode by remember { mutableStateOf<VideoResizeMode?>(null) }
                var lastSubtitleStyle by remember { mutableStateOf<org.lumio.feature.player.model.SubtitleStyleConfig?>(null) }
                var lastSubtitleVisible by remember { mutableStateOf<Boolean?>(null) }

                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            artworkDisplayMode = PlayerView.ARTWORK_DISPLAY_MODE_OFF
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            onAttachVideoOutput(this)
                        }
                    },
                    update = { playerView ->
                        if (playerView.player == null) {
                            onAttachVideoOutput(playerView)
                        }
                        if (lastResizeMode != uiState.resizeMode) {
                            playerView.resizeMode = when (uiState.resizeMode) {
                                VideoResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                VideoResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                VideoResizeMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                VideoResizeMode.RATIO_16_9,
                                VideoResizeMode.RATIO_4_3,
                                VideoResizeMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                            lastResizeMode = uiState.resizeMode
                        }

                        val shouldShowSubs = !uiState.isExternalSubtitleActive && uiState.tracksState.selectedSubtitleTrackId != null
                        playerView.subtitleView?.let { subView ->
                            if (lastSubtitleVisible != shouldShowSubs) {
                                subView.visibility = if (shouldShowSubs) android.view.View.VISIBLE else android.view.View.GONE
                                lastSubtitleVisible = shouldShowSubs
                            }
                            if (lastSubtitleStyle != uiState.subtitleStyle) {
                                val style = CaptionStyleCompat(
                                    uiState.subtitleStyle.foregroundArgb,
                                    uiState.subtitleStyle.background.argbColor,
                                    android.graphics.Color.TRANSPARENT,
                                    uiState.subtitleStyle.edgeType.media3Type,
                                    android.graphics.Color.BLACK,
                                    null,
                                )
                                subView.setStyle(style)
                                subView.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, uiState.subtitleStyle.effectiveSizeSp)
                                subView.setApplyEmbeddedStyles(true)
                                val bottomFraction = 0.08f + (uiState.subtitleStyle.verticalOffsetPercent / 100f) * 0.4f
                                subView.setBottomPaddingFraction(bottomFraction)
                                lastSubtitleStyle = uiState.subtitleStyle
                            }
                        }
                    },
                    onRelease = { playerView ->
                        playerView.player = null
                        onDetachVideoOutput()
                    },
                    modifier = scaledVideoModifier,
                )
            }
        }

        // Layer 2: Gesture Detection
        if (!isInPip) {
            GestureOverlay(
                isLocked = uiState.isLocked,
                onSingleTap = {
                    if (uiState.isLocked) {
                        isUnlockButtonVisible = true
                        unlockHideJob?.cancel()
                        unlockHideJob = coroutineScope.launch {
                            delay(2500L)
                            isUnlockButtonVisible = false
                        }
                    } else {
                        onSingleTap()
                    }
                },
                onDoubleTapSeek = { delta ->
                    if (zoomScale > 1.05f) {
                        zoomScale = 1.0f
                        panOffset = Offset.Zero
                    } else {
                        val isForward = delta.isPositive()
                        val sec = Math.abs(delta.inWholeSeconds).toInt()
                        val currentSec = if (doubleTapFeedback?.first == isForward) {
                            (doubleTapFeedback?.second ?: 0) + sec
                        } else {
                            sec
                        }
                        doubleTapFeedback = Pair(isForward, currentSec)
                        doubleTapJob?.cancel()
                        doubleTapJob = coroutineScope.launch {
                            delay(800L)
                            doubleTapFeedback = null
                        }
                        onSeekByFast(delta, true)
                    }
                },
                onBrightnessDrag = onBrightnessDrag,
                onVolumeDrag = onVolumeDrag,
                onSeekDrag = onSeekDrag,
                onDragEnd = onDragEnd,
                doubleTapSeekSeconds = uiState.doubleTapSeekSeconds,
                volumeGestureEnabled = uiState.volumeGestureEnabled,
                brightnessGestureEnabled = uiState.brightnessGestureEnabled,
                seekGestureEnabled = uiState.seekGestureEnabled,
                mediaDurationMs = uiState.duration.inWholeMilliseconds,
                onFastForwardStart = {
                    speedBeforeFastForward = uiState.playbackSpeed
                    isFastForwardingActive = true
                    onSetSpeed(2.0f)
                },
                onFastForwardEnd = {
                    isFastForwardingActive = false
                    onSetSpeed(speedBeforeFastForward)
                },
                onTransform = { factor, panDelta ->
                    zoomScale = (zoomScale * factor).coerceIn(1.0f, 3.0f)
                    if (zoomScale > 1.02f) {
                        panOffset = Offset(
                            panOffset.x + panDelta.x,
                            panOffset.y + panDelta.y,
                        )
                        zoomIndicatorVisible = true
                        zoomIndicatorJob?.cancel()
                    }
                },
                onTransformEnd = {
                    if (zoomScale < 1.15f) {
                        zoomScale = 1.0f
                        panOffset = Offset.Zero
                    }
                    zoomIndicatorJob?.cancel()
                    zoomIndicatorJob = coroutineScope.launch {
                        delay(1200L)
                        zoomIndicatorVisible = false
                    }
                },
                onTwoFingerDoubleTap = {
                    onToggleMute()
                    twoFingerMuteFeedback = !uiState.isMuted
                    twoFingerMuteJob?.cancel()
                    twoFingerMuteJob = coroutineScope.launch {
                        delay(1500L)
                        twoFingerMuteFeedback = null
                    }
                },
            )
        }

        // Layer 2.5: Synchronized Subtitle Overlay (above gestures so horizontal swipe and tap-to-inspect work cleanly)
        SubtitleOverlay(
            uiState = uiState,
            modifier = Modifier.fillMaxSize(),
            onPrevCue = onSeekToPreviousSubtitleCue,
            onNextCue = onSeekToNextSubtitleCue,
        )

        // Layer 3: Controls Overlay
        if (!isInPip) {
            PlaybackControls(
                uiState = uiState,
                onBackClick = onBackClick,
                onTogglePlayPause = onTogglePlayPause,
                onSeekTo = onSeekTo,
                onSeekBy = onSeekBy,
                onPlayNext = onPlayNext,
                onPlayPrevious = onPlayPrevious,
                onToggleLock = onToggleLock,
                onShowSheet = onShowSheet,
                onToggleDebugOverlay = onToggleDebugOverlay,
                onToggleAudioMode = onToggleAudioMode,
                onDeleteClick = onDeleteClick,
                onToggleABRepeat = onToggleABRepeat,
                onStepFrame = onStepFrame,
                onTakeScreenshot = onTakeScreenshot,
                onRecordGif = onRecordGif,
                onToggleOrientation = {
                    try {
                        val isLandscape = activity?.resources?.configuration?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                        activity?.requestedOrientation = if (isLandscape) {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        } else {
                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    } catch (_: Throwable) {}
                },
                onEnterPip = onEnterPip,
            )
        }

        // Layer 3.4: YouTube-Style 2.0x Fast Forward Pill
        AnimatedVisibility(
            visible = isFastForwardingActive && !isInPip,
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(150)) + scaleOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "2.0x",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = VideoOverlayAccent,
                    )
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = null,
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Layer 3.45: Screenshot Feedback Pill
        AnimatedVisibility(
            visible = uiState.screenshotFeedback != null && !isInPip,
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = uiState.screenshotFeedback ?: "",
                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }

        // Layer 3.46: Zoom Scale Indicator Pill
        AnimatedVisibility(
            visible = (zoomIndicatorVisible || animatedZoomScale > 1.05f) && !isInPip,
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                onClick = {
                    zoomScale = 1.0f
                    panOffset = Offset.Zero
                },
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Reset Zoom",
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${(animatedZoomScale * 100).toInt()}%",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        // Layer 3.47: Two-Finger Mute Feedback Pill
        AnimatedVisibility(
            visible = twoFingerMuteFeedback != null && !isInPip,
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)),
                shadowElevation = 12.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (twoFingerMuteFeedback == true) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = if (twoFingerMuteFeedback == true) "Muted" else "Unmuted",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        // Layer 3.5: Minimal Floating Unlock Button (Left thumb edge access)
        AnimatedVisibility(
            visible = uiState.isLocked && isUnlockButtonVisible && !isInPip,
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(250)) + scaleOut(tween(250)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 20.dp, end = 24.dp),
        ) {
            Surface(
                onClick = onToggleLock,
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Unlock Controls",
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unlock",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }

        // Layer 3.6: Contextual Orientation Override Pill
        AnimatedVisibility(
            visible = showOrientationOverridePill && !isInPip && !uiState.isLocked,
            enter = fadeIn(tween(250)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(350)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 96.dp),
        ) {
            Surface(
                onClick = {
                    try {
                        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } catch (_: Throwable) {}
                    showOrientationOverridePill = false
                },
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.8f)),
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = "Rotate to Landscape",
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Rotate Landscape",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
            }
        }

        // Volume Indicator HUD
        AnimatedVisibility(
            visible = uiState.volumePercent != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 48.dp),
        ) {
            uiState.volumePercent?.let { vol ->
                val isBoost = vol > 1.0f
                val percentInt = (vol * 100).toInt()
                val boostColor = Color(0xFFFFB300)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    border = if (isBoost) BorderStroke(1.dp, boostColor.copy(alpha = 0.8f)) else null,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = if (isBoost) boostColor else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBoost) "BOOST $percentInt%" else "$percentInt%",
                            color = if (isBoost) boostColor else Color.White,
                            fontWeight = if (isBoost) FontWeight.Bold else FontWeight.Medium,
                            style = LumioTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        // Brightness Indicator HUD
        AnimatedVisibility(
            visible = uiState.brightnessPercent != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 48.dp),
        ) {
            uiState.brightnessPercent?.let { bright ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(imageVector = Icons.Default.BrightnessMedium, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "${(bright * 100).toInt()}%", color = Color.White, style = LumioTheme.typography.bodyMedium)
                }
            }
        }

        // YouTube-style curved side ripple background
        AnimatedVisibility(
            visible = doubleTapFeedback != null && !isInPip,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.fillMaxSize(),
        ) {
            doubleTapFeedback?.let { (isForward, _) ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.42f)
                            .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                            .clip(
                                if (isForward) {
                                    RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50)
                                } else {
                                    RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)
                                }
                            )
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (isForward) {
                                        listOf(Color.Transparent, VideoOverlayAccent.copy(alpha = 0.22f))
                                    } else {
                                        listOf(VideoOverlayAccent.copy(alpha = 0.22f), Color.Transparent)
                                    }
                                )
                            )
                    )
                }
            }
        }

        // Double-Tap Seek Indicator HUD
        AnimatedVisibility(
            visible = doubleTapFeedback != null && !isInPip,
            enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(120)),
            exit = scaleOut(tween(180)) + fadeOut(tween(180)),
            modifier = Modifier
                .align(if (doubleTapFeedback?.first == true) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 40.dp),
        ) {
            doubleTapFeedback?.let { (isForward, seconds) ->
                Surface(
                    shape = if (isForward) {
                        RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp, topEnd = 24.dp, bottomEnd = 24.dp)
                    } else {
                        RoundedCornerShape(topEnd = 48.dp, bottomEnd = 48.dp, topStart = 24.dp, bottomStart = 24.dp)
                    },
                    color = Color.Black.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, VideoOverlayAccent.copy(alpha = 0.7f)),
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 26.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                            contentDescription = null,
                            tint = VideoOverlayAccent,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${if (isForward) "+" else "-"}${seconds}s",
                            color = Color.White,
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = TimeFormatter.formatDuration(uiState.currentPosition.inWholeMilliseconds),
                            color = VideoOverlayAccent,
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        // Horizontal Seek Drag HUD
        AnimatedVisibility(
            visible = uiState.seekPreviewPosition != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            uiState.seekPreviewPosition?.let { previewPos ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = TimeFormatter.formatDuration(previewPos.inWholeMilliseconds),
                        color = Color.White,
                        style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                    val diffMs = uiState.seekPreviewDeltaMs ?: (previewPos.inWholeMilliseconds - uiState.currentPosition.inWholeMilliseconds)
                    val diffSec = diffMs / 1000
                    if (diffSec != 0L) {
                        Text(
                            text = "[${if (diffSec > 0) "+" else ""}${diffSec}s]",
                            color = VideoOverlayAccent,
                            style = LumioTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }

        // Debug Overlay HUD (Stats for Nerds)
        AnimatedVisibility(
            visible = uiState.debugOverlayEnabled && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            DebugOverlayHud(
                uiState = uiState,
                onClose = onToggleDebugOverlay,
            )
        }

        // Resume Prompt Floating Card
        AnimatedVisibility(
            visible = uiState.resumePromptPositionMs != null && !uiState.isLocked && !isInPip,
            enter = fadeIn(tween(200)) + slideInVertically(tween(250)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(250)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
                .padding(horizontal = 16.dp),
        ) {
            uiState.resumePromptPositionMs?.let { resumeMs ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.5f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column {
                            Text(
                                text = "Resume playback?",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = "From ${TimeFormatter.formatDuration(resumeMs)}",
                                style = LumioTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                        }
                        Button(
                            onClick = onResumePlayback,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VideoOverlayAccent,
                                contentColor = Color.Black,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Resume",
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        OutlinedButton(
                            onClick = onStartOver,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Start Over",
                                style = LumioTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }

        // Error Recovery Overlay
        if (!isInPip) {
            uiState.error?.let { err ->
                ErrorRecoveryCard(
                    error = err,
                    onRetry = { onSeekTo(uiState.currentPosition) },
                    onTrySoftwareDecoder = { onShowSheet(ActiveSheet.DECODER) },
                    onViewDiagnostics = { onShowSheet(ActiveSheet.MEDIA_INFO) },
                    onRemoveFromLibrary = onDeleteClick,
                )
            }
        }
    }
}

@Composable
private fun AudioPlaybackSurface(
    mediaItem: MediaItem,
    isPlaying: Boolean,
    trackInfo: org.lumio.core.model.playback.TrackInfo? = null,
    onShowInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = LumioTheme.colors.background.luminance() < 0.5f
    val surfaceColors = if (isDark) {
        listOf(
            LumioTheme.colors.primary.copy(alpha = 0.25f),
            LumioTheme.colors.surfaceContainerLowest,
            Color.Black,
        )
    } else {
        listOf(
            LumioTheme.colors.primary.copy(alpha = 0.12f),
            LumioTheme.colors.surfaceContainerLowest,
            LumioTheme.colors.background,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = surfaceColors,
                    radius = 1200f,
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val uri = mediaItem.uri.ifBlank { mediaItem.path }
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(if (uri.isNotBlank()) uri else null)
                            .crossfade(true)
                            .build(),
                        contentDescription = mediaItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary.copy(alpha = 0.35f),
                        modifier = Modifier.size(72.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val qualityInfo = remember(mediaItem, trackInfo) {
                AudioQualityResolver.resolve(mediaItem, trackInfo)
            }
            AudioQualityBadge(
                qualityInfo = qualityInfo,
                onClick = onShowInfo,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            val subtitle = buildString {
                mediaItem.artist?.let { append(it) }
                if (!mediaItem.artist.isNullOrBlank() && !mediaItem.album.isNullOrBlank()) {
                    append(" • ")
                }
                mediaItem.album?.let { append(it) }
            }
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodyLarge,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DebugOverlayHud(
    uiState: PlayerUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.88f)),
        border = BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.5f)),
        modifier = modifier
            .padding(top = 56.dp, start = 16.dp)
            .widthIn(max = 300.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "STATS FOR NERDS",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = VideoOverlayAccent,
                )
                IconButton(onClick = onClose, modifier = Modifier.size(20.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close HUD",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val item = uiState.mediaItem
            val videoTrack = uiState.tracksState.videoTracks.firstOrNull()
            val audioTrack = uiState.tracksState.audioTracks.firstOrNull()

            val res = videoTrack?.let { "${it.width}x${it.height}" }
                ?: item?.formattedResolution
                ?: if (item?.width != null && item?.height != null) "${item.width}x${item.height}" else if (item?.isAudio == true) "Audio Only" else "Auto"
            val fps = videoTrack?.frameRate?.let { "%.2f".format(it) } ?: item?.frameRate?.let { "%.2f".format(it) } ?: "Variable"
            val vCodec = videoTrack?.codec?.substringAfterLast('.') ?: item?.videoCodec ?: if (item?.isAudio == true) "None" else "Auto"
            val aCodec = audioTrack?.codec?.substringAfterLast('.') ?: item?.audioCodec ?: if (item?.isAudio == true) (item.mimeType ?: "Audio") else "Auto"
            val channels = audioTrack?.channels?.let { "${it}ch" } ?: "Stereo"
            val sampleRate = audioTrack?.sampleRate?.let { "${it / 1000}kHz" } ?: "48kHz"
            val speed = "${uiState.playbackSpeed}x"
            val bufferAheadMs = (uiState.bufferedPosition - uiState.currentPosition).inWholeMilliseconds.coerceAtLeast(0L)
            val bufferAheadSec = "%.1fs".format(bufferAheadMs / 1000.0)
            val stateName = when (uiState.playbackState) {
                is PlaybackState.Ready -> if (uiState.isPlaying) "Playing" else "Paused"
                PlaybackState.Buffering -> "Buffering"
                PlaybackState.Ended -> "Ended"
                else -> "Idle"
            }

            DebugRow(label = "State", value = stateName)
            DebugRow(label = "Resolution", value = res)
            DebugRow(label = "FPS", value = fps)
            DebugRow(label = "Video Codec", value = vCodec)
            DebugRow(label = "Audio Codec", value = "$aCodec ($channels, $sampleRate)")
            DebugRow(label = "Speed", value = speed)
            DebugRow(label = "Buffer Ahead", value = bufferAheadSec)
            DebugRow(label = "Aspect Ratio", value = uiState.resizeMode.label)
            DebugRow(label = "Seek Step", value = "${uiState.doubleTapSeekSeconds}s")
        }
    }
}

@Composable
private fun DebugRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = Color.White.copy(alpha = 0.6f),
        )
        Text(
            text = value,
            style = LumioTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
            ),
            color = Color.White,
        )
    }
}
