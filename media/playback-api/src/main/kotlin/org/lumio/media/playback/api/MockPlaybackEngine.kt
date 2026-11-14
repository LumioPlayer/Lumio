package org.lumio.media.playback.api

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import org.lumio.core.model.playback.PlaybackError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-memory test implementation of [PlaybackEngine] for fast, hermetic JVM unit testing.
 */
class MockPlaybackEngine : PlaybackEngine {

    val mutableState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val state: StateFlow<PlaybackState> = mutableState.asStateFlow()

    val mutableTracks = MutableStateFlow(TracksState())
    override val tracks: StateFlow<TracksState> = mutableTracks.asStateFlow()

    val mutablePosition = MutableStateFlow(Duration.ZERO)
    override val position: StateFlow<Duration> = mutablePosition.asStateFlow()

    val mutableDuration = MutableStateFlow(Duration.ZERO)
    override val duration: StateFlow<Duration> = mutableDuration.asStateFlow()

    val mutableBufferedPosition = MutableStateFlow(Duration.ZERO)
    override val bufferedPosition: StateFlow<Duration> = mutableBufferedPosition.asStateFlow()

    val mutableErrors = MutableSharedFlow<PlaybackError>()
    override val errors: SharedFlow<PlaybackError> = mutableErrors.asSharedFlow()

    val mutableUserMessages = MutableSharedFlow<String>()
    override val userMessages: SharedFlow<String> = mutableUserMessages.asSharedFlow()

    val mutableIsAudioOnlyMode = MutableStateFlow(false)
    override val isAudioOnlyMode: StateFlow<Boolean> = mutableIsAudioOnlyMode.asStateFlow()

    val mutableCurrentCuesText = MutableStateFlow<String?>(null)
    override val currentCuesText: StateFlow<String?> = mutableCurrentCuesText.asStateFlow()

    val mutableCurrentCueBitmap = MutableStateFlow<Any?>(null)
    override val currentCueBitmap: StateFlow<Any?> = mutableCurrentCueBitmap.asStateFlow()

    override fun setAudioOnlyMode(enabled: Boolean) {
        mutableIsAudioOnlyMode.value = enabled
        if (enabled) {
            detachVideoOutput()
        }
    }

    val mutableCurrentMedia = MutableStateFlow<org.lumio.core.model.media.MediaItem?>(null)
    override val currentMedia: StateFlow<org.lumio.core.model.media.MediaItem?> = mutableCurrentMedia.asStateFlow()

    val mutableQueue = MutableStateFlow<List<org.lumio.core.model.media.MediaItem>>(emptyList())
    override val queue: StateFlow<List<org.lumio.core.model.media.MediaItem>> = mutableQueue.asStateFlow()

    val mutableCurrentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = mutableCurrentIndex.asStateFlow()

    val mutableIsShuffleEnabled = MutableStateFlow(false)
    override val isShuffleEnabled: StateFlow<Boolean> = mutableIsShuffleEnabled.asStateFlow()

    val mutableIsRepeatOneEnabled = MutableStateFlow(false)
    override val isRepeatOneEnabled: StateFlow<Boolean> = mutableIsRepeatOneEnabled.asStateFlow()

    val mutableRepeatMode = MutableStateFlow(RepeatMode.OFF)
    override val repeatMode: StateFlow<RepeatMode> = mutableRepeatMode.asStateFlow()

    val mutableAudioSessionId = MutableStateFlow(0)
    override val audioSessionId: StateFlow<Int> = mutableAudioSessionId.asStateFlow()

    val mutableDecoderPriority = MutableStateFlow(org.lumio.core.model.playback.DecoderPriority.HARDWARE)
    override val decoderPriority: StateFlow<org.lumio.core.model.playback.DecoderPriority> = mutableDecoderPriority.asStateFlow()

    val mutableVideoDimensions = MutableStateFlow(Triple(0, 0, 0))
    override val videoDimensions: StateFlow<Triple<Int, Int, Int>> = mutableVideoDimensions.asStateFlow()

    val mutableSleepTimerMinutes = MutableStateFlow<Int?>(null)
    override val sleepTimerMinutes: StateFlow<Int?> = mutableSleepTimerMinutes.asStateFlow()

    val mutableChapterFractions = MutableStateFlow<List<Float>>(emptyList())
    override val chapterFractions: StateFlow<List<Float>> = mutableChapterFractions.asStateFlow()

    var lastLoadedUri: String? = null
        private set
    var playbackSpeed: Float = 1.0f
        private set
    var audioDelayMs: Long = 0L
        private set
    var subtitleDelayMs: Long = 0L
        private set
    var isReleased: Boolean = false
        private set

    var strictDecoding: Boolean = false
        private set

    override fun setDecoderPriority(priority: org.lumio.core.model.playback.DecoderPriority) {
        mutableDecoderPriority.value = priority
    }

    override fun setStrictDecoding(enabled: Boolean) {
        strictDecoding = enabled
    }


    override suspend fun load(uri: String, startPosition: Duration) {
        lastLoadedUri = uri
        mutablePosition.value = startPosition
        mutableState.value = PlaybackState.Buffering
    }

    override suspend fun load(
        item: org.lumio.core.model.media.MediaItem,
        queue: List<org.lumio.core.model.media.MediaItem>,
        startPosition: Duration,
    ) {
        lastLoadedUri = item.uri.ifBlank { item.path.ifBlank { item.id } }
        mutableCurrentMedia.value = item
        mutableQueue.value = queue
        mutableCurrentIndex.value = queue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        mutablePosition.value = startPosition
        mutableState.value = PlaybackState.Buffering
    }

    override fun play() {
        mutableState.value = PlaybackState.Ready(isPlaying = true)
    }

    override fun pause() {
        mutableState.value = PlaybackState.Ready(isPlaying = false)
    }

    override fun seekTo(position: Duration) {
        mutablePosition.value = position
    }

    override fun playNext() {
        val q = mutableQueue.value
        val idx = mutableCurrentIndex.value
        if (q.isNotEmpty() && idx < q.lastIndex) {
            mutableCurrentIndex.value = idx + 1
            mutableCurrentMedia.value = q[idx + 1]
            lastLoadedUri = q[idx + 1].uri.ifBlank { q[idx + 1].path }
        }
    }

    override fun playPrevious() {
        val q = mutableQueue.value
        val idx = mutableCurrentIndex.value
        if (q.isNotEmpty() && idx > 0) {
            mutableCurrentIndex.value = idx - 1
            mutableCurrentMedia.value = q[idx - 1]
            lastLoadedUri = q[idx - 1].uri.ifBlank { q[idx - 1].path }
        }
    }

    override fun toggleShuffle() {
        mutableIsShuffleEnabled.value = !mutableIsShuffleEnabled.value
    }

    override fun toggleRepeat() {
        val nextMode = when (mutableRepeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        mutableRepeatMode.value = nextMode
        mutableIsRepeatOneEnabled.value = (nextMode == RepeatMode.ONE)
    }

    override fun playQueueIndex(index: Int) {
        val q = mutableQueue.value
        if (index in q.indices) {
            mutableCurrentIndex.value = index
            mutableCurrentMedia.value = q[index]
            lastLoadedUri = q[index].uri.ifBlank { q[index].path }
        }
    }

    override fun stop() {
        mutableState.value = PlaybackState.Idle
        mutableCurrentMedia.value = null
    }

    override fun addToQueue(item: org.lumio.core.model.media.MediaItem) {
        mutableQueue.value = mutableQueue.value + item
    }

    override fun updateQueue(items: List<org.lumio.core.model.media.MediaItem>, currentItem: org.lumio.core.model.media.MediaItem) {
        val targetIdx = items.indexOfFirst { it.id == currentItem.id }.coerceAtLeast(0)
        mutableQueue.value = items
        mutableCurrentIndex.value = targetIdx
    }

    override fun playNext(item: org.lumio.core.model.media.MediaItem) {
        val q = mutableQueue.value.toMutableList()
        val currentIdx = mutableCurrentIndex.value
        val insertIdx = (currentIdx + 1).coerceAtMost(q.size)
        q.add(insertIdx, item)
        mutableQueue.value = q
    }

    override fun setSpeed(speed: Float) {
        playbackSpeed = speed
    }

    override fun selectAudioTrack(trackId: String) {
        mutableTracks.value = mutableTracks.value.copy(selectedAudioTrackId = trackId)
    }

    override fun selectSubtitleTrack(trackId: String?) {
        mutableTracks.value = mutableTracks.value.copy(selectedSubtitleTrackId = trackId)
    }

    override fun setSubtitleDelay(delayMs: Long) {
        subtitleDelayMs = delayMs
    }

    override fun setAudioDelay(delayMs: Long) {
        audioDelayMs = delayMs
    }

    override fun setSleepTimer(minutes: Int?) {
        mutableSleepTimerMinutes.value = minutes
    }

    var attachedOutput: Any? = null
        private set

    override fun attachVideoOutput(output: Any) {
        attachedOutput = output
    }

    override fun detachVideoOutput() {
        attachedOutput = null
    }

    override fun release() {
        isReleased = true
        attachedOutput = null
        mutableState.value = PlaybackState.Idle
    }

    // Helper functions for test manipulation
    fun simulateReady(duration: Duration = 120_000.milliseconds) {
        mutableDuration.value = duration
        mutableState.value = PlaybackState.Ready(isPlaying = true)
    }

    fun simulatePositionTick(currentPosition: Duration) {
        mutablePosition.value = currentPosition
    }

    suspend fun simulateError(error: PlaybackError) {
        mutableState.value = PlaybackState.Error(error)
        mutableErrors.emit(error)
    }
}
