package org.lumio.feature.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.chip.LumioPillFilterChip
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.media.SavedStream
import org.lumio.core.model.media.toMediaItem
import org.lumio.media.network.MediaSourceProvider

@Composable
fun StreamsRoute(
    onBackClick: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StreamsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StreamsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onPlayStream = onPlayStream,
        onSaveStream = viewModel::saveStream,
        onRemoveStream = viewModel::removeStream,
        onToggleFavorite = viewModel::toggleFavorite,
        onFilterChange = viewModel::setFilter,
        modifier = modifier,
    )
}

@Composable
fun StreamsScreen(
    uiState: StreamsUiState,
    onBackClick: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
    onSaveStream: (SavedStream) -> Unit,
    onRemoveStream: (SavedStream) -> Unit,
    onToggleFavorite: (SavedStream) -> Unit,
    onFilterChange: (StreamFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val mediaSourceProvider = remember { MediaSourceProvider() }

    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var detectedClipboardUrl by remember { mutableStateOf<String?>(null) }
    var isClipboardDismissed by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val clip = clipboardManager.getText()?.text?.trim()
        if (!clip.isNullOrBlank()) {
            val isPotentialStream = clip.startsWith("http://", ignoreCase = true) ||
                clip.startsWith("https://", ignoreCase = true) ||
                clip.startsWith("rtsp://", ignoreCase = true) ||
                clip.startsWith("rtmp://", ignoreCase = true)
            if (isPotentialStream) {
                detectedClipboardUrl = clip
            }
        }
    }

    val trimmedUrl = urlInput.trim()
    val detectedProtocol = remember(trimmedUrl) {
        if (trimmedUrl.isNotBlank()) SavedStream.deriveProtocol(trimmedUrl) else null
    }

    val handleStreamResolutionAndPlay: (String, String?) -> Unit = { targetUrl, customTitle ->
        val cleanUrl = targetUrl.trim()
        if (cleanUrl.isNotBlank() && !isResolving) {
            isResolving = true
            errorMessage = null
            coroutineScope.launch {
                val result = mediaSourceProvider.inspectAndResolveStream(cleanUrl)
                isResolving = false
                if (result.isValid) {
                    val resolvedTitle = customTitle?.ifBlank { null }
                        ?: result.title
                        ?: SavedStream.deriveTitle(cleanUrl)
                    val protocol = SavedStream.deriveProtocol(cleanUrl)

                    val saved = SavedStream(
                        url = cleanUrl,
                        title = resolvedTitle,
                        protocol = protocol,
                        lastStreamedAt = System.currentTimeMillis(),
                    )
                    onSaveStream(saved)

                    val playlist = result.playlist
                    if (result.isPlaylist && playlist != null && playlist.channels.isNotEmpty()) {
                        val channels = playlist.toMediaItems()
                        try {
                            val entryPoint = EntryPointAccessors.fromApplication(
                                context.applicationContext,
                                NetworkStreamEntryPoint::class.java,
                            )
                            entryPoint.playbackEngine().loadQueue(channels, startIndex = 0)
                        } catch (_: Exception) {}
                        onPlayStream(channels.first())
                    } else {
                        val streamItem = MediaItem(
                            id = result.directStreamUri,
                            title = resolvedTitle,
                            uri = result.directStreamUri,
                            path = result.directStreamUri,
                            mimeType = result.mimeType ?: "video/*",
                        )
                        onPlayStream(streamItem)
                    }
                } else {
                    errorMessage = result.errorMessage ?: "Unable to stream from this URL."
                }
            }
        }
    }

    LumioScreen(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            LumioTopBar(
                title = "Network Streams",
                subtitle = "Live feeds, IPTV & direct links",
                onBackClick = onBackClick,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Hero search/URL pill input and minimal inline clipboard suggestion
                item(key = "stream_input_section") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StreamInputCapsule(
                            urlInput = urlInput,
                            onUrlChange = {
                                urlInput = it
                                errorMessage = null
                            },
                            detectedProtocol = detectedProtocol,
                            isResolving = isResolving,
                            onPlay = { handleStreamResolutionAndPlay(trimmedUrl, titleInput) },
                            onPaste = {
                                clipboardManager.getText()?.text?.let { clip ->
                                    urlInput = clip.trim()
                                    errorMessage = null
                                }
                            },
                        )

                        // Minimal dismissible clipboard chip
                        if (!isClipboardDismissed && detectedClipboardUrl != null && detectedClipboardUrl != trimmedUrl) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = LumioTheme.colors.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        urlInput = detectedClipboardUrl.orEmpty()
                                        isClipboardDismissed = true
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Link,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Paste: ${detectedClipboardUrl.orEmpty()}",
                                        style = LumioTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                        ),
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss",
                                        tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { isClipboardDismissed = true },
                                    )
                                }
                            }
                        }

                        // Error banner
                        AnimatedVisibility(
                            visible = errorMessage != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            errorMessage?.let { error ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LumioTheme.colors.error.copy(alpha = 0.12f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.error,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = error,
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.error,
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean Filter Pills: All, Favorites, Live Feeds, IPTV Playlists
                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LumioPillFilterChip(
                            label = "All",
                            selected = uiState.activeFilter == StreamFilter.ALL,
                            onClick = { onFilterChange(StreamFilter.ALL) },
                        )
                        LumioPillFilterChip(
                            label = "Favorites",
                            selected = uiState.activeFilter == StreamFilter.FAVORITES,
                            onClick = { onFilterChange(StreamFilter.FAVORITES) },
                        )
                        LumioPillFilterChip(
                            label = "Live Feeds",
                            selected = uiState.activeFilter == StreamFilter.LIVE,
                            onClick = { onFilterChange(StreamFilter.LIVE) },
                        )
                        LumioPillFilterChip(
                            label = "IPTV Playlists",
                            selected = uiState.activeFilter == StreamFilter.IPTV,
                            onClick = { onFilterChange(StreamFilter.IPTV) },
                        )
                    }
                }

                // Stream List Header
                item(key = "streams_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "SAVED & RECENT (${uiState.streams.size})",
                            style = LumioTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }

                // Empty state or Items
                if (uiState.streams.isEmpty()) {
                    item(key = "empty_streams") {
                        EmptyState(
                            title = if (uiState.activeFilter == StreamFilter.ALL) "No Streams Yet" else "No Matching Streams",
                            description = if (uiState.activeFilter == StreamFilter.ALL) {
                                "Paste any direct video link, HLS, DASH, or IPTV M3U link above to stream and save it."
                            } else {
                                "No streams found for this filter."
                            },
                            icon = Icons.Default.Language,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                        )
                    }
                } else {
                    items(
                        items = uiState.streams,
                        key = { it.url },
                    ) { stream ->
                        StreamItemCard(
                            stream = stream,
                            onClick = {
                                handleStreamResolutionAndPlay(stream.url, stream.title)
                            },
                            onToggleFavorite = { onToggleFavorite(stream) },
                            onDelete = { onRemoveStream(stream) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(LumioMotion.DurationQuick),
                                fadeOutSpec = tween(LumioMotion.DurationQuick),
                                placementSpec = spring(stiffness = 450f, dampingRatio = 0.85f),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamInputCapsule(
    urlInput: String,
    onUrlChange: (String) -> Unit,
    detectedProtocol: String?,
    isResolving: Boolean,
    onPlay: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trimmedUrl = urlInput.trim()
    val actionInteractionSource = remember { MutableInteractionSource() }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = LumioTheme.colors.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (trimmedUrl.isNotEmpty()) LumioTheme.colors.primary.copy(alpha = 0.5f)
            else LumioTheme.colors.outlineVariant.copy(alpha = 0.35f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (trimmedUrl.isNotEmpty()) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (urlInput.isEmpty()) {
                    Text(
                        text = "Enter or paste stream URL...",
                        style = LumioTheme.typography.bodyMedium,
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    singleLine = true,
                    textStyle = LumioTheme.typography.bodyMedium.copy(
                        color = LumioTheme.colors.onSurface,
                    ),
                    cursorBrush = SolidColor(LumioTheme.colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (trimmedUrl.isNotBlank() && detectedProtocol != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = LumioTheme.colors.surfaceContainerHighest,
                ) {
                    Text(
                        text = detectedProtocol,
                        style = LumioTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = LumioTheme.colors.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onPaste,
                modifier = Modifier
                    .size(36.dp)
                    .tactilePressEffect(
                        interactionSource = actionInteractionSource,
                        pressedScale = LumioMotion.ButtonPressScale,
                    ),
                interactionSource = actionInteractionSource,
            ) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = "Paste from clipboard",
                    tint = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Surface(
                shape = CircleShape,
                color = if (trimmedUrl.isNotBlank()) LumioTheme.colors.primary else LumioTheme.colors.surfaceContainerHighest,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(enabled = trimmedUrl.isNotBlank() && !isResolving, onClick = onPlay),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = LumioTheme.colors.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play stream",
                            tint = if (trimmedUrl.isNotBlank()) LumioTheme.colors.onPrimary else LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StreamItemCard(
    stream: SavedStream,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val favInteractionSource = remember { MutableInteractionSource() }
    val playInteractionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current

    val infiniteTransition = rememberInfiniteTransition(label = "livePulse")
    val livePulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = LumioTheme.colors.surfaceContainerLow,
        border = if (LumioTheme.cardGlassmorphism) {
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.32f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                ),
            )
        } else {
            BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f))
        },
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .tactilePressEffect(interactionSource, pressedScale = LumioMotion.ItemPressScale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onDelete,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LumioTheme.colors.surfaceContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when {
                            stream.isIptvPlaylist -> Icons.AutoMirrored.Filled.PlaylistPlay
                            stream.isLiveFeed -> Icons.Default.LiveTv
                            stream.protocol.equals("RTSP", ignoreCase = true) -> Icons.Default.VideoLibrary
                            else -> Icons.Default.Language
                        },
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stream.displayTitle,
                        style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    if (stream.isLiveFeed) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF34D399).copy(alpha = livePulseAlpha)),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = LumioTheme.colors.surfaceContainerHighest,
                    ) {
                        Text(
                            text = stream.protocol,
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }

                    if (stream.isIptvPlaylist) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = LumioTheme.colors.surfaceContainerHigh,
                        ) {
                            Text(
                                text = "IPTV",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stream.sanitizedHost,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFavorite()
                },
                modifier = Modifier
                    .size(34.dp)
                    .tactilePressEffect(
                        interactionSource = favInteractionSource,
                        pressedScale = LumioMotion.ButtonPressScale,
                    ),
                interactionSource = favInteractionSource,
            ) {
                Icon(
                    imageVector = if (stream.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (stream.isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (stream.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f))
                    .tactilePressEffect(
                        interactionSource = playInteractionSource,
                        pressedScale = LumioMotion.ButtonPressScale,
                    ),
                interactionSource = playInteractionSource,
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Quick Play",
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
