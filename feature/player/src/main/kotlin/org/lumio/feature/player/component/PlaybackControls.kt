package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import kotlinx.coroutines.launch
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
        visible = uiState.isControlsVisible && !uiState.isLocked,
        enter = fadeIn(tween(LumioTheme.motion.durationNormal, easing = LumioTheme.motion.curveDecelerate)),
        exit = fadeOut(tween(LumioTheme.motion.durationFast, easing = LumioTheme.motion.curveAccelerate)),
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
            var showMoreMenu by remember { mutableStateOf(false) }

            // Top Bar with increased top & right margin
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(
                        start = LumioTheme.spacing.space8,
                        end = LumioTheme.spacing.space16,
                        top = 12.dp,
                        bottom = LumioTheme.spacing.space4,
                    ),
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

                // Equalizer Tab / Action
                IconButton(onClick = { onShowSheet(ActiveSheet.EQUALIZER) }) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Equalizer",
                        tint = if (uiState.equalizerState.isEnabled) LumioTheme.colors.primary else Color.White,
                    )
                }

                // Lock Controls Action
                IconButton(onClick = onToggleLock) {
                    Icon(
                        imageVector = if (uiState.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = "Lock Controls",
                        tint = if (uiState.isLocked) LumioTheme.colors.primary else Color.White,
                    )
                }

                // Video Settings / More Menu
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More Options",
                            tint = Color.White,
                        )
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(LumioTheme.colors.surfaceContainerHighest),
                    ) {
                        val decoderText = when (uiState.decoderPriority) {
                            org.lumio.core.model.playback.DecoderPriority.AUTO -> "Decoder (Auto)"
                            org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> "Decoder (Hardware)"
                            org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> "Decoder (Software)"
                        }
                        DropdownMenuItem(
                            text = { Text(decoderText, color = LumioTheme.colors.onSurface) },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.DECODER)
                            },
                        )

                        val timerText = if (uiState.sleepTimerRemainingMinutes != null) {
                            "Sleep Timer (${uiState.sleepTimerRemainingMinutes}m)"
                        } else {
                            "Sleep Timer"
                        }
                        DropdownMenuItem(
                            text = { Text(timerText, color = LumioTheme.colors.onSurface) },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.SLEEP_TIMER)
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Media Info", color = LumioTheme.colors.onSurface) },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.MEDIA_INFO)
                            },
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (uiState.debugOverlayEnabled) "Hide Stats for Nerds" else "Stats for Nerds (HUD)",
                                    color = if (uiState.debugOverlayEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleDebugOverlay()
                            },
                        )
                    }
                }
            }

            // Center Transport Controls (Hidden if locked)
            if (!uiState.isLocked) {
                val seekSec = uiState.doubleTapSeekSeconds
                val hasPrevious = uiState.currentIndex > 0 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF || uiState.queue.size > 1
                val hasNext = uiState.currentIndex < uiState.queue.lastIndex || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF
                var buttonFeedback by remember { mutableStateOf<String?>(null) }
                val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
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
                            onClick = {
                                onSeekBy((-seekSec).seconds)
                                buttonFeedback = "-${seekSec}s"
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(700L)
                                    buttonFeedback = null
                                }
                            },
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
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isBuffering) {
                                CircularProgressIndicator(
                                    color = Color.White,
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
                                        tint = Color.White,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }
                        }

                        // Fast Forward
                        IconButton(
                            onClick = {
                                onSeekBy(seekSec.seconds)
                                buttonFeedback = "+${seekSec}s"
                                coroutineScope.launch {
                                    kotlinx.coroutines.delay(700L)
                                    buttonFeedback = null
                                }
                            },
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

                    // Transport Button Feedback Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = buttonFeedback != null,
                        enter = fadeIn(androidx.compose.animation.core.tween(100)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(100)),
                        exit = fadeOut(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(150)),
                        modifier = Modifier.padding(bottom = 90.dp),
                    ) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = buttonFeedback ?: "",
                                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        }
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

                    // Scrubbing preview pill above timeline
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isUserSeeking,
                        enter = fadeIn(androidx.compose.animation.core.tween(100)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(100), initialScale = 0.9f),
                        exit = fadeOut(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(150), targetScale = 0.9f),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.padding(bottom = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val targetMs = seekSliderValue.toLong()
                                val diffMs = targetMs - uiState.currentPosition.inWholeMilliseconds
                                val diffSec = diffMs / 1000L
                                Text(
                                    text = TimeFormatter.formatDuration(targetMs),
                                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                                if (diffSec != 0L) {
                                    Text(
                                        text = "[${if (diffSec > 0) "+" else ""}${diffSec}s]",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.primary,
                                    )
                                }
                            }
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
                            smoothProgress = true,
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
