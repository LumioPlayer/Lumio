package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.platform.util.TimeFormatter

enum class CardFormat(val ratio: Float, val defaultWidth: Dp) {
    LANDSCAPE(16f / 9f, 220.dp),
    POSTER(2f / 3f, 150.dp),
    SQUARE(1f, 160.dp),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaCard(
    mediaItem: MediaItem,
    onClick: (MediaItem) -> Unit,
    onLongClick: ((MediaItem) -> Unit)? = null,
    modifier: Modifier = Modifier,
    position: PlaybackPosition? = null,
    format: CardFormat = CardFormat.LANDSCAPE,
    thumbnailUrl: Any? = null,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = LumioTheme.motion.springSnappy,
        label = "mediaCardScale",
    )

    Column(
        modifier = modifier
            .width(format.defaultWidth)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(mediaItem) },
                onLongClick = onLongClick?.let { { it(mediaItem) } },
            ),
    ) {
        // Thumbnail Container
        val effectiveModel = thumbnailUrl ?: mediaItem.uri.ifBlank { mediaItem.path }.takeIf { it.isNotBlank() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(format.ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(LumioTheme.colors.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            // Default Background Icon / Placeholder
            if (mediaItem.isAudio) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                    modifier = Modifier.size(48.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = LumioTheme.colors.outline.copy(alpha = 0.4f),
                    modifier = Modifier.size(40.dp),
                )
            }

            if (effectiveModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(effectiveModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = mediaItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Audio Play Button Overlay (Bottom-Right)
            if (mediaItem.isAudio) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Duration Badge for Videos (Bottom-Right)
            if (!mediaItem.isAudio && mediaItem.durationMs > 0) {
                Text(
                    text = TimeFormatter.formatDuration(mediaItem.durationMs),
                    style = LumioTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }

            // In-Progress Bar (Bottom edge)
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                    color = LumioTheme.colors.primary,
                    trackColor = Color.Black.copy(alpha = 0.5f),
                )
            }
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

        // Title
        Text(
            text = mediaItem.title,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = LumioTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        // Metadata Subtitle
        val subtitleText = if (mediaItem.isAudio) {
            buildString {
                if (!mediaItem.artist.isNullOrBlank()) append(mediaItem.artist)
                if (!mediaItem.album.isNullOrBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(mediaItem.album)
                } else if (mediaItem.folderName.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(mediaItem.folderName)
                }
            }
        } else {
            buildString {
                mediaItem.formattedResolution?.let { append(it) }
                if (mediaItem.sizeBytes > 0) {
                    val mb = mediaItem.sizeBytes / (1024.0 * 1024.0)
                    val sizeFormatted = if (mb >= 1000) "%.1f GB".format(mb / 1024.0) else "${mb.toInt()} MB"
                    if (isNotEmpty()) append(" • ")
                    append(sizeFormatted)
                } else if (mediaItem.folderName.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(mediaItem.folderName)
                }
            }
        }

        if (subtitleText.isNotBlank()) {
            Text(
                text = subtitleText,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
