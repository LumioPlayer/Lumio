package org.lumio.feature.player.component

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.player.PlayPauseMorphIcon
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.platform.util.findActivity
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerQuickAction
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.VideoResizeMode
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

/**
 * Auto-cleans video filenames by stripping common media extensions, replacing dots and underscores
 * with spaces, and converting words to Title Case (e.g., "paper_beaker_overdrive" -> "Paper Beaker Overdrive").
 */
private fun formatCleanTitle(raw: String): String {
    if (raw.isBlank()) return ""
    val nameWithoutExt = if (raw.contains('.') && raw.substringAfterLast('.').length in 2..4) {
        raw.substringBeforeLast('.')
    } else {
        raw
    }
    val words = nameWithoutExt
        .replace('.', ' ')
        .replace('_', ' ')
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    if (words.isEmpty()) return raw

    return words.joinToString(" ") { word ->
        if (word.all { it.isUpperCase() } && word.length > 1) {
            word
        } else {
            word.lowercase().replaceFirstChar { char ->
                if (char.isLowerCase()) char.titlecase() else char.toString()
            }
        }
    }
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
    onCastClick: () -> Unit = {},
    onToggleNightMode: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleQuickAction: (PlayerQuickAction) -> Unit = {},
    onUserInteraction: () -> Unit = {},
    positionStream: StateFlow<Duration>? = null,
    positionProvider: () -> Duration = { uiState.currentPosition },
    isPortrait: Boolean = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT,
    modifier: Modifier = Modifier,
) {
    var isAudioTrackMenuOpen by remember { mutableStateOf(false) }
    var isSubtitleMenuOpen by remember { mutableStateOf(false) }
    var isAspectRatioMenuOpen by remember { mutableStateOf(false) }

    val isAnyMenuOpen = isAudioTrackMenuOpen || isSubtitleMenuOpen || isAspectRatioMenuOpen

    LaunchedEffect(isAnyMenuOpen) {
        onMenuOpenChange(isAnyMenuOpen)
    }

    LaunchedEffect(uiState.activeSyncMode, uiState.audioDelayMs, uiState.subtitleDelayMs) {
        if (uiState.activeSyncMode != null) {
            delay(5000L)
            onSetActiveSyncMode(null)
        }
    }

    LaunchedEffect(uiState.isControlsVisible) {
        if (!uiState.isControlsVisible && uiState.activeSyncMode != null) {
            onSetActiveSyncMode(null)
        }
    }

    val isScrubbing = uiState.seekPreviewPosition != null && uiState.seekPreviewDeltaMs != null
    val isPanelOpen = uiState.activeSheet != ActiveSheet.NONE

    AnimatedVisibility(
        visible = (uiState.isControlsVisible || isAnyMenuOpen) && !uiState.isLocked && !uiState.isInPipMode && !isScrubbing && !isPanelOpen,
        enter = fadeIn(tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        exit = fadeOut(tween(360, easing = androidx.compose.animation.core.FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Smooth Top Scrim: 0.78 -> 0.40 -> Transparent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.35f)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.78f),
                                Color.Black.copy(alpha = 0.40f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            // Smooth Bottom Scrim: Transparent -> 0.45 -> 0.82
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.82f),
                            ),
                        ),
                    ),
            )

            // Top Bar + Portrait Quick-Tools Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .displayCutoutPadding()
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
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = LumioTheme.spacing.marginMobile,
                            end = LumioTheme.spacing.marginMobile,
                            top = 12.dp,
                            bottom = LumioTheme.spacing.space8,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Back Button: 24dp optical, 48dp touch target
                    FrostedIconButton(
                        onClick = onBackClick,
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Title + Metadata Row (Auto-clean title + Resolution + HW/SW status pill)
                    Column(modifier = Modifier.weight(1f)) {
                        val rawTitle = uiState.mediaItem?.title.orEmpty()
                        val cleanTitle = remember(rawTitle) { formatCleanTitle(rawTitle) }

                        Text(
                            text = cleanTitle,
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            val resolution = uiState.mediaItem?.formattedResolution
                            if (!resolution.isNullOrBlank()) {
                                Text(
                                    text = resolution,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = FontFamily.Monospace,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = VideoOverlayAccent,
                                )
                                Text(
                                    text = "•",
                                    style = LumioTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.5f),
                                )
                            }

                            // Interactive HW / SW status pill
                            val effectiveStage = uiState.activeDecoder?.stage ?: uiState.decoderPriority
                            val isSw = effectiveStage == org.lumio.core.model.playback.DecoderPriority.SOFTWARE
                            val badgeColor = if (isSw) Color(0xFFFF9800) else VideoOverlayAccent
                            val badgeLabel = if (isSw) "SW" else "HW"

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeColor.copy(alpha = 0.20f),
                                border = BorderStroke(0.6.dp, badgeColor.copy(alpha = 0.60f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onCycleDecoderPriority() },
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Top Right Action Row: Cast, PiP, More Options
                    val context = LocalContext.current
                    val activity = remember(context) { context.findActivity() }
                    val supportsPip = remember(activity) {
                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                            activity?.packageManager?.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF141418).copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            ScreencastButton(
                                modifier = Modifier
                                    .size(44.dp)
                                    .minimumInteractiveComponentSize(),
                            )

                            if (supportsPip) {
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
                                    modifier = Modifier
                                        .size(44.dp)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureInPicture,
                                        contentDescription = "Picture in Picture",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onShowSheet(ActiveSheet.MORE_OPTIONS) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More Options",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }

                // Portrait Quick-Tools Dock directly beneath top bar with padding(top = 8.dp)
                if (isPortrait) {
                    QuickToolsDock(
                        uiState = uiState,
                        isPortrait = true,
                        onShowSheet = onShowSheet,
                        onToggleAudioMode = onToggleAudioMode,
                        onTakeScreenshot = onTakeScreenshot,
                        onToggleABRepeat = onToggleABRepeat,
                        onToggleNightMode = onToggleNightMode,
                        onToggleMute = onToggleMute,
                        onToggleStats = onToggleDebugOverlay,
                        onToggleQuickAction = onToggleQuickAction,
                        onUserInteraction = onUserInteraction,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Landscape Quick-Tools Dock Rail docked right-aligned (Alignment.CenterEnd)
            if (!isPortrait && !uiState.isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
                        .padding(end = 16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    QuickToolsDock(
                        uiState = uiState,
                        isPortrait = false,
                        onShowSheet = onShowSheet,
                        onToggleAudioMode = onToggleAudioMode,
                        onTakeScreenshot = onTakeScreenshot,
                        onToggleABRepeat = onToggleABRepeat,
                        onToggleNightMode = onToggleNightMode,
                        onToggleMute = onToggleMute,
                        onToggleStats = onToggleDebugOverlay,
                        onToggleQuickAction = onToggleQuickAction,
                        onUserInteraction = onUserInteraction,
                    )
                }
            }

            // Center Transport Controls (Hidden if locked)
            if (!uiState.isLocked) {
                val hasPrevious = uiState.currentIndex > 0 || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF || uiState.queue.size > 1
                val hasNext = uiState.currentIndex < uiState.queue.lastIndex || uiState.repeatMode != org.lumio.media.playback.api.RepeatMode.OFF
                var buttonFeedback by remember { mutableStateOf<String?>(null) }
                val haptic = LocalHapticFeedback.current

                val heroCornerPercent by animateIntAsState(
                    targetValue = if (uiState.isPlaying) 28 else 50,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "heroCornerPercent",
                )
                val heroShape = RoundedCornerShape(heroCornerPercent)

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
                                    .background(Color(0xFF141418).copy(alpha = 0.56f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "Previous Video",
                                    tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.38f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }

                        // Play/Pause Hero Button: 68.dp translucent dark-glass with spring shape-morphing
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .shadow(elevation = 10.dp, shape = heroShape, spotColor = VideoOverlayAccent.copy(alpha = 0.35f))
                                .clip(heroShape)
                                .background(Color(0xFF141418).copy(alpha = 0.56f))
                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), heroShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isBuffering) {
                                CircularProgressIndicator(
                                    color = VideoOverlayAccent,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp,
                                )
                            } else {
                                PlayPauseMorphIcon(
                                    isPlaying = uiState.isPlaying,
                                    tint = VideoOverlayAccent,
                                    iconSize = 34.dp,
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
                                    .background(Color(0xFF141418).copy(alpha = 0.56f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)), CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Next Video",
                                    tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.38f),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }

                    // Transport Button Feedback Pill
                    AnimatedVisibility(
                        visible = buttonFeedback != null,
                        enter = fadeIn(tween(100)) + scaleIn(tween(100)),
                        exit = fadeOut(tween(150)) + scaleOut(tween(150)),
                        modifier = Modifier.graphicsLayer { translationY = with(density) { (-74).dp.toPx() } },
                    ) {
                        Surface(
                            shape = LumioTheme.customShapes.pill,
                            color = Color.Black.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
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
                        .displayCutoutPadding()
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
                        onSeekTo = onSeekTo,
                        onSeekPreview = onSeekPreview,
                        onToggleRemainingTime = onToggleRemainingTime,
                        onToggleABRepeat = onToggleABRepeat,
                        onUserInteraction = onUserInteraction,
                    )

                    Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

                    // Minimal Bottom Action Row (No Wireframe Boxes)
                    // Left: Lock + Rotate
                    // Right: Subtitles (CC) + Audio Track + Aspect Ratio (Fit) + Tools
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = LumioTheme.spacing.space4),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left Anchor: Lock + Rotate
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FrostedIconButton(
                                onClick = onToggleLock,
                                icon = Icons.Rounded.Lock,
                                contentDescription = "Lock Controls",
                            )

                            FrostedIconButton(
                                onClick = onToggleOrientation,
                                icon = Icons.Rounded.ScreenRotation,
                                contentDescription = "Rotate Screen",
                            )
                        }

                        // Right Anchor: Subtitles + Audio Track + Aspect Ratio + Tools
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Subtitles (CC)
                            val subTracks = uiState.tracksState.subtitleTracks
                            val hasSubtitle = uiState.tracksState.selectedSubtitleTrackId != null
                            Box {
                                FrostedIconButton(
                                    onClick = {
                                        if (subTracks.size > 1) {
                                            isSubtitleMenuOpen = true
                                        } else {
                                            onToggleSubtitles()
                                        }
                                    },
                                    onLongClick = { isSubtitleMenuOpen = true },
                                    icon = Icons.Rounded.ClosedCaption,
                                    contentDescription = if (hasSubtitle) "Turn Subtitles Off" else "Turn Subtitles On",
                                    tint = if (hasSubtitle) VideoOverlayAccent else Color.White.copy(alpha = 0.65f),
                                )

                                DropdownMenu(
                                    expanded = isSubtitleMenuOpen,
                                    onDismissRequest = { isSubtitleMenuOpen = false },
                                    modifier = Modifier
                                        .background(Color(0xFF141418).copy(alpha = 0.95f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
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
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = if (isOff) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                            )
                                        },
                                        trailingIcon = {
                                            if (isOff) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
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
                                                    imageVector = Icons.Rounded.ClosedCaption,
                                                    contentDescription = null,
                                                    tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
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
                                                imageVector = Icons.Rounded.Search,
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
                                                imageVector = Icons.Rounded.Tune,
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

                            // Audio Track
                            val hasMultiAudio = uiState.tracksState.audioTracks.size > 1
                            Box {
                                FrostedIconButton(
                                    onClick = { isAudioTrackMenuOpen = true },
                                    icon = Icons.Rounded.Audiotrack,
                                    contentDescription = "Audio Tracks",
                                    tint = if (hasMultiAudio) VideoOverlayAccent else Color.White,
                                )

                                DropdownMenu(
                                    expanded = isAudioTrackMenuOpen,
                                    onDismissRequest = { isAudioTrackMenuOpen = false },
                                    modifier = Modifier
                                        .background(Color(0xFF141418).copy(alpha = 0.95f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                        .heightIn(max = 260.dp),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    val tracks = uiState.tracksState.audioTracks
                                    if (tracks.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Default Audio Track", color = Color.White) },
                                            leadingIcon = {
                                                Icon(imageVector = Icons.Rounded.Audiotrack, contentDescription = null, tint = VideoOverlayAccent)
                                            },
                                            trailingIcon = {
                                                Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = VideoOverlayAccent)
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
                                                        imageVector = Icons.Rounded.Audiotrack,
                                                        contentDescription = null,
                                                        tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                                                    )
                                                },
                                                trailingIcon = {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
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
                                                    style = LumioTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Surface(
                                                        onClick = { onAdjustAudioDelay(-50L) },
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color.White.copy(alpha = 0.15f),
                                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                                    ) {
                                                        Text("-50ms", color = Color.White, style = LumioTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                                    }
                                                    if (uiState.audioDelayMs != 0L) {
                                                        Surface(
                                                            onClick = onResetAudioDelay,
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = VideoOverlayAccent.copy(alpha = 0.2f),
                                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                                        ) {
                                                            Text("0", color = VideoOverlayAccent, style = LumioTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                                        }
                                                    }
                                                    Surface(
                                                        onClick = { onAdjustAudioDelay(50L) },
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = Color.White.copy(alpha = 0.15f),
                                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                                    ) {
                                                        Text("+50ms", color = Color.White, style = LumioTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                                    }
                                                }
                                            }
                                        },
                                        onClick = {},
                                    )
                                }
                            }

                            // Aspect Ratio
                            AspectRatioMenuButton(
                                currentMode = uiState.resizeMode,
                                onSelectMode = onSelectResizeMode,
                                onCycleMode = onCycleResizeMode,
                                onMenuOpenChange = { isAspectRatioMenuOpen = it },
                            )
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
    onSeekTo: (Duration) -> Unit,
    onSeekPreview: (Duration?) -> Unit,
    onToggleRemainingTime: () -> Unit,
    onToggleABRepeat: () -> Unit = {},
    onUserInteraction: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val livePosition by (positionStream?.collectAsStateWithLifecycle()
        ?: remember(positionProvider) {
            derivedStateOf { positionProvider() }
        })
    val currentPosition = livePosition
    val durationMs = duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
    val currentPosMs = currentPosition.inWholeMilliseconds.toFloat().coerceIn(0f, durationMs)

    var isUserSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }
    var pendingSeekTargetMs by remember { mutableStateOf<Long?>(null) }

    val displayPosMs = when {
        isUserSeeking -> seekSliderValue
        pendingSeekTargetMs != null -> pendingSeekTargetMs!!.toFloat()
        else -> currentPosMs
    }

    LaunchedEffect(currentPosMs, isUserSeeking, pendingSeekTargetMs) {
        if (!isUserSeeking && pendingSeekTargetMs == null) {
            seekSliderValue = currentPosMs
        }
    }

    LaunchedEffect(currentPosMs, pendingSeekTargetMs) {
        val target = pendingSeekTargetMs
        if (target != null && abs(currentPosMs - target.toFloat()) <= 1500f) {
            pendingSeekTargetMs = null
        }
    }

    LaunchedEffect(pendingSeekTargetMs) {
        if (pendingSeekTargetMs != null) {
            delay(1000L)
            pendingSeekTargetMs = null
        }
    }

    // Scrubbing preview pill above timeline
    AnimatedVisibility(
        visible = isUserSeeking,
        enter = fadeIn(tween(100)) + scaleIn(tween(100), initialScale = 0.9f),
        exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.9f),
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        val targetMs = seekSliderValue.toLong()
        val diffMs = targetMs - currentPosition.inWholeMilliseconds
        val diffSec = diffMs / 1000L

        Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color(0xFF141418).copy(alpha = 0.88f),
            border = BorderStroke(0.8.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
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
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
                if (diffSec != 0L) {
                    Text(
                        text = "[${if (diffSec > 0) "+" else ""}${diffSec}s]",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum",
                        ),
                        color = VideoOverlayAccent,
                    )
                }
            }
        }
    }

    // A-B Loop Floating Pill above timeline seekbar
    AnimatedVisibility(
        visible = abRepeatStart != null && !isUserSeeking,
        enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.9f),
        exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.9f),
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        val startStr = TimeFormatter.formatDuration(abRepeatStart!!.inWholeMilliseconds)
        val endStr = abRepeatEnd?.let { TimeFormatter.formatDuration(it.inWholeMilliseconds) } ?: "..."

        Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color(0xFF141418).copy(alpha = 0.90f),
            border = BorderStroke(0.8.dp, VideoOverlayAccent.copy(alpha = 0.65f)),
            shadowElevation = 6.dp,
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "A-B Loop [$startStr → $endStr]",
                    style = LumioTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                )
                Text(
                    text = "•",
                    color = Color.White.copy(alpha = 0.4f),
                    style = LumioTheme.typography.labelSmall,
                )
                Surface(
                    onClick = onToggleABRepeat,
                    shape = LumioTheme.customShapes.pill,
                    color = VideoOverlayAccent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = "Clear",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = VideoOverlayAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }

    // Timeline Slider & Timestamps with matching frosted glass pill styling
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        val elapsedTargetMs = displayPosMs.toLong()
        val elapsedSec = elapsedTargetMs / 1000L
        val formattedElapsed = remember(elapsedSec) {
            TimeFormatter.formatDuration(elapsedTargetMs)
        }

        Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.15f)),
        ) {
            Text(
                text = formattedElapsed,
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        val haptic = LocalHapticFeedback.current
        var lastSeekbarTickSec by remember { mutableStateOf(0L) }

        val startFrac = abRepeatStart?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }
        val endFrac = abRepeatEnd?.let { (it.inWholeMilliseconds.toFloat() / durationMs).coerceIn(0f, 1f) }

        val scrubberStyle = LumioTheme.scrubberStyle
        val (sliderTrackHeight, sliderThumbNormal, sliderThumbPressed) = when (scrubberStyle) {
            org.lumio.core.model.appearance.ScrubberStyle.CAPSULE -> Triple(4.dp, 7.dp, 9.dp)
            org.lumio.core.model.appearance.ScrubberStyle.RAZOR_LINE -> Triple(2.dp, 4.dp, 6.dp)
            org.lumio.core.model.appearance.ScrubberStyle.ACCENT_GLOW -> Triple(5.dp, 8.dp, 10.dp)
        }

        LumioThinSlider(
            value = displayPosMs,
            onValueChange = { value ->
                isUserSeeking = true
                seekSliderValue = value
                onSeekPreview(value.toLong().milliseconds)
                onUserInteraction()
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
                val targetMs = seekSliderValue.toLong()
                onSeekTo(targetMs.milliseconds)
                onSeekPreview(null)
                isUserSeeking = false
                pendingSeekTargetMs = targetMs
            },
            valueRange = 0f..durationMs,
            trackHeight = sliderTrackHeight,
            thumbNormalRadius = sliderThumbNormal,
            thumbPressedRadius = sliderThumbPressed,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = LumioTheme.spacing.space8),
            activeTrackColor = VideoOverlayAccent,
            thumbColor = VideoOverlayAccent,
            markerStartFraction = startFrac,
            markerEndFraction = endFrac,
            chapterFractions = chapterFractions,
        )

        val timeDisplayMode = LumioTheme.timeDisplayMode
        val remainingMs = (duration.inWholeMilliseconds - displayPosMs.toLong()).coerceAtLeast(0L)
        val remainingSec = remainingMs / 1000L
        val totalSec = duration.inWholeSeconds
        val formattedRemaining = remember(remainingSec, showRemainingTime, totalSec, timeDisplayMode) {
            if (timeDisplayMode == org.lumio.core.model.appearance.TimeDisplayMode.ELAPSED_REMAINING || showRemainingTime) {
                "-${TimeFormatter.formatDuration(remainingMs)}"
            } else {
                TimeFormatter.formatDuration(duration.inWholeMilliseconds)
            }
        }
        Surface(
            shape = LumioTheme.customShapes.pill,
            color = Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.15f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable { onToggleRemainingTime() },
        ) {
            Text(
                text = formattedRemaining,
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum",
                ),
                color = if (showRemainingTime) VideoOverlayAccent else Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FrostedIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    onLongClick: (() -> Unit)? = null,
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF141418).copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .size(44.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(24.dp),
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
            shape = CircleShape,
            color = Color(0xFF141418).copy(alpha = 0.56f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .height(44.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .combinedClickable(
                    onClick = { onCycleMode() },
                    onLongClick = { showMenu = true },
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AspectRatio,
                    contentDescription = "Aspect Ratio",
                    tint = if (isNonDefaultRatio) VideoOverlayAccent else Color.White,
                    modifier = Modifier.size(22.dp),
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
                .background(Color(0xFF141418).copy(alpha = 0.95f))
                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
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
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = if (isSelected) VideoOverlayAccent else Color.White.copy(alpha = 0.7f),
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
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
