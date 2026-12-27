package org.lumio.feature.player.presentation

import android.app.Presentation
import android.content.Context
import android.os.Bundle
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/**
 * Secondary display presentation for Lumio (supporting HDMI, USB-C DP, and Miracast / Wi-Fi Display).
 *
 * Renders pure, fullscreen video on the external screen while the primary mobile device
 * acts as an interactive companion remote controller.
 */
class LumioPresentation(
    outerContext: Context,
    display: Display,
    private val onPlayerViewReady: (PlayerView) -> Unit,
    private val onDismissed: () -> Unit,
) : Presentation(outerContext, display) {

    private var playerView: PlayerView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.let { win ->
            win.setBackgroundDrawableResource(android.R.color.black)
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val pv = PlayerView(context).apply {
            useController = false
            artworkDisplayMode = PlayerView.ARTWORK_DISPLAY_MODE_OFF
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        playerView = pv
        setContentView(pv)
        onPlayerViewReady(pv)
    }

    override fun onStop() {
        super.onStop()
        playerView?.player = null
        playerView = null
        onDismissed()
    }
}
