package org.lumio.feature.player.presentation

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import androidx.media3.ui.PlayerView

/**
 * Manages external display discovery (HDMI, USB-C DisplayPort, and Miracast / Wi-Fi Display)
 * and controls the lifecycle of [LumioPresentation].
 */
class ExternalDisplayManager(
    private val context: Context,
    private val onDisplayConnected: (Display, PlayerView) -> Unit,
    private val onDisplayDisconnected: () -> Unit,
) {
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private var presentation: LumioPresentation? = null
    var activeDisplay: Display? = null
        private set

    val isPresentationActive: Boolean
        get() = presentation != null && activeDisplay != null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            checkAndAttachDisplay(displayId)
        }

        override fun onDisplayRemoved(displayId: Int) {
            if (activeDisplay?.displayId == displayId) {
                dismissPresentation()
            }
        }

        override fun onDisplayChanged(displayId: Int) {
            val display = displayManager?.getDisplay(displayId)
            if (display != null && activeDisplay?.displayId == displayId) {
                if (!isRealExternalDisplay(display)) {
                    dismissPresentation()
                }
            }
        }
    }

    private fun isRealExternalDisplay(display: Display): Boolean {
        if (display.displayId == Display.DEFAULT_DISPLAY) return false
        if ((display.flags and Display.FLAG_PRESENTATION) == 0) return false
        if ((display.flags and Display.FLAG_PRIVATE) != 0) return false

        // Check display type via reflection if available (AOSP Display.getType())
        try {
            val getTypeMethod = Display::class.java.getMethod("getType")
            val type = getTypeMethod.invoke(display) as? Int
            if (type != null) {
                // TYPE_BUILT_IN / TYPE_INTERNAL = 1, TYPE_HDMI = 2, TYPE_WIFI = 3, TYPE_OVERLAY = 4, TYPE_VIRTUAL = 5
                return type == 2 || type == 3
            }
        } catch (_: Throwable) {}

        // Fallback heuristic: exclude virtual, internal, or overlay displays by name
        val name = display.name.lowercase()
        if (name.contains("virtual") || name.contains("overlay") || name.contains("built-in") || name.contains("internal")) {
            return false
        }

        return true
    }

    fun start() {
        displayManager?.registerDisplayListener(displayListener, null)
        val displays = displayManager?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        val externalDisplay = displays?.firstOrNull { isRealExternalDisplay(it) }
        if (externalDisplay != null) {
            checkAndAttachDisplay(externalDisplay.displayId)
        }
    }

    fun stop() {
        try {
            displayManager?.unregisterDisplayListener(displayListener)
        } catch (_: Throwable) {}
        dismissPresentation()
    }

    private fun checkAndAttachDisplay(displayId: Int) {
        val display = displayManager?.getDisplay(displayId) ?: return
        if (!isRealExternalDisplay(display)) return

        if (activeDisplay?.displayId == displayId && presentation != null) return

        dismissPresentation()
        activeDisplay = display

        try {
            presentation = LumioPresentation(
                outerContext = context,
                display = display,
                onPlayerViewReady = { pv ->
                    onDisplayConnected(display, pv)
                },
                onDismissed = {
                    if (activeDisplay?.displayId == displayId) {
                        activeDisplay = null
                        presentation = null
                        onDisplayDisconnected()
                    }
                },
            ).apply {
                show()
            }
        } catch (_: Throwable) {
            dismissPresentation()
        }
    }

    fun dismissPresentation() {
        val hadPresentation = presentation != null
        try {
            presentation?.dismiss()
        } catch (_: Throwable) {}
        presentation = null
        activeDisplay = null
        if (hadPresentation) {
            onDisplayDisconnected()
        }
    }
}
