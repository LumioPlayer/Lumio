package org.lumio.feature.player.component

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.filterIsInstance
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.PlayerAction
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@Composable
fun CastRemoteSheet(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleOrientation: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val artworkUri = uiState.mediaItem?.path?.ifBlank { uiState.mediaItem?.uri } ?: uiState.mediaItem?.uri.orEmpty()
    val castDialogAnchor = remember { mutableStateOf<MediaRouteButton?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0C)),
    ) {
        // Off-screen MediaRouteButton to anchor native cast chooser
        Box(modifier = Modifier.size(1.dp)) {
            AndroidView(
                factory = { ctx ->
                    MediaRouteButton(ctx).apply {
                        setUpCastRoute(ctx)
                        castDialogAnchor.value = this
                    }
                },
            )
        }

        // Ambient thumbnail tint (max 10-14% opacity)
        if (artworkUri.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(56.dp)
                    .alpha(0.12f),
            )
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            if (isLandscape) {
                // Two-Pane Landscape Layout
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left Pane: Header, Title, Hero Wheel
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CastRemoteHeader(
                            uiState = uiState,
                            onDismiss = onDismiss,
                            onAction = onAction,
                            onToggleOrientation = onToggleOrientation,
                        )

                        MediaTitleStrip(title = uiState.mediaItem?.title ?: "Now Playing")

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CastRemoteWheel(
                                uiState = uiState,
                                onAction = onAction,
                            )
                        }
                    }

                    // Right Pane: Quick Actions, Playback Dock
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        QuickActionGrid(
                            uiState = uiState,
                            onAction = onAction,
                            onOpenCastDialog = {
                                castDialogAnchor.value?.let { button ->
                                    if (!button.showDialog()) {
                                        button.performClick()
                                    }
                                }
                            },
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        PlaybackDock(
                            uiState = uiState,
                            onAction = onAction,
                        )
                    }
                }
            } else {
                // Portrait Single Vertical Column
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    CastRemoteHeader(
                        uiState = uiState,
                        onDismiss = onDismiss,
                        onAction = onAction,
                    )

                    MediaTitleStrip(title = uiState.mediaItem?.title ?: "Now Playing")

                    Spacer(modifier = Modifier.height(6.dp))

                    QuickActionGrid(
                        uiState = uiState,
                        onAction = onAction,
                        onOpenCastDialog = {
                            castDialogAnchor.value?.let { button ->
                                if (!button.showDialog()) {
                                    button.performClick()
                                }
                            }
                        },
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CastRemoteWheel(
                            uiState = uiState,
                            onAction = onAction,
                        )
                    }

                    PlaybackDock(
                        uiState = uiState,
                        onAction = onAction,
                    )
                }
            }
        }
    }
}

@Composable
private fun CastRemoteHeader(
    uiState: PlayerUiState,
    onDismiss: () -> Unit,
    onAction: (PlayerAction) -> Unit,
    onToggleOrientation: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Minimize remote",
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFF22C55E), CircleShape),
                )
                Text(
                    text = uiState.castDeviceName ?: "TV",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (uiState.isRemoteBuffering) "Buffering..." else "Casting",
                style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.65f),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onToggleOrientation != null) {
                IconButton(
                    onClick = onToggleOrientation,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = "Rotate screen",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = {
                    onAction(PlayerAction.StopCasting)
                    onDismiss()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PowerSettingsNew,
                    contentDescription = "Disconnect Cast",
                    tint = LumioTheme.colors.error,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun MediaTitleStrip(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = LumioTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .basicMarquee(iterations = Int.MAX_VALUE)
                .padding(horizontal = 16.dp),
        )

        // Soft gradient fade masks on edges
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(20.dp)
                .align(Alignment.CenterStart)
                .background(Brush.horizontalGradient(listOf(Color(0xFF0A0A0C), Color.Transparent))),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(20.dp)
                .align(Alignment.CenterEnd)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF0A0A0C)))),
        )
    }
}

@Composable
private fun QuickActionGrid(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onOpenCastDialog: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1: Device, Subtitle, Audio Track
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val cardShape = RoundedCornerShape(14.dp)
            val cardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            val cardBg = Color(0xFF18181C)

            // 1. Device
            Surface(
                onClick = onOpenCastDialog,
                shape = cardShape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Device",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        text = uiState.castDeviceName ?: "Cast",
                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2. Subtitle
            val hasSubtitles = uiState.tracksState.subtitleTracks.isNotEmpty()
            Surface(
                onClick = {
                    if (hasSubtitles) onAction(PlayerAction.ShowSheet(ActiveSheet.SUBTITLE_TRACKS))
                },
                enabled = hasSubtitles,
                shape = cardShape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .alpha(if (hasSubtitles) 1f else 0.38f),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Subtitles,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Subtitle",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        text = if (!hasSubtitles) "None" else (uiState.tracksState.selectedSubtitleTrack?.label ?: "Auto"),
                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 3. Audio Track
            Surface(
                onClick = { onAction(PlayerAction.ShowSheet(ActiveSheet.AUDIO_TRACKS)) },
                shape = cardShape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Audio Track",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                    Text(
                        text = uiState.tracksState.selectedAudioTrack?.label ?: "Default",
                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Row 2: Queue & Speed Split Utility Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val cardShape = RoundedCornerShape(14.dp)
            val cardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
            val cardBg = Color(0xFF18181C)

            // Playing Queue (weight 1.7f)
            Surface(
                onClick = { onAction(PlayerAction.ShowSheet(ActiveSheet.QUEUE)) },
                shape = cardShape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .weight(1.7f)
                    .height(48.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Playing Queue",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                    }

                    if (uiState.queue.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "${uiState.currentIndex + 1} / ${uiState.queue.size}",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // Speed Cycling Pill (weight 1f)
            Surface(
                onClick = {
                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    val curIdx = speeds.indexOfFirst { abs(it - uiState.playbackSpeed) < 0.05f }
                    val nextSpd = speeds[(if (curIdx >= 0) curIdx + 1 else 2) % speeds.size]
                    onAction(PlayerAction.SetSpeed(nextSpd))
                },
                shape = cardShape,
                color = cardBg,
                border = cardBorder,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Speed ",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Text(
                        text = "${uiState.playbackSpeed}x",
                        style = LumioTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = LumioTheme.colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybackDock(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
) {
    var showRemainingTime by remember { mutableStateOf(false) }
    val duration = uiState.duration
    val position = uiState.currentPosition.coerceAtMost(duration)
    val remoteFraction = if (duration > Duration.ZERO) {
        (position / duration).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    var draggedFraction by remember { mutableStateOf<Float?>(null) }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.filterIsInstance<DragInteraction.Cancel>().collect {
            draggedFraction = null
        }
    }

    val displayFraction = draggedFraction ?: remoteFraction
    val currentSeekDuration = if (draggedFraction != null) {
        duration * displayFraction.toDouble()
    } else {
        position
    }
    val remainingDuration = (duration - currentSeekDuration).coerceAtLeast(Duration.ZERO)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF16161A).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Slider with optimistic local drag state
            Slider(
                value = displayFraction,
                onValueChange = { draggedFraction = it },
                onValueChangeFinished = {
                    draggedFraction?.let { pct ->
                        if (duration > Duration.ZERO) {
                            onAction(PlayerAction.SeekTo(duration * pct.toDouble()))
                        }
                    }
                    draggedFraction = null
                },
                interactionSource = interactionSource,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = LumioTheme.colors.primary,
                    activeTrackColor = LumioTheme.colors.primary,
                    inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // Timestamps with fontFeatureSettings = "tnum"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (duration > Duration.ZERO) formatDuration(currentSeekDuration) else "--:--",
                    style = LumioTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.75f),
                )
                Text(
                    text = when {
                        duration <= Duration.ZERO -> "--:--"
                        showRemainingTime -> "-${formatDuration(remainingDuration)}"
                        else -> formatDuration(duration)
                    },
                    modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                    style = LumioTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White.copy(alpha = 0.75f),
                )
            }

            // Transport Buttons (52.dp touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onAction(PlayerAction.PlayPrevious) },
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }

                IconButton(
                    onClick = { onAction(PlayerAction.PlayNext) },
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

private fun formatDuration(value: Duration): String {
    val totalSeconds = value.inWholeSeconds.coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

@Preview(name = "Portrait Phone", device = "spec:width=412dp,height=915dp,dpi=420")
@Preview(name = "Landscape Phone", device = "spec:width=915dp,height=412dp,dpi=420")
@Preview(name = "Fold / Tablet", device = "spec:width=673dp,height=841dp,dpi=420")
@Composable
private fun CastRemoteSheetPreview() {
    LumioTheme {
        CastRemoteSheet(
            uiState = PlayerUiState(
                castDeviceName = "Living Room TV",
                isCastConnected = true,
                isCastingMedia = true,
                isRemotePlaying = true,
                systemVolume = 0.65f,
                mediaItem = org.lumio.core.model.media.MediaItem(
                    id = "sample",
                    title = "Big Buck Bunny (Sample MP4) - 4K UHD Special Release",
                    durationMs = 596000L,
                ),
                duration = 596000L.let { (it / 1000).minutes },
                currentPosition = 120000L.let { (it / 1000).minutes },
            ),
            onAction = {},
            onDismiss = {},
        )
    }
}
