package org.lumio.media.playback.media3.service

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Android Foreground Service managing the active Media3 MediaSession.
 * This is the sole Android Service in Lumio (ADR-012).
 */
@AndroidEntryPoint
class LumioPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.mediaSession
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
