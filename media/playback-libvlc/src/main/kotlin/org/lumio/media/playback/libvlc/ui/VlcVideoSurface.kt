package org.lumio.media.playback.libvlc.ui

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.videolan.libvlc.util.VLCVideoLayout

/**
 * Native Jetpack Compose surface for LibVLC video rendering.
 *
 * Hosts a [VLCVideoLayout] internally and attaches it to the LibVLC player engine
 * via [onAttachVideoOutput], ensuring HW-accelerated direct rendering
 * without colliding with ExoPlayer's PlayerView.
 */
@Composable
fun VlcVideoSurface(
    onAttachVideoOutput: (Any) -> Unit,
    onDetachVideoOutput: () -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    AndroidView(
        factory = { ctx ->
            VLCVideoLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                onAttachVideoOutput(this)
            }
        },
        update = { layout ->
            onAttachVideoOutput(layout)
        },
        onRelease = {
            onDetachVideoOutput()
        },
        modifier = modifier,
    )
}
