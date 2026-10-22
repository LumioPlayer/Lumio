package org.lumio.core.designsystem.component.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playback.PlaybackError

@Composable
fun ErrorRecoveryCard(
    error: PlaybackError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onTrySoftwareDecoder: (() -> Unit)? = null,
    onViewDiagnostics: (() -> Unit)? = null,
    onRemoveFromLibrary: (() -> Unit)? = null,
    onGrantPermission: (() -> Unit)? = null,
) {
    val (title, description) = when (error) {
        PlaybackError.FileNotFound -> Pair(
            "This file no longer exists",
            "The file could not be found at its recorded storage location.",
        )
        is PlaybackError.UnsupportedFormat -> Pair(
            "Can't play this video",
            "This format (${error.codec ?: error.mimeType ?: "unsupported"}) is not supported on this device.",
        )
        is PlaybackError.DecoderFailure -> Pair(
            "Can't play this video",
            if (error.isHardware) {
                "The hardware decoder (${error.decoderName}) was unable to play this video."
            } else {
                "The software decoder was unable to play this video."
            },
        )
        is PlaybackError.NetworkFailure -> Pair(
            "Can't reach the source",
            error.message,
        )
        PlaybackError.PermissionDenied -> Pair(
            "Storage access required",
            "Lumio needs permission to read files from this folder.",
        )
        is PlaybackError.Unknown -> Pair(
            "Something went wrong",
            error.message,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background)
            .padding(LumioTheme.spacing.space24),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LumioTheme.colors.surfaceContainer)
                .padding(LumioTheme.spacing.space24),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = LumioTheme.colors.error,
                modifier = Modifier.size(48.dp),
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

            Text(
                text = title,
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

            Text(
                text = description,
                style = LumioTheme.typography.bodyMedium,
                color = LumioTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space24))

            // Recovery Actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (error) {
                    PlaybackError.FileNotFound -> {
                        if (onRemoveFromLibrary != null) {
                            Button(
                                onClick = onRemoveFromLibrary,
                                colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primaryContainer),
                            ) {
                                Text("Remove from Library")
                            }
                        }
                    }
                    is PlaybackError.UnsupportedFormat, is PlaybackError.DecoderFailure -> {
                        if (onTrySoftwareDecoder != null) {
                            Button(
                                onClick = onTrySoftwareDecoder,
                                colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primaryContainer),
                            ) {
                                Text("Try Software Decoder")
                            }
                        }
                        if (onViewDiagnostics != null) {
                            OutlinedButton(onClick = onViewDiagnostics) {
                                Text("Diagnostics", color = LumioTheme.colors.onSurface)
                            }
                        }
                    }
                    PlaybackError.PermissionDenied -> {
                        if (onGrantPermission != null) {
                            Button(
                                onClick = onGrantPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primaryContainer),
                            ) {
                                Text("Grant Access")
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = LumioTheme.colors.primaryContainer),
                        ) {
                            Text("Retry")
                        }
                        if (onViewDiagnostics != null) {
                            OutlinedButton(onClick = onViewDiagnostics) {
                                Text("Diagnostics", color = LumioTheme.colors.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}
