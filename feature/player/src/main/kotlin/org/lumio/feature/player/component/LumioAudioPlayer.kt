package org.lumio.feature.player.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import org.lumio.core.common.util.TimeFormatter
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.slider.LumioThinSlider
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState
import org.lumio.feature.player.util.rememberArtworkPalette
import org.lumio.media.playback.api.RepeatMode
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Lumio Music Player Screen.
 * Polished, elegant, and native Android music playback experience.
 *
 * Features:
 * - Perfectly balanced layout hierarchy: Volume slider is naturally visible without scrolling
 * - Slender, elegant 3dp progress and volume sliders with comfortable touch targets
 * - Real-time system media volume control synchronized with hardware buttons
 * - Compact, lightweight Up Next preview bar
 * - Coordinated artwork & track metadata transitions
 * - Action-oriented top-right menu with working Equalizer
 * - Centered brand mark
 */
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
    onSetVolume: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val item = uiState.mediaItem
    val queue = uiState.queue
    val currentIndex = uiState.currentIndex

    val nextItem: MediaItem? = if (queue.isNotEmpty() && currentIndex + 1 < queue.size) {
        queue[currentIndex + 1]
    } else if (queue.isNotEmpty() && queue.size > 1 && uiState.repeatMode == RepeatMode.ALL) {
        queue[0]
    } else null

    var showActionMenu by remember { mutableStateOf(false) }

    val artUri = item?.uri?.ifBlank { item.path } ?: ""
    val palette = rememberArtworkPalette(artUri)

    val animatedDominant by animateColorAsState(
        targetValue = palette.dominantColor,
        animationSpec = tween(700),
        label = "dominantColorAnim",
    )
    val animatedSecondary by animateColorAsState(
        targetValue = palette.secondaryColor,
        animationSpec = tween(700),
        label = "secondaryColorAnim",
    )
    val animatedDarkBase by animateColorAsState(
        targetValue = palette.darkBaseColor,
        animationSpec = tween(700),
        label = "darkBaseColorAnim",
    )

    var isVolumeVisible by remember { mutableStateOf(false) }
    var volumeTouchKey by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isVolumeVisible, volumeTouchKey) {
        if (isVolumeVisible) {
            delay(1800)
            isVolumeVisible = false
        }
    }

    val favoriteScale by animateFloatAsState(
        targetValue = if (uiState.isFavorite) 1.2f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "favoriteScale",
    )

    val playPauseScale by animateFloatAsState(
        targetValue = if (uiState.isPlaying) 1.05f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "playPauseScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        animatedDominant.copy(alpha = 0.28f),
                        animatedSecondary.copy(alpha = 0.14f),
                        animatedDarkBase.copy(alpha = 0.88f),
                        LumioTheme.colors.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Bar: Collapse Button, Centered Bigger Logo, Favorite, Player Actions Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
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

                // Centered prominent Lumio Fox Logo
                LumioLogo(
                    size = 34.dp,
                    primaryColor = LumioTheme.colors.primary,
                    accentColor = LumioTheme.colors.primary,
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleFavorite()
                        },
                    ) {
                        Icon(
                            imageVector = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (uiState.isFavorite) "Favorited" else "Favorite",
                            tint = if (uiState.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier
                                .size(24.dp)
                                .scale(favoriteScale),
                        )
                    }

                    Box {
                        IconButton(onClick = { showActionMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Player Actions",
                                tint = LumioTheme.colors.onSurface,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = showActionMenu,
                            onDismissRequest = { showActionMenu = false },
                            modifier = Modifier.background(LumioTheme.colors.surfaceContainerHigh),
                        ) {
                            DropdownMenuItem(
                                text = { Text("Equalizer", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = LumioTheme.colors.primary)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.EQUALIZER)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Lyrics", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Mic, contentDescription = null, tint = LumioTheme.colors.onSurfaceVariant)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.LYRICS)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Audio Tracks", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Audiotrack, contentDescription = null, tint = LumioTheme.colors.onSurfaceVariant)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.AUDIO_TRACKS)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Playback Speed", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = LumioTheme.colors.onSurfaceVariant)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.SPEED)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Sleep Timer", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = LumioTheme.colors.onSurfaceVariant)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.SLEEP_TIMER)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Media Information", color = LumioTheme.colors.onSurface) },
                                leadingIcon = {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = LumioTheme.colors.onSurfaceVariant)
                                },
                                onClick = {
                                    showActionMenu = false
                                    onShowSheet(ActiveSheet.MEDIA_INFO)
                                },
                            )
                        }
                    }
                }
            }

            // 2. Central Player Content (Flexible, non-crowded hierarchy)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // 2A. Coordinated Album Art Card with Ambient Glow & Right-side Vertical Volume Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Ambient radial glow behind artwork
                    Box(
                        modifier = Modifier
                            .sizeIn(maxWidth = 270.dp, maxHeight = 270.dp)
                            .aspectRatio(1f)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        animatedDominant.copy(alpha = 0.35f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                        modifier = Modifier
                            .sizeIn(maxWidth = 270.dp, maxHeight = 270.dp)
                            .aspectRatio(1f)
                            .shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(24.dp),
                                spotColor = animatedDominant.copy(alpha = 0.35f),
                            )
                            .clip(RoundedCornerShape(24.dp))
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        isVolumeVisible = true
                                        volumeTouchKey = System.currentTimeMillis()
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        isVolumeVisible = true
                                        volumeTouchKey = System.currentTimeMillis()
                                        val delta = -dragAmount / 250f
                                        val newVol = (uiState.systemVolume + delta).coerceIn(0f, 1f)
                                        onSetVolume(newVol)
                                    },
                                    onDragEnd = {
                                        volumeTouchKey = System.currentTimeMillis()
                                    },
                                )
                            },
                    ) {
                        AnimatedContent(
                            targetState = item?.id,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                            label = "artworkTransition",
                        ) { _ ->
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                                        tint = LumioTheme.colors.primary.copy(alpha = 0.45f),
                                        modifier = Modifier.size(80.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Sleek Vertical Volume Interaction Overlay / Discreet Activator Pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp),
                    ) {
                        AnimatedContent(
                            targetState = isVolumeVisible,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 2 }) togetherWith
                                    (fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 2 })
                            },
                            label = "VolumeControlsTransition",
                        ) { visible ->
                            if (visible) {
                                VerticalVolumeSlider(
                                    volume = uiState.systemVolume,
                                    isMuted = uiState.isMuted,
                                    onVolumeChange = {
                                        volumeTouchKey = System.currentTimeMillis()
                                        onSetVolume(it)
                                    },
                                    onToggleMute = {
                                        volumeTouchKey = System.currentTimeMillis()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleMute()
                                    },
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            isVolumeVisible = true
                                            volumeTouchKey = System.currentTimeMillis()
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val volumeIcon = when {
                                            uiState.isMuted || uiState.systemVolume <= 0.001f -> Icons.AutoMirrored.Filled.VolumeOff
                                            uiState.systemVolume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                                            else -> Icons.AutoMirrored.Filled.VolumeUp
                                        }
                                        Icon(
                                            imageVector = volumeIcon,
                                            contentDescription = "Show Volume Control",
                                            tint = if (uiState.isMuted) LumioTheme.colors.error else LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2B. Coordinated Title & Artist Text
                AnimatedContent(
                    targetState = item?.id,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
                    label = "textTransition",
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = item?.title ?: "No Media Playing",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(3.dp))

                        val subtitle = buildString {
                            item?.artist?.let { append(it) }
                            if (!item?.artist.isNullOrBlank() && !item?.album.isNullOrBlank()) {
                                append(" • ")
                            }
                            item?.album?.let { append(it) }
                        }.ifBlank { "Unknown Artist" }

                        Text(
                            text = subtitle,
                            style = LumioTheme.typography.bodyMedium,
                            color = LumioTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 2C. Thin, Elegant Progress Bar & Timestamps
                var isUserSeeking by remember { mutableStateOf(false) }
                var seekSliderValue by remember { mutableFloatStateOf(0f) }
                val durMs = uiState.duration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
                val posMs = uiState.currentPosition.inWholeMilliseconds.toFloat()

                LaunchedEffect(posMs, isUserSeeking) {
                    if (!isUserSeeking) {
                        seekSliderValue = posMs
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                ) {
                    LumioThinSlider(
                        value = if (isUserSeeking) seekSliderValue else posMs.coerceIn(0f, durMs),
                        onValueChange = {
                            isUserSeeking = true
                            seekSliderValue = it
                        },
                        onValueChangeFinished = {
                            onSeekTo(seekSliderValue.toLong().milliseconds)
                            isUserSeeking = false
                        },
                        valueRange = 0f..durMs,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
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

                // 2D. Primary Transport Controls (Shuffle, Prev, Hero Play/Pause, Next, 3-State Repeat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleShuffle()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (uiState.isShuffleEnabled) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayPrevious()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous Track",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    // Orange Hero Play/Pause Circular Button
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .scale(playPauseScale)
                            .clip(CircleShape)
                            .background(LumioTheme.colors.primary)
                            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = LumioTheme.colors.primary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTogglePlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (uiState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayNext()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next Track",
                            tint = LumioTheme.colors.onSurface,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleRepeat()
                        },
                    ) {
                        val repeatIcon = if (uiState.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                        val repeatTint = if (uiState.repeatMode != RepeatMode.OFF) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = "Repeat Mode: ${uiState.repeatMode}",
                            tint = repeatTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 3. Compact, Lightweight Up Next Bar (Height reduced significantly, comfortable touch target)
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
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        // Refined 36dp Thumbnail
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = LumioTheme.colors.surfaceContainerHigh),
                            modifier = Modifier.size(36.dp),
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
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            val nextTitle = nextItem?.title ?: "Playing Queue (${queue.size} tracks)"
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "UP NEXT • ",
                                    style = LumioTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = LumioTheme.colors.primary,
                                )
                                Text(
                                    text = nextTitle,
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val nextArtist = nextItem?.artist ?: (if (nextItem != null) "Various Artists" else "")
                            if (nextArtist.isNotBlank()) {
                                Text(
                                    text = nextArtist,
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = "Open Queue",
                            tint = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = null,
                            tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalVolumeSlider(
    volume: Float,
    isMuted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val effectiveVolume = if (isMuted) 0f else volume.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.94f),
        shadowElevation = 8.dp,
        modifier = modifier
            .width(44.dp)
            .height(210.dp)
            .clip(RoundedCornerShape(22.dp))
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = -dragAmount / 180f
                        onVolumeChange((volume + delta).coerceIn(0f, 1f))
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            val volumeIcon = when {
                isMuted || effectiveVolume <= 0.001f -> Icons.AutoMirrored.Filled.VolumeOff
                effectiveVolume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
                else -> Icons.AutoMirrored.Filled.VolumeUp
            }
            Icon(
                imageVector = volumeIcon,
                contentDescription = null,
                tint = if (isMuted) LumioTheme.colors.error else LumioTheme.colors.primary,
                modifier = Modifier.size(20.dp),
            )

            // Vertical Track & Indicator
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .weight(1f)
                    .padding(vertical = 6.dp)
                    .clip(CircleShape)
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val height = size.height
                            if (height > 0) {
                                val ratio = (1f - (offset.y / height)).coerceIn(0f, 1f)
                                onVolumeChange(ratio)
                            }
                        }
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction = effectiveVolume)
                        .clip(CircleShape)
                        .background(if (isMuted) LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f) else LumioTheme.colors.primary),
                )
            }

            Text(
                text = if (isMuted) "0%" else "${(effectiveVolume * 100).toInt()}%",
                style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = LumioTheme.colors.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Mute / Unmute Button at bottom
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isMuted) LumioTheme.colors.error.copy(alpha = 0.15f) else Color.Transparent)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleMute()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = if (isMuted) LumioTheme.colors.error else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
