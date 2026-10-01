package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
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
import org.lumio.core.platform.util.findActivity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import org.lumio.feature.player.PlayerQuickAction
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.common.util.TimeFormatter
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode
import androidx.compose.ui.graphics.luminance
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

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
    onToggleOrientation: () -> Unit = {},
    onEnterPip: () -> Unit = {},
    onStepFrame: (Int) -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onRecordGif: () -> Unit = {},
    onSelectResizeMode: (VideoResizeMode) -> Unit = {},
    onSelectAudioTrack: (String) -> Unit = {},
    onAdjustAudioDelay: (Long) -> Unit = {},
    onResetAudioDelay: () -> Unit = {},
    onMenuOpenChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var isAudioTrackMenuOpen by remember { mutableStateOf(false) }
    var isAspectRatioMenuOpen by remember { mutableStateOf(false) }

    val isAnyMenuOpen = showMoreMenu || isAudioTrackMenuOpen || isAspectRatioMenuOpen

    LaunchedEffect(isAnyMenuOpen) {
        onMenuOpenChange(isAnyMenuOpen)
    }

    AnimatedVisibility(
        visible = (uiState.isControlsVisible || isAnyMenuOpen) && !uiState.isLocked && !uiState.isInPipMode,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xD0000000),
                        0.18f to Color(0x35000000),
                        0.32f to Color.Transparent,
                        0.68f to Color.Transparent,
                        0.84f to Color(0x45000000),
                        1.0f to Color(0xE0000000),
                    ),
                ),
        ) {
            // Top Bar with clean breathing room
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(
                        start = LumioTheme.spacing.marginMobile,
                        end = LumioTheme.spacing.marginMobile,
                        top = 12.dp,
                        bottom = LumioTheme.spacing.space8,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.50f))
                        .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.mediaItem?.title ?: "",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val resolution = uiState.mediaItem?.formattedResolution
                    if (!resolution.isNullOrBlank()) {
                        Text(
                            text = resolution,
                            style = LumioTheme.typography.labelSmall,
                            color = VideoOverlayAccent,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Lock Screen Action
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "Lock Screen",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Audio Mode Action
                    IconButton(
                        onClick = onToggleAudioMode,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .border(
                                BorderStroke(
                                    0.6.dp,
                                    if (uiState.forceAudioMode) VideoOverlayAccent else Color.White.copy(alpha = 0.20f),
                                ),
                                CircleShape,
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = "Audio Mode",
                            tint = if (uiState.forceAudioMode) VideoOverlayAccent else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Screenshot Action
                    IconButton(
                        onClick = onTakeScreenshot,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Take Screenshot",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Equalizer Action
                    IconButton(
                        onClick = { onShowSheet(ActiveSheet.EQUALIZER) },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Equalizer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    // Video Settings / More Options Menu
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.50f))
                                .border(BorderStroke(0.6.dp, Color.White.copy(alpha = 0.20f)), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier
                                .background(Color(0xFF18181C).copy(alpha = 0.96f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                            .heightIn(max = 260.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (uiState.forceAudioMode) "Switch to Video Mode" else "Switch to Audio Mode",
                                    color = Color.White,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = if (uiState.forceAudioMode) VideoOverlayAccent else Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleAudioMode()
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Lock Controls", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleLock()
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Take Screenshot", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onTakeScreenshot()
                            },
                        )

                        val isSleepActive = uiState.sleepTimerRemainingMinutes != null
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isSleepActive) "Sleep Timer (${uiState.sleepTimerRemainingMinutes}m)" else "Sleep Timer",
                                    color = if (isSleepActive) VideoOverlayAccent else Color.White,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = if (isSleepActive) VideoOverlayAccent else Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.SLEEP_TIMER)
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Decoder Settings", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.DECODER)
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Audio Output", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.AUDIO_OUTPUT)
                            },
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    "Stats Overlay",
                                    color = if (uiState.debugOverlayEnabled) VideoOverlayAccent else Color.White,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = null,
                                    tint = if (uiState.debugOverlayEnabled) VideoOverlayAccent else Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleDebugOverlay()
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Media Info", color = Color.White) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color.White,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.MEDIA_INFO)
                            },
                        )

                        DropdownMenuItem(
                            text = { Text("Customize Player Bar...", color = Color.White.copy(alpha = 0.8f)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onShowSheet(ActiveSheet.MORE_OPTIONS)
                            },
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
                val haptic = LocalHapticFeedback.current

                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space24),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Previous Video (Only shown if queue or repeat is active)
                        if (uiState.queue.size > 1 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayPrevious()
                                },
                                enabled = hasPrevious,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.60f))
                                    .border(BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant), CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous Video",
                                    tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.38f),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        // Play/Pause Hero Button (Frosted Obsidian with Luminous Cyan Glow)
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .shadow(elevation = 12.dp, shape = CircleShape, spotColor = VideoOverlayAccent.copy(alpha = 0.5f))
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.68f))
                                .border(BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.6f)), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isBuffering) {
                                CircularProgressIndicator(
                                    color = VideoOverlayAccent,
                                    modifier = Modifier.size(34.dp),
                                    strokeWidth = 3.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                    tint = VideoOverlayAccent,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        // Next Video (Only shown if queue or repeat is active)
                        if (uiState.queue.size > 1 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlayNext()
                                },
                                enabled = hasNext,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.60f))
                                    .border(BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant), CircleShape),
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

                    // Frame-by-Frame Stepper Chips (Visible only when paused in video mode)
                    AnimatedVisibility(
                        visible = !uiState.isPlaying && !uiState.isBuffering && uiState.mediaItem?.isAudio != true,
                        enter = fadeIn(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(150)),
                        exit = fadeOut(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(150)),
                        modifier = Modifier.offset(y = 74.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { onStepFrame(-1) },
                                shape = LumioTheme.customShapes.pill,
                                color = Color.Black.copy(alpha = 0.75f),
                                border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant),
                                shadowElevation = 4.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Previous Frame",
                                        tint = VideoOverlayAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "-1 Frame",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                }
                            }

                            Surface(
                                onClick = { onStepFrame(1) },
                                shape = LumioTheme.customShapes.pill,
                                color = Color.Black.copy(alpha = 0.75f),
                                border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant),
                                shadowElevation = 4.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "+1 Frame",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                    )
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next Frame",
                                        tint = VideoOverlayAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Transport Button Feedback Pill
                    AnimatedVisibility(
                        visible = buttonFeedback != null,
                        enter = fadeIn(androidx.compose.animation.core.tween(100)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(100)),
                        exit = fadeOut(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(150)),
                        modifier = Modifier.offset(y = (-74).dp),
                    ) {
                        androidx.compose.material3.Surface(
                            shape = LumioTheme.customShapes.pill,
                            color = Color.Black.copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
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
                        val media = uiState.mediaItem
                        val mediaUri = media?.uri?.ifBlank { media.path } ?: media?.path
                        val targetMs = seekSliderValue.toLong()
                        val diffMs = targetMs - uiState.currentPosition.inWholeMilliseconds
                        val diffSec = diffMs / 1000L

                        androidx.compose.material3.Surface(
                            shape = LumioTheme.customShapes.mediaCard,
                            color = Color.Black.copy(alpha = 0.9f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.padding(bottom = 6.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(4.dp),
                            ) {
                                if (media != null && !media.isAudio && !mediaUri.isNullOrBlank()) {
                                    val context = androidx.compose.ui.platform.LocalContext.current
                                    val imageRequest = remember(mediaUri, (targetMs / 1000L)) {
                                        coil.request.ImageRequest.Builder(context)
                                            .data(mediaUri)
                                            .setParameter("coil#video_frame_millis", targetMs, targetMs.toString())
                                            .crossfade(true)
                                            .build()
                                    }
                                    coil.compose.AsyncImage(
                                        model = imageRequest,
                                        contentDescription = "Seek Frame Preview",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier
                                            .width(128.dp)
                                            .height(72.dp)
                                            .clip(LumioTheme.customShapes.control)
                                            .background(Color.Black),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = TimeFormatter.formatDuration(targetMs),
                                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                    if (diffSec != 0L) {
                                        Text(
                                            text = "[${if (diffSec > 0) "+" else ""}${diffSec}s]",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = VideoOverlayAccent,
                                        )
                                    }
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
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                            ),
                            color = Color.White,
                        )

                        val haptic = LocalHapticFeedback.current
                        var lastSeekbarTickSec by remember { mutableStateOf(0L) }

                        val startFrac = uiState.abRepeatStart?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }
                        val endFrac = uiState.abRepeatEnd?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }

                        LumioThinSlider(
                            value = if (isUserSeeking) seekSliderValue else currentPosMs,
                            onValueChange = { value ->
                                isUserSeeking = true
                                seekSliderValue = value
                                val tick10s = (value / 10_000f).toLong()
                                if (tick10s != lastSeekbarTickSec) {
                                    lastSeekbarTickSec = tick10s
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                val aMs = uiState.abRepeatStart?.inWholeMilliseconds?.toFloat()
                                val bMs = uiState.abRepeatEnd?.inWholeMilliseconds?.toFloat()
                                if ((aMs != null && kotlin.math.abs(value - aMs) < 600f) ||
                                    (bMs != null && kotlin.math.abs(value - bMs) < 600f)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onValueChangeFinished = {
                                onSeekTo(seekSliderValue.toLong().milliseconds)
                                isUserSeeking = false
                            },
                            valueRange = 0f..durationMs,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = LumioTheme.spacing.space8),
                            activeTrackColor = VideoOverlayAccent,
                            thumbColor = VideoOverlayAccent,
                            markerStartFraction = startFrac,
                            markerEndFraction = endFrac,
                            chapterFractions = uiState.chapterFractions,
                        )

                        val remainingMs = (uiState.duration - uiState.currentPosition).inWholeMilliseconds.coerceAtLeast(0L)
                        Surface(
                            shape = LumioTheme.customShapes.pill,
                            color = Color.Black.copy(alpha = 0.50f),
                            border = BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                        ) {
                            Text(
                                text = if (showRemainingTime) {
                                    "-${TimeFormatter.formatDuration(remainingMs)}"
                                } else {
                                    TimeFormatter.formatDuration(uiState.duration.inWholeMilliseconds)
                                },
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = if (showRemainingTime) VideoOverlayAccent else Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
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
                        // Cluster 1: Dynamic Customizable Quick-Action Bar
                        Surface(
                            shape = LumioTheme.customShapes.dock,
                            color = Color.Black.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant),
                            shadowElevation = 6.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                uiState.quickActions.forEachIndexed { index, action ->
                                    if (index > 0) {
                                        Box(
                                            modifier = Modifier
                                                .height(16.dp)
                                                .width(1.dp)
                                                .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                                        )
                                    }
                                    when (action) {
                                        PlayerQuickAction.SUBTITLES -> {
                                            val hasSubtitle = uiState.tracksState.selectedSubtitleTrackId != null
                                            IconButton(
                                                onClick = { onShowSheet(ActiveSheet.SUBTITLE_TRACKS) },
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ClosedCaption,
                                                    contentDescription = "Subtitles",
                                                    tint = if (hasSubtitle) VideoOverlayAccent else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.AUDIO_TRACK -> {
                                            val hasMultiAudio = uiState.tracksState.audioTracks.size > 1

                                            Box {
                                                IconButton(
                                                    onClick = { isAudioTrackMenuOpen = true },
                                                    modifier = Modifier.size(38.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Audiotrack,
                                                        contentDescription = "Audio Tracks",
                                                        tint = if (hasMultiAudio) VideoOverlayAccent else Color.White,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }

                                                DropdownMenu(
                                                    expanded = isAudioTrackMenuOpen,
                                                    onDismissRequest = { isAudioTrackMenuOpen = false },
                                                    modifier = Modifier
                                                        .background(Color(0xFF18181C).copy(alpha = 0.96f))
                                                        .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                                        .heightIn(max = 260.dp),
                                                    shape = RoundedCornerShape(14.dp),
                                                ) {
                                                    val tracks = uiState.tracksState.audioTracks
                                                    if (tracks.isEmpty()) {
                                                        DropdownMenuItem(
                                                            text = { Text("Default Audio Track", color = Color.White) },
                                                            leadingIcon = {
                                                                Icon(imageVector = Icons.Default.Audiotrack, contentDescription = null, tint = VideoOverlayAccent)
                                                            },
                                                            trailingIcon = {
                                                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                            },
                                                            onClick = { isAudioTrackMenuOpen = false },
                                                        )
                                                    } else {
                                                        tracks.forEach { track ->
                                                            val isSelected = track.id == uiState.tracksState.selectedAudioTrackId
                                                            val details = buildString {
                                                                track.codec?.let { append(it.uppercase()) }
                                                                track.channels?.let { append(" • ${it}ch") }
                                                            }.ifBlank { null }
                                                            DropdownMenuItem(
                                                                text = {
                                                                    Column {
                                                                        Text(
                                                                            text = track.label ?: track.language ?: "Track ${track.id}",
                                                                            color = if (isSelected) VideoOverlayAccent else Color.White,
                                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                        )
                                                                        if (details != null) {
                                                                            Text(
                                                                                text = details,
                                                                                style = LumioTheme.typography.labelSmall,
                                                                                color = Color.White.copy(alpha = 0.6f),
                                                                            )
                                                                        }
                                                                    }
                                                                },
                                                                leadingIcon = {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Audiotrack,
                                                                        contentDescription = null,
                                                                        tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                                    )
                                                                },
                                                                trailingIcon = {
                                                                    if (isSelected) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Check,
                                                                            contentDescription = null,
                                                                            tint = VideoOverlayAccent,
                                                                        )
                                                                    }
                                                                },
                                                                onClick = {
                                                                    isAudioTrackMenuOpen = false
                                                                    onSelectAudioTrack(track.id)
                                                                },
                                                            )
                                                        }
                                                    }

                                                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                                                    DropdownMenuItem(
                                                        text = {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Text("Lip Sync", color = Color.White, style = LumioTheme.typography.bodySmall)
                                                                Text(
                                                                    text = "${if (uiState.audioDelayMs > 0) "+" else ""}${uiState.audioDelayMs}ms",
                                                                    color = if (uiState.audioDelayMs != 0L) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                )
                                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                    Surface(
                                                                        onClick = { onAdjustAudioDelay(-50L) },
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = Color.White.copy(alpha = 0.15f),
                                                                    ) {
                                                                        Text("-50ms", color = Color.White, style = LumioTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                                                    }
                                                                    if (uiState.audioDelayMs != 0L) {
                                                                        Surface(
                                                                            onClick = onResetAudioDelay,
                                                                            shape = RoundedCornerShape(4.dp),
                                                                            color = VideoOverlayAccent.copy(alpha = 0.2f),
                                                                        ) {
                                                                            Text("0", color = VideoOverlayAccent, style = LumioTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                                                        }
                                                                    }
                                                                    Surface(
                                                                        onClick = { onAdjustAudioDelay(50L) },
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = Color.White.copy(alpha = 0.15f),
                                                                    ) {
                                                                        Text("+50ms", color = Color.White, style = LumioTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onClick = {},
                                                    )
                                                }
                                            }
                                        }
                                        PlayerQuickAction.SPEED -> {
                                            val isCustomSpeed = uiState.playbackSpeed != 1.0f
                                            TextButton(
                                                onClick = { onShowSheet(ActiveSheet.SPEED) },
                                                modifier = Modifier.height(38.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp),
                                            ) {
                                                Text(
                                                    text = "${uiState.playbackSpeed}x",
                                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isCustomSpeed) VideoOverlayAccent else Color.White,
                                                )
                                            }
                                        }
                                        PlayerQuickAction.AB_LOOP -> {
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
                                                    color = if (isABActive) VideoOverlayAccent else Color.White,
                                                )
                                            }
                                        }
                                        PlayerQuickAction.EQUALIZER -> {
                                            IconButton(
                                                onClick = { onShowSheet(ActiveSheet.EQUALIZER) },
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.GraphicEq,
                                                    contentDescription = "Equalizer",
                                                    tint = VideoOverlayAccent,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.SLEEP_TIMER -> {
                                            val isTimerActive = uiState.sleepTimerRemainingMinutes != null
                                            IconButton(
                                                onClick = { onShowSheet(ActiveSheet.SLEEP_TIMER) },
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Timer,
                                                    contentDescription = "Sleep Timer",
                                                    tint = if (isTimerActive) VideoOverlayAccent else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.LOCK -> {
                                            IconButton(
                                                onClick = onToggleLock,
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = "Lock",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.ORIENTATION -> {
                                            IconButton(
                                                onClick = onToggleOrientation,
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ScreenRotation,
                                                    contentDescription = "Rotate",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.ASPECT_RATIO -> {
                                            AspectRatioMenuButton(
                                                currentMode = uiState.resizeMode,
                                                onSelectMode = onSelectResizeMode,
                                                onMenuOpenChange = { isAspectRatioMenuOpen = it },
                                            )
                                        }
                                        PlayerQuickAction.SCREENSHOT -> {
                                            IconButton(
                                                onClick = onTakeScreenshot,
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CameraAlt,
                                                    contentDescription = "Screenshot",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        PlayerQuickAction.AUDIO_MODE -> {
                                            IconButton(
                                                onClick = onToggleAudioMode,
                                                modifier = Modifier.size(38.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Headphones,
                                                    contentDescription = "Audio-Only Mode",
                                                    tint = if (uiState.forceAudioMode) VideoOverlayAccent else Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Cluster 3: Display & Windowing (Aspect Ratio & PiP)
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val activity = context.findActivity()
                        val supportsPip = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                            activity?.packageManager?.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) == true

                        Surface(
                            shape = LumioTheme.customShapes.dock,
                            color = Color.Black.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant),
                            shadowElevation = 6.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AspectRatioMenuButton(
                                    currentMode = uiState.resizeMode,
                                    onSelectMode = onSelectResizeMode,
                                    onMenuOpenChange = { isAspectRatioMenuOpen = it },
                                )

                                Box(
                                    modifier = Modifier
                                        .height(16.dp)
                                        .width(1.dp)
                                        .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                                )

                                IconButton(
                                    onClick = onToggleOrientation,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ScreenRotation,
                                        contentDescription = "Rotate Screen",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                if (supportsPip) {
                                    Box(
                                        modifier = Modifier
                                            .height(16.dp)
                                            .width(1.dp)
                                            .background(LumioTheme.colors.outlineVariant.copy(alpha = 0.5f)),
                                    )

                                    IconButton(
                                        onClick = {
                                            onEnterPip()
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

@Composable
private fun AspectRatioMenuButton(
    currentMode: VideoResizeMode,
    onSelectMode: (VideoResizeMode) -> Unit,
    modifier: Modifier = Modifier,
    onMenuOpenChange: (Boolean) -> Unit = {},
) {
    var showMenu by remember { mutableStateOf(false) }
    LaunchedEffect(showMenu) {
        onMenuOpenChange(showMenu)
    }
    val isNonDefaultRatio = currentMode != VideoResizeMode.FIT

    Box(modifier = modifier) {
        IconButton(
            onClick = { showMenu = true },
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                imageVector = Icons.Default.AspectRatio,
                contentDescription = "Aspect Ratio",
                tint = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier
                .background(Color(0xFF18181C).copy(alpha = 0.96f))
                .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .heightIn(max = 260.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            val modes = listOf(
                VideoResizeMode.FIT to "Fit to Screen",
                VideoResizeMode.CROP to "Zoom (Crop to Fill)",
                VideoResizeMode.FILL to "Stretch (Fill Screen)",
                VideoResizeMode.RATIO_16_9 to "16:9 Widescreen",
                VideoResizeMode.RATIO_4_3 to "4:3 Standard",
                VideoResizeMode.ORIGINAL to "Original (100%)",
            )
            modes.forEach { (mode, label) ->
                val isSelected = currentMode == mode
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            color = if (isSelected) VideoOverlayAccent else Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AspectRatio,
                            contentDescription = null,
                            tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = VideoOverlayAccent,
                            )
                        }
                    },
                    onClick = {
                        showMenu = false
                        onSelectMode(mode)
                    },
                )
            }
        }
    }
}

