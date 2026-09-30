package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

@Composable
fun HeroMedia(
    mediaItem: MediaItem,
    position: PlaybackPosition?,
    onResumeClick: (MediaItem) -> Unit,
    onStartOverClick: (MediaItem) -> Unit = {},
    onDetailsClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    thumbnailUrl: Any? = null,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "heroMediaScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.5f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(LumioTheme.customShapes.cardLarge)
            .border(
                BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                shape = LumioTheme.customShapes.cardLarge,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onResumeClick(mediaItem) },
            ),
    ) {
        // Background Artwork
        val effectiveModel = thumbnailUrl ?: mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }
        if (effectiveModel != null) {
            AsyncImage(
                model = effectiveModel,
                contentDescription = mediaItem.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LumioTheme.colors.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (mediaItem.isAudio) Icons.Default.MusicNote else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = LumioTheme.colors.outline.copy(alpha = 0.4f),
                    modifier = Modifier.size(64.dp),
                )
            }
        }

        // Cinematic Multi-Stop Gradient Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.40f to Color(0x22000000),
                        0.75f to Color(0xBB000000),
                        1.0f to Color(0xF0000000),
                    ),
                ),
        )

        // Content Layer
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            // Context Tag
            Text(
                text = if (mediaItem.isAudio) "CONTINUE LISTENING" else "CONTINUE WATCHING",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
                color = LumioTheme.colors.primary,
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Title
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Subtitle: e.g. "12:45 / 24:17 • 720p • 12m left"
            val currentPosMs = position?.positionMs ?: 0L
            val totalDurMs = if (mediaItem.durationMs > 0) mediaItem.durationMs else position?.durationMs ?: 0L
            val subtitleInfo = buildString {
                if (totalDurMs > 0) {
                    append(TimeFormatter.formatDuration(currentPosMs))
                    append(" / ")
                    append(TimeFormatter.formatDuration(totalDurMs))
                }
                mediaItem.formattedResolution?.let {
                    if (isNotEmpty()) append(" • ")
                    append(it)
                }
                val remainingMs = (totalDurMs - currentPosMs).coerceAtLeast(0L)
                if (remainingMs > 60_000L) {
                    if (isNotEmpty()) append(" • ")
                    append("${remainingMs / 60_000L}m left")
                }
            }

            if (subtitleInfo.isNotBlank()) {
                Text(
                    text = subtitleInfo,
                    style = LumioTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(LumioTheme.customShapes.indicator),
                color = LumioTheme.colors.primary,
                trackColor = Color.White.copy(alpha = 0.25f),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Resume Button
                Button(
                    onClick = { onResumeClick(mediaItem) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    shape = LumioTheme.customShapes.pill,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (progress > 0f) "Resume" else "Play",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                if (progress > 0f) {
                    // Start Over Button
                    OutlinedButton(
                        onClick = { onStartOverClick(mediaItem) },
                        shape = LumioTheme.customShapes.pill,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.45f),
                            contentColor = Color.White,
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Start Over",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Details Button
                IconButton(
                    onClick = { onDetailsClick(mediaItem) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Details",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
