package org.lumio.core.model.playback

import kotlinx.serialization.Serializable

/**
 * User preference for playback engine selection.
 */
@Serializable
enum class EnginePreference {
    AUTO,
    MEDIA3,
    LIBVLC,
}
