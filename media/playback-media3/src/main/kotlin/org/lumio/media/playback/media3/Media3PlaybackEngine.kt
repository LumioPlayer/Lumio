package org.lumio.media.playback.media3

import android.content.Context
import android.content.Intent
import android.os.Build
import org.lumio.media.playback.media3.service.LumioPlaybackService
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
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
private const val POSITION_TICK_MS = 250L

@OptIn(UnstableApi::class)
class Media3PlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
) : PlaybackEngine {

    private val scope = CoroutineScope(mainDispatcher + Job())
    private var positionTickerJob: Job? = null
    @Volatile
    private var isSeeking = false
    private var lastSeekTimestamp = 0L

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
            .setAllowedVideoJoiningTimeMs(5000L)
            .setMediaCodecSelector(createMediaCodecSelector(_decoderPriority.value))

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 25_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 5_000,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(/* backBufferDurationMs = */ 10_000, /* retainBackBufferFromKeyframe = */ true)
            .build()

        val audioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val extractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(false)
            .setConstantBitrateSeekingAlwaysEnabled(false)
            .setMatroskaExtractorFlags(0)
            .setMp4ExtractorFlags(
                androidx.media3.extractor.mp4.Mp4Extractor.FLAG_READ_SEF_DATA,
            )
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context, extractorsFactory)

        val exo = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(analyticsListener)
            }
        _audioSessionId.value = exo.audioSessionId

        LumioLog.i(
            TAG,
            "PLAYER_CREATED: identity=${System.identityHashCode(exo)}, decoderPriority=${_decoderPriority.value}, seekParameters=EXACT"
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

            val sessionBuilder = androidx.media3.session.MediaSession.Builder(context, exo)
                .setId("LumioMediaSession")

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
            LumioLog.i(
                TAG,
                "RENDERER_FIRST_FRAME: output=${output.javaClass.simpleName} in ${renderTimeMs}ms at pos=${eventTime.currentPlaybackPositionMs}ms"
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
            updatePlaybackState()
            logMediaItemState("PLAYBACK_STATE_CHANGED(state=$playbackState)")
            if (playbackState == Player.STATE_ENDED) {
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
            val posMs = newPosition.positionMs.coerceAtLeast(0L)
            _position.value = posMs.milliseconds
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                isSeeking = false
                LumioLog.i(
                    TAG,
                    "SEEK_DISCONTINUITY_PROCESSED: oldPos=${oldPosition.positionMs}ms, newPos=${newPosition.positionMs}ms, " +
                        "playbackState=${player.playbackState}, isPlaying=${player.isPlaying}"
                )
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
            logMediaItemState("TRACKS_CHANGED")
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            _videoDimensions.value = Triple(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)
            LumioLog.i(TAG, "VIDEO_SIZE_CHANGED: ${videoSize.width}x${videoSize.height}, rotation=${videoSize.unappliedRotationDegrees}")
        }

        override fun onPlayerError(error: PlaybackException) {
            LumioLog.e(
                TAG,
                "PLAYER_ERROR [${error.errorCodeName} / code=${error.errorCode}]: ${error.message}",
                error
            )
            logThrowableChain("PLAYER_ERROR", error)

            val isRendererErr = error is androidx.media3.exoplayer.ExoPlaybackException &&
                error.type == androidx.media3.exoplayer.ExoPlaybackException.TYPE_RENDERER
            if (isRendererErr) {
                val rendererException = (error as androidx.media3.exoplayer.ExoPlaybackException).rendererException
                LumioLog.e(TAG, "RENDERER_ERROR: ${rendererException.message}", rendererException)
                logThrowableChain("RENDERER_ERROR", rendererException)
            }

            val domainError = mapExoPlayerError(error)
            _state.value = PlaybackState.Error(domainError)
            scope.launch {
                _errors.emit(domainError)
            }
        }
    }

    override suspend fun load(uri: String, startPosition: Duration) = kotlinx.coroutines.withContext(mainDispatcher) {
        _state.value = PlaybackState.Buffering
        val effectiveUri = if (uri.startsWith("/") && !uri.startsWith("file://")) "file://$uri" else uri
        val mediaItem = ExoMediaItem.fromUri(effectiveUri)
        player.setMediaItem(mediaItem, startPosition.inWholeMilliseconds)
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
        if (!item.artist.isNullOrBlank()) metadataBuilder.setArtist(item.artist)
        if (!item.album.isNullOrBlank()) metadataBuilder.setAlbumTitle(item.album)
        val artUri = item.uri.ifBlank { item.path }
        if (artUri.isNotBlank()) {
            try {
                metadataBuilder.setArtworkUri(android.net.Uri.parse(artUri))
            } catch (e: Exception) {}
        }

        val uriToUse = if (effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            effectiveUri
        }

        val exoMediaItem = ExoMediaItem.Builder()
            .setUri(uriToUse)
            .setMediaMetadata(metadataBuilder.build())
            .build()

        player.setMediaItem(exoMediaItem, startPosition.inWholeMilliseconds)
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
            "SEEK_REQUEST: requestedPos=${posMs}ms, beforePos=${beforePos}ms, duration=${dur}ms, " +
                "isSeekable=$isSeekable, playbackState=$state, mediaItemIdx=${p.currentMediaItemIndex}"
        )

        isSeeking = true
        lastSeekTimestamp = System.currentTimeMillis()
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
            "SEEK_RESULT: currentPosition=${p.currentPosition}ms, playbackState=${p.playbackState}, " +
                "isPlaying=${p.isPlaying}, playerError=${p.playerError?.errorCodeName ?: "none"}"
        )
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
        if (_position.value.inWholeSeconds > 3) {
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

    override fun setSubtitleDelay(delayMs: Long) {
        // Subtitle delay offset handling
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
        scope.launch(mainDispatcher) {
            val oldPlayer = _player
            if (oldPlayer != null) {
                val currentPos = oldPlayer.currentPosition.coerceAtLeast(0L).milliseconds
                val wasPlaying = oldPlayer.isPlaying
                val currentItem = _currentMedia.value
                val currentQueue = _queue.value
                val audioTrackId = _tracks.value.selectedAudioTrackId
                val subTrackId = _tracks.value.selectedSubtitleTrackId
                val output = currentVideoOutput

                stopPositionTicker()
                oldPlayer.removeListener(playerListener)
                oldPlayer.clearVideoSurface()
                oldPlayer.release()
                _player = null

                val newPlayer = player
                output?.let { attachVideoOutput(it) }

                if (currentItem != null) {
                    load(currentItem, currentQueue, currentPos)
                    if (audioTrackId != null) selectAudioTrack(audioTrackId)
                    if (subTrackId != null) selectSubtitleTrack(subTrackId)
                    if (wasPlaying) play()
                }
            }
        }
    }

    override fun release() {
        LumioLog.i(TAG, "PLAYER_RELEASED")
        stopPositionTicker()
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
                if (!isSeeking || (now - lastSeekTimestamp > 1200L)) {
                    isSeeking = false
                    _position.value = player.currentPosition.coerceAtLeast(0L).milliseconds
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
