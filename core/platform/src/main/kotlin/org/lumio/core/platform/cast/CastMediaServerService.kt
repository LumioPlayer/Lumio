package org.lumio.core.platform.cast

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import org.lumio.core.logging.LumioLog
import javax.inject.Inject

private const val TAG = "CastMediaServerService"
private const val CHANNEL_ID = "lumio_cast_channel"
private const val NOTIFICATION_ID = 2001
private const val ACTION_DISCONNECT = "org.lumio.core.platform.cast.ACTION_DISCONNECT"
private const val EXTRA_DEVICE_NAME = "extra_device_name"
private const val EXTRA_MEDIA_TITLE = "extra_media_title"

@AndroidEntryPoint
class CastMediaServerService : Service() {

    @Inject
    lateinit var streamingServer: LocalMediaStreamingServer

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        acquireLocks()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            LumioLog.i(TAG, "Disconnect action received; stopping CastMediaServerService")
            sendBroadcast(Intent(ACTION_CAST_DISCONNECT_REQUEST).setPackage(packageName))
            stopSelf()
            return START_NOT_STICKY
        }

        val deviceName = intent?.getStringExtra(EXTRA_DEVICE_NAME) ?: "Chromecast"
        val mediaTitle = intent?.getStringExtra(EXTRA_MEDIA_TITLE) ?: "Media Stream"

        val notification = buildNotification(deviceName, mediaTitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        LumioLog.i(TAG, "Destroying CastMediaServerService and releasing locks")
        releaseLocks()
        super.onDestroy()
    }

    private fun acquireLocks() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lumio:CastWakeLock")?.apply {
                setReferenceCounted(false)
                acquire(24 * 60 * 60 * 1000L)
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to acquire wake lock: ${e.message}")
        }

        try {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wifiLock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                wifiManager?.createWifiLock(WifiManager.WIFI_MODE_FULL_LOW_LATENCY, "Lumio:CastWifiLock")
            } else {
                @Suppress("DEPRECATION")
                wifiManager?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "Lumio:CastWifiLock")
            }?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to acquire wifi lock: ${e.message}")
        }
    }

    private fun releaseLocks() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to release wake lock: ${e.message}")
        }
        wakeLock = null

        try {
            wifiLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to release wifi lock: ${e.message}")
        }
        wifiLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chromecast Streaming",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Foreground notification while streaming media to Chromecast"
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(deviceName: String, mediaTitle: String): Notification {
        val disconnectIntent = Intent(this, CastMediaServerService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val disconnectPendingIntent = PendingIntent.getService(this, 0, disconnectIntent, flags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(mediaTitle)
            .setContentText("Casting to $deviceName")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Disconnect",
                disconnectPendingIntent,
            )
            .build()
    }

    companion object {
        const val ACTION_CAST_DISCONNECT_REQUEST = "org.lumio.core.platform.cast.ACTION_CAST_DISCONNECT_REQUEST"

        fun startService(context: Context, deviceName: String, mediaTitle: String) {
            val intent = Intent(context, CastMediaServerService::class.java).apply {
                putExtra(EXTRA_DEVICE_NAME, deviceName)
                putExtra(EXTRA_MEDIA_TITLE, mediaTitle)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, CastMediaServerService::class.java)
            context.stopService(intent)
        }
    }
}
