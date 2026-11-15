package org.lumio.feature.player.component

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.android.gms.cast.framework.CastContext

/** True when the Cast SDK is usable on this device. */
internal fun isCastAvailable(context: Context): Boolean =
    runCatching { CastContext.getSharedInstance(context) }.isSuccess

/**
 * Attaches the Cast SDK's route selector to a [MediaRouteButton] so it reports device discovery
 * and opens the SDK's own chooser (no session) / controller dialog (session active).
 */
internal fun MediaRouteButton.setUpCastRoute(context: Context) {
    CastButtonFactory.setUpMediaRouteButton(context, this)
}

/**
 * Cast entry point backed by the Cast SDK's own [MediaRouteButton].
 *
 * The SDK button owns device discovery plus the chooser dialog (no session) and controller dialog
 * (session active), so Lumio never enumerates routes itself. Renders nothing when Cast is
 * unavailable; callers should gate on [isCastAvailable].
 */
@Composable
fun ScreencastButton(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val castAvailable = remember(context) { isCastAvailable(context) }
    if (!castAvailable) return

    AndroidView(
        modifier = modifier.size(36.dp),
        factory = { ctx -> MediaRouteButton(ctx).apply { setUpCastRoute(ctx) } },
    )
}
