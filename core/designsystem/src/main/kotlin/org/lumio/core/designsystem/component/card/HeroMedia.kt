package org.lumio.core.designsystem.component.card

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

@Composable
fun HeroMedia(
    mediaItem: MediaItem,
    position: PlaybackPosition?,
    onResumeClick: (MediaItem) -> Unit,
    onDetailsClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    thumbnailUrl: Any? = null,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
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
                        0.4f to Color(0x33000000),
                        0.75f to LumioTheme.colors.background.copy(alpha = 0.85f),
                        1.0f to LumioTheme.colors.background,
                    ),
                ),
        )

        // Content Layer
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(LumioTheme.spacing.space16),
            verticalArrangement = Arrangement.Bottom,
        ) {
            // Badges row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
            ) {
                mediaItem.formattedResolution?.let { res ->
                    Text(
                        text = res,
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.primary,
                        modifier = Modifier
                            .background(
                                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                if (mediaItem.isHdr) {
                    Text(
                        text = mediaItem.hdrFormat ?: "HDR",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.tertiary,
                        modifier = Modifier
                            .background(
                                color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(4.dp),
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                mediaItem.videoCodec?.takeIf { it.isNotBlank() }?.let { codec ->
                    Text(
                        text = codec.uppercase(),
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            // Title
            Text(
                text = mediaItem.title,
                style = LumioTheme.typography.headlineMedium,
                color = LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Progress Bar (if in progress)
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = LumioTheme.colors.primary,
                    trackColor = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
                )
                Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))
            }

            // Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
            ) {
                Button(
                    onClick = { onResumeClick(mediaItem) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primaryContainer,
                        contentColor = LumioTheme.colors.onPrimaryContainer,
                    ),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (progress > 0f) "Resume" else "Play", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { onDetailsClick(mediaItem) },
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = LumioTheme.colors.onSurface)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Details", color = LumioTheme.colors.onSurface)
                }
            }
        }
    }
}
