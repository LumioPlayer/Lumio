package org.lumio.core.common

/**
 * Process-wide gate indicating whether video playback is actively occurring.
 * Allows background workers (e.g. thumbnail extraction, media indexing) to yield
 * hardware decoder instances to the foreground player.
 */
object PlaybackActivityGate {
    @Volatile
    var isPlaybackActive: Boolean = false

    /**
     * True only while a video (not audio-only) item is actively playing. Thumbnail extraction
     * yields to the player for this flag only, so browsing the video library while music plays
     * still produces thumbnails instead of coming up empty.
     */
    @Volatile
    var isVideoPlaybackActive: Boolean = false
}
