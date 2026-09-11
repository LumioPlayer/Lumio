package org.lumio.media.playback.libvlc

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import android.view.TextureView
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
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.core.model.playback.PlaybackError
import org.lumio.core.model.playback.TrackInfo
import org.lumio.core.model.playback.TrackType
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.RepeatMode
import org.lumio.media.playback.api.TracksState
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IMedia
import org.videolan.libvlc.util.VLCVideoLayout
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "LibVLCPlaybackEngine"
private const val POSITION_TICK_MS = 250L
private const val SEEK_STALL_WATCHDOG_TIMEOUT_MS = 2500L

/**
 * LibVLC-based [PlaybackEngine] implementation.
 *
 * Utilizes VideoLAN's modular native core (libvlc) with AMediaCodec NDK decoding
 * and automatic libavcodec software fallback. Designed as an alternative / secondary
 * engine in Lumio to provide robust playback and seeking for complex MKV / HEVC streams.
 */
@Singleton
class LibVLCPlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
) : PlaybackEngine {

    private val scope = CoroutineScope(mainDispatcher + Job())
    private var positionTickerJob: Job? = null
    private var seekWatchdogJob: Job? = null
    private var postSeekSamplerJob: Job? = null

    @Volatile
    private var isSeeking = false
    private var lastSeekTimestamp = 0L
    private var targetSeekPositionMs = -1L

    @Volatile
    private var currentVideoOutput: Any? = null

    // LibVLC instance and MediaPlayer
    private var libVLC: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null

    // Observable streams conforming to ADR-004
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

    private val _currentMedia = MutableStateFlow<MediaItem?>(null)
    override val currentMedia: StateFlow<MediaItem?> = _currentMedia.asStateFlow()

    private val _queue = MutableStateFlow<List<MediaItem>>(emptyList())
    override val queue: StateFlow<List<MediaItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    override val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _isRepeatOneEnabled = MutableStateFlow(false)
    override val isRepeatOneEnabled: StateFlow<Boolean> = _isRepeatOneEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    override val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _audioSessionId = MutableStateFlow(0)
    override val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _decoderPriority = MutableStateFlow(DecoderPriority.AUTO)
    override val decoderPriority: StateFlow<DecoderPriority> = _decoderPriority.asStateFlow()

    private val _videoDimensions = MutableStateFlow(Triple(0, 0, 0))
    override val videoDimensions: StateFlow<Triple<Int, Int, Int>> = _videoDimensions.asStateFlow()

    override val activeEngineType: StateFlow<org.lumio.core.model.playback.EnginePreference> =
        MutableStateFlow(org.lumio.core.model.playback.EnginePreference.LIBVLC).asStateFlow()

    private val eventListener = MediaPlayer.EventListener { event ->
        when (event.type) {
            MediaPlayer.Event.Opening -> {
                LumioLog.i(TAG, "VLC_EVENT: Opening")
                _state.value = PlaybackState.Buffering
            }
            MediaPlayer.Event.Buffering -> {
                val percent = event.buffering
                if (percent < 100f && !(mediaPlayer?.isPlaying ?: false)) {
                    _state.value = PlaybackState.Buffering
                }
            }
            MediaPlayer.Event.Playing -> {
                LumioLog.i(TAG, "VLC_EVENT: Playing")
                isSeeking = false
                cancelSeekStallWatchdog()
                _state.value = PlaybackState.Ready(isPlaying = true)
                updateTracks()
                updateVideoDimensions()
            }
            MediaPlayer.Event.Paused -> {
                LumioLog.i(TAG, "VLC_EVENT: Paused")
                _state.value = PlaybackState.Ready(isPlaying = false)
            }
            MediaPlayer.Event.Stopped -> {
                LumioLog.i(TAG, "VLC_EVENT: Stopped")
                _state.value = PlaybackState.Idle
            }
            MediaPlayer.Event.EndReached -> {
                LumioLog.i(TAG, "VLC_EVENT: EndReached")
                _state.value = PlaybackState.Ended
                handlePlaybackEnded()
            }
            MediaPlayer.Event.EncounteredError -> {
                LumioLog.e(TAG, "VLC_EVENT: EncounteredError")
                val error = PlaybackError.DecoderFailure(
                    decoderName = "LibVLC",
                    isHardware = _decoderPriority.value != DecoderPriority.FORCE_SOFTWARE,
                )
                _state.value = PlaybackState.Error(error)
                scope.launch { _errors.emit(error) }
            }
            MediaPlayer.Event.Vout -> {
                LumioLog.i(TAG, "VLC_EVENT: Vout count=${event.voutCount}")
                updateVideoDimensions()
            }
            MediaPlayer.Event.TimeChanged -> {
                val curTimeMs = event.timeChanged
                if (!isSeeking && curTimeMs >= 0L) {
                    _position.value = curTimeMs.milliseconds
                }
            }
            MediaPlayer.Event.LengthChanged -> {
                val lengthMs = event.lengthChanged
                if (lengthMs > 0L) {
                    _duration.value = lengthMs.milliseconds
                }
            }
        }
    }

    private fun getOrCreatePlayer(): MediaPlayer {
        mediaPlayer?.let { return it }

        val options = arrayListOf(
            "--no-drop-late-frames",
            "--no-skip-frames",
            "--network-caching=1000",
            "--sout-keep",
            "-vv",
        )

        when (_decoderPriority.value) {
            DecoderPriority.AUTO -> options.add("--avcodec-hw=any")
            DecoderPriority.FORCE_HARDWARE -> options.add("--avcodec-hw=mediacodec")
            DecoderPriority.FORCE_SOFTWARE -> options.add("--avcodec-hw=none")
        }

        val vlc = LibVLC(context, options)
        libVLC = vlc
        val player = MediaPlayer(vlc).apply {
            setEventListener(eventListener)
        }
        mediaPlayer = player

        // Reattach video output if one was registered
        currentVideoOutput?.let { attachVideoOutput(it) }

        startPositionTicker()
        return player
    }

    override suspend fun load(uri: String, startPosition: Duration) {
        val item = MediaItem(
            id = uri.hashCode().toString(),
            uri = uri,
            title = uri.substringAfterLast('/'),
            durationMs = 0L,
        )
        load(item, listOf(item), startPosition)
    }

    override suspend fun load(
        item: MediaItem,
        queue: List<MediaItem>,
        startPosition: Duration,
    ) {
        LumioLog.i(TAG, "LOAD: uri=${item.uri}, startPosition=${startPosition.inWholeMilliseconds}ms")
        _currentMedia.value = item
        _queue.value = queue
        _currentIndex.value = queue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)

        val player = getOrCreatePlayer()
        player.stop()

        val parsedUri = Uri.parse(item.uri)
        val vlc = libVLC ?: LibVLC(context, emptyList<String>()).also { libVLC = it }

        val media = when {
            parsedUri.scheme == "content" -> {
                val pfd = context.contentResolver.openFileDescriptor(parsedUri, "r")
                if (pfd != null) {
                    Media(vlc, pfd.fileDescriptor)
                } else {
                    Media(vlc, parsedUri)
                }
            }
            parsedUri.scheme == "file" -> {
                val path = parsedUri.path ?: parsedUri.toString().removePrefix("file://")
                Media(vlc, path)
            }
            parsedUri.scheme.isNullOrEmpty() -> {
                Media(vlc, item.uri)
            }
            else -> {
                Media(vlc, parsedUri)
            }
        }

        // Configure hardware acceleration based on DecoderPriority
        when (_decoderPriority.value) {
            DecoderPriority.AUTO -> media.setHWDecoderEnabled(true, false)
            DecoderPriority.FORCE_HARDWARE -> media.setHWDecoderEnabled(true, true)
            DecoderPriority.FORCE_SOFTWARE -> media.setHWDecoderEnabled(false, false)
        }

        player.media = media
        media.release()

        val startPosMs = startPosition.inWholeMilliseconds
        if (startPosMs > 0L) {
            player.time = startPosMs
            _position.value = startPosition
        }

        player.play()
    }

    override fun play() {
        mediaPlayer?.play()
    }

    override fun pause() {
        mediaPlayer?.pause()
    }

    override fun seekTo(position: Duration) {
        val player = mediaPlayer ?: return
        val posMs = position.inWholeMilliseconds.coerceAtLeast(0L)
        val durationMs = _duration.value.inWholeMilliseconds
        val seekPos = if (durationMs > 0L) posMs.coerceAtMost(durationMs) else posMs

        isSeeking = true
        lastSeekTimestamp = System.currentTimeMillis()
        targetSeekPositionMs = seekPos
        _position.value = seekPos.milliseconds

        LumioLog.i(
            TAG,
            "SEEK_REQUEST: requestedPositionMs=$posMs, playerTimeMs=${player.time}, durationMs=$durationMs",
        )

        player.time = seekPos
        armSeekStallWatchdog(seekPos)
        startPostSeekSampler(lastSeekTimestamp)
    }

    private fun armSeekStallWatchdog(anchorPosMs: Long) {
        seekWatchdogJob?.cancel()
        seekWatchdogJob = scope.launch(mainDispatcher) {
            delay(SEEK_STALL_WATCHDOG_TIMEOUT_MS)
            val p = mediaPlayer
            if (isSeeking && p != null && !p.isPlaying) {
                LumioLog.w(TAG, "SEEK_STALL_WATCHDOG_FIRED: LibVLC stall detected at ${anchorPosMs}ms")
                isSeeking = false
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
                val p = mediaPlayer ?: break
                LumioLog.i(
                    TAG,
                    "POST_SEEK_STATE: elapsedSinceSeekMs=$elapsed, timeMs=${p.time}, " +
                        "lengthMs=${p.length}, isPlaying=${p.isPlaying}",
                )
                delay(300L)
            }
        }
    }

    override fun playNext() {
        val q = _queue.value
        val cur = _currentIndex.value
        if (cur + 1 < q.size) {
            playQueueIndex(cur + 1)
        }
    }

    override fun playPrevious() {
        val cur = _currentIndex.value
        if (cur > 0) {
            playQueueIndex(cur - 1)
        }
    }

    override fun toggleShuffle() {
        _isShuffleEnabled.value = !_isShuffleEnabled.value
    }

    override fun toggleRepeat() {
        _repeatMode.value = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _isRepeatOneEnabled.value = (_repeatMode.value == RepeatMode.ONE)
    }

    override fun playQueueIndex(index: Int) {
        val q = _queue.value
        if (index in q.indices) {
            val item = q[index]
            scope.launch {
                load(item, q, Duration.ZERO)
            }
        }
    }

    override fun stop() {
        cancelSeekStallWatchdog()
        postSeekSamplerJob?.cancel()
        postSeekSamplerJob = null
        mediaPlayer?.stop()
        _state.value = PlaybackState.Idle
        _currentMedia.value = null
    }

    override fun setSpeed(speed: Float) {
        mediaPlayer?.setRate(speed)
    }

    override fun setDecoderPriority(priority: DecoderPriority) {
        if (_decoderPriority.value == priority) return
        _decoderPriority.value = priority
        val curTimeMs = mediaPlayer?.time ?: 0L
        val item = _currentMedia.value
        val q = _queue.value

        if (item != null) {
            scope.launch {
                load(item, q, curTimeMs.milliseconds)
            }
        }
    }

    override fun selectAudioTrack(trackId: String) {
        val id = trackId.toIntOrNull() ?: return
        mediaPlayer?.setAudioTrack(id)
        _tracks.value = _tracks.value.copy(selectedAudioTrackId = trackId)
    }

    override fun selectSubtitleTrack(trackId: String?) {
        if (trackId == null) {
            mediaPlayer?.setSpuTrack(-1)
            _tracks.value = _tracks.value.copy(selectedSubtitleTrackId = null)
        } else {
            val id = trackId.toIntOrNull() ?: return
            mediaPlayer?.setSpuTrack(id)
            _tracks.value = _tracks.value.copy(selectedSubtitleTrackId = trackId)
        }
    }

    override fun addExternalSubtitle(uriString: String, label: String) {
        val player = mediaPlayer ?: return
        val parsedUri = Uri.parse(uriString)
        player.addSlave(IMedia.Slave.Type.Subtitle, parsedUri, true)
        updateTracks()
    }

    override fun setSubtitleDelay(delayMs: Long) {
        // LibVLC takes microsecond offset
        mediaPlayer?.setSpuDelay(delayMs * 1000L)
    }

    override fun setAudioDelay(delayMs: Long) {
        // LibVLC takes microsecond offset
        mediaPlayer?.setAudioDelay(delayMs * 1000L)
    }

    override fun attachVideoOutput(output: Any) {
        currentVideoOutput = output
        val player = mediaPlayer ?: return
        when (output) {
            is VLCVideoLayout -> {
                player.attachViews(output, null, true, false)
            }
            is SurfaceView -> {
                player.vlcVout.setVideoView(output)
                player.vlcVout.attachViews()
            }
            is TextureView -> {
                player.vlcVout.setVideoView(output)
                player.vlcVout.attachViews()
            }
            else -> {
                // If output is a compound container like PlayerView, extract its SurfaceView
                val surfaceView = try {
                    output::class.java.getMethod("getVideoSurfaceView").invoke(output) as? SurfaceView
                } catch (_: Exception) {
                    null
                }
                if (surfaceView != null) {
                    player.vlcVout.setVideoView(surfaceView)
                    player.vlcVout.attachViews()
                }
            }
        }
    }

    override fun detachVideoOutput() {
        mediaPlayer?.detachViews()
        currentVideoOutput = null
    }

    override fun release() {
        LumioLog.i(TAG, "PLAYER_RELEASED")
        stopPositionTicker()
        cancelSeekStallWatchdog()
        postSeekSamplerJob?.cancel()
        postSeekSamplerJob = null

        mediaPlayer?.let { player ->
            player.setEventListener(null)
            player.stop()
            player.detachViews()
            player.release()
        }
        mediaPlayer = null

        libVLC?.release()
        libVLC = null

        _state.value = PlaybackState.Idle
    }

    private fun handlePlaybackEnded() {
        when (_repeatMode.value) {
            RepeatMode.ONE -> {
                mediaPlayer?.time = 0L
                mediaPlayer?.play()
            }
            RepeatMode.ALL -> {
                val q = _queue.value
                val cur = _currentIndex.value
                if (cur + 1 < q.size) {
                    playNext()
                } else if (q.isNotEmpty()) {
                    playQueueIndex(0)
                }
            }
            RepeatMode.OFF -> {
                val q = _queue.value
                val cur = _currentIndex.value
                if (cur + 1 < q.size) {
                    playNext()
                }
            }
        }
    }

    private fun updateTracks() {
        val player = mediaPlayer ?: return

        val audioDesc = player.audioTracks
        val audioTracks = audioDesc?.map { desc ->
            TrackInfo(
                id = desc.id.toString(),
                type = TrackType.AUDIO,
                label = desc.name ?: "Audio ${desc.id}",
                language = desc.name,
                channels = 2,
                sampleRate = 48000,
                bitrate = 0L,
                isDefault = false,
            )
        } ?: emptyList()

        val spuDesc = player.spuTracks
        val subtitleTracks = spuDesc?.filter { it.id != -1 }?.map { desc ->
            TrackInfo(
                id = desc.id.toString(),
                type = TrackType.SUBTITLE,
                label = desc.name ?: "Subtitle ${desc.id}",
                language = desc.name,
                isDefault = false,
            )
        } ?: emptyList()

        val selectedAudio = player.audioTrack.takeIf { it != -1 }?.toString()
        val selectedSpu = player.spuTrack.takeIf { it != -1 }?.toString()

        _tracks.value = TracksState(
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            selectedAudioTrackId = selectedAudio,
            selectedSubtitleTrackId = selectedSpu,
        )
    }

    private fun updateVideoDimensions() {
        val track = mediaPlayer?.currentVideoTrack ?: return
        _videoDimensions.value = Triple(track.width, track.height, track.orientation)
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && !isSeeking) {
                    val curTime = player.time
                    if (curTime >= 0L) {
                        _position.value = curTime.milliseconds
                    }
                    val length = player.length
                    if (length > 0L) {
                        _duration.value = length.milliseconds
                        _bufferedPosition.value = length.milliseconds
                    }
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }
}
