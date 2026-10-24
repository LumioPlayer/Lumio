package org.lumio.feature.player.component

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import org.lumio.core.designsystem.theme.LumioTheme

private val VideoOverlayAccent: Color
    @Composable
    get() {
        val primary = LumioTheme.colors.primary
        return if (primary.luminance() > 0.35f) primary else Color.White
    }

/**
 * Modern Screencast button for Lumio supporting Google Cast, Miracast (Wireless Display),
 * and wired secondary displays (HDMI / USB-C DisplayPort).
 *
 * Reflects active presentation or cast connectivity and triggers the screencast bottom sheet.
 */
@Composable
fun ScreencastButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isExternalConnected: Boolean = false,
    tint: Color = Color.White,
    iconSize: Dp = 22.dp,
    buttonSize: Dp = 36.dp,
) {
    val context = LocalContext.current
    var isCastConnected by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        var castContext: CastContext? = null
        val listener = object : SessionManagerListener<CastSession> {
            override fun onSessionStarting(session: CastSession) {}
            override fun onSessionStarted(session: CastSession, sessionId: String) {
                isCastConnected = true
            }
            override fun onSessionStartFailed(session: CastSession, error: Int) {
                isCastConnected = false
            }
            override fun onSessionEnding(session: CastSession) {}
            override fun onSessionEnded(session: CastSession, error: Int) {
                isCastConnected = false
            }
            override fun onSessionResuming(session: CastSession, sessionId: String) {
                isCastConnected = true
            }
            override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
                isCastConnected = true
            }
            override fun onSessionResumeFailed(session: CastSession, error: Int) {
                isCastConnected = false
            }
            override fun onSessionSuspended(session: CastSession, reason: Int) {}
        }

        try {
            castContext = CastContext.getSharedInstance(context)
            isCastConnected = castContext.sessionManager.currentCastSession?.isConnected == true
            castContext.sessionManager.addSessionManagerListener(listener, CastSession::class.java)
        } catch (_: Throwable) {
            isCastConnected = false
        }

        onDispose {
            try {
                castContext?.sessionManager?.removeSessionManagerListener(listener, CastSession::class.java)
            } catch (_: Throwable) {}
        }
    }

    val isConnected = isExternalConnected || isCastConnected

    IconButton(
        onClick = onClick,
        modifier = modifier.size(buttonSize),
    ) {
        Icon(
            imageVector = when {
                isExternalConnected -> Icons.Default.Tv
                isCastConnected -> Icons.Default.CastConnected
                else -> Icons.Default.Cast
            },
            contentDescription = "Screencast & Displays",
            tint = if (isConnected) VideoOverlayAccent else tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
