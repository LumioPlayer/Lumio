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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineDispatcher
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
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
    private val equalizerController: org.lumio.core.platform.audio.EqualizerController? = null,
    private val audioOutputController: org.lumio.core.platform.audio.AudioOutputController? = null,
    private val lrcParser: LrcParser = LrcParser(),
    private val offlineLyricsStore: OfflineLyricsStore? = null,
    private val lrclibLyricsProvider: org.lumio.feature.player.util.LrclibLyricsProvider? = null,
    private val subtitleParser: org.lumio.media.subtitles.SubtitleParser = org.lumio.media.subtitles.SubtitleParser(),
    private val savedStateHandle: SavedStateHandle,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    @ApplicationContext private val context: Context? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var _externalSubtitleCues: List<org.lumio.media.subtitles.SubtitleCue> = emptyList()
    private var _secondarySubtitleCues: List<org.lumio.media.subtitles.SubtitleCue> = emptyList()
    private val _externalSubtitleCuesMap = mutableMapOf<String, List<org.lumio.media.subtitles.SubtitleCue>>()
    private var _externalSubtitleTracks: List<org.lumio.core.model.playback.TrackInfo> = emptyList()

    private var loadMediaJob: Job? = null
    private var controlsHideJob: Job? = null
    private var periodicSaveJob: Job? = null
    private var lyricsJob: Job? = null
    private var resumePromptJob: Job? = null
    private var currentMediaItem: MediaItem? = null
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
                        error = if (state is PlaybackState.Ready || state is PlaybackState.Buffering) null else current.error,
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
                    current.copy(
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
                    val idx = lyrics.lines.indexOfLast { it.timestampMs <= posMs }
                    idx.coerceAtLeast(0)
                } else {
                    -1
                }
                _uiState.update {
                    it.copy(
                        currentPosition = pos,
                        currentLyricIndex = activeIdx,
                    )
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
                _uiState.update { it.copy(bufferedPosition = buf) }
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
                            loadLyricsFor(item)
                            if (!item.isAudio) {
                                autoDetectExternalSubtitles(item.path.ifBlank { item.uri })
                            }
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
                    _uiState.update { it.copy(systemVolume = vol) }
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
            playbackEngine.videoDimensions.collect { (w, h, rot) ->
                _uiState.update { it.copy(videoWidth = w, videoHeight = h, videoRotation = rot) }
            }
        }

        viewModelScope.launch {
            val initialPrefs = userDataRepository.userPreferences.first()
            playbackEngine.setDecoderPriority(initialPrefs.advanced.decoderPriority)
        }
    }

    fun loadMedia(mediaItemId: String, isVault: Boolean = false) {
        currentTargetMediaId = mediaItemId
        loadMediaJob?.cancel()
        loadMediaJob = viewModelScope.launch {
            val current = playbackEngine.currentMedia.value
            if (current != null && (current.id == mediaItemId || current.uri == mediaItemId || current.path == mediaItemId)) {
                currentMediaItem = current
                _uiState.update { it.copy(mediaItem = current, isVault = isVault) }
                loadLyricsFor(current)
                return@launch
            }

            // If mediaItemId already exists within an active contextual queue (e.g. from Playlist, Album, or Multi-select), jump to it directly
            val activeQueue = playbackEngine.queue.value
            val activeQueueIdx = activeQueue.indexOfFirst { it.id == mediaItemId || it.uri == mediaItemId || it.path == mediaItemId }
            if (activeQueueIdx >= 0 && activeQueue.size > 1) {
                val targetItem = activeQueue[activeQueueIdx]
                currentMediaItem = targetItem
                _uiState.update { it.copy(mediaItem = targetItem, isVault = isVault) }
                loadLyricsFor(targetItem)
                playbackEngine.playQueueIndex(activeQueueIdx)
                playbackEngine.play()
                return@launch
            }

            // Immediately clear stale media item from previous playback to eliminate cover art flash
            _uiState.update {
                it.copy(
                    mediaItem = null,
                    isVault = isVault,
                    error = null,
                    isExternalSubtitleActive = false,
                    activeExternalSubtitleUri = null,
                    activeExternalSubtitleName = null,
                    activeSubtitleCueText = null,
                    subtitleDelayMs = 0L,
                    subtitleSpeed = 1.0f,
                )
            }

            _externalSubtitleCues = emptyList()
            _externalSubtitleTracks = emptyList()
            _externalSubtitleCuesMap.clear()

            val prefs = userDataRepository.userPreferences.first()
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

            val allMedia = if (isVault) mediaRepository.getVaultItems().first() else mediaRepository.getAllMedia().first()
            val item = mediaRepository.getMediaItem(mediaItemId).first()
                ?: allMedia.firstOrNull { it.id == mediaItemId || it.path == mediaItemId || it.uri == mediaItemId }

            val isDirectPath = mediaItemId.startsWith("/")
            val isDirectUri = mediaItemId.startsWith("content://") ||
                mediaItemId.startsWith("file://") ||
                mediaItemId.startsWith("http://") ||
                mediaItemId.startsWith("https://")

            if (item != null) {
                currentMediaItem = item
                val isLongAudio = item.isAudio && item.durationMs >= 15 * 60 * 1000L
                val savedPos = if (item.isAudio && !isLongAudio) null else {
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
                val qualifiesForResume = shouldRememberPosition(item, effectiveDur)
                val startPos = if (qualifiesForResume) {
                    savedPos?.positionMs?.milliseconds ?: Duration.ZERO
                } else {
                    Duration.ZERO
                }
                val minPercent = prefs.playback.resumeMinPercent / 100f
                val maxPercent = prefs.playback.resumeMaxPercent / 100f
                val minPosMs = ((effectiveDur * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                val maxPosMs = if (effectiveDur > 0L) (effectiveDur * maxPercent).toLong() else Long.MAX_VALUE
                val shouldShowResume = qualifiesForResume && savedPos != null &&
                    savedPos.positionMs >= minPosMs &&
                    savedPos.positionMs <= maxPosMs &&
                    (effectiveDur <= 0L || savedPos.positionMs < effectiveDur - 15_000L)
                if (shouldShowResume) {
                    savedPos?.let { pos ->
                        _uiState.update { it.copy(resumePromptPositionMs = pos.positionMs) }
                    }
                    resumePromptJob?.cancel()
                    resumePromptJob = viewModelScope.launch {
                        delay(6000L)
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                } else {
                    _uiState.update { it.copy(resumePromptPositionMs = null) }
                }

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

                val queueToLoad = if (isVault) {
                    val vaultTyped = allMedia.filter { if (item.isAudio) it.isAudio else it.isVideo }
                    if (vaultTyped.none { it.id == item.id }) vaultTyped + item else vaultTyped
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
                        isVault = isVault,
                        forceAudioMode = if (item.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(item)
                if (!item.isAudio) {
                    autoDetectExternalSubtitles(item.path.ifBlank { item.uri })
                }
                playbackEngine.load(item, queueToLoad, startPos)
                playbackEngine.play()
                return@launch
            }

            if (isDirectUri || isDirectPath) {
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
                val directItem = MediaItem(
                    id = mediaItemId,
                    title = if (displayName.isNotBlank()) displayName else fileName,
                    uri = effectiveUri,
                    path = localPath ?: "",
                    mimeType = detectedMime,
                )

                val savedPos = if (directItem.isAudio) null else {
                    mediaRepository.getPlaybackPosition(directItem.id).first()
                        ?: (if (directItem.path.isNotBlank()) mediaRepository.getPlaybackPosition(directItem.path).first() else null)
                        ?: (if (directItem.uri.isNotBlank()) mediaRepository.getPlaybackPosition(directItem.uri).first() else null)
                        ?: mediaRepository.getPlaybackPosition(mediaItemId).first()
                }
                val effectiveDur = if (directItem.durationMs > 0L) directItem.durationMs else (savedPos?.durationMs ?: 0L)
                val qualifiesForResume = shouldRememberPosition(directItem, effectiveDur)
                val startPos = if (qualifiesForResume) {
                    savedPos?.positionMs?.milliseconds ?: Duration.ZERO
                } else {
                    Duration.ZERO
                }
                val prefs = userDataRepository.userPreferences.first()
                val minPercent = prefs.playback.resumeMinPercent / 100f
                val maxPercent = prefs.playback.resumeMaxPercent / 100f
                val minPosMs = ((effectiveDur * minPercent).toLong()).coerceIn(5_000L, 30_000L)
                val maxPosMs = if (effectiveDur > 0L) (effectiveDur * maxPercent).toLong() else Long.MAX_VALUE
                val shouldShowResume = qualifiesForResume && savedPos != null &&
                    savedPos.positionMs >= minPosMs &&
                    savedPos.positionMs <= maxPosMs &&
                    (effectiveDur <= 0L || savedPos.positionMs < effectiveDur - 15_000L)
                if (shouldShowResume) {
                    savedPos?.let { pos ->
                        _uiState.update { it.copy(resumePromptPositionMs = pos.positionMs) }
                    }
                    resumePromptJob?.cancel()
                    resumePromptJob = viewModelScope.launch {
                        delay(6000L)
                        _uiState.update { it.copy(resumePromptPositionMs = null) }
                    }
                } else {
                    _uiState.update { it.copy(resumePromptPositionMs = null) }
                }

                val siblingQueue = if (localPath != null) {
                    withContext(ioDispatcher) {
                        try {
                            val parentFile = java.io.File(localPath).parentFile
                            if (parentFile != null && parentFile.isDirectory) {
                                parentFile.listFiles { file ->
                                    file.isFile && !file.name.startsWith(".") &&
                                        (if (isAudioGuess) isAudioFileName(file.name) else isVideoFileName(file.name))
                                }?.sortedBy { it.name.lowercase() }?.map { f ->
                                    MediaItem(
                                        id = f.absolutePath,
                                        title = f.nameWithoutExtension,
                                        uri = "file://${f.absolutePath}",
                                        path = f.absolutePath,
                                        folderName = parentFile.name,
                                        mimeType = if (isAudioGuess) "audio/*" else "video/*",
                                    )
                                } ?: emptyList()
                            } else {
                                emptyList()
                            }
                        } catch (e: Exception) {
                            emptyList()
                        }
                    }
                } else {
                    emptyList()
                }

                val directQueue = if (siblingQueue.isNotEmpty()) {
                    if (siblingQueue.none { it.id == directItem.id || it.path == directItem.path || it.uri == directItem.uri }) {
                        siblingQueue + directItem
                    } else {
                        siblingQueue
                    }
                } else {
                    listOf(directItem)
                }

                currentMediaItem = directItem
                _uiState.update {
                    it.copy(
                        mediaItem = directItem,
                        forceAudioMode = if (directItem.isAudio) it.forceAudioMode else false,
                    )
                }
                loadLyricsFor(directItem)
                if (!directItem.isAudio) {
                    autoDetectExternalSubtitles(directItem.path.ifBlank { directItem.uri })
                }
                playbackEngine.load(directItem, directQueue, startPos)
                playbackEngine.play()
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
                playbackEngine.play()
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
                playbackEngine.play()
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

    fun toggleAudioMode() {
        val newMode = !_uiState.value.forceAudioMode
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

    fun seekTo(position: Duration, fastSync: Boolean = false) {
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
        val newPos = (_uiState.value.currentPosition + delta).coerceIn(Duration.ZERO, dur)
        seekTo(newPos, fastSync)
    }

    fun setSpeed(speed: Float) {
        playbackEngine.setSpeed(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun selectAudioTrack(trackId: String) {
        playbackEngine.selectAudioTrack(trackId)
    }

    fun selectSubtitleTrack(trackId: String?) {
        if (trackId == null || trackId == "off") {
            playbackEngine.selectSubtitleTrack(null)
            _uiState.update {
                it.copy(
                    isExternalSubtitleActive = false,
                    activeSubtitleCueText = null,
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
                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = trackId),
                )
            }
            updateActiveSubtitleCue(_uiState.value.currentPosition)
        } else {
            playbackEngine.selectSubtitleTrack(trackId)
            _uiState.update {
                it.copy(
                    isExternalSubtitleActive = false,
                    activeSubtitleCueText = null,
                    tracksState = it.tracksState.copy(selectedSubtitleTrackId = trackId),
                )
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
        updateActiveSubtitleCue(_uiState.value.currentPosition)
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
                updateActiveSubtitleCue(_uiState.value.currentPosition)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(subtitleNotificationMessage = "Failed to load subtitle: ${e.message}")
                }
            }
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
                                updateActiveSubtitleCue(_uiState.value.currentPosition)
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
        updateActiveSubtitleCue(_uiState.value.currentPosition)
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
        val current = _uiState.value.currentPosition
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
        val newPos = (_uiState.value.currentPosition.inWholeMilliseconds + (direction * frameDeltaMs))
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
        if (mediaItem == null) {
            _uiState.update { it.copy(screenshotFeedback = "No active media") }
            return
        }
        if (mediaItem.isAudio) {
            _uiState.update { it.copy(screenshotFeedback = "Screenshot is only available for video") }
            viewModelScope.launch {
                delay(2500L)
                _uiState.update { it.copy(screenshotFeedback = null) }
            }
            return
        }
        val appContext = context.applicationContext
        val currentPosUs = _uiState.value.currentPosition.inWholeMilliseconds * 1000L
        viewModelScope.launch(Dispatchers.IO) {
            val retriever = android.media.MediaMetadataRetriever()
            var pfd: android.os.ParcelFileDescriptor? = null
            try {
                val uriString = mediaItem.uri.ifBlank { mediaItem.path }
                if (uriString.isBlank()) {
                    _uiState.update { it.copy(screenshotFeedback = "Invalid media path") }
                    return@launch
                }
                if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    retriever.setDataSource(uriString, emptyMap())
                } else if (uriString.startsWith("content://")) {
                    try {
                        retriever.setDataSource(appContext, android.net.Uri.parse(uriString))
                    } catch (_: Throwable) {
                        pfd = appContext.contentResolver.openFileDescriptor(android.net.Uri.parse(uriString), "r")
                        if (pfd != null) {
                            retriever.setDataSource(pfd.fileDescriptor)
                        } else {
                            throw IllegalStateException("Cannot open content URI: $uriString")
                        }
                    }
                } else {
                    val cleanPath = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                    retriever.setDataSource(cleanPath)
                }

                var bitmap: android.graphics.Bitmap? = try {
                    retriever.getFrameAtTime(currentPosUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                } catch (_: Throwable) { null }

                if (bitmap == null) {
                    bitmap = try {
                        retriever.getFrameAtTime(currentPosUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } catch (_: Throwable) { null }
                }

                if (bitmap == null) {
                    bitmap = try {
                        retriever.frameAtTime
                    } catch (_: Throwable) { null }
                }

                if (bitmap != null) {
                    val filename = "Lumio_${System.currentTimeMillis()}.jpg"
                    var saved = false

                    // Strategy 1: Modern MediaStore
                    try {
                        val contentValues = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/Lumio")
                                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                            }
                        }
                        val resolver = appContext.contentResolver
                        val imageUri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                        if (imageUri != null) {
                            resolver.openOutputStream(imageUri)?.use { outStream ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, outStream)
                            }
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                contentValues.clear()
                                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                                resolver.update(imageUri, contentValues, null, null)
                            }
                            saved = true
                            _uiState.update { it.copy(screenshotFeedback = "Screenshot saved to Pictures/Lumio") }
                        }
                    } catch (secEx: Throwable) {
                        android.util.Log.w("PlayerViewModel", "MediaStore insert failed: ${secEx.message}")
                    }

                    // Strategy 2: Fallback to app external files dir
                    if (!saved) {
                        try {
                            val picturesDir = File(appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES), "Lumio").apply {
                                if (!exists()) mkdirs()
                            }
                            val destFile = File(picturesDir, filename)
                            java.io.FileOutputStream(destFile).use { fos ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, fos)
                            }
                            saved = true
                            _uiState.update { it.copy(screenshotFeedback = "Screenshot saved to Pictures/Lumio") }
                        } catch (ioEx: Throwable) {
                            android.util.Log.e("PlayerViewModel", "Fallback file save failed", ioEx)
                        }
                    }

                    try { bitmap.recycle() } catch (_: Throwable) {}

                    if (!saved) {
                        _uiState.update { it.copy(screenshotFeedback = "Failed to save screenshot") }
                    }
                } else {
                    _uiState.update { it.copy(screenshotFeedback = "Unable to extract video frame") }
                }
            } catch (t: Throwable) {
                android.util.Log.e("PlayerViewModel", "Error capturing screenshot", t)
                _uiState.update { it.copy(screenshotFeedback = "Screenshot error: ${t.localizedMessage ?: "extraction failed"}") }
            } finally {
                try { pfd?.close() } catch (_: Throwable) {}
                try { retriever.release() } catch (_: Throwable) {}
            }

            delay(2500L)
            _uiState.update { it.copy(screenshotFeedback = null) }
        }
    }

    fun recordGif(context: Context) {
        val mediaItem = _uiState.value.mediaItem ?: return
        if (mediaItem.isAudio) {
            _uiState.update { it.copy(screenshotFeedback = "GIF recording is only available for video") }
            viewModelScope.launch {
                delay(2500L)
                _uiState.update { it.copy(screenshotFeedback = null) }
            }
            return
        }
        val appContext = context.applicationContext
        val startPosUs = _uiState.value.currentPosition.inWholeMilliseconds * 1000L
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(screenshotFeedback = "Recording 5s GIF...") }
            val retriever = android.media.MediaMetadataRetriever()
            var pfd: android.os.ParcelFileDescriptor? = null
            try {
                val uriString = mediaItem.uri.ifBlank { mediaItem.path }
                if (uriString.isBlank()) {
                    _uiState.update { it.copy(screenshotFeedback = "Invalid media path") }
                    return@launch
                }
                if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    retriever.setDataSource(uriString, emptyMap())
                } else if (uriString.startsWith("content://")) {
                    try {
                        retriever.setDataSource(appContext, android.net.Uri.parse(uriString))
                    } catch (_: Throwable) {
                        pfd = appContext.contentResolver.openFileDescriptor(android.net.Uri.parse(uriString), "r")
                        if (pfd != null) {
                            retriever.setDataSource(pfd.fileDescriptor)
                        } else {
                            throw IllegalStateException("Cannot open content URI: $uriString")
                        }
                    }
                } else {
                    val cleanPath = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                    retriever.setDataSource(cleanPath)
                }

                val encoder = org.lumio.feature.player.util.AnimatedGifEncoder()
                encoder.start()
                encoder.setDelay(330)

                val totalFrames = 15
                val stepUs = 333_000L
                for (i in 0 until totalFrames) {
                    val frameTimeUs = startPosUs + (i * stepUs)
                    val frameBitmap = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                        try {
                            retriever.getScaledFrameAtTime(frameTimeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST, 480, 270)
                        } catch (_: Throwable) {
                            retriever.getFrameAtTime(frameTimeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                        }
                    } else {
                        retriever.getFrameAtTime(frameTimeUs, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                    }
                    if (frameBitmap != null) {
                        val scaled = if (frameBitmap.width > 480) {
                            val scale = 480f / frameBitmap.width
                            val s = android.graphics.Bitmap.createScaledBitmap(frameBitmap, 480, (frameBitmap.height * scale).toInt().coerceAtLeast(1), true)
                            frameBitmap.recycle()
                            s
                        } else {
                            frameBitmap
                        }
                        encoder.addFrame(scaled)
                        scaled.recycle()
                        _uiState.update { it.copy(screenshotFeedback = "Creating GIF (${i + 1}/$totalFrames frames)...") }
                    }
                }

                val gifBytes = encoder.finish()
                if (gifBytes.isNotEmpty()) {
                    val filename = "Lumio_CLIP_${System.currentTimeMillis()}.gif"
                    var saved = false
                    try {
                        val contentValues = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/gif")
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/Lumio")
                                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                            }
                        }

                        val resolver = appContext.contentResolver
                        val imageUri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                        if (imageUri != null) {
                            resolver.openOutputStream(imageUri)?.use { outStream ->
                                outStream.write(gifBytes)
                            }
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                contentValues.clear()
                                contentValues.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                                resolver.update(imageUri, contentValues, null, null)
                            }
                            saved = true
                            _uiState.update { it.copy(screenshotFeedback = "GIF saved to Pictures/Lumio") }
                        }
                    } catch (secEx: Throwable) {
                        android.util.Log.w("PlayerViewModel", "MediaStore GIF save failed: ${secEx.message}")
                    }

                    if (!saved) {
                        try {
                            val picturesDir = File(appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES), "Lumio").apply {
                                if (!exists()) mkdirs()
                            }
                            val destFile = File(picturesDir, filename)
                            destFile.writeBytes(gifBytes)
                            saved = true
                            _uiState.update { it.copy(screenshotFeedback = "GIF saved to Pictures/Lumio") }
                        } catch (ioEx: Throwable) {
                            android.util.Log.e("PlayerViewModel", "Fallback GIF save failed", ioEx)
                        }
                    }

                    if (!saved) {
                        _uiState.update { it.copy(screenshotFeedback = "Failed to save GIF") }
                    }
                } else {
                    _uiState.update { it.copy(screenshotFeedback = "No frames captured for GIF") }
                }
            } catch (t: Throwable) {
                android.util.Log.e("PlayerViewModel", "Error creating GIF", t)
                _uiState.update { it.copy(screenshotFeedback = "GIF error: ${t.localizedMessage ?: "extraction failed"}") }
            } finally {
                try { pfd?.close() } catch (_: Throwable) {}
                try { retriever.release() } catch (_: Throwable) {}
            }

            delay(2500L)
            _uiState.update { it.copy(screenshotFeedback = null) }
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
        updateActiveSubtitleCue(_uiState.value.currentPosition)
    }

    fun setSubtitleFontSize(sizeSp: Int) {
        val currentStyle = _uiState.value.subtitleStyle.copy(fontSizeSp = sizeSp)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleScale(scale: Float) {
        val currentStyle = _uiState.value.subtitleStyle.copy(scale = scale)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleColor(color: org.lumio.feature.player.model.SubtitleColor) {
        val currentStyle = _uiState.value.subtitleStyle.copy(color = color)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleOpacity(opacity: Float) {
        val currentStyle = _uiState.value.subtitleStyle.copy(opacity = opacity)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleBackground(background: org.lumio.feature.player.model.SubtitleBackground) {
        val currentStyle = _uiState.value.subtitleStyle.copy(background = background)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleEdgeType(edgeType: org.lumio.feature.player.model.SubtitleEdgeType) {
        val currentStyle = _uiState.value.subtitleStyle.copy(edgeType = edgeType)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleHorizontalAlignment(alignment: org.lumio.feature.player.model.SubtitleHorizontalAlignment) {
        val currentStyle = _uiState.value.subtitleStyle.copy(horizontalAlignment = alignment)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleVerticalPlacement(placement: org.lumio.feature.player.model.SubtitleVerticalPlacement) {
        val currentStyle = _uiState.value.subtitleStyle.copy(verticalPlacement = placement)
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

    fun setSubtitleVerticalOffset(percent: Int) {
        val currentStyle = _uiState.value.subtitleStyle.copy(verticalOffsetPercent = percent.coerceIn(0, 100))
        _uiState.update { it.copy(subtitleStyle = currentStyle) }
        persistSubtitleStyle(currentStyle)
    }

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

        // Primary subtitle cue
        if (_uiState.value.isExternalSubtitleActive && _externalSubtitleCues.isNotEmpty()) {
            val cue = subtitleParser.findActiveCue(_externalSubtitleCues, effectiveTimeMs)
            val text = cue?.text
            if (_uiState.value.activeSubtitleCueText != text) {
                _uiState.update { it.copy(activeSubtitleCueText = text) }
            }
        } else if (_uiState.value.activeSubtitleCueText != null) {
            _uiState.update { it.copy(activeSubtitleCueText = null) }
        }

        // Secondary bilingual subtitle cue (Top)
        if (_uiState.value.selectedSecondarySubtitleTrackId != null && _secondarySubtitleCues.isNotEmpty()) {
            val cue = subtitleParser.findActiveCue(_secondarySubtitleCues, effectiveTimeMs)
            val text = cue?.text
            if (_uiState.value.activeSecondarySubtitleCueText != text) {
                _uiState.update { it.copy(activeSecondarySubtitleCueText = text) }
            }
        } else if (_uiState.value.activeSecondarySubtitleCueText != null) {
            _uiState.update { it.copy(activeSecondarySubtitleCueText = null) }
        }
    }

    fun setDecoderPriority(priority: org.lumio.core.model.playback.DecoderPriority) {
        _uiState.update { it.copy(decoderPriority = priority) }
        playbackEngine.setDecoderPriority(priority)
        viewModelScope.launch {
            userDataRepository.setDecoderPriority(priority)
        }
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

    fun setResizeMode(mode: VideoResizeMode) {
        _uiState.update {
            it.copy(
                resizeMode = mode,
                zoomResetTrigger = it.zoomResetTrigger + 1L,
            )
        }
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

    fun onBrightnessChanged(percent: Float?) {
        if (percent != null) {
            val clamped = percent.coerceIn(0.01f, 1.0f)
            _uiState.update { it.copy(brightnessPercent = clamped, currentBrightness = clamped) }
        } else {
            _uiState.update { it.copy(brightnessPercent = null) }
        }
    }

    fun onVolumeChanged(percent: Float?) {
        if (percent != null) {
            val clamped = percent.coerceIn(0f, 2.0f)
            val sysVol = clamped.coerceAtMost(1.0f)
            val boostGain = if (clamped > 1.0f) {
                ((clamped - 1.0f) * 1200).toInt().coerceIn(0, 1200)
            } else {
                0
            }
            _uiState.update {
                it.copy(
                    volumePercent = clamped,
                    systemVolume = sysVol,
                    isMuted = clamped <= 0.001f,
                )
            }
            volumeController?.setVolume(sysVol)
            equalizerController?.setLoudnessGain(boostGain)
        } else {
            _uiState.update { it.copy(volumePercent = null) }
        }
    }

    fun seekToPreviousSubtitleCue() {
        val cues = _externalSubtitleCues
        if (cues.isEmpty()) return
        val currentMs = _uiState.value.currentPosition.inWholeMilliseconds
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
        val cues = _externalSubtitleCues
        if (cues.isEmpty()) return
        val currentMs = _uiState.value.currentPosition.inWholeMilliseconds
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
        _uiState.update { it.copy(systemVolume = clamped, isMuted = clamped <= 0.001f) }
        volumeController?.setVolume(clamped)
    }

    fun toggleMute() {
        volumeController?.toggleMute()
    }

    fun stepVolumeUp() {
        volumeController?.stepUp()
    }

    fun stepVolumeDown() {
        volumeController?.stepDown()
    }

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

    fun onSeekPreview(position: Duration?, deltaMs: Long? = null, liveFrame: Boolean = true) {
        _uiState.update { it.copy(seekPreviewPosition = position, seekPreviewDeltaMs = deltaMs) }
        if (position != null && liveFrame) {
            playbackEngine.seekTo(position, fastSync = true)
        }
    }

    private fun scheduleControlsHide() {
        cancelControlsHide()
        controlsHideJob = viewModelScope.launch {
            delay(CONTROLS_TIMEOUT_MS)
            _uiState.update { it.copy(isControlsVisible = false) }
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
        // Short clips, status, meme videos (< 60 seconds) should never have saved positions
        if (durationMs in 1L..<60_000L) return false
        // Portrait social clips (TikTok, Reels, Shorts < 3 minutes)
        val w = width ?: 0
        val h = height ?: 0
        val isPortrait = h > w && w > 0
        if (isPortrait && durationMs in 1L..<180_000L) return false
        return true
    }

    private suspend fun saveCurrentPosition() {
        try {
            val prefs = userDataRepository.userPreferences.first()
            if (!prefs.privacy.watchHistoryEnabled) return

            val item = currentMediaItem ?: return
            val dur = if (_uiState.value.duration > Duration.ZERO) {
                _uiState.value.duration
            } else {
                item.durationMs.milliseconds
            }
            val durMs = dur.inWholeMilliseconds
            val isLongAudio = item.isAudio && durMs >= 15 * 60 * 1000L
            if (item.isAudio && !isLongAudio) return // Position restore/resume for audio is exclusively for long-form (>15 min)
            val pos = _uiState.value.currentPosition
            val width = _uiState.value.videoWidth ?: item.width
            val height = _uiState.value.videoHeight ?: item.height

            if (!shouldRememberPosition(item, durMs, width, height)) return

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
                return
            }

            // Intelligently save progress only when watched past resumeMinPercent threshold (min 5s)
            val minWatchedMs = ((durMs * minPercent).toLong()).coerceIn(5_000L, 30_000L)
            if (posMs >= minWatchedMs) {
                val playbackPos = PlaybackPosition(
                    mediaItemId = item.id,
                    positionMs = posMs,
                    durationMs = durMs,
                    playbackSpeed = _uiState.value.playbackSpeed,
                    audioDelayMs = _uiState.value.audioDelayMs,
                    subtitleDelayMs = _uiState.value.subtitleDelayMs,
                    updatedAt = System.currentTimeMillis(),
                )
                mediaRepository.savePlaybackPosition(playbackPos)
                if (item.path.isNotBlank() && item.path != item.id) {
                    mediaRepository.savePlaybackPosition(playbackPos.copy(mediaItemId = item.path))
                }
            }
        } catch (t: Throwable) {
            android.util.Log.w("PlayerViewModel", "Failed to save playback position: ${t.message}")
        }
    }

    fun resumePlayback() {
        val pos = _uiState.value.resumePromptPositionMs ?: return
        resumePromptJob?.cancel()
        _uiState.update { it.copy(resumePromptPositionMs = null, error = null) }
        val currentMs = _uiState.value.currentPosition.inWholeMilliseconds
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
        playbackEngine.playNext()
    }

    fun playPrevious() {
        currentTargetMediaId = null
        playbackEngine.playPrevious()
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
        lyricsJob?.cancel()
        if (!item.isAudio) {
            _uiState.update { it.copy(lyrics = null, isLoadingLyrics = false, isLyricsOffline = false) }
            return
        }

        lyricsJob = viewModelScope.launch(ioDispatcher) {
            // 1. Check local/offline sidecar or cached lyrics first (unless forceOnline)
            if (!forceOnline) {
                val localLyrics = findLyrics(item)
                if (localLyrics != null && !localLyrics.isEmpty) {
                    val posMs = _uiState.value.currentPosition.inWholeMilliseconds
                    val activeIdx = if (localLyrics.lines.isNotEmpty()) {
                        localLyrics.lines.indexOfLast { it.timestampMs <= posMs }.coerceAtLeast(0)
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
                            val posMs = _uiState.value.currentPosition.inWholeMilliseconds
                            val activeIdx = if (mappedLyrics.lines.isNotEmpty()) {
                                mappedLyrics.lines.indexOfLast { it.timestampMs <= posMs }.coerceAtLeast(0)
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

    fun stopVideo() {
        viewModelScope.launch {
            try {
                saveCurrentPosition()
            } catch (t: Throwable) {
                android.util.Log.w("PlayerViewModel", "Failed to save position on stopVideo: ${t.message}")
            }
            playbackEngine.stop()
            _uiState.update { it.copy(mediaItem = null) }
        }
    }

    fun deleteCurrentMedia(
        context: android.content.Context,
        onConsentRequired: (androidx.activity.result.IntentSenderRequest) -> Unit,
        onDeleted: () -> Unit,
    ) {
        val item = _uiState.value.mediaItem ?: return
        viewModelScope.launch {
            // Safety check: Stop playback before deletion
            playbackEngine.stop()
            _uiState.update { it.copy(mediaItem = null) }

            when (val res = org.lumio.core.platform.storage.FileDeletionHelper.deleteFile(context, item.uri, item.path)) {
                is org.lumio.core.platform.storage.DeletionResult.Success -> {
                    mediaRepository.deleteMediaItem(item.id)
                    onDeleted()
                }
                is org.lumio.core.platform.storage.DeletionResult.RequiresConsent -> {
                    onConsentRequired(res.intentSenderRequest)
                }
                is org.lumio.core.platform.storage.DeletionResult.Error -> {
                    android.widget.Toast.makeText(context, "Could not delete: ${res.message}", android.widget.Toast.LENGTH_SHORT).show()
                    _uiState.update { it.copy(mediaItem = item) }
                }
            }
        }
    }

    fun onConsentDeleteSuccess(itemId: String) {
        viewModelScope.launch {
            mediaRepository.deleteMediaItem(itemId)
        }
    }

    fun selectAudioOutputDevice(device: org.lumio.core.platform.audio.AudioOutputDevice) {
        audioOutputController?.selectDevice(device)
    }

    fun clearAudioDeviceOverride() {
        audioOutputController?.clearDeviceOverride()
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

    public override fun onCleared() {
        loadMediaJob?.cancel()
        periodicSaveJob?.cancel()
        controlsHideJob?.cancel()
        lyricsJob?.cancel()
        resumePromptJob?.cancel()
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

