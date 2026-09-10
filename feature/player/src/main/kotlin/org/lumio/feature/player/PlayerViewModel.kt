package org.lumio.feature.player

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
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition
import org.lumio.data.repository.MediaRepository
import org.lumio.data.repository.UserDataRepository
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.api.PlaybackState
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
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controlsHideJob: Job? = null
    private var periodicSaveJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var currentMediaItem: MediaItem? = null

    init {
        // Collect engine state streams
        viewModelScope.launch {
            playbackEngine.state.collect { state ->
                _uiState.update { it.copy(playbackState = state) }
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
                _uiState.update { it.copy(tracksState = tracks) }
            }
        }

        viewModelScope.launch {
            playbackEngine.position.collect { pos ->
                _uiState.update { it.copy(currentPosition = pos) }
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
            userDataRepository.userPreferences.collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        doubleTapSeekSeconds = prefs.gestures.doubleTapSeekSeconds,
                        volumeGestureEnabled = prefs.gestures.volumeGestureEnabled,
                        brightnessGestureEnabled = prefs.gestures.brightnessGestureEnabled,
                        seekGestureEnabled = prefs.gestures.seekGestureEnabled,
                        debugOverlayEnabled = prefs.advanced.debugOverlayEnabled,
                    )
                }
            }
        }

        viewModelScope.launch {
            playbackEngine.currentMedia.collect { item ->
                if (item != null) {
                    currentMediaItem = item
                    _uiState.update { it.copy(mediaItem = item) }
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
                equalizerController?.attachAudioSession(sessionId)
            }
        }

        equalizerController?.let { eq ->
            viewModelScope.launch {
                eq.state.collect { eqState ->
                    _uiState.update { it.copy(equalizerState = eqState) }
                }
            }
        }

        viewModelScope.launch {
            mediaRepository.getFavorites().collect { favs ->
                val currId = _uiState.value.mediaItem?.id
                _uiState.update { it.copy(isFavorite = favs.any { f -> f.id == currId }) }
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
    }

    fun loadMedia(mediaItemId: String) {
        viewModelScope.launch {
            val current = playbackEngine.currentMedia.value
            if (current != null && current.id == mediaItemId) {
                currentMediaItem = current
                _uiState.update { it.copy(mediaItem = current) }
                return@launch
            }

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
            _uiState.update { it.copy(resizeMode = initialMode, playbackSpeed = initialSpeed) }

            val allMedia = mediaRepository.getAllMedia().first()
            val item = mediaRepository.getMediaItem(mediaItemId).first()
                ?: allMedia.firstOrNull { it.id == mediaItemId || it.path == mediaItemId || it.uri == mediaItemId }

            val isDirectPath = mediaItemId.startsWith("/")
            val isDirectUri = mediaItemId.startsWith("content://") ||
                mediaItemId.startsWith("file://") ||
                mediaItemId.startsWith("http://") ||
                mediaItemId.startsWith("https://")

            if (item != null) {
                currentMediaItem = item
                val savedPos = mediaRepository.getPlaybackPosition(mediaItemId).first()
                val startPos = savedPos?.positionMs?.milliseconds ?: Duration.ZERO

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

                val queueToLoad = if (sameFolderMedia.isNotEmpty()) {
                    if (sameFolderMedia.none { it.id == item.id }) {
                        sameFolderMedia + item
                    } else {
                        sameFolderMedia
                    }
                } else {
                    listOf(item)
                }

                _uiState.update { it.copy(mediaItem = item) }
                playbackEngine.load(item, queueToLoad, startPos)
                playbackEngine.play()
                return@launch
            }

            if (isDirectUri || isDirectPath) {
                val effectiveUri = if (isDirectPath) "file://$mediaItemId" else mediaItemId
                val localPath = if (isDirectPath) mediaItemId else if (effectiveUri.startsWith("file://")) effectiveUri.removePrefix("file://") else null
                val displayName = try {
                    android.net.Uri.parse(effectiveUri).lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringBeforeLast('.')
                } catch (e: Exception) {
                    null
                } ?: "Media"

                val isAudioGuess = isAudioFileName(displayName)
                val directItem = MediaItem(
                    id = mediaItemId,
                    title = displayName,
                    uri = effectiveUri,
                    path = localPath ?: "",
                    mimeType = if (isAudioGuess) "audio/*" else "video/*",
                )

                val siblingQueue = if (localPath != null) {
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
                _uiState.update { it.copy(mediaItem = directItem) }
                playbackEngine.load(directItem, directQueue, Duration.ZERO)
                playbackEngine.play()
                return@launch
            }

            val uri = mediaRepository.getMediaUri(mediaItemId).first()
            if (!uri.isNullOrBlank()) {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = uri)
                currentMediaItem = fallbackItem
                _uiState.update { it.copy(mediaItem = fallbackItem) }
                playbackEngine.load(fallbackItem, listOf(fallbackItem), Duration.ZERO)
                playbackEngine.play()
            } else {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = mediaItemId)
                currentMediaItem = fallbackItem
                _uiState.update { it.copy(mediaItem = fallbackItem) }
                playbackEngine.load(fallbackItem, listOf(fallbackItem), Duration.ZERO)
                playbackEngine.play()
            }
        }
    }

    fun attachVideoOutput(output: Any) {
        playbackEngine.attachVideoOutput(output)
    }

    fun detachVideoOutput() {
        playbackEngine.detachVideoOutput()
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            playbackEngine.pause()
            cancelControlsHide()
        } else {
            playbackEngine.play()
            scheduleControlsHide()
        }
    }

    fun seekTo(position: Duration) {
        _uiState.update { it.copy(currentPosition = position) }
        playbackEngine.seekTo(position)
        scheduleControlsHide()
    }

    fun seekBy(delta: Duration) {
        val newPos = (_uiState.value.currentPosition + delta).coerceIn(Duration.ZERO, _uiState.value.duration)
        seekTo(newPos)
    }

    fun setSpeed(speed: Float) {
        playbackEngine.setSpeed(speed)
        _uiState.update { it.copy(playbackSpeed = speed) }
    }

    fun selectAudioTrack(trackId: String) {
        playbackEngine.selectAudioTrack(trackId)
    }

    fun selectSubtitleTrack(trackId: String?) {
        playbackEngine.selectSubtitleTrack(trackId)
    }

    fun toggleControlsVisibility() {
        if (_uiState.value.isLocked) return
        val newVisibility = !_uiState.value.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = newVisibility) }
        if (newVisibility && _uiState.value.isPlaying) {
            scheduleControlsHide()
        } else {
            cancelControlsHide()
        }
    }

    fun toggleLock() {
        val newLocked = !_uiState.value.isLocked
        _uiState.update { it.copy(isLocked = newLocked, isControlsVisible = !newLocked) }
    }

    fun setResizeMode(mode: VideoResizeMode) {
        _uiState.update { it.copy(resizeMode = mode) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (minutes == null) {
            _uiState.update { it.copy(sleepTimerRemainingMinutes = null) }
            return
        }

        if (minutes == -1) {
            // End of Current Video
            _uiState.update { it.copy(sleepTimerRemainingMinutes = -1) }
            sleepTimerJob = viewModelScope.launch {
                playbackEngine.state.collect { state ->
                    if (state is PlaybackState.Ended) {
                        playbackEngine.pause()
                        _uiState.update { it.copy(sleepTimerRemainingMinutes = null) }
                        sleepTimerJob?.cancel()
                    }
                }
            }
        } else if (minutes > 0) {
            _uiState.update { it.copy(sleepTimerRemainingMinutes = minutes) }
            sleepTimerJob = viewModelScope.launch {
                var remaining = minutes
                while (isActive && remaining > 0) {
                    delay(60_000L)
                    remaining -= 1
                    _uiState.update { it.copy(sleepTimerRemainingMinutes = remaining) }
                }
                playbackEngine.pause()
                _uiState.update { it.copy(sleepTimerRemainingMinutes = null) }
            }
        }
    }

    fun showSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
        cancelControlsHide()
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
        if (_uiState.value.isPlaying) scheduleControlsHide()
    }

    fun onBrightnessChanged(percent: Float?) {
        _uiState.update { it.copy(brightnessPercent = percent) }
    }

    fun onVolumeChanged(percent: Float?) {
        _uiState.update { it.copy(volumePercent = percent) }
        if (percent != null) {
            volumeController?.setVolume(percent)
        }
    }

    fun setSystemVolume(fraction: Float) {
        volumeController?.setVolume(fraction)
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

    fun onSeekPreview(position: Duration?) {
        _uiState.update { it.copy(seekPreviewPosition = position) }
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

    private suspend fun saveCurrentPosition() {
        val prefs = userDataRepository.userPreferences.first()
        if (!prefs.privacy.watchHistoryEnabled) return

        val item = currentMediaItem ?: return
        val pos = _uiState.value.currentPosition
        val dur = _uiState.value.duration
        if (dur > Duration.ZERO) {
            mediaRepository.savePlaybackPosition(
                PlaybackPosition(
                    mediaItemId = item.id,
                    positionMs = pos.inWholeMilliseconds,
                    durationMs = dur.inWholeMilliseconds,
                    playbackSpeed = _uiState.value.playbackSpeed,
                ),
            )
        }
    }

    fun playNext() {
        playbackEngine.playNext()
    }

    fun playPrevious() {
        playbackEngine.playPrevious()
    }

    fun toggleShuffle() {
        playbackEngine.toggleShuffle()
    }

    fun toggleRepeat() {
        playbackEngine.toggleRepeat()
    }

    fun playQueueIndex(index: Int) {
        playbackEngine.playQueueIndex(index)
    }

    fun toggleFavorite() {
        val item = _uiState.value.mediaItem ?: return
        viewModelScope.launch {
            mediaRepository.toggleFavorite(item.id)
        }
    }

    public override fun onCleared() {
        super.onCleared()
        periodicSaveJob?.cancel()
        controlsHideJob?.cancel()
        sleepTimerJob?.cancel()
        viewModelScope.launch {
            saveCurrentPosition()
        }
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

