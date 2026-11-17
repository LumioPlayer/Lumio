package org.lumio.feature.player

import androidx.compose.runtime.Immutable
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackError
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState
import kotlin.time.Duration

enum class VideoResizeMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    CROP("Crop"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    ORIGINAL("Original"),
}

enum class ActiveSheet {
    NONE,
    AUDIO_TRACKS,
    SUBTITLE_TRACKS,
    SUBTITLE_STYLES,
    ONLINE_SUBTITLES,
    SPEED,
    ASPECT_RATIO,
    SLEEP_TIMER,
    MEDIA_INFO,
    QUEUE,
    LYRICS,
    EQUALIZER,
    DECODER,
    MORE_OPTIONS,
    AUDIO_OUTPUT,
    SCREENCAST,
    CHANNELS,
}

enum class SyncAdjustmentMode {
    AUDIO,
    SUBTITLE,
}

@Immutable
data class PlayerUiState(
    val mediaItem: MediaItem? = null,
    val playbackState: PlaybackState = PlaybackState.Idle,
    val tracksState: TracksState = TracksState(),
    val currentPosition: Duration = Duration.ZERO,
    val duration: Duration = Duration.ZERO,
    val bufferedPosition: Duration = Duration.ZERO,
    val playbackSpeed: Float = 1.0f,
    val isControlsVisible: Boolean = true,
    val isLocked: Boolean = false,
    val resizeMode: VideoResizeMode = VideoResizeMode.FIT,
    val zoomResetTrigger: Long = 0L,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val error: PlaybackError? = null,
    val brightnessPercent: Float? = null,
    val currentBrightness: Float? = null,
    val volumePercent: Float? = null,
    val currentVolume: Float = 0.5f,
    val seekPreviewPosition: Duration? = null,
    val seekPreviewDeltaMs: Long? = null,
    val sleepTimerRemainingMinutes: Int? = null,
    val doubleTapSeekSeconds: Int = 10,
    val volumeGestureEnabled: Boolean = true,
    val brightnessGestureEnabled: Boolean = true,
    val seekGestureEnabled: Boolean = true,
    val debugOverlayEnabled: Boolean = false,
    val volumeBoostLimit: Int = 200,
    val defaultSleepTimerMinutes: Int = 30,
    val subtitleEncoding: String = "UTF-8",
    val queue: List<MediaItem> = emptyList(),
    val currentIndex: Int = 0,
    val isShuffleEnabled: Boolean = false,
    val isRepeatOneEnabled: Boolean = false,
    val repeatMode: org.lumio.media.playback.api.RepeatMode = org.lumio.media.playback.api.RepeatMode.OFF,
    val isFavorite: Boolean = false,
    val systemVolume: Float = 0.5f,
    val isMuted: Boolean = false,
    val equalizerState: org.lumio.core.platform.audio.EqualizerState = org.lumio.core.platform.audio.EqualizerState(),
    /** The decoding mode the user requested. */
    val decoderPriority: org.lumio.core.model.playback.DecoderPriority = org.lumio.core.model.playback.DecoderPriority.Default,
    /** What is actually decoding video (differs from [decoderPriority] after a fallback). */
    val activeDecoder: org.lumio.core.model.playback.ActiveDecoder? = null,
    /** Changes whenever the video surface must be recreated; the video view is keyed on it. */
    val videoSurfaceGeneration: Int = 0,
    val videoWidth: Int? = null,
    val videoHeight: Int? = null,
    val videoRotation: Int? = null,
    val lyrics: org.lumio.core.model.media.Lyrics? = null,
    val currentLyricIndex: Int = -1,
    val isLoadingLyrics: Boolean = false,
    val isLyricsOffline: Boolean = false,
    val forceAudioMode: Boolean = false,
    val subtitleStyle: org.lumio.feature.player.model.SubtitleStyleConfig = org.lumio.feature.player.model.SubtitleStyleConfig(),
    val subtitleDelayMs: Long = 0L,
    val audioDelayMs: Long = 0L,
    val activeSyncMode: SyncAdjustmentMode? = null,
    val subtitleSpeed: Float = 1.0f,
    val activeExternalSubtitleUri: String? = null,
    val activeExternalSubtitleName: String? = null,
    val activeSubtitleCueText: String? = null,
    val activeSubtitleCueBitmap: android.graphics.Bitmap? = null,
    val activeSecondarySubtitleCueText: String? = null,
    val selectedSecondarySubtitleTrackId: String? = null,
    val isExternalSubtitleActive: Boolean = false,
    val subtitleNotificationMessage: String? = null,
    val abRepeatStart: Duration? = null,
    val abRepeatEnd: Duration? = null,
    val chapterFractions: List<Float> = emptyList(),
    val resumePromptPositionMs: Long? = null,
    val isInPipMode: Boolean = false,
    val showRemainingTime: Boolean = false,
    val hudMessage: String? = null,
    val screenshotFeedback: String? = null,
    val quickActions: List<PlayerQuickAction> = listOf(
        PlayerQuickAction.SUBTITLES,
        PlayerQuickAction.AUDIO_TRACK,
        PlayerQuickAction.SPEED,
        PlayerQuickAction.AB_LOOP,
    ),
    val playWhenReady: Boolean = false,
    val audioOutputDevices: List<org.lumio.core.platform.audio.AudioOutputDevice> = emptyList(),
    val onlineSubtitles: List<org.lumio.media.subtitles.RemoteSubtitle> = emptyList(),
    val isSearchingOnlineSubtitles: Boolean = false,
    val onlineSubtitlesError: String? = null,
    val isExternalDisplayConnected: Boolean = false,
    val externalDisplayName: String? = null,
    val isCastConnected: Boolean = false,
    val castDeviceName: String? = null,
    val isCastingMedia: Boolean = false,
    val isRemotePlaying: Boolean = false,
    val isRemoteBuffering: Boolean = false,
) {
    val isPlaying: Boolean
        get() = if (isCastingMedia) {
            isRemotePlaying
        } else {
            (playbackState as? PlaybackState.Ready)?.isPlaying == true ||
                (playbackState is PlaybackState.Buffering && playWhenReady)
        }

    val isBuffering: Boolean
        get() = playbackState is PlaybackState.Buffering
}

enum class PlayerQuickAction(val label: String) {
    SUBTITLES("Subtitles"),
    AUDIO_TRACK("Audio Track"),
    SPEED("Speed"),
    AB_LOOP("A-B Loop"),
    EQUALIZER("Equalizer"),
    SLEEP_TIMER("Sleep Timer"),
    LOCK("Lock"),
    ORIENTATION("Rotate"),
    ASPECT_RATIO("Aspect Ratio"),
    SCREENSHOT("Screenshot"),
    AUDIO_MODE("Audio Mode"),
}
