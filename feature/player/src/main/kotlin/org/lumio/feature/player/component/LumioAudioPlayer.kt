package org.lumio.feature.player.component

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun LumioAudioPlayer(
    uiState: PlayerUiState,
    onBackClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSeekTo: (Duration) -> Unit,
    onToggleFavorite: () -> Unit,
    onShowSheet: (ActiveSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = uiState.mediaItem
    val queue = uiState.queue
    val currentIndex = uiState.currentIndex
    val nextItem: MediaItem? = if (queue.isNotEmpty() && currentIndex + 1 < queue.size) {
        queue[currentIndex + 1]
    } else if (queue.isNotEmpty() && queue.size > 1) {
        queue[0]
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        LumioTheme.colors.primary.copy(alpha = 0.14f),
                        LumioTheme.colors.surfaceContainerLowest,
                        LumioTheme.colors.surface,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Bar: Collapse, Brand Logo & Text, Favorite, Overflow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    LumioLogo(size = 24.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lumio",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (uiState.isFavorite) "Favorited" else "Favorite",
                            tint = if (uiState.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    IconButton(onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Track Info",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.4f))

            // 2. Hero Album Art with ambient subtle glow
            Box(
                modifier = Modifier
                    .size(260.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Ambient warm glow
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    LumioTheme.colors.primary.copy(alpha = 0.28f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                // Artwork Card
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                    colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp)),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        val artUri = item?.uri?.ifBlank { item.path } ?: ""
                        if (artUri.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(artUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item?.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(88.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(0.4f))

            // 3. Song Info: Title & Artist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = item?.title ?: "No Media Playing",
                    style = LumioTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                val subtitle = buildString {
                    item?.artist?.let { append(it) }
                    if (!item?.artist.isNullOrBlank() && !item?.album.isNullOrBlank()) {
                        append(" • ")
                    }
                    item?.album?.let { append(it) }
                }.ifBlank { "Unknown Artist" }

                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodyLarge,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Timeline Slider & Timestamps
            var isUserSeeking by remember { mutableStateOf(false) }
            var seekSliderValue by remember { mutableFloatStateOf(0f) }
            val durMs = uiState.duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
            val posMs = uiState.currentPosition.inWholeMilliseconds.toFloat()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Slider(
                    value = if (isUserSeeking) seekSliderValue else posMs.coerceIn(0f, durMs),
                    onValueChange = {
                        isUserSeeking = true
                        seekSliderValue = it
                    },
                    onValueChangeFinished = {
                        isUserSeeking = false
                        onSeekTo(seekSliderValue.toLong().milliseconds)
                    },
                    valueRange = 0f..durMs,
                    colors = SliderDefaults.colors(
                        thumbColor = LumioTheme.colors.primary,
                        activeTrackColor = LumioTheme.colors.primary,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val currentDisplay = if (isUserSeeking) seekSliderValue.toLong() else uiState.currentPosition.inWholeMilliseconds
                    Text(
                        text = TimeFormatter.formatDuration(currentDisplay),
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Text(
                        text = TimeFormatter.formatDuration(uiState.duration.inWholeMilliseconds),
                        style = LumioTheme.typography.labelSmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Primary Transport Controls: Shuffle, Prev, Play/Pause, Next, Repeat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (uiState.isShuffleEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }

                IconButton(
                    onClick = onPlayPrevious,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous Track",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(34.dp),
                    )
                }

                // Amber Circular Play/Pause Hero Button
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(LumioTheme.colors.primary)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp),
                    )
                }

                IconButton(
                    onClick = onPlayNext,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Track",
                        tint = LumioTheme.colors.onSurface,
                        modifier = Modifier.size(34.dp),
                    )
                }

                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (uiState.isRepeatOneEnabled) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (uiState.isRepeatOneEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Secondary Actions Capsule (Lyrics, Speed, Timer, More)
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.8f),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Lyrics
                    ActionCapsuleItem(
                        icon = Icons.Default.Mic,
                        label = "Lyrics",
                        isActive = false,
                        onClick = { onShowSheet(ActiveSheet.LYRICS) },
                    )

                    // Speed
                    ActionCapsuleItem(
                        icon = Icons.Default.Speed,
                        label = "${uiState.playbackSpeed}x",
                        isActive = uiState.playbackSpeed != 1.0f,
                        onClick = { onShowSheet(ActiveSheet.SPEED) },
                    )

                    // Sleep Timer
                    val timerLabel = uiState.sleepTimerRemainingMinutes?.let { if (it == -1) "End" else "${it}m" } ?: "Timer"
                    ActionCapsuleItem(
                        icon = Icons.Default.Timer,
                        label = timerLabel,
                        isActive = uiState.sleepTimerRemainingMinutes != null,
                        onClick = { onShowSheet(ActiveSheet.SLEEP_TIMER) },
                    )

                    // More / Media Info
                    ActionCapsuleItem(
                        icon = Icons.Default.Info,
                        label = "Info",
                        isActive = false,
                        onClick = { onShowSheet(ActiveSheet.MEDIA_INFO) },
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.2f))

            // 7. Bottom "Up next" Peek Card
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = LumioTheme.colors.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onShowSheet(ActiveSheet.QUEUE) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        // Artwork thumbnail for next song
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val nextUri = nextItem?.uri?.ifBlank { nextItem.path } ?: ""
                                if (nextUri.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(nextUri)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Audiotrack,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "UP NEXT",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                ),
                                color = LumioTheme.colors.primary,
                            )
                            val nextTitle = nextItem?.title ?: "Queue (${queue.size} tracks)"
                            Text(
                                text = nextTitle,
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = LumioTheme.colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Open Queue",
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionCapsuleItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
        )
    }
}
