package org.lumio.media.playback.media3.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import org.lumio.core.logging.LumioLog
import javax.inject.Inject

private const val TAG = "LumioPlaybackService"
const val LUMIO_PLAYBACK_CHANNEL_ID = "lumio_playback_channel_v2"
const val LUMIO_PLAYBACK_NOTIFICATION_ID = 1001

/**
 * Android Foreground Service managing the active Media3 MediaSession.
 * This is the sole Android Service in Lumio (ADR-012).
 */
@AndroidEntryPoint
class LumioPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val provider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(LUMIO_PLAYBACK_CHANNEL_ID)
            .setNotificationId(LUMIO_PLAYBACK_NOTIFICATION_ID)
            .build()
        setMediaNotificationProvider(provider)

        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                LumioLog.w(TAG, "Foreground service start not allowed exception")
            }
        })

        registerActiveSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        registerActiveSession()
        return super.onStartCommand(intent, flags, startId)
    }

    private fun registerActiveSession() {
        try {
            (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.mediaSession?.let { session ->
                if (!isSessionAdded(session)) {
                    addSession(session)
                }
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to add session: ${e.message}")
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
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
            stopSelf()
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)
            // Clean up legacy channel if present
            try {
                notificationManager?.deleteNotificationChannel("lumio_playback_channel")
            } catch (_: Exception) {}

            val channel = NotificationChannel(
                LUMIO_PLAYBACK_CHANNEL_ID,
                "Lumio Playback",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
                enableVibration(false)
                description = "Media playback controls and artwork"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }
}
