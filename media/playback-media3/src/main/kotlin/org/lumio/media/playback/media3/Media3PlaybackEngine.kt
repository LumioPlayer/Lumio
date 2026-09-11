package org.lumio.media.playback.media3

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import org.lumio.media.playback.media3.service.LumioPlaybackService
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MimeTypes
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
import org.lumio.media.playback.api.MediaSessionHolder
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "Media3PlaybackEngine"
private const val POSITION_TICK_MS = 250L
private const val SEEK_STALL_WATCHDOG_TIMEOUT_MS = 2500L
private const val SPURIOUS_ZERO_SEEK_THRESHOLD_MS = 1500L

@OptIn(UnstableApi::class)
class Media3PlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO,
) : PlaybackEngine, MediaSessionHolder {

    private val scope = CoroutineScope(mainDispatcher + Job())
    private var positionTickerJob: Job? = null
    private var seekWatchdogJob: Job? = null
    private var postSeekSamplerJob: Job? = null
    @Volatile
    private var isSeeking = false
    private var lastSeekTimestamp = 0L
    private var lastPlayPreviousTimestamp = 0L
    private var targetSeekPositionMs: Long = C.TIME_UNSET
    private var lastKnownValidPositionMs: Long = 0L

    private val trackSelector = DefaultTrackSelector(context)

    @Volatile
    private var _player: ExoPlayer? = null

    @Volatile
    private var _mediaSession: androidx.media3.session.MediaSession? = null

    @Volatile
    private var currentVideoOutput: Any? = null

    private val _decoderPriority = MutableStateFlow(org.lumio.core.model.playback.DecoderPriority.AUTO)
    override val decoderPriority: StateFlow<org.lumio.core.model.playback.DecoderPriority> = _decoderPriority.asStateFlow()

    private val _videoDimensions = MutableStateFlow(Triple(0, 0, 0))
    override val videoDimensions: StateFlow<Triple<Int, Int, Int>> = _videoDimensions.asStateFlow()

    override val mediaSession: androidx.media3.session.MediaSession?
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
        val defaultSelector = androidx.media3.exoplayer.mediacodec.MediaCodecSelector.DEFAULT
        return androidx.media3.exoplayer.mediacodec.MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val decoders = defaultSelector.getDecoderInfos(mimeType, requiresSecureDecoder, requiresTunnelingDecoder)
            when (priority) {
                org.lumio.core.model.playback.DecoderPriority.AUTO -> decoders
                org.lumio.core.model.playback.DecoderPriority.FORCE_HARDWARE -> {
                    val hw = decoders.filter { it.hardwareAccelerated }
                    if (hw.isNotEmpty()) hw else decoders
                }
                org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE -> {
                    val sw = decoders.filter { it.softwareOnly || !it.hardwareAccelerated }
                    if (sw.isNotEmpty()) sw else decoders
                }
            }
        }
    }

    private fun createPlayer(): ExoPlayer {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)
            .setAllowedVideoJoiningTimeMs(4000L)
            .setMediaCodecSelector(createMediaCodecSelector(_decoderPriority.value))

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 1_000,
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
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context, extractorsFactory)

        val exo = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekParameters(SeekParameters.DEFAULT)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(analyticsListener)
            }
        _audioSessionId.value = exo.audioSessionId

        LumioLog.i(
            TAG,
            "PLAYER_CREATED: identity=${System.identityHashCode(exo)}, decoderPriority=${_decoderPriority.value}, seekParameters=CLOSEST_SYNC"
        )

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

            val sessionPlayer = object : ForwardingPlayer(exo) {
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
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to initialize MediaSession: ${e.message}")
        }

        return exo
    }

    private fun ensurePlaybackServiceStarted() {
        try {
            val serviceIntent = Intent(context, LumioPlaybackService::class.java)
            context.startService(serviceIntent)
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

    private fun logThrowableChain(tagPrefix: String, throwable: Throwable) {
        var current: Throwable? = throwable
        var depth = 0
        while (current != null) {
            LumioLog.e(TAG, "$tagPrefix cause[$depth]: ${current.javaClass.name} - ${current.message}")
            current = current.cause
            depth++
        }
    }

    private fun logMediaItemState(prefix: String) {
        val p = _player ?: return
        val item = p.currentMediaItem
        val uri = item?.localConfiguration?.uri?.toString() ?: _currentMedia.value?.uri ?: "unknown"
        val dur = p.duration
        val pos = p.currentPosition
        val seekable = p.isCurrentMediaItemSeekable
        val state = p.playbackState
        val playing = p.isPlaying
        val stateName = when (state) {
            Player.STATE_IDLE -> "IDLE"
            Player.STATE_BUFFERING -> "BUFFERING"
            Player.STATE_READY -> "READY"
            Player.STATE_ENDED -> "ENDED"
            else -> "UNKNOWN($state)"
        }
        val tracks = p.currentTracks
        val trackSummary = buildString {
            append("groups=${tracks.groups.size} [")
            for (group in tracks.groups) {
                val typeName = when (group.type) {
                    C.TRACK_TYPE_VIDEO -> "VIDEO"
                    C.TRACK_TYPE_AUDIO -> "AUDIO"
                    C.TRACK_TYPE_TEXT -> "TEXT"
                    else -> "OTHER"
                }
                append("$typeName(${group.length}), ")
            }
            append("]")
        }
        LumioLog.i(
            TAG,
            "$prefix -> uri=$uri, title=${_currentMedia.value?.title}, duration=${dur}ms, " +
                "currentPosition=${pos}ms, isSeekable=$seekable, playbackState=$stateName, isPlaying=$playing, tracks=$trackSummary"
        )
    }

    private val analyticsListener = object : androidx.media3.exoplayer.analytics.AnalyticsListener {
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
            val isHw = !decoderName.startsWith("c2.android.") && !decoderName.startsWith("OMX.google.")
            LumioLog.i(
                TAG,
                "DECODER_INITIALIZED: video decoder=$decoderName (isHardware=$isHw) in ${initializationDurationMs}ms at pos=${eventTime.currentPlaybackPositionMs}ms"
            )
        }

        override fun onAudioDecoderInitialized(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            decoderName: String,
            initializedTimestampMs: Long,
            initializationDurationMs: Long,
        ) {
            LumioLog.i(
                TAG,
                "DECODER_INITIALIZED: audio decoder=$decoderName in ${initializationDurationMs}ms at pos=${eventTime.currentPlaybackPositionMs}ms"
            )
        }

        override fun onVideoCodecError(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            videoCodecError: Exception,
        ) {
            LumioLog.e(
                TAG,
                "DECODER_ERROR [VideoCodecError]: ${videoCodecError.message}",
                videoCodecError
            )
            logThrowableChain("DECODER_ERROR", videoCodecError)
        }

        override fun onAudioCodecError(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            audioCodecError: Exception,
        ) {
            LumioLog.e(
                TAG,
                "DECODER_ERROR [AudioCodecError]: ${audioCodecError.message}",
                audioCodecError
            )
            logThrowableChain("DECODER_ERROR", audioCodecError)
        }

        override fun onRenderedFirstFrame(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            output: Any,
            renderTimeMs: Long,
        ) {
            cancelSeekStallWatchdog()
            isSeeking = false
            targetSeekPositionMs = C.TIME_UNSET
            val elapsedSinceSeek = if (lastSeekTimestamp > 0L) System.currentTimeMillis() - lastSeekTimestamp else -1L
            LumioLog.i(
                TAG,
                "RENDERER_FIRST_FRAME: frameTimestamp=${eventTime.currentPlaybackPositionMs}ms, " +
                    "elapsedSinceSeek=${elapsedSinceSeek}ms, output=${output.javaClass.simpleName}"
            )
        }

        override fun onDroppedVideoFrames(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            droppedFrames: Int,
            elapsedMs: Long,
        ) {
            LumioLog.w(
                TAG,
                "RENDERER_DROPPED_FRAMES: dropped=$droppedFrames in ${elapsedMs}ms at pos=${eventTime.currentPlaybackPositionMs}ms"
            )
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val stateName = when (playbackState) {
                Player.STATE_IDLE -> "IDLE"
                Player.STATE_BUFFERING -> "BUFFERING"
                Player.STATE_READY -> "READY"
                Player.STATE_ENDED -> "ENDED"
                else -> "UNKNOWN($playbackState)"
            }
            LumioLog.i(
                TAG,
                "PLAYER_STATE: state=$stateName, currentPosition=${player.currentPosition}ms, " +
                    "bufferedPosition=${player.bufferedPosition}ms, isPlaying=${player.isPlaying}"
            )
            updatePlaybackState()
            logMediaItemState("PLAYBACK_STATE_CHANGED(state=$playbackState)")
            if (playbackState == Player.STATE_READY) {
                cancelSeekStallWatchdog()
                isSeeking = false
            } else if (playbackState == Player.STATE_ENDED) {
                if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                    seekTo(Duration.ZERO)
                    play()
                } else {
                    playNext()
                }
            }
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            updatePlaybackState()
            logMediaItemState("TIMELINE_CHANGED(reason=$reason)")
        }

        override fun onMediaItemTransition(mediaItem: ExoMediaItem?, reason: Int) {
            logMediaItemState("MEDIA_ITEM_CHANGED(reason=$reason)")
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            val oldPosMs = oldPosition.positionMs.coerceAtLeast(0L)
            val newPosMs = newPosition.positionMs.coerceAtLeast(0L)

            LumioLog.i(
                TAG,
                "SEEK_DISCONTINUITY: oldPosition=${oldPosMs}ms, newPosition=${newPosMs}ms, reason=$reason"
            )

            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                val target = targetSeekPositionMs
                if (newPosMs == 0L && target > SPURIOUS_ZERO_SEEK_THRESHOLD_MS) {
                    LumioLog.w(
                        TAG,
                        "SPURIOUS_ZERO_SEEK: Demuxer returned 0ms for target=${target}ms. Intercepting!"
                    )
                    _position.value = target.milliseconds
                    scope.launch(mainDispatcher) {
                        recoverFromBrokenSeek(target)
                    }
                    return
                }
                isSeeking = false
                targetSeekPositionMs = C.TIME_UNSET
                startPostSeekSampler(System.currentTimeMillis())
            }

            if (newPosMs > 0L) {
                lastKnownValidPositionMs = newPosMs
            }
            _position.value = newPosMs.milliseconds
            updatePlaybackState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            LumioLog.i(TAG, "PLAYER_PLAY_WHEN_READY: isPlaying=$isPlaying, playWhenReady=${player.playWhenReady}")
            updatePlaybackState()
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTracks(tracks)
            logMediaItemState("TRACKS_CHANGED")
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            _videoDimensions.value = Triple(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)
            LumioLog.i(TAG, "VIDEO_SIZE_CHANGED: ${videoSize.width}x${videoSize.height}, rotation=${videoSize.unappliedRotationDegrees}")
        }

        override fun onPlayerError(error: PlaybackException) {
            LumioLog.e(
                TAG,
                "PLAYER_ERROR: errorCode=${error.errorCode}, errorCodeName=${error.errorCodeName}, message=${error.message}",
                error
            )
            logThrowableChain("PLAYER_ERROR", error)

            cancelSeekStallWatchdog()

            val isRendererErr = error is androidx.media3.exoplayer.ExoPlaybackException &&
                error.type == androidx.media3.exoplayer.ExoPlaybackException.TYPE_RENDERER
            if (isRendererErr) {
                val rendererException = (error as androidx.media3.exoplayer.ExoPlaybackException).rendererException
                LumioLog.e(TAG, "RENDERER_ERROR: ${rendererException.message}", rendererException)
                logThrowableChain("RENDERER_ERROR", rendererException)
            }

            if (isRendererErr || error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED
            ) {
                handleDecoderFailure(error)
                return
            }

            val domainError = mapExoPlayerError(error)
            _state.value = PlaybackState.Error(domainError)
            scope.launch {
                _errors.emit(domainError)
            }
        }
    }

    private fun extractArtworkBytes(uriString: String): ByteArray? {
        if (uriString.isBlank()) return null

        val retriever = MediaMetadataRetriever()
        try {
            if (uriString.startsWith("content://")) {
                retriever.setDataSource(context, android.net.Uri.parse(uriString))
            } else {
                val path = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                retriever.setDataSource(path)
            }
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty()) {
                return embedded
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uriString.startsWith("content://")) {
            try {
                val uri = android.net.Uri.parse(uriString)
                val bitmap = context.contentResolver.loadThumbnail(uri, android.util.Size(512, 512), null)
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                val bytes = stream.toByteArray()
                if (bytes.isNotEmpty()) return bytes
            } catch (_: Exception) {}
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
                            return imgFile.readBytes()
                        }
                    }
                }
            } catch (_: Exception) {}
        }

        return null
    }

    override suspend fun load(uri: String, startPosition: Duration) = kotlinx.coroutines.withContext(mainDispatcher) {
        _state.value = PlaybackState.Buffering
        val effectiveUri = if (uri.startsWith("/") && !uri.startsWith("file://")) "file://$uri" else uri
        if (effectiveUri.contains(".mkv", ignoreCase = true)) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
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

        val mediaItem = ExoMediaItem.Builder()
            .setUri(effectiveUri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
        lastKnownValidPositionMs = startPosition.inWholeMilliseconds
        targetSeekPositionMs = C.TIME_UNSET

        LumioLog.i(TAG, "MEDIA_ITEM_SET: uri=$effectiveUri, startPosition=${startPosition.inWholeMilliseconds}ms")
        player.setMediaItem(mediaItem, startPosition.inWholeMilliseconds)
        LumioLog.i(TAG, "PLAYER_PREPARE")
        player.prepare()
        logMediaItemState("MEDIA_ITEM_LOADED")
    }

    override suspend fun load(
        item: org.lumio.core.model.media.MediaItem,
        queue: List<org.lumio.core.model.media.MediaItem>,
        startPosition: Duration,
    ) = kotlinx.coroutines.withContext(mainDispatcher) {
        _currentMedia.value = item
        _queue.value = queue
        val idx = queue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _currentIndex.value = idx
        _state.value = PlaybackState.Buffering
        if (item.durationMs > 0L) {
            _duration.value = item.durationMs.milliseconds
        }

        val effectiveUri = item.uri.ifBlank { item.path }
        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(item.title)
            .setDisplayTitle(item.title)
            .setArtist(item.artist?.ifBlank { null } ?: "Lumio")
        if (!item.album.isNullOrBlank()) metadataBuilder.setAlbumTitle(item.album)

        val artBytes = withContext(ioDispatcher) {
            extractArtworkBytes(effectiveUri)
        }
        if (artBytes != null && artBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(
                artBytes,
                androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }

        val uriToUse = if (effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            effectiveUri
        }

        if (uriToUse.contains(".mkv", ignoreCase = true)) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                org.lumio.media.playback.media3.extractor.FastClusterIndexer.index(
                    context,
                    android.net.Uri.parse(uriToUse)
                )
            }
        }

        val exoMediaItem = ExoMediaItem.Builder()
            .setUri(uriToUse)
            .setMediaMetadata(metadataBuilder.build())
            .build()

        lastKnownValidPositionMs = startPosition.inWholeMilliseconds
        targetSeekPositionMs = C.TIME_UNSET

        LumioLog.i(TAG, "MEDIA_ITEM_SET: uri=$uriToUse, title=${item.title}, startPosition=${startPosition.inWholeMilliseconds}ms")
        player.setMediaItem(exoMediaItem, startPosition.inWholeMilliseconds)
        LumioLog.i(TAG, "PLAYER_PREPARE")
        player.prepare()
        logMediaItemState("MEDIA_ITEM_LOADED")
    }

    override fun play() {
        ensurePlaybackServiceStarted()
        val p = _player
        if (p != null) {
            if (p.playbackState == Player.STATE_ENDED) {
                p.seekTo(0L)
                p.prepare()
            }
            p.play()
        }
    }

    override fun pause() {
        player.pause()
    }

    override fun seekTo(position: Duration) {
        val p = player
        val posMs = position.inWholeMilliseconds.coerceAtLeast(0L)
        val beforePos = p.currentPosition
        val dur = p.duration
        val isSeekable = p.isCurrentMediaItemSeekable
        val state = p.playbackState
        val wasPlaying = p.playWhenReady

        LumioLog.i(
            TAG,
            "SEEK_REQUEST\n" +
                "requestedPositionMs=$posMs\n" +
                "currentPositionMs=$beforePos\n" +
                "durationMs=$dur\n" +
                "isCurrentMediaItemSeekable=$isSeekable\n" +
                "playbackState=$state\n" +
                "isPlaying=${p.isPlaying}\n" +
                "currentMediaItemIndex=${p.currentMediaItemIndex}"
        )

        isSeeking = true
        lastSeekTimestamp = System.currentTimeMillis()
        targetSeekPositionMs = posMs
        _position.value = posMs.milliseconds

        if (p.playbackState == Player.STATE_ENDED) {
            p.seekTo(posMs)
            p.prepare()
            if (wasPlaying) {
                p.play()
            }
        } else {
            p.seekTo(posMs)
        }

        LumioLog.i(
            TAG,
            "SEEK_AFTER_CALL\n" +
                "requestedPositionMs=$posMs\n" +
                "currentPositionMs=${p.currentPosition}\n" +
                "durationMs=${p.duration}\n" +
                "playbackState=${p.playbackState}"
        )

        armSeekStallWatchdog(posMs)
    }

    private fun armSeekStallWatchdog(anchorPosMs: Long) {
        seekWatchdogJob?.cancel()
        seekWatchdogJob = scope.launch(mainDispatcher) {
            delay(SEEK_STALL_WATCHDOG_TIMEOUT_MS)
            if (isSeeking && player.playbackState == Player.STATE_BUFFERING) {
                LumioLog.w(TAG, "SEEK_STALL_WATCHDOG_FIRED: Codec frozen at ${anchorPosMs}ms. Initiating recovery.")
                recoverFromStall(anchorPosMs)
            }
        }
    }

    private fun cancelSeekStallWatchdog() {
        seekWatchdogJob?.cancel()
        seekWatchdogJob = null
    }

    private fun startPostSeekSampler(seekStartTimeMs: Long) {
        postSeekSamplerJob?.cancel()
        postSeekSamplerJob = scope.launch(mainDispatcher) {
            val endTime = seekStartTimeMs + 5500L
            while (isActive && System.currentTimeMillis() < endTime) {
                val elapsed = System.currentTimeMillis() - seekStartTimeMs
                val p = _player ?: break
                val stateStr = when (p.playbackState) {
                    Player.STATE_IDLE -> "IDLE"
                    Player.STATE_BUFFERING -> "BUFFERING"
                    Player.STATE_READY -> "READY"
                    Player.STATE_ENDED -> "ENDED"
                    else -> "UNKNOWN(${p.playbackState})"
                }
                LumioLog.i(
                    TAG,
                    "POST_SEEK_STATE: elapsedSinceSeekMs=$elapsed, currentPositionMs=${p.currentPosition}, " +
                        "bufferedPositionMs=${p.bufferedPosition}, playbackState=$stateStr, isPlaying=${p.isPlaying}, isLoading=${p.isLoading}"
                )
                delay(300L)
            }
        }
    }

    private fun recoverFromBrokenSeek(recoveryPosMs: Long) {
        val p = player
        LumioLog.i(TAG, "RECOVER_BROKEN_SEEK: Re-seeking to ${recoveryPosMs}ms using PREVIOUS_SYNC")
        p.setSeekParameters(androidx.media3.exoplayer.SeekParameters.PREVIOUS_SYNC)
        p.seekTo(recoveryPosMs)
    }

    private fun recoverFromStall(anchorPosMs: Long) {
        cancelSeekStallWatchdog()
        isSeeking = false

        if (_decoderPriority.value != org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE) {
            LumioLog.w(TAG, "RECOVER_STALL: Hardware decoder locked up. Falling back to FORCE_SOFTWARE.")
            _decoderPriority.value = org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE
            reinitializePlayerAtPosition(anchorPosMs)
        } else {
            recoverFromBrokenSeek(anchorPosMs)
        }
    }

    private fun handleDecoderFailure(cause: Throwable) {
        val recoveryPos = if (targetSeekPositionMs != C.TIME_UNSET) targetSeekPositionMs else lastKnownValidPositionMs
        LumioLog.e(TAG, "DECODER_FAILURE: Cause=${cause.message}. Auto-recovering at ${recoveryPos}ms with Software Decoder.")

        if (_decoderPriority.value != org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE) {
            _decoderPriority.value = org.lumio.core.model.playback.DecoderPriority.FORCE_SOFTWARE
            reinitializePlayerAtPosition(recoveryPos)
        }
    }

    private fun reinitializePlayerAtPosition(targetPosMs: Long) {
        scope.launch(mainDispatcher) {
            val oldPlayer = _player
            val wasPlaying = oldPlayer?.isPlaying ?: true
            val currentItem = _currentMedia.value
            val currentQueue = _queue.value
            val output = currentVideoOutput

            stopPositionTicker()
            cancelSeekStallWatchdog()
            postSeekSamplerJob?.cancel()
            postSeekSamplerJob = null

            oldPlayer?.removeListener(playerListener)
            oldPlayer?.clearVideoSurface()
            oldPlayer?.release()
            _player = null

            val newPlayer = player
            output?.let { attachVideoOutput(it) }

            if (currentItem != null) {
                load(currentItem, currentQueue, targetPosMs.coerceAtLeast(0L).milliseconds)
                if (wasPlaying) play()
            }
        }
    }

    override fun playNext() {
        val q = _queue.value
        val idx = _currentIndex.value
        if (q.isNotEmpty()) {
            val nextIdx = if (_isShuffleEnabled.value) {
                val available = (0 until q.size).filter { it != idx }
                if (available.isNotEmpty()) available.random() else idx
            } else if (idx < q.lastIndex) {
                idx + 1
            } else if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
                0
            } else {
                return
            }
            playQueueIndex(nextIdx)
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
        if (q.isNotEmpty() && idx > 0) {
            playQueueIndex(idx - 1)
        } else if (q.isNotEmpty() && (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL)) {
            playQueueIndex(q.lastIndex)
        } else {
            seekTo(Duration.ZERO)
        }
    }

    override fun toggleShuffle() {
        val newShuffle = !_isShuffleEnabled.value
        _isShuffleEnabled.value = newShuffle
        player.shuffleModeEnabled = newShuffle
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
            val item = q[index]
            scope.launch {
                load(item, q, Duration.ZERO)
                play()
            }
        }
    }

    override fun stop() {
        cancelSeekStallWatchdog()
        postSeekSamplerJob?.cancel()
        postSeekSamplerJob = null
        player.stop()
        _state.value = PlaybackState.Idle
        _currentMedia.value = null
        try {
            context.stopService(Intent(context, LumioPlaybackService::class.java))
        } catch (e: Exception) {}
    }

    override fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun selectAudioTrack(trackId: String) {
        val tracks = player.currentTracks
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    if (format.id == trackId) {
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
        } else {
            val tracks = player.currentTracks
            for (group in tracks.groups) {
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        if (format.id == trackId) {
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

    override fun addExternalSubtitle(uriString: String, label: String) {
        val currentItem = player.currentMediaItem ?: return
        val mimeType = when {
            uriString.endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
            uriString.endsWith(".ass", ignoreCase = true) || uriString.endsWith(".ssa", ignoreCase = true) -> MimeTypes.TEXT_SSA
            uriString.endsWith(".ttml", ignoreCase = true) || uriString.endsWith(".xml", ignoreCase = true) -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }

        val trackId = "ext_${System.currentTimeMillis()}"
        val subConfig = ExoMediaItem.SubtitleConfiguration.Builder(Uri.parse(uriString))
            .setMimeType(mimeType)
            .setId(trackId)
            .setLabel(label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val existingSubs = currentItem.localConfiguration?.subtitleConfigurations.orEmpty()
        val updatedItem = currentItem.buildUpon()
            .setSubtitleConfigurations(existingSubs + subConfig)
            .build()

        val currentPos = player.currentPosition
        val wasPlaying = player.isPlaying
        player.setMediaItem(updatedItem, currentPos)
        player.prepare()
        if (wasPlaying) {
            player.play()
        }

        val extTrack = TrackInfo(
            id = trackId,
            type = TrackType.SUBTITLE,
            language = "External",
            label = label,
        )
        _tracks.value = _tracks.value.copy(
            subtitleTracks = _tracks.value.subtitleTracks + extTrack,
            selectedSubtitleTrackId = trackId,
        )
    }

    override fun setSubtitleDelay(delayMs: Long) {
        LumioLog.i(TAG, "setSubtitleDelay: ${delayMs}ms")
    }

    override fun setAudioDelay(delayMs: Long) {
        // Audio delay offset handling
    }

    override fun attachVideoOutput(output: Any) {
        currentVideoOutput = output
        when (output) {
            is PlayerView -> {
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

    override fun setDecoderPriority(priority: org.lumio.core.model.playback.DecoderPriority) {
        if (_decoderPriority.value == priority && _player != null) return
        _decoderPriority.value = priority
        val currentPos = _player?.currentPosition?.coerceAtLeast(0L) ?: lastKnownValidPositionMs
        reinitializePlayerAtPosition(currentPos)
    }

    override fun release() {
        LumioLog.i(TAG, "PLAYER_RELEASED")
        stopPositionTicker()
        cancelSeekStallWatchdog()
        postSeekSamplerJob?.cancel()
        postSeekSamplerJob = null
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

        for (group in tracks.groups) {
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "audio_$i"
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
                        val id = format.id ?: "sub_$i"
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
                        val id = format.id ?: "video_$i"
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
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val isBufferingSeek = isSeeking && player.playbackState == Player.STATE_BUFFERING
                val seekTimedOut = now - lastSeekTimestamp > 5000L
                if (!isSeeking || (!isBufferingSeek && (now - lastSeekTimestamp > 2000L)) || seekTimedOut) {
                    isSeeking = false
                    val curPos = player.currentPosition.coerceAtLeast(0L)
                    if (curPos > 0L) {
                        lastKnownValidPositionMs = curPos
                    }
                    _position.value = curPos.milliseconds
                }
                _bufferedPosition.value = player.bufferedPosition.coerceAtLeast(0L).milliseconds
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun mapExoPlayerError(error: PlaybackException): PlaybackError {
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> PlaybackError.FileNotFound
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> PlaybackError.DecoderFailure(
                decoderName = "MediaCodec",
                isHardware = true,
            )
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> PlaybackError.UnsupportedFormat(
                mimeType = null,
                codec = null,
            )
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> PlaybackError.NetworkFailure(
                message = error.message ?: "Network error",
            )
            else -> PlaybackError.Unknown(error.message ?: "Unknown playback failure")
        }
    }
}
