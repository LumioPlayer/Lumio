package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.common.util.TimeFormatter
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@Composable
fun PlaybackControls(
    uiState: PlayerUiState,
    onBackClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Duration) -> Unit,
    onSeekBy: (Duration) -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleLock: () -> Unit,
    onShowSheet: (ActiveSheet) -> Unit,
    onToggleDebugOverlay: () -> Unit = {},
    onToggleAudioMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = uiState.isControlsVisible || uiState.isLocked,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC000000),
                        0.25f to Color(0x44000000),
                        0.75f to Color(0x44000000),
                        1.0f to Color(0xDD000000),
                    ),
                ),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }

                Spacer(modifier = Modifier.width(LumioTheme.spacing.space8))

                Text(
                    text = uiState.mediaItem?.title ?: "",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                IconButton(onClick = onToggleAudioMode) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Play as Audio",
                        tint = Color.White,
                    )
                }

                IconButton(onClick = onToggleDebugOverlay) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = "Debug Stats HUD",
                        tint = if (uiState.debugOverlayEnabled) LumioTheme.colors.primary else Color.White,
                    )
                }

                IconButton(onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) }) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "Media Info", tint = Color.White)
                }

                IconButton(onClick = onToggleLock) {
                    Icon(
                        imageVector = if (uiState.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Lock Controls",
                        tint = if (uiState.isLocked) LumioTheme.colors.primary else Color.White,
                    )
                }
            }

            // Center Transport Controls (Hidden if locked)
            if (!uiState.isLocked) {
                val seekSec = uiState.doubleTapSeekSeconds
                val hasPrevious = uiState.currentIndex > 0 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF || uiState.queue.size > 1
                val hasNext = uiState.currentIndex < uiState.queue.lastIndex || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Previous Video
                    IconButton(
                        onClick = onPlayPrevious,
                        enabled = hasPrevious,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Video",
                            tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    // Fast Rewind
                    IconButton(
                        onClick = { onSeekBy((-seekSec).seconds) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind ${seekSec}s",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    // Play/Pause Hero Button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isBuffering) {
                            CircularProgressIndicator(
                                color = LumioTheme.colors.onPrimaryContainer,
                                modifier = Modifier.size(36.dp),
                            )
                        } else {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                    tint = LumioTheme.colors.onPrimaryContainer,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }

                    // Fast Forward
                    IconButton(
                        onClick = { onSeekBy(seekSec.seconds) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward ${seekSec}s",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    // Next Video
                    IconButton(
                        onClick = onPlayNext,
                        enabled = hasNext,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Video",
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.38f),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            // Bottom Bar (Hidden if locked)
            if (!uiState.isLocked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                ) {
                    val durationMs = uiState.duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
                    val currentPosMs = uiState.currentPosition.inWholeMilliseconds.toFloat().coerceIn(0f, durationMs)

                    var isUserSeeking by remember { mutableStateOf(false) }
                    var seekSliderValue by remember { mutableFloatStateOf(0f) }

                    LaunchedEffect(currentPosMs, isUserSeeking) {
                        if (!isUserSeeking) {
                            seekSliderValue = currentPosMs
                        }
                    }

                    // Timeline Slider & Timestamps
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = TimeFormatter.formatDuration(
                                if (isUserSeeking) seekSliderValue.toLong() else uiState.currentPosition.inWholeMilliseconds,
                            ),
                            style = LumioTheme.typography.labelSmall,
                            color = Color.White,
                        )

                        LumioThinSlider(
                            value = if (isUserSeeking) seekSliderValue else currentPosMs,
                            onValueChange = { value ->
                                isUserSeeking = true
                                seekSliderValue = value
                            },
                            onValueChangeFinished = {
                                onSeekTo(seekSliderValue.toLong().milliseconds)
                                isUserSeeking = false
                            },
                            valueRange = 0f..durationMs,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = LumioTheme.spacing.space8),
                            activeTrackColor = LumioTheme.colors.primary,
                            thumbColor = LumioTheme.colors.primary,
                        )

                        Text(
                            text = TimeFormatter.formatDuration(uiState.duration.inWholeMilliseconds),
                            style = LumioTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

                    // Quick Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onShowSheet(ActiveSheet.AUDIO_TRACKS) }) {
                            Icon(
                                imageVector = Icons.Default.Audiotrack,
                                contentDescription = "Audio Tracks",
                                tint = if (uiState.tracksState.hasMultipleAudioTracks) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        IconButton(onClick = { onShowSheet(ActiveSheet.SUBTITLE_TRACKS) }) {
                            Icon(
                                imageVector = Icons.Default.ClosedCaption,
                                contentDescription = "Subtitles",
                                tint = if (uiState.tracksState.selectedSubtitleTrackId != null) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        IconButton(onClick = { onShowSheet(ActiveSheet.SPEED) }) {
                            Text(
                                text = "${uiState.playbackSpeed}x",
                                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.playbackSpeed != 1.0f) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        IconButton(onClick = { onShowSheet(ActiveSheet.ASPECT_RATIO) }) {
                            Icon(
                                imageVector = Icons.Default.AspectRatio,
                                contentDescription = "Aspect Ratio",
                                tint = if (uiState.resizeMode != VideoResizeMode.FIT) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        IconButton(onClick = { onShowSheet(ActiveSheet.SLEEP_TIMER) }) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Sleep Timer",
                                tint = if (uiState.sleepTimerRemainingMinutes != null) LumioTheme.colors.primary else Color.White,
                            )
                        }

                        val context = androidx.compose.ui.platform.LocalContext.current
                        val activity = context as? android.app.Activity
                        val supportsPip = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                            activity?.packageManager?.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) == true

                        if (supportsPip) {
                            IconButton(onClick = {
                                try {
                                    activity?.enterPictureInPictureMode()
                                } catch (e: Exception) {}
                            }) {
                                Icon(
                                    imageVector = Icons.Default.PictureInPicture,
                                    contentDescription = "Picture in Picture",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
