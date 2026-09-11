package org.lumio.media.playback.api

/**
 * Interface implemented by engines that expose an underlying media session
 * for platform playback services without leaking implementation types.
 */
interface MediaSessionHolder {
    val mediaSession: Any?
}
