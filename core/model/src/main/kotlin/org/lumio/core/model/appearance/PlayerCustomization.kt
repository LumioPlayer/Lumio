package org.lumio.core.model.appearance

import kotlinx.serialization.Serializable

@Serializable
enum class ScrubberStyle(val displayName: String, val description: String) {
    CAPSULE("Modern Capsule", "Refined rounded track with tactile thumb"),
    RAZOR_LINE("Razor Line", "Ultra-thin 2dp timeline that expands on touch"),
    ACCENT_GLOW("Accent Glow", "Glowing accent progress track with pill thumb"),
}

@Serializable
enum class TimeDisplayMode(val displayName: String) {
    ELAPSED_TOTAL("Elapsed / Total"),
    ELAPSED_REMAINING("Elapsed / Remaining"),
}
