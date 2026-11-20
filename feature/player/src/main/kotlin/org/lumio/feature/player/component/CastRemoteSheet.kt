package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.flow.filterIsInstance
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.PlayerAction
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
fun CastRemoteSheet(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isAudio = uiState.mediaItem?.isAudio == true
    val artworkUri = uiState.mediaItem?.path?.ifBlank { uiState.mediaItem?.uri }
        ?: uiState.mediaItem?.uri.orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A)),
    ) {
        // Subtle blurred artwork cinema backdrop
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
                    .blur(32.dp)
                    .alpha(0.30f),
            )
        }

        // Dark gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0A).copy(alpha = 0.85f),
                            Color(0xFF0A0A0A).copy(alpha = 0.95f),
                        ),
                    ),
                ),
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
            // --- TOP BAR ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onDismiss) {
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
                    Text(
                        text = "CASTING",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = LumioTheme.colors.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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
                            text = "Casting to ${uiState.castDeviceName ?: "TV"}",
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            onAction(
                                if (isAudio) {
                                    PlayerAction.ShowSheet(ActiveSheet.AUDIO_TRACKS)
                                } else {
                                    PlayerAction.ShowSheet(ActiveSheet.SUBTITLE_TRACKS)
                                }
                            )
                        },
                    ) {
                        Icon(
                            imageVector = if (isAudio) Icons.Default.Audiotrack else Icons.Default.Subtitles,
                            contentDescription = "Tracks",
                            tint = Color.White.copy(alpha = 0.9f),
                        )
                    }

                    ScreencastButton()
                }
            }

            // --- CENTER STAGE ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val aspect = if (isAudio) 1f else 16f / 9f
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1E1E24),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth(if (isAudio) 0.65f else 0.88f)
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(18.dp)),
                ) {
                    if (artworkUri.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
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
                                imageVector = if (isAudio) Icons.Default.Audiotrack else Icons.Default.Tv,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                }

                Text(
                    text = uiState.mediaItem?.title ?: "Now Playing",
                    style = LumioTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )

                val badgeText = when {
                    isAudio -> "Stereo • Audio"
                    uiState.videoHeight != null && uiState.videoHeight!! >= 2160 -> "4K UHD"
                    uiState.videoHeight != null && uiState.videoHeight!! >= 1080 -> "1080p FHD"
                    uiState.videoHeight != null && uiState.videoHeight!! >= 720 -> "720p HD"
                    uiState.mediaItem?.height != null && uiState.mediaItem!!.height!! >= 1080 -> "1080p"
                    uiState.mediaItem?.height != null && uiState.mediaItem!!.height!! >= 720 -> "720p"
                    else -> "HD Video"
                }

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
                ) {
                    Text(
                        text = badgeText,
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // --- SEEK BAR WITH OPTIMISTIC DRAG STATE ---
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            ) {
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
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(currentSeekDuration),
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.75f),
                    )
                    Text(
                        text = "-${formatDuration(remainingDuration)}",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }

            // --- PRIMARY TRANSPORT CONTROLS ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(
                    onClick = { onAction(PlayerAction.SeekBy((-10).seconds)) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Rewind 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }

                IconButton(
                    onClick = { onAction(PlayerAction.PlayPrevious) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Surface(
                    onClick = { onAction(PlayerAction.TogglePlayPause) },
                    shape = CircleShape,
                    color = LumioTheme.colors.primary,
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isRemoteBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = Color.Black,
                                strokeWidth = 3.dp,
                            )
                        } else {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onAction(PlayerAction.PlayNext) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }

                IconButton(
                    onClick = { onAction(PlayerAction.SeekBy(10.seconds)) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // --- BOTTOM UTILITY DECK ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Color(0xFF16161A).copy(alpha = 0.85f),
                        RoundedCornerShape(20.dp),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // TV Volume Slider + Mute Icon + Percentage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(
                        onClick = { onAction(PlayerAction.ToggleMute) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.isMuted || uiState.systemVolume <= 0.01f) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = "TV Volume Mute",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Slider(
                        value = uiState.systemVolume,
                        onValueChange = { onAction(PlayerAction.SetVolume(it)) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = LumioTheme.colors.primary,
                            activeTrackColor = LumioTheme.colors.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                        ),
                    )

                    Text(
                        text = "${(uiState.systemVolume * 100).toInt()}%",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.width(38.dp),
                        textAlign = TextAlign.End,
                    )
                }

                // Playback Speed Chips & Queue Trigger
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
                        speeds.forEach { spd ->
                            val isSelected = Math.abs(uiState.playbackSpeed - spd) < 0.05f
                            Surface(
                                onClick = { onAction(PlayerAction.SetSpeed(spd)) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isSelected) LumioTheme.colors.primary else Color.White.copy(alpha = 0.15f),
                                ),
                                modifier = Modifier.height(28.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${spd}x",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) Color.Black else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { onAction(PlayerAction.ShowSheet(ActiveSheet.QUEUE)) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Queue / Up Next",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Disconnect Trigger
            TextButton(
                onClick = {
                    onAction(PlayerAction.StopCasting)
                    onDismiss()
                },
            ) {
                Text(
                    text = "Disconnect from ${uiState.castDeviceName ?: "TV"}",
                    style = LumioTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.60f),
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
        "%d:%02d".format(minutes, seconds)
    }
}
