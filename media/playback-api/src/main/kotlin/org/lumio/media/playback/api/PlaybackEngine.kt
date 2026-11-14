package org.lumio.media.playback.api

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackError
import kotlin.time.Duration

/**
 * Universal abstraction for video/audio playback engines (Media3, libVLC, or Mock for tests).
 * Application layer and ViewModels communicate exclusively through this interface.
 *
 * Implements ADR-001 (Media3 as primary) and ADR-004 (Granular StateFlow streams).
 */
interface PlaybackEngine {
    val state: StateFlow<PlaybackState>
    val tracks: StateFlow<TracksState>
    val position: StateFlow<Duration>
    val duration: StateFlow<Duration>
    val bufferedPosition: StateFlow<Duration>
    val errors: SharedFlow<PlaybackError>

    val currentMedia: StateFlow<MediaItem?>
    val queue: StateFlow<List<MediaItem>>
    val currentIndex: StateFlow<Int>
    val isShuffleEnabled: StateFlow<Boolean>
    val isRepeatOneEnabled: StateFlow<Boolean>
    val repeatMode: StateFlow<RepeatMode>
    val audioSessionId: StateFlow<Int>
    /** The decoding mode the user requested. Fallbacks never change this. */
    val decoderPriority: StateFlow<org.lumio.core.model.playback.DecoderPriority>

    /** What is really decoding video right now (null until a video decoder is initialised). */
    val activeDecoder: StateFlow<org.lumio.core.model.playback.ActiveDecoder?>
        get() = kotlinx.coroutines.flow.MutableStateFlow(null)

    /**
     * Increments every time the video surface must be recreated (decoder change or fallback).
     * The UI keys its video view on this value so each decoder starts on a fresh surface.
     */
    val videoSurfaceGeneration: StateFlow<Int>
        get() = kotlinx.coroutines.flow.MutableStateFlow(0)
    val videoDimensions: StateFlow<Triple<Int, Int, Int>> // width, height, unappliedRotationDegrees
    val sleepTimerMinutes: StateFlow<Int?>
    val chapterFractions: StateFlow<List<Float>>
        get() = kotlinx.coroutines.flow.MutableStateFlow(emptyList())
    val currentCuesText: StateFlow<String?>
        get() = kotlinx.coroutines.flow.MutableStateFlow(null)
    val currentCueBitmap: StateFlow<Any?>
        get() = kotlinx.coroutines.flow.MutableStateFlow(null)
    val userMessages: SharedFlow<String>
        get() = kotlinx.coroutines.flow.MutableSharedFlow()
    val isAudioOnlyMode: StateFlow<Boolean>
        get() = kotlinx.coroutines.flow.MutableStateFlow(false)

    suspend fun load(uri: String, startPosition: Duration = Duration.ZERO)
    suspend fun load(item: MediaItem, queue: List<MediaItem> = listOf(item), startPosition: Duration = Duration.ZERO)
    suspend fun loadQueue(items: List<MediaItem>, startIndex: Int = 0, startPosition: Duration = Duration.ZERO) {
        val target = items.getOrNull(startIndex) ?: return
        load(target, items, startPosition)
    }
    fun play()
    fun pause()
    fun seekTo(position: Duration)
    fun seekTo(position: Duration, fastSync: Boolean) {
        seekTo(position)
    }
    fun playNext()
    fun playPrevious()
    fun toggleShuffle()
    fun toggleRepeat()
    fun playQueueIndex(index: Int)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) {}
    fun removeQueueItem(index: Int) {}
    fun addToQueue(item: MediaItem) {}
    fun updateQueue(items: List<MediaItem>, currentItem: MediaItem) {}
    fun playNext(item: MediaItem) {}
    fun stop()

    fun setSpeed(speed: Float)
    fun setDecoderPriority(priority: org.lumio.core.model.playback.DecoderPriority)
    fun setStrictDecoding(enabled: Boolean) {}
    fun selectAudioTrack(trackId: String)
    fun selectSubtitleTrack(trackId: String?)
    fun setSubtitleDelay(delayMs: Long)
    fun setAudioDelay(delayMs: Long)
    fun setSleepTimer(minutes: Int?)
    fun setPreferredAudioDevice(deviceInfo: Any?) {}

    fun attachVideoOutput(output: Any)
    fun detachVideoOutput()
    fun setAudioOnlyMode(enabled: Boolean) {}

    fun release()
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}
