package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Usb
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
import org.lumio.core.designsystem.component.player.PlayPauseMorphIcon
import org.lumio.core.platform.util.findActivity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import org.lumio.feature.player.PlayerQuickAction
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.layout.ColumnScope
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
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

private enum class SettingsSubmenu {
    AUDIO_OUTPUT,
    PLAYBACK_SPEED,
    AUDIO_TRACK,
    SUBTITLE_TRACK,
    ASPECT_RATIO,
    SLEEP_TIMER,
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
    onCycleResizeMode: () -> Unit = {},
    onSelectAudioTrack: (String) -> Unit = {},
    onSelectSubtitleTrack: (String?) -> Unit = {},
    onSelectAudioOutput: (org.lumio.core.platform.audio.AudioOutputDevice) -> Unit = {},
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onSetSleepTimer: (Int?) -> Unit = {},
    onToggleRemainingTime: () -> Unit = {},
    onSeekPreview: (Duration?) -> Unit = {},
    onAdjustAudioDelay: (Long) -> Unit = {},
    onResetAudioDelay: () -> Unit = {},
    onSetActiveSyncMode: (org.lumio.feature.player.SyncAdjustmentMode?) -> Unit = {},
    onAdjustActiveSync: (Long) -> Unit = {},
    onResetActiveSync: () -> Unit = {},
    onMenuOpenChange: (Boolean) -> Unit = {},
    onCycleDecoderPriority: () -> Unit = {},
    onToggleSubtitles: () -> Unit = {},
    onUserInteraction: () -> Unit = {},
    positionStream: StateFlow<Duration>? = null,
    positionProvider: () -> Duration = { uiState.currentPosition },
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showMoreMenu by remember { mutableStateOf(false) }
    var settingsSubmenu by remember { mutableStateOf<SettingsSubmenu?>(null) }
    var isAudioTrackMenuOpen by remember { mutableStateOf(false) }
    var isSubtitleMenuOpen by remember { mutableStateOf(false) }
    var isAspectRatioMenuOpen by remember { mutableStateOf(false) }

    val isAnyMenuOpen = showMoreMenu || isAudioTrackMenuOpen || isSubtitleMenuOpen || isAspectRatioMenuOpen

    LaunchedEffect(isAnyMenuOpen) {
        onMenuOpenChange(isAnyMenuOpen)
    }

    LaunchedEffect(uiState.activeSyncMode, uiState.audioDelayMs, uiState.subtitleDelayMs) {
        if (uiState.activeSyncMode != null) {
            kotlinx.coroutines.delay(5000L)
            onSetActiveSyncMode(null)
        }
    }

    LaunchedEffect(uiState.isControlsVisible) {
        if (!uiState.isControlsVisible && uiState.activeSyncMode != null) {
            onSetActiveSyncMode(null)
        }
    }

    AnimatedVisibility(
        visible = (uiState.isControlsVisible || isAnyMenuOpen) && !uiState.isLocked && !uiState.isInPipMode,
        enter = fadeIn(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        exit = fadeOut(tween(360, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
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
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                onUserInteraction()
                            }
                        }
                    }
                    .animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { -it },
                            animationSpec = tween(280, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)),
                        ) + fadeIn(tween(200)),
                        exit = slideOutVertically(
                            targetOffsetY = { -it },
                            animationSpec = tween(220, easing = FastOutLinearInEasing),
                        ) + fadeOut(tween(180)),
                    )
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
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!resolution.isNullOrBlank()) {
                            Text(
                                text = resolution,
                                style = LumioTheme.typography.labelSmall,
                                color = VideoOverlayAccent,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (uiState.queue.size > 1) {
                        IconButton(
                            onClick = { onShowSheet(ActiveSheet.CHANNELS) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = "Channels",
                                tint = if (uiState.activeSheet == ActiveSheet.CHANNELS) VideoOverlayAccent else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Lock Screen Action
                    IconButton(
                        onClick = onToggleLock,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "Lock Screen",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Audio Mode Action
                    IconButton(
                        onClick = onToggleAudioMode,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Headphones,
                            contentDescription = "Audio Mode",
                            tint = if (uiState.forceAudioMode) VideoOverlayAccent else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Screencast (Google Cast / Miracast / Wired Presentation)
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
                        isExternalConnected = uiState.isExternalDisplayConnected,
                        tint = Color.White,
                        iconSize = 22.dp,
                        buttonSize = 36.dp,
                    )

                    // Video Settings / More Options Menu
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = {
                                showMoreMenu = false
                                settingsSubmenu = null
                            },
                            modifier = Modifier
                                .background(Color(0xFF18181C).copy(alpha = 0.96f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                .heightIn(max = 300.dp)
                                .widthIn(min = 220.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (settingsSubmenu != null) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = VideoOverlayAccent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = when (settingsSubmenu) {
                                                    SettingsSubmenu.AUDIO_OUTPUT -> "Audio Output"
                                                    SettingsSubmenu.PLAYBACK_SPEED -> "Playback Speed"
                                                    SettingsSubmenu.AUDIO_TRACK -> "Audio Track"
                                                    SettingsSubmenu.SUBTITLE_TRACK -> "Subtitle Track"
                                                    SettingsSubmenu.ASPECT_RATIO -> "Aspect Ratio"
                                                    SettingsSubmenu.SLEEP_TIMER -> "Sleep Timer"
                                                    null -> ""
                                                },
                                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = VideoOverlayAccent,
                                            )
                                        }
                                    },
                                    onClick = { settingsSubmenu = null },
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.8.dp)
                            }

                            when (settingsSubmenu) {
                                null -> {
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
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.SLEEP_TIMER },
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
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.AUDIO_OUTPUT },
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Audio Track", color = Color.White) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Audiotrack,
                                                contentDescription = null,
                                                tint = Color.White,
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.AUDIO_TRACK },
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Subtitles", color = Color.White) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.ClosedCaption,
                                                contentDescription = null,
                                                tint = VideoOverlayAccent,
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.SUBTITLE_TRACK },
                                    )

                                    val isCustomSpeed = uiState.playbackSpeed != 1.0f
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Playback Speed (${uiState.playbackSpeed}x)",
                                                color = if (isCustomSpeed) VideoOverlayAccent else Color.White,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Speed,
                                                contentDescription = null,
                                                tint = if (isCustomSpeed) VideoOverlayAccent else Color.White,
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.PLAYBACK_SPEED },
                                    )

                                    val isNonDefaultRatio = uiState.resizeMode != VideoResizeMode.FIT
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Aspect Ratio (${uiState.resizeMode.label})",
                                                color = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.AspectRatio,
                                                contentDescription = null,
                                                tint = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.5f),
                                                modifier = Modifier.size(12.dp),
                                            )
                                        },
                                        onClick = { settingsSubmenu = SettingsSubmenu.ASPECT_RATIO },
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Subtitle Settings", color = Color.White) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Tune,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.85f),
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            settingsSubmenu = null
                                            onShowSheet(ActiveSheet.SUBTITLE_STYLES)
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
                                            settingsSubmenu = null
                                            onTakeScreenshot()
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
                                            settingsSubmenu = null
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
                                            settingsSubmenu = null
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
                                            settingsSubmenu = null
                                            onShowSheet(ActiveSheet.MORE_OPTIONS)
                                        },
                                    )
                                }
                                SettingsSubmenu.AUDIO_OUTPUT -> {
                                    if (uiState.audioOutputDevices.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Default Speaker", color = Color.White) },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = VideoOverlayAccent)
                                            },
                                            trailingIcon = {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    } else {
                                        uiState.audioOutputDevices.forEach { device ->
                                            val icon = when (device.type) {
                                                org.lumio.core.platform.audio.AudioDeviceType.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
                                                org.lumio.core.platform.audio.AudioDeviceType.WIRED_HEADPHONES -> Icons.Default.Headphones
                                                org.lumio.core.platform.audio.AudioDeviceType.BLUETOOTH -> Icons.Default.Bluetooth
                                                org.lumio.core.platform.audio.AudioDeviceType.USB -> Icons.Default.Usb
                                                else -> Icons.Default.Speaker
                                            }
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        device.name,
                                                        color = if (device.isSelected) VideoOverlayAccent else Color.White,
                                                        fontWeight = if (device.isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = if (device.isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (device.isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                    }
                                                },
                                                onClick = {
                                                    onSelectAudioOutput(device)
                                                    showMoreMenu = false
                                                    settingsSubmenu = null
                                                },
                                            )
                                        }
                                    }
                                }
                                SettingsSubmenu.PLAYBACK_SPEED -> {
                                    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                                    speeds.forEach { spd ->
                                        val isSelected = kotlin.math.abs(uiState.playbackSpeed - spd) < 0.04f
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${spd}x",
                                                    color = if (isSelected) VideoOverlayAccent else Color.White,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                }
                                            },
                                            onClick = {
                                                onSetPlaybackSpeed(spd)
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    }
                                }
                                SettingsSubmenu.AUDIO_TRACK -> {
                                    val tracks = uiState.tracksState.audioTracks
                                    if (tracks.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Default Audio Track", color = Color.White) },
                                            leadingIcon = { Icon(Icons.Default.Audiotrack, contentDescription = null, tint = VideoOverlayAccent) },
                                            trailingIcon = { Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent) },
                                            onClick = {
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    } else {
                                        tracks.forEach { track ->
                                            val isSelected = track.id == uiState.tracksState.selectedAudioTrackId
                                            DropdownMenuItem(
                                                text = {
                                                    val labelText = buildString {
                                                        append(track.label?.ifBlank { null } ?: track.language ?: "Audio Track")
                                                        track.channels?.let { append(" ($it ch)") }
                                                    }
                                                    Text(
                                                        labelText,
                                                        color = if (isSelected) VideoOverlayAccent else Color.White,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Default.Audiotrack,
                                                        contentDescription = null,
                                                        tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                    }
                                                },
                                                onClick = {
                                                    onSelectAudioTrack(track.id)
                                                    showMoreMenu = false
                                                    settingsSubmenu = null
                                                },
                                            )
                                        }
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.8.dp)
                                        DropdownMenuItem(
                                            text = { Text("Floating Delay Sync...", color = VideoOverlayAccent) },
                                            leadingIcon = {
                                                Icon(Icons.Default.Tune, contentDescription = null, tint = VideoOverlayAccent)
                                            },
                                            onClick = {
                                                onSetActiveSyncMode(org.lumio.feature.player.SyncAdjustmentMode.AUDIO)
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    }
                                }
                                SettingsSubmenu.SUBTITLE_TRACK -> {
                                    val tracks = uiState.tracksState.subtitleTracks
                                    val selectedId = uiState.tracksState.selectedSubtitleTrackId
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Off",
                                                color = if (selectedId == null) VideoOverlayAccent else Color.White,
                                                fontWeight = if (selectedId == null) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        trailingIcon = {
                                            if (selectedId == null) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                            }
                                        },
                                        onClick = {
                                            onSelectSubtitleTrack(null)
                                            showMoreMenu = false
                                            settingsSubmenu = null
                                        },
                                    )
                                    tracks.forEach { track ->
                                        val isSelected = track.id == selectedId
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    track.label?.ifBlank { null } ?: track.language ?: "Track",
                                                    color = if (isSelected) VideoOverlayAccent else Color.White,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                }
                                            },
                                            onClick = {
                                                onSelectSubtitleTrack(track.id)
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.8.dp)
                                    DropdownMenuItem(
                                        text = { Text("Floating Delay Sync...", color = VideoOverlayAccent) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Tune, contentDescription = null, tint = VideoOverlayAccent)
                                        },
                                        onClick = {
                                            onSetActiveSyncMode(org.lumio.feature.player.SyncAdjustmentMode.SUBTITLE)
                                            showMoreMenu = false
                                            settingsSubmenu = null
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("More Subtitle Settings...", color = VideoOverlayAccent) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Tune, contentDescription = null, tint = VideoOverlayAccent)
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            settingsSubmenu = null
                                            onShowSheet(ActiveSheet.SUBTITLE_STYLES)
                                        },
                                    )
                                }
                                SettingsSubmenu.ASPECT_RATIO -> {
                                    val modes = listOf(
                                        VideoResizeMode.FIT to "Fit to Screen",
                                        VideoResizeMode.CROP to "Zoom (Crop to Fill)",
                                        VideoResizeMode.FILL to "Stretch (Fill Screen)",
                                        VideoResizeMode.RATIO_16_9 to "16:9 Widescreen",
                                        VideoResizeMode.RATIO_4_3 to "4:3 Standard",
                                        VideoResizeMode.ORIGINAL to "Original (100%)",
                                    )
                                    modes.forEach { (mode, label) ->
                                        val isSelected = uiState.resizeMode == mode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    label,
                                                    color = if (isSelected) VideoOverlayAccent else Color.White,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                }
                                            },
                                            onClick = {
                                                onSelectResizeMode(mode)
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    }
                                }
                                SettingsSubmenu.SLEEP_TIMER -> {
                                    val options = listOf(
                                        null to "Off",
                                        15 to "15 minutes",
                                        30 to "30 minutes",
                                        45 to "45 minutes",
                                        60 to "60 minutes",
                                        -1 to "End of Video",
                                    )
                                    options.forEach { (min, label) ->
                                        val isSelected = uiState.sleepTimerRemainingMinutes == min
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    label,
                                                    color = if (isSelected) VideoOverlayAccent else Color.White,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, contentDescription = null, tint = VideoOverlayAccent)
                                                }
                                            },
                                            onClick = {
                                                onSetSleepTimer(min)
                                                showMoreMenu = false
                                                settingsSubmenu = null
                                            },
                                        )
                                    }
                                }
                            }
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
                    modifier = Modifier
                        .align(Alignment.Center)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    onUserInteraction()
                                }
                            }
                        }
                        .animateEnterExit(
                            enter = scaleIn(
                                initialScale = 0.68f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) + fadeIn(tween(200)),
                            exit = scaleOut(
                                targetScale = 0.75f,
                                animationSpec = tween(200, easing = FastOutLinearInEasing),
                            ) + fadeOut(tween(180)),
                        ),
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
                                PlayPauseMorphIcon(
                                    isPlaying = uiState.isPlaying,
                                    tint = VideoOverlayAccent,
                                    iconSize = 38.dp,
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



                    // Transport Button Feedback Pill
                    AnimatedVisibility(
                        visible = buttonFeedback != null,
                        enter = fadeIn(androidx.compose.animation.core.tween(100)) + androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(100)),
                        exit = fadeOut(androidx.compose.animation.core.tween(150)) + androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(150)),
                        modifier = Modifier.graphicsLayer { translationY = with(density) { (-74).dp.toPx() } },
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
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    onUserInteraction()
                                }
                            }
                        }
                        .animateEnterExit(
                            enter = slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = tween(280, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)),
                            ) + fadeIn(tween(200)),
                            exit = slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = tween(220, easing = FastOutLinearInEasing),
                            ) + fadeOut(tween(180)),
                        )
                        .padding(horizontal = LumioTheme.spacing.marginMobile, vertical = LumioTheme.spacing.space8),
                ) {
                    uiState.activeSyncMode?.let { syncMode ->
                        FloatingSyncHud(
                            syncMode = syncMode,
                            audioDelayMs = uiState.audioDelayMs,
                            subtitleDelayMs = uiState.subtitleDelayMs,
                            onAdjustSync = onAdjustActiveSync,
                            onResetSync = onResetActiveSync,
                            onDismiss = { onSetActiveSyncMode(null) },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = LumioTheme.spacing.space8),
                        )
                    }

                    PlayerTimelineSection(
                        positionStream = positionStream,
                        positionProvider = positionProvider,
                        duration = uiState.duration,
                        abRepeatStart = uiState.abRepeatStart,
                        abRepeatEnd = uiState.abRepeatEnd,
                        chapterFractions = uiState.chapterFractions,
                        showRemainingTime = uiState.showRemainingTime,
                        decoderPriority = uiState.decoderPriority,
                        onSeekTo = onSeekTo,
                        onSeekPreview = onSeekPreview,
                        onToggleRemainingTime = onToggleRemainingTime,
                        onCycleDecoderPriority = onCycleDecoderPriority,
                    )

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
                                            val subTracks = uiState.tracksState.subtitleTracks
                                            val hasSubtitle = uiState.tracksState.selectedSubtitleTrackId != null
                                            Box {
                                                IconButton(
                                                    onClick = {
                                                        if (subTracks.size > 1) {
                                                            isSubtitleMenuOpen = true
                                                        } else {
                                                            onToggleSubtitles()
                                                        }
                                                    },
                                                    modifier = Modifier.size(38.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.ClosedCaption,
                                                        contentDescription = if (hasSubtitle) "Turn Subtitles Off" else "Turn Subtitles On",
                                                        tint = if (hasSubtitle) VideoOverlayAccent else Color.White.copy(alpha = 0.55f),
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }

                                                DropdownMenu(
                                                    expanded = isSubtitleMenuOpen,
                                                    onDismissRequest = { isSubtitleMenuOpen = false },
                                                    modifier = Modifier
                                                        .background(Color(0xFF18181C).copy(alpha = 0.96f))
                                                        .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                                                        .heightIn(max = 280.dp),
                                                    shape = RoundedCornerShape(14.dp),
                                                ) {
                                                    val isOff = uiState.tracksState.selectedSubtitleTrackId == null
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = "Off",
                                                                color = if (isOff) VideoOverlayAccent else Color.White,
                                                                fontWeight = if (isOff) FontWeight.Bold else FontWeight.Normal,
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = null,
                                                                tint = if (isOff) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                            )
                                                        },
                                                        trailingIcon = {
                                                            if (isOff) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = VideoOverlayAccent,
                                                                )
                                                            }
                                                        },
                                                        onClick = {
                                                            onSelectSubtitleTrack(null)
                                                            isSubtitleMenuOpen = false
                                                        },
                                                    )

                                                    HorizontalDivider(
                                                        color = Color.White.copy(alpha = 0.12f),
                                                        thickness = 0.5.dp,
                                                    )

                                                    subTracks.forEach { track ->
                                                        val isSelected = track.id == uiState.tracksState.selectedSubtitleTrackId
                                                        val label = track.label ?: track.language?.uppercase() ?: "Subtitle ${track.id}"
                                                        val details = track.codec?.uppercase()
                                                        DropdownMenuItem(
                                                            text = {
                                                                Column {
                                                                    Text(
                                                                        text = label,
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
                                                                    imageVector = Icons.Default.ClosedCaption,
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
                                                                onSelectSubtitleTrack(track.id)
                                                                isSubtitleMenuOpen = false
                                                            },
                                                        )
                                                    }

                                                    HorizontalDivider(
                                                        color = Color.White.copy(alpha = 0.12f),
                                                        thickness = 0.5.dp,
                                                    )

                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = "Download Subtitles...",
                                                                color = Color.White,
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Default.Search,
                                                                contentDescription = null,
                                                                tint = Color.White.copy(alpha = 0.8f),
                                                            )
                                                        },
                                                        onClick = {
                                                            isSubtitleMenuOpen = false
                                                            onShowSheet(ActiveSheet.ONLINE_SUBTITLES)
                                                        },
                                                    )

                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = "Subtitle & Sync Settings...",
                                                                color = Color.White,
                                                            )
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Default.Tune,
                                                                contentDescription = null,
                                                                tint = Color.White.copy(alpha = 0.8f),
                                                            )
                                                        },
                                                        onClick = {
                                                            isSubtitleMenuOpen = false
                                                            onShowSheet(ActiveSheet.SUBTITLE_STYLES)
                                                        },
                                                    )
                                                }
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
                                                onCycleMode = onCycleResizeMode,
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
                                    onCycleMode = onCycleResizeMode,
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
private fun ColumnScope.PlayerTimelineSection(
    positionStream: StateFlow<Duration>? = null,
    positionProvider: () -> Duration,
    duration: Duration,
    abRepeatStart: Duration?,
    abRepeatEnd: Duration?,
    chapterFractions: List<Float>,
    showRemainingTime: Boolean,
    decoderPriority: org.lumio.core.model.playback.DecoderPriority,
    onSeekTo: (Duration) -> Unit,
    onSeekPreview: (Duration?) -> Unit,
    onToggleRemainingTime: () -> Unit,
    onCycleDecoderPriority: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val livePosition by (positionStream?.collectAsStateWithLifecycle()
        ?: androidx.compose.runtime.remember(positionProvider) {
            androidx.compose.runtime.derivedStateOf { positionProvider() }
        })
    val currentPosition = livePosition
    val durationMs = duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
    val currentPosMs = currentPosition.inWholeMilliseconds.toFloat().coerceIn(0f, durationMs)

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
        val targetMs = seekSliderValue.toLong()
        val diffMs = targetMs - currentPosition.inWholeMilliseconds
        val diffSec = diffMs / 1000L

        androidx.compose.material3.Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color.Black.copy(alpha = 0.88f),
            border = androidx.compose.foundation.BorderStroke(1.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = TimeFormatter.formatDuration(targetMs),
                    style = LumioTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = Color.White,
                )
                if (diffSec != 0L) {
                    Text(
                        text = "[${if (diffSec > 0) "+" else ""}${diffSec}s]",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = VideoOverlayAccent,
                    )
                }
            }
        }
    }

    // Timeline Slider & Timestamps
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val elapsedTargetMs = if (isUserSeeking) seekSliderValue.toLong() else currentPosition.inWholeMilliseconds
        val elapsedSec = elapsedTargetMs / 1000L
        val formattedElapsed = remember(elapsedSec) {
            TimeFormatter.formatDuration(elapsedTargetMs)
        }

        Text(
            text = formattedElapsed,
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
            ),
            color = Color.White,
        )

        val haptic = LocalHapticFeedback.current
        var lastSeekbarTickSec by remember { mutableStateOf(0L) }

        val startFrac = abRepeatStart?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }
        val endFrac = abRepeatEnd?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }

        LumioThinSlider(
            value = if (isUserSeeking) seekSliderValue else currentPosMs,
            onValueChange = { value ->
                isUserSeeking = true
                seekSliderValue = value
                onSeekPreview(value.toLong().milliseconds)
                val tick10s = (value / 10_000f).toLong()
                if (tick10s != lastSeekbarTickSec) {
                    lastSeekbarTickSec = tick10s
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val aMs = abRepeatStart?.inWholeMilliseconds?.toFloat()
                val bMs = abRepeatEnd?.inWholeMilliseconds?.toFloat()
                if ((aMs != null && abs(value - aMs) < 600f) ||
                    (bMs != null && abs(value - bMs) < 600f)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            onValueChangeFinished = {
                onSeekTo(seekSliderValue.toLong().milliseconds)
                onSeekPreview(null)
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
            chapterFractions = chapterFractions,
        )

        val remainingMs = (duration - currentPosition).inWholeMilliseconds.coerceAtLeast(0L)
        val remainingSec = remainingMs / 1000L
        val totalSec = duration.inWholeSeconds
        val formattedRemaining = remember(remainingSec, showRemainingTime, totalSec) {
            if (showRemainingTime) {
                "-${TimeFormatter.formatDuration(remainingMs)}"
            } else {
                TimeFormatter.formatDuration(duration.inWholeMilliseconds)
            }
        }
        Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color.Black.copy(alpha = 0.50f),
            border = BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier.clickable { onToggleRemainingTime() },
        ) {
            Text(
                text = formattedRemaining,
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                ),
                color = if (showRemainingTime) VideoOverlayAccent else Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            shape = RoundedCornerShape(4.dp),
            color = when (decoderPriority) {
                org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> Color(0xFFFF9800).copy(alpha = 0.22f)
                org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> Color(0xFF00E676).copy(alpha = 0.22f)
                org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
                org.lumio.core.model.playback.DecoderPriority.AUTO -> VideoOverlayAccent.copy(alpha = 0.22f)
            },
            border = BorderStroke(
                0.6.dp,
                when (decoderPriority) {
                    org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> Color(0xFFFF9800).copy(alpha = 0.65f)
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> Color(0xFF00E676).copy(alpha = 0.65f)
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
                    org.lumio.core.model.playback.DecoderPriority.AUTO -> VideoOverlayAccent.copy(alpha = 0.65f)
                },
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable { onCycleDecoderPriority() },
        ) {
            Text(
                text = when (decoderPriority) {
                    org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> "SW"
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> "HW+"
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
                    org.lumio.core.model.playback.DecoderPriority.AUTO -> "HW"
                },
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                ),
                color = when (decoderPriority) {
                    org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> Color(0xFFFF9800)
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> Color(0xFF00E676)
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
                    org.lumio.core.model.playback.DecoderPriority.AUTO -> VideoOverlayAccent
                },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AspectRatioMenuButton(
    currentMode: VideoResizeMode,
    onSelectMode: (VideoResizeMode) -> Unit,
    onCycleMode: () -> Unit = {},
    modifier: Modifier = Modifier,
    onMenuOpenChange: (Boolean) -> Unit = {},
) {
    var showMenu by remember { mutableStateOf(false) }
    LaunchedEffect(showMenu) {
        onMenuOpenChange(showMenu)
    }
    val isNonDefaultRatio = currentMode != VideoResizeMode.FIT

    val badgeLabel = when (currentMode) {
        VideoResizeMode.FIT -> "Fit"
        VideoResizeMode.CROP -> "Zoom"
        VideoResizeMode.FILL -> "Stretch"
        VideoResizeMode.RATIO_16_9 -> "16:9"
        VideoResizeMode.RATIO_4_3 -> "4:3"
        VideoResizeMode.ORIGINAL -> "Orig"
    }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color.Transparent,
            border = null,
            modifier = Modifier
                .height(36.dp)
                .combinedClickable(
                    onClick = { onCycleMode() },
                    onLongClick = { showMenu = true },
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AspectRatio,
                    contentDescription = "Aspect Ratio",
                    tint = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = badgeLabel,
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                )
            }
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

