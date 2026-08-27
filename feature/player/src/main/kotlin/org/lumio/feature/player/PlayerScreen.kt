package org.lumio.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.designsystem.component.state.ErrorRecoveryCard
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.component.AudioTrackSheet
import org.lumio.feature.player.component.GestureOverlay
import org.lumio.feature.player.component.MediaInfoSheet
import org.lumio.feature.player.component.PlaybackControls
import org.lumio.feature.player.component.SpeedSheet
import org.lumio.feature.player.component.SubtitleTrackSheet
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun PlayerRoute(
    mediaItemId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(mediaItemId) {
        viewModel.loadMedia(mediaItemId)
    }

    PlayerScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeekTo = viewModel::seekTo,
        onSeekBy = viewModel::seekBy,
        onToggleLock = viewModel::toggleLock,
        onShowSheet = viewModel::showSheet,
        onDismissSheet = viewModel::dismissSheet,
        onSelectAudioTrack = viewModel::selectAudioTrack,
        onSelectSubtitleTrack = viewModel::selectSubtitleTrack,
        onSetSpeed = viewModel::setSpeed,
        onSingleTap = viewModel::toggleControlsVisibility,
        onBrightnessDrag = { delta ->
            val current = uiState.brightnessPercent ?: 0.5f
            viewModel.onBrightnessChanged((current + delta).coerceIn(0f, 1f))
        },
        onVolumeDrag = { delta ->
            val current = uiState.volumePercent ?: 0.5f
            viewModel.onVolumeChanged((current + delta).coerceIn(0f, 1f))
        },
        onSeekDrag = { deltaMs ->
            val newPos = (uiState.currentPosition.inWholeMilliseconds + deltaMs).coerceIn(0L, uiState.duration.inWholeMilliseconds)
            viewModel.onSeekPreview(newPos.milliseconds)
        },
        onDragEnd = {
            uiState.seekPreviewPosition?.let { viewModel.seekTo(it) }
            viewModel.onBrightnessChanged(null)
            viewModel.onVolumeChanged(null)
            viewModel.onSeekPreview(null)
        },
        modifier = modifier,
    )
}

@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    onBackClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (kotlin.time.Duration) -> Unit,
    onSeekBy: (kotlin.time.Duration) -> Unit,
    onToggleLock: () -> Unit,
    onShowSheet: (ActiveSheet) -> Unit,
    onDismissSheet: () -> Unit,
    onSelectAudioTrack: (String) -> Unit,
    onSelectSubtitleTrack: (String?) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSingleTap: () -> Unit,
    onBrightnessDrag: (Float) -> Unit,
    onVolumeDrag: (Float) -> Unit,
    onSeekDrag: (Long) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Layer 1: Video Surface Placeholder / Engine Surface
        Box(modifier = Modifier.fillMaxSize())

        // Layer 2: Gesture Detection
        GestureOverlay(
            isLocked = uiState.isLocked,
            onSingleTap = onSingleTap,
            onDoubleTapSeek = onSeekBy,
            onBrightnessDrag = onBrightnessDrag,
            onVolumeDrag = onVolumeDrag,
            onSeekDrag = onSeekDrag,
            onDragEnd = onDragEnd,
        )

        // Layer 3: Controls Overlay
        PlaybackControls(
            uiState = uiState,
            onBackClick = onBackClick,
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onSeekBy = onSeekBy,
            onToggleLock = onToggleLock,
            onShowSheet = onShowSheet,
        )

        // Volume Indicator HUD
        AnimatedVisibility(
            visible = uiState.volumePercent != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 48.dp),
        ) {
            uiState.volumePercent?.let { vol ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "${(vol * 100).toInt()}%", color = Color.White, style = LumioTheme.typography.bodyMedium)
                }
            }
        }

        // Brightness Indicator HUD
        AnimatedVisibility(
            visible = uiState.brightnessPercent != null,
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

        // Active Bottom Sheets
        when (uiState.activeSheet) {
            ActiveSheet.AUDIO_TRACKS -> {
                AudioTrackSheet(
                    tracks = uiState.tracksState.audioTracks,
                    selectedTrackId = uiState.tracksState.selectedAudioTrackId,
                    onTrackSelect = onSelectAudioTrack,
                    onDismiss = onDismissSheet,
                )
            }
            ActiveSheet.SUBTITLE_TRACKS -> {
                SubtitleTrackSheet(
                    tracks = uiState.tracksState.subtitleTracks,
                    selectedTrackId = uiState.tracksState.selectedSubtitleTrackId,
                    onTrackSelect = onSelectSubtitleTrack,
                    onDismiss = onDismissSheet,
                )
            }
            ActiveSheet.SPEED -> {
                SpeedSheet(
                    currentSpeed = uiState.playbackSpeed,
                    onSpeedSelect = onSetSpeed,
                    onDismiss = onDismissSheet,
                )
            }
            ActiveSheet.MEDIA_INFO -> {
                MediaInfoSheet(
                    uiState = uiState,
                    onDismiss = onDismissSheet,
                )
            }
            else -> {}
        }

        // Error Recovery Overlay
        uiState.error?.let { err ->
            ErrorRecoveryCard(
                error = err,
                onRetry = { onSeekTo(uiState.currentPosition) },
            )
        }
    }
}
