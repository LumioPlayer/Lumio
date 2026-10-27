package org.lumio.feature.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.screen.LumioScreen
import org.lumio.core.designsystem.component.state.EmptyState
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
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
                // Smart Clipboard Banner
                if (!isClipboardDismissed && detectedClipboardUrl != null && detectedClipboardUrl != trimmedUrl) {
                    item(key = "clipboard_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LumioTheme.colors.primary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Stream link detected on clipboard",
                                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = LumioTheme.colors.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { isClipboardDismissed = true },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss",
                                            tint = LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = detectedClipboardUrl.orEmpty(),
                                    style = LumioTheme.typography.bodySmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Button(
                                        onClick = {
                                            detectedClipboardUrl?.let { handleStreamResolutionAndPlay(it, null) }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LumioTheme.colors.primary,
                                            contentColor = LumioTheme.colors.onPrimary,
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Play Now", style = LumioTheme.typography.labelMedium)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            urlInput = detectedClipboardUrl.orEmpty()
                                            isClipboardDismissed = true
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        Text("Paste to Input", style = LumioTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Card
                item(key = "stream_input_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LumioTheme.colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "OPEN STREAM OR PLAYLIST",
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = LumioTheme.colors.primary,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    errorMessage = null
                                },
                                placeholder = {
                                    Text(
                                        "Paste URL (.m3u8, .mpd, .m3u, rtsp://)",
                                        style = LumioTheme.typography.bodyMedium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.primary,
                                    )
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (urlInput.isNotBlank()) {
                                            IconButton(onClick = { urlInput = "" }) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else {
                                            IconButton(onClick = {
                                                clipboardManager.getText()?.text?.let { clip ->
                                                    urlInput = clip.trim()
                                                }
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentPaste,
                                                    contentDescription = "Paste",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LumioTheme.colors.primary,
                                    unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Protocol Badge
                            if (detectedProtocol != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = LumioTheme.colors.primaryContainer,
                                    ) {
                                        Text(
                                            text = "PROTOCOL: $detectedProtocol",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                placeholder = {
                                    Text(
                                        "Bookmark nickname (optional)",
                                        style = LumioTheme.typography.bodyMedium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.onSurfaceVariant,
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = LumioTheme.colors.primary,
                                    unfocusedBorderColor = LumioTheme.colors.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Error banner
                            AnimatedVisibility(
                                visible = errorMessage != null,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LumioTheme.colors.error.copy(alpha = 0.12f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.error,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        handleStreamResolutionAndPlay(trimmedUrl, titleInput)
                                    },
                                    enabled = trimmedUrl.isNotBlank() && !isResolving,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LumioTheme.colors.primary,
                                        contentColor = LumioTheme.colors.onPrimary,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (isResolving) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = LumioTheme.colors.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Connecting...", style = LumioTheme.typography.labelLarge)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Play Stream", style = LumioTheme.typography.labelLarge)
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        if (trimmedUrl.isNotBlank()) {
                                            val name = titleInput.ifBlank { SavedStream.deriveTitle(trimmedUrl) }
                                            val proto = SavedStream.deriveProtocol(trimmedUrl)
                                            val bookmark = SavedStream(
                                                url = trimmedUrl,
                                                title = name,
                                                protocol = proto,
                                                isFavorite = true,
                                            )
                                            onSaveStream(bookmark)
                                            urlInput = ""
                                            titleInput = ""
                                        }
                                    },
                                    enabled = trimmedUrl.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BookmarkBorder,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save", style = LumioTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Filter Chips
                item(key = "filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StreamFilterChip(
                            label = "All",
                            selected = uiState.activeFilter == StreamFilter.ALL,
                            onClick = { onFilterChange(StreamFilter.ALL) },
                        )
                        StreamFilterChip(
                            label = "Favorites",
                            selected = uiState.activeFilter == StreamFilter.FAVORITES,
                            onClick = { onFilterChange(StreamFilter.FAVORITES) },
                        )
                        StreamFilterChip(
                            label = "IPTV Playlists",
                            selected = uiState.activeFilter == StreamFilter.IPTV,
                            onClick = { onFilterChange(StreamFilter.IPTV) },
                        )
                        StreamFilterChip(
                            label = "Live Feeds",
                            selected = uiState.activeFilter == StreamFilter.LIVE,
                            onClick = { onFilterChange(StreamFilter.LIVE) },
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
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = LumioTheme.typography.labelMedium) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = LumioTheme.colors.primary,
            selectedLabelColor = LumioTheme.colors.onPrimary,
            containerColor = LumioTheme.colors.surfaceContainerLow,
            labelColor = LumioTheme.colors.onSurface,
        ),
        border = null,
    )
}

@Composable
private fun StreamItemCard(
    stream: SavedStream,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val isM3u = stream.protocol.contains("IPTV", ignoreCase = true) || stream.url.contains(".m3u", ignoreCase = true)
    val icon = if (isM3u) Icons.Default.LiveTv else Icons.Default.Language

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LumioTheme.colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = LumioTheme.colors.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stream.displayTitle,
                        style = LumioTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = LumioTheme.colors.surfaceContainerHigh,
                    ) {
                        Text(
                            text = stream.protocol,
                            style = LumioTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = LumioTheme.colors.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = stream.url,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = if (stream.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (stream.isFavorite) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onClick,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
