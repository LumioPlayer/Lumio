package org.lumio.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem

@Composable
fun NetworkStreamDialog(
    onDismiss: () -> Unit,
    onPlayStream: (MediaItem) -> Unit,
) {
    val clipboardManager = LocalClipboardManager.current
    var urlText by remember { mutableStateOf("") }
    var clipboardUrl by remember { mutableStateOf<String?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        val clipText = clipboardManager.getText()?.text?.trim()
        if (!clipText.isNullOrBlank() && (clipText.startsWith("http://", ignoreCase = true) ||
                clipText.startsWith("https://", ignoreCase = true) ||
                clipText.startsWith("rtsp://", ignoreCase = true))
        ) {
            clipboardUrl = clipText
            if (urlText.isBlank()) {
                urlText = clipText
            }
        }
        delay(150)
        try {
            focusRequester.requestFocus()
            keyboardController?.show()
        } catch (_: Throwable) {}
    }

    val handlePlay = {
        val trimmed = urlText.trim()
        if (trimmed.isNotBlank()) {
            val title = try {
                android.net.Uri.parse(trimmed).lastPathSegment?.substringBeforeLast('.')
            } catch (_: Exception) { null } ?: "Network Stream"

            val streamItem = MediaItem(
                id = trimmed,
                title = if (!title.isNullOrBlank()) title else "Network Stream",
                uri = trimmed,
                path = trimmed,
                mimeType = when {
                    trimmed.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
                    trimmed.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
                    trimmed.contains(".mp4", ignoreCase = true) || trimmed.contains(".m4v", ignoreCase = true) -> "video/mp4"
                    trimmed.contains(".mkv", ignoreCase = true) -> "video/x-matroska"
                    trimmed.contains(".webm", ignoreCase = true) -> "video/webm"
                    else -> "video/*"
                },
            )
            onPlayStream(streamItem)
            onDismiss()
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
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Enter any direct video URL, HLS (.m3u8), DASH (.mpd), or RTSP link to stream directly in Lumio.",
                    style = LumioTheme.typography.bodyMedium,
                    color = LumioTheme.colors.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("Stream URL") },
                    placeholder = { Text("https://example.com/video.m3u8") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(
                        onGo = { handlePlay() },
                    ),
                    trailingIcon = {
                        if (urlText.isNotBlank()) {
                            IconButton(onClick = { urlText = "" }) {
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )

                if (clipboardUrl != null && clipboardUrl != urlText) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { urlText = clipboardUrl ?: "" },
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
            }
        },
        confirmButton = {
            Button(
                onClick = handlePlay,
                enabled = urlText.trim().isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primary,
                    contentColor = LumioTheme.colors.onPrimary,
                ),
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Play")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainerHigh,
    )
}
