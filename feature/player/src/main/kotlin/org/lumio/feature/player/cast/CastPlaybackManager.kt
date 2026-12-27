package org.lumio.feature.player.cast

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.google.android.gms.cast.Cast
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadOptions
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.images.WebImage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
import org.lumio.core.platform.cast.CastMediaServerService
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
    sealed interface CodecSupportResult {
        data object Supported : CodecSupportResult
        data class Unsupported(val reason: String) : CodecSupportResult
        data class Warning(val message: String) : CodecSupportResult
    }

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

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _isCastConnected = MutableStateFlow(false)
    val isCastConnected: StateFlow<Boolean> = _isCastConnected.asStateFlow()

    private val _currentMediaItem = MutableStateFlow<MediaItem?>(null)
    val currentMediaItem: StateFlow<MediaItem?> = _currentMediaItem.asStateFlow()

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

    private val _remoteVolume = MutableStateFlow(0.5f)
    /** The receiver's volume, kept current by [receiverMessageListener]. */
    val remoteVolume: StateFlow<Float> = _remoteVolume.asStateFlow()

    private val _castErrorEvent = MutableSharedFlow<CastSessionEndEvent>(extraBufferCapacity = 1)
    val castErrorEvent: SharedFlow<CastSessionEndEvent> = _castErrorEvent.asSharedFlow()

    private var currentCastSession: CastSession? = null
    private var remoteMediaClient: RemoteMediaClient? = null

    private var wifiLock: WifiManager.WifiLock? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var progressPollingJob: Job? = null

    private val disconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == CastMediaServerService.ACTION_CAST_DISCONNECT_REQUEST) {
                disconnectSession()
            }
        }
    }

    private val remoteMediaClientCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            val client = remoteMediaClient
            if (client != null) {
                val state = client.playerState
                val idleReason = client.idleReason
                val pos = client.approximateStreamPosition
                val dur = client.streamDuration
                Log.d("CAST_DEBUG", "[5] Cast Player State / Error: state=$state, idleReason=$idleReason, pos=${pos}ms, dur=${dur}ms")
            }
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
            Log.e(TAG, "onSessionStartFailed error: $error")
            Log.d("CAST_DEBUG", "[1] CastContext & Discovery: onSessionStartFailed error=$error")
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
            Log.e(TAG, "onSessionResumeFailed error: $error")
            Log.d("CAST_DEBUG", "[1] CastContext & Discovery: onSessionResumeFailed error=$error")
            onCastSessionDisconnected()
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            _isCastConnected.value = false
            releaseLocks()
        }
    }

    init {
        runCatching {
            ContextCompat.registerReceiver(
                context,
                disconnectReceiver,
                IntentFilter(CastMediaServerService.ACTION_CAST_DISCONNECT_REQUEST),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure { Log.w(TAG, "Could not register cast disconnect receiver: ${it.message}") }

        try {
            val castContext = CastContext.getSharedInstance(context)
            castContext.sessionManager.addSessionManagerListener(sessionManagerListener, CastSession::class.java)
            val session = castContext.sessionManager.currentCastSession
            Log.d("CAST_DEBUG", "[1] CastContext & Discovery: CastContext initialized successfully, session=${session?.sessionId}")
            if (session != null && session.isConnected) {
                onCastSessionConnected(session)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "CastContext not available: ${t.message}")
            Log.d("CAST_DEBUG", "[1] CastContext & Discovery: CastContext initialization failed: ${t.message}")
        }
    }

    fun checkCodecSupport(item: MediaItem): CodecSupportResult {
        val path = (item.path.ifBlank { item.uri }).lowercase()
        val container = item.container?.lowercase().orEmpty()
        val mime = item.mimeType.lowercase()

        // Check if container is MKV (.mkv or matroska)
        if (path.endsWith(".mkv") || container.contains("matroska") || container.contains("mkv") || mime.contains("matroska")) {
            return CodecSupportResult.Unsupported("Chromecast Default Receiver cannot decode MKV containers. Please use MP4 or WebM.")
        }

        if (path.endsWith(".avi") || path.endsWith(".wmv") || path.endsWith(".flv")) {
            return CodecSupportResult.Unsupported("Chromecast cannot play this file format (${path.substringAfterLast('.')}).")
        }

        // Check audioCodec: if DTS / DTS-HD / TrueHD
        val audioCodec = item.audioCodec?.lowercase().orEmpty()
        if (audioCodec.contains("dts") || audioCodec.contains("truehd")) {
            return CodecSupportResult.Unsupported("Chromecast does not support ${item.audioCodec?.uppercase()} audio.")
        }

        // If audioCodec is AC-3 / E-AC-3: Warning
        if (audioCodec.contains("ac-3") || audioCodec.contains("ac3") || audioCodec.contains("eac3") || audioCodec.contains("ec-3") || audioCodec.contains("dolby")) {
            return CodecSupportResult.Warning("AC-3 audio requires HDMI passthrough on your TV/AV receiver.")
        }

        // If 10-bit HEVC / HDR: Warning
        val videoCodec = item.videoCodec?.lowercase().orEmpty()
        val isHevc10Bit = (videoCodec.contains("hevc") || videoCodec.contains("h265")) && (videoCodec.contains("10") || item.isHdr)
        if (item.isHdr || isHevc10Bit) {
            return CodecSupportResult.Warning("10-bit HEVC/HDR may buffer or fail on standard Chromecast dongles.")
        }

        return CodecSupportResult.Supported
    }

    private fun onCastSessionConnected(session: CastSession) {
        currentCastSession = session
        _isCastConnected.value = true
        _castDeviceName.value = session.castDevice?.friendlyName

        val friendlyName = session.castDevice?.friendlyName
        val sessionId = session.sessionId
        val deviceIp = session.castDevice?.inetAddress?.hostAddress
        Log.d("CAST_DEBUG", "[2] Session Connected: TV=$friendlyName, sessionId=$sessionId, deviceIp=$deviceIp")

        val client = session.remoteMediaClient
        remoteMediaClient?.unregisterCallback(remoteMediaClientCallback)
        remoteMediaClient = client
        client?.registerCallback(remoteMediaClientCallback)

        val tvVol = runCatching { session.volume.toFloat() }.getOrNull()
        if (tvVol != null && !tvVol.isNaN()) {
            _remoteVolume.value = tvVol.coerceIn(0f, 1f)
        }

        runCatching {
            session.setMessageReceivedCallbacks(
                MEDIA_NAMESPACE,
                receiverMessageListener,
            )
        }.onFailure { Log.w(TAG, "Could not subscribe to receiver volume: ${it.message}") }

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
        CastMediaServerService.stopService(context)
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
        _currentMediaItem.value = null
        _remotePositionMs.value = 0L
        _remoteDurationMs.value = 0L
        _isRemoteBuffering.value = false

        stopProgressPolling()
        releaseLocks()
        streamingServer.stop()
    }

    fun disconnectSession() {
        runCatching {
            CastContext.getSharedInstance(context).sessionManager.endCurrentSession(true)
        }.onFailure { Log.w(TAG, "Failed to end cast session: ${it.message}") }
        stopCasting()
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
                    val tvVol = runCatching { session.volume.toFloat() }.getOrNull()
                    if (tvVol != null && !tvVol.isNaN()) {
                        _remoteVolume.value = tvVol.coerceIn(0f, 1f)
                    }
                }
                delay(250L)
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

        val isRemoteHttp = mediaItem.uri.startsWith("http://") || mediaItem.uri.startsWith("https://")
        val streamUrl = if (isRemoteHttp) {
            Log.d("CAST_DEBUG", "[3] Local HTTP Server Started: Direct remote stream url=${mediaItem.uri}")
            mediaItem.uri
        } else {
            // 1. Start HTTP Streaming Server
            val port = streamingServer.start()
            if (port <= 0) {
                Log.e(TAG, "Local streaming server failed to start (no LAN address)")
                return false
            }
            val mediaKey = if (mediaItem.uri.startsWith("content://")) mediaItem.uri else mediaItem.path.ifBlank { mediaItem.uri }
            val localUrl = streamingServer.getStreamUrl(mediaKey)
            if (localUrl == null) {
                Log.e(TAG, "Cannot determine local stream URL for casting")
                streamingServer.stop()
                return false
            }
            Log.d("CAST_DEBUG", "[3] Local HTTP Server Started: streamUrl=$localUrl")
            localUrl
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

        val artworkUrl = if (!isRemoteHttp) {
            val artworkKey = if (mediaItem.uri.startsWith("content://")) mediaItem.uri else mediaItem.path.ifBlank { mediaItem.uri }
            streamingServer.getArtworkUrl(artworkKey) ?: streamingServer.getMascotUrl()
        } else if (streamingServer.isRunning()) {
            streamingServer.getMascotUrl()
        } else {
            null
        }
        if (artworkUrl != null) {
            movieMetadata.addImage(WebImage(android.net.Uri.parse(artworkUrl)))
        }

        val pathOrUri = mediaItem.path.ifBlank { mediaItem.uri }.lowercase()
        val resolvedMimeType = when {
            pathOrUri.endsWith(".mp3") -> "audio/mpeg"
            pathOrUri.endsWith(".flac") -> "audio/flac"
            pathOrUri.endsWith(".aac") -> "audio/aac"
            pathOrUri.endsWith(".m4a") -> "audio/mp4"
            pathOrUri.endsWith(".ogg") || pathOrUri.endsWith(".oga") || pathOrUri.endsWith(".opus") -> "audio/ogg"
            pathOrUri.endsWith(".wav") -> "audio/wav"
            pathOrUri.endsWith(".mkv") -> "video/x-matroska"
            pathOrUri.endsWith(".mp4") || pathOrUri.endsWith(".m4v") -> "video/mp4"
            pathOrUri.endsWith(".webm") -> "video/webm"
            mediaItem.isAudio -> {
                when (mediaItem.mimeType.lowercase()) {
                    "audio/mpeg", "audio/mp3" -> "audio/mpeg"
                    "audio/flac", "audio/x-flac" -> "audio/flac"
                    "audio/aac", "audio/aac-adts" -> "audio/aac"
                    "audio/ogg", "audio/opus" -> "audio/ogg"
                    "audio/wav", "audio/x-wav" -> "audio/wav"
                    "audio/mp4", "audio/m4a" -> "audio/mp4"
                    else -> mediaItem.mimeType.ifBlank { null } ?: "audio/mpeg"
                }
            }
            else -> {
                if (mediaItem.mimeType.contains("matroska", ignoreCase = true)) {
                    "video/x-matroska"
                } else {
                    mediaItem.mimeType.ifBlank { null } ?: "video/mp4"
                }
            }
        }

        val mediaInfoBuilder = MediaInfo.Builder(streamUrl)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(resolvedMimeType)
            .setMetadata(movieMetadata)
            .apply {
                if (mediaItem.durationMs > 0L) {
                    setStreamDuration(mediaItem.durationMs)
                }
            }

        // Subtitle registration on MediaInfo.Builder - only if subtitles actually exist
        val mediaKey = if (mediaItem.uri.startsWith("content://")) mediaItem.uri else mediaItem.path.ifBlank { mediaItem.uri }
        if (!isRemoteHttp && streamingServer.hasSubtitles(mediaKey)) {
            val subUrl = streamingServer.getSubtitleUrl(mediaKey)
            if (!subUrl.isNullOrBlank()) {
                val subtitleTrack = MediaTrack.Builder(1L, MediaTrack.TYPE_TEXT)
                    .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                    .setContentId(subUrl)
                    .setContentType("text/vtt")
                    .setName("Subtitles")
                    .setLanguage("en")
                    .build()
                mediaInfoBuilder.setMediaTracks(listOf(subtitleTrack))
            }
        }

        val mediaInfo = mediaInfoBuilder.build()

        val loadOptions = MediaLoadOptions.Builder()
            .setAutoplay(isPlaying)
            .setPlayPosition(startPositionMs)
            .build()

        // Start Foreground Notification Service before loading on receiver
        CastMediaServerService.startService(
            context,
            session.castDevice?.friendlyName ?: "TV",
            mediaItem.title,
        )
        _currentMediaItem.value = mediaItem

        Log.d(
            "CAST_DEBUG",
            "[4] Media Load Request Sent: url=$streamUrl, mime=$resolvedMimeType, duration=${mediaItem.durationMs}ms, size=${mediaItem.sizeBytes} bytes",
        )

        val pendingResult = client.load(mediaInfo, loadOptions)
        pendingResult.setResultCallback { result ->
            Log.d(
                "CAST_DEBUG",
                "[5] Cast Player State / Error: load result: statusCode=${result.status.statusCode}, statusMessage=${result.status.statusMessage}",
            )
            if (!result.status.isSuccess) {
                Log.e(TAG, "Cast load failed with status: ${result.status.statusCode} ${result.status.statusMessage}")
                _isRemotePlaying.value = false
                _castErrorEvent.tryEmit(
                    CastSessionEndEvent.Failed(
                        result.status.statusMessage?.ifBlank { null }
                            ?: "Cast media load failed (status code ${result.status.statusCode})",
                    ),
                )
            } else {
                Log.i(TAG, "Cast load acknowledged successfully")
            }
        }

        Log.i(TAG, "Casting started for ${mediaItem.title} at $streamUrl (pos: ${startPositionMs}ms)")
        return true
    }

    fun stopCasting() {
        CastMediaServerService.stopService(context)
        try {
            remoteMediaClient?.stop()
        } catch (_: Throwable) {}
        releaseLocks()
        streamingServer.stop()
        _isRemotePlaying.value = false
        _currentMediaItem.value = null
        _remotePositionMs.value = 0L
        _remoteDurationMs.value = 0L
        _isRemoteBuffering.value = false
        Log.i(TAG, "Casting stopped")
    }

    fun play() {
        remoteMediaClient?.play()
    }

    fun pause() {
        remoteMediaClient?.pause()
    }

    fun setPlaybackRate(speed: Float) {
        remoteMediaClient?.setPlaybackRate(speed.toDouble(), null)
    }

    fun seekTo(positionMs: Long) {
        val options = MediaSeekOptions.Builder()
            .setPosition(positionMs)
            .setResumeState(MediaSeekOptions.RESUME_STATE_UNCHANGED)
            .build()
        remoteMediaClient?.seek(options)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.toDouble().coerceIn(0.0, 1.0)
        try {
            currentCastSession?.setVolume(clamped)
        } catch (_: Throwable) {}
        _remoteVolume.value = clamped.toFloat()
    }

    private fun acquireLocks() {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            if (wifiLock == null) {
                wifiLock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    wifiManager?.createWifiLock(
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY,
                        "Lumio:CastWifiLock",
                    )
                } else {
                    @Suppress("DEPRECATION")
                    wifiManager?.createWifiLock(
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF,
                        "Lumio:CastWifiLock",
                    )
                }?.apply {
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
