package org.lumio.feature.player

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineDispatcher
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import org.lumio.feature.player.cast.CastPlaybackManager
import org.lumio.feature.player.cast.CastSessionEndEvent
import org.lumio.feature.player.model.PlayerAction
import org.lumio.core.model.playback.ActiveDecoder
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.subtitles.LrcParser
import org.lumio.media.subtitles.OfflineLyricsStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val CONTROLS_TIMEOUT_MS = 4000L
private const val POSITION_SAVE_INTERVAL_MS = 5000L

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playbackEngine: PlaybackEngine,
    private val mediaRepository: MediaRepository,
    private val userDataRepository: UserDataRepository,
    private val volumeController: org.lumio.core.platform.audio.VolumeController? = null,
    private val castPlaybackManager: CastPlaybackManager? = null,
    private val equalizerController: org.lumio.core.platform.audio.EqualizerController? = null,
    private val audioOutputController: org.lumio.core.platform.audio.AudioOutputController? = null,
    private val lrcParser: LrcParser = LrcParser(),
    private val offlineLyricsStore: OfflineLyricsStore? = null,
    private val lrclibLyricsProvider: org.lumio.feature.player.util.LrclibLyricsProvider? = null,
    private val subtitleParser: org.lumio.media.subtitles.SubtitleParser = org.lumio.media.subtitles.SubtitleParser(),
    private val openSubtitlesService: org.lumio.media.subtitles.OpenSubtitlesService = org.lumio.media.subtitles.OpenSubtitlesService(),
    private val savedStateHandle: SavedStateHandle,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    @ApplicationContext private val context: Context? = null,
) : ViewModel() {

    private var pendingCastSeekTargetMs: Long? = null
    private var preSeekCastPositionMs: Long = 0L
    private var castSeekTimeoutMs: Long = 0L

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            mediaItem = playbackEngine.currentMedia.value,
            playbackState = playbackEngine.state.value,
            playWhenReady = (playbackEngine.state.value as? PlaybackState.Ready)?.isPlaying == true,
            currentPosition = playbackEngine.position.value,
            duration = playbackEngine.duration.value,
            bufferedPosition = playbackEngine.bufferedPosition.value,
            queue = playbackEngine.queue.value,
            currentIndex = playbackEngine.currentIndex.value,
            repeatMode = playbackEngine.repeatMode.value,
            isShuffleEnabled = playbackEngine.isShuffleEnabled.value,
            isRepeatOneEnabled = playbackEngine.isRepeatOneEnabled.value,
            tracksState = playbackEngine.tracks.value,
        ),
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()
    val positionStream: StateFlow<Duration> = playbackEngine.position

    val isAudioActive: StateFlow<Boolean> = _uiState.map { state ->
        state.mediaItem != null && (state.forceAudioMode || state.mediaItem?.isAudio == true)
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _uiState.value.mediaItem != null && (_uiState.value.forceAudioMode || _uiState.value.mediaItem?.isAudio == true)
    )

    val isCastingMedia: StateFlow<Boolean> = _uiState.map { it.isCastingMedia }
        .distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = _uiState.value.isCastingMedia
        )

    private var _externalSubtitleCues: List<org.lumio.media.subtitles.SubtitleCue> = emptyList()
    private var _secondarySubtitleCues: List<org.lumio.media.subtitles.SubtitleCue> = emptyList()
    private val _externalSubtitleCuesMap = mutableMapOf<String, List<org.lumio.media.subtitles.SubtitleCue>>()
    private var _externalSubtitleTracks: List<org.lumio.core.model.playback.TrackInfo> = emptyList()
    private val _embeddedSubtitleCues = mutableListOf<org.lumio.media.subtitles.SubtitleCue>()

    private var loadMediaJob: Job? = null
    private var controlsHideJob: Job? = null
    private var periodicSaveJob: Job? = null
    private var lyricsJob: Job? = null
    private var resumePromptJob: Job? = null
    private var castSeekDebounceJob: Job? = null
    private var currentMediaItem: MediaItem? = null
    private var currentLyricsItem: MediaItem? = null
    private var currentTargetMediaId: String? = null

    init {
        // Collect engine state streams
        viewModelScope.launch {
            playbackEngine.state.collect { state ->
                val isStatePlaying = (state as? PlaybackState.Ready)?.isPlaying == true
                _uiState.update { current ->
                    current.copy(
                        playbackState = state,
                        playWhenReady = if (state is PlaybackState.Ready) isStatePlaying else if (state is PlaybackState.Buffering) current.playWhenReady else false,
                        error = if (state is PlaybackState.Ready || state is PlaybackState.Buffering || state is PlaybackState.Idle) null else current.error,
                        currentPosition = if (state is PlaybackState.Idle || (state is PlaybackState.Ready && !state.isPlaying)) playbackEngine.position.value else current.currentPosition,
                    )
                }
                if (state is PlaybackState.Ready && state.isPlaying) {
                    scheduleControlsHide()
                    startPeriodicPositionSaver()
                } else {
                    stopPeriodicPositionSaver()
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.tracks.collect { tracks ->
                _uiState.update { current ->
                    val combinedSubtitles = tracks.subtitleTracks + _externalSubtitleTracks.filter { ext ->
                        tracks.subtitleTracks.none { it.id == ext.id }
                    }
                    val selectedSubId = if (current.isExternalSubtitleActive) {
                        current.tracksState.selectedSubtitleTrackId
                    } else {
                        tracks.selectedSubtitleTrackId
                    }
                    val hasVideoTracks = tracks.videoTracks.isNotEmpty()
                    val updatedMedia = if (hasVideoTracks && current.mediaItem != null && current.mediaItem.isAudio) {
                        val firstVideo = tracks.videoTracks.firstOrNull()
                        current.mediaItem.copy(
                            mimeType = if (current.mediaItem.mimeType.startsWith("audio/")) "video/*" else current.mediaItem.mimeType,
                            width = current.mediaItem.width ?: firstVideo?.width,
                            height = current.mediaItem.height ?: firstVideo?.height,
                        )
                    } else current.mediaItem

                    current.copy(
                        mediaItem = updatedMedia,
                        tracksState = tracks.copy(
                            subtitleTracks = combinedSubtitles,
                            selectedSubtitleTrackId = selectedSubId,
                        ),
                    )
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.position.collect { pos ->
                val startA = _uiState.value.abRepeatStart
                val endB = _uiState.value.abRepeatEnd
                if (startA != null && endB != null && pos >= endB) {
                    playbackEngine.seekTo(startA)
                    return@collect
                }
                val lyrics = _uiState.value.lyrics
                val activeIdx = if (lyrics != null && lyrics.lines.isNotEmpty()) {
                    val posMs = pos.inWholeMilliseconds
                    lyrics.lines.indexOfLast { it.timestampMs <= posMs }
                } else {
                    -1
                }
                if (activeIdx != _uiState.value.currentLyricIndex) {
                    _uiState.update {
                        it.copy(
                            currentLyricIndex = activeIdx,
                        )
                    }
                }
                updateActiveSubtitleCue(pos)
            }
        }

        viewModelScope.launch {
            playbackEngine.duration.collect { dur ->
                _uiState.update { it.copy(duration = dur) }
            }
        }

        viewModelScope.launch {
            playbackEngine.bufferedPosition.collect { buf ->
                // Only the debug HUD reads this. The engine ticks it every 200ms; pushing each
                // tick into `uiState` re-composed the whole player for a value nothing else uses.
                if (_uiState.value.debugOverlayEnabled) {
                    _uiState.update { it.copy(bufferedPosition = buf) }
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.errors.collect { err ->
                _uiState.update { it.copy(error = err) }
            }
        }

        viewModelScope.launch {
            playbackEngine.sleepTimerMinutes.collect { remaining ->
                _uiState.update { it.copy(sleepTimerRemainingMinutes = remaining) }
            }
        }

        viewModelScope.launch {
            playbackEngine.chapterFractions.collect { fractions ->
                _uiState.update { it.copy(chapterFractions = fractions) }
            }
        }

        viewModelScope.launch {
            playbackEngine.currentCuesText.collect { embeddedText ->
                if (_uiState.value.tracksState.selectedSubtitleTrackId == null) {
                    _uiState.update { it.copy(activeSubtitleCueText = null, activeSubtitleCueBitmap = null) }
                } else if (!_uiState.value.isExternalSubtitleActive) {
                    if (_uiState.value.activeSubtitleCueText != embeddedText) {
                        _uiState.update { it.copy(activeSubtitleCueText = embeddedText) }
                    }
                    if (!embeddedText.isNullOrBlank()) {
                        val posMs = playbackEngine.position.value.inWholeMilliseconds
                        if (_embeddedSubtitleCues.none { it.text == embeddedText && Math.abs(it.startTimeMs - posMs) < 3000L }) {
                            _embeddedSubtitleCues.add(
                                org.lumio.media.subtitles.SubtitleCue(posMs, posMs + 3000L, embeddedText)
                            )
                            _embeddedSubtitleCues.sortBy { it.startTimeMs }
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.currentCueBitmap.collect { cueBitmap ->
                val bitmap = cueBitmap as? android.graphics.Bitmap
                if (_uiState.value.tracksState.selectedSubtitleTrackId == null) {
                    if (_uiState.value.activeSubtitleCueBitmap != null) {
                        _uiState.update { it.copy(activeSubtitleCueBitmap = null) }
                    }
                } else if (!_uiState.value.isExternalSubtitleActive) {
                    if (_uiState.value.activeSubtitleCueBitmap != bitmap) {
                        _uiState.update { it.copy(activeSubtitleCueBitmap = bitmap) }
                    }
                }
            }
        }

        viewModelScope.launch {
            userDataRepository.userPreferences.collect { prefs ->
                val subPrefs = prefs.subtitles
                val styleConfig = org.lumio.feature.player.model.SubtitleStyleConfig(
                    fontSizeSp = subPrefs.fontSizeSp,
                    scale = subPrefs.scale,
                    color = org.lumio.feature.player.model.SubtitleColor.fromHex(subPrefs.fontColorHex),
                    opacity = subPrefs.opacity,
                    background = org.lumio.feature.player.model.SubtitleBackground.fromLabel(subPrefs.backgroundType),
                    edgeType = org.lumio.feature.player.model.SubtitleEdgeType.fromLabel(subPrefs.edgeType),
                    horizontalAlignment = org.lumio.feature.player.model.SubtitleHorizontalAlignment.fromLabel(subPrefs.horizontalAlignment),
                    verticalPlacement = org.lumio.feature.player.model.SubtitleVerticalPlacement.fromLabel(subPrefs.verticalPlacement),
                    verticalOffsetPercent = subPrefs.verticalOffsetPercent,
                )
                equalizerController?.setVolumeLeveling(prefs.audio.normalizationEnabled)
                val parsedDockActions = prefs.appearance.playerDockActions.mapNotNull { actionName ->
                    runCatching { PlayerQuickAction.valueOf(actionName) }.getOrNull()
                }
                _uiState.update { current ->
                    current.copy(
                        subtitleStyle = styleConfig,
                        doubleTapSeekSeconds = prefs.gestures.doubleTapSeekSeconds,
                        volumeGestureEnabled = prefs.gestures.volumeGestureEnabled,
                        brightnessGestureEnabled = prefs.gestures.brightnessGestureEnabled,
                        seekGestureEnabled = prefs.gestures.seekGestureEnabled,
                        debugOverlayEnabled = prefs.advanced.debugOverlayEnabled,
                        volumeBoostLimit = prefs.audio.volumeBoostLimit,
                        defaultSleepTimerMinutes = prefs.playback.defaultSleepTimerMinutes,
                        subtitleEncoding = prefs.subtitles.defaultEncoding,
                        quickActions = if (parsedDockActions.isNotEmpty()) parsedDockActions else current.quickActions,
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                playbackEngine.currentMedia,
                mediaRepository.getFavorites(),
            ) { item, favs ->
                item to (item != null && favs.any { f -> f.id == item.id })
            }.collect { (item, isFav) ->
                val targetId = currentTargetMediaId
                if (item != null) {
                    if (targetId == null || item.id == targetId || item.uri == targetId || item.path == targetId) {
                        currentTargetMediaId = null
                        val prevItem = currentMediaItem
                        currentMediaItem = item
                        _uiState.update { it.copy(mediaItem = item, isFavorite = isFav) }
                        if (prevItem?.id != item.id) {
                            _externalSubtitleCues = emptyList()
                            _externalSubtitleTracks = emptyList()
                            _externalSubtitleCuesMap.clear()
                            _embeddedSubtitleCues.clear()
                            _uiState.update {
                                it.copy(
                                    abRepeatStart = null,
                                    abRepeatEnd = null,
                                    isExternalSubtitleActive = false,
                                    activeExternalSubtitleUri = null,
                                    activeExternalSubtitleName = null,
                                    activeSubtitleCueText = null,
                                    activeSubtitleCueBitmap = null,
                                    activeSecondarySubtitleCueText = null,
                                    selectedSecondarySubtitleTrackId = null,
                                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = null),
                                )
                            }
                            // Record "last played" once per track (covers auto-advance / next),
                            // instead of the old every-5s write that invalidated the whole library.
                            mediaRepository.updateLastPlayed(item.id)
                            if (!item.isAudio) {
                                autoDetectExternalSubtitles(item.path.ifBlank { item.uri })
                            }
                        }
                        if (prevItem?.id != item.id || _uiState.value.lyrics == null) {
                            loadLyricsFor(item)
                        }
                    }
                } else {
                    _uiState.update { it.copy(isFavorite = false, lyrics = null, isLoadingLyrics = false) }
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.queue.collect { q ->
                _uiState.update { it.copy(queue = q) }
            }
        }

        viewModelScope.launch {
            playbackEngine.currentIndex.collect { idx ->
                _uiState.update { it.copy(currentIndex = idx) }
            }
        }

        viewModelScope.launch {
            playbackEngine.isShuffleEnabled.collect { s ->
                _uiState.update { it.copy(isShuffleEnabled = s) }
            }
        }

        viewModelScope.launch {
            playbackEngine.isRepeatOneEnabled.collect { r ->
                _uiState.update { it.copy(isRepeatOneEnabled = r) }
            }
        }

        viewModelScope.launch {
            playbackEngine.repeatMode.collect { mode ->
                _uiState.update {
                    it.copy(
                        repeatMode = mode,
                        isRepeatOneEnabled = (mode == org.lumio.media.playback.api.RepeatMode.ONE),
                    )
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.isAudioOnlyMode.collect { audioOnly ->
                _uiState.update { it.copy(forceAudioMode = audioOnly) }
            }
        }

        viewModelScope.launch {
            playbackEngine.audioSessionId.collect { sessionId ->
                try {
                    equalizerController?.attachAudioSession(sessionId)
                    val prefs = userDataRepository.userPreferences.first()
                    equalizerController?.setVolumeLeveling(prefs.audio.normalizationEnabled)
                } catch (t: Throwable) {
                    android.util.Log.w("PlayerViewModel", "Failed to attach audio session $sessionId: ${t.message}")
                }
            }
        }

        equalizerController?.let { eq ->
            viewModelScope.launch {
                eq.state.collect { eqState ->
                    _uiState.update { it.copy(equalizerState = eqState) }
                }
            }
        }

        audioOutputController?.let { aoc ->
            viewModelScope.launch {
                aoc.availableDevices.collect { devs ->
                    _uiState.update { it.copy(audioOutputDevices = devs) }
                }
            }
        }

        volumeController?.let { vc ->
            viewModelScope.launch {
                vc.volumeFraction.collect { vol ->
                    _uiState.update { current ->
                        // A cast volume change feeds the receiver's level into this flow
                        // (see onVolumeChanged) without touching the phone's stream, so only
                        // mirror the hardware stream back when we are not casting.
                        if (current.isCastingMedia) return@update current
                        if (current.currentVolume <= 1.0f) {
                            current.copy(systemVolume = vol, currentVolume = vol)
                        } else {
                            if (vol < 1.0f) {
                                equalizerController?.setLoudnessGain(0, persist = false)
                                current.copy(systemVolume = vol, currentVolume = vol)
                            } else {
                                current.copy(systemVolume = vol)
                            }
                        }
                    }
                }
            }

            viewModelScope.launch {
                vc.isMuted.collect { muted ->
                    _uiState.update { it.copy(isMuted = muted) }
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.decoderPriority.collect { priority ->
                _uiState.update { it.copy(decoderPriority = priority) }
            }
        }

        viewModelScope.launch {
            playbackEngine.activeDecoder.collect { decoder ->
                _uiState.update { it.copy(activeDecoder = decoder) }
            }
        }

        viewModelScope.launch {
            playbackEngine.videoSurfaceGeneration.collect { generation ->
                _uiState.update { it.copy(videoSurfaceGeneration = generation) }
            }
        }

        viewModelScope.launch {
            playbackEngine.userMessages.collect { msg ->
                if (!_uiState.value.isCastingMedia) {
                    _uiState.update { it.copy(subtitleNotificationMessage = msg) }
                }
            }
        }

        castPlaybackManager?.let { cpm ->
            viewModelScope.launch {
                cpm.castErrorEvent.collect { event ->
                    _uiState.update {
                        it.copy(
                            subtitleNotificationMessage = when (event) {
                                is CastSessionEndEvent.Failed -> event.message
                                CastSessionEndEvent.Finished -> "Finished playing on TV"
                            },
                            isCastingMedia = false,
                            isRemotePlaying = false,
                            isRemoteBuffering = false,
                        )
                    }
                    // On an error the TV stopped mid-item, so the phone should take over from
                    // where it left off. On a normal finish the local engine is still paused at
                    // the *pre-cast* position — resuming from there would replay the movie from
                    // wherever the user was when they cast, so leave playback stopped instead.
                    if (event is CastSessionEndEvent.Failed) {
                        playbackEngine.seekTo(castPlaybackManager.remotePositionMs.value.milliseconds)
                        playbackEngine.play()
                    } else {
                        playbackEngine.pause()
                    }
                }
            }

            viewModelScope.launch {
                cpm.isCastConnected.collect { connected ->
                    _uiState.update { it.copy(isCastConnected = connected) }
                    if (connected && !_uiState.value.isCastingMedia) {
                        val remoteItem = cpm.currentMediaItem.value
                        if (remoteItem != null) {
                            currentMediaItem = remoteItem
                            _uiState.update {
                                it.copy(
                                    isCastingMedia = true,
                                    mediaItem = remoteItem,
                                    isRemotePlaying = cpm.isRemotePlaying.value,
                                    isRemoteBuffering = cpm.isRemoteBuffering.value,
                                )
                            }
                        } else {
                            val localMedia = _uiState.value.mediaItem ?: playbackEngine.currentMedia.value
                            if (localMedia != null) {
                                currentMediaItem = localMedia
                                _uiState.update { it.copy(mediaItem = localMedia) }
                                startCastingCurrentMedia()
                            }
                        }
                    } else if (!connected && _uiState.value.isCastingMedia) {
                        stopCasting()
                    }
                }
            }

            viewModelScope.launch {
                cpm.currentMediaItem.collect { remoteItem ->
                    if (cpm.isCastConnected.value && remoteItem != null && _uiState.value.mediaItem?.id != remoteItem.id) {
                        currentMediaItem = remoteItem
                        _uiState.update {
                            it.copy(
                                isCastingMedia = true,
                                mediaItem = remoteItem,
                                isRemotePlaying = cpm.isRemotePlaying.value,
                                isRemoteBuffering = cpm.isRemoteBuffering.value,
                            )
                        }
                    }
                }
            }

            viewModelScope.launch {
                cpm.castDeviceName.collect { name ->
                    _uiState.update { it.copy(castDeviceName = name) }
                }
            }

            viewModelScope.launch {
                combine(
                    cpm.isRemotePlaying,
                    cpm.remotePositionMs,
                    cpm.remoteDurationMs,
                    cpm.isRemoteBuffering,
                    cpm.remoteVolume,
                ) { isPlaying, posMs, durMs, isBuffering, volume ->
                    RemotePlaybackSnapshot(isPlaying, posMs, durMs, isBuffering, volume)
                }.collect { remote ->
                    if (_uiState.value.isCastingMedia) {
                        _uiState.update { currentState ->
                            val target = pendingCastSeekTargetMs
                            val now = System.currentTimeMillis()
                            val isSeekPending = target != null && now <= castSeekTimeoutMs &&
                                if (target >= preSeekCastPositionMs) {
                                    remote.positionMs < target
                                } else {
                                    remote.positionMs > target
                                }
                            if (!isSeekPending) {
                                pendingCastSeekTargetMs = null
                            }
                            val effectivePosition = if (isSeekPending) currentState.currentPosition else remote.positionMs.milliseconds

                            currentState.copy(
                                isRemotePlaying = remote.isPlaying,
                                isRemoteBuffering = remote.isBuffering,
                                currentPosition = effectivePosition,
                                duration = if (remote.durationMs > 0) remote.durationMs.milliseconds else currentState.duration,
                                // The TV's volume, so the remote slider matches what is
                                // actually audible even when it was changed on the TV.
                                systemVolume = remote.volume,
                                isMuted = remote.volume <= 0.001f,
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.videoDimensions.collect { (w, h, rot) ->
                _uiState.update { it.copy(videoWidth = w, videoHeight = h, videoRotation = rot) }
            }
        }

        // The persisted preference is the single source of truth for the requested decoder mode.
        // Explicit user choices are persisted, so this stays idempotent and fallbacks never touch it.
        viewModelScope.launch {
            userDataRepository.userPreferences.collect { prefs ->
                playbackEngine.setDecoderPriority(prefs.advanced.decoderPriority)
                playbackEngine.setStrictDecoding(prefs.advanced.strictDecoding)
            }
        }
    }

    fun loadMedia(
        mediaItemId: String,
        startOver: Boolean = false,
        suppressResumePrompt: Boolean = false,
        callerMimeType: String? = null,
        queueIds: List<String>? = null,
    ) {
        currentTargetMediaId = mediaItemId
        val isVideoHint = callerMimeType?.startsWith("video/") == true ||
            mediaItemId.endsWith(".mp4", ignoreCase = true) ||
            mediaItemId.endsWith(".mkv", ignoreCase = true) ||
            mediaItemId.endsWith(".webm", ignoreCase = true) ||
            mediaItemId.endsWith(".avi", ignoreCase = true) ||
            mediaItemId.endsWith(".mov", ignoreCase = true)
        _uiState.update {
            it.copy(
                error = null,
                forceAudioMode = if (isVideoHint) false else it.forceAudioMode,
            )
        }
        loadMediaJob?.cancel()
        loadMediaJob = viewModelScope.launch {
            org.lumio.core.common.PlaybackActivityGate.isPlaybackActive = true
            val current = playbackEngine.currentMedia.value
            // An explicit queue means the caller wants the playback context replaced even if this
            // exact item is already loaded, so only take the shortcut when no queue was supplied.
            if (queueIds.isNullOrEmpty() && current != null && (current.id == mediaItemId || current.uri == mediaItemId || current.path == mediaItemId)) {
                currentMediaItem = current
                _uiState.update { it.copy(mediaItem = current) }
                loadLyricsFor(current)
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    if (startOver) {
                        _uiState.update { it.copy(resumePromptPositionMs = null, currentPosition = Duration.ZERO) }
                        playbackEngine.seekTo(Duration.ZERO)
                    } else if (suppressResumePrompt) {
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    if (startOver) {
                        _uiState.update { it.copy(resumePromptPositionMs = null, currentPosition = Duration.ZERO) }
                        playbackEngine.seekTo(Duration.ZERO)
                        playbackEngine.play()
                    } else {
                        if (suppressResumePrompt) {
                            _uiState.update { it.copy(resumePromptPositionMs = null) }
                        }
                        val isPlaying = (playbackEngine.state.value as? PlaybackState.Ready)?.isPlaying == true
                        if (!isPlaying) {
                            playbackEngine.play()
                        }
                    }
                }
                return@launch
            }

            // If mediaItemId already exists within an active contextual queue (e.g. from Playlist, Album, Favorites, History, Search), jump to it directly
            val activeQueue = playbackEngine.queue.value
            val activeQueueIdx = activeQueue.indexOfFirst { it.id == mediaItemId || it.uri == mediaItemId || it.path == mediaItemId }
            if (queueIds.isNullOrEmpty() && activeQueueIdx >= 0 && activeQueue.isNotEmpty()) {
                val targetItem = activeQueue[activeQueueIdx]
                currentMediaItem = targetItem
                _uiState.update {
                    it.copy(
                        mediaItem = targetItem,
                        forceAudioMode = if (targetItem.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(targetItem)
                mediaRepository.updateLastPlayed(targetItem.id)
                val prefs = userDataRepository.userPreferences.first()
                playbackEngine.setDecoderPriority(prefs.advanced.decoderPriority)
                playbackEngine.setStrictDecoding(prefs.advanced.strictDecoding)
                playbackEngine.playQueueIndex(activeQueueIdx)
                if (startOver) {
                    _uiState.update { it.copy(resumePromptPositionMs = null) }
                    playbackEngine.seekTo(Duration.ZERO)
                } else {
                    val prefs = userDataRepository.userPreferences.first()
                    val durMs = targetItem.durationMs
                    val isLongAudio = targetItem.isAudio && durMs >= 15 * 60 * 1000L
                    val savedPos = if (targetItem.isAudio && !isLongAudio && !suppressResumePrompt) null else {
                        mediaRepository.getPlaybackPosition(targetItem.id).first()
                            ?: (if (targetItem.path.isNotBlank()) mediaRepository.getPlaybackPosition(targetItem.path).first() else null)
                            ?: (if (targetItem.uri.isNotBlank()) mediaRepository.getPlaybackPosition(targetItem.uri).first() else null)
                            ?: mediaRepository.getPlaybackPosition(mediaItemId).first()
                    }
                    savedPos?.let {
                        if (it.audioDelayMs != 0L) {
                            setAudioDelay(it.audioDelayMs)
                        }
                        if (it.subtitleDelayMs != 0L) {
                            setSubtitleDelay(it.subtitleDelayMs)
                        }
                    }
                    val effectiveDur = if (targetItem.durationMs > 0L) targetItem.durationMs else (savedPos?.durationMs ?: 0L)
                    val qualifiesForResume = shouldRememberPosition(targetItem, effectiveDur) || suppressResumePrompt
                    val startPos = if (qualifiesForResume && savedPos != null) {
                        val rewindTargetMs = (savedPos.positionMs - 3_000L).coerceAtLeast(0L)
                        rewindTargetMs.milliseconds
                    } else {
                        Duration.ZERO
                    }
                    if (startPos > Duration.ZERO) {
                        _uiState.update { it.copy(currentPosition = startPos) }
                        playbackEngine.seekTo(startPos)
                    }
                    val minPercent = prefs.playback.resumeMinPercent / 100f
                    val maxPercent = prefs.playback.resumeMaxPercent / 100f
                    val minPosMs = ((effectiveDur * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                    val maxPosMs = if (effectiveDur > 0L) (effectiveDur * maxPercent).toLong() else Long.MAX_VALUE
                    val shouldShowResume = !suppressResumePrompt && qualifiesForResume && savedPos != null &&
                        savedPos.positionMs >= minPosMs &&
                        savedPos.positionMs <= maxPosMs &&
                        (effectiveDur <= 0L || savedPos.positionMs < effectiveDur - 15_000L)
                    if (shouldShowResume) {
                        savedPos?.let { pos ->
                            _uiState.update { it.copy(resumePromptPositionMs = pos.positionMs) }
                        }
                        resumePromptJob?.cancel()
                        resumePromptJob = viewModelScope.launch {
                            delay(5000L)
                            _uiState.update { it.copy(resumePromptPositionMs = null) }
                        }
                    } else {
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                }
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    playbackEngine.play()
                }
                return@launch
            }

            // Immediately clear stale media item from previous playback to eliminate cover art flash
            _uiState.update {
                it.copy(
                    mediaItem = null,
                    currentPosition = Duration.ZERO,
                    error = null,
                    isExternalSubtitleActive = false,
                    activeExternalSubtitleUri = null,
                    activeExternalSubtitleName = null,
                    activeSubtitleCueText = null,
                    activeSubtitleCueBitmap = null,
                    subtitleDelayMs = 0L,
                    subtitleSpeed = 1.0f,
                )
            }

            _externalSubtitleCues = emptyList()
            _externalSubtitleTracks = emptyList()
            _externalSubtitleCuesMap.clear()
            _embeddedSubtitleCues.clear()

            val prefs = userDataRepository.userPreferences.first()
            playbackEngine.setDecoderPriority(prefs.advanced.decoderPriority)
            playbackEngine.setStrictDecoding(prefs.advanced.strictDecoding)
            val initialMode = when (prefs.video.defaultAspectRatio.lowercase()) {
                "fit" -> VideoResizeMode.FIT
                "fill" -> VideoResizeMode.FILL
                "crop" -> VideoResizeMode.CROP
                "16:9" -> VideoResizeMode.RATIO_16_9
                "4:3" -> VideoResizeMode.RATIO_4_3
                "original" -> VideoResizeMode.ORIGINAL
                else -> VideoResizeMode.FIT
            }
            val initialSpeed = prefs.playback.defaultSpeed
            playbackEngine.setSpeed(initialSpeed)
            if (prefs.audio.defaultAudioDelayMs != 0L) {
                playbackEngine.setAudioDelay(prefs.audio.defaultAudioDelayMs)
            }
            _uiState.update { it.copy(resizeMode = initialMode, playbackSpeed = initialSpeed, zoomResetTrigger = it.zoomResetTrigger + 1L) }

            val cachedMedia = mediaRepository.getCachedMedia()
            val item = cachedMedia.firstOrNull { it.id == mediaItemId || it.path == mediaItemId || it.uri == mediaItemId }
                ?: mediaRepository.getMediaItem(mediaItemId).first()
                ?: if (cachedMedia.isEmpty()) mediaRepository.getAllMedia().first().firstOrNull { it.id == mediaItemId || it.path == mediaItemId || it.uri == mediaItemId } else null

            val isDirectPath = mediaItemId.startsWith("/")
            val isDirectUri = mediaItemId.startsWith("content://") ||
                mediaItemId.startsWith("file://") ||
                mediaItemId.startsWith("http://") ||
                mediaItemId.startsWith("https://")

            if (item != null) {
                currentMediaItem = item
                mediaRepository.updateLastPlayed(item.id)
                val isLongAudio = item.isAudio && item.durationMs >= 15 * 60 * 1000L
                val savedPos = if (item.isAudio && !isLongAudio && !suppressResumePrompt) null else {
                    mediaRepository.getPlaybackPosition(item.id).first()
                        ?: (if (item.path.isNotBlank()) mediaRepository.getPlaybackPosition(item.path).first() else null)
                        ?: (if (item.uri.isNotBlank()) mediaRepository.getPlaybackPosition(item.uri).first() else null)
                        ?: mediaRepository.getPlaybackPosition(mediaItemId).first()
                }
                savedPos?.let {
                    if (it.audioDelayMs != 0L) {
                        setAudioDelay(it.audioDelayMs)
                    }
                    if (it.subtitleDelayMs != 0L) {
                        setSubtitleDelay(it.subtitleDelayMs)
                    }
                }
                val effectiveDur = if (item.durationMs > 0L) item.durationMs else (savedPos?.durationMs ?: 0L)
                val qualifiesForResume = shouldRememberPosition(item, effectiveDur) || suppressResumePrompt
                val startPos = if (startOver) {
                    Duration.ZERO
                } else if (qualifiesForResume && savedPos != null) {
                    // Smart Context Rewind (3 seconds) to smoothly restore comprehension without mid-syllable abrupt cuts
                    val rewindTargetMs = (savedPos.positionMs - 3_000L).coerceAtLeast(0L)
                    rewindTargetMs.milliseconds
                } else {
                    Duration.ZERO
                }
                val minPercent = prefs.playback.resumeMinPercent / 100f
                val maxPercent = prefs.playback.resumeMaxPercent / 100f
                val minPosMs = ((effectiveDur * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                val maxPosMs = if (effectiveDur > 0L) (effectiveDur * maxPercent).toLong() else Long.MAX_VALUE
                val shouldShowResume = !startOver && !suppressResumePrompt && qualifiesForResume && savedPos != null &&
                    savedPos.positionMs >= minPosMs &&
                    savedPos.positionMs <= maxPosMs &&
                    (effectiveDur <= 0L || savedPos.positionMs < effectiveDur - 15_000L)
                if (shouldShowResume) {
                    savedPos?.let { pos ->
                        _uiState.update { it.copy(resumePromptPositionMs = pos.positionMs) }
                    }
                    resumePromptJob?.cancel()
                    resumePromptJob = viewModelScope.launch {
                        delay(5000L)
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                } else {
                    _uiState.update { it.copy(resumePromptPositionMs = null) }
                }

                _uiState.update {
                    it.copy(
                        mediaItem = item,
                        currentPosition = startPos,
                        forceAudioMode = if (item.isAudio) it.forceAudioMode else false,
                    )
                }

                // A caller-supplied queue is an exact list from a screen that already knows what it
                // is showing, so resolve it against the full library rather than the cache.
                val allMedia = if (queueIds.isNullOrEmpty()) {
                    mediaRepository.getCachedMedia().ifEmpty { mediaRepository.getAllMedia().first() }
                } else {
                    mediaRepository.getAllMedia().first()
                }

                val explicitQueue = queueIds.orEmpty()
                    .mapNotNull { id -> allMedia.firstOrNull { it.id == id || it.path == id || it.uri == id } }
                    .distinctBy { it.id }

                val folderItems = if (item.folderId.isNotBlank()) {
                    mediaRepository.getMediaByFolder(item.folderId).first()
                } else {
                    emptyList()
                }

                val hasFolderInfo = item.folderId.isNotBlank() || item.path.isNotBlank() || item.folderName.isNotBlank()

                val sameFolderMedia = if (folderItems.isNotEmpty()) {
                    folderItems.filter { if (item.isAudio) it.isAudio else it.isVideo }
                } else if (hasFolderInfo) {
                    allMedia.filter { other ->
                        val sameType = if (item.isAudio) other.isAudio else other.isVideo
                        if (!sameType) return@filter false

                        when {
                            item.folderId.isNotBlank() && other.folderId.isNotBlank() ->
                                item.folderId == other.folderId
                            item.path.isNotBlank() && other.path.isNotBlank() -> {
                                val itemParent = item.path.substringBeforeLast('/', "")
                                val otherParent = other.path.substringBeforeLast('/', "")
                                itemParent.isNotBlank() && itemParent == otherParent
                            }
                            item.folderName.isNotBlank() && other.folderName.isNotBlank() ->
                                item.folderName.equals(other.folderName, ignoreCase = true)
                            else -> false
                        }
                    }
                } else {
                    allMedia.filter { if (item.isAudio) it.isAudio else it.isVideo }
                }

                val sortedSameFolder = when (prefs.library.sortOrder) {
                    "NAME_DESC" -> sameFolderMedia.sortedByDescending { it.title.lowercase() }
                    "DATE_DESC" -> sameFolderMedia.sortedByDescending { it.modifiedAt.coerceAtLeast(it.addedAt) }
                    "SIZE_DESC" -> sameFolderMedia.sortedByDescending { it.sizeBytes }
                    "TYPE" -> sameFolderMedia.sortedWith(compareBy({ !it.isVideo }, { it.title.lowercase() }))
                    else -> sameFolderMedia.sortedBy { it.title.lowercase() }
                }

                val queueToLoad = if (explicitQueue.isNotEmpty()) {
                    if (explicitQueue.none { it.id == item.id }) explicitQueue + item else explicitQueue
                } else if (sortedSameFolder.isNotEmpty()) {
                    if (sortedSameFolder.none { it.id == item.id }) {
                        sortedSameFolder + item
                    } else {
                        sortedSameFolder
                    }
                } else {
                    listOf(item)
                }

                _uiState.update {
                    it.copy(
                        mediaItem = item,
                        currentPosition = startPos,
                        forceAudioMode = if (item.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(item)

                // Subtitle discovery is launched concurrently without blocking playback start
                viewModelScope.launch(ioDispatcher) {
                    if (!item.isAudio) {
                        autoDetectExternalSubtitles(item.path.ifBlank { item.uri })
                    }
                }

                playbackEngine.load(item, queueToLoad, startPos)
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    playbackEngine.play()
                }
                return@launch
            }

            if (isDirectUri || isDirectPath) {
                val resolved = if (context != null) {
                    org.lumio.core.platform.util.UriMetadataResolver.resolve(context, mediaItemId, callerMimeType)
                } else null

                val directItem = resolved?.mediaItem ?: run {
                    val effectiveUri = if (isDirectPath) "file://$mediaItemId" else mediaItemId
                    val localPath = if (isDirectPath) mediaItemId else if (effectiveUri.startsWith("file://")) effectiveUri.removePrefix("file://") else null
                    val fileName = try {
                        android.net.Uri.parse(effectiveUri).lastPathSegment
                            ?.substringAfterLast('/')
                    } catch (e: Exception) {
                        null
                    } ?: (localPath?.substringAfterLast('/') ?: "Media")

                    val displayName = fileName.substringBeforeLast('.')
                    val isAudioGuess = isAudioFileName(fileName)
                    val cleanEffectiveUri = effectiveUri.substringBefore('?')
                    val detectedMime = when {
                        cleanEffectiveUri.endsWith(".m3u8", ignoreCase = true) || effectiveUri.contains(".m3u8") -> "application/x-mpegURL"
                        cleanEffectiveUri.endsWith(".mpd", ignoreCase = true) || effectiveUri.contains(".mpd") -> "application/dash+xml"
                        cleanEffectiveUri.startsWith("rtsp://", ignoreCase = true) -> "application/x-rtsp"
                        isAudioGuess -> "audio/*"
                        else -> "video/*"
                    }
                    MediaItem(
                        id = mediaItemId,
                        title = if (displayName.isNotBlank()) displayName else fileName,
                        uri = effectiveUri,
                        path = localPath ?: "",
                        mimeType = detectedMime,
                    )
                }

                val savedPos = if (directItem.isAudio) null else {
                    mediaRepository.getPlaybackPosition(directItem.id).first()
                        ?: (if (directItem.path.isNotBlank()) mediaRepository.getPlaybackPosition(directItem.path).first() else null)
                        ?: (if (directItem.uri.isNotBlank()) mediaRepository.getPlaybackPosition(directItem.uri).first() else null)
                        ?: mediaRepository.getPlaybackPosition(mediaItemId).first()
                }
                val effectiveDur = if (directItem.durationMs > 0L) directItem.durationMs else (savedPos?.durationMs ?: 0L)
                val qualifiesForResume = shouldRememberPosition(directItem, effectiveDur)
                val startPos = if (startOver) {
                    Duration.ZERO
                } else if (qualifiesForResume && savedPos != null) {
                    // Smart Context Rewind (3 seconds) to smoothly restore comprehension without mid-syllable abrupt cuts
                    val rewindTargetMs = (savedPos.positionMs - 3_000L).coerceAtLeast(0L)
                    rewindTargetMs.milliseconds
                } else {
                    Duration.ZERO
                }
                val prefs = userDataRepository.userPreferences.first()
                val minPercent = prefs.playback.resumeMinPercent / 100f
                val maxPercent = prefs.playback.resumeMaxPercent / 100f
                val minPosMs = ((effectiveDur * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                val maxPosMs = if (effectiveDur > 0L) (effectiveDur * maxPercent).toLong() else Long.MAX_VALUE
                val shouldShowResume = !startOver && !suppressResumePrompt && qualifiesForResume && savedPos != null &&
                    savedPos.positionMs >= minPosMs &&
                    savedPos.positionMs <= maxPosMs &&
                    (effectiveDur <= 0L || savedPos.positionMs < effectiveDur - 15_000L)
                if (shouldShowResume) {
                    savedPos?.let { pos ->
                        _uiState.update { it.copy(resumePromptPositionMs = pos.positionMs) }
                    }
                    resumePromptJob?.cancel()
                    resumePromptJob = viewModelScope.launch {
                        delay(5000L)
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                } else {
                    _uiState.update { it.copy(resumePromptPositionMs = null) }
                }

                val directQueue = resolved?.siblingQueue?.takeIf { it.isNotEmpty() } ?: listOf(directItem)

                currentMediaItem = directItem
                _uiState.update {
                    it.copy(
                        mediaItem = directItem,
                        currentPosition = startPos,
                        forceAudioMode = if (directItem.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(directItem)
                viewModelScope.launch(ioDispatcher) {
                    if (!directItem.isAudio) {
                        if (resolved != null && resolved.potentialSubtitlePaths.isNotEmpty()) {
                            resolved.potentialSubtitlePaths.forEach { subPath ->
                                autoDetectExternalSubtitles(subPath)
                            }
                        } else {
                            autoDetectExternalSubtitles(directItem.path.ifBlank { directItem.uri })
                        }
                    }
                }
                playbackEngine.load(directItem, directQueue, startPos)
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    playbackEngine.play()
                }
                return@launch
            }

            val uri = mediaRepository.getMediaUri(mediaItemId).first()
            if (!uri.isNullOrBlank()) {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = uri)
                currentMediaItem = fallbackItem
                _uiState.update {
                    it.copy(
                        mediaItem = fallbackItem,
                        forceAudioMode = if (fallbackItem.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(fallbackItem)
                if (!fallbackItem.isAudio) {
                    autoDetectExternalSubtitles(fallbackItem.path.ifBlank { fallbackItem.uri })
                }
                playbackEngine.load(fallbackItem, listOf(fallbackItem), Duration.ZERO)
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    playbackEngine.play()
                }
            } else {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = mediaItemId)
                currentMediaItem = fallbackItem
                _uiState.update {
                    it.copy(
                        mediaItem = fallbackItem,
                        forceAudioMode = if (fallbackItem.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(fallbackItem)
                if (!fallbackItem.isAudio) {
                    autoDetectExternalSubtitles(fallbackItem.path.ifBlank { fallbackItem.uri })
                }
                playbackEngine.load(fallbackItem, listOf(fallbackItem), Duration.ZERO)
                if (castPlaybackManager?.isCastConnected?.value == true) {
                    playbackEngine.pause()
                    startCastingCurrentMedia()
                } else {
                    playbackEngine.play()
                }
            }
        }
    }

    fun attachVideoOutput(output: Any) {
        if (!_uiState.value.forceAudioMode) {
            playbackEngine.attachVideoOutput(output)
        }
    }

    fun detachVideoOutput() {
        playbackEngine.detachVideoOutput()
    }

    fun onExternalDisplayConnected(displayName: String, presentationOutput: Any) {
        _uiState.update {
            it.copy(
                isExternalDisplayConnected = true,
                externalDisplayName = displayName,
            )
        }
        attachVideoOutput(presentationOutput)
    }

    fun onExternalDisplayDisconnected(localPlayerView: Any?) {
        _uiState.update {
            it.copy(
                isExternalDisplayConnected = false,
                externalDisplayName = null,
            )
        }
        if (localPlayerView != null) {
            attachVideoOutput(localPlayerView)
        } else {
            detachVideoOutput()
        }
    }

    fun toggleAudioMode() {
        val newMode = !_uiState.value.forceAudioMode
        playbackEngine.setAudioOnlyMode(newMode)
        if (newMode) {
            detachVideoOutput()
        }
        _uiState.update {
            it.copy(
                forceAudioMode = newMode,
                subtitleNotificationMessage = if (newMode) "Audio-only playback active" else "Video playback active",
            )
        }
    }

    fun setAudioMode(enabled: Boolean, showNotification: Boolean = false) {
        playbackEngine.setAudioOnlyMode(enabled)
        if (enabled) {
            detachVideoOutput()
        }
        _uiState.update {
            it.copy(
                forceAudioMode = enabled,
                subtitleNotificationMessage = if (showNotification) {
                    if (enabled) "Audio-only playback active" else "Video playback active"
                } else null,
            )
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.isCastingMedia) {
            val cpm = castPlaybackManager ?: return
            if (_uiState.value.isPlaying) {
                cpm.pause()
            } else {
                cpm.play()
            }
            return
        }

        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(playWhenReady = false) }
            playbackEngine.pause()
            cancelControlsHide()
        } else {
            _uiState.update { it.copy(playWhenReady = true) }
            playbackEngine.play()
            scheduleControlsHide()
        }
    }

    fun play() {
        if (_uiState.value.isCastingMedia) {
            castPlaybackManager?.play()
            return
        }
        _uiState.update { it.copy(playWhenReady = true) }
        playbackEngine.play()
        scheduleControlsHide()
    }

    fun pause() {
        if (_uiState.value.isCastingMedia) {
            castPlaybackManager?.pause()
            return
        }
        _uiState.update { it.copy(playWhenReady = false) }
        playbackEngine.pause()
        cancelControlsHide()
    }

    fun seekTo(position: Duration, fastSync: Boolean = false) {
        if (_uiState.value.isCastingMedia) {
            val targetMs = position.inWholeMilliseconds
            preSeekCastPositionMs = _uiState.value.currentPosition.inWholeMilliseconds
            pendingCastSeekTargetMs = targetMs
            castSeekTimeoutMs = System.currentTimeMillis() + 2500L
            _uiState.update { it.copy(currentPosition = position) }
            if (!fastSync) {
                castPlaybackManager?.seekTo(targetMs)
            }
            return
        }
        _uiState.update { it.copy(currentPosition = position, error = null) }
        playbackEngine.seekTo(position, fastSync)
        updateActiveSubtitleCue(position)
        scheduleControlsHide()
    }

    fun seekBy(delta: Duration, fastSync: Boolean = false) {
        val dur = if (_uiState.value.duration > Duration.ZERO) {
            _uiState.value.duration
        } else {
            val itemDur = currentMediaItem?.durationMs ?: 0L
            if (itemDur > 0L) itemDur.milliseconds else Duration.INFINITE
        }
        // While casting the local engine is paused, so its clock is frozen at the pre-cast
        // position. Relative seeks must be anchored to the receiver's clock (or the pending
        // optimistic target during rapid taps) instead.
        val currentPos = if (_uiState.value.isCastingMedia) {
            if (castSeekDebounceJob?.isActive == true || pendingCastSeekTargetMs != null) {
                _uiState.value.currentPosition
            } else {
                castPlaybackManager?.remotePositionMs?.value?.milliseconds
                    ?: _uiState.value.currentPosition
            }
        } else {
            playbackEngine.position.value
        }
        val newPos = (currentPos + delta).coerceIn(Duration.ZERO, dur)
        if (_uiState.value.isCastingMedia) {
            val targetMs = newPos.inWholeMilliseconds
            preSeekCastPositionMs = _uiState.value.currentPosition.inWholeMilliseconds
            pendingCastSeekTargetMs = targetMs
            castSeekTimeoutMs = System.currentTimeMillis() + 2500L
            _uiState.update { it.copy(currentPosition = newPos) }
            if (!fastSync) {
                castSeekDebounceJob?.cancel()
                castSeekDebounceJob = viewModelScope.launch {
                    delay(150L)
                    castPlaybackManager?.seekTo(targetMs)
                }
            }
            return
        }
        seekTo(newPos, fastSync)
    }

    fun setSpeed(speed: Float) {
        if (_uiState.value.isCastingMedia) {
            castPlaybackManager?.setPlaybackRate(speed)
        } else {
            playbackEngine.setSpeed(speed)
        }
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun selectAudioTrack(trackId: String) {
        playbackEngine.selectAudioTrack(trackId)
    }

    fun selectSubtitleTrack(trackId: String?) {
        resetControlsHideTimer()
        if (trackId == null || trackId == "off") {
            playbackEngine.selectSubtitleTrack(null)
            _uiState.update {
                it.copy(
                    isExternalSubtitleActive = false,
                    activeSubtitleCueText = null,
                    activeSubtitleCueBitmap = null,
                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = null),
                )
            }
            return
        }

        val isExt = _externalSubtitleTracks.any { it.id == trackId }
        if (isExt) {
            _externalSubtitleCues = _externalSubtitleCuesMap[trackId] ?: emptyList()
            playbackEngine.selectSubtitleTrack(null)
            _uiState.update {
                it.copy(
                    isExternalSubtitleActive = true,
                    activeSubtitleCueBitmap = null,
                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = trackId),
                )
            }
            updateActiveSubtitleCue(playbackEngine.position.value)
        } else {
            playbackEngine.selectSubtitleTrack(trackId)
            _uiState.update {
                it.copy(
                    isExternalSubtitleActive = false,
                    activeSubtitleCueText = playbackEngine.currentCuesText.value,
                    activeSubtitleCueBitmap = playbackEngine.currentCueBitmap.value as? android.graphics.Bitmap,
                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = trackId),
                )
            }
        }
    }

    private var _lastNonOffSubtitleTrackId: String? = null

    fun toggleSubtitles() {
        val current = _uiState.value.tracksState.selectedSubtitleTrackId
        if (current != null && current != "off") {
            _lastNonOffSubtitleTrackId = current
            selectSubtitleTrack(null)
        } else {
            val candidate = _lastNonOffSubtitleTrackId
                ?: _uiState.value.tracksState.subtitleTracks.firstOrNull()?.id
                ?: _externalSubtitleTracks.firstOrNull()?.id
            if (candidate != null) {
                selectSubtitleTrack(candidate)
            } else {
                showSheet(ActiveSheet.SUBTITLE_TRACKS)
            }
        }
    }

    fun selectSecondarySubtitleTrack(trackId: String?) {
        if (trackId == null || trackId == "off") {
            _secondarySubtitleCues = emptyList()
            _uiState.update {
                it.copy(
                    selectedSecondarySubtitleTrackId = null,
                    activeSecondarySubtitleCueText = null,
                )
            }
            return
        }
        val cues = _externalSubtitleCuesMap[trackId] ?: emptyList()
        _secondarySubtitleCues = cues
        _uiState.update {
            it.copy(selectedSecondarySubtitleTrackId = trackId)
        }
        updateActiveSubtitleCue(playbackEngine.position.value)
    }

    fun loadExternalSubtitle(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch(ioDispatcher) {
            try {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                } catch (_: Exception) {}

                var displayName: String? = null
                if (uri.scheme == "content") {
                    context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIndex != -1) displayName = cursor.getString(nameIndex)
                        }
                    }
                }
                if (displayName == null) {
                    displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "External Subtitle"
                }

                val ext = displayName?.substringAfterLast('.', "")?.lowercase() ?: ""
                if (ext !in setOf("srt", "vtt", "ass", "ssa")) {
                    _uiState.update {
                        it.copy(subtitleNotificationMessage = "Unsupported format (.$ext). Please select .srt, .vtt, or .ass file.")
                    }
                    return@launch
                }

                val stream = context.contentResolver.openInputStream(uri) ?: return@launch
                val charset = runCatching { java.nio.charset.Charset.forName(_uiState.value.subtitleEncoding) }
                    .getOrDefault(Charsets.UTF_8)
                val cues = subtitleParser.parse(stream, ext, charset)
                if (cues.isEmpty()) {
                    _uiState.update {
                        it.copy(subtitleNotificationMessage = "No subtitle cues found in file.")
                    }
                    return@launch
                }

                val trackId = "ext_${uri.toString().hashCode()}"
                val trackInfo = org.lumio.core.model.playback.TrackInfo(
                    id = trackId,
                    type = org.lumio.core.model.playback.TrackType.SUBTITLE,
                    label = displayName ?: "External Subtitle",
                    codec = ext.uppercase(),
                    isExternal = true,
                )

                _externalSubtitleCues = cues
                _externalSubtitleCuesMap[trackId] = cues
                _externalSubtitleTracks = (_externalSubtitleTracks.filter { it.id != trackId } + trackInfo)

                _uiState.update { current ->
                    val combinedTracks = current.tracksState.subtitleTracks.filter { it.id != trackId } + trackInfo
                    current.copy(
                        activeExternalSubtitleUri = uri.toString(),
                        activeExternalSubtitleName = displayName,
                        isExternalSubtitleActive = true,
                        tracksState = current.tracksState.copy(
                            subtitleTracks = combinedTracks,
                            selectedSubtitleTrackId = trackId,
                        ),
                        subtitleNotificationMessage = "Loaded $displayName",
                    )
                }
                playbackEngine.selectSubtitleTrack(null)
                updateActiveSubtitleCue(playbackEngine.position.value)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(subtitleNotificationMessage = "Failed to load subtitle: ${e.message}")
                }
            }
        }
    }

    fun searchOnlineSubtitles(query: String? = null, language: String = "en") {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isSearchingOnlineSubtitles = true, onlineSubtitlesError = null) }
            val mediaItem = _uiState.value.mediaItem
            val searchQuery = query?.ifBlank { null } ?: mediaItem?.title
            val localPath = mediaItem?.path
            val movieHash = if (!localPath.isNullOrBlank()) {
                val file = java.io.File(localPath)
                if (file.exists()) org.lumio.media.subtitles.OpenSubtitlesHasher.computeHash(file) else null
            } else null

            val result = openSubtitlesService.search(
                query = searchQuery,
                movieHash = movieHash,
                language = language,
            )

            result.fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            isSearchingOnlineSubtitles = false,
                            onlineSubtitles = items,
                            onlineSubtitlesError = if (items.isEmpty()) "No subtitles found for \"$searchQuery\"." else null,
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingOnlineSubtitles = false,
                            onlineSubtitles = emptyList(),
                            onlineSubtitlesError = err.localizedMessage ?: "Failed to query OpenSubtitles",
                        )
                    }
                },
            )
        }
    }

    fun downloadAndApplySubtitle(
        context: android.content.Context,
        subtitle: org.lumio.media.subtitles.RemoteSubtitle,
    ) {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(subtitleNotificationMessage = "Downloading subtitle: ${subtitle.release}...") }
            val cacheDir = java.io.File(context.cacheDir, "online_subtitles")
            val targetFile = java.io.File(cacheDir, "${subtitle.id}.${subtitle.format}")
            val downloadResult = openSubtitlesService.downloadSubtitle(subtitle.downloadUrl, targetFile)

            downloadResult.fold(
                onSuccess = { downloadedFile ->
                    val uri = android.net.Uri.fromFile(downloadedFile)
                    loadExternalSubtitle(context, uri)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(subtitleNotificationMessage = "Download failed: ${err.localizedMessage}")
                    }
                },
            )
        }
    }

    private fun resolveFilePathFromContentUri(uriString: String): String? {
        val appContext = context ?: return null
        val uri = runCatching { android.net.Uri.parse(uriString) }.getOrNull() ?: return null
        val resolver = appContext.contentResolver
        val projection = arrayOf(android.provider.MediaStore.MediaColumns.DATA)
        return runCatching {
            resolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.MediaStore.MediaColumns.DATA)
                    if (idx != -1 && !cursor.isNull(idx)) {
                        cursor.getString(idx)
                    } else null
                } else null
            }
        }.getOrNull()
    }

    private suspend fun autoDetectExternalSubtitles(videoPathOrUri: String) {
        if (videoPathOrUri.isBlank()) return
        val rawPath = if (videoPathOrUri.startsWith("file://")) {
            videoPathOrUri.removePrefix("file://")
        } else if (videoPathOrUri.startsWith("/")) {
            videoPathOrUri
        } else if (videoPathOrUri.startsWith("content://")) {
            resolveFilePathFromContentUri(videoPathOrUri) ?: return
        } else {
            return
        }

        withContext(ioDispatcher) {
            try {
                val videoFile = File(rawPath)
                val parent = videoFile.parentFile ?: return@withContext
                if (!parent.exists() || !parent.isDirectory) return@withContext

                val videoStem = videoFile.nameWithoutExtension.lowercase()
                val candidateFiles = parent.listFiles { f ->
                    if (!f.isFile || !f.canRead()) return@listFiles false
                    val ext = f.extension.lowercase()
                    if (ext !in setOf("srt", "vtt", "ass", "ssa")) return@listFiles false
                    val fStem = f.nameWithoutExtension.lowercase()
                    fStem == videoStem || fStem.startsWith("$videoStem.") || fStem.startsWith("$videoStem-") || fStem.startsWith("${videoStem}_")
                } ?: emptyArray()

                val charset = runCatching { java.nio.charset.Charset.forName(_uiState.value.subtitleEncoding) }
                    .getOrDefault(Charsets.UTF_8)
                for (subFile in candidateFiles) {
                    try {
                        val ext = subFile.extension.lowercase()
                        val cues = subFile.inputStream().use { stream ->
                            subtitleParser.parse(stream, ext, charset)
                        }
                        if (cues.isNotEmpty()) {
                            val trackId = "ext_auto_${subFile.absolutePath.hashCode()}"
                            val trackInfo = org.lumio.core.model.playback.TrackInfo(
                                id = trackId,
                                type = org.lumio.core.model.playback.TrackType.SUBTITLE,
                                label = subFile.name,
                                codec = ext.uppercase(),
                                isExternal = true,
                            )
                            _externalSubtitleCuesMap[trackId] = cues
                            _externalSubtitleTracks = (_externalSubtitleTracks.filter { it.id != trackId } + trackInfo)

                            val shouldAutoSelect = _uiState.value.tracksState.selectedSubtitleTrackId == null
                            _uiState.update { current ->
                                val combinedTracks = current.tracksState.subtitleTracks.filter { it.id != trackId } + trackInfo
                                current.copy(
                                    tracksState = current.tracksState.copy(
                                        subtitleTracks = combinedTracks,
                                        selectedSubtitleTrackId = if (shouldAutoSelect) trackId else current.tracksState.selectedSubtitleTrackId,
                                    ),
                                    isExternalSubtitleActive = if (shouldAutoSelect) true else current.isExternalSubtitleActive,
                                    activeExternalSubtitleUri = if (shouldAutoSelect) subFile.absolutePath else current.activeExternalSubtitleUri,
                                    activeExternalSubtitleName = if (shouldAutoSelect) subFile.name else current.activeExternalSubtitleName,
                                )
                            }
                            if (shouldAutoSelect) {
                                _externalSubtitleCues = cues
                                playbackEngine.selectSubtitleTrack(null)
                                updateActiveSubtitleCue(playbackEngine.position.value)
                            }
                        }
                    } catch (e: Throwable) {
                        android.util.Log.w("PlayerViewModel", "Failed to parse auto-detected subtitle ${subFile.name}", e)
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.w("PlayerViewModel", "Error auto-detecting subtitles: ${e.message}")
            }
        }
    }

    fun clearSubtitleNotification() {
        _uiState.update { it.copy(subtitleNotificationMessage = null) }
    }

    fun setSubtitleDelay(delayMs: Long) {
        val clamped = delayMs.coerceIn(-10_000L, 10_000L)
        _uiState.update { it.copy(subtitleDelayMs = clamped) }
        playbackEngine.setSubtitleDelay(clamped)
        updateActiveSubtitleCue(playbackEngine.position.value)
    }

    fun adjustSubtitleDelay(deltaMs: Long) {
        setSubtitleDelay(_uiState.value.subtitleDelayMs + deltaMs)
    }

    fun resetSubtitleDelay() {
        setSubtitleDelay(0L)
    }

    fun setAudioDelay(delayMs: Long) {
        val clamped = delayMs.coerceIn(-1000L, 1000L)
        _uiState.update { it.copy(audioDelayMs = clamped) }
        playbackEngine.setAudioDelay(clamped)
    }

    fun adjustAudioDelay(deltaMs: Long) {
        setAudioDelay(_uiState.value.audioDelayMs + deltaMs)
    }

    fun resetAudioDelay() {
        setAudioDelay(0L)
    }

    fun toggleABRepeat() {
        resetControlsHideTimer()
        val current = playbackEngine.position.value
        val start = _uiState.value.abRepeatStart
        val end = _uiState.value.abRepeatEnd
        when {
            start == null -> {
                _uiState.update { it.copy(abRepeatStart = current, abRepeatEnd = null) }
            }
            end == null -> {
                if (current > start) {
                    _uiState.update { it.copy(abRepeatEnd = current) }
                } else {
                    _uiState.update { it.copy(abRepeatStart = current, abRepeatEnd = start) }
                }
            }
            else -> {
                _uiState.update { it.copy(abRepeatStart = null, abRepeatEnd = null) }
            }
        }
    }

    fun clearABRepeat() {
        _uiState.update { it.copy(abRepeatStart = null, abRepeatEnd = null) }
    }

    fun stepFrame(direction: Int) {
        val fps = _uiState.value.mediaItem?.frameRate ?: 24.0f
        val frameDeltaMs = (1000f / fps.coerceIn(12f, 120f)).toLong().coerceIn(8L, 85L)
        val newPos = (playbackEngine.position.value.inWholeMilliseconds + (direction * frameDeltaMs))
            .coerceIn(0L, _uiState.value.duration.inWholeMilliseconds)
        seekTo(newPos.milliseconds)
    }

    fun toggleDialogueClarity() {
        val current = _uiState.value.equalizerState.isDialogueClarityEnabled
        equalizerController?.setDialogueClarity(!current)
    }

    fun toggleVolumeLeveling() {
        val current = _uiState.value.equalizerState.isVolumeLevelingEnabled
        equalizerController?.setVolumeLeveling(!current)
    }

    fun captureScreenshot(context: Context) {
        val mediaItem = _uiState.value.mediaItem
        val currentPositionMs = playbackEngine.position.value.inWholeMilliseconds
        viewModelScope.launch {
            org.lumio.feature.player.util.PlayerMediaExporter.captureScreenshot(
                context = context,
                mediaItem = mediaItem,
                currentPositionMs = currentPositionMs,
                onFeedback = { feedback -> _uiState.update { it.copy(screenshotFeedback = feedback) } },
            )
        }
    }

    fun recordGif(context: Context) {
        val mediaItem = _uiState.value.mediaItem
        val currentPositionMs = playbackEngine.position.value.inWholeMilliseconds
        viewModelScope.launch {
            org.lumio.feature.player.util.PlayerMediaExporter.recordGif(
                context = context,
                mediaItem = mediaItem,
                currentPositionMs = currentPositionMs,
                onFeedback = { feedback -> _uiState.update { it.copy(screenshotFeedback = feedback) } },
            )
        }
    }

    fun toggleQuickAction(action: PlayerQuickAction) {
        _uiState.update { current ->
            val list = current.quickActions.toMutableList()
            if (list.contains(action)) {
                if (list.size > 1) {
                    list.remove(action)
                }
            } else {
                if (list.size >= 5) {
                    list.removeAt(list.size - 1)
                }
                list.add(action)
            }
            current.copy(quickActions = list)
        }
    }

    fun setSubtitleSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _uiState.update { it.copy(subtitleSpeed = clamped) }
        updateActiveSubtitleCue(playbackEngine.position.value)
    }

    fun updateSubtitleStyle(transform: (org.lumio.feature.player.model.SubtitleStyleConfig) -> org.lumio.feature.player.model.SubtitleStyleConfig) {
        val updated = transform(_uiState.value.subtitleStyle)
        _uiState.update { it.copy(subtitleStyle = updated) }
        persistSubtitleStyle(updated)
    }

    fun setSubtitleFontSize(sizeSp: Int) = updateSubtitleStyle { it.copy(fontSizeSp = sizeSp) }
    fun setSubtitleScale(scale: Float) = updateSubtitleStyle { it.copy(scale = scale) }
    fun setSubtitleColor(color: org.lumio.feature.player.model.SubtitleColor) = updateSubtitleStyle { it.copy(color = color) }
    fun setSubtitleOpacity(opacity: Float) = updateSubtitleStyle { it.copy(opacity = opacity) }
    fun setSubtitleBackground(background: org.lumio.feature.player.model.SubtitleBackground) = updateSubtitleStyle { it.copy(background = background) }
    fun setSubtitleEdgeType(edgeType: org.lumio.feature.player.model.SubtitleEdgeType) = updateSubtitleStyle { it.copy(edgeType = edgeType) }
    fun setSubtitleHorizontalAlignment(alignment: org.lumio.feature.player.model.SubtitleHorizontalAlignment) = updateSubtitleStyle { it.copy(horizontalAlignment = alignment) }
    fun setSubtitleVerticalPlacement(placement: org.lumio.feature.player.model.SubtitleVerticalPlacement) = updateSubtitleStyle { it.copy(verticalPlacement = placement) }
    fun setSubtitleVerticalOffset(percent: Int) = updateSubtitleStyle { it.copy(verticalOffsetPercent = percent.coerceIn(0, 100)) }

    private fun persistSubtitleStyle(style: org.lumio.feature.player.model.SubtitleStyleConfig) {
        viewModelScope.launch {
            userDataRepository.setSubtitlePreferences(
                org.lumio.data.datastore.model.SubtitlePreferences(
                    fontSizeSp = style.fontSizeSp,
                    scale = style.scale,
                    fontColorHex = style.color.colorHex,
                    opacity = style.opacity,
                    backgroundType = style.background.label,
                    edgeType = style.edgeType.label,
                    horizontalAlignment = style.horizontalAlignment.label,
                    verticalPlacement = style.verticalPlacement.label,
                    verticalOffsetPercent = style.verticalOffsetPercent,
                )
            )
        }
    }

    private fun updateActiveSubtitleCue(position: Duration) {
        val posMs = position.inWholeMilliseconds
        val delayMs = _uiState.value.subtitleDelayMs
        val speed = _uiState.value.subtitleSpeed
        val effectiveTimeMs = ((posMs - delayMs) * speed).toLong()

        // Primary subtitle cue: only update if external subtitle is active
        // Embedded subtitles are driven continuously by playbackEngine.currentCuesText
        if (_uiState.value.isExternalSubtitleActive) {
            if (_externalSubtitleCues.isNotEmpty()) {
                val cue = subtitleParser.findActiveCue(_externalSubtitleCues, effectiveTimeMs)
                val text = cue?.text
                if (_uiState.value.activeSubtitleCueText != text) {
                    _uiState.update { it.copy(activeSubtitleCueText = text) }
                }
            } else if (_uiState.value.activeSubtitleCueText != null) {
                _uiState.update { it.copy(activeSubtitleCueText = null) }
            }
        }

        // Secondary bilingual subtitle cue (Top)
        if (_uiState.value.selectedSecondarySubtitleTrackId != null) {
            if (_secondarySubtitleCues.isNotEmpty()) {
                val cue = subtitleParser.findActiveCue(_secondarySubtitleCues, effectiveTimeMs)
                val text = cue?.text
                if (_uiState.value.activeSecondarySubtitleCueText != text) {
                    _uiState.update { it.copy(activeSecondarySubtitleCueText = text) }
                }
            } else if (_uiState.value.activeSecondarySubtitleCueText != null) {
                _uiState.update { it.copy(activeSecondarySubtitleCueText = null) }
            }
        }
    }

    /**
     * Applies an explicit user choice. The engine owns the actual decoder state; the UI state is only
     * updated from the engine's flows, so it can never disagree with what is really running.
     */
    fun setDecoderPriority(priority: DecoderPriority, persist: Boolean = true) {
        val activeStage = if (priority == DecoderPriority.SOFTWARE) DecoderPriority.SOFTWARE else DecoderPriority.HARDWARE
        val decoderName = if (priority == DecoderPriority.SOFTWARE) "ffmpeg" else "mediacodec"
        val hudMsg = when (priority) {
            DecoderPriority.AUTO, DecoderPriority.HARDWARE -> "Auto (Hardware)"
            DecoderPriority.SOFTWARE -> "Switched to Software Decoder"
        }
        _uiState.update {
            it.copy(
                error = null,
                decoderPriority = priority,
                activeDecoder = ActiveDecoder(decoderName, activeStage, null),
                hudMessage = hudMsg,
            )
        }
        showHudMessage(hudMsg)
        if (persist) {
            // Persist first: the preferences collector also drives the engine, so applying the engine
            // change before the write completes could be overwritten by a stale emission.
            viewModelScope.launch {
                userDataRepository.setDecoderPriority(priority)
                playbackEngine.setDecoderPriority(priority)
            }
        } else {
            playbackEngine.setDecoderPriority(priority)
        }
    }

    fun cycleDecoderPriority() {
        setDecoderPriority(_uiState.value.decoderPriority.opposite)
        resetControlsHideTimer()
    }

    fun toggleControlsVisibility() {
        if (_uiState.value.isLocked || _uiState.value.isInPipMode) return
        val newVisibility = !_uiState.value.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = newVisibility) }
        if (newVisibility && _uiState.value.isPlaying) {
            scheduleControlsHide()
        } else {
            cancelControlsHide()
        }
    }

    fun setPipMode(isInPip: Boolean) {
        _uiState.update { current ->
            current.copy(
                isInPipMode = isInPip,
                isControlsVisible = if (isInPip) false else current.isControlsVisible,
                activeSheet = if (isInPip) ActiveSheet.NONE else current.activeSheet,
                resumePromptPositionMs = if (isInPip) null else current.resumePromptPositionMs,
            )
        }
        if (isInPip) {
            cancelControlsHide()
            resumePromptJob?.cancel()
        }
    }

    fun prepareForPip() {
        _uiState.update {
            it.copy(
                isInPipMode = true,
                isControlsVisible = false,
                activeSheet = ActiveSheet.NONE,
                resumePromptPositionMs = null,
            )
        }
        cancelControlsHide()
        resumePromptJob?.cancel()
    }

    fun toggleLock() {
        val newLocked = !_uiState.value.isLocked
        _uiState.update { it.copy(isLocked = newLocked, isControlsVisible = !newLocked) }
    }

    fun toggleRemainingTime() {
        _uiState.update { it.copy(showRemainingTime = !it.showRemainingTime) }
        resetControlsHideTimer()
    }

    private var hudMessageJob: kotlinx.coroutines.Job? = null
    fun showHudMessage(message: String) {
        hudMessageJob?.cancel()
        hudMessageJob = viewModelScope.launch {
            _uiState.update { it.copy(hudMessage = message) }
            delay(1800L)
            _uiState.update { it.copy(hudMessage = null) }
        }
    }

    fun resetControlsHideTimer() {
        if (_uiState.value.isControlsVisible && _uiState.value.isPlaying && !_uiState.value.isInPipMode) {
            scheduleControlsHide()
        }
    }

    fun cycleResizeMode() {
        val cycleModes = listOf(
            VideoResizeMode.ORIGINAL,
            VideoResizeMode.CROP,
            VideoResizeMode.FILL,
            VideoResizeMode.RATIO_16_9,
            VideoResizeMode.RATIO_4_3,
        )
        val currentIdx = cycleModes.indexOf(_uiState.value.resizeMode)
        val nextMode = if (currentIdx >= 0) {
            cycleModes[(currentIdx + 1) % cycleModes.size]
        } else {
            VideoResizeMode.ORIGINAL
        }
        setResizeMode(nextMode)
        val modeLabel = when (nextMode) {
            VideoResizeMode.ORIGINAL -> "Original (100%)"
            VideoResizeMode.CROP -> "Zoom (Crop to Fill)"
            VideoResizeMode.FILL -> "Stretch (Fill Screen)"
            VideoResizeMode.RATIO_16_9 -> "16:9 Widescreen"
            VideoResizeMode.RATIO_4_3 -> "4:3 Standard"
            VideoResizeMode.FIT -> "Fit to Screen"
        }
        showHudMessage("Aspect Ratio: $modeLabel")
        resetControlsHideTimer()
    }

    fun setResizeMode(mode: VideoResizeMode) {
        _uiState.update {
            it.copy(
                resizeMode = mode,
                zoomResetTrigger = it.zoomResetTrigger + 1L,
            )
        }
        resetControlsHideTimer()
    }

    fun resetZoom() {
        _uiState.update { it.copy(zoomResetTrigger = it.zoomResetTrigger + 1L) }
    }

    fun setSleepTimer(minutes: Int?) {
        _uiState.update { it.copy(sleepTimerRemainingMinutes = minutes) }
        playbackEngine.setSleepTimer(minutes)
    }

    fun showSheet(sheet: ActiveSheet) {
        if (_uiState.value.isInPipMode) return
        _uiState.update { it.copy(activeSheet = sheet) }
        cancelControlsHide()
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
        if (_uiState.value.isPlaying && !_uiState.value.isInPipMode) scheduleControlsHide()
    }

    fun setMenuOpen(isOpen: Boolean) {
        if (isOpen) {
            cancelControlsHide()
        } else {
            if (_uiState.value.isPlaying && !_uiState.value.isInPipMode) scheduleControlsHide()
        }
    }

    companion object {
        var lastSessionBrightness: Float? = null

        private const val CAST_VOLUME_STEP = 0.1f
    }

    fun onBrightnessChanged(percent: Float?) {
        if (percent != null) {
            val clamped = percent.coerceIn(-0.50f, 1.0f)
            lastSessionBrightness = clamped
            _uiState.update { it.copy(brightnessPercent = clamped, currentBrightness = clamped) }
        } else {
            _uiState.update {
                if ((it.currentBrightness ?: 0f) < 0f) {
                    it.copy(brightnessPercent = null, currentBrightness = null)
                } else {
                    it.copy(brightnessPercent = null)
                }
            }
        }
    }

    fun onVolumeChanged(percent: Float?) {
        if (percent != null) {
            val maxVol = (_uiState.value.volumeBoostLimit / 100f).coerceAtLeast(1.0f)
            val clamped = percent.coerceIn(0f, maxVol)
            val sysVol = clamped.coerceAtMost(1.0f)
            val boostGain = if (clamped > 1.0f) {
                ((clamped - 1.0f) * 1200).toInt().coerceIn(0, 1200)
            } else {
                0
            }
            _uiState.update {
                it.copy(
                    volumePercent = clamped,
                    currentVolume = clamped,
                    systemVolume = sysVol,
                    isMuted = clamped <= 0.001f,
                )
            }
            if (_uiState.value.isCastingMedia) {
                // Casting: the receiver owns audio. Sending the level to the TV instead of the
                // phone keeps the hardware keys meaningful and the phone stream untouched.
                castPlaybackManager?.setVolume(sysVol)
            } else {
                volumeController?.setVolume(sysVol)
            }
            equalizerController?.setLoudnessGain(boostGain, persist = false)
        } else {
            _uiState.update { it.copy(volumePercent = null) }
            val currentVol = _uiState.value.currentVolume
            val boostGain = if (currentVol > 1.0f) {
                ((currentVol - 1.0f) * 1200).toInt().coerceIn(0, 1200)
            } else {
                0
            }
            equalizerController?.setLoudnessGain(boostGain, persist = true)
        }
    }

    private var volumeKeyDismissJob: kotlinx.coroutines.Job? = null

    fun onHardwareVolumeKey(delta: Float) {
        val maxVol = (_uiState.value.volumeBoostLimit / 100f).coerceAtLeast(1.0f)
        val next = if (_uiState.value.isCastingMedia) {
            // While casting the volume lives on the receiver, so step the cast level instead
            // of the phone's. The local stream volume stays where the user left it.
            (_uiState.value.systemVolume + delta).coerceIn(0f, 1f)
        } else {
            val current = _uiState.value.volumePercent ?: _uiState.value.currentVolume
            (current + delta).coerceIn(0f, maxVol)
        }
        onVolumeChanged(next)

        volumeKeyDismissJob?.cancel()
        volumeKeyDismissJob = viewModelScope.launch {
            delay(1500L)
            onVolumeChanged(null)
        }
    }

    fun setActiveSyncMode(mode: SyncAdjustmentMode?) {
        _uiState.update { it.copy(activeSyncMode = mode) }
    }

    fun adjustActiveSync(deltaMs: Long) {
        when (_uiState.value.activeSyncMode) {
            SyncAdjustmentMode.AUDIO -> adjustAudioDelay(deltaMs)
            SyncAdjustmentMode.SUBTITLE -> adjustSubtitleDelay(deltaMs)
            null -> {}
        }
    }

    fun resetActiveSync() {
        when (_uiState.value.activeSyncMode) {
            SyncAdjustmentMode.AUDIO -> resetAudioDelay()
            SyncAdjustmentMode.SUBTITLE -> resetSubtitleDelay()
            null -> {}
        }
    }

    fun startCastingCurrentMedia() {
        val item = _uiState.value.mediaItem ?: return
        val cpm = castPlaybackManager ?: return
        if (!cpm.isCastConnected.value) return

        val codecCheck = cpm.checkCodecSupport(item)
        if (codecCheck is CastPlaybackManager.CodecSupportResult.Unsupported) {
            _uiState.update { it.copy(subtitleNotificationMessage = codecCheck.reason) }
            return
        }
        if (codecCheck is CastPlaybackManager.CodecSupportResult.Warning) {
            _uiState.update { it.copy(subtitleNotificationMessage = codecCheck.message) }
        }

        val currentPosMs = playbackEngine.position.value.inWholeMilliseconds
        val isEnginePlaying = (playbackEngine.state.value as? PlaybackState.Ready)?.isPlaying == true
        val wasPlaying = _uiState.value.isPlaying || isEnginePlaying || cpm.isRemotePlaying.value

        // Pause local playback
        playbackEngine.pause()

        val started = cpm.startCasting(item, currentPosMs, wasPlaying)
        if (started) {
            // A cast load always starts by buffering on the receiver; seed the flag so the
            // companion view shows progress before the first status callback lands.
            _uiState.update {
                it.copy(
                    isCastingMedia = true,
                    isRemotePlaying = wasPlaying,
                    isRemoteBuffering = true,
                    systemVolume = cpm.remoteVolume.value,
                    isMuted = cpm.remoteVolume.value <= 0.001f,
                )
            }
        } else {
            // The local streaming server could not bind (no LAN address, or the receiver is
            // unreachable). Playback was never handed over, so keep it on the phone and say so
            // instead of leaving the user staring at a screen that silently did nothing.
            playbackEngine.play()
            _uiState.update {
                it.copy(
                    subtitleNotificationMessage =
                        "Can't reach TV — no local network. Playing on this device.",
                )
            }
        }
    }

    fun castSampleMp4() {
        val sampleItem = MediaItem(
            id = "test_sample_mp4",
            title = "Big Buck Bunny (Sample MP4)",
            uri = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            mimeType = "video/mp4",
            durationMs = 596000L,
        )
        val cpm = castPlaybackManager ?: return
        if (!cpm.isCastConnected.value) {
            _uiState.update { it.copy(subtitleNotificationMessage = "Connect to a Cast device first") }
            return
        }
        playbackEngine.pause()
        val started = cpm.startCasting(sampleItem, 0L, true)
        if (started) {
            _uiState.update {
                it.copy(
                    isCastingMedia = true,
                    isRemotePlaying = true,
                    isRemoteBuffering = true,
                    mediaItem = sampleItem,
                    systemVolume = cpm.remoteVolume.value,
                    isMuted = cpm.remoteVolume.value <= 0.001f,
                )
            }
        }
    }

    fun stopCasting() {
        val cpm = castPlaybackManager ?: return
        val remotePosMs = cpm.remotePositionMs.value
        // Capture the receiver's transport state before teardown: a user who paused on the TV
        // and walked away must not have the phone start playing out loud when the session ends.
        val wasRemotePlaying = cpm.isRemotePlaying.value
        cpm.stopCasting()

        _uiState.update { it.copy(isCastingMedia = false, isRemotePlaying = false, isRemoteBuffering = false) }

        if (remotePosMs > 0L) {
            playbackEngine.seekTo(remotePosMs.milliseconds)
        }
        if (wasRemotePlaying) playbackEngine.play()
    }

    fun seekToPreviousSubtitleCue() {
        val cues = if (_externalSubtitleCues.isNotEmpty()) _externalSubtitleCues else _embeddedSubtitleCues
        if (cues.isEmpty()) {
            seekBy(-5000L.milliseconds)
            _uiState.update { it.copy(subtitleNotificationMessage = "Prev: -5s") }
            viewModelScope.launch {
                delay(1500L)
                _uiState.update { it.copy(subtitleNotificationMessage = null) }
            }
            return
        }
        val currentMs = playbackEngine.position.value.inWholeMilliseconds
        val targetCue = cues.lastOrNull { it.startTimeMs < currentMs - 1200L } ?: cues.firstOrNull()
        if (targetCue != null) {
            seekTo(targetCue.startTimeMs.milliseconds)
            val cleanSnippet = targetCue.text.replace(Regex("<[^>]*>"), "").replace("\n", " ").trim().take(32)
            _uiState.update { it.copy(subtitleNotificationMessage = "Prev: $cleanSnippet") }
            viewModelScope.launch {
                delay(1500L)
                _uiState.update { it.copy(subtitleNotificationMessage = null) }
            }
        }
    }

    fun seekToNextSubtitleCue() {
        val cues = if (_externalSubtitleCues.isNotEmpty()) _externalSubtitleCues else _embeddedSubtitleCues
        if (cues.isEmpty()) {
            seekBy(5000L.milliseconds)
            _uiState.update { it.copy(subtitleNotificationMessage = "Next: +5s") }
            viewModelScope.launch {
                delay(1500L)
                _uiState.update { it.copy(subtitleNotificationMessage = null) }
            }
            return
        }
        val currentMs = playbackEngine.position.value.inWholeMilliseconds
        val targetCue = cues.firstOrNull { it.startTimeMs > currentMs + 400L }
        if (targetCue != null) {
            seekTo(targetCue.startTimeMs.milliseconds)
            val cleanSnippet = targetCue.text.replace(Regex("<[^>]*>"), "").replace("\n", " ").trim().take(32)
            _uiState.update { it.copy(subtitleNotificationMessage = "Next: $cleanSnippet") }
            viewModelScope.launch {
                delay(1500L)
                _uiState.update { it.copy(subtitleNotificationMessage = null) }
            }
        }
    }

    fun setSystemVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _uiState.update { it.copy(systemVolume = clamped, currentVolume = clamped, isMuted = clamped <= 0.001f) }
        if (_uiState.value.isCastingMedia) {
            castPlaybackManager?.setVolume(clamped)
        } else {
            volumeController?.setVolume(clamped)
        }
    }

    /**
     * Hardware volume keys and the mute button must move the receiver's volume while casting,
     * not the phone's. Otherwise the user presses volume-up and nothing changes on the TV.
     */
    private fun castVolume(fraction: Float) {
        setSystemVolume(fraction)
    }

    fun toggleMute() {
        if (_uiState.value.isCastingMedia) {
            val target = if (_uiState.value.systemVolume <= 0.001f) lastAudibleCastVolume else 0f
            if (target > 0.001f) lastAudibleCastVolume = target
            castVolume(target)
            return
        }
        volumeController?.toggleMute()
    }

    fun stepVolumeUp() {
        if (_uiState.value.isCastingMedia) {
            castVolume((_uiState.value.systemVolume + CAST_VOLUME_STEP).coerceAtMost(1f))
            return
        }
        volumeController?.stepUp()
    }

    fun stepVolumeDown() {
        if (_uiState.value.isCastingMedia) {
            castVolume((_uiState.value.systemVolume - CAST_VOLUME_STEP).coerceAtLeast(0f))
            return
        }
        volumeController?.stepDown()
    }

    private var lastAudibleCastVolume = 0.5f

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerController?.setEnabled(enabled)
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int) {
        equalizerController?.setBandLevel(bandIndex, levelMb)
    }

    fun selectEqualizerPreset(presetIndex: Int) {
        equalizerController?.selectPreset(presetIndex)
    }

    fun resetEqualizer() {
        equalizerController?.resetToFlat()
    }

    fun setLoudnessGain(gainMb: Int) {
        equalizerController?.setLoudnessGain(gainMb)
    }

    fun setBassBoost(strength: Int) {
        equalizerController?.setBassBoost(strength)
    }

    fun setVirtualizer(strength: Int) {
        equalizerController?.setVirtualizer(strength)
    }

    private var isSeekInFlight = false
    private var pendingSeekPosition: Duration? = null
    private var seekCoalesceJob: kotlinx.coroutines.Job? = null

    fun onSeekPreview(position: Duration?, deltaMs: Long? = null, liveFrame: Boolean = false) {
        if (position == null) {
            seekCoalesceJob?.cancel()
            seekCoalesceJob = null
            pendingSeekPosition = null
            isSeekInFlight = false
            _uiState.update { it.copy(seekPreviewPosition = null, seekPreviewDeltaMs = null) }
            return
        }

        _uiState.update {
            it.copy(
                seekPreviewPosition = position,
                seekPreviewDeltaMs = deltaMs,
                currentPosition = if (it.isCastingMedia) position else it.currentPosition,
                isControlsVisible = if (deltaMs != null) false else it.isControlsVisible,
            )
        }
        if (deltaMs != null) {
            cancelControlsHide()
        }

        if (liveFrame && !_uiState.value.isCastingMedia) {
            if (!isSeekInFlight) {
                isSeekInFlight = true
                playbackEngine.seekTo(position, fastSync = true)
                seekCoalesceJob = viewModelScope.launch {
                    delay(60L)
                    isSeekInFlight = false
                    val latest = pendingSeekPosition
                    if (latest != null) {
                        pendingSeekPosition = null
                        onSeekPreview(latest, deltaMs, liveFrame = true)
                    }
                }
            } else {
                pendingSeekPosition = position
            }
        }
    }

    private fun scheduleControlsHide() {
        cancelControlsHide()
        controlsHideJob = viewModelScope.launch {
            delay(CONTROLS_TIMEOUT_MS)
            if (_uiState.value.seekPreviewPosition == null && _uiState.value.activeSheet == ActiveSheet.NONE) {
                _uiState.update { it.copy(isControlsVisible = false) }
            }
        }
    }

    private fun cancelControlsHide() {
        controlsHideJob?.cancel()
        controlsHideJob = null
    }

    private fun startPeriodicPositionSaver() {
        periodicSaveJob?.cancel()
        periodicSaveJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(POSITION_SAVE_INTERVAL_MS)
                saveCurrentPosition()
            }
        }
    }

    private fun stopPeriodicPositionSaver() {
        periodicSaveJob?.cancel()
        periodicSaveJob = null
    }

    fun toggleDebugOverlay() {
        _uiState.update { it.copy(debugOverlayEnabled = !it.debugOverlayEnabled) }
    }

    private fun shouldRememberPosition(
        item: MediaItem,
        durationMs: Long,
        width: Int? = item.width,
        height: Int? = item.height,
    ): Boolean {
        if (item.isAudio) {
            // Audio files >= 15 minutes (podcasts, audiobooks, DJ sets) remember playback position
            return durationMs >= 15 * 60 * 1000L
        }
        // Allow any video watched past the threshold (min 5s in savePlaybackPositionInternal) to be remembered
        return true
    }

    fun saveCurrentPositionImmediately(): Job {
        return viewModelScope.launch(ioDispatcher) {
            saveCurrentPosition()
        }
    }

    private suspend fun saveCurrentPosition() {
        val item = currentMediaItem ?: return
        val dur = if (_uiState.value.duration > Duration.ZERO) {
            _uiState.value.duration
        } else {
            item.durationMs.milliseconds
        }
        val pos = if (_uiState.value.isCastingMedia) {
            castPlaybackManager?.remotePositionMs?.value?.milliseconds
                ?: _uiState.value.currentPosition
        } else {
            playbackEngine.position.value
        }
        val width = _uiState.value.videoWidth ?: item.width
        val height = _uiState.value.videoHeight ?: item.height
        savePlaybackPositionInternal(
            item = item,
            pos = pos,
            dur = dur,
            width = width,
            height = height,
            speed = _uiState.value.playbackSpeed,
            audioDelay = _uiState.value.audioDelayMs,
            subDelay = _uiState.value.subtitleDelayMs,
        )
    }

    private suspend fun savePlaybackPositionInternal(
        item: MediaItem,
        pos: Duration,
        dur: Duration,
        width: Int?,
        height: Int?,
        speed: Float,
        audioDelay: Long,
        subDelay: Long,
    ) {
        withContext(NonCancellable) {
            try {
                val prefs = userDataRepository.userPreferences.first()
                if (!prefs.privacy.watchHistoryEnabled) return@withContext

                val durMs = dur.inWholeMilliseconds
                val isLongAudio = item.isAudio && durMs >= 15 * 60 * 1000L
                if (item.isAudio && !isLongAudio) return@withContext // Position restore/resume for audio is exclusively for long-form (>15 min)

                if (!shouldRememberPosition(item, durMs, width, height)) return@withContext

                val posMs = pos.inWholeMilliseconds
                val maxPercent = prefs.playback.resumeMaxPercent / 100f
                val minPercent = prefs.playback.resumeMinPercent / 100f
                // If user completed past resumeMaxPercent of the video or reached last 15 seconds (credits roll)
                val isCompleted = durMs > 0L && (posMs >= durMs - 15_000L || (posMs.toFloat() / durMs.toFloat()) >= maxPercent)
                if (isCompleted) {
                    mediaRepository.clearPlaybackPosition(item.id)
                    if (item.path.isNotBlank() && item.path != item.id) {
                        mediaRepository.clearPlaybackPosition(item.path)
                    }
                    return@withContext
                }

                // Intelligently save progress only when watched past resumeMinPercent threshold (min 5s)
                val minWatchedMs = ((durMs * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                if (posMs >= minWatchedMs) {
                    val playbackPos = PlaybackPosition(
                        mediaItemId = item.id,
                        positionMs = posMs,
                        durationMs = durMs,
                        playbackSpeed = speed,
                        audioDelayMs = audioDelay,
                        subtitleDelayMs = subDelay,
                        updatedAt = System.currentTimeMillis(),
                    )
                    // Saved under the item's canonical id only. Every read path
                    // (getPlaybackPosition) resolves the MediaItem first and queries by
                    // `item.id`, so the extra by-path copy was redundant and doubled the
                    // write cost on every save.
                    mediaRepository.savePlaybackPosition(playbackPos)
                }
            } catch (t: Throwable) {
                android.util.Log.w("PlayerViewModel", "Failed to save playback position: ${t.message}")
            }
        }
    }

    fun resumePlayback() {
        val pos = _uiState.value.resumePromptPositionMs ?: return
        resumePromptJob?.cancel()
        _uiState.update { it.copy(resumePromptPositionMs = null, error = null) }
        val currentMs = playbackEngine.position.value.inWholeMilliseconds
        if (kotlin.math.abs(currentMs - pos) > 2000L) {
            seekTo(pos.milliseconds)
        }
        playbackEngine.play()
    }

    fun startOverPlayback() {
        resumePromptJob?.cancel()
        _uiState.update { it.copy(resumePromptPositionMs = null, error = null) }
        seekTo(Duration.ZERO)
        playbackEngine.play()
    }

    fun dismissResumePrompt() {
        resumePromptJob?.cancel()
        _uiState.update { it.copy(resumePromptPositionMs = null) }
    }


    private suspend fun findLyrics(item: MediaItem): Lyrics? {
        // 1. Check persistent offline cache first
        val cached = offlineLyricsStore?.getLyrics(item)
        if (cached != null && !cached.isEmpty) {
            return cached
        }

        // 2. Search local sidecar .lrc files in media folder
        val candidates = mutableListOf<File>()
        val filePath = when {
            item.path.isNotBlank() -> item.path
            item.uri.startsWith("file://") -> item.uri.removePrefix("file://")
            item.id.startsWith("/") -> item.id
            else -> null
        }

        if (filePath != null) {
            val file = File(filePath)
            val parent = file.parentFile
            if (parent != null && parent.isDirectory) {
                val baseName = file.nameWithoutExtension
                candidates.add(File(parent, "$baseName.lrc"))
                candidates.add(File(parent, "$baseName.LRC"))
                if (item.title.isNotBlank()) {
                    candidates.add(File(parent, "${item.title}.lrc"))
                    candidates.add(File(parent, "${item.title}.LRC"))
                }
                if (!item.artist.isNullOrBlank() && item.title.isNotBlank()) {
                    candidates.add(File(parent, "${item.artist} - ${item.title}.lrc"))
                    candidates.add(File(parent, "${item.artist} - ${item.title}.LRC"))
                }

                try {
                    val allLrc = parent.listFiles { f -> f.isFile && f.extension.equals("lrc", ignoreCase = true) }
                    if (allLrc != null) {
                        for (lrc in allLrc) {
                            if (candidates.none { it.absolutePath == lrc.absolutePath }) {
                                if (lrc.nameWithoutExtension.equals(baseName, ignoreCase = true) ||
                                    (item.title.isNotBlank() && lrc.nameWithoutExtension.equals(item.title, ignoreCase = true))
                                ) {
                                    candidates.add(lrc)
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        for (candidate in candidates) {
            if (candidate.exists() && candidate.canRead()) {
                try {
                    val lyrics = lrcParser.parse(candidate.inputStream())
                    if (!lyrics.isEmpty) {
                        offlineLyricsStore?.saveLyrics(item, lyrics)
                        return lyrics
                    }
                } catch (_: Exception) {}
            }
        }

        return null
    }

    fun playNext() {
        currentTargetMediaId = null
        if (castPlaybackManager?.isCastConnected?.value == true) {
            castAdjacentTrack(forward = true)
            return
        }
        playbackEngine.playNext()
    }

    fun playPrevious() {
        currentTargetMediaId = null
        if (castPlaybackManager?.isCastConnected?.value == true) {
            castAdjacentTrack(forward = false)
            return
        }
        playbackEngine.playPrevious()
    }

    /**
     * While casting, the local engine is not driving playback, so skipping must pick the adjacent
     * queue item itself and hand it to the receiver. Without this the phone starts the next video
     * locally while the TV keeps showing the previous one.
     */
    private fun castAdjacentTrack(forward: Boolean) {
        val queue = playbackEngine.queue.value
        if (queue.isEmpty()) return
        val currentId = currentMediaItem?.id
        val index = queue.indexOfFirst { it.id == currentId }
        val targetIndex = if (index < 0) 0 else index + if (forward) 1 else -1
        if (targetIndex !in queue.indices) return
        val target = queue[targetIndex]
        currentTargetMediaId = target.id
        playbackEngine.pause()
        loadMedia(target.id, startOver = true, suppressResumePrompt = true)
    }

    fun toggleShuffle() {
        playbackEngine.toggleShuffle()
    }

    fun toggleRepeat() {
        playbackEngine.toggleRepeat()
    }

    fun playQueueIndex(index: Int) {
        currentTargetMediaId = null
        playbackEngine.playQueueIndex(index)
    }

    fun addToQueue(item: MediaItem) {
        playbackEngine.addToQueue(item)
    }

    fun playNext(item: MediaItem) {
        playbackEngine.playNext(item)
    }

    fun toggleFavorite() {
        val item = _uiState.value.mediaItem ?: return
        viewModelScope.launch {
            mediaRepository.toggleFavorite(item.id)
        }
    }

    fun retryLyrics() {
        val item = _uiState.value.mediaItem
        if (item != null) {
            loadLyricsFor(item, forceOnline = true)
        }
    }

    private fun loadLyricsFor(item: MediaItem, forceOnline: Boolean = false) {
        if (_uiState.value.lyrics != null && currentLyricsItem?.id == item.id && !forceOnline) {
            return
        }
        lyricsJob?.cancel()
        currentLyricsItem = item
        if (!item.isAudio) {
            _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = false) }
            return
        }

        lyricsJob = viewModelScope.launch(ioDispatcher) {
            // 1. Check local/offline sidecar or cached lyrics first (unless forceOnline)
            if (!forceOnline) {
                val localLyrics = findLyrics(item)
                if (localLyrics != null && !localLyrics.isEmpty) {
                    val posMs = playbackEngine.position.value.inWholeMilliseconds
                    val activeIdx = if (localLyrics.lines.isNotEmpty()) {
                        localLyrics.lines.indexOfLast { it.timestampMs <= posMs }
                    } else -1
                    _uiState.update {
                        it.copy(lyrics = localLyrics, currentLyricIndex = activeIdx, isLoadingLyrics = false, isLyricsOffline = false)
                    }
                    return@launch
                }
            }

            // 2. Query online LRCLIB provider
            if (lrclibLyricsProvider != null) {
                _uiState.update { it.copy(lyrics = null, isLoadingLyrics = true, isLyricsOffline = false) }
                try {
                    when (val result = lrclibLyricsProvider.getLyrics(
                        title = item.title,
                        artist = item.artist,
                        album = item.album,
                        durationMs = item.durationMs,
                    )) {
                        is org.lumio.feature.player.model.LyricsResult.Success -> {
                            val mappedLyrics = org.lumio.core.model.media.Lyrics(
                                lines = result.lyrics.lines.map { org.lumio.core.model.media.LyricLine(it.timestampMs, it.text) },
                                plainText = result.lyrics.plainLyrics,
                            )
                            offlineLyricsStore?.saveLyrics(item, mappedLyrics)
                            val posMs = playbackEngine.position.value.inWholeMilliseconds
                            val activeIdx = if (mappedLyrics.lines.isNotEmpty()) {
                                mappedLyrics.lines.indexOfLast { it.timestampMs <= posMs }
                            } else -1
                            _uiState.update {
                                it.copy(lyrics = mappedLyrics, currentLyricIndex = activeIdx, isLoadingLyrics = false, isLyricsOffline = false)
                            }
                        }
                        org.lumio.feature.player.model.LyricsResult.Offline -> {
                            _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = true) }
                        }
                        else -> {
                            _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = false) }
                        }
                    }
                } catch (e: Exception) {
                    _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = false) }
                }
            } else {
                _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = false) }
            }
        }
    }

    fun dismissMedia() {
        val itemToSave = currentMediaItem
        val durToSave = _uiState.value.duration
        val posToSave = playbackEngine.position.value
        try {
            playbackEngine.pause()
            playbackEngine.stop()
        } catch (_: Throwable) {}
        _uiState.update { it.copy(mediaItem = null, error = null, activeSubtitleCueText = null, activeSubtitleCueBitmap = null) }
        if (itemToSave != null) {
            val saveScope = kotlinx.coroutines.CoroutineScope(ioDispatcher + SupervisorJob())
            saveScope.launch {
                try {
                    savePlaybackPositionInternal(
                        item = itemToSave,
                        pos = posToSave,
                        dur = durToSave,
                        width = null,
                        height = null,
                        speed = 1.0f,
                        audioDelay = 0L,
                        subDelay = 0L,
                    )
                } catch (_: Throwable) {}
            }
        }
    }

    fun stopVideo() {
        val itemToSave = currentMediaItem
        val durToSave = if (_uiState.value.duration > Duration.ZERO) {
            _uiState.value.duration
        } else {
            itemToSave?.durationMs?.milliseconds ?: Duration.ZERO
        }
        val posToSave = playbackEngine.position.value
        val widthToSave = _uiState.value.videoWidth ?: itemToSave?.width
        val heightToSave = _uiState.value.videoHeight ?: itemToSave?.height
        val speedToSave = _uiState.value.playbackSpeed
        val audioDelayToSave = _uiState.value.audioDelayMs
        val subDelayToSave = _uiState.value.subtitleDelayMs

        try {
            playbackEngine.pause()
            playbackEngine.stop()
        } catch (_: Throwable) {}

        _uiState.update { it.copy(mediaItem = null, error = null, activeSubtitleCueText = null, activeSubtitleCueBitmap = null) }

        if (itemToSave != null) {
            val saveScope = kotlinx.coroutines.CoroutineScope(ioDispatcher + SupervisorJob())
            saveScope.launch {
                try {
                    savePlaybackPositionInternal(
                        item = itemToSave,
                        pos = posToSave,
                        dur = durToSave,
                        width = widthToSave,
                        height = heightToSave,
                        speed = speedToSave,
                        audioDelay = audioDelayToSave,
                        subDelay = subDelayToSave,
                    )
                } catch (t: Throwable) {
                    android.util.Log.w("PlayerViewModel", "Failed to save position on stopVideo: ${t.message}")
                }
            }
        }
    }

    fun deleteCurrentMedia(
        context: android.content.Context,
        onConsentRequired: (androidx.activity.result.IntentSenderRequest) -> Unit,
        onDeleted: () -> Unit,
    ) {
        val item = _uiState.value.mediaItem ?: return
        viewModelScope.launch {
            // Pause playback before deletion request, keeping mediaItem intact until deletion is confirmed
            playbackEngine.pause()

            when (val res = org.lumio.core.platform.storage.FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                is org.lumio.core.platform.storage.DeletionResult.Success -> {
                    playbackEngine.stop()
                    _uiState.update { it.copy(mediaItem = null) }
                    mediaRepository.deleteMediaItem(item.id)
                    onDeleted()
                }
                is org.lumio.core.platform.storage.DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is org.lumio.core.platform.storage.DeletionResult.Error -> {
                    android.widget.Toast.makeText(context, "Could not delete: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            playbackEngine.stop()
            _uiState.update { it.copy(mediaItem = null) }
            mediaRepository.deleteMediaItemFromDatabaseOnly(itemId)
        }
    }

    fun onConsentDeleteCancelled() {
        // Consent was cancelled: mediaItem is preserved and player state remains intact
    }

    fun selectAudioOutputDevice(device: org.lumio.core.platform.audio.AudioOutputDevice) {
        audioOutputController?.selectDevice(device)
        val rawDevice = audioOutputController?.getAudioDeviceInfoById(device.id)
        playbackEngine.setPreferredAudioDevice(rawDevice)
    }

    fun clearAudioDeviceOverride() {
        audioOutputController?.clearDeviceOverride()
        playbackEngine.setPreferredAudioDevice(null)
    }

    fun openSoundSettings() {
        audioOutputController?.openSoundSettings()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playbackEngine.moveQueueItem(fromIndex, toIndex)
    }

    fun removeQueueItem(index: Int) {
        playbackEngine.removeQueueItem(index)
    }

    fun handleAction(action: PlayerAction) {
        when (action) {
            is PlayerAction.SeekTo -> seekTo(action.position)
            is PlayerAction.SeekBy -> seekBy(action.delta)
            is PlayerAction.SeekByFast -> seekBy(action.delta, action.fast)
            PlayerAction.TogglePlayPause -> togglePlayPause()
            PlayerAction.PlayNext -> playNext()
            PlayerAction.PlayPrevious -> playPrevious()
            PlayerAction.ToggleLock -> toggleLock()
            is PlayerAction.ShowSheet -> showSheet(action.sheet)
            is PlayerAction.SetSpeed -> setSpeed(action.speed)
            PlayerAction.ToggleMute -> toggleMute()
            is PlayerAction.SetVolume -> setSystemVolume(action.fraction)
            PlayerAction.StartCasting -> startCastingCurrentMedia()
            PlayerAction.StopCasting -> stopCasting()
            is PlayerAction.SelectSubtitleTrack -> selectSubtitleTrack(action.trackId)
            is PlayerAction.SelectAudioTrack -> selectAudioTrack(action.trackId)
            is PlayerAction.SetSleepTimer -> setSleepTimer(action.minutes)
            else -> {}
        }
    }

    public override fun onCleared() {
        loadMediaJob?.cancel()
        periodicSaveJob?.cancel()
        controlsHideJob?.cancel()
        lyricsJob?.cancel()
        resumePromptJob?.cancel()
        castSeekDebounceJob?.cancel()
        kotlinx.coroutines.CoroutineScope(ioDispatcher + kotlinx.coroutines.SupervisorJob()).launch {
            try {
                saveCurrentPosition()
            } catch (t: Throwable) {
                android.util.Log.w("PlayerViewModel", "Failed to save position on cleared: ${t.message}")
            }
        }
        super.onCleared()
    }
}

private data class RemotePlaybackSnapshot(
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val isBuffering: Boolean,
    val volume: Float,
)

private val AUDIO_EXTS = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "wma", "alac", "aiff")
private val VIDEO_EXTS = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "ts", "m4v", "3gp")

private fun isAudioFileName(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in AUDIO_EXTS
}

private fun isVideoFileName(name: String): Boolean {
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in VIDEO_EXTS
}

