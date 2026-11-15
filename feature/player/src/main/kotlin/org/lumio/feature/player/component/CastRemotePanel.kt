package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.filterIsInstance
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.model.PlayerAction
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Phone-side remote for playback that is happening on a TV or external display.
 *
 * This replaces the local transport controls entirely: every control here acts on the receiver
 * (through [PlayerAction]s the ViewModel routes to the cast manager), so nothing on this screen
 * can drift out of sync with what the TV is actually doing.
 */
@Composable
fun CastRemotePanel(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.88f),
        ),
        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .widthIn(max = 420.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            DestinationPill(uiState)

            Text(
                text = uiState.mediaItem?.title ?: "Now Playing",
                style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            RemoteProgress(uiState = uiState, onAction = onAction)

            // Transport acts on the receiver. Speed, tracks and frame tools are deliberately
            // absent: the Default Media Receiver does not honour most of them, and showing
            // controls that silently do nothing is worse than not showing them.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = { onAction(PlayerAction.PlayPrevious) }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                }
                IconButton(onClick = { onAction(PlayerAction.SeekBy((-10_000).milliseconds)) }) {
                    Icon(Icons.Default.Replay10, contentDescription = "Back 10 seconds", tint = Color.White)
                }
                IconButton(
                    onClick = { onAction(PlayerAction.TogglePlayPause) },
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = { onAction(PlayerAction.SeekBy(10_000.milliseconds)) }) {
                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
                }
                IconButton(onClick = { onAction(PlayerAction.PlayNext) }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (uiState.isMuted || uiState.systemVolume <= 0.01f) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = "TV volume",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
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
                    style = LumioTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }

            // Leaving the TV is never the primary action while something is playing on it.
            TextButton(onClick = { onAction(PlayerAction.StopCasting) }) {
                Text(
                    text = "Stop casting",
                    style = LumioTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun DestinationPill(uiState: PlayerUiState) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = LumioTheme.colors.primary.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (uiState.isCastingMedia && uiState.isRemoteBuffering) {
                CircularProgressIndicator(
                    color = LumioTheme.colors.primary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = if (uiState.isCastingMedia) Icons.Default.CastConnected else Icons.Default.Tv,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = when {
                    uiState.isCastingMedia ->
                        "Casting to ${uiState.castDeviceName ?: "TV"}"
                    else ->
                        "Playing on ${uiState.externalDisplayName ?: "External Display"}"
                },
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.primary,
            )
        }
    }
}

/** Elapsed / remaining on the left and right, with a non-interactive bar between them. */
@Composable
private fun RemoteProgress(
    uiState: PlayerUiState,
    onAction: (PlayerAction) -> Unit,
) {
    val duration = uiState.duration
    val position = uiState.currentPosition.coerceAtMost(duration)
    val remoteFraction = if (duration > Duration.ZERO) {
        (position / duration).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    // While the thumb is held, show the dragged value instead of the polled remote clock.
    // Binding straight to the remote position makes the thumb snap back under the finger,
    // and firing SeekTo on every drag tick floods the receiver with seek commands.
    var draggedFraction by remember { mutableStateOf<Float?>(null) }

    // Slider only reports a finished gesture for a release, so a cancelled drag would leave
    // the thumb pinned to the dragged value and never send the seek. Watch the drag
    // interaction directly to catch the cancel.
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.filterIsInstance<DragInteraction.Cancel>().collect {
            draggedFraction = null
        }
    }

    val displayFraction = draggedFraction ?: remoteFraction

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = displayFraction,
            onValueChange = { draggedFraction = it },
            interactionSource = interactionSource,
            onValueChangeFinished = {
                draggedFraction?.let { pct ->
                    if (duration > Duration.ZERO) {
                        onAction(PlayerAction.SeekTo(duration * pct.toDouble()))
                    }
                }
                draggedFraction = null
            },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = LumioTheme.colors.primary,
                activeTrackColor = LumioTheme.colors.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatDuration(if (draggedFraction != null) duration * displayFraction.toDouble() else position),
                style = LumioTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
            )
            Text(
                text = formatDuration(duration - position),
                style = LumioTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
            )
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

