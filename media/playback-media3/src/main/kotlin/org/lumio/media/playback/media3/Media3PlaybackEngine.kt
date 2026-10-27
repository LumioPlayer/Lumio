package org.lumio.media.playback.media3

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.os.Build
import org.lumio.media.playback.media3.service.LumioPlaybackService
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.withContext
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.PlayerView
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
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
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import org.lumio.core.model.playback.PlaybackError
import org.lumio.core.model.playback.TrackInfo
import org.lumio.core.model.playback.TrackType
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "Media3PlaybackEngine"
private const val POSITION_TICK_MS = 200L

@OptIn(UnstableApi::class)
class Media3PlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO,
) : PlaybackEngine {

    private val scope = CoroutineScope(mainDispatcher + kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.CoroutineExceptionHandler { _, t ->
        LumioLog.e(TAG, "Unhandled coroutine error in engine: ${t.message}", t)
    })
    private var positionTickerJob: Job? = null
    private var loadJob: Job? = null
    @Volatile
    private var isSeeking = false
    private var lastSeekTimestamp = 0L
    private var lastPlayPreviousTimestamp = 0L

    private var trackSelector = DefaultTrackSelector(context)

    @Volatile
    private var _player: ExoPlayer? = null
    private var decoderSwitchJob: Job? = null

    @Volatile
    private var _mediaSession: androidx.media3.session.MediaSession? = null

    @Volatile
    private var currentVideoOutput: Any? = null

    private val mediaSourceProvider: org.lumio.media.network.MediaSourceProvider = org.lumio.media.network.MediaSourceProvider()
    private val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
        .setUserAgent("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36 Lumio/1.0")
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(30_000)
        .setAllowCrossProtocolRedirects(true)
        .setKeepPostFor302Redirects(true)
        .setDefaultRequestProperties(
            mapOf(
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9",
                "Accept-Encoding" to "identity",
            ),
        )

    private val audioDelayProcessor = AudioDelayProcessor()
    @Volatile
    private var currentSubtitleDelayMs = 0L

    @Volatile
    private var isNoisyReceiverRegistered = false
    private val becomingNoisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: android.content.Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                LumioLog.i(TAG, "Audio becoming noisy received -> pausing playback immediately")
                pause()
            }
        }
    }

    private fun registerNoisyReceiver() {
        if (!isNoisyReceiverRegistered) {
            try {
                val filter = android.content.IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                androidx.core.content.ContextCompat.registerReceiver(
                    context,
                    becomingNoisyReceiver,
                    filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                isNoisyReceiverRegistered = true
            } catch (e: Exception) {
                LumioLog.w(TAG, "Failed to register becoming noisy receiver: ${e.message}")
            }
        }
    }

    private fun unregisterNoisyReceiver() {
        if (isNoisyReceiverRegistered) {
            try {
                context.unregisterReceiver(becomingNoisyReceiver)
            } catch (_: Exception) {}
            isNoisyReceiverRegistered = false
        }
    }

    private val _decoderPriority = MutableStateFlow(org.lumio.core.model.playback.DecoderPriority.AUTO)
    override val decoderPriority: StateFlow<org.lumio.core.model.playback.DecoderPriority> = _decoderPriority.asStateFlow()
    private var isManualDecoderOverride: Boolean = false

    private val _videoDimensions = MutableStateFlow(Triple(0, 0, 0))
    override val videoDimensions: StateFlow<Triple<Int, Int, Int>> = _videoDimensions.asStateFlow()

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    override val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()
    private var sleepTimerJob: Job? = null

    private val _chapterFractions = MutableStateFlow<List<Float>>(emptyList())
    override val chapterFractions: StateFlow<List<Float>> = _chapterFractions.asStateFlow()

    private val _currentCuesText = MutableStateFlow<String?>(null)
    override val currentCuesText: StateFlow<String?> = _currentCuesText.asStateFlow()

    private val _currentCueBitmap = MutableStateFlow<Any?>(null)
    override val currentCueBitmap: StateFlow<Any?> = _currentCueBitmap.asStateFlow()

    private val _userMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

    private val attemptedDecoderPriorities = java.util.concurrent.ConcurrentHashMap.newKeySet<org.lumio.core.model.playback.DecoderPriority>()
    @Volatile
    private var lastLoadedMediaId: String? = null
    private var pendingSelectedAudioTrackId: String? = null
    private var pendingSelectedSubtitleTrackId: String? = null

    val mediaSession: androidx.media3.session.MediaSession?
        get() {
            if (_player == null) {
                val unused = player
            }
            return _mediaSession
        }

    val player: ExoPlayer
        get() {
            return _player ?: synchronized(this) {
                _player ?: createPlayer().also { _player = it }
            }
        }

    private fun createMediaCodecSelector(priority: org.lumio.core.model.playback.DecoderPriority): androidx.media3.exoplayer.mediacodec.MediaCodecSelector {
        return org.lumio.media.playback.media3.codec.PermissiveMediaCodecSelector.create(priority)
    }

    private fun createPlayer(): ExoPlayer {
        val extensionRendererMode = when (_decoderPriority.value) {
            org.lumio.core.model.playback.DecoderPriority.AUTO -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        }

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink? {
                return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor))
                    .build()
            }

            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: androidx.media3.exoplayer.audio.AudioSink,
                eventHandler: android.os.Handler,
                eventListener: androidx.media3.exoplayer.audio.AudioRendererEventListener,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                // Ensure audio decoding can always utilize native software extensions (e.g. FFmpeg for AC-3 / DTS)
                // even when video decoder priority is forced to hardware.
                val audioExtensionMode = if (extensionRendererMode == EXTENSION_RENDERER_MODE_OFF) {
                    EXTENSION_RENDERER_MODE_ON
                } else {
                    extensionRendererMode
                }
                super.buildAudioRenderers(
                    context,
                    audioExtensionMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out,
                )
            }

            override fun buildVideoRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
                enableDecoderFallback: Boolean,
                eventHandler: android.os.Handler,
                eventListener: androidx.media3.exoplayer.video.VideoRendererEventListener,
                allowedVideoJoiningTimeMs: Long,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                val ffmpegVideoRenderer = if (org.lumio.native.ffmpeg.FfmpegDecoderExtension.isVideoAvailable) {
                    org.lumio.native.ffmpeg.FfmpegVideoRenderer(
                        allowedVideoJoiningTimeMs,
                        eventHandler,
                        eventListener,
                        50,
                    )
                } else null

                when (_decoderPriority.value) {
                    org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> {
                        if (ffmpegVideoRenderer != null) {
                            out.add(ffmpegVideoRenderer)
                        }
                        super.buildVideoRenderers(
                            context,
                            extensionRendererMode,
                            mediaCodecSelector,
                            enableDecoderFallback,
                            eventHandler,
                            eventListener,
                            allowedVideoJoiningTimeMs,
                            out,
                        )
                    }
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE,
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> {
                        super.buildVideoRenderers(
                            context,
                            extensionRendererMode,
                            mediaCodecSelector,
                            enableDecoderFallback,
                            eventHandler,
                            eventListener,
                            allowedVideoJoiningTimeMs,
                            out,
                        )
                    }
                    org.lumio.core.model.playback.DecoderPriority.AUTO -> {
                        super.buildVideoRenderers(
                            context,
                            extensionRendererMode,
                            mediaCodecSelector,
                            enableDecoderFallback,
                            eventHandler,
                            eventListener,
                            allowedVideoJoiningTimeMs,
                            out,
                        )
                        if (ffmpegVideoRenderer != null) {
                            out.add(ffmpegVideoRenderer)
                        }
                    }
                }
            }

            override fun buildTextRenderers(
                context: Context,
                output: androidx.media3.exoplayer.text.TextOutput,
                outputLooper: android.os.Looper,
                extensionRendererMode: Int,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                val temp = java.util.ArrayList<androidx.media3.exoplayer.Renderer>()
                super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, temp)
                for (renderer in temp) {
                    out.add(DelayedTextRenderer(renderer) { currentSubtitleDelayMs })
                }
            }
        }
            .setExtensionRendererMode(extensionRendererMode)
            .setEnableDecoderFallback(true)
            .setAllowedVideoJoiningTimeMs(5000L)
            .setMediaCodecSelector(createMediaCodecSelector(_decoderPriority.value))

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 10_000,
                /* maxBufferMs = */ 30_000,
                /* bufferForPlaybackMs = */ 250,
                /* bufferForPlaybackAfterRebufferMs = */ 500,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(/* backBufferDurationMs = */ 10_000, /* retainBackBufferFromKeyframe = */ true)
            .build()

        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val defaultExtractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
            .setMatroskaExtractorFlags(0)
            .setMp4ExtractorFlags(
                androidx.media3.extractor.mp4.Mp4Extractor.FLAG_READ_SEF_DATA,
            )
        val extractorsFactory = org.lumio.media.playback.media3.extractor.LumioExtractorsFactory(context, defaultExtractorsFactory)
        val upstreamDataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context, httpDataSourceFactory)
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(upstreamDataSourceFactory, extractorsFactory)

        val currentParams = trackSelector.parameters
        val currentTrackSelector = DefaultTrackSelector(context, currentParams).also { trackSelector = it }

        val exo = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(currentTrackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekParameters(SeekParameters.DEFAULT)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
                    override fun onAudioSessionIdChanged(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        audioSessionId: Int,
                    ) {
                        _audioSessionId.value = audioSessionId
                    }

                    override fun onVideoDecoderInitialized(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long,
                    ) {
                        LumioLog.i(TAG, "Video decoder initialized: $decoderName (current priority: ${_decoderPriority.value})")
                        val isSoftwareCodec = decoderName.startsWith("c2.android.") ||
                            decoderName.startsWith("OMX.google.") ||
                            decoderName.contains(".sw.", ignoreCase = true) ||
                            decoderName == "FfmpegVideoRenderer" ||
                            decoderName.contains("ffmpeg", ignoreCase = true)
                        if (_decoderPriority.value == org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE && !isSoftwareCodec) {
                            LumioLog.w(TAG, "Software decoding unavailable for this format; utilized hardware decoder $decoderName")
                            _userMessages.tryEmit("Format unsupported in SW. Using Hardware decoding.")
                            _decoderPriority.value = org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS
                        }
                    }
                })
            }
        _audioSessionId.value = exo.audioSessionId

        try {
            val sessionActivityIntent = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            val pendingIntent = sessionActivityIntent?.let {
                android.app.PendingIntent.getActivity(
                    context,
                    0,
                    it,
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

            val sessionPlayer = createSessionPlayer(exo)

            if (_mediaSession != null) {
                _mediaSession?.player = sessionPlayer
            } else {
                val sessionCallback = object : androidx.media3.session.MediaSession.Callback {
                    override fun onConnect(
                        session: androidx.media3.session.MediaSession,
                        controller: androidx.media3.session.MediaSession.ControllerInfo,
                    ): androidx.media3.session.MediaSession.ConnectionResult {
                        val availablePlayerCommands = session.player.availableCommands.buildUpon()
                            .add(Player.COMMAND_PLAY_PAUSE)
                            .add(Player.COMMAND_STOP)
                            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .build()
                        return androidx.media3.session.MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                            .setAvailablePlayerCommands(availablePlayerCommands)
                            .build()
                    }
                }

                val sessionBuilder = androidx.media3.session.MediaSession.Builder(context, sessionPlayer)
                    .setId("LumioMediaSession")
                    .setCallback(sessionCallback)

                if (pendingIntent != null) {
                    sessionBuilder.setSessionActivity(pendingIntent)
                }

                _mediaSession = sessionBuilder.build()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to initialize MediaSession: ${e.message}")
        }

        return exo
    }

    private fun createSessionPlayer(playerInstance: Player): ForwardingPlayer {
        return object : ForwardingPlayer(playerInstance) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_PREPARE)
                    .add(Player.COMMAND_STOP)
                    .add(Player.COMMAND_SEEK_TO_DEFAULT_POSITION)
                    .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .build()
            }

            override fun isCommandAvailable(command: @Player.Command Int): Boolean {
                return when (command) {
                    Player.COMMAND_PLAY_PAUSE,
                    Player.COMMAND_PREPARE,
                    Player.COMMAND_STOP,
                    Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
                    Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_NEXT -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun seekToNext() {
                playNext()
            }

            override fun seekToNextMediaItem() {
                playNext()
            }

            override fun seekToPrevious() {
                playPrevious()
            }

            override fun seekToPreviousMediaItem() {
                playPrevious()
            }

            override fun stop() {
                this@Media3PlaybackEngine.stop()
            }
        }
    }

    private fun ensurePlaybackServiceStarted() {
        try {
            val serviceIntent = Intent(context, LumioPlaybackService::class.java)
            // Use standard startService. LumioPlaybackService (MediaSessionService)
            // automatically promotes itself to foreground once playback actually commences,
            // avoiding the strict 5s fatal ForegroundServiceDidNotStartInTimeException.
            try {
                context.startService(serviceIntent)
            } catch (e: Exception) {
                if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    androidx.core.content.ContextCompat.startForegroundService(context, serviceIntent)
                }
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to start LumioPlaybackService: ${e.message}")
        }
    }

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val _tracks = MutableStateFlow(TracksState())
    override val tracks: StateFlow<TracksState> = _tracks.asStateFlow()

    private val _position = MutableStateFlow(Duration.ZERO)
    override val position: StateFlow<Duration> = _position.asStateFlow()

    private val _duration = MutableStateFlow(Duration.ZERO)
    override val duration: StateFlow<Duration> = _duration.asStateFlow()

    private val _bufferedPosition = MutableStateFlow(Duration.ZERO)
    override val bufferedPosition: StateFlow<Duration> = _bufferedPosition.asStateFlow()

    private val _errors = MutableSharedFlow<PlaybackError>()
    override val errors: SharedFlow<PlaybackError> = _errors.asSharedFlow()

    private val _currentMedia = MutableStateFlow<org.lumio.core.model.media.MediaItem?>(null)
    override val currentMedia: StateFlow<org.lumio.core.model.media.MediaItem?> = _currentMedia.asStateFlow()

    private val _queue = MutableStateFlow<List<org.lumio.core.model.media.MediaItem>>(emptyList())
    override val queue: StateFlow<List<org.lumio.core.model.media.MediaItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    override val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _isRepeatOneEnabled = MutableStateFlow(false)
    override val isRepeatOneEnabled: StateFlow<Boolean> = _isRepeatOneEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(org.lumio.media.playback.api.RepeatMode.OFF)
    override val repeatMode: StateFlow<org.lumio.media.playback.api.RepeatMode> = _repeatMode.asStateFlow()

    private val _audioSessionId = MutableStateFlow(0)
    override val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _isAudioOnlyMode = MutableStateFlow(false)
    override val isAudioOnlyMode: StateFlow<Boolean> = _isAudioOnlyMode.asStateFlow()

    private var isNewMediaLoadedWithPosition = false
    private var clusterIndexJob: Job? = null
    private var unplayedShuffleIndices = mutableListOf<Int>()
    private val shuffleHistory = ArrayDeque<Int>()

    private fun initShuffleOrder(queueSize: Int, currentIdx: Int) {
        val pool = (0 until queueSize).filter { it != currentIdx }.shuffled().toMutableList()
        unplayedShuffleIndices = pool
    }

    private fun getNextShuffleIndex(currentIdx: Int, queueSize: Int): Int? {
        if (queueSize <= 1) return currentIdx
        if (unplayedShuffleIndices.isEmpty()) {
            if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
                initShuffleOrder(queueSize, currentIdx)
            } else {
                return null
            }
        }
        return if (unplayedShuffleIndices.isNotEmpty()) unplayedShuffleIndices.removeAt(0) else null
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackState()
            if (playbackState == Player.STATE_ENDED) {
                if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                    seekTo(Duration.ZERO)
                    play()
                } else if (_isShuffleEnabled.value || _repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
                    playNext()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            val newIndex = player.currentMediaItemIndex
            val q = _queue.value
            if (newIndex in q.indices) {
                val oldIndex = _currentIndex.value
                if (oldIndex != newIndex && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    if (shuffleHistory.isEmpty() || shuffleHistory.last() != oldIndex) {
                        shuffleHistory.addLast(oldIndex)
                        if (shuffleHistory.size > 100) shuffleHistory.removeFirst()
                    }
                }
                _currentIndex.value = newIndex
                val newItem = q[newIndex]
                _currentMedia.value = newItem
                if (newItem.durationMs > 0L) {
                    _duration.value = newItem.durationMs.milliseconds
                } else if (player.duration > 0L) {
                    _duration.value = player.duration.milliseconds
                }
                _chapterFractions.value = emptyList()
            }
            updatePlaybackState()
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            updatePlaybackState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            val posMs = newPosition.positionMs.coerceAtLeast(0L)
            _position.value = posMs.milliseconds
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                isSeeking = false
            }
            updatePlaybackState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlaybackState()
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTracks(tracks)
        }

        override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
            val text = cueGroup.cues.mapNotNull { it.text?.toString() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
                .ifBlank { null }
            val bitmap = cueGroup.cues.firstOrNull { it.bitmap != null }?.bitmap
            _currentCuesText.value = text
            _currentCueBitmap.value = bitmap
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            _videoDimensions.value = Triple(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)
        }

        override fun onMetadata(metadata: androidx.media3.common.Metadata) {
            val totalMs = player.duration.coerceAtLeast(1L)
            val chapters = mutableListOf<Float>()
            for (i in 0 until metadata.length()) {
                val entry = metadata.get(i)
                if (entry is androidx.media3.extractor.metadata.id3.ChapterFrame) {
                    val frac = entry.startTimeMs.toFloat() / totalMs
                    if (frac in 0.005f..0.995f) chapters.add(frac)
                }
            }
            if (chapters.isNotEmpty()) {
                _chapterFractions.value = (_chapterFractions.value + chapters).distinct().sorted()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            LumioLog.e(TAG, "ExoPlayer Error [${error.errorCodeName}]: ${error.message}", error)
            val isDecoderFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED

            val currentMediaId = _currentMedia.value?.id

            // Check if failure is isolated to audio rendering
            var isAudioFailure = false
            var sampleMime: String? = null
            var currentCause: Throwable? = error.cause
            while (currentCause != null) {
                if (currentCause is androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException) {
                    sampleMime = currentCause.mimeType
                    if (currentCause.mimeType?.startsWith("audio/") == true) {
                        isAudioFailure = true
                    }
                } else if (currentCause is androidx.media3.exoplayer.audio.AudioSink.InitializationException ||
                    currentCause is androidx.media3.exoplayer.audio.AudioSink.ConfigurationException
                ) {
                    isAudioFailure = true
                }
                currentCause = currentCause.cause
            }

            if (isAudioFailure && currentMediaId != null) {
                LumioLog.w(TAG, "Audio decoder failed ($sampleMime) on ${_currentMedia.value?.title}. Attempting graceful recovery...")
                val audioTracks = _tracks.value.audioTracks
                val currentAudioId = _tracks.value.selectedAudioTrackId
                val alternativeAudio = audioTracks.firstOrNull { it.id != currentAudioId }
                if (alternativeAudio != null) {
                    LumioLog.i(TAG, "Switching to alternative audio track: ${alternativeAudio.label ?: alternativeAudio.language ?: alternativeAudio.id}")
                    selectAudioTrack(alternativeAudio.id)
                    player.prepare()
                    return
                } else {
                    // Graceful degradation: disable audio track so video playback is preserved
                    try {
                        trackSelector.parameters = trackSelector.buildUponParameters()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                            .build()
                        player.prepare()
                        LumioLog.w(TAG, "Muted unsupported audio track to preserve smooth video playback.")
                        return
                    } catch (t: Throwable) {
                        LumioLog.e(TAG, "Failed to mute audio track: ${t.message}")
                    }
                }
            }

            val isStandardDecoderFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED

            val isExceedsCapabilities = error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                error.message?.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) == true

            val isSurfaceOrCodecException = generateSequence<Throwable>(error) { it.cause }.any { cause ->
                cause is androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException ||
                cause is androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException ||
                cause is androidx.media3.decoder.DecoderException ||
                cause is org.lumio.native.ffmpeg.FfmpegVideoDecoderException ||
                (cause is IllegalStateException && (
                    cause.message?.contains("surface", ignoreCase = true) == true ||
                    cause.message?.contains("codec", ignoreCase = true) == true ||
                    cause.message?.contains("decoder", ignoreCase = true) == true
                ))
            }

            val isRecoverablePlaybackError = isStandardDecoderFailure || isExceedsCapabilities || isSurfaceOrCodecException ||
                error.errorCode == PlaybackException.ERROR_CODE_UNSPECIFIED ||
                error.errorCode == PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED

            // Video Decoder Fallback: resilient multi-tier escalation (like MX Player)
            if (isRecoverablePlaybackError && currentMediaId != null && !isAudioFailure && !isManualDecoderOverride) {
                val currentPriority = _decoderPriority.value
                attemptedDecoderPriorities.add(currentPriority)

                val nextPriority = when (currentPriority) {
                    org.lumio.core.model.playback.DecoderPriority.AUTO -> {
                        when {
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS) -> org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE) -> org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE
                            else -> null
                        }
                    }
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> {
                        when {
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS) -> org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE) -> org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE
                            else -> null
                        }
                    }
                    org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> {
                        when {
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE) -> org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE) -> org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE
                            else -> null
                        }
                    }
                    org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> {
                        when {
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS) -> org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS
                            !attemptedDecoderPriorities.contains(org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE) -> org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE
                            else -> null
                        }
                    }
                }

                if (nextPriority != null) {
                    LumioLog.w(TAG, "Decoder error (${error.errorCodeName}) for ${_currentMedia.value?.title} in $currentPriority. Escalating fallback to $nextPriority...")
                    val userMsg = when (nextPriority) {
                        org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE_PLUS -> "Hardware decoding failed. Trying Hardware+..."
                        org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> "Hardware decoder unsupported for this video. Switched to Software."
                        org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> "Software decoder failed. Switched to Hardware."
                        else -> null
                    }

                    if (userMsg != null) {
                        _userMessages.tryEmit(userMsg)
                    }
                    setDecoderPriority(nextPriority, isManual = false)
                    return
                }
            }

            val domainError = mapExoPlayerError(error)
            _state.value = PlaybackState.Error(domainError)
            scope.launch {
                _errors.emit(domainError)
            }
        }
    }

    private fun downsampleArtwork(rawBytes: ByteArray, maxDim: Int = 256): ByteArray? {
        if (rawBytes.isEmpty()) return null
        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            val w = boundsOptions.outWidth
            val h = boundsOptions.outHeight
            if (w <= 0 || h <= 0) return null

            var sampleSize = 1
            while ((w / sampleSize) > maxDim * 2 || (h / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions) ?: return null

            val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                val targetW: Int
                val targetH: Int
                if (aspect >= 1f) {
                    targetW = maxDim
                    targetH = (maxDim / aspect).toInt().coerceAtLeast(1)
                } else {
                    targetH = maxDim
                    targetW = (maxDim * aspect).toInt().coerceAtLeast(1)
                }
                val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                if (scaled != bitmap) {
                    bitmap.recycle()
                }
                scaled
            } else {
                bitmap
            }

            val out = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
            scaledBitmap.recycle()
            val result = out.toByteArray()
            return if (result.isNotEmpty() && result.size <= 48 * 1024) result else null
        } catch (_: Throwable) {
            return null
        }
    }

    private fun extractArtworkBytes(uriString: String): ByteArray? {
        if (uriString.isBlank()) return null

        // Video files do not need album artwork embedded in MediaMetadata / Notification
        val isVideo = uriString.endsWith(".mp4", true) || uriString.endsWith(".mkv", true) ||
            uriString.endsWith(".webm", true) || uriString.endsWith(".avi", true) ||
            uriString.endsWith(".mov", true) || uriString.endsWith(".ts", true) ||
            uriString.endsWith(".flv", true) || uriString.endsWith(".3gp", true) ||
            uriString.contains("video", true)
        if (isVideo) return null

        val retriever = MediaMetadataRetriever()
        var pfd: android.os.ParcelFileDescriptor? = null
        try {
            if (uriString.startsWith("content://")) {
                val parsedUri = android.net.Uri.parse(uriString)
                pfd = try {
                    context.contentResolver.openFileDescriptor(parsedUri, "r")
                } catch (_: Throwable) { null }
                if (pfd != null) {
                    retriever.setDataSource(pfd.fileDescriptor)
                } else {
                    retriever.setDataSource(context, parsedUri)
                }
            } else {
                val path = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                retriever.setDataSource(path)
            }
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty()) {
                val downsampled = downsampleArtwork(embedded, 256)
                if (downsampled != null) return downsampled
            }
        } catch (_: Throwable) {
        } finally {
            try { pfd?.close() } catch (_: Throwable) {}
            try { retriever.release() } catch (_: Throwable) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uriString.startsWith("content://")) {
            try {
                val uri = android.net.Uri.parse(uriString)
                val bitmap = context.contentResolver.loadThumbnail(uri, android.util.Size(256, 256), null)
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 75, stream)
                bitmap.recycle()
                val bytes = stream.toByteArray()
                if (bytes.isNotEmpty() && bytes.size <= 48 * 1024) return bytes
            } catch (_: Throwable) {}
        }

        val localPath = when {
            uriString.startsWith("file://") -> uriString.removePrefix("file://")
            uriString.startsWith("/") -> uriString
            else -> null
        }
        if (localPath != null) {
            try {
                val file = File(localPath)
                val parent = file.parentFile
                if (parent != null && parent.isDirectory) {
                    val coverNames = listOf(
                        "cover.jpg", "cover.png", "folder.jpg", "folder.png",
                        "album.jpg", "album.png", "${file.nameWithoutExtension}.jpg",
                        "${file.nameWithoutExtension}.png",
                    )
                    for (name in coverNames) {
                        val imgFile = File(parent, name)
                        if (imgFile.exists() && imgFile.canRead()) {
                            val raw = imgFile.readBytes()
                            val downsampled = downsampleArtwork(raw, 256)
                            if (downsampled != null) return downsampled
                        }
                    }
                }
            } catch (_: Throwable) {}
        }

        return null
    }

    override suspend fun load(uri: String, startPosition: Duration) = kotlinx.coroutines.withContext(mainDispatcher) {
        val effectiveUri = if (uri.startsWith("/") && !uri.startsWith("file://")) "file://$uri" else uri
        if (lastLoadedMediaId != effectiveUri) {
            lastLoadedMediaId = effectiveUri
            attemptedDecoderPriorities.clear()
        }
        _state.value = PlaybackState.Buffering
        if (effectiveUri.startsWith("smb://", ignoreCase = true)) {
            val domainError = PlaybackError.NetworkFailure(message = "SMB network streaming requires extended network module configuration.")
            _state.value = PlaybackState.Error(domainError)
            scope.launch { _errors.emit(domainError) }
            return@withContext
        }
        if (effectiveUri.contains(".mkv", ignoreCase = true)) {
            clusterIndexJob?.cancel()
            clusterIndexJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                org.lumio.media.playback.media3.extractor.FastClusterIndexer.index(
                    context,
                    android.net.Uri.parse(effectiveUri)
                )
            }
        }
        val fileName = try {
            android.net.Uri.parse(effectiveUri).lastPathSegment?.substringAfterLast('/')
        } catch (_: Exception) { null } ?: "Media"
        val title = fileName.substringBeforeLast('.')

        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(title)
            .setDisplayTitle(title)
            .setArtist("Lumio")

        val artBytes = withContext(ioDispatcher) {
            extractArtworkBytes(effectiveUri)
        }
        if (artBytes != null && artBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(
                artBytes,
                androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }

        val isHls = effectiveUri.contains(".m3u8", ignoreCase = true)
        val isDash = effectiveUri.contains(".mpd", ignoreCase = true)
        val isRtsp = effectiveUri.startsWith("rtsp://", ignoreCase = true)

        val mediaItemBuilder = ExoMediaItem.Builder()
            .setUri(effectiveUri)
            .setMediaMetadata(metadataBuilder.build())

        if (isHls) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
        } else if (isDash) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD)
        } else if (isRtsp) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_RTSP)
        }

        val mediaItem = mediaItemBuilder.build()

        val isAudio = effectiveUri.endsWith(".mp3", true) || effectiveUri.endsWith(".flac", true) ||
            effectiveUri.endsWith(".m4a", true) || effectiveUri.endsWith(".wav", true) ||
            effectiveUri.endsWith(".aac", true) || effectiveUri.endsWith(".ogg", true)
        val audioContentType = if (isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE
        val updatedAudioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(audioContentType)
            .setUsage(C.USAGE_MEDIA)
            .build()
        player.setAudioAttributes(updatedAudioAttributes, true)

        isNewMediaLoadedWithPosition = startPosition > Duration.ZERO
        _queue.value = emptyList()
        _currentIndex.value = 0
        shuffleHistory.clear()
        unplayedShuffleIndices.clear()
        player.setMediaItem(mediaItem, startPosition.inWholeMilliseconds)
        player.prepare()
    }

    private fun buildExoMediaItem(item: org.lumio.core.model.media.MediaItem, artBytes: ByteArray? = null): ExoMediaItem {
        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(item.title)
            .setDisplayTitle(item.title)
            .setArtist(item.artist?.ifBlank { null } ?: "Lumio")
        if (!item.album.isNullOrBlank()) metadataBuilder.setAlbumTitle(item.album)

        if (artBytes != null && artBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(
                artBytes,
                androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }

        val effectiveUri = item.uri.ifBlank { item.path }
        val streamInfo = mediaSourceProvider.resolveStreamInfo(effectiveUri)
        val uriToUse = if (streamInfo.protocol == org.lumio.media.network.StreamProtocol.LOCAL_FILE &&
            effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            streamInfo.resolvedUri
        }

        if (streamInfo.headers.isNotEmpty()) {
            httpDataSourceFactory.setDefaultRequestProperties(streamInfo.headers)
        }

        val cleanUri = uriToUse.substringBefore('?')
        val isHls = streamInfo.protocol == org.lumio.media.network.StreamProtocol.HLS ||
            cleanUri.contains(".m3u8", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_M3U8 ||
            item.mimeType == "application/x-mpegURL" ||
            item.mimeType == "application/vnd.apple.mpegurl"
        val isDash = streamInfo.protocol == org.lumio.media.network.StreamProtocol.DASH ||
            cleanUri.contains(".mpd", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_MPD ||
            item.mimeType == "application/dash+xml"
        val isRtsp = streamInfo.protocol == org.lumio.media.network.StreamProtocol.RTSP ||
            uriToUse.startsWith("rtsp://", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_RTSP ||
            item.mimeType == "application/x-rtsp"
        val isMp4 = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".mp4", ignoreCase = true) || cleanUri.endsWith(".m4v", ignoreCase = true) || item.mimeType == "video/mp4")
        val isWebm = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".webm", ignoreCase = true) || item.mimeType == "video/webm")
        val isMkv = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".mkv", ignoreCase = true) || item.mimeType == "video/x-matroska")

        val exoMediaItemBuilder = ExoMediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uriToUse)
            .setMediaMetadata(metadataBuilder.build())

        when {
            isHls -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
            isDash -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD)
            isRtsp -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_RTSP)
            isMp4 -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_MP4)
            isWebm -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_WEBM)
            isMkv -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_MATROSKA)
        }

        return exoMediaItemBuilder.build()
    }

    override suspend fun load(
        item: org.lumio.core.model.media.MediaItem,
        queue: List<org.lumio.core.model.media.MediaItem>,
        startPosition: Duration,
    ) = kotlinx.coroutines.withContext(mainDispatcher) {
        if (lastLoadedMediaId != item.id) {
            lastLoadedMediaId = item.id
            attemptedDecoderPriorities.clear()
            isManualDecoderOverride = false
        }
        _currentMedia.value = item
        _isAudioOnlyMode.value = item.isAudio
        if (!item.isAudio) {
            try {
                trackSelector.parameters = trackSelector.buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .build()
            } catch (_: Throwable) {}
        }
        _chapterFractions.value = emptyList()
        val effectiveQueue = if (queue.none { it.id == item.id }) queue + item else queue
        _queue.value = effectiveQueue
        val targetIdx = effectiveQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _currentIndex.value = targetIdx
        _state.value = PlaybackState.Buffering
        if (item.durationMs > 0L) {
            _duration.value = item.durationMs.milliseconds
        }

        if (_isShuffleEnabled.value) {
            initShuffleOrder(effectiveQueue.size, targetIdx)
        }
        shuffleHistory.clear()

        val effectiveUri = item.uri.ifBlank { item.path }
        if (effectiveUri.startsWith("smb://", ignoreCase = true)) {
            val domainError = PlaybackError.NetworkFailure(message = "SMB network streaming requires extended network module configuration.")
            _state.value = PlaybackState.Error(domainError)
            scope.launch { _errors.emit(domainError) }
            return@withContext
        }
        val artBytes = withContext(ioDispatcher) {
            extractArtworkBytes(effectiveUri)
        }

        val uriToUse = if (effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            effectiveUri
        }

        if (uriToUse.contains(".mkv", ignoreCase = true)) {
            clusterIndexJob?.cancel()
            clusterIndexJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                org.lumio.media.playback.media3.extractor.FastClusterIndexer.index(
                    context,
                    android.net.Uri.parse(uriToUse)
                )
            }
        }

        val currentExoMediaItem = buildExoMediaItem(item, artBytes)

        if (!isActive) return@withContext

        val audioContentType = if (item.isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE
        val updatedAudioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(audioContentType)
            .setUsage(C.USAGE_MEDIA)
            .build()
        player.setAudioAttributes(updatedAudioAttributes, true)

        isNewMediaLoadedWithPosition = startPosition > Duration.ZERO
        val isRtsp = uriToUse.startsWith("rtsp://", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_RTSP ||
            item.mimeType == "application/x-rtsp"

        if (isRtsp) {
            val rtspMediaSource = androidx.media3.exoplayer.rtsp.RtspMediaSource.Factory()
                .setForceUseRtpTcp(true)
                .setDebugLoggingEnabled(false)
                .createMediaSource(currentExoMediaItem)
            player.setMediaSource(rtspMediaSource, startPosition.inWholeMilliseconds)
        } else if (effectiveQueue.size <= 1) {
            player.setMediaItem(currentExoMediaItem, startPosition.inWholeMilliseconds)
        } else {
            val exoMediaItems = effectiveQueue.map { qItem ->
                if (qItem.id == item.id) currentExoMediaItem else buildExoMediaItem(qItem)
            }
            player.setMediaItems(exoMediaItems, targetIdx, startPosition.inWholeMilliseconds)
        }
        player.prepare()
    }

    private var lastAudioModeWasInCall: Boolean? = null

    private fun checkAndUpdateAudioAttributesForCall() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val isInCall = audioManager.mode == AudioManager.MODE_IN_CALL || audioManager.mode == AudioManager.MODE_IN_COMMUNICATION
        if (lastAudioModeWasInCall != isInCall) {
            lastAudioModeWasInCall = isInCall
            val attrs = if (isInCall) {
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_VOICE_COMMUNICATION)
                    .build()
            } else {
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build()
            }
            _player?.setAudioAttributes(attrs, true)
            if (isInCall) {
                try {
                    val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val minVol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
                    } else 0
                    if (currentVol <= minVol) {
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.6f).toInt().coerceAtLeast(1), 0)
                    }
                } catch (_: Throwable) {}
            }
        }
    }

    override fun play() {
        registerNoisyReceiver()
        ensurePlaybackServiceStarted()
        checkAndUpdateAudioAttributesForCall()
        if (!isNewMediaLoadedWithPosition && (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE || player.playerError != null)) {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.prepare()
        }
        isNewMediaLoadedWithPosition = false
        player.play()
    }

    override fun pause() {
        unregisterNoisyReceiver()
        player.pause()
    }

    override fun seekTo(position: Duration) {
        seekTo(position, fastSync = false)
    }

    override fun seekTo(position: Duration, fastSync: Boolean) {
        if (fastSync) {
            player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        } else {
            player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
        }
        isSeeking = true
        lastSeekTimestamp = System.currentTimeMillis()
        _position.value = position
        val wasPlaying = player.playWhenReady
        if (player.playbackState == Player.STATE_ENDED ||
            player.playbackState == Player.STATE_IDLE ||
            player.playerError != null
        ) {
            player.seekTo(position.inWholeMilliseconds)
            player.prepare()
            if (wasPlaying) {
                player.play()
            }
        } else {
            player.seekTo(position.inWholeMilliseconds)
            if (wasPlaying) {
                player.play()
            }
        }
    }

    override fun playNext() {
        val q = _queue.value
        val idx = _currentIndex.value
        if (q.isEmpty()) return

        if (_isShuffleEnabled.value) {
            val nextIdx = getNextShuffleIndex(idx, q.size)
            if (nextIdx != null) {
                shuffleHistory.addLast(idx)
                if (nextIdx in 0 until player.mediaItemCount) {
                    player.seekToDefaultPosition(nextIdx)
                    player.play()
                } else {
                    playQueueIndex(nextIdx)
                }
            }
        } else if (player.hasNextMediaItem()) {
            shuffleHistory.addLast(idx)
            player.seekToNextMediaItem()
            player.play()
        } else if (idx < q.lastIndex) {
            shuffleHistory.addLast(idx)
            playQueueIndex(idx + 1)
        } else if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
            shuffleHistory.addLast(idx)
            if (player.mediaItemCount > 0) {
                player.seekToDefaultPosition(0)
                player.play()
            } else {
                playQueueIndex(0)
            }
        }
    }

    override fun playPrevious() {
        val now = System.currentTimeMillis()
        val isDoublePress = (now - lastPlayPreviousTimestamp) < 2000L
        lastPlayPreviousTimestamp = now

        if (_position.value.inWholeSeconds > 3 && !isDoublePress) {
            seekTo(Duration.ZERO)
            return
        }
        val q = _queue.value
        val idx = _currentIndex.value
        if (q.isEmpty()) {
            seekTo(Duration.ZERO)
            return
        }

        if (_isShuffleEnabled.value && shuffleHistory.isNotEmpty()) {
            val prevIdx = shuffleHistory.removeLast()
            if (prevIdx in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(prevIdx)
                player.play()
            } else {
                playQueueIndex(prevIdx)
            }
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        } else if (idx > 0) {
            if (idx - 1 in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(idx - 1)
                player.play()
            } else {
                playQueueIndex(idx - 1)
            }
        } else if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
            val lastIdx = q.lastIndex
            if (lastIdx in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(lastIdx)
                player.play()
            } else {
                playQueueIndex(lastIdx)
            }
        } else {
            seekTo(Duration.ZERO)
        }
    }

    override fun toggleShuffle() {
        val newShuffle = !_isShuffleEnabled.value
        _isShuffleEnabled.value = newShuffle
        player.shuffleModeEnabled = newShuffle
        if (newShuffle) {
            initShuffleOrder(_queue.value.size, _currentIndex.value)
        } else {
            unplayedShuffleIndices.clear()
        }
    }

    override fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            org.lumio.media.playback.api.RepeatMode.OFF -> org.lumio.media.playback.api.RepeatMode.ALL
            org.lumio.media.playback.api.RepeatMode.ALL -> org.lumio.media.playback.api.RepeatMode.ONE
            org.lumio.media.playback.api.RepeatMode.ONE -> org.lumio.media.playback.api.RepeatMode.OFF
        }
        _repeatMode.value = nextMode
        player.repeatMode = when (nextMode) {
            org.lumio.media.playback.api.RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            org.lumio.media.playback.api.RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            org.lumio.media.playback.api.RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _isRepeatOneEnabled.value = (nextMode == org.lumio.media.playback.api.RepeatMode.ONE)
    }

    override fun playQueueIndex(index: Int) {
        val q = _queue.value
        if (index in q.indices) {
            if (index in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(index)
                play()
            } else {
                val item = q[index]
                loadJob?.cancel()
                loadJob = scope.launch {
                    load(item, q, Duration.ZERO)
                    play()
                }
            }
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val q = _queue.value.toMutableList()
        if (fromIndex in q.indices && toIndex in q.indices && fromIndex != toIndex) {
            val item = q.removeAt(fromIndex)
            q.add(toIndex, item)
            _queue.value = q
            if (fromIndex in 0 until player.mediaItemCount && toIndex in 0 until player.mediaItemCount) {
                player.moveMediaItem(fromIndex, toIndex)
            }
            val current = _currentMedia.value
            if (current != null) {
                val newIdx = q.indexOfFirst { it.id == current.id }
                if (newIdx != -1) {
                    _currentIndex.value = newIdx
                }
            }
        }
    }

    override fun removeQueueItem(index: Int) {
        val q = _queue.value.toMutableList()
        if (index in q.indices && q.size > 1) {
            q.removeAt(index)
            _queue.value = q
            if (index in 0 until player.mediaItemCount) {
                player.removeMediaItem(index)
            }
            val current = _currentMedia.value
            if (current != null) {
                val newIdx = q.indexOfFirst { it.id == current.id }
                if (newIdx != -1) {
                    _currentIndex.value = newIdx
                }
            }
        }
    }

    override fun addToQueue(item: org.lumio.core.model.media.MediaItem) {
        val q = _queue.value.toMutableList()
        q.add(item)
        _queue.value = q
        try {
            player.addMediaItem(buildExoMediaItem(item))
        } catch (_: Exception) {}
    }

    override fun playNext(item: org.lumio.core.model.media.MediaItem) {
        val q = _queue.value.toMutableList()
        val currentIdx = _currentIndex.value
        val insertIdx = (currentIdx + 1).coerceAtMost(q.size)
        q.add(insertIdx, item)
        _queue.value = q
        try {
            player.addMediaItem(insertIdx.coerceAtMost(player.mediaItemCount), buildExoMediaItem(item))
        } catch (_: Exception) {}
    }

    override fun stop() {
        unregisterNoisyReceiver()
        loadJob?.cancel()
        loadJob = null
        isNewMediaLoadedWithPosition = false
        player.stop()
        player.clearMediaItems()
        _state.value = PlaybackState.Idle
        _currentMedia.value = null
        _chapterFractions.value = emptyList()
        _currentCuesText.value = null
        _currentCueBitmap.value = null
        try {
            context.stopService(Intent(context, LumioPlaybackService::class.java))
        } catch (e: Exception) {}
    }

    override fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun selectAudioTrack(trackId: String) {
        val tracks = player.currentTracks
        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val id = format.id ?: "audio_${groupIndex}_$i"
                    if (id == trackId || format.id == trackId) {
                        trackSelector.parameters = trackSelector.buildUponParameters()
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                            .build()
                        _tracks.value = _tracks.value.copy(selectedAudioTrackId = trackId)
                        return
                    }
                }
            }
        }
    }

    override fun selectSubtitleTrack(trackId: String?) {
        if (trackId == null) {
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
            _tracks.value = _tracks.value.copy(selectedSubtitleTrackId = null)
            _currentCuesText.value = null
            _currentCueBitmap.value = null
        } else {
            val tracks = player.currentTracks
            for (groupIndex in 0 until tracks.groups.size) {
                val group = tracks.groups[groupIndex]
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "sub_${groupIndex}_$i"
                        if (id == trackId || format.id == trackId) {
                            trackSelector.parameters = trackSelector.buildUponParameters()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, i))
                                .build()
                            _tracks.value = _tracks.value.copy(selectedSubtitleTrackId = trackId)
                            return
                        }
                    }
                }
            }
        }
    }

    override fun setSubtitleDelay(delayMs: Long) {
        currentSubtitleDelayMs = delayMs
    }

    override fun setAudioDelay(delayMs: Long) {
        audioDelayProcessor.setDelayMs(delayMs)
    }

    override fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (minutes == null) {
            _sleepTimerMinutes.value = null
            return
        }

        if (minutes == -1) {
            _sleepTimerMinutes.value = -1
            sleepTimerJob = scope.launch {
                state.collect { st ->
                    if (st is PlaybackState.Ended) {
                        pause()
                        _sleepTimerMinutes.value = null
                        sleepTimerJob?.cancel()
                    }
                }
            }
        } else if (minutes > 0) {
            _sleepTimerMinutes.value = minutes
            sleepTimerJob = scope.launch {
                val initialVolume = _player?.volume ?: 1.0f
                try {
                    var remaining = minutes
                    while (isActive && remaining > 1) {
                        delay(60_000L)
                        remaining -= 1
                        _sleepTimerMinutes.value = remaining
                    }
                    if (isActive && remaining == 1) {
                        // Wait 45 seconds before starting gentle fade-out
                        delay(45_000L)
                        val fadeSteps = 15
                        for (i in 1..fadeSteps) {
                            if (!isActive) break
                            val factor = (fadeSteps - i).toFloat() / fadeSteps
                            _player?.volume = initialVolume * factor
                            delay(1_000L)
                        }
                        _sleepTimerMinutes.value = 0
                    }
                    pause()
                    _sleepTimerMinutes.value = null
                } finally {
                    _player?.volume = initialVolume
                }
            }
        }
    }

    override fun attachVideoOutput(output: Any) {
        if (_isAudioOnlyMode.value) return
        currentVideoOutput = output
        try {
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .build()
        } catch (_: Throwable) {}
        when (output) {
            is PlayerView -> {
                output.artworkDisplayMode = PlayerView.ARTWORK_DISPLAY_MODE_OFF
                output.player = player
            }
            is SurfaceView -> player.setVideoSurfaceView(output)
            is TextureView -> player.setVideoTextureView(output)
            is SurfaceHolder -> player.setVideoSurfaceHolder(output)
            is Surface -> player.setVideoSurface(output)
        }
    }

    override fun detachVideoOutput() {
        currentVideoOutput = null
        _player?.clearVideoSurface()
    }

    override fun setAudioOnlyMode(enabled: Boolean) {
        _isAudioOnlyMode.value = enabled
        try {
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, enabled)
                .build()
        } catch (_: Throwable) {}
        if (enabled) {
            detachVideoOutput()
        }
    }

    override fun setDecoderPriority(priority: org.lumio.core.model.playback.DecoderPriority, isManual: Boolean) {
        if (_decoderPriority.value == priority) {
            if (isManual) {
                isManualDecoderOverride = (priority != org.lumio.core.model.playback.DecoderPriority.AUTO)
            }
            return
        }
        val previousPriority = _decoderPriority.value
        if (isManual) {
            isManualDecoderOverride = (priority != org.lumio.core.model.playback.DecoderPriority.AUTO)
            attemptedDecoderPriorities.clear()
        }
        _decoderPriority.value = priority
        val oldPlayer = _player ?: return

        decoderSwitchJob?.cancel()
        decoderSwitchJob = scope.launch(mainDispatcher) {
            val currentPos = oldPlayer.currentPosition.coerceAtLeast(0L).milliseconds
            val wasPlaying = oldPlayer.isPlaying
            val currentItem = _currentMedia.value
            val currentQueue = _queue.value
            val audioTrackId = _tracks.value.selectedAudioTrackId
            val subTrackId = _tracks.value.selectedSubtitleTrackId
            val output = currentVideoOutput

            stopPositionTicker()
            oldPlayer.removeListener(playerListener)

            // Step 1: Detach old player completely from UI and surface to avoid surface stealing/teardown races
            if (output is PlayerView) {
                output.player = null
            } else if (output is SurfaceView) {
                try { oldPlayer.clearVideoSurfaceView(output) } catch (_: Throwable) {}
            } else if (output is TextureView) {
                try { oldPlayer.clearVideoTextureView(output) } catch (_: Throwable) {}
            } else {
                try { oldPlayer.clearVideoSurface() } catch (_: Throwable) {}
            }

            // Step 2: Stop and release old player synchronously so hardware decoders and audio tracks are freed
            try {
                oldPlayer.stop()
            } catch (_: Throwable) {}
            try {
                oldPlayer.release()
            } catch (_: Throwable) {}
            _player = null

            // Yield to let the Android main looper flush any pending window / surface callbacks
            kotlinx.coroutines.yield()

            // Step 3: Create the new player with the updated decoder priority
            val newPlayer = createPlayer().also { _player = it }
            _mediaSession?.player = createSessionPlayer(newPlayer)

            // Step 4: Attach video output to new player
            (currentVideoOutput ?: output)?.let { attachVideoOutput(it) }

            // Step 5: Reload media item at the exact saved position and resume
            if (currentItem != null) {
                pendingSelectedAudioTrackId = audioTrackId
                pendingSelectedSubtitleTrackId = subTrackId
                load(currentItem, currentQueue, currentPos)
                if (wasPlaying) play()
            }
        }
    }

    override fun setPreferredAudioDevice(deviceInfo: Any?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                player.setPreferredAudioDevice(deviceInfo as? android.media.AudioDeviceInfo)
            } catch (e: Exception) {
                LumioLog.w("Media3PlaybackEngine", "Failed to setPreferredAudioDevice: ${e.message}")
            }
        }
    }

    override fun release() {
        unregisterNoisyReceiver()
        decoderSwitchJob?.cancel()
        decoderSwitchJob = null
        loadJob?.cancel()
        loadJob = null
        stopPositionTicker()
        clusterIndexJob?.cancel()
        clusterIndexJob = null
        synchronized(this) {
            _mediaSession?.run {
                release()
            }
            _mediaSession = null
            _player?.let { p ->
                p.removeListener(playerListener)
                p.release()
            }
            _player = null
        }
        _audioSessionId.value = 0
        _currentCuesText.value = null
        _currentCueBitmap.value = null
        _state.value = PlaybackState.Idle
    }

    private fun updatePlaybackState() {
        val rawDur = player.duration
        if (rawDur > 0L && rawDur != C.TIME_UNSET) {
            _duration.value = rawDur.milliseconds
        } else if (_duration.value == Duration.ZERO && (_currentMedia.value?.durationMs ?: 0L) > 0L) {
            _duration.value = (_currentMedia.value?.durationMs ?: 0L).milliseconds
        }

        val newState = when (player.playbackState) {
            Player.STATE_IDLE -> PlaybackState.Idle
            Player.STATE_BUFFERING -> PlaybackState.Buffering
            Player.STATE_READY -> PlaybackState.Ready(player.isPlaying)
            Player.STATE_ENDED -> PlaybackState.Ended
            else -> PlaybackState.Idle
        }
        _state.value = newState
    }

    private fun updateTracks(tracks: Tracks) {
        val audioList = mutableListOf<TrackInfo>()
        val subtitleList = mutableListOf<TrackInfo>()
        val videoList = mutableListOf<TrackInfo>()

        var selectedAudioId: String? = null
        var selectedSubtitleId: String? = null

        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "audio_${groupIndex}_$i"
                        val info = TrackInfo(
                            id = id,
                            type = TrackType.AUDIO,
                            language = format.language,
                            label = format.label,
                            codec = format.sampleMimeType,
                            channels = format.channelCount,
                            sampleRate = format.sampleRate,
                            bitrate = if (format.bitrate != androidx.media3.common.Format.NO_VALUE) format.bitrate.toLong() else null,
                            isDefault = (format.selectionFlags and C.SELECTION_FLAG_DEFAULT) != 0,
                            isForced = (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
                        )
                        audioList.add(info)
                        if (group.isTrackSelected(i)) {
                            selectedAudioId = id
                        }
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "sub_${groupIndex}_$i"
                        val info = TrackInfo(
                            id = id,
                            type = TrackType.SUBTITLE,
                            language = format.language,
                            label = format.label,
                            codec = format.sampleMimeType,
                            isDefault = (format.selectionFlags and C.SELECTION_FLAG_DEFAULT) != 0,
                            isForced = (format.selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
                        )
                        subtitleList.add(info)
                        if (group.isTrackSelected(i)) {
                            selectedSubtitleId = id
                        }
                    }
                }
                C.TRACK_TYPE_VIDEO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "video_${groupIndex}_$i"
                        val info = TrackInfo(
                            id = id,
                            type = TrackType.VIDEO,
                            width = format.width,
                            height = format.height,
                            frameRate = format.frameRate,
                            codec = format.sampleMimeType,
                            bitrate = if (format.bitrate != androidx.media3.common.Format.NO_VALUE) format.bitrate.toLong() else null,
                        )
                        videoList.add(info)
                    }
                }
            }
        }

        _tracks.value = TracksState(
            videoTracks = videoList,
            audioTracks = audioList,
            subtitleTracks = subtitleList,
            selectedAudioTrackId = selectedAudioId,
            selectedSubtitleTrackId = selectedSubtitleId,
        )

        pendingSelectedAudioTrackId?.let { targetId ->
            if (audioList.any { it.id == targetId }) {
                pendingSelectedAudioTrackId = null
                selectAudioTrack(targetId)
            }
        }
        pendingSelectedSubtitleTrackId?.let { targetId ->
            if (targetId == "off" || subtitleList.any { it.id == targetId }) {
                pendingSelectedSubtitleTrackId = null
                selectSubtitleTrack(targetId)
            }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                try {
                    val p = _player
                    if (p != null && p.playbackState != Player.STATE_IDLE && p.playbackState != Player.STATE_ENDED) {
                        val now = System.currentTimeMillis()
                        val isBufferingSeek = isSeeking && p.playbackState == Player.STATE_BUFFERING
                        val seekTimedOut = now - lastSeekTimestamp > 5000L
                        if (!isSeeking || (!isBufferingSeek && (now - lastSeekTimestamp > 2000L)) || seekTimedOut) {
                            isSeeking = false
                            _position.value = p.currentPosition.coerceAtLeast(0L).milliseconds
                        }
                        _bufferedPosition.value = p.bufferedPosition.coerceAtLeast(0L).milliseconds
                    } else {
                        break
                    }
                } catch (_: Throwable) {
                    break
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun mapExoPlayerError(error: PlaybackException): PlaybackError {
        var sampleMime: String? = null
        var codecName: String? = null
        val rendererFormat = (error as? androidx.media3.exoplayer.ExoPlaybackException)?.rendererFormat
        if (rendererFormat != null) {
            sampleMime = rendererFormat.sampleMimeType
            codecName = rendererFormat.codecs
        }
        var current: Throwable? = error.cause
        while (current != null) {
            when (current) {
                is androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException -> {
                    if (sampleMime == null) sampleMime = current.mimeType
                    if (codecName == null) codecName = current.codecInfo?.name ?: current.diagnosticInfo
                }
                is androidx.media3.exoplayer.audio.AudioSink.InitializationException -> {
                    if (sampleMime == null) sampleMime = current.format.sampleMimeType
                    if (codecName == null) codecName = current.format.codecs
                }
                is androidx.media3.exoplayer.audio.AudioSink.ConfigurationException -> {
                    if (sampleMime == null) sampleMime = current.format.sampleMimeType
                    if (codecName == null) codecName = current.format.codecs
                }
            }
            current = current.cause
        }

        val is10BitHevc = (sampleMime == "video/hevc" || codecName?.contains("hvc1.2", ignoreCase = true) == true) &&
            (codecName?.contains("hvc1.2", ignoreCase = true) == true || rendererFormat?.colorInfo?.colorTransfer == C.COLOR_TRANSFER_ST2084)

        val isExceedsCapabilities = error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
            error.message?.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) == true

        val displayCodec = when {
            is10BitHevc -> "10-bit HEVC (Main 10)"
            sampleMime == "audio/eac3" || sampleMime == "audio/eac3-joc" -> "Dolby Digital Plus (EAC3)"
            sampleMime == "audio/ac3" -> "Dolby Digital (AC3)"
            sampleMime == "audio/ac4" -> "Dolby AC-4"
            sampleMime == "audio/true-hd" -> "Dolby TrueHD"
            sampleMime == "audio/vnd.dts" || sampleMime == "audio/vnd.dts.hd" -> "DTS / DTS-HD"
            sampleMime == "video/hevc" -> "HEVC / H.265"
            sampleMime == "video/av01" -> "AV1"
            sampleMime == "video/avc" -> "AVC / H.264"
            else -> codecName ?: sampleMime
        }

        if (isExceedsCapabilities) {
            return PlaybackError.UnsupportedFormat(
                mimeType = sampleMime ?: "video/hevc",
                codec = if (is10BitHevc) "10-bit HEVC (exceeds device hardware capabilities)" else displayCodec,
            )
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> PlaybackError.FileNotFound
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> {
                val decoderInitException = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException>()
                    .firstOrNull()
                if (decoderInitException != null && decoderInitException.codecInfo == null) {
                    PlaybackError.UnsupportedFormat(
                        mimeType = sampleMime,
                        codec = displayCodec,
                    )
                } else {
                    PlaybackError.DecoderFailure(
                        decoderName = displayCodec ?: decoderInitException?.codecInfo?.name ?: "MediaCodec",
                        isHardware = decoderInitException?.codecInfo?.hardwareAccelerated ?: true,
                    )
                }
            }
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> PlaybackError.UnsupportedFormat(
                mimeType = sampleMime,
                codec = displayCodec,
            )
            PlaybackException.ERROR_CODE_DECODING_FAILED -> {
                val isVideo = sampleMime?.startsWith("video/") == true
                PlaybackError.DecoderFailure(
                    decoderName = displayCodec ?: if (isVideo) "Video Decoder" else "Audio Decoder",
                    isHardware = _decoderPriority.value != org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE,
                )
            }
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> PlaybackError.NetworkFailure(
                message = error.message ?: "Network error",
            )
            else -> PlaybackError.Unknown(error.message ?: "Unknown playback failure")
        }
    }
}

private class AudioDelayProcessor : androidx.media3.common.audio.BaseAudioProcessor() {
    @Volatile
    private var targetDelayMs = 0L
    private var delayBuffer: java.nio.ByteBuffer? = null
    private var delayBufferSize = 0
    private var bytesDiscardedSoFar = 0L

    fun setDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(-1000L, 1000L)
        if (targetDelayMs != clamped) {
            targetDelayMs = clamped
            reconfigureBuffer()
        }
    }

    override fun isActive(): Boolean {
        return targetDelayMs != 0L && inputAudioFormat != androidx.media3.common.audio.AudioProcessor.AudioFormat.NOT_SET
    }

    private fun reconfigureBuffer() {
        bytesDiscardedSoFar = 0L
        val format = inputAudioFormat
        if (format.sampleRate > 0 && format.bytesPerFrame > 0 && targetDelayMs > 0L) {
            val bytesPerMs = (format.sampleRate * format.bytesPerFrame) / 1000
            val rawBytes = (targetDelayMs * bytesPerMs).toInt()
            val alignedBytes = rawBytes - (rawBytes % format.bytesPerFrame)
            delayBufferSize = alignedBytes
            val buf = java.nio.ByteBuffer.allocate(alignedBytes)
            // Pre-fill with silence
            buf.position(alignedBytes)
            buf.flip()
            delayBuffer = buf
        } else {
            delayBufferSize = 0
            delayBuffer = null
        }
    }

    override fun onConfigure(inputAudioFormat: androidx.media3.common.audio.AudioProcessor.AudioFormat): androidx.media3.common.audio.AudioProcessor.AudioFormat {
        reconfigureBuffer()
        return inputAudioFormat
    }

    override fun onFlush() {
        reconfigureBuffer()
    }

    override fun onReset() {
        delayBuffer = null
        delayBufferSize = 0
        bytesDiscardedSoFar = 0L
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        val alignedRemaining = remaining - (remaining % bpf)
        if (alignedRemaining <= 0) return

        if (targetDelayMs > 0L && delayBufferSize > 0) {
            val ring = delayBuffer
            if (ring == null) {
                val out = replaceOutputBuffer(alignedRemaining)
                val originalLimit = inputBuffer.limit()
                inputBuffer.limit(inputBuffer.position() + alignedRemaining)
                out.put(inputBuffer)
                inputBuffer.limit(originalLimit)
                out.flip()
                return
            }

            // Output what was in the ring buffer, and push incoming into ring buffer
            val out = replaceOutputBuffer(alignedRemaining)
            var bytesProcessed = 0
            while (bytesProcessed < alignedRemaining) {
                val chunk = kotlin.math.min(alignedRemaining - bytesProcessed, ring.remaining())
                if (chunk > 0) {
                    val ringLimit = ring.limit()
                    ring.limit(ring.position() + chunk)
                    out.put(ring)
                    ring.limit(ringLimit)

                    val inLimit = inputBuffer.limit()
                    inputBuffer.limit(inputBuffer.position() + chunk)
                    ring.compact()
                    ring.put(inputBuffer)
                    ring.flip()
                    inputBuffer.limit(inLimit)

                    bytesProcessed += chunk
                } else {
                    break
                }
            }
            out.flip()
        } else if (targetDelayMs < 0L) {
            // Negative delay: discard initial lead audio aligned to bytesPerFrame up to targetDelayMs
            val format = inputAudioFormat
            val bytesPerMs = if (format.sampleRate > 0 && format.bytesPerFrame > 0) (format.sampleRate.toLong() * format.bytesPerFrame) / 1000L else 0L
            val totalDiscardTarget = (-targetDelayMs) * bytesPerMs
            val totalAlignedDiscard = totalDiscardTarget - (totalDiscardTarget % bpf)
            val neededDiscard = (totalAlignedDiscard - bytesDiscardedSoFar).coerceAtLeast(0L)

            val discardNow = kotlin.math.min(neededDiscard, alignedRemaining.toLong()).toInt()
            if (discardNow > 0) {
                inputBuffer.position(inputBuffer.position() + discardNow)
                bytesDiscardedSoFar += discardNow
            }
            val afterDiscard = inputBuffer.remaining()
            val alignedAfter = afterDiscard - (afterDiscard % bpf)
            if (alignedAfter > 0) {
                val out = replaceOutputBuffer(alignedAfter)
                val origLimit = inputBuffer.limit()
                val targetEnd = inputBuffer.position() + alignedAfter
                inputBuffer.limit(targetEnd)

                // Smooth micro fade-in (64 frames = ~1.3ms) to eliminate DC offset pop after sample truncation
                if (discardNow > 0 && bpf == 4 && inputAudioFormat.encoding == androidx.media3.common.C.ENCODING_PCM_16BIT) {
                    val fadeFrames = kotlin.math.min(64, alignedAfter / bpf)
                    for (i in 0 until fadeFrames) {
                        val factor = i.toFloat() / fadeFrames
                        val leftSample = (inputBuffer.short * factor).toInt().toShort()
                        val rightSample = (inputBuffer.short * factor).toInt().toShort()
                        out.putShort(leftSample)
                        out.putShort(rightSample)
                    }
                    if (inputBuffer.hasRemaining()) {
                        out.put(inputBuffer)
                    }
                } else {
                    out.put(inputBuffer)
                }

                inputBuffer.limit(origLimit)
                out.flip()
            }
        } else {
            val out = replaceOutputBuffer(alignedRemaining)
            val origLimit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + alignedRemaining)
            out.put(inputBuffer)
            inputBuffer.limit(origLimit)
            out.flip()
        }
    }
}

private class DelayedTextRenderer(
    private val delegate: androidx.media3.exoplayer.Renderer,
    private val getDelayMs: () -> Long,
) : androidx.media3.exoplayer.Renderer {

    private fun getOffsetUs(): Long = getDelayMs() * 1000L

    override fun getName(): String = delegate.name
    override fun getTrackType(): Int = delegate.trackType
    override fun getCapabilities(): androidx.media3.exoplayer.RendererCapabilities = delegate.capabilities
    override fun init(index: Int, playerId: androidx.media3.exoplayer.analytics.PlayerId, clock: androidx.media3.common.util.Clock) {
        delegate.init(index, playerId, clock)
    }
    override fun getMediaClock(): androidx.media3.exoplayer.MediaClock? = delegate.mediaClock
    override fun getState(): Int = delegate.state
    override fun enable(
        configuration: androidx.media3.exoplayer.RendererConfiguration,
        formats: Array<androidx.media3.common.Format>,
        stream: androidx.media3.exoplayer.source.SampleStream,
        positionUs: Long,
        joining: Boolean,
        mayRenderStartOfStream: Boolean,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: androidx.media3.exoplayer.source.MediaSource.MediaPeriodId,
    ) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        val adjustedStart = (startPositionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.enable(configuration, formats, stream, adjustedPos, joining, mayRenderStartOfStream, adjustedStart, offsetUs, mediaPeriodId)
    }
    override fun start() { delegate.start() }
    override fun replaceStream(
        formats: Array<androidx.media3.common.Format>,
        stream: androidx.media3.exoplayer.source.SampleStream,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: androidx.media3.exoplayer.source.MediaSource.MediaPeriodId,
    ) {
        val adjustedStart = (startPositionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.replaceStream(formats, stream, adjustedStart, offsetUs, mediaPeriodId)
    }
    override fun getStream(): androidx.media3.exoplayer.source.SampleStream? = delegate.stream
    override fun hasReadStreamToEnd(): Boolean = delegate.hasReadStreamToEnd()
    override fun getReadingPositionUs(): Long = delegate.readingPositionUs
    override fun setCurrentStreamFinal() { delegate.setCurrentStreamFinal() }
    override fun isCurrentStreamFinal(): Boolean = delegate.isCurrentStreamFinal()
    override fun maybeThrowStreamError() { delegate.maybeThrowStreamError() }
    override fun resetPosition(positionUs: Long) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.resetPosition(adjustedPos)
    }
    override fun setPlaybackSpeed(currentPlaybackSpeed: Float, targetPlaybackSpeed: Float) {
        delegate.setPlaybackSpeed(currentPlaybackSpeed, targetPlaybackSpeed)
    }
    override fun enableMayRenderStartOfStream() { delegate.enableMayRenderStartOfStream() }
    override fun setTimeline(timeline: androidx.media3.common.Timeline) { delegate.setTimeline(timeline) }
    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.render(adjustedPos, elapsedRealtimeUs)
    }
    override fun isReady(): Boolean = delegate.isReady
    override fun isEnded(): Boolean = delegate.isEnded
    override fun stop() { delegate.stop() }
    override fun disable() { delegate.disable() }
    override fun reset() { delegate.reset() }
    override fun release() { delegate.release() }
    override fun handleMessage(messageType: Int, message: Any?) {
        delegate.handleMessage(messageType, message)
    }
}


