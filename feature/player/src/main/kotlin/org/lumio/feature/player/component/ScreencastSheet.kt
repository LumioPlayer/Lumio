package org.lumio.feature.player.component

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState

fun openWirelessDisplaySettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) {
        try {
            val alt = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(alt)
        } catch (_: Throwable) {}
    }
}

@Composable
fun ScreencastSheet(
    uiState: PlayerUiState,
    onDismiss: () -> Unit,
    onDisconnectExternalDisplay: () -> Unit = {},
    onStartCasting: () -> Unit = {},
    onStopCasting: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isCastAvailable = remember(context) { isCastAvailable(context) }
    val castDialogAnchor = remember { mutableStateOf<MediaRouteButton?>(null) }

    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        // Off-screen MediaRouteButton: the SDK needs an attached button to host its dialog.
        // It does not render — the tile above is the visible control.
        Box(modifier = Modifier.size(1.dp)) {
            AndroidView(
                factory = { ctx ->
                    MediaRouteButton(ctx).apply {
                        setUpCastRoute(ctx)
                        castDialogAnchor.value = this
                    }
                },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = LumioTheme.spacing.space8),
        ) {
            LumioSheetHeader(
                title = "Screencast & Displays",
                subtitle = "Stream to TV or external monitors",
                icon = Icons.Default.Cast,
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Active external presentation (Miracast or HDMI)
            if (uiState.isExternalDisplayConnected) {
                LumioSheetTile(
                    title = uiState.externalDisplayName ?: "External Display",
                    subtitle = "Active (Miracast / HDMI Presentation) • 1080p/4K",
                    isSelected = true,
                    leadingIcon = Icons.Default.Tv,
                    onClick = {
                        onDisconnectExternalDisplay()
                        onDismiss()
                    },
                )
            }

            // Google Cast: tap opens the Cast SDK's own chooser (no session) or controller
            // dialog (session active). The SDK owns discovery and the device list.
            if (isCastAvailable) {
                val device = uiState.castDeviceName
                LumioSheetTile(
                    title = when {
                        uiState.isCastingMedia -> "Casting to ${device ?: "TV"}"
                        device != null -> "Connected to $device"
                        else -> "Cast to TV"
                    },
                    subtitle = "Opens the Google Cast device list",
                    isSelected = uiState.isCastingMedia,
                    leadingIcon = if (uiState.isCastingMedia) Icons.Default.CastConnected else Icons.Default.Cast,
                    onClick = {
                        // Dismiss the sheet first so the SDK's device chooser isn't stacked
                        // behind it, then open it from an attached anchor button.
                        onDismiss()
                        castDialogAnchor.value?.showDialog()
                    },
                )
            }

            // Wireless Display (Miracast / Wi-Fi Display / Smart View)
            LumioSheetTile(
                title = "Wireless Display (Miracast)",
                subtitle = "Project to Roku, Samsung Smart View, LG, Fire TV, or PC",
                leadingIcon = Icons.Default.Tv,
                onClick = {
                    onDismiss()
                    openWirelessDisplaySettings(context)
                },
            )

            // Google Cast discovery lives in the Cast SDK's own chooser dialog, which the cast
            // button opens directly. Listing it here as a second entry point only stacked two
            // dialogs in front of one action.
            if (!isCastAvailable) {
                LumioSheetTile(
                    title = "Casting unavailable",
                    subtitle = "Google Play Services or the Cast framework is not available on this device",
                    leadingIcon = Icons.Default.Cast,
                    onClick = {},
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
        }
    }
}
