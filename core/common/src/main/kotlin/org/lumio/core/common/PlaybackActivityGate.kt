package org.lumio.core.common

/**
 * Process-wide gate indicating whether video playback is actively occurring.
 * Allows background workers (e.g. thumbnail extraction, media indexing) to yield
 * hardware decoder instances to the foreground player.
 */
object PlaybackActivityGate {
    @Volatile
    var isPlaybackActive: Boolean = false
}
