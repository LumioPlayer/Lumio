package org.lumio.feature.player.component

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener

private fun Context.findActivity(): ComponentActivity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is ComponentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * Universal Screencast button for Lumio supporting Google Cast and Android Wireless Display / Miracast.
 *
 * It embeds Google Cast's native MediaRouteButton overlaid invisibly or falls back to launching
 * Android's Cast settings screen when clicked.
 */
@Composable
fun ScreencastButton(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 22.dp,
    buttonSize: Dp = 36.dp,
    onClickFallback: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var isConnected by remember { mutableStateOf(false) }
    var isCastAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        var castContext: CastContext? = null
        val listener = object : SessionManagerListener<CastSession> {
            override fun onSessionStarting(session: CastSession) {}
            override fun onSessionStarted(session: CastSession, sessionId: String) {
                isConnected = true
            }
            override fun onSessionStartFailed(session: CastSession, error: Int) {
                isConnected = false
            }
            override fun onSessionEnding(session: CastSession) {}
            override fun onSessionEnded(session: CastSession, error: Int) {
                isConnected = false
            }
            override fun onSessionResuming(session: CastSession, sessionId: String) {
                isConnected = true
            }
            override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
                isConnected = true
            }
            override fun onSessionResumeFailed(session: CastSession, error: Int) {
                isConnected = false
            }
            override fun onSessionSuspended(session: CastSession, reason: Int) {}
        }

        try {
            castContext = CastContext.getSharedInstance(context)
            isConnected = castContext.sessionManager.currentCastSession?.isConnected == true
            castContext.sessionManager.addSessionManagerListener(listener, CastSession::class.java)
        } catch (_: Throwable) {
            isCastAvailable = false
        }

        onDispose {
            try {
                castContext?.sessionManager?.removeSessionManagerListener(listener, CastSession::class.java)
            } catch (_: Throwable) {}
        }
    }

    var mediaRouteButtonRef by remember { mutableStateOf<MediaRouteButton?>(null) }

    Box(
        modifier = modifier.size(buttonSize),
        contentAlignment = Alignment.Center,
    ) {
        if (isCastAvailable) {
            AndroidView(
                modifier = Modifier
                    .size(buttonSize)
                    .alpha(0.005f),
                factory = { ctx ->
                    MediaRouteButton(ctx).apply {
                        try {
                            CastButtonFactory.setUpMediaRouteButton(ctx, this)
                        } catch (_: Throwable) {}
                        mediaRouteButtonRef = this
                    }
                },
                update = { button ->
                    mediaRouteButtonRef = button
                },
            )
        }

        // Visible icon matching Lumio's sleek player UI
        IconButton(
            onClick = {
                val opened = if (isCastAvailable && mediaRouteButtonRef != null) {
                    try {
                        mediaRouteButtonRef?.showDialog() == true || mediaRouteButtonRef?.performClick() == true
                    } catch (_: Throwable) {
                        false
                    }
                } else false

                if (!opened) {
                    if (onClickFallback != null) {
                        onClickFallback()
                    } else {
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
                }
            },
            modifier = Modifier.size(buttonSize),
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CastConnected else Icons.Default.Cast,
                contentDescription = "Screencast",
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
