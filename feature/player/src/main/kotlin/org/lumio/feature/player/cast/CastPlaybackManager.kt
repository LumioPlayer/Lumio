package org.lumio.feature.player.cast

import android.content.Context
import android.net.wifi.WifiManager
import android.os.PowerManager
import com.google.android.gms.cast.Cast
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadOptions
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.images.WebImage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import android.util.Log
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.cast.LocalMediaStreamingServer
import javax.inject.Inject
import org.json.JSONObject
import javax.inject.Singleton

private const val TAG = "CastPlaybackManager"

/** Channel the Default Media Receiver uses for status and volume messages. */
private const val MEDIA_NAMESPACE = "urn:x-cast:com.google.cast.media"

/** Why a cast session handed playback back to the phone. */
sealed interface CastSessionEndEvent {
    /** The receiver played the item to completion. */
    data object Finished : CastSessionEndEvent

    /** The receiver could not play the item; [message] explains why. */
    data class Failed(val message: String) : CastSessionEndEvent
}

@Singleton
class CastPlaybackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val streamingServer: LocalMediaStreamingServer,
) {
    private val receiverMessageListener =
        Cast.MessageReceivedCallback { _, namespace, message ->
            if (namespace != MEDIA_NAMESPACE) return@MessageReceivedCallback
            runCatching {
                val json = JSONObject(message)
                if (json.optString("type") != "VOLUME_CHANGED") return@runCatching
                val level = json.optJSONObject("data")?.optDouble("level")
                if (level != null && level >= 0.0) {
                    _remoteVolume.value = level.toFloat().coerceIn(0f, 1f)
                }
            }.onFailure { Log.w(TAG, "Unreadable receiver message: ${it.message}") }
        }

    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val _isCastConnected = MutableStateFlow(false)
    val isCastConnected: StateFlow<Boolean> = _isCastConnected.asStateFlow()

    private val _castDeviceName = MutableStateFlow<String?>(null)
    val castDeviceName: StateFlow<String?> = _castDeviceName.asStateFlow()

    private val _isRemotePlaying = MutableStateFlow(false)
    val isRemotePlaying: StateFlow<Boolean> = _isRemotePlaying.asStateFlow()

    /** True while the receiver is buffering; the companion UI shows a spinner instead of a freeze. */
    private val _isRemoteBuffering = MutableStateFlow(false)
    val isRemoteBuffering: StateFlow<Boolean> = _isRemoteBuffering.asStateFlow()

    private val _remotePositionMs = MutableStateFlow(0L)
    val remotePositionMs: StateFlow<Long> = _remotePositionMs.asStateFlow()

    private val _remoteDurationMs = MutableStateFlow(0L)
    val remoteDurationMs: StateFlow<Long> = _remoteDurationMs.asStateFlow()

    private val _remoteVolume = MutableStateFlow(1f)
    /** The receiver's volume, kept current by [receiverMessageListener]. */
    val remoteVolume: StateFlow<Float> = _remoteVolume.asStateFlow()

    private val _castErrorEvent = MutableSharedFlow<CastSessionEndEvent>(extraBufferCapacity = 1)
    val castErrorEvent: SharedFlow<CastSessionEndEvent> = _castErrorEvent.asSharedFlow()

    private var currentCastSession: CastSession? = null
    private var remoteMediaClient: RemoteMediaClient? = null

    private var wifiLock: WifiManager.WifiLock? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var progressPollingJob: Job? = null

    private val remoteMediaClientCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            val client = remoteMediaClient
            if (client != null &&
                client.playerState == MediaStatus.PLAYER_STATE_IDLE &&
                client.idleReason == MediaStatus.IDLE_REASON_ERROR
            ) {
                Log.w(TAG, "Remote media client encountered IDLE_REASON_ERROR, stopping remote play state")
                _isRemotePlaying.value = false
                _castErrorEvent.tryEmit(CastSessionEndEvent.Failed("TV decoder unsupported for this video format"))
            } else if (client != null &&
                client.playerState == MediaStatus.PLAYER_STATE_IDLE &&
                client.idleReason == MediaStatus.IDLE_REASON_FINISHED
            ) {
                // Without this the companion view stays pinned to a finished track forever,
                // because nothing else ever observes the receiver going idle.
                Log.i(TAG, "Remote media finished, returning playback session to the phone")
                _isRemotePlaying.value = false
                _castErrorEvent.tryEmit(CastSessionEndEvent.Finished)
            }
            updateRemotePlaybackState()
        }

        override fun onMetadataUpdated() {
            updateRemotePlaybackState()
        }
    }

    private val sessionManagerListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) {}

        override fun onSessionStarted(session: CastSession, sessionId: String) {
            onCastSessionConnected(session)
        }

        override fun onSessionStartFailed(session: CastSession, error: Int) {
            onCastSessionDisconnected()
        }

        override fun onSessionEnding(session: CastSession) {}

        override fun onSessionEnded(session: CastSession, error: Int) {
            onCastSessionDisconnected()
        }

        override fun onSessionResuming(session: CastSession, sessionId: String) {}

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            onCastSessionConnected(session)
        }

        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            onCastSessionDisconnected()
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            _isCastConnected.value = false
            releaseLocks()
        }
    }

    init {
        try {
            val castContext = CastContext.getSharedInstance(context)
            castContext.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
            val session = castContext.sessionManager.currentCastSession
            if (session != null && session.isConnected) {
                onCastSessionConnected(session)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "CastContext not available: ${t.message}")
        }
    }

    private fun onCastSessionConnected(session: CastSession) {
        currentCastSession = session
        _isCastConnected.value = true
        _castDeviceName.value = session.castDevice?.friendlyName

        val client = session.remoteMediaClient
        remoteMediaClient?.unregisterCallback(remoteMediaClientCallback)
        remoteMediaClient = client
        client?.registerCallback(remoteMediaClientCallback)

        // The receiver's volume can change without us (TV remote, another Cast sender), and
        // CastSession has no getter for it, so mirror the Default Media Receiver's
        // VOLUME_CHANGED message instead of letting the slider drift.
        runCatching {
            session.setMessageReceivedCallbacks(
                MEDIA_NAMESPACE,
                receiverMessageListener,
            )
        }.onFailure { Log.w(TAG, "Could not subscribe to receiver volume: ${it.message}") }
        // VOLUME_CHANGED only arrives on *changes*; ask once for the current level so the
        // phone does not show a default until the user touches the TV volume.
        runCatching {
            session.sendMessage(
                MEDIA_NAMESPACE,
                JSONObject().put("type", "GET_STATUS").toString(),
            )
        }.onFailure { Log.w(TAG, "Could not query receiver volume: ${it.message}") }

        updateRemotePlaybackState()
        startProgressPolling()
    }

    private fun onCastSessionDisconnected() {
        runCatching {
            currentCastSession?.removeMessageReceivedCallbacks(
                MEDIA_NAMESPACE,
            )
        }
        remoteMediaClient?.unregisterCallback(remoteMediaClientCallback)
        remoteMediaClient = null
        currentCastSession = null
        _isCastConnected.value = false
        _castDeviceName.value = null
        _isRemotePlaying.value = false
        // Position and duration are deliberately kept: the end-of-session event is consumed
        // asynchronously, and whichever side reads the clock after teardown needs the last
        // known value (e.g. to hand a failed item back to the phone without rewinding it).
        // Both are overwritten by the next cast's first status update.

        stopProgressPolling()
        releaseLocks()
        streamingServer.stop()
    }

    private fun updateRemotePlaybackState() {
        val client = remoteMediaClient ?: return
        val playerState = client.playerState
        val isPlaying = playerState == MediaStatus.PLAYER_STATE_PLAYING
        _isRemotePlaying.value = isPlaying
        _isRemoteBuffering.value = playerState == MediaStatus.PLAYER_STATE_BUFFERING

        val streamDuration = client.streamDuration
        if (streamDuration > 0) {
            _remoteDurationMs.value = streamDuration
        }
        val pos = client.approximateStreamPosition
        if (pos >= 0) {
            _remotePositionMs.value = pos
        }
    }

    private fun startProgressPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = scope.launch {
            while (isActive) {
                val client = remoteMediaClient
                val session = currentCastSession
                if (client != null && session?.isConnected == true) {
                    val pos = client.approximateStreamPosition
                    if (pos >= 0) {
                        _remotePositionMs.value = pos
                    }
                    val dur = client.streamDuration
                    if (dur > 0) {
                        _remoteDurationMs.value = dur
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = null
    }

    fun startCasting(mediaItem: MediaItem, startPositionMs: Long, isPlaying: Boolean): Boolean {
        val client = remoteMediaClient
        val session = currentCastSession
        if (client == null || session?.isConnected != true) {
            Log.w(TAG, "Cannot start casting: RemoteMediaClient is not connected")
            return false
        }

        // 1. Start HTTP Streaming Server
        val port = streamingServer.start()
        if (port <= 0) {
            Log.e(TAG, "Local streaming server failed to start (no LAN address)")
            return false
        }
        val streamUrl = streamingServer.getStreamUrl(mediaItem.path.ifBlank { mediaItem.uri })
        if (streamUrl == null) {
            Log.e(TAG, "Cannot determine local stream URL for casting")
            streamingServer.stop()
            return false
        }

        // 2. Acquire Locks to prevent Wi-Fi drop or CPU sleep while screen is off
        acquireLocks()

        // 3. Build MediaInfo & Metadata
        val metadataType = if (mediaItem.isAudio) MediaMetadata.MEDIA_TYPE_MUSIC_TRACK else MediaMetadata.MEDIA_TYPE_MOVIE
        val movieMetadata = MediaMetadata(metadataType).apply {
            putString(MediaMetadata.KEY_TITLE, mediaItem.title)
            mediaItem.artist?.let { putString(MediaMetadata.KEY_ARTIST, it) }
            mediaItem.album?.let { putString(MediaMetadata.KEY_ALBUM_TITLE, it) }
        }

        val artworkUrl = streamingServer.getArtworkUrl(mediaItem.path.ifBlank { mediaItem.uri })
        if (artworkUrl != null) {
            movieMetadata.addImage(WebImage(android.net.Uri.parse(artworkUrl)))
        }

        val mimeType = if (mediaItem.isAudio) "audio/mp4" else "video/mp4"
        val mediaInfo = MediaInfo.Builder(streamUrl)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(mediaItem.mimeType?.ifBlank { null } ?: mimeType)
            .setMetadata(movieMetadata)
            .setStreamDuration(mediaItem.durationMs)
            .build()

        val loadOptions = MediaLoadOptions.Builder()
            .setAutoplay(isPlaying)
            .setPlayPosition(startPositionMs)
            .build()

        val pendingResult = client.load(mediaInfo, loadOptions)
        pendingResult.setResultCallback { result ->
            if (!result.status.isSuccess) {
                Log.e(TAG, "Cast load failed with status: ${result.status.statusCode} ${result.status.statusMessage}")
                _isRemotePlaying.value = false
            } else {
                Log.i(TAG, "Cast load acknowledged successfully")
            }
        }
        Log.i(TAG, "Casting started for ${mediaItem.title} at $streamUrl (pos: ${startPositionMs}ms)")
        return true
    }

    fun stopCasting() {
        try {
            remoteMediaClient?.stop()
        } catch (_: Throwable) {}
        releaseLocks()
        streamingServer.stop()
        _isRemotePlaying.value = false
        Log.i(TAG, "Casting stopped")
    }

    fun play() {
        remoteMediaClient?.play()
    }

    fun pause() {
        remoteMediaClient?.pause()
    }

    fun seekTo(positionMs: Long) {
        remoteMediaClient?.seek(positionMs)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.toDouble().coerceIn(0.0, 1.0)
        try {
            currentCastSession?.setVolume(clamped)
        } catch (_: Throwable) {}
        // Optimistic local echo; a VOLUME_CHANGED message will correct it if the receiver
        // refuses or snaps to a different level.
        _remoteVolume.value = clamped.toFloat()
    }

    private fun acquireLocks() {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiLock == null) {
                @Suppress("DEPRECATION")
                wifiLock = wifiManager?.createWifiLock(
                    WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                    "Lumio:CastWifiLock",
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            wifiLock?.acquire()

            val powerManager = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (wakeLock == null) {
                wakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "Lumio:CastWakeLock",
                )?.apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.acquire(2 * 60 * 60 * 1000L) // 2 hours max
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to acquire locks: ${t.message}")
        }
    }

    private fun releaseLocks() {
        try {
            wifiLock?.let {
                if (it.isHeld) it.release()
            }
            wifiLock = null

            wakeLock?.let {
                if (it.isHeld) it.release()
            }
            wakeLock = null
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to release locks: ${t.message}")
        }
    }
}
