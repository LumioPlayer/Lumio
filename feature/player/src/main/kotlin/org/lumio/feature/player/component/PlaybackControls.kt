package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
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
    onDeleteClick: () -> Unit = {},
    onToggleABRepeat: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = uiState.isControlsVisible && !uiState.isLocked,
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
                    )
                    .pointerInput(Unit) {
                        var dragY = 0f
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragY > 60f) {
                                    onBackClick()
                                }
                                dragY = 0f
                            },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                dragY += dragAmount
                            },
                        )
                    },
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

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = LumioTheme.colors.outlineVariant.copy(alpha = 0.4f),
                        )

                        DropdownMenuItem(
                            text = { Text("Delete File", color = LumioTheme.colors.error) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete File",
                                    tint = LumioTheme.colors.error,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onDeleteClick()
                            },
                        )
                    }
                }
            }

            // Left-Edge Ergonomic Screen Lock Button (1-tap access for thumb in landscape/portrait)
            if (!uiState.isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = LumioTheme.spacing.space16),
                ) {
                    Surface(
                        onClick = onToggleLock,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = "Lock Controls",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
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
                        // Previous Video (Only shown if queue or repeat is active)
                        if (uiState.queue.size > 1 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF) {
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

                        // Next Video (Only shown if queue or repeat is active)
                        if (uiState.queue.size > 1 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF) {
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

                    var showRemainingTime by remember { mutableStateOf(false) }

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
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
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

                        val remainingMs = (uiState.duration - uiState.currentPosition).inWholeMilliseconds.coerceAtLeast(0L)
                        Text(
                            text = if (showRemainingTime) {
                                "-${TimeFormatter.formatDuration(remainingMs)}"
                            } else {
                                TimeFormatter.formatDuration(uiState.duration.inWholeMilliseconds)
                            },
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (showRemainingTime) LumioTheme.colors.primary else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { showRemainingTime = !showRemainingTime }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

                    // Grouped Semantic Actions Row (Media Streams | Playback | Display)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LumioTheme.spacing.space4),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Cluster 1: Media Streams (Subtitles & Audio Tracks)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val hasSubtitle = uiState.tracksState.selectedSubtitleTrackId != null
                                IconButton(
                                    onClick = { onShowSheet(ActiveSheet.SUBTITLE_TRACKS) },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = if (hasSubtitle) LumioTheme.colors.primary else Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .width(1.dp)
                                        .background(Color.White.copy(alpha = 0.15f)),
                                )

                                val hasMultiAudio = uiState.tracksState.audioTracks.size > 1
                                IconButton(
                                    onClick = { onShowSheet(ActiveSheet.AUDIO_TRACKS) },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Audiotrack,
                                        contentDescription = "Audio Tracks",
                                        tint = if (hasMultiAudio) LumioTheme.colors.primary else Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        // Cluster 2: Playback Behavior (Speed & A-B Repeat Loop)
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val isCustomSpeed = uiState.playbackSpeed != 1.0f
                                TextButton(
                                    onClick = { onShowSheet(ActiveSheet.SPEED) },
                                    modifier = Modifier.height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = "${uiState.playbackSpeed}x",
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCustomSpeed) LumioTheme.colors.primary else Color.White,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .width(1.dp)
                                        .background(Color.White.copy(alpha = 0.15f)),
                                )

                                val isABActive = uiState.abRepeatStart != null
                                val abLabel = when {
                                    uiState.abRepeatStart != null && uiState.abRepeatEnd != null -> "A⇄B"
                                    uiState.abRepeatStart != null -> "A→…"
                                    else -> "A-B"
                                }
                                TextButton(
                                    onClick = onToggleABRepeat,
                                    modifier = Modifier.height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                ) {
                                    Text(
                                        text = abLabel,
                                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isABActive) LumioTheme.colors.primary else Color.White,
                                    )
                                }
                            }
                        }

                        // Cluster 3: Display & Windowing (Aspect Ratio & PiP)
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val activity = context as? android.app.Activity
                        val supportsPip = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                            activity?.packageManager?.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) == true

                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val isNonDefaultRatio = uiState.resizeMode != VideoResizeMode.FIT
                                IconButton(
                                    onClick = { onShowSheet(ActiveSheet.ASPECT_RATIO) },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AspectRatio,
                                        contentDescription = "Aspect Ratio",
                                        tint = if (isNonDefaultRatio) LumioTheme.colors.primary else Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                if (supportsPip) {
                                    Box(
                                        modifier = Modifier
                                            .height(16.dp)
                                            .width(1.dp)
                                            .background(Color.White.copy(alpha = 0.15f)),
                                    )

                                    IconButton(
                                        onClick = {
                                            try {
                                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                                    val w = (uiState.videoWidth ?: 16).coerceAtLeast(1)
                                                    val h = (uiState.videoHeight ?: 9).coerceAtLeast(1)
                                                    val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                                                    val rational = android.util.Rational((clampedRatio * 1000).toInt(), 1000)
                                                    val pipBuilder = android.app.PictureInPictureParams.Builder()
                                                        .setAspectRatio(rational)
                                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                                        pipBuilder.setAutoEnterEnabled(true)
                                                        pipBuilder.setSeamlessResizeEnabled(true)
                                                    }
                                                    activity?.enterPictureInPictureMode(pipBuilder.build())
                                                } else {
                                                    activity?.enterPictureInPictureMode()
                                                }
                                            } catch (e: Exception) {
                                                android.util.Log.w("PlaybackControls", "Failed to enter PiP: ${e.message}")
                                            }
                                        },
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PictureInPicture,
                                            contentDescription = "Picture in Picture",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
