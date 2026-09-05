package org.lumio.media.playback.media3

import android.content.Context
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

    private val trackSelector = DefaultTrackSelector(context)

    @Volatile
    private var _player: ExoPlayer? = null

    val player: ExoPlayer
        get() {
            return _player ?: synchronized(this) {
                _player ?: createPlayer().also { _player = it }
            }
        }

    private fun createPlayer(): ExoPlayer {
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 5_000,
            )
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
            .apply {
                addListener(playerListener)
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

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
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

        override fun onPlayerError(error: PlaybackException) {
            LumioLog.e(TAG, "ExoPlayer Error [${error.errorCodeName}]: ${error.message}", error)
            val domainError = mapExoPlayerError(error)
            _state.value = PlaybackState.Error(domainError)
            scope.launch {
                _errors.emit(domainError)
            }
        }
    }

    override suspend fun load(uri: String, startPosition: Duration) {
        scope.launch {
            _state.value = PlaybackState.Buffering
            val mediaItem = ExoMediaItem.fromUri(uri)
            player.setMediaItem(mediaItem, startPosition.inWholeMilliseconds)
            player.prepare()
        }
    }

    override fun play() {
        player.play()
    }

    override fun pause() {
        player.pause()
    }

    override fun seekTo(position: Duration) {
        player.seekTo(position.inWholeMilliseconds)
        _position.value = position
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
        _player?.clearVideoSurface()
    }

    override fun release() {
        stopPositionTicker()
        synchronized(this) {
            _player?.let { p ->
                p.removeListener(playerListener)
                p.release()
            }
            _player = null
        }
        _state.value = PlaybackState.Idle
    }

    private fun updatePlaybackState() {
        val durationMs = player.duration.coerceAtLeast(0L)
        _duration.value = durationMs.milliseconds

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
                _position.value = player.currentPosition.coerceAtLeast(0L).milliseconds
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
