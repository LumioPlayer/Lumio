package org.lumio.media.playback.media3.service

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import org.lumio.core.logging.LumioLog
import javax.inject.Inject

/**
 * Android Foreground Service managing the active Media3 MediaSession.
 * This is the sole Android Service in Lumio (ADR-012).
 */
@AndroidEntryPoint
class LumioPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    override fun onCreate() {
        super.onCreate()
        try {
            (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.mediaSession?.let { session ->
                if (!isSessionAdded(session)) {
                    addSession(session)
                }
            }
        } catch (e: Exception) {
            LumioLog.w("LumioPlaybackService", "Failed to add session in onCreate: ${e.message}")
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val session = (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.mediaSession
        if (session != null && !isSessionAdded(session)) {
            try {
                addSession(session)
            } catch (e: Exception) {
                LumioLog.w("LumioPlaybackService", "Failed to add session in onGetSession: ${e.message}")
            }
        }
        return session
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
