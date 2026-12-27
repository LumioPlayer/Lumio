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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import org.lumio.core.designsystem.theme.LumioCyan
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import org.lumio.core.platform.util.findActivity
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.material.icons.filled.PlayArrow
import org.lumio.core.designsystem.theme.LumioMotion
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
import org.lumio.core.model.media.hasAudioExtension
import org.lumio.core.model.media.hasVideoExtension
import org.lumio.media.playback.api.PlaybackState
import org.lumio.feature.player.component.AspectRatioSheet
import org.lumio.feature.player.component.AudioQualityBadge
import org.lumio.feature.player.component.AudioTrackSheet
import org.lumio.feature.player.component.ChannelListSheet
import org.lumio.feature.player.component.CastRemotePanel
import org.lumio.feature.player.component.CastRemoteSheet
import org.lumio.feature.player.component.GestureOverlay
import org.lumio.feature.player.component.LumioAudioPlayer
import org.lumio.feature.player.component.LyricsSheet
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.component.PlaybackControls
import org.lumio.feature.player.component.QueueSheet
import org.lumio.feature.player.component.SleepTimerBottomSheet
import org.lumio.core.model.playback.AudioQualityResolver
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.feature.player.component.SpeedSheet
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.ui.CaptionStyleCompat
import org.lumio.feature.player.component.AudioOutputSheet
import org.lumio.feature.player.component.DecoderSheet
import org.lumio.feature.player.component.EqualizerSheet
import org.lumio.feature.player.component.MoreOptionsSheet
import org.lumio.feature.player.component.SubtitleOverlay
import org.lumio.feature.player.component.SubtitleTrackModal
import org.lumio.feature.player.component.SubtitleTrackSheet
import org.lumio.feature.player.model.PlayerAction
import org.lumio.feature.player.presentation.ExternalDisplayManager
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
    startOver: Boolean = false,
    suppressResumePrompt: Boolean = false,
    queueIds: List<String>? = null,
    onSearchClick: () -> Unit = {},
    onAudioModeMinimized: (() -> Unit)? = null,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mediaItemId, initialIsAudio, startOver, suppressResumePrompt, queueIds) {
        if (initialIsAudio == true) {
            viewModel.setAudioMode(true)
        } else if (initialIsAudio == false) {
            viewModel.setAudioMode(false)
        }
        val callerMime = if (initialIsAudio == false) "video/*" else if (initialIsAudio == true) "audio/*" else null
        viewModel.loadMedia(
            mediaItemId = mediaItemId,
            startOver = startOver,
            suppressResumePrompt = suppressResumePrompt,
            callerMimeType = callerMime,
            queueIds = queueIds,
        )
    }

    val isMediaMatch = uiState.mediaItem?.let {
        it.id == mediaItemId || it.uri == mediaItemId || it.path == mediaItemId
    } ?: false

    val isAudio = if (initialIsAudio == false) {
        false
    } else if (initialIsAudio == true) {
        true
    } else if (uiState.forceAudioMode) {
        true
    } else if (uiState.mediaItem != null) {
        uiState.mediaItem?.isAudio == true
    } else if (mediaItemId.hasVideoExtension) {
        false
    } else {
        mediaItemId.hasAudioExtension
    }

    val handleBack = {
        if (!isAudio) {
            viewModel.stopVideo()
            onBackClick()
        } else {
            if (onAudioModeMinimized != null) {
                onAudioModeMinimized()
            } else {
                onBackClick()
            }
        }
    }

    // Top-level BackHandler for both audio and video playback
    BackHandler(enabled = isAudio || !uiState.isLocked) {
        handleBack()
    }

    var dragStartPosMs by remember { mutableStateOf<Long?>(null) }
    var scrubPositionMs by remember { mutableStateOf<Long?>(null) }
    var wasPlayingBeforeScrub by remember { mutableStateOf(false) }
    var activePlayerView by remember { mutableStateOf<androidx.media3.ui.PlayerView?>(null) }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val externalDisplayManager = remember(context) {
        ExternalDisplayManager(
            context = context,
            onDisplayConnected = { display, presentationPlayerView ->
                viewModel.onExternalDisplayConnected(display.name, presentationPlayerView)
            },
            onDisplayDisconnected = {
                viewModel.onExternalDisplayDisconnected(activePlayerView)
            },
        )
    }

    DisposableEffect(externalDisplayManager) {
        externalDisplayManager.start()
        onDispose {
            externalDisplayManager.stop()
        }
    }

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
        } else {
            viewModel.onConsentDeleteCancelled()
        }
        itemPendingConsentDelete = null
    }

    var showDeleteConfirmationDialog by remember { mutableStateOf(false) }

    val executeDelete = {
        showDeleteConfirmationDialog = true
    }

    if (showDeleteConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmationDialog = false },
            shape = LumioTheme.customShapes.cardLarge,
            containerColor = LumioTheme.colors.surfaceContainerHigh,
            title = {
                Text(
                    text = "Delete Video?",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                )
            },
            text = {
                Text(
                    text = "This file will be permanently deleted from your device storage.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmationDialog = false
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
                    },
                ) {
                    Text("Delete", color = LumioTheme.colors.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmationDialog = false },
                ) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
        )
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
        val initialBrightness = PlayerViewModel.lastSessionBrightness ?: run {
            try {
                val sysInt = android.provider.Settings.System.getInt(
                    context.contentResolver,
                    android.provider.Settings.System.SCREEN_BRIGHTNESS,
                    128,
                )
                (sysInt / 255f).coerceIn(0.01f, 1.0f)
            } catch (_: Throwable) {
                0.5f
            }
        }
        viewModel.onBrightnessChanged(initialBrightness)
        viewModel.onBrightnessChanged(null)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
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
                positionStream = viewModel.positionStream,
                positionProvider = { viewModel.positionStream.value },
                onBackClick = handleBack,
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
            uiState.error?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LumioTheme.colors.background.copy(alpha = 0.90f))
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ErrorRecoveryCard(
                        error = err,
                        onRetry = { viewModel.seekTo(viewModel.positionStream.value) },
                        onTrySoftwareDecoder = { viewModel.showSheet(ActiveSheet.DECODER) },
                        onViewDiagnostics = { viewModel.showSheet(ActiveSheet.MEDIA_INFO) },
                        onRemoveFromLibrary = executeDelete,
                    )
                }
            }
        } else {
            PlayerScreen(
                uiState = uiState,
                positionStream = viewModel.positionStream,
                positionProvider = { viewModel.positionStream.value },
                onCastClick = {},
                onAction = { action ->
                    when (action) {
                        PlayerAction.Back -> handleBack()
                        PlayerAction.TogglePlayPause -> viewModel.togglePlayPause()
                        is PlayerAction.SeekTo -> viewModel.seekTo(action.position)
                        is PlayerAction.SeekBy -> viewModel.seekBy(action.delta)
                        is PlayerAction.SeekByFast -> viewModel.seekBy(action.delta, fastSync = action.fast)
                        PlayerAction.PlayNext -> viewModel.playNext()
                        PlayerAction.PlayPrevious -> viewModel.playPrevious()
                        PlayerAction.ToggleLock -> viewModel.toggleLock()
                        is PlayerAction.ShowSheet -> viewModel.showSheet(action.sheet)
                        PlayerAction.DismissSheet -> viewModel.dismissSheet()
                        is PlayerAction.SetSpeed -> viewModel.setSpeed(action.speed)
                        is PlayerAction.AttachVideoOutput -> {
                            activePlayerView = action.surface as? androidx.media3.ui.PlayerView
                            viewModel.attachVideoOutput(action.surface)
                        }
                        PlayerAction.DetachVideoOutput -> {
                            activePlayerView = null
                            viewModel.detachVideoOutput()
                        }
                        PlayerAction.SingleTap -> viewModel.toggleControlsVisibility()
                        is PlayerAction.BrightnessDrag -> {
                            val current = uiState.brightnessPercent ?: uiState.currentBrightness ?: 0.5f
                            val next = (current + action.delta).coerceIn(-0.50f, 1f)
                            if ((next <= 0.01f && current > 0.01f) ||
                                (next >= -0.01f && current < -0.01f) ||
                                (next <= -0.48f && current > -0.48f) ||
                                (next >= 0.98f && current < 0.98f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.onBrightnessChanged(next)
                        }
                        is PlayerAction.VolumeDrag -> {
                            val current = uiState.volumePercent ?: uiState.currentVolume
                            val maxVolume = (uiState.volumeBoostLimit / 100f).coerceAtLeast(1.0f)
                            val next = (current + action.delta).coerceIn(0f, maxVolume)
                            if ((next <= 0.01f && current > 0.01f) ||
                                (current <= 1.0f && next > 1.0f) ||
                                (current > 1.0f && next <= 1.0f) ||
                                (next >= maxVolume - 0.01f && current < maxVolume - 0.01f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.onVolumeChanged(next)
                        }
                        is PlayerAction.SeekDrag -> {
                            val startPos = dragStartPosMs ?: viewModel.positionStream.value.inWholeMilliseconds.also {
                                dragStartPosMs = it
                                wasPlayingBeforeScrub = uiState.isPlaying
                                if (wasPlayingBeforeScrub) {
                                    viewModel.pause()
                                }
                            }
                            val newPos = (startPos + action.positionMs).coerceIn(0L, uiState.duration.inWholeMilliseconds)
                            scrubPositionMs = newPos
                            viewModel.onSeekPreview(newPos.milliseconds, action.positionMs, liveFrame = true)
                        }
                        PlayerAction.DragEnd -> {
                            val target = scrubPositionMs?.milliseconds ?: uiState.seekPreviewPosition
                            target?.let { viewModel.seekTo(it, fastSync = false) }
                            if (wasPlayingBeforeScrub) {
                                viewModel.play()
                                wasPlayingBeforeScrub = false
                            }
                            viewModel.onBrightnessChanged(null)
                            viewModel.onVolumeChanged(null)
                            viewModel.onSeekPreview(null)
                            dragStartPosMs = null
                            scrubPositionMs = null
                        }
                        PlayerAction.DragCancel -> {
                            dragStartPosMs?.let { viewModel.seekTo(it.milliseconds, fastSync = false) }
                            if (wasPlayingBeforeScrub) {
                                viewModel.play()
                                wasPlayingBeforeScrub = false
                            }
                            viewModel.onBrightnessChanged(null)
                            viewModel.onVolumeChanged(null)
                            viewModel.onSeekPreview(null)
                            dragStartPosMs = null
                            scrubPositionMs = null
                        }
                        PlayerAction.ToggleDebugOverlay -> viewModel.toggleDebugOverlay()
                        PlayerAction.ToggleAudioMode -> {
                            viewModel.toggleAudioMode()
                            if (onAudioModeMinimized != null) {
                                onAudioModeMinimized()
                            } else {
                                handleBack()
                            }
                        }
                        PlayerAction.DeleteClick -> executeDelete()
                        PlayerAction.ToggleABRepeat -> viewModel.toggleABRepeat()
                        PlayerAction.ResumePlayback -> viewModel.resumePlayback()
                        PlayerAction.StartOver -> viewModel.startOverPlayback()
                        PlayerAction.EnterPip -> viewModel.prepareForPip()
                        is PlayerAction.PipModeChanged -> viewModel.setPipMode(action.inPip)
                        is PlayerAction.StepFrame -> viewModel.stepFrame(action.frames)
                        PlayerAction.TakeScreenshot -> viewModel.captureScreenshot(context)
                        PlayerAction.RecordGif -> viewModel.recordGif(context)
                        PlayerAction.ToggleMute -> viewModel.toggleMute()
                        PlayerAction.ToggleNightMode -> {
                            val current = uiState.brightnessPercent ?: uiState.currentBrightness ?: 0.5f
                            if (current < 0f) {
                                viewModel.onBrightnessChanged(null)
                            } else {
                                viewModel.onBrightnessChanged(-0.25f)
                            }
                        }
                        is PlayerAction.ToggleQuickAction -> viewModel.toggleQuickAction(action.action)
                        PlayerAction.SeekToPreviousSubtitleCue -> viewModel.seekToPreviousSubtitleCue()
                        PlayerAction.SeekToNextSubtitleCue -> viewModel.seekToNextSubtitleCue()
                        is PlayerAction.SelectResizeMode -> viewModel.setResizeMode(action.mode)
                        PlayerAction.CycleResizeMode -> viewModel.cycleResizeMode()
                        PlayerAction.ToggleRemainingTime -> viewModel.toggleRemainingTime()
                        is PlayerAction.SeekPreview -> viewModel.onSeekPreview(action.position, action.deltaMs, liveFrame = true)
                        is PlayerAction.SelectSubtitleTrack -> viewModel.selectSubtitleTrack(action.trackId)
                        is PlayerAction.SelectAudioOutputDevice -> viewModel.selectAudioOutputDevice(action.device)
                        is PlayerAction.SetSleepTimer -> viewModel.setSleepTimer(action.minutes)
                        is PlayerAction.SelectAudioTrack -> viewModel.selectAudioTrack(action.trackId)
                        is PlayerAction.AdjustAudioDelay -> viewModel.adjustAudioDelay(action.deltaMs)
                        PlayerAction.ResetAudioDelay -> viewModel.resetAudioDelay()
                        is PlayerAction.SetMenuOpen -> viewModel.setMenuOpen(action.isOpen)
                        PlayerAction.CycleDecoderPriority -> viewModel.cycleDecoderPriority()
                        PlayerAction.ToggleSubtitles -> viewModel.toggleSubtitles()
                        PlayerAction.ResetControlsHide -> viewModel.resetControlsHideTimer()
                        is PlayerAction.SetActiveSyncMode -> viewModel.setActiveSyncMode(action.mode)
                        is PlayerAction.AdjustActiveSync -> viewModel.adjustActiveSync(action.deltaMs)
                        PlayerAction.ResetActiveSync -> viewModel.resetActiveSync()
                        PlayerAction.StartCasting -> viewModel.startCastingCurrentMedia()
                        PlayerAction.StopCasting -> viewModel.stopCasting()
                        is PlayerAction.SetVolume -> viewModel.setSystemVolume(action.fraction)
                    }
                },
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
                    onOpenFloatingSync = {
                        viewModel.dismissSheet()
                        viewModel.setActiveSyncMode(SyncAdjustmentMode.AUDIO)
                    },
                    onTrackSelect = viewModel::selectAudioTrack,
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.SUBTITLE_TRACKS -> {
                SubtitleTrackModal(
                    uiState = uiState,
                    onTrackSelect = viewModel::selectSubtitleTrack,
                    onSecondaryTrackSelect = viewModel::selectSecondarySubtitleTrack,
                    onAddSubtitleClick = {
                        subtitlePickerLauncher.launch(arrayOf("*/*"))
                    },
                    onAdjustDelay = viewModel::adjustSubtitleDelay,
                    onResetDelay = viewModel::resetSubtitleDelay,
                    onOpenFullSettings = {
                        viewModel.showSheet(ActiveSheet.SUBTITLE_STYLES)
                    },
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.SUBTITLE_STYLES -> {
                SubtitleTrackSheet(
                    uiState = uiState,
                    initialTab = 2,
                    audioDelayMs = uiState.audioDelayMs,
                    onAdjustAudioDelay = viewModel::adjustAudioDelay,
                    onResetAudioDelay = viewModel::resetAudioDelay,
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
                    onOpenFloatingSync = { mode ->
                        viewModel.dismissSheet()
                        viewModel.setActiveSyncMode(mode)
                    },
                    onSearchOnlineSubtitles = viewModel::searchOnlineSubtitles,
                    onDownloadOnlineSubtitle = { sub -> viewModel.downloadAndApplySubtitle(context, sub) },
                    onDismiss = viewModel::dismissSheet,
                )
            }
            ActiveSheet.ONLINE_SUBTITLES -> {
                SubtitleTrackSheet(
                    uiState = uiState,
                    initialTab = 1,
                    audioDelayMs = uiState.audioDelayMs,
                    onAdjustAudioDelay = viewModel::adjustAudioDelay,
                    onResetAudioDelay = viewModel::resetAudioDelay,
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
                    onOpenFloatingSync = { mode ->
                        viewModel.dismissSheet()
                        viewModel.setActiveSyncMode(mode)
                    },
                    onSearchOnlineSubtitles = viewModel::searchOnlineSubtitles,
                    onDownloadOnlineSubtitle = { sub -> viewModel.downloadAndApplySubtitle(context, sub) },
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
                    currentPosition = viewModel.positionStream.value,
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
                        viewModel.dismissSheet()
                        viewModel.toggleAudioMode()
                        if (onAudioModeMinimized != null) {
                            onAudioModeMinimized()
                        } else {
                            handleBack()
                        }
                    },
                    onSelectAudioOutput = { viewModel.showSheet(ActiveSheet.AUDIO_OUTPUT) },
                    onCastSampleMp4 = viewModel::castSampleMp4,
                    onSelectSpeed = { viewModel.showSheet(ActiveSheet.SPEED) },
                    onSelectSubtitleSettings = { viewModel.showSheet(ActiveSheet.SUBTITLE_STYLES) },
                    onSelectAudioTracks = { viewModel.showSheet(ActiveSheet.AUDIO_TRACKS) },
                    onSelectEqualizer = { viewModel.showSheet(ActiveSheet.EQUALIZER) },
                    onDismiss = viewModel::dismissSheet,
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
            ActiveSheet.CHANNELS -> {
                ChannelListSheet(
                    channels = uiState.queue,
                    currentIndex = uiState.currentIndex,
                    onChannelSelect = { index ->
                        viewModel.playQueueIndex(index)
                    },
                    onDismiss = viewModel::dismissSheet,
                    isPlaying = uiState.isPlaying,
                    playlistTitle = uiState.mediaItem?.album ?: "Channels",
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
    onAction: (PlayerAction) -> Unit,
    positionStream: kotlinx.coroutines.flow.StateFlow<kotlin.time.Duration>? = null,
    positionProvider: () -> Duration = { uiState.currentPosition },
    onCastClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val componentActivity = context.findActivity() as? androidx.activity.ComponentActivity
    val isActivityInPip = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
        activity?.isInPictureInPictureMode == true
    } else false
    val isInPip = uiState.isInPipMode || isActivityInPip

    DisposableEffect(componentActivity) {
        if (componentActivity == null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            return@DisposableEffect onDispose {}
        }
        val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
            onAction(PlayerAction.PipModeChanged(info.isInPictureInPictureMode))
        }
        componentActivity.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            componentActivity.removeOnPictureInPictureModeChangedListener(listener)
        }
    }

    val coroutineScope = rememberCoroutineScope()

    var doubleTapFeedback by remember { mutableStateOf<Pair<Boolean, Int>?>(null) }
    var lastDoubleTapDirection by remember { mutableStateOf<Boolean?>(null) }
    var lastDoubleTapSeconds by remember { mutableStateOf(10) }

    LaunchedEffect(doubleTapFeedback) {
        doubleTapFeedback?.let { (isForward, seconds) ->
            lastDoubleTapDirection = isForward
            lastDoubleTapSeconds = seconds
        }
    }
    var doubleTapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var isFastForwardingActive by remember { mutableStateOf(false) }
    var speedBeforeFastForward by remember { mutableStateOf(1.0f) }

    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var zoomIndicatorVisible by remember { mutableStateOf(false) }
    var zoomIndicatorJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var twoFingerMuteFeedback by remember { mutableStateOf<Boolean?>(null) }
    var twoFingerMuteJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var activePlayerView by remember { mutableStateOf<PlayerView?>(null) }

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

    LaunchedEffect(containerSize) {
        if (zoomScale > 1.0f && containerSize.width > 0 && containerSize.height > 0) {
            val maxPanX = (containerSize.width * (zoomScale - 1f)) / 2f
            val maxPanY = (containerSize.height * (zoomScale - 1f)) / 2f
            panOffset = Offset(
                x = panOffset.x.coerceIn(-maxPanX, maxPanX),
                y = panOffset.y.coerceIn(-maxPanY, maxPanY),
            )
        }
    }

    // Dynamic orientation management with physical sensor auto-recovery
    var lastOrientedMediaId by remember { mutableStateOf<String?>(null) }
    val rawW = uiState.videoWidth?.takeIf { it > 0 } ?: uiState.mediaItem?.width ?: 0
    val rawH = uiState.videoHeight?.takeIf { it > 0 } ?: uiState.mediaItem?.height ?: 0
    val rotation = uiState.videoRotation ?: 0
    val (effW, effH) = if (rotation == 90 || rotation == 270) (rawH to rawW) else (rawW to rawH)
    val currentMediaId = uiState.mediaItem?.id

    DisposableEffect(Unit) {
        onDispose {
            try {
                activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(currentMediaId, effW, effH, uiState.isCastingMedia) {
        if (!uiState.isCastingMedia && uiState.mediaItem?.isAudio != true && currentMediaId != null && effW > 0 && effH > 0 && lastOrientedMediaId != currentMediaId) {
            lastOrientedMediaId = currentMediaId
            try {
                if (!isInPip && activity?.isInPictureInPictureMode != true && activity?.isInMultiWindowMode != true) {
                    val targetOrientation = if (effW > effH) {
                        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else if (effH > effW) {
                        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    } else {
                        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                    activity?.requestedOrientation = targetOrientation
                }
            } catch (_: Throwable) {}
        }
    }

    LaunchedEffect(uiState.isCastingMedia) {
        if (uiState.isCastingMedia) {
            try {
                if (!isInPip && activity?.isInPictureInPictureMode != true && activity?.isInMultiWindowMode != true) {
                    activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            } catch (_: Throwable) {}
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
            onAction(PlayerAction.Back)
        }
    }

    // Synchronize actual window screen brightness
    LaunchedEffect(uiState.currentBrightness) {
        activity?.window?.let { window ->
            val brightness = uiState.currentBrightness
            if (brightness != null) {
                val layoutParams = window.attributes
                layoutParams.screenBrightness = brightness.coerceIn(0.01f, 1.0f)
                window.attributes = layoutParams
            }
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
        } else {
            activity?.window?.let { window ->
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Throwable) {}
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_SPACE,
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            onAction(PlayerAction.TogglePlayPause)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                            if (!uiState.isPlaying) onAction(PlayerAction.TogglePlayPause)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                            if (uiState.isPlaying) onAction(PlayerAction.TogglePlayPause)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                        android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> {
                            onAction(PlayerAction.SeekBy((-10).seconds))
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                        android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                            onAction(PlayerAction.SeekBy(10.seconds))
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                            onAction(PlayerAction.VolumeDrag(0.05f))
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onAction(PlayerAction.VolumeDrag(-0.05f))
                            true
                        }
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER -> {
                            onAction(PlayerAction.SingleTap)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_M -> {
                            onAction(PlayerAction.ToggleMute)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_F,
                        android.view.KeyEvent.KEYCODE_R -> {
                            onAction(PlayerAction.CycleResizeMode)
                            true
                        }
                        android.view.KeyEvent.KEYCODE_S -> {
                            onAction(PlayerAction.ToggleSubtitles)
                            true
                        }
                        else -> false
                    }
                } else false
            },
    ) {
        // Layer 1: Media Surface (Audio Artwork when forceAudioMode is explicitly requested or media is audio, else Video PlayerView)
        if (uiState.forceAudioMode || uiState.mediaItem?.isAudio == true) {
            uiState.mediaItem?.let { item ->
                AudioPlaybackSurface(
                    mediaItem = item,
                    isPlaying = uiState.isPlaying,
                    trackInfo = uiState.tracksState.selectedAudioTrack ?: uiState.tracksState.audioTracks.firstOrNull(),
                    onShowInfo = { onAction(PlayerAction.ShowSheet(ActiveSheet.MEDIA_INFO)) },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it },
                contentAlignment = Alignment.Center,
            ) {
                // Layer 0.8: True Pitch Black OLED Backing (infinite contrast)


                val videoModifier = when (uiState.resizeMode) {
                    VideoResizeMode.RATIO_16_9 -> Modifier.fillMaxSize().wrapContentSize().aspectRatio(16f / 9f)
                    VideoResizeMode.RATIO_4_3 -> Modifier.fillMaxSize().wrapContentSize().aspectRatio(4f / 3f)
                    VideoResizeMode.ORIGINAL -> {
                        val w = uiState.mediaItem?.width ?: uiState.tracksState.videoTracks.firstOrNull()?.width
                        val h = uiState.mediaItem?.height ?: uiState.tracksState.videoTracks.firstOrNull()?.height
                        if (w != null && h != null && h > 0) {
                            Modifier.fillMaxSize().wrapContentSize().aspectRatio(w.toFloat() / h.toFloat())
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

                if (uiState.isExternalDisplayConnected || uiState.isCastingMedia) {
                    Box(
                        modifier = scaledVideoModifier
                            .fillMaxSize()
                            .background(Color(0xFF050505)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artworkUri = uiState.mediaItem?.path?.ifBlank { uiState.mediaItem?.uri } ?: uiState.mediaItem?.uri ?: ""
                        if (artworkUri.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(artworkUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(0.28f)
                                    .blur(32.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF050505).copy(alpha = 0.70f),
                                            Color(0xFF050505).copy(alpha = 0.92f),
                                        ),
                                    ),
                                ),
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, LumioCyan.copy(alpha = 0.40f)),
                                modifier = Modifier.padding(bottom = 20.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CastConnected,
                                        contentDescription = null,
                                        tint = LumioCyan,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Casting to ${uiState.castDeviceName ?: "TV"}",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .widthIn(max = 380.dp)
                                    .aspectRatio(16f / 9f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = 1.12f
                                            scaleY = 1.12f
                                        }
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    LumioCyan.copy(alpha = 0.25f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LumioTheme.colors.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, LumioCyan.copy(alpha = 0.35f)),
                                    shadowElevation = 8.dp,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    if (artworkUri.isNotBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(artworkUri)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = uiState.mediaItem?.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Cast,
                                                contentDescription = null,
                                                tint = LumioCyan.copy(alpha = 0.6f),
                                                modifier = Modifier.size(48.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    key(uiState.videoSurfaceGeneration) {
                        var lastResizeMode by remember { mutableStateOf<VideoResizeMode?>(null) }

                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    artworkDisplayMode = PlayerView.ARTWORK_DISPLAY_MODE_OFF
                                    val isBitmapSub = !uiState.isExternalSubtitleActive && uiState.tracksState.selectedSubtitleTrack?.isBitmap == true
                                    subtitleView?.visibility = if (isBitmapSub) android.view.View.VISIBLE else android.view.View.GONE
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    activePlayerView = this
                                    if (isAttachedToWindow) {
                                        onAction(PlayerAction.AttachVideoOutput(this))
                                    } else {
                                        post {
                                            if (activePlayerView == this) {
                                                onAction(PlayerAction.AttachVideoOutput(this))
                                            }
                                        }
                                    }
                                }
                            },
                            update = { playerView ->
                                activePlayerView = playerView
                                val isBitmapSub = !uiState.isExternalSubtitleActive && uiState.tracksState.selectedSubtitleTrack?.isBitmap == true
                                playerView.subtitleView?.visibility = if (isBitmapSub) android.view.View.VISIBLE else android.view.View.GONE
                                if (playerView.player == null) {
                                    onAction(PlayerAction.AttachVideoOutput(playerView))
                                }
                                val contentFrame = playerView.findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                                if (lastResizeMode != uiState.resizeMode) {
                                    when (uiState.resizeMode) {
                                        VideoResizeMode.FIT -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            val w = uiState.mediaItem?.width ?: uiState.tracksState.videoTracks.firstOrNull()?.width ?: 0
                                            val h = uiState.mediaItem?.height ?: uiState.tracksState.videoTracks.firstOrNull()?.height ?: 0
                                            if (w > 0 && h > 0) {
                                                contentFrame?.setAspectRatio(w.toFloat() / h.toFloat())
                                            }
                                        }
                                        VideoResizeMode.FILL -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        }
                                        VideoResizeMode.CROP -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        }
                                        VideoResizeMode.RATIO_16_9 -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            contentFrame?.setAspectRatio(16f / 9f)
                                        }
                                        VideoResizeMode.RATIO_4_3 -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            contentFrame?.setAspectRatio(4f / 3f)
                                        }
                                        VideoResizeMode.ORIGINAL -> {
                                            playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            val w = uiState.mediaItem?.width ?: uiState.tracksState.videoTracks.firstOrNull()?.width ?: 0
                                            val h = uiState.mediaItem?.height ?: uiState.tracksState.videoTracks.firstOrNull()?.height ?: 0
                                            if (w > 0 && h > 0) {
                                                contentFrame?.setAspectRatio(w.toFloat() / h.toFloat())
                                            }
                                        }
                                    }
                                    lastResizeMode = uiState.resizeMode
                                }
                            },
                            onRelease = { playerView ->
                                if (activePlayerView == playerView) {
                                    activePlayerView = null
                                    playerView.player = null
                                    onAction(PlayerAction.DetachVideoOutput)
                                }
                            },
                            modifier = scaledVideoModifier,
                        )
                    }
                }
            }
        }

        // Layer 1.5: Software Night Dimmer Scrim (<0% sub-zero brightness)
        val activeBrightness = uiState.brightnessPercent ?: uiState.currentBrightness ?: 0.5f
        if (activeBrightness < 0f && (uiState.brightnessPercent != null || uiState.currentBrightness != null) && !isInPip) {
            val scrimAlpha = ((-activeBrightness / 0.50f) * 0.75f).coerceIn(0f, 0.75f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha)),
            )
        }

        // Layer 2: Gesture Detection
        // While casting, gestures would drive the paused local engine (scrub a frozen clock,
        // change the phone's brightness) instead of the TV. The remote panel owns input then.
        if (!isInPip && !uiState.isCastingMedia) {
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
                    } else if (uiState.activeSheet != ActiveSheet.NONE) {
                        onAction(PlayerAction.DismissSheet)
                    } else {
                        onAction(PlayerAction.SingleTap)
                    }
                },
                onDoubleTapSeek = { delta ->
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
                        delay(1000L)
                        doubleTapFeedback = null
                    }
                    onAction(PlayerAction.ResetControlsHide)
                    onAction(PlayerAction.SeekBy(delta))
                },
                onBrightnessDrag = { onAction(PlayerAction.BrightnessDrag(it)) },
                onVolumeDrag = { onAction(PlayerAction.VolumeDrag(it)) },
                onSeekDrag = { onAction(PlayerAction.SeekDrag(it)) },
                onDragEnd = { onAction(PlayerAction.DragEnd) },
                doubleTapSeekSeconds = uiState.doubleTapSeekSeconds,
                volumeGestureEnabled = uiState.volumeGestureEnabled,
                brightnessGestureEnabled = uiState.brightnessGestureEnabled,
                seekGestureEnabled = uiState.seekGestureEnabled,
                mediaDurationMs = uiState.duration.inWholeMilliseconds,
                onFastForwardStart = {
                    speedBeforeFastForward = uiState.playbackSpeed
                    isFastForwardingActive = true
                    onAction(PlayerAction.SetSpeed(2.0f))
                },
                onFastForwardEnd = {
                    isFastForwardingActive = false
                    onAction(PlayerAction.SetSpeed(speedBeforeFastForward))
                },
                onTransform = { factor, panDelta ->
                    val newZoom = (zoomScale * factor).coerceIn(1.0f, 5.0f)
                    zoomScale = newZoom
                    if (newZoom > 1.02f) {
                        val maxPanX = if (containerSize.width > 0) (containerSize.width * (newZoom - 1f)) / 2f else 0f
                        val maxPanY = if (containerSize.height > 0) (containerSize.height * (newZoom - 1f)) / 2f else 0f
                        val allowedX = maxPanX * 1.15f
                        val allowedY = maxPanY * 1.15f
                        panOffset = Offset(
                            x = (panOffset.x + panDelta.x).coerceIn(-allowedX, allowedX),
                            y = (panOffset.y + panDelta.y).coerceIn(-allowedY, allowedY),
                        )
                    } else {
                        panOffset = Offset.Zero
                    }
                    zoomIndicatorVisible = true
                    zoomIndicatorJob?.cancel()
                },
                onTransformEnd = {
                    if (zoomScale < 1.08f) {
                        zoomScale = 1.0f
                        panOffset = Offset.Zero
                    } else {
                        val maxPanX = if (containerSize.width > 0) (containerSize.width * (zoomScale - 1f)) / 2f else 0f
                        val maxPanY = if (containerSize.height > 0) (containerSize.height * (zoomScale - 1f)) / 2f else 0f
                        panOffset = Offset(
                            x = panOffset.x.coerceIn(-maxPanX, maxPanX),
                            y = panOffset.y.coerceIn(-maxPanY, maxPanY),
                        )
                    }
                    zoomIndicatorJob?.cancel()
                    zoomIndicatorJob = coroutineScope.launch {
                        delay(2000L)
                        zoomIndicatorVisible = false
                    }
                },
                onTwoFingerDoubleTap = {
                    onAction(PlayerAction.ToggleMute)
                    twoFingerMuteFeedback = !uiState.isMuted
                    twoFingerMuteJob?.cancel()
                    twoFingerMuteJob = coroutineScope.launch {
                        delay(1500L)
                        twoFingerMuteFeedback = null
                    }
                },
                onCenterDoubleTap = {
                    if (zoomScale > 1.05f) {
                        zoomScale = 1.0f
                        panOffset = Offset.Zero
                        zoomIndicatorVisible = true
                        zoomIndicatorJob?.cancel()
                        zoomIndicatorJob = coroutineScope.launch {
                            delay(1200L)
                            zoomIndicatorVisible = false
                        }
                    } else {
                        onAction(PlayerAction.TogglePlayPause)
                    }
                },
            )
        }

        // Subtitle Frame Modifier: anchors subtitles directly to the active video frame in both portrait and landscape
        val videoAspectRatio = when (uiState.resizeMode) {
            VideoResizeMode.RATIO_16_9 -> 16f / 9f
            VideoResizeMode.RATIO_4_3 -> 4f / 3f
            VideoResizeMode.ORIGINAL, VideoResizeMode.FIT -> {
                val w = uiState.mediaItem?.width ?: uiState.tracksState.videoTracks.firstOrNull()?.width
                val h = uiState.mediaItem?.height ?: uiState.tracksState.videoTracks.firstOrNull()?.height
                if (w != null && h != null && h > 0) w.toFloat() / h.toFloat() else null
            }
            else -> null
        }

        val subtitleFrameModifier = if (videoAspectRatio != null && videoAspectRatio > 0f) {
            Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.Center)
                .aspectRatio(videoAspectRatio)
        } else {
            Modifier.fillMaxSize()
        }

        // Layer 2.4: Decoupled ExoPlayer Embedded SubtitleView (fallback for bitmap subtitles or when Compose overlay is inactive)
        val shouldShowEmbeddedSubs = !uiState.isExternalSubtitleActive && uiState.tracksState.selectedSubtitleTrack?.isBitmap == true
        if (shouldShowEmbeddedSubs && activePlayerView != null) {
            var embeddedSubView by remember { mutableStateOf<androidx.media3.ui.SubtitleView?>(null) }
            val currentPlayer = activePlayerView?.player

            DisposableEffect(currentPlayer, embeddedSubView) {
                if (currentPlayer == null || embeddedSubView == null) return@DisposableEffect onDispose {}
                try {
                    embeddedSubView?.setCues(currentPlayer.currentCues.cues)
                } catch (_: Throwable) {}
                val listener = object : androidx.media3.common.Player.Listener {
                    override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                        embeddedSubView?.setCues(cueGroup.cues)
                    }
                }
                currentPlayer.addListener(listener)
                onDispose {
                    try {
                        currentPlayer.removeListener(listener)
                    } catch (_: Throwable) {}
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        androidx.media3.ui.SubtitleView(ctx).apply {
                            setUserDefaultStyle()
                            setUserDefaultTextSize()
                            embeddedSubView = this
                        }
                    },
                    update = { subView ->
                        embeddedSubView = subView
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
                    },
                    onRelease = {
                        embeddedSubView = null
                    },
                    modifier = subtitleFrameModifier,
                )
            }
        }

        // Layer 2.5: Synchronized Subtitle Overlay (above gestures so horizontal swipe and tap-to-inspect work cleanly)
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            // Cue navigation seeks the local engine, which is paused while casting, so the
            // overlay is display-only there.
            SubtitleOverlay(
                uiState = uiState,
                modifier = subtitleFrameModifier,
                onPrevCue = if (uiState.isCastingMedia) null else ({ onAction(PlayerAction.SeekToPreviousSubtitleCue) }),
                onNextCue = if (uiState.isCastingMedia) null else ({ onAction(PlayerAction.SeekToNextSubtitleCue) }),
            )
        }

        // Layer 3: Controls Overlay
        if (!isInPip) {
            if (uiState.isCastingMedia) {
                CastRemoteSheet(
                    uiState = uiState,
                    onAction = onAction,
                    onDismiss = { onAction(PlayerAction.Back) },
                    onToggleOrientation = {
                        try {
                            if (activity?.isInMultiWindowMode != true) {
                                val isLandscape = activity?.resources?.configuration?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                activity?.requestedOrientation = if (isLandscape) {
                                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                } else {
                                    android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                }
                            }
                        } catch (_: Throwable) {}
                    },
                )
            } else {
                PlaybackControls(
                uiState = uiState,
                positionStream = positionStream,
                positionProvider = positionProvider,
                onCastClick = onCastClick,
                onBackClick = { onAction(PlayerAction.Back) },
                onTogglePlayPause = { onAction(PlayerAction.TogglePlayPause) },
                onSeekTo = { onAction(PlayerAction.SeekTo(it)) },
                onSeekBy = { onAction(PlayerAction.SeekBy(it)) },
                onPlayNext = { onAction(PlayerAction.PlayNext) },
                onPlayPrevious = { onAction(PlayerAction.PlayPrevious) },
                onToggleLock = { onAction(PlayerAction.ToggleLock) },
                onShowSheet = { onAction(PlayerAction.ShowSheet(it)) },
                onToggleDebugOverlay = { onAction(PlayerAction.ToggleDebugOverlay) },
                onToggleAudioMode = { onAction(PlayerAction.ToggleAudioMode) },
                onDeleteClick = { onAction(PlayerAction.DeleteClick) },
                onToggleABRepeat = { onAction(PlayerAction.ToggleABRepeat) },
                onStepFrame = { onAction(PlayerAction.StepFrame(it)) },
                onTakeScreenshot = { onAction(PlayerAction.TakeScreenshot) },
                onRecordGif = { onAction(PlayerAction.RecordGif) },
                onSelectResizeMode = { onAction(PlayerAction.SelectResizeMode(it)) },
                onCycleResizeMode = { onAction(PlayerAction.CycleResizeMode) },
                onSelectAudioTrack = { onAction(PlayerAction.SelectAudioTrack(it)) },
                onSelectSubtitleTrack = { onAction(PlayerAction.SelectSubtitleTrack(it)) },
                onSelectAudioOutput = { onAction(PlayerAction.SelectAudioOutputDevice(it)) },
                onSetPlaybackSpeed = { onAction(PlayerAction.SetSpeed(it)) },
                onSetSleepTimer = { onAction(PlayerAction.SetSleepTimer(it)) },
                onToggleRemainingTime = { onAction(PlayerAction.ToggleRemainingTime) },
                onSeekPreview = { onAction(PlayerAction.SeekPreview(it)) },
                onAdjustAudioDelay = { onAction(PlayerAction.AdjustAudioDelay(it)) },
                onResetAudioDelay = { onAction(PlayerAction.ResetAudioDelay) },
                onSetActiveSyncMode = { onAction(PlayerAction.SetActiveSyncMode(it)) },
                onAdjustActiveSync = { onAction(PlayerAction.AdjustActiveSync(it)) },
                onResetActiveSync = { onAction(PlayerAction.ResetActiveSync) },
                onToggleOrientation = {
                    try {
                        if (activity?.isInMultiWindowMode != true) {
                            val isLandscape = activity?.resources?.configuration?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                            activity?.requestedOrientation = if (isLandscape) {
                                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        }
                    } catch (_: Throwable) {}
                },
                onEnterPip = { onAction(PlayerAction.EnterPip) },
                onMenuOpenChange = { onAction(PlayerAction.SetMenuOpen(it)) },
                onCycleDecoderPriority = { onAction(PlayerAction.CycleDecoderPriority) },
                onToggleSubtitles = { onAction(PlayerAction.ToggleSubtitles) },
                onToggleNightMode = { onAction(PlayerAction.ToggleNightMode) },
                onToggleMute = { onAction(PlayerAction.ToggleMute) },
                onToggleQuickAction = { onAction(PlayerAction.ToggleQuickAction(it)) },
                onUserInteraction = { onAction(PlayerAction.ResetControlsHide) },
            )
            }
        }

        // Layer 3.4: YouTube-Style 2.0x Fast Forward Pill
        AnimatedVisibility(
            visible = isFastForwardingActive && !isInPip,
            enter = fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.90f),
            exit = fadeOut(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleOut(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = 0.90f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                shape = LumioTheme.customShapes.pill,
                color = Color.Black.copy(alpha = 0.88f),
                border = null,
                shadowElevation = 8.dp,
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

        // Layer 3.45: Screenshot / HUD Feedback Pill
        val activeFeedbackMessage = uiState.hudMessage ?: uiState.screenshotFeedback
        AnimatedVisibility(
            visible = activeFeedbackMessage != null && !isInPip,
            enter = fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.90f),
            exit = fadeOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = 0.90f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                shape = LumioTheme.customShapes.pill,
                color = Color.Black.copy(alpha = 0.88f),
                border = null,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.hudMessage != null) Icons.Default.AspectRatio else Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = VideoOverlayAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = activeFeedbackMessage ?: "",
                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
            }
        }

        // Layer 3.46: Zoom Scale Indicator Pill (Auto-hides after a few seconds)
        AnimatedVisibility(
            visible = zoomIndicatorVisible && !isInPip,
            enter = fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.90f),
            exit = fadeOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = 0.90f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp),
        ) {
            Surface(
                onClick = {
                    zoomScale = 1.0f
                    panOffset = Offset.Zero
                    zoomIndicatorJob?.cancel()
                    zoomIndicatorJob = coroutineScope.launch {
                        delay(600L)
                        zoomIndicatorVisible = false
                    }
                },
                shape = LumioTheme.customShapes.pill,
                color = Color.Black.copy(alpha = 0.88f),
                border = null,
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
            enter = fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.90f),
            exit = fadeOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + scaleOut(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = 0.90f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = LumioTheme.customShapes.pill,
                color = Color.Black.copy(alpha = 0.9f),
                border = null,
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
            enter = scaleIn(
                initialScale = 0.70f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(tween(180)),
            exit = scaleOut(
                targetScale = 0.80f,
                animationSpec = tween(200, easing = androidx.compose.animation.core.FastOutLinearInEasing),
            ) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 20.dp, end = 24.dp),
        ) {
            Surface(
                onClick = { onAction(PlayerAction.ToggleLock) },
                shape = LumioTheme.customShapes.pill,
                color = Color.Black.copy(alpha = 0.85f),
                border = null,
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

        // Volume Indicator HUD: Modern Vertical Level Capsule
        AnimatedVisibility(
            visible = uiState.volumePercent != null && !isInPip,
            enter = slideInHorizontally(
                initialOffsetX = { it / 2 },
                animationSpec = tween(LumioMotion.DurationQuick, easing = LumioMotion.EmphasizedEnter),
            ) + fadeIn(tween(LumioMotion.DurationQuick)),
            exit = slideOutHorizontally(
                targetOffsetX = { it / 2 },
                animationSpec = tween(LumioMotion.DurationStandard, easing = LumioMotion.EmphasizedExit),
            ) + fadeOut(tween(LumioMotion.DurationStandard)),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp),
        ) {
            uiState.volumePercent?.let { vol ->
                val isBoost = vol > 1.0f
                val percentInt = (vol * 100).toInt()
                val boostColor = Color(0xFFFFD600)
                val activeColor = if (isBoost) boostColor else Color.White
                val maxBoostFactor = ((uiState.volumeBoostLimit - 100f) / 100f).coerceAtLeast(1.0f)
                val fillFraction = if (isBoost) {
                    ((vol - 1.0f) / maxBoostFactor).coerceIn(0f, 1f)
                } else {
                    vol.coerceIn(0f, 1f)
                }

                Surface(
                    shape = LumioTheme.customShapes.pill,
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.15f)),
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .height(180.dp)
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (vol <= 0.001f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = activeColor,
                            modifier = Modifier.size(24.dp),
                        )

                        // Vertical Progress Level Bar (Sleek MX Player Style)
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.50f)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fillFraction)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(activeColor),
                            )
                        }

                        Text(
                            text = "$percentInt%",
                            color = activeColor,
                            fontWeight = FontWeight.Bold,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }

        // Brightness Indicator HUD: Modern Vertical Level Capsule
        AnimatedVisibility(
            visible = uiState.brightnessPercent != null && !isInPip,
            enter = slideInHorizontally(
                initialOffsetX = { -it / 2 },
                animationSpec = tween(LumioMotion.DurationQuick, easing = LumioMotion.EmphasizedEnter),
            ) + fadeIn(tween(LumioMotion.DurationQuick)),
            exit = slideOutHorizontally(
                targetOffsetX = { -it / 2 },
                animationSpec = tween(LumioMotion.DurationStandard, easing = LumioMotion.EmphasizedExit),
            ) + fadeOut(tween(LumioMotion.DurationStandard)),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp),
        ) {
            uiState.brightnessPercent?.let { bright ->
                val isNightMode = bright < 0f
                val activeColor = Color.White
                val fillFraction = if (isNightMode) {
                    ((-bright / 0.50f)).coerceIn(0f, 1f)
                } else {
                    bright.coerceIn(0f, 1f)
                }
                val labelText = if (isNightMode) {
                    val nightPercent = ((-bright / 0.50f) * 100).toInt().coerceIn(1, 100)
                    "-$nightPercent%"
                } else {
                    "${(bright * 100).toInt()}%"
                }

                Surface(
                    shape = LumioTheme.customShapes.pill,
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.15f)),
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .width(44.dp)
                            .height(180.dp)
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrightnessMedium,
                            contentDescription = null,
                            tint = activeColor,
                            modifier = Modifier.size(24.dp),
                        )

                        // Vertical Progress Level Bar (Sleek MX Player Style)
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.50f)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(fillFraction)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(activeColor),
                            )
                        }

                        Text(
                            text = labelText,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                }
            }
        }

        // YouTube-style curved side ripple background
        val isDoubleTapForward = (doubleTapFeedback?.first ?: lastDoubleTapDirection) == true
        val doubleTapSeconds = doubleTapFeedback?.second ?: lastDoubleTapSeconds

        AnimatedVisibility(
            visible = doubleTapFeedback != null && !isInPip,
            enter = fadeIn(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            exit = fadeOut(tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val cx = if (isDoubleTapForward) size.width else 0f
                        val cy = size.height / 2f
                        val radius = size.height * 0.55f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                                center = Offset(cx, cy),
                                radius = radius,
                            ),
                            center = Offset(cx, cy),
                            radius = radius,
                        )
                    },
            )
        }

        // Double-Tap Seek Indicator HUD: Cascading YouTube Chevrons + Seconds Badge
        AnimatedVisibility(
            visible = doubleTapFeedback != null && !isInPip,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 300f,
                ),
                initialScale = 0.85f,
            ) + fadeIn(tween(200, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            exit = scaleOut(
                animationSpec = tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                targetScale = 0.85f,
            ) + fadeOut(tween(320, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            modifier = Modifier
                .align(if (isDoubleTapForward) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 48.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.50f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CascadingSeekChevrons(isForward = isDoubleTapForward)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${if (isDoubleTapForward) "+" else "-"}${doubleTapSeconds}s",
                        color = Color.White,
                        style = LumioTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                        ),
                    )
                }
            }
        }

        // Layer 3.5: Integrated Bottom Scrubber (100% Unobstructed Video Center)
        val isScrubActive = uiState.seekPreviewPosition != null && uiState.seekPreviewDeltaMs != null && !isInPip
        AnimatedVisibility(
            visible = isScrubActive,
            enter = fadeIn(tween(160, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + slideInVertically(tween(160, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + slideOutVertically(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp),
        ) {
            uiState.seekPreviewPosition?.let { previewPos ->
                val deltaMs = uiState.seekPreviewDeltaMs ?: (previewPos.inWholeMilliseconds - positionProvider().inWholeMilliseconds)
                val sign = if (deltaMs >= 0) "+" else "-"
                val deltaStr = "$sign${TimeFormatter.formatDuration(kotlin.math.abs(deltaMs))}"
                val targetFormatted = TimeFormatter.formatDuration(previewPos.inWholeMilliseconds)
                val totalFormatted = TimeFormatter.formatDuration(uiState.duration.inWholeMilliseconds)
                val durationMs = uiState.duration.inWholeMilliseconds.coerceAtLeast(1L)
                val progressFraction = (previewPos.inWholeMilliseconds.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Time indicator pill anchored directly above the seek bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.85f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.20f)),
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = deltaStr,
                                color = VideoOverlayAccent,
                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "[$targetFormatted / $totalFormatted]",
                                color = Color.White,
                                style = LumioTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    // Progress track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.30f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(VideoOverlayAccent),
                        )
                    }
                }
            }
        }

        // Debug Overlay HUD (Stats for Nerds)
        AnimatedVisibility(
            visible = uiState.debugOverlayEnabled && !isInPip,
            enter = fadeIn(tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            exit = fadeOut(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            DebugOverlayHud(
                uiState = uiState,
                onClose = { onAction(PlayerAction.ToggleDebugOverlay) },
                positionProvider = positionProvider,
            )
        }

        // Non-Intrusive Silent Resume Undo Pill
        AnimatedVisibility(
            visible = uiState.resumePromptPositionMs != null && !uiState.isLocked && !isInPip,
            enter = fadeIn(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + slideInVertically(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it },
            exit = fadeOut(tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + slideOutVertically(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
                .padding(horizontal = 16.dp),
        ) {
            uiState.resumePromptPositionMs?.let { resumeMs ->
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Resumed from ${TimeFormatter.formatDuration(resumeMs)}",
                            style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.92f),
                        )

                        Surface(
                            shape = CircleShape,
                            color = LumioTheme.colors.primary.copy(alpha = 0.18f),
                            border = BorderStroke(0.6.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { onAction(PlayerAction.StartOver) },
                        ) {
                            Text(
                                text = "Start Over",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                    onRetry = { onAction(PlayerAction.SeekTo(positionProvider())) },
                    onTrySoftwareDecoder = { onAction(PlayerAction.ShowSheet(ActiveSheet.DECODER)) },
                    onViewDiagnostics = { onAction(PlayerAction.ShowSheet(ActiveSheet.MEDIA_INFO)) },
                    onRemoveFromLibrary = { onAction(PlayerAction.DeleteClick) },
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
    positionProvider: () -> Duration = { uiState.currentPosition },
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
            val bufferAheadMs = (uiState.bufferedPosition - positionProvider()).inWholeMilliseconds.coerceAtLeast(0L)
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
            val decoder = uiState.activeDecoder
            val decoderLabel = decoder?.let { d ->
                val kind = if (d.stage == DecoderPriority.HARDWARE) "HW" else "SW"
                if (d.isFallback) "${d.name} ($kind, fallback)" else "${d.name} ($kind)"
            } ?: "Not started"
            DebugRow(label = "Decoder", value = decoderLabel)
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

@Composable
private fun CascadingSeekChevrons(isForward: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "chevronWave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "chevronPhase",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy((-6).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val indices = if (isForward) listOf(0, 1, 2) else listOf(2, 1, 0)
        for (i in indices) {
            val dist = (phase - i).let { if (it < 0f) it + 3f else it }
            val alpha = (1f - (dist / 2f)).coerceIn(0.25f, 1.0f)
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White.copy(alpha = alpha),
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        if (!isForward) rotationZ = 180f
                    },
            )
        }
    }
}
