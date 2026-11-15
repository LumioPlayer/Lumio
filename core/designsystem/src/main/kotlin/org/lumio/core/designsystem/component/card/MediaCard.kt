package org.lumio.core.designsystem.component.card

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.core.common.util.TimeFormatter
import java.io.File

private val ScrimBrush = Brush.verticalGradient(
    0.0f to Color.Transparent,
    0.50f to Color.Transparent,
    0.78f to Color(0x66000000),
    1.0f to Color(0xCC000000),
)

private val GlassmorphismBorderBrush = Brush.linearGradient(
    listOf(
        Color.White.copy(alpha = 0.32f),
        Color.White.copy(alpha = 0.08f),
    ),
)

private fun coil.request.ImageRequest.Builder.videoFrameMillis(frameMillis: Long) =
    setParameter("coil#video_frame_millis", frameMillis, frameMillis.toString())

enum class CardFormat(val ratio: Float, val defaultWidth: Dp) {
    LANDSCAPE(16f / 9f, 220.dp),
    POSTER(2f / 3f, 150.dp),
    SQUARE(1f, 160.dp),
}

fun checkHasSubtitles(mediaItem: MediaItem, subtitleTrackId: String? = null): Boolean {
    if (subtitleTrackId != null) return true
    if (mediaItem.isAudio) return false
    return mediaItem.path.endsWith(".mkv", ignoreCase = true)
}

fun checkIsNewMedia(mediaItem: MediaItem, progress: Float = 0f): Boolean {
    if (mediaItem.isAudio) return false
    val lastPlayed = mediaItem.lastPlayedAt
    val hasNotBeenPlayed = (lastPlayed == null || lastPlayed <= 0L) &&
        mediaItem.playCount == 0 &&
        progress < 0.02f
    val isRecent = if (mediaItem.addedAt > 0L) {
        val addedMs = if (mediaItem.addedAt < 1000000000000L) mediaItem.addedAt * 1000L else mediaItem.addedAt
        System.currentTimeMillis() - addedMs < 14L * 24 * 60 * 60 * 1000L
    } else true
    return hasNotBeenPlayed && isRecent
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaCard(
    mediaItem: MediaItem,
    onClick: (MediaItem) -> Unit,
    onLongClick: ((MediaItem) -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    position: PlaybackPosition? = null,
    format: CardFormat = CardFormat.LANDSCAPE,
    thumbnailUrl: Any? = null,
    isSelected: Boolean = false,
) {
    val progress = position?.progressPercentage?.let { it / 100f } ?: 0f
    val baseModifier = if (modifier == Modifier) Modifier.width(format.defaultWidth) else modifier
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = baseModifier
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.CardPressScale)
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
                .then(
                    if (isSelected) {
                        Modifier.border(
                            BorderStroke(2.dp, LumioTheme.colors.primary),
                            shape = LumioTheme.customShapes.mediaCard,
                        )
                    } else if (LumioTheme.cardGlassmorphism) {
                        Modifier.border(
                            BorderStroke(1.dp, GlassmorphismBorderBrush),
                            shape = LumioTheme.customShapes.mediaCard,
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            // The placeholder paints a full-card multi-stop gradient. Drawing it underneath a
            // bitmap that has already loaded costs a full-area GPU pass per visible card on every
            // scroll frame, so it is only composed until the thumbnail resolves.
            var isImageLoaded by remember(effectiveModel) { mutableStateOf(false) }

            if (!isImageLoaded) {
                MediaArtworkPlaceholder(
                    mediaItem = mediaItem,
                    modifier = Modifier.fillMaxSize(),
                    isCompact = false,
                )
            }

            if (effectiveModel != null) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val imageRequest = remember(effectiveModel) {
                    coil.request.ImageRequest.Builder(context)
                        .data(effectiveModel)
                        // Screen-independent decode target shared with every other surface, so the
                        // grid never holds an oversized bitmap in Coil's memory cache.
                        .size(480, 270)
                        .allowRgb565(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = mediaItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onState = { state ->
                        isImageLoaded = state is AsyncImagePainter.State.Success
                    },
                )
            }

            // Scrim Gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScrimBrush),
            )

            val isNew = remember(mediaItem.id, mediaItem.lastPlayedAt, mediaItem.playCount, mediaItem.addedAt, progress) {
                checkIsNewMedia(mediaItem, progress)
            }

            if (isNew) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color(0xFFFF2A6D),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "NEW",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }

            val resolutionBadge = remember(mediaItem.id, mediaItem.formattedResolution, mediaItem.isHdr) {
                if (mediaItem.isVideo && (mediaItem.formattedResolution == "4K" || mediaItem.formattedResolution == "1080p" || mediaItem.isHdr)) {
                    if (mediaItem.isHdr) "HDR" else mediaItem.formattedResolution
                } else null
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (resolutionBadge != null && !isSelected) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = Color.Black.copy(alpha = 0.75f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                    ) {
                        Text(
                            text = resolutionBadge,
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                if (onMoreClick != null && !isSelected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.60f))
                            .clickable(onClick = onMoreClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            val hasSubtitles = remember(mediaItem.id, mediaItem.path, position?.subtitleTrackId) {
                checkHasSubtitles(mediaItem, position?.subtitleTrackId)
            }

            if (hasSubtitles && !mediaItem.isAudio) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "SRT",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            letterSpacing = 0.5.sp,
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                    )
                }
            }

            if (mediaItem.isAudio) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LumioTheme.colors.primary)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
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
                    color = Color.Black.copy(alpha = 0.82f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(if (mediaItem.isAudio) Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = pillText,
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (progress in 0.05f..0.92f) LumioTheme.colors.primary else Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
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
                        shape = CircleShape,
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

        Text(
            text = mediaItem.title,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
            color = LumioTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        if (mediaItem.isVideo && LumioTheme.showTechnicalBadges) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .padding(top = 3.dp),
            ) {
                if (mediaItem.sizeBytes > 0) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = formatBytes(mediaItem.sizeBytes),
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.1.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                if (mediaItem.addedAt > 0) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                        border = BorderStroke(0.5.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = formatDate(mediaItem.addedAt),
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.1.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        } else {
            val subtitleText = remember(mediaItem.id, mediaItem.artist, mediaItem.album, mediaItem.folderName) {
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
            }

            if (subtitleText.isNotBlank()) {
                Text(
                    text = subtitleText,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurface.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}