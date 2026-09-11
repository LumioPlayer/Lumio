package org.lumio.player.playback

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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.core.model.playback.EnginePreference
import org.lumio.core.model.playback.PlaybackError
import org.lumio.core.model.playback.TrackInfo
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.MediaSessionHolder
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.RepeatMode
import org.lumio.media.playback.api.TracksState
import org.lumio.media.playback.api.di.LibVlcEngine
import org.lumio.media.playback.api.di.Media3Engine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "DualPlaybackEngine"
private const val SEEK_STALL_FALLBACK_TIMEOUT_MS = 2500L

/**
 * Adaptive Dual-Engine orchestrator (Option B).
 *
 * Intelligently switches between Google Media3 (primary, lightweight, native MediaSession)
 * and VideoLAN LibVLC (resilient MKV/HEVC seek pipeline, software fallback) based on format
 * probing and user preference. Seamlessly falls back from Media3 to LibVLC if MediaCodec
 * hardware freezes on corrupted or complex bitstreams.
 */
@Singleton
class DualPlaybackEngine @Inject constructor(
    @Media3Engine private val media3Engine: PlaybackEngine,
    @LibVlcEngine private val libVlcEngine: PlaybackEngine,
    private val userDataRepository: UserDataRepository,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
) : PlaybackEngine, MediaSessionHolder {

    private val scope = CoroutineScope(mainDispatcher + Job())
    private var stateBridgeJob: Job? = null
    private var fallbackWatchdogJob: Job? = null

    @Volatile
    private var activeEngine: PlaybackEngine = media3Engine

    @Volatile
    private var currentVideoOutput: Any? = null

    private var currentPreference: EnginePreference = EnginePreference.AUTO

    // Exposed StateFlows conforming to ADR-004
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

    private val _activeEngineType = MutableStateFlow(EnginePreference.MEDIA3)
    override val activeEngineType: StateFlow<EnginePreference> = _activeEngineType.asStateFlow()

    override val mediaSession: Any?
        get() = (media3Engine as? MediaSessionHolder)?.mediaSession

    init {
        scope.launch {
            userDataRepository.userPreferences.collectLatest { prefs ->
                currentPreference = prefs.advanced.enginePreference
                _activeEngineType.value = when (currentPreference) {
                    EnginePreference.LIBVLC -> EnginePreference.LIBVLC
                    else -> EnginePreference.MEDIA3
                }
            }
        }
        rebindStateFlows(activeEngine)
    }

    private fun rebindStateFlows(engine: PlaybackEngine) {
        stateBridgeJob?.cancel()
        stateBridgeJob = scope.launch {
            launch { engine.state.collect { _state.value = it } }
            launch { engine.tracks.collect { _tracks.value = it } }
            launch { engine.position.collect { _position.value = it } }
            launch { engine.duration.collect { _duration.value = it } }
            launch { engine.bufferedPosition.collect { _bufferedPosition.value = it } }
            launch { engine.errors.collect { _errors.emit(it) } }
            launch { engine.currentMedia.collect { _currentMedia.value = it } }
            launch { engine.queue.collect { _queue.value = it } }
            launch { engine.currentIndex.collect { _currentIndex.value = it } }
            launch { engine.isShuffleEnabled.collect { _isShuffleEnabled.value = it } }
            launch { engine.isRepeatOneEnabled.collect { _isRepeatOneEnabled.value = it } }
            launch { engine.repeatMode.collect { _repeatMode.value = it } }
            launch { engine.audioSessionId.collect { _audioSessionId.value = it } }
            launch { engine.decoderPriority.collect { _decoderPriority.value = it } }
            launch { engine.videoDimensions.collect { _videoDimensions.value = it } }
        }
    }

    private fun determineEngineForItem(item: MediaItem): PlaybackEngine {
        return when (currentPreference) {
            EnginePreference.MEDIA3 -> {
                LumioLog.i(TAG, "ENGINE_SELECT: Forced Media3 by diagnostic preference")
                media3Engine
            }
            EnginePreference.LIBVLC -> {
                LumioLog.i(TAG, "ENGINE_SELECT: Forced LibVLC by diagnostic preference")
                libVlcEngine
            }
            EnginePreference.AUTO -> {
                // Controlled Diagnostic Mode: Do not automatically route to LibVLC before empirical validation.
                // Defaults to Media3 baseline engine so both engines can be tested and compared cleanly.
                LumioLog.i(TAG, "ENGINE_SELECT: AUTO mode defaulting to Media3 baseline (Diagnostic Mode)")
                media3Engine
            }
        }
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
        fallbackWatchdogJob?.cancel()
        val targetEngine = determineEngineForItem(item)

        if (activeEngine != targetEngine) {
            LumioLog.i(TAG, "ENGINE_SWITCH: Switching active engine to ${targetEngine::class.simpleName}")
            activeEngine.detachVideoOutput()
            activeEngine.stop()
            activeEngine = targetEngine
            currentVideoOutput?.let { targetEngine.attachVideoOutput(it) }
            rebindStateFlows(targetEngine)
        }

        _activeEngineType.value = if (targetEngine == libVlcEngine) EnginePreference.LIBVLC else EnginePreference.MEDIA3
        targetEngine.load(item, queue, startPosition)

        // If running on Media3, monitor for decoder failure to auto-fallback
        if (targetEngine == media3Engine) {
            armMedia3FallbackListener(item, queue)
        }
    }

    private fun armMedia3FallbackListener(item: MediaItem, queue: List<MediaItem>) {
        scope.launch {
            media3Engine.errors.collectLatest { error ->
                if (error is PlaybackError.DecoderFailure && activeEngine == media3Engine) {
                    LumioLog.w(TAG, "AUTO_FALLBACK_TRIGGERED: Media3 decoder failure. Seamlessly switching to LibVLC.")
                    performEngineFallback(item, queue)
                }
            }
        }
    }

    private fun performEngineFallback(item: MediaItem, queue: List<MediaItem>) {
        val lastPos = _position.value
        val wasPlaying = (_state.value as? PlaybackState.Ready)?.isPlaying ?: true

        scope.launch(mainDispatcher) {
            media3Engine.detachVideoOutput()
            media3Engine.stop()

            activeEngine = libVlcEngine
            currentVideoOutput?.let { libVlcEngine.attachVideoOutput(it) }
            rebindStateFlows(libVlcEngine)

            LumioLog.i(TAG, "FALLBACK_RESUME: Resuming '${item.title}' on LibVLC at ${lastPos.inWholeMilliseconds}ms")
            libVlcEngine.load(item, queue, lastPos)
            if (wasPlaying) {
                libVlcEngine.play()
            }
        }
    }

    override fun play() {
        activeEngine.play()
    }

    override fun pause() {
        activeEngine.pause()
    }

    override fun seekTo(position: Duration) {
        val engine = activeEngine
        val item = _currentMedia.value
        val q = _queue.value

        engine.seekTo(position)

        // If on Media3 and playing MKV/HEVC, arm a watchdog in case the seek stalls
        if (engine == media3Engine && item != null && currentPreference == EnginePreference.AUTO) {
            val isMkv = item.container?.contains("mkv", ignoreCase = true) == true || item.uri.endsWith(".mkv", ignoreCase = true)
            if (isMkv) {
                fallbackWatchdogJob?.cancel()
                fallbackWatchdogJob = scope.launch(mainDispatcher) {
                    delay(SEEK_STALL_FALLBACK_TIMEOUT_MS)
                    if (activeEngine == media3Engine && _state.value is PlaybackState.Buffering) {
                        LumioLog.w(TAG, "SEEK_STALL_DETECTED: Media3 stuck buffering after seek at ${position.inWholeMilliseconds}ms. Triggering LibVLC fallback.")
                        performEngineFallback(item, q)
                    }
                }
            }
        }
    }

    override fun playNext() {
        activeEngine.playNext()
    }

    override fun playPrevious() {
        activeEngine.playPrevious()
    }

    override fun toggleShuffle() {
        activeEngine.toggleShuffle()
    }

    override fun toggleRepeat() {
        activeEngine.toggleRepeat()
    }

    override fun playQueueIndex(index: Int) {
        activeEngine.playQueueIndex(index)
    }

    override fun stop() {
        fallbackWatchdogJob?.cancel()
        activeEngine.stop()
    }

    override fun setSpeed(speed: Float) {
        activeEngine.setSpeed(speed)
    }

    override fun setDecoderPriority(priority: DecoderPriority) {
        activeEngine.setDecoderPriority(priority)
    }

    override fun selectAudioTrack(trackId: String) {
        activeEngine.selectAudioTrack(trackId)
    }

    override fun selectSubtitleTrack(trackId: String?) {
        activeEngine.selectSubtitleTrack(trackId)
    }

    override fun addExternalSubtitle(uriString: String, label: String) {
        activeEngine.addExternalSubtitle(uriString, label)
    }

    override fun setSubtitleDelay(delayMs: Long) {
        activeEngine.setSubtitleDelay(delayMs)
    }

    override fun setAudioDelay(delayMs: Long) {
        activeEngine.setAudioDelay(delayMs)
    }

    override fun attachVideoOutput(output: Any) {
        currentVideoOutput = output
        activeEngine.attachVideoOutput(output)
    }

    override fun detachVideoOutput() {
        currentVideoOutput = null
        activeEngine.detachVideoOutput()
    }

    override fun release() {
        fallbackWatchdogJob?.cancel()
        stateBridgeJob?.cancel()
        media3Engine.release()
        libVlcEngine.release()
    }
}
