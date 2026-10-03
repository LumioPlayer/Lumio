package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.platform.util.TimeFormatter

private fun coil.request.ImageRequest.Builder.videoFrameMillis(frameMillis: Long) =
    setParameter("coil#video_frame_millis", frameMillis, frameMillis.toString())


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
    isSelected: Boolean = false,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val baseModifier = if (modifier == Modifier) Modifier.width(format.defaultWidth) else modifier
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "mediaCardScale",
    )

    Column(
        modifier = baseModifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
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
                .clip(LumioTheme.customShapes.mediaCard)
                .background(LumioTheme.colors.surfaceContainerHighest)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            BorderStroke(2.dp, LumioTheme.colors.primary),
                            shape = LumioTheme.customShapes.mediaCard,
                        )
                    } else {
                        Modifier
                    }
                ),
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
                val context = androidx.compose.ui.platform.LocalContext.current
                val imageRequest = remember(effectiveModel) {
                    coil.request.ImageRequest.Builder(context)
                        .data(effectiveModel)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = mediaItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Cinematic Scrim Gradient (Darkens the bottom for readability of pills & progress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.50f to Color.Transparent,
                            0.78f to Color(0x66000000),
                            1.0f to Color(0xCC000000),
                        ),
                    ),
            )

            // Audio Play Button Overlay (Bottom-Right)
            if (mediaItem.isAudio) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(LumioTheme.colors.primary)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = LumioTheme.colors.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Smart Duration / Time-Remaining Pill (Bottom Right or Bottom Left)
            val pillText = remember(mediaItem.id, mediaItem.durationMs, progress) {
                val remainingMs = if (progress in 0.05f..0.92f && mediaItem.durationMs > 0) {
                    (mediaItem.durationMs * (1f - progress)).toLong()
                } else 0L

                when {
                    progress >= 0.92f -> "Watched"
                    remainingMs > 60_000L -> "${remainingMs / 60_000L}m left"
                    mediaItem.durationMs > 0L -> TimeFormatter.formatDuration(mediaItem.durationMs)
                    else -> null
                }
            }

            if (!pillText.isNullOrBlank()) {
                Surface(
                    shape = LumioTheme.customShapes.indicator,
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(if (mediaItem.isAudio) Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = pillText,
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (progress in 0.05f..0.92f) LumioTheme.colors.primary else Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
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
                    trackColor = Color.White.copy(alpha = 0.2f),
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LumioTheme.colors.primary.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = LumioTheme.colors.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = LumioTheme.colors.onPrimary,
                            modifier = Modifier.padding(3.dp),
                        )
                    }
                }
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
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        // Metadata Subtitle
        val subtitleText = remember(mediaItem.id, mediaItem.sizeBytes, mediaItem.artist, mediaItem.album, mediaItem.folderName) {
            if (mediaItem.isAudio) {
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
        }

        if (subtitleText.isNotBlank()) {
            Text(
                text = subtitleText,
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}
