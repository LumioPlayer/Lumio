package org.lumio.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.media.network.MediaSourceProvider
import org.lumio.media.playback.api.PlaybackEngine

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NetworkStreamEntryPoint {
    fun playbackEngine(): PlaybackEngine
}

@Composable
fun NetworkStreamDialog(
    recentStreams: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
    onSaveRecentStream: (String) -> Unit = {},
    onRemoveRecentStream: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val mediaSourceProvider = remember { MediaSourceProvider() }

    var urlText by remember { mutableStateOf("") }
    var clipboardUrl by remember { mutableStateOf<String?>(null) }
    var isResolving by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val clipText = clipboardManager.getText()?.text?.trim()
        if (!clipText.isNullOrBlank() && (clipText.startsWith("http://", ignoreCase = true) ||
                clipText.startsWith("https://", ignoreCase = true) ||
                clipText.startsWith("rtsp://", ignoreCase = true) ||
                clipText.startsWith("rtmp://", ignoreCase = true))
        ) {
            clipboardUrl = clipText
            if (urlText.isBlank()) {
                urlText = clipText
            }
        }
    }

    val trimmed = urlText.trim()
    val isValidUrl = trimmed.isEmpty() ||
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("rtsp://", ignoreCase = true) ||
        trimmed.startsWith("rtmp://", ignoreCase = true)

    val handlePlay = {
        if (trimmed.isNotBlank() && isValidUrl && !isResolving) {
            isResolving = true
            validationError = null
            coroutineScope.launch {
                val result = mediaSourceProvider.inspectAndResolveStream(trimmed)
                isResolving = false
                if (result.isValid) {
                    onSaveRecentStream(trimmed)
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
                            title = result.title ?: "Network Stream",
                            uri = result.directStreamUri,
                            path = result.directStreamUri,
                            mimeType = result.mimeType ?: "video/*",
                        )
                        onPlayStream(streamItem)
                    }
                    onDismiss()
                } else {
                    validationError = result.errorMessage ?: "Unable to stream from this URL."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = "Open Network Stream",
                    style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Enter any direct video URL, download link (.mp4, .mkv), HLS (.m3u8), DASH (.mpd), or RTSP link to stream directly in Lumio.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        urlText = it
                        validationError = null
                    },
                    label = { Text("Stream URL") },
                    placeholder = { Text("https://example.com/video.mp4") },
                    singleLine = true,
                    enabled = !isResolving,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { handlePlay() },
                    ),
                    trailingIcon = {
                        if (urlText.isNotBlank() && !isResolving) {
                            IconButton(onClick = {
                                urlText = ""
                                validationError = null
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear URL",
                                    tint = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumioTheme.colors.primary,
                        unfocusedBorderColor = LumioTheme.colors.outline,
                        focusedLabelColor = LumioTheme.colors.primary,
                        cursorColor = LumioTheme.colors.primary,
                    ),
                    isError = !isValidUrl || validationError != null,
                    supportingText = {
                        if (!isValidUrl) {
                            Text("URL must begin with http://, https://, or rtsp://", color = LumioTheme.colors.error)
                        } else if (validationError != null) {
                            Text(validationError!!, color = LumioTheme.colors.error)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (trimmed.endsWith(".m3u", ignoreCase = true) || trimmed.contains(".m3u?", ignoreCase = true)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LumioTheme.colors.primary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "M3U Playlist detected (Channels will be imported)",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.primary,
                            )
                        }
                    }
                }

                if (clipboardUrl != null && clipboardUrl != urlText && !isResolving) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            urlText = clipboardUrl ?: ""
                            validationError = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Paste from Clipboard",
                            style = LumioTheme.typography.labelSmall,
                        )
                    }
                }

                if (recentStreams.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Recent Streams",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        recentStreams.take(5).forEach { streamUrl ->
                            Surface(
                                shape = LumioTheme.customShapes.control,
                                color = LumioTheme.colors.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(LumioTheme.customShapes.control)
                                    .clickable {
                                        urlText = streamUrl
                                        validationError = null
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = streamUrl,
                                        style = LumioTheme.typography.bodySmall,
                                        color = LumioTheme.colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onRemoveRecentStream(streamUrl) },
                                        modifier = Modifier.size(24.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove stream",
                                            tint = LumioTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = handlePlay,
                enabled = trimmed.isNotBlank() && isValidUrl && !isResolving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primary,
                    contentColor = LumioTheme.colors.onPrimary,
                ),
            ) {
                if (isResolving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = LumioTheme.colors.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Resolving...")
                } else {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isResolving) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainerHigh,
    )
}
