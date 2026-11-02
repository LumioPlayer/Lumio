package org.lumio.media.playback.media3.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.lumio.core.logging.LumioLog
import org.lumio.media.playback.api.PlaybackState
import javax.inject.Inject

private const val TAG = "LumioPlaybackService"
const val LUMIO_PLAYBACK_CHANNEL_ID = "lumio_playback_channel"
const val LUMIO_PLAYBACK_NOTIFICATION_ID = 1001

/**
 * Android Foreground Service managing the active Media3 MediaSession.
 * This is the sole Android Service in Lumio (ADR-012).
 */
@AndroidEntryPoint
class LumioPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    @Inject
    lateinit var equalizerController: org.lumio.core.platform.audio.EqualizerController

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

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
                LumioLog.w(TAG, "Foreground service start not allowed exception; stopping service")
                stopSelf()
            }
        })

        registerActiveSession()

        serviceScope.launch {
            playbackEngine.audioSessionId.collect { sessionId ->
                if (sessionId > 0) {
                    equalizerController.attachAudioSession(sessionId)
                }
            }
        }

        serviceScope.launch {
            playbackEngine.state.collect { state ->
                if (state is PlaybackState.Idle) {
                    val player = (playbackEngine as? org.lumio.media.playback.media3.Media3PlaybackEngine)?.player
                    if (player == null || player.playbackState == Player.STATE_IDLE) {
                        stopForegroundCompat()
                        stopSelf()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        stopForegroundCompat()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == Intent.ACTION_MEDIA_BUTTON) {
            val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
            }
            if (keyEvent != null && (keyEvent.action == KeyEvent.ACTION_DOWN || keyEvent.action == KeyEvent.ACTION_UP)) {
                if (keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
                    LumioLog.i(TAG, "Notification dismissed by user (KEYCODE_MEDIA_STOP in onStartCommand). Stopping playback.")
                    try {
                        playbackEngine.stop()
                    } catch (e: Exception) {
                        LumioLog.w(TAG, "Error stopping playback: ${e.message}")
                    }
                    stopForegroundCompat()
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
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
        super.onTaskRemoved(rootIntent)
        val currentMedia = playbackEngine.currentMedia.value
        val isAudio = playbackEngine.isAudioOnlyMode.value || (currentMedia != null && currentMedia.isAudio)
        val isPlaying = (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
        if (isAudio && isPlaying) {
            LumioLog.i(TAG, "Task removed but audio is actively playing in background. Keeping service alive.")
            return
        }
        try {
            playbackEngine.stop()
        } catch (e: Exception) {
            LumioLog.w(TAG, "Error stopping playback on task removed: ${e.message}")
        }
        stopForegroundCompat()
        stopSelf()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                LUMIO_PLAYBACK_CHANNEL_ID,
                "Lumio Playback",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Media playback controls and artwork"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }
}
