package org.lumio.feature.player.component

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.app.MediaRouteChooserDialogFragment
import androidx.mediarouter.app.MediaRouteControllerDialogFragment
import com.google.android.gms.cast.framework.CastContext
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetHeader
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.feature.player.PlayerUiState

private fun Context.findFragmentActivity(): FragmentActivity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun showGoogleCastDialog(context: Context) {
    val activity = context.findFragmentActivity() ?: return
    try {
        val castContext = CastContext.getSharedInstance(context)
        val session = castContext.sessionManager.currentCastSession
        if (session != null && session.isConnected) {
            val controllerDialog = MediaRouteControllerDialogFragment()
            controllerDialog.show(activity.supportFragmentManager, "MediaRouteControllerDialogFragment")
        } else {
            val selector = castContext.mergedSelector
            if (selector != null) {
                val chooserDialog = MediaRouteChooserDialogFragment().apply {
                    routeSelector = selector
                }
                chooserDialog.show(activity.supportFragmentManager, "MediaRouteChooserDialogFragment")
            }
        }
    } catch (_: Throwable) {}
}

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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isCastAvailable by remember { mutableStateOf(false) }
    var isCastConnected by remember { mutableStateOf(false) }
    var castDeviceName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context) {
        try {
            val castContext = CastContext.getSharedInstance(context)
            isCastAvailable = true
            val currentSession = castContext.sessionManager.currentCastSession
            isCastConnected = currentSession?.isConnected == true
            castDeviceName = currentSession?.castDevice?.friendlyName
        } catch (_: Throwable) {
            isCastAvailable = false
        }
    }

    LumioBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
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

            // Active Google Cast
            if (isCastConnected) {
                LumioSheetTile(
                    title = castDeviceName ?: "Google Cast Receiver",
                    subtitle = "Connected • Tap to open Cast controls",
                    isSelected = true,
                    leadingIcon = Icons.Default.CastConnected,
                    onClick = {
                        onDismiss()
                        showGoogleCastDialog(context)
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

            // Google Cast (Chromecast / Google TV)
            if (isCastAvailable) {
                LumioSheetTile(
                    title = "Google Cast",
                    subtitle = "Search for Chromecast, Google TV, or Android TV",
                    leadingIcon = Icons.Default.Cast,
                    onClick = {
                        onDismiss()
                        showGoogleCastDialog(context)
                    },
                )
            }

            // Wired HDMI / USB-C DisplayPort
            LumioSheetTile(
                title = "Wired Screen (HDMI / USB-C)",
                subtitle = if (uiState.isExternalDisplayConnected) "Connected" else "Connect via HDMI or USB-C adapter for zero-latency 4K presentation",
                isSelected = uiState.isExternalDisplayConnected,
                leadingIcon = Icons.Default.Usb,
                onClick = {
                    // Informative tile
                },
            )

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))
        }
    }
}
