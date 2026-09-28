package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val percentWatched = (progress * 100).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.5f)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onResumeClick(mediaItem) },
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
                        0.35f to Color(0x33000000),
                        0.7f to Color(0xCC000000),
                        1.0f to Color(0xEE000000),
                    ),
                ),
        )

        // Top Right: "XX% watched" badge
        if (percentWatched > 0) {
            Text(
                text = "$percentWatched% watched",
                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        // Content Layer
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            // "Continue Watching" pill badge
            Box(
                modifier = Modifier
                    .background(
                        color = Color.White.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (mediaItem.isAudio) "Continue Listening" else "Continue Watching",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                    color = Color.Black,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Title
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(3.dp))

            // Subtitle: e.g. "12:45 / 24:17 • 720p"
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
            }

            if (subtitleInfo.isNotBlank()) {
                Text(
                    text = subtitleInfo,
                    style = LumioTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Orange Progress Bar
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = LumioTheme.colors.primary,
                trackColor = Color.White.copy(alpha = 0.25f),
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Resume Button (White pill with black text/icon for maximum vibrant contrast against dark cinematic backdrop)
                Button(
                    onClick = { onResumeClick(mediaItem) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (progress > 0f) "Resume" else "Play",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                    )
                }

                if (progress > 0f) {
                    // Start Over Button (Dark translucent with subtle outline)
                    OutlinedButton(
                        onClick = { onStartOverClick(mediaItem) },
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.45f),
                            contentColor = Color.White,
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Start Over", color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // More Button
                IconButton(
                    onClick = { onDetailsClick(mediaItem) },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "More options",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
