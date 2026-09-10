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
    private val lrcParser: LrcParser = LrcParser(),
    private val offlineLyricsStore: OfflineLyricsStore? = null,
    private val savedStateHandle: SavedStateHandle,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controlsHideJob: Job? = null
    private var periodicSaveJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lyricsJob: Job? = null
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
                    loadLyricsFor(item)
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
                val startPos = if (item.isAudio) {
                    Duration.ZERO
                } else {
                    val savedPos = mediaRepository.getPlaybackPosition(mediaItemId).first()
                    savedPos?.positionMs?.milliseconds ?: Duration.ZERO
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
                loadLyricsFor(item)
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
                val directItem = MediaItem(
                    id = mediaItemId,
                    title = if (displayName.isNotBlank()) displayName else fileName,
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
                loadLyricsFor(directItem)
                playbackEngine.load(directItem, directQueue, Duration.ZERO)
                playbackEngine.play()
                return@launch
            }

            val uri = mediaRepository.getMediaUri(mediaItemId).first()
            if (!uri.isNullOrBlank()) {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = uri)
                currentMediaItem = fallbackItem
                _uiState.update { it.copy(mediaItem = fallbackItem) }
                loadLyricsFor(fallbackItem)
                playbackEngine.load(fallbackItem, listOf(fallbackItem), Duration.ZERO)
                playbackEngine.play()
            } else {
                val fallbackItem = MediaItem(id = mediaItemId, title = "Media", uri = mediaItemId)
                currentMediaItem = fallbackItem
                _uiState.update { it.copy(mediaItem = fallbackItem) }
                loadLyricsFor(fallbackItem)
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
        _uiState.update { it.copy(forceAudioMode = newMode) }
    }

    fun setAudioMode(enabled: Boolean) {
        if (enabled) {
            detachVideoOutput()
        }
        _uiState.update { it.copy(forceAudioMode = enabled) }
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
        if (item.isAudio) return // Position restore/resume is exclusively for video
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

    private fun loadLyricsFor(item: MediaItem) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch(ioDispatcher) {
            val lyrics = findLyrics(item)
            val posMs = _uiState.value.currentPosition.inWholeMilliseconds
            val activeIdx = if (lyrics != null && lyrics.lines.isNotEmpty()) {
                val idx = lyrics.lines.indexOfLast { it.timestampMs <= posMs }
                idx.coerceAtLeast(0)
            } else {
                -1
            }
            _uiState.update {
                it.copy(lyrics = lyrics, currentLyricIndex = activeIdx)
            }
        }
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
        lyricsJob?.cancel()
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

