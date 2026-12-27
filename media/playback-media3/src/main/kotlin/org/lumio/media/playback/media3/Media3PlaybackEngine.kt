package org.lumio.media.playback.media3

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import org.lumio.media.playback.media3.service.LumioPlaybackService
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.withContext
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.PlayerView
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.launch
import org.lumio.core.common.PlaybackActivityGate
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import org.lumio.core.model.playback.ActiveDecoder
import org.lumio.core.model.playback.DecoderFailureKind
import org.lumio.core.model.playback.DecoderFallbackPolicy
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.core.model.playback.FallbackDecision
import org.lumio.core.model.playback.PlaybackError
import org.lumio.core.model.playback.TrackInfo
import org.lumio.core.model.playback.TrackType
import org.lumio.media.playback.api.PlaybackEngine
import org.lumio.media.playback.media3.codec.DecoderFailureClassifier
import org.lumio.media.playback.media3.codec.DecoderOutcomeStore
import org.lumio.media.playback.media3.codec.StageMediaCodecSelector
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val TAG = "Media3PlaybackEngine"
private const val ACTION_NOTIFICATION_DISMISSED = "androidx.media3.session.action.NOTIFICATION_DISMISSED"
private const val POSITION_TICK_MS = 200L
private const val RELEASE_TIMEOUT_MS = 2_000L
private const val SURFACE_HANDOFF_TIMEOUT_MS = 1_500L
private const val FIRST_FRAME_WINDOW_MS = 1_600L
private const val FIRST_FRAME_WINDOWS = 3
private const val PROGRESS_EPSILON_MS = 150L

/**
 * How much media must be buffered before a missing picture counts as a stall rather than ordinary
 * loading. A wedged hardware decoder accepts input and reports progress here while never rendering,
 * so this threshold separates it from a source that simply has not delivered data yet.
 */
private const val STALL_BUFFERED_THRESHOLD_MS = 2_000L

/**
 * What the frame watchdog should do when a window elapses without a picture.
 *
 * Split out of [Media3PlaybackEngine.armFirstFrameWatchdog] because the decision is the part that
 * is easy to get wrong and impossible to test through a real MediaCodec: whether the stall counters
 * reset, how many attempts are left, and whether a second hang should escalate instead of rebuilding.
 */
internal enum class StallAction {
    /** No stall: the watchdog keeps waiting. */
    Wait,

    /** Keep waiting, and treat any picture from here on as not proof of a working decoder. */
    WaitAndForgetFrame,

    /** A silent hang with a fresh codec instance still worth trying. */
    RebuildSameStage,

    /** The format hung again (or software hung); try the next stage. */
    Escalate,
}

/** Whether the current tick's snapshot looks like a decoder that got data but produced no picture. */
internal fun isDecoderStall(
    playWhenReady: Boolean,
    hasVideoOutput: Boolean,
    playbackState: Int,
    bufferedMs: Long,
): Boolean = playWhenReady &&
    hasVideoOutput &&
    (playbackState == Player.STATE_READY || playbackState == Player.STATE_BUFFERING) &&
    bufferedMs >= STALL_BUFFERED_THRESHOLD_MS

internal fun shouldArmWatchdogOnPlay(
    isAudioOnlyMode: Boolean,
    isAudioItem: Boolean,
    playbackState: Int,
    firstFrameRendered: Boolean,
    frameWatchdogRunning: Boolean,
): Boolean = !isAudioOnlyMode &&
    !isAudioItem &&
    playbackState != Player.STATE_IDLE &&
    playbackState != Player.STATE_ENDED &&
    !firstFrameRendered &&
    !frameWatchdogRunning

internal fun isWatchdogTimeoutStall(
    firstFrameRendered: Boolean,
    playWhenReady: Boolean,
    hasVideoOutput: Boolean,
    playbackState: Int,
    bufferedMs: Long,
): Boolean = !firstFrameRendered &&
    playWhenReady &&
    hasVideoOutput &&
    (playbackState == Player.STATE_READY ||
        (playbackState == Player.STATE_BUFFERING && bufferedMs >= STALL_BUFFERED_THRESHOLD_MS))

/**
 * Decides what to do when a full watchdog window passes without a frame.
 *
 * A fresh codec instance is worth exactly one try per clip: the first `RebuildSameStage` replaces
 * it, so a second hang on the same hardware proves the format is the problem. Hangs on software,
 * or while the user has pinned the stage, go straight to `Escalate` -- there is no stage below to
 * rebuild into, and rebuilding software forever would just loop.
 *
 * @param lastTick true on the final window, the only point at which a stall is acted on.
 * @param stage the stage the watchdog was armed for.
 * @param firstFrameRendered whether a picture has been seen on this decoder instance.
 * @param timeProgressed whether the timeline moved during the window (buffering, not a freeze).
 * @param stallFailuresOnCurrentItem failures counted for this clip so far.
 * @param strict whether the user pinned the stage and fallbacks are disabled.
 */
internal fun decideStallAction(
    lastTick: Boolean,
    stage: DecoderPriority,
    firstFrameRendered: Boolean,
    timeProgressed: Boolean,
    stallFailuresOnCurrentItem: Int,
    strict: Boolean,
): StallAction {
    if (!lastTick) return StallAction.Wait
    if (firstFrameRendered) return StallAction.Wait
    if (strict) return StallAction.Escalate
    if (stage != DecoderPriority.HARDWARE && stage != DecoderPriority.AUTO) return StallAction.Escalate
    // Timeline moving on a decoder that has never produced a picture here is buffering or a
    // slow first frame, not a wedge -- the clock running is evidence the pipeline is alive.
    // This only applies before the first failed window; once a hang has been counted, a clock
    // that keeps running while the picture stays frozen is the exact wedge this guards.
    if (timeProgressed && stallFailuresOnCurrentItem == 0) return StallAction.WaitAndForgetFrame
    // One rebuild per clip on hardware: 0 failures -> rebuild, 1 -> escalate. Software never
    // rebuilds into itself; there is no lower stage, so it escalates on the first hang.
    return if (stallFailuresOnCurrentItem == 0) StallAction.RebuildSameStage else StallAction.Escalate
}

@OptIn(UnstableApi::class)
class Media3PlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.Main) private val mainDispatcher: CoroutineDispatcher,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = kotlinx.coroutines.Dispatchers.IO,
) : PlaybackEngine {

    private val scope = CoroutineScope(mainDispatcher + kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.CoroutineExceptionHandler { _, t ->
        LumioLog.e(TAG, "Unhandled coroutine error in engine: ${t.message}", t)
    })
    private var positionTickerJob: Job? = null
    private var loadJob: Job? = null
    @Volatile
    private var isSeeking = false
    private var lastSeekTimestamp = 0L
    private var lastPlayPreviousTimestamp = 0L

    private var trackSelector = DefaultTrackSelector(context)

    @Volatile
    private var _player: ExoPlayer? = null

    @Volatile
    private var _mediaSession: androidx.media3.session.MediaSession? = null

    @Volatile
    private var currentVideoOutput: Any? = null

    private val mediaSourceProvider: org.lumio.media.network.MediaSourceProvider = org.lumio.media.network.MediaSourceProvider()
    private val httpDataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
        .setUserAgent("Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36 Lumio/1.0")
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(30_000)
        .setAllowCrossProtocolRedirects(true)
        .setKeepPostFor302Redirects(true)
        .setDefaultRequestProperties(
            mapOf(
                "Accept" to "*/*",
                "Accept-Language" to "en-US,en;q=0.9",
                "Accept-Encoding" to "identity",
            ),
        )

    private val audioDelayProcessor = AudioDelayProcessor()
    @Volatile
    private var currentSubtitleDelayMs = 0L

    @Volatile
    private var isNoisyReceiverRegistered = false
    private val becomingNoisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: android.content.Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                LumioLog.i(TAG, "Audio becoming noisy received -> pausing playback immediately")
                pause()
            }
        }
    }

    private fun registerNoisyReceiver() {
        if (!isNoisyReceiverRegistered) {
            try {
                val filter = android.content.IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                androidx.core.content.ContextCompat.registerReceiver(
                    context,
                    becomingNoisyReceiver,
                    filter,
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                isNoisyReceiverRegistered = true
            } catch (e: Exception) {
                LumioLog.w(TAG, "Failed to register becoming noisy receiver: ${e.message}")
            }
        }
    }

    private fun unregisterNoisyReceiver() {
        if (isNoisyReceiverRegistered) {
            try {
                context.unregisterReceiver(becomingNoisyReceiver)
            } catch (_: Exception) {}
            isNoisyReceiverRegistered = false
        }
    }

    // --- Decoder session ------------------------------------------------------------------------
    // The user's requested mode is strictly separate from the stage that is actually running.
    // Fallbacks change desiredStage/activeStage and fallbackReason, never _decoderPriority.
    private val _decoderPriority = MutableStateFlow(DecoderPriority.Default)
    override val decoderPriority: StateFlow<DecoderPriority> = _decoderPriority.asStateFlow()

    private val _activeDecoder = MutableStateFlow<ActiveDecoder?>(null)
    override val activeDecoder: StateFlow<ActiveDecoder?> = _activeDecoder.asStateFlow()

    private val _videoSurfaceGeneration = MutableStateFlow(0)
    override val videoSurfaceGeneration: StateFlow<Int> = _videoSurfaceGeneration.asStateFlow()

    @Volatile
    private var strictDecoding = false

    /** Stage the current ExoPlayer instance was built for. */
    @Volatile
    private var activeStage = DecoderPriority.Default

    /** Stage the player should be built for: the requested mode, unless a fallback is in effect. */
    @Volatile
    private var desiredStage = DecoderPriority.Default

    @Volatile
    private var stageRebuildRequested = false

    @Volatile
    private var fallbackReason: String? = null

    /** Incremented whenever a player is built or the engine is released; lets async work detect staleness. */
    @Volatile
    private var playerGeneration = 0

    // Mutated on the main thread only (player callbacks, UI calls and the engine scope all run there).
    private val attemptedStages = mutableSetOf<DecoderPriority>()
    private var transientDecoderRetries = 0
    private val stageMutex = Mutex()
    private var surfaceAwaiter: CompletableDeferred<Unit>? = null

    @Volatile
    private var firstFrameRendered = false
    private var resumeAttemptedPositionMs: Long = 0L

    /**
     * True while a frame watchdog is running. The watchdog is armed for every decoder start and
     * every resume; arming again while one is healthy would restart its window on a play/pause
     * stutter, so the resume path checks this before re-arming.
     */
    @Volatile
    private var frameWatchdogRunning = false

    /** The last one-shot restart-from-zero after a failed resume; null once spent. */
    private var resumeRestartAnchorMs: Long? = null
    @Volatile
    private var loadStartTimeMs = 0L
    private var firstFrameWatchdogJob: Job? = null
    private var lastVideoFormat: androidx.media3.common.Format? = null
    private var lastAudioFormat: androidx.media3.common.Format? = null
    private var prepareTimeMs: Long = 0L

    /**
     * Decoder stalls (no frame at all) seen while playing the current clip. A silent hardware hang
     * counts as TWO: the first one is survived by rebuilding the player for a fresh codec instance,
     * the second one proves the format, not the instance, is the problem.
     */
    private var stallFailuresOnCurrentItem = 0

    /** Format key whose hardware decoder failed; consulted by [StageMediaCodecSelector]. */
    @Volatile
    private var blockedHardwareFormatKey: String? = null
    private val decoderOutcomes = DecoderOutcomeStore(context)

    init {
        // Warm the preferences file off the main thread so later lookups never touch the disk there.
        scope.launch(ioDispatcher) { decoderOutcomes.forget("__warmup") }
    }

    private val _videoDimensions = MutableStateFlow(Triple(0, 0, 0))
    override val videoDimensions: StateFlow<Triple<Int, Int, Int>> = _videoDimensions.asStateFlow()

    /**
     * Marks the current clip's size as not yet known. Called on every clip change -- explicit
     * loads and in-player next/previous alike -- because the UI derives the playing orientation
     * from these dimensions and must never describe the previous clip once the id has changed.
     */
    internal fun onClipDimensionsUnknown() {
        _videoDimensions.value = Triple(0, 0, 0)
    }

    private val _sleepTimerMinutes = MutableStateFlow<Int?>(null)
    override val sleepTimerMinutes: StateFlow<Int?> = _sleepTimerMinutes.asStateFlow()
    private var sleepTimerJob: Job? = null

    private val _chapterFractions = MutableStateFlow<List<Float>>(emptyList())
    override val chapterFractions: StateFlow<List<Float>> = _chapterFractions.asStateFlow()

    private val _currentCuesText = MutableStateFlow<String?>(null)
    override val currentCuesText: StateFlow<String?> = _currentCuesText.asStateFlow()

    private val _currentCueBitmap = MutableStateFlow<Any?>(null)
    override val currentCueBitmap: StateFlow<Any?> = _currentCueBitmap.asStateFlow()

    private val _userMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    override val userMessages: SharedFlow<String> = _userMessages.asSharedFlow()

    @Volatile
    private var lastLoadedMediaId: String? = null
    private var pendingSelectedAudioTrackId: String? = null
    private var pendingSelectedSubtitleTrackId: String? = null

    private val defaultAudioAttributes = androidx.media3.common.AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    private var isBypassingAudioFocus = false
    private var preScrubVolume: Float? = null
    private var lastSeekTimestampMs: Long = 0L

    val mediaSession: androidx.media3.session.MediaSession?
        get() {
            if (_player == null) {
                val unused = player
            }
            return _mediaSession
        }

    val player: ExoPlayer
        get() {
            return _player ?: synchronized(this) {
                _player ?: createPlayer().also { _player = it }
            }
        }

    private fun createPlayer(): ExoPlayer {
        val stage = desiredStage
        activeStage = stage
        // Extension renderers only contribute FFmpeg *audio* here. The video stage is chosen explicitly
        // in buildVideoRenderers, so audio decoding never depends on the video decoder mode.
        val extensionRendererMode = DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON

        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): androidx.media3.exoplayer.audio.AudioSink? {
                return androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor))
                    .build()
            }

            override fun buildAudioRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
                enableDecoderFallback: Boolean,
                audioSink: androidx.media3.exoplayer.audio.AudioSink,
                eventHandler: android.os.Handler,
                eventListener: androidx.media3.exoplayer.audio.AudioRendererEventListener,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                // Ensure audio decoding can always utilize native software extensions (e.g. FFmpeg for AC-3 / DTS)
                // even when video decoder priority is forced to hardware.
                val audioExtensionMode = if (extensionRendererMode == EXTENSION_RENDERER_MODE_OFF) {
                    EXTENSION_RENDERER_MODE_ON
                } else {
                    extensionRendererMode
                }
                super.buildAudioRenderers(
                    context,
                    audioExtensionMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    audioSink,
                    eventHandler,
                    eventListener,
                    out,
                )
            }

            override fun buildVideoRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
                enableDecoderFallback: Boolean,
                eventHandler: android.os.Handler,
                eventListener: androidx.media3.exoplayer.video.VideoRendererEventListener,
                allowedVideoJoiningTimeMs: Long,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                if (activeStage == DecoderPriority.SOFTWARE && org.lumio.native.ffmpeg.FfmpegDecoderExtension.isVideoAvailable) {
                    // Prefer high-performance native FFmpeg software video renderer in SOFTWARE mode
                    out.add(
                        org.lumio.native.ffmpeg.FfmpegVideoRenderer(
                            allowedVideoJoiningTimeMs,
                            eventHandler,
                            eventListener,
                            50,
                        ),
                    )
                    super.buildVideoRenderers(
                        context,
                        DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        eventHandler,
                        eventListener,
                        allowedVideoJoiningTimeMs,
                        out,
                    )
                } else {
                    // Video Renderer 0: Hardware MediaCodec video renderer
                    super.buildVideoRenderers(
                        context,
                        DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF,
                        mediaCodecSelector,
                        enableDecoderFallback,
                        eventHandler,
                        eventListener,
                        allowedVideoJoiningTimeMs,
                        out,
                    )
                    // Video Renderer 1: High-Performance native FFmpeg software video renderer
                    if (org.lumio.native.ffmpeg.FfmpegDecoderExtension.isVideoAvailable) {
                        out.add(
                            org.lumio.native.ffmpeg.FfmpegVideoRenderer(
                                allowedVideoJoiningTimeMs,
                                eventHandler,
                                eventListener,
                                50,
                            ),
                        )
                    }
                }
            }

            override fun buildTextRenderers(
                context: Context,
                output: androidx.media3.exoplayer.text.TextOutput,
                outputLooper: android.os.Looper,
                extensionRendererMode: Int,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                val temp = java.util.ArrayList<androidx.media3.exoplayer.Renderer>()
                super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, temp)
                for (renderer in temp) {
                    out.add(DelayedTextRenderer(renderer) { currentSubtitleDelayMs })
                }
            }
        }
            // Strict mode owns decoding selection: no silent auto-fallback inside Media3.
            .setExtensionRendererMode(extensionRendererMode)
            .setEnableDecoderFallback(!strictDecoding)
            .setAllowedVideoJoiningTimeMs(DefaultRenderersFactory.DEFAULT_ALLOWED_VIDEO_JOINING_TIME_MS)
            .setMediaCodecSelector(
                StageMediaCodecSelector.create(
                    stageProvider = { activeStage },
                    blockKnownBadHardware = { blockedHardwareForMime(it) },
                    formatCodecsProvider = { lastVideoFormat?.codecs },
                ),
            )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            renderersFactory.forceEnableMediaCodecAsynchronousQueueing()
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 2_000,
                /* maxBufferMs = */ 10_000,
                /* bufferForPlaybackMs = */ 300,
                /* bufferForPlaybackAfterRebufferMs = */ 800,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(/* backBufferDurationMs = */ 3_000, /* retainBackBufferFromKeyframe = */ true)
            .build()

        val defaultExtractorsFactory = androidx.media3.extractor.DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(false)
            .setMatroskaExtractorFlags(0)
            .setMp4ExtractorFlags(0)
        val extractorsFactory = org.lumio.media.playback.media3.extractor.LumioExtractorsFactory(context, defaultExtractorsFactory)
        val upstreamDataSourceFactory = androidx.media3.datasource.DefaultDataSource.Factory(context, httpDataSourceFactory)
        val mediaSourceFactory = androidx.media3.exoplayer.source.DefaultMediaSourceFactory(upstreamDataSourceFactory, extractorsFactory)

        val currentParams = trackSelector.parameters
        val currentTrackSelector = DefaultTrackSelector(context, currentParams).also { trackSelector = it }

        val exo = ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(currentTrackSelector)
            .setLoadControl(loadControl)
            .setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setSeekParameters(SeekParameters.DEFAULT)
            .setReleaseTimeoutMs(RELEASE_TIMEOUT_MS)
            .build()
            .apply {
                addListener(playerListener)
                addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
                    override fun onAudioSessionIdChanged(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        audioSessionId: Int,
                    ) {
                        _audioSessionId.value = audioSessionId
                    }

                    override fun onAudioInputFormatChanged(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        format: androidx.media3.common.Format,
                        decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
                    ) {
                        lastAudioFormat = format
                    }

                    override fun onVideoInputFormatChanged(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        format: androidx.media3.common.Format,
                        decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
                    ) {
                        lastVideoFormat = format
                    }

                    override fun onAudioDecoderInitialized(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long,
                    ) {
                        val format = lastAudioFormat
                        android.util.Log.d(
                            "DECODER_DEBUG",
                            "[AUDIO_DECODER_INIT] name=$decoderName, initDurationMs=${initializationDurationMs}ms, rate=${format?.sampleRate}Hz, channels=${format?.channelCount}, mime=${format?.sampleMimeType}",
                        )
                    }

                    override fun onVideoDecoderInitialized(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        decoderName: String,
                        initializedTimestampMs: Long,
                        initializationDurationMs: Long,
                    ) {
                        val format = lastVideoFormat
                        val isHw = StageMediaCodecSelector.isHardwareDecoderName(decoderName)
                            ?: (activeStage != DecoderPriority.SOFTWARE && !decoderName.contains("android", ignoreCase = true) && !decoderName.contains("google", ignoreCase = true) && !decoderName.contains("ffmpeg", ignoreCase = true))
                        android.util.Log.d(
                            "DECODER_DEBUG",
                            "[VIDEO_DECODER_INIT] name=$decoderName, isHardware=$isHw, initDurationMs=${initializationDurationMs}ms, format=${format?.width}x${format?.height}, mime=${format?.sampleMimeType}, color=${format?.colorInfo}",
                        )
                        LumioLog.i(
                            TAG,
                            "Video decoder initialized: decoderName=$decoderName, initDurationMs=${initializationDurationMs}ms, stage=$activeStage, requested=${_decoderPriority.value}",
                        )
                        val isSw = !isHw || activeStage == DecoderPriority.SOFTWARE
                        val resolvedStage = if (isSw) DecoderPriority.SOFTWARE else DecoderPriority.HARDWARE
                        _activeDecoder.value = ActiveDecoder(decoderName, resolvedStage, fallbackReason)
                        firstFrameRendered = false
                        armFirstFrameWatchdog()
                    }

                    override fun onRenderedFirstFrame(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        output: Any,
                        renderTimeMs: Long,
                    ) {
                        val elapsed = if (prepareTimeMs > 0L) System.currentTimeMillis() - prepareTimeMs else (if (loadStartTimeMs > 0L) System.currentTimeMillis() - loadStartTimeMs else 0L)
                        android.util.Log.d("DECODER_DEBUG", "[FIRST_FRAME] rendered in ${elapsed}ms")
                    }

                    override fun onDroppedVideoFrames(
                        eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                        droppedFrames: Int,
                        elapsedMs: Long,
                    ) {
                        android.util.Log.d(
                            "DECODER_DEBUG",
                            "[DROPPED_FRAMES] count=$droppedFrames, elapsedMs=${elapsedMs}ms",
                        )
                    }
                })
            }
        _audioSessionId.value = exo.audioSessionId

        try {
            val sessionActivityIntent = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
                ?.apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            val pendingIntent = sessionActivityIntent?.let {
                android.app.PendingIntent.getActivity(
                    context,
                    0,
                    it,
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

            val sessionPlayer = createSessionPlayer(exo)

            if (_mediaSession != null) {
                _mediaSession?.player = sessionPlayer
            } else {
                val sessionCallback = object : androidx.media3.session.MediaSession.Callback {
                    override fun onConnect(
                        session: androidx.media3.session.MediaSession,
                        controller: androidx.media3.session.MediaSession.ControllerInfo,
                    ): androidx.media3.session.MediaSession.ConnectionResult {
                        val availablePlayerCommands = session.player.availableCommands.buildUpon()
                            .add(Player.COMMAND_PLAY_PAUSE)
                            .add(Player.COMMAND_STOP)
                            .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .build()
                        val availableSessionCommands = androidx.media3.session.MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                            .add(SessionCommand(ACTION_NOTIFICATION_DISMISSED, Bundle.EMPTY))
                            .build()
                        return androidx.media3.session.MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                            .setAvailablePlayerCommands(availablePlayerCommands)
                            .setAvailableSessionCommands(availableSessionCommands)
                            .build()
                    }

                    override fun onMediaButtonEvent(
                        session: androidx.media3.session.MediaSession,
                        controllerInfo: androidx.media3.session.MediaSession.ControllerInfo,
                        intent: Intent,
                    ): Boolean {
                        val keyEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                        }
                        if (keyEvent != null && (keyEvent.action == KeyEvent.ACTION_DOWN || keyEvent.action == KeyEvent.ACTION_UP)) {
                            if (keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_STOP) {
                                LumioLog.i(TAG, "Notification dismissed by user (KEYCODE_MEDIA_STOP in onMediaButtonEvent). Stopping playback.")
                                stop()
                                return true
                            }
                        }
                        return super.onMediaButtonEvent(session, controllerInfo, intent)
                    }

                    override fun onCustomCommand(
                        session: androidx.media3.session.MediaSession,
                        controller: androidx.media3.session.MediaSession.ControllerInfo,
                        customCommand: SessionCommand,
                        args: Bundle,
                    ): ListenableFuture<SessionResult> {
                        if (customCommand.customAction == ACTION_NOTIFICATION_DISMISSED ||
                            customCommand.customAction.contains("DISMISS", ignoreCase = true) ||
                            customCommand.customAction.contains("STOP", ignoreCase = true)
                        ) {
                            LumioLog.i(TAG, "Notification dismissed by user (onCustomCommand: ${customCommand.customAction}). Stopping playback.")
                            stop()
                            return Futures.immediateFuture(
                                SessionResult(SessionResult.RESULT_SUCCESS)
                            )
                        }
                        return super.onCustomCommand(session, controller, customCommand, args)
                    }
                }

                val sessionBuilder = androidx.media3.session.MediaSession.Builder(context, sessionPlayer)
                    .setId("LumioMediaSession")
                    .setCallback(sessionCallback)

                if (pendingIntent != null) {
                    sessionBuilder.setSessionActivity(pendingIntent)
                }

                _mediaSession = sessionBuilder.build()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to initialize MediaSession: ${e.message}")
        }

        return exo
    }

    private fun createSessionPlayer(playerInstance: Player): ForwardingPlayer {
        return object : ForwardingPlayer(playerInstance) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_PLAY_PAUSE)
                    .add(Player.COMMAND_PREPARE)
                    .add(Player.COMMAND_STOP)
                    .add(Player.COMMAND_SEEK_TO_DEFAULT_POSITION)
                    .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .build()
            }

            override fun isCommandAvailable(command: @Player.Command Int): Boolean {
                return when (command) {
                    Player.COMMAND_PLAY_PAUSE,
                    Player.COMMAND_PREPARE,
                    Player.COMMAND_STOP,
                    Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
                    Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_NEXT -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun seekToNext() {
                playNext()
            }

            override fun seekToNextMediaItem() {
                playNext()
            }

            override fun seekToPrevious() {
                playPrevious()
            }

            override fun seekToPreviousMediaItem() {
                playPrevious()
            }

            override fun stop() {
                this@Media3PlaybackEngine.stop()
            }
        }
    }

    private fun ensurePlaybackServiceStarted() {
        try {
            val serviceIntent = Intent(context, LumioPlaybackService::class.java)
            // Use standard startService. LumioPlaybackService (MediaSessionService)
            // automatically promotes itself to foreground once playback actually commences,
            // avoiding the strict 5s fatal ForegroundServiceDidNotStartInTimeException.
            try {
                context.startService(serviceIntent)
            } catch (e: Exception) {
                if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
                    androidx.core.content.ContextCompat.startForegroundService(context, serviceIntent)
                }
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to start LumioPlaybackService: ${e.message}")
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

    private val _currentMedia = MutableStateFlow<org.lumio.core.model.media.MediaItem?>(null)
    override val currentMedia: StateFlow<org.lumio.core.model.media.MediaItem?> = _currentMedia.asStateFlow()

    private val _queue = MutableStateFlow<List<org.lumio.core.model.media.MediaItem>>(emptyList())
    override val queue: StateFlow<List<org.lumio.core.model.media.MediaItem>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    override val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    override val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _isRepeatOneEnabled = MutableStateFlow(false)
    override val isRepeatOneEnabled: StateFlow<Boolean> = _isRepeatOneEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(org.lumio.media.playback.api.RepeatMode.OFF)
    override val repeatMode: StateFlow<org.lumio.media.playback.api.RepeatMode> = _repeatMode.asStateFlow()

    private val _audioSessionId = MutableStateFlow(0)
    override val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _isAudioOnlyMode = MutableStateFlow(false)
    override val isAudioOnlyMode: StateFlow<Boolean> = _isAudioOnlyMode.asStateFlow()

    private var isNewMediaLoadedWithPosition = false
    private var clusterIndexJob: Job? = null
    private var unplayedShuffleIndices = mutableListOf<Int>()
    private val shuffleHistory = ArrayDeque<Int>()

    private fun initShuffleOrder(queueSize: Int, currentIdx: Int) {
        val pool = (0 until queueSize).filter { it != currentIdx }.shuffled().toMutableList()
        unplayedShuffleIndices = pool
    }

    private fun getNextShuffleIndex(currentIdx: Int, queueSize: Int): Int? {
        if (queueSize <= 1) return currentIdx
        if (unplayedShuffleIndices.isEmpty()) {
            if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
                initShuffleOrder(queueSize, currentIdx)
            } else {
                return null
            }
        }
        return if (unplayedShuffleIndices.isNotEmpty()) unplayedShuffleIndices.removeAt(0) else null
    }

    /** Generation of the player this listener instance is attached to; see [playerGeneration]. */
    private var generation = 0

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlaybackState()
            if (playbackState == Player.STATE_ENDED) {
                if (player.repeatMode == Player.REPEAT_MODE_ONE) {
                    seekTo(Duration.ZERO)
                    play()
                } else if (_isShuffleEnabled.value || _repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
                    playNext()
                } else if (_currentIndex.value < _queue.value.lastIndex) {
                    playNext()
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            // Every clip starts with its size unknown. ExoPlayer only reports a new VideoSize when
            // it differs from the previous one (VideoSize.equals), so seeking between two clips
            // with identical geometry produces no callback at all -- without this reset the UI
            // would keep describing the previous clip and pick the wrong orientation.
            // A repeat of the same item keeps the size it already reported, and keeps the stall
            // history too: repeating a clip that just stalled must not get a clean retry, or a
            // broken format would loop forever without ever reaching software.
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                onClipDimensionsUnknown()
                stallFailuresOnCurrentItem = 0
                transientDecoderRetries = 0
            }
            if (_sleepTimerMinutes.value == -1 &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                pause()
                _sleepTimerMinutes.value = null
                sleepTimerJob?.cancel()
                sleepTimerJob = null
            }
            val newIndex = player.currentMediaItemIndex
            val q = _queue.value
            if (newIndex in q.indices) {
                val oldIndex = _currentIndex.value
                if (oldIndex != newIndex && reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    if (shuffleHistory.isEmpty() || shuffleHistory.last() != oldIndex) {
                        shuffleHistory.addLast(oldIndex)
                        if (shuffleHistory.size > 100) shuffleHistory.removeFirst()
                    }
                }
                _currentIndex.value = newIndex
                val newItem = q[newIndex]
                _currentMedia.value = newItem
                // Keep the gate accurate when playback rolls onto the next queue item (e.g. a
                // mixed queue moving video -> audio) without a play()/pause() round-trip.
                PlaybackActivityGate.isVideoPlaybackActive =
                    player.isPlaying && !isAudioOnlyMode.value && !newItem.isAudio
                if (newItem.durationMs > 0L) {
                    _duration.value = newItem.durationMs.milliseconds
                } else if (player.duration > 0L) {
                    _duration.value = player.duration.milliseconds
                }
                _chapterFractions.value = emptyList()
            }
            updatePlaybackState()
        }

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            updatePlaybackState()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            val posMs = newPosition.positionMs.coerceAtLeast(0L)
            _position.value = posMs.milliseconds
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                isSeeking = false
            }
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
            for (group in tracks.groups) {
                if (group.type == C.TRACK_TYPE_VIDEO && group.isSelected) {
                    for (i in 0 until group.length) {
                        if (group.isTrackSelected(i)) {
                            val format = group.getTrackFormat(i)
                            val isHdr = format.colorInfo?.let {
                                it.colorTransfer == C.COLOR_TRANSFER_ST2084 || it.colorTransfer == C.COLOR_TRANSFER_HLG
                            } == true
                            val bitDepth = if (isHdr) 10 else 8
                            LumioLog.i(
                                TAG,
                                "Selected video track format: mime=${format.sampleMimeType}, codecs=${format.codecs}, " +
                                    "resolution=${format.width}x${format.height}, frameRate=${format.frameRate}, " +
                                    "colorInfo=${format.colorInfo}, bitDepth=$bitDepth",
                            )
                        }
                    }
                }
            }
            updateTracks(tracks)
            verifyVideoDecoderAvailability(tracks)
        }

        override fun onRenderedFirstFrame() {
            val timeToFirstFrameMs = if (loadStartTimeMs > 0L) System.currentTimeMillis() - loadStartTimeMs else -1L
            LumioLog.i(TAG, "First frame rendered in ${timeToFirstFrameMs}ms from load")
            firstFrameRendered = true
            resumeAttemptedPositionMs = 0L
            resumeRestartAnchorMs = null
            firstFrameWatchdogJob?.cancel()
        }

        override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
            val text = cueGroup.cues.mapNotNull { it.text?.toString() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
                .ifBlank { null }
            val bitmap = cueGroup.cues.firstOrNull { it.bitmap != null }?.bitmap
            _currentCuesText.value = text
            _currentCueBitmap.value = bitmap
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            _videoDimensions.value = Triple(videoSize.width, videoSize.height, videoSize.unappliedRotationDegrees)
        }

        override fun onMetadata(metadata: androidx.media3.common.Metadata) {
            val totalMs = player.duration.coerceAtLeast(1L)
            val chapters = mutableListOf<Float>()
            for (i in 0 until metadata.length()) {
                val entry = metadata.get(i)
                if (entry is androidx.media3.extractor.metadata.id3.ChapterFrame) {
                    val frac = entry.startTimeMs.toFloat() / totalMs
                    if (frac in 0.005f..0.995f) chapters.add(frac)
                }
            }
            if (chapters.isNotEmpty()) {
                _chapterFractions.value = (_chapterFractions.value + chapters).distinct().sorted()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // A replaced player may still report an error after rebuildPlayer() switched to a new
            // generation; acting on it would make the new player retry or restart for the old one.
            if (generation != playerGeneration) {
                LumioLog.d(TAG, "Ignoring error from a stale player generation [$generation] [${error.errorCodeName}]")
                return
            }
            LumioLog.e(TAG, "ExoPlayer Error [${error.errorCodeName}]: ${error.message}", error)
            val currentMediaId = _currentMedia.value?.id

            // A video decoder failure during resume must go through the decoder decision, not be
            // mislabeled as a bad seek point and retried from zero with the same broken decoder.
            var decoderFailure = DecoderFailureClassifier.classify(error)
            if (decoderFailure == null &&
                resumeAttemptedPositionMs > 0L &&
                !firstFrameRendered &&
                resumeRestartAnchorMs != resumeAttemptedPositionMs
            ) {
                resumeRestartAnchorMs = resumeAttemptedPositionMs
                LumioLog.w(
                    TAG,
                    "Resume from ${resumeAttemptedPositionMs}ms failed with source/demuxer error (${error.errorCodeName}). Falling back to starting from 0L."
                )
                resumeAttemptedPositionMs = 0L
                player.seekTo(0L)
                player.prepare()
                return
            }
            // One restart already failed: this is not a resume-position problem.
            resumeAttemptedPositionMs = 0L
            resumeRestartAnchorMs = null

            // Check if failure is isolated to audio rendering
            var isAudioFailure = false
            var sampleMime: String? = null
            var currentCause: Throwable? = error.cause
            while (currentCause != null) {
                if (currentCause is androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException) {
                    sampleMime = currentCause.mimeType
                    if (currentCause.mimeType?.startsWith("audio/") == true) {
                        isAudioFailure = true
                    }
                } else if (currentCause is androidx.media3.exoplayer.audio.AudioSink.InitializationException ||
                    currentCause is androidx.media3.exoplayer.audio.AudioSink.ConfigurationException
                ) {
                    isAudioFailure = true
                }
                currentCause = currentCause.cause
            }

            if (isAudioFailure && currentMediaId != null) {
                LumioLog.w(TAG, "Audio decoder failed ($sampleMime) on ${_currentMedia.value?.title}. Attempting graceful recovery...")
                val audioTracks = _tracks.value.audioTracks
                val currentAudioId = _tracks.value.selectedAudioTrackId
                val alternativeAudio = audioTracks.firstOrNull { it.id != currentAudioId }
                if (alternativeAudio != null) {
                    LumioLog.i(TAG, "Switching to alternative audio track: ${alternativeAudio.label ?: alternativeAudio.language ?: alternativeAudio.id}")
                    selectAudioTrack(alternativeAudio.id)
                    player.prepare()
                    return
                } else {
                    // Graceful degradation: disable audio track so video playback is preserved
                    try {
                        trackSelector.parameters = trackSelector.buildUponParameters()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                            .build()
                        player.prepare()
                        LumioLog.w(TAG, "Muted unsupported audio track to preserve smooth video playback.")
                        return
                    } catch (t: Throwable) {
                        LumioLog.e(TAG, "Failed to mute audio track: ${t.message}")
                    }
                }
            }

            // Video decoder failure: classify it, then let the pure policy decide whether to retry the
            // same stage, switch stage, or give up. Non-decoder errors (network, I/O, container) never
            // change the decoder.
            val dealt = if (decoderFailure != null && currentMediaId != null && !isAudioFailure) {
                handleDecoderFailure(decoderFailure, error.errorCodeName)
            } else {
                false
            }
            android.util.Log.d(
                "DECODER_DEBUG",
                "[DECODER_ERROR / FALLBACK] error=${error.errorCodeName}, cause=${error.cause}, mode=$activeStage, fallbackTriggered=$dealt",
            )
            if (dealt) return

            val domainError = mapExoPlayerError(error)
            _state.value = PlaybackState.Error(domainError)
            scope.launch {
                _errors.emit(domainError)
            }
        }
    }

    private fun downsampleArtwork(rawBytes: ByteArray, maxDim: Int = 256): ByteArray? {
        if (rawBytes.isEmpty()) return null
        try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            val w = boundsOptions.outWidth
            val h = boundsOptions.outHeight
            if (w <= 0 || h <= 0) return null

            var sampleSize = 1
            while ((w / sampleSize) > maxDim * 2 || (h / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions) ?: return null

            val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()
                val targetW: Int
                val targetH: Int
                if (aspect >= 1f) {
                    targetW = maxDim
                    targetH = (maxDim / aspect).toInt().coerceAtLeast(1)
                } else {
                    targetH = maxDim
                    targetW = (maxDim * aspect).toInt().coerceAtLeast(1)
                }
                val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
                if (scaled != bitmap) {
                    bitmap.recycle()
                }
                scaled
            } else {
                bitmap
            }

            val out = ByteArrayOutputStream()
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 75, out)
            scaledBitmap.recycle()
            val result = out.toByteArray()
            return if (result.isNotEmpty() && result.size <= 48 * 1024) result else null
        } catch (_: Throwable) {
            return null
        }
    }

    private fun extractArtworkBytes(uriString: String): ByteArray? {
        if (uriString.isBlank()) return null

        // Video files do not need album artwork embedded in MediaMetadata / Notification
        val isVideo = uriString.endsWith(".mp4", true) || uriString.endsWith(".mkv", true) ||
            uriString.endsWith(".webm", true) || uriString.endsWith(".avi", true) ||
            uriString.endsWith(".mov", true) || uriString.endsWith(".ts", true) ||
            uriString.endsWith(".flv", true) || uriString.endsWith(".3gp", true) ||
            uriString.contains("video", true)
        if (isVideo) return null

        val retriever = MediaMetadataRetriever()
        var pfd: android.os.ParcelFileDescriptor? = null
        try {
            if (uriString.startsWith("content://")) {
                val parsedUri = android.net.Uri.parse(uriString)
                pfd = try {
                    context.contentResolver.openFileDescriptor(parsedUri, "r")
                } catch (_: Throwable) { null }
                if (pfd != null) {
                    retriever.setDataSource(pfd.fileDescriptor)
                } else {
                    retriever.setDataSource(context, parsedUri)
                }
            } else {
                val path = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                retriever.setDataSource(path)
            }
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty()) {
                val downsampled = downsampleArtwork(embedded, 256)
                if (downsampled != null) return downsampled
            }
        } catch (_: Throwable) {
        } finally {
            try { pfd?.close() } catch (_: Throwable) {}
            try { retriever.release() } catch (_: Throwable) {}
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uriString.startsWith("content://")) {
            try {
                val uri = android.net.Uri.parse(uriString)
                val bitmap = context.contentResolver.loadThumbnail(uri, android.util.Size(256, 256), null)
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 75, stream)
                bitmap.recycle()
                val bytes = stream.toByteArray()
                if (bytes.isNotEmpty() && bytes.size <= 48 * 1024) return bytes
            } catch (_: Throwable) {}
        }

        val localPath = when {
            uriString.startsWith("file://") -> uriString.removePrefix("file://")
            uriString.startsWith("/") -> uriString
            else -> null
        }
        if (localPath != null) {
            try {
                val file = File(localPath)
                val parent = file.parentFile
                if (parent != null && parent.isDirectory) {
                    val coverNames = listOf(
                        "cover.jpg", "cover.png", "folder.jpg", "folder.png",
                        "album.jpg", "album.png", "${file.nameWithoutExtension}.jpg",
                        "${file.nameWithoutExtension}.png",
                    )
                    for (name in coverNames) {
                        val imgFile = File(parent, name)
                        if (imgFile.exists() && imgFile.canRead()) {
                            val raw = imgFile.readBytes()
                            val downsampled = downsampleArtwork(raw, 256)
                            if (downsampled != null) return downsampled
                        }
                    }
                }
            } catch (_: Throwable) {}
        }

        return null
    }

    override suspend fun load(uri: String, startPosition: Duration) = kotlinx.coroutines.withContext(mainDispatcher) {
        val effectiveUri = if (uri.startsWith("/") && !uri.startsWith("file://")) "file://$uri" else uri
        beginDecoderSession(effectiveUri)
        reconcileStage()
        _state.value = PlaybackState.Buffering
        if (effectiveUri.startsWith("smb://", ignoreCase = true)) {
            val domainError = PlaybackError.NetworkFailure(message = "SMB network streaming requires extended network module configuration.")
            _state.value = PlaybackState.Error(domainError)
            scope.launch { _errors.emit(domainError) }
            return@withContext
        }
        if (effectiveUri.contains(".mkv", ignoreCase = true)) {
            clusterIndexJob?.cancel()
            clusterIndexJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                org.lumio.media.playback.media3.extractor.FastClusterIndexer.index(
                    context,
                    android.net.Uri.parse(effectiveUri)
                )
            }
        }
        val fileName = try {
            android.net.Uri.parse(effectiveUri).lastPathSegment?.substringAfterLast('/')
        } catch (_: Exception) { null } ?: "Media"
        val title = fileName.substringBeforeLast('.')

        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(title)
            .setDisplayTitle(title)
            .setArtist("Lumio")

        val isVideoUri = effectiveUri.endsWith(".mp4", true) || effectiveUri.endsWith(".mkv", true) ||
            effectiveUri.endsWith(".webm", true) || effectiveUri.endsWith(".avi", true) ||
            effectiveUri.endsWith(".mov", true) || effectiveUri.endsWith(".ts", true) ||
            effectiveUri.endsWith(".flv", true) || effectiveUri.endsWith(".3gp", true)
        val artBytes = if (!isVideoUri) {
            withContext(ioDispatcher) {
                extractArtworkBytes(effectiveUri)
            }
        } else {
            null
        }
        if (artBytes != null && artBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(
                artBytes,
                androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }

        val isHls = effectiveUri.contains(".m3u8", ignoreCase = true)
        val isDash = effectiveUri.contains(".mpd", ignoreCase = true)
        val isRtsp = effectiveUri.startsWith("rtsp://", ignoreCase = true)

        val mediaItemBuilder = ExoMediaItem.Builder()
            .setUri(effectiveUri)
            .setMediaMetadata(metadataBuilder.build())

        if (isHls) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
        } else if (isDash) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD)
        } else if (isRtsp) {
            mediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_RTSP)
        }

        val mediaItem = mediaItemBuilder.build()

        val isAudio = effectiveUri.endsWith(".mp3", true) || effectiveUri.endsWith(".flac", true) ||
            effectiveUri.endsWith(".m4a", true) || effectiveUri.endsWith(".wav", true) ||
            effectiveUri.endsWith(".aac", true) || effectiveUri.endsWith(".ogg", true)
        val audioContentType = if (isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE
        val updatedAudioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(audioContentType)
            .setUsage(C.USAGE_MEDIA)
            .build()
        player.setAudioAttributes(updatedAudioAttributes, true)

        isNewMediaLoadedWithPosition = startPosition > Duration.ZERO
        resumeAttemptedPositionMs = if (startPosition > Duration.ZERO) startPosition.inWholeMilliseconds else 0L
        resumeRestartAnchorMs = null
        // Player.Listener.onVideoSizeChanged is not guaranteed to fire for an item that never
        // renders a frame, so clear the old clip's size before preparing. Otherwise the new
        // item briefly reports the previous clip's aspect ratio.
        onClipDimensionsUnknown()
        _queue.value = emptyList()
        _currentIndex.value = 0
        shuffleHistory.clear()
        unplayedShuffleIndices.clear()
        player.setMediaItem(mediaItem, startPosition.inWholeMilliseconds)
        player.prepare()
    }

    private fun buildExoMediaItem(item: org.lumio.core.model.media.MediaItem, artBytes: ByteArray? = null): ExoMediaItem {
        val metadataBuilder = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(item.title)
            .setDisplayTitle(item.title)
            .setArtist(item.artist?.ifBlank { null } ?: "Lumio")
        if (!item.album.isNullOrBlank()) metadataBuilder.setAlbumTitle(item.album)

        if (artBytes != null && artBytes.isNotEmpty()) {
            metadataBuilder.setArtworkData(
                artBytes,
                androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER,
            )
        }

        val effectiveUri = item.uri.ifBlank { item.path }
        val streamInfo = mediaSourceProvider.resolveStreamInfo(effectiveUri)
        val uriToUse = if (streamInfo.protocol == org.lumio.media.network.StreamProtocol.LOCAL_FILE &&
            effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            streamInfo.resolvedUri
        }

        if (streamInfo.headers.isNotEmpty()) {
            httpDataSourceFactory.setDefaultRequestProperties(streamInfo.headers)
        }

        val cleanUri = uriToUse.substringBefore('?')
        val isHls = streamInfo.protocol == org.lumio.media.network.StreamProtocol.HLS ||
            cleanUri.contains(".m3u8", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_M3U8 ||
            item.mimeType == "application/x-mpegURL" ||
            item.mimeType == "application/vnd.apple.mpegurl"
        val isDash = streamInfo.protocol == org.lumio.media.network.StreamProtocol.DASH ||
            cleanUri.contains(".mpd", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_MPD ||
            item.mimeType == "application/dash+xml"
        val isRtsp = streamInfo.protocol == org.lumio.media.network.StreamProtocol.RTSP ||
            uriToUse.startsWith("rtsp://", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_RTSP ||
            item.mimeType == "application/x-rtsp"
        val isMp4 = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".mp4", ignoreCase = true) || cleanUri.endsWith(".m4v", ignoreCase = true) || item.mimeType == "video/mp4")
        val isWebm = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".webm", ignoreCase = true) || item.mimeType == "video/webm")
        val isMkv = !isHls && !isDash && !isRtsp && (cleanUri.endsWith(".mkv", ignoreCase = true) || item.mimeType == "video/x-matroska")

        val exoMediaItemBuilder = ExoMediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uriToUse)
            .setMediaMetadata(metadataBuilder.build())

        when {
            isHls -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
            isDash -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD)
            isRtsp -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_RTSP)
            isMp4 -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_MP4)
            isWebm -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_WEBM)
            isMkv -> exoMediaItemBuilder.setMimeType(androidx.media3.common.MimeTypes.VIDEO_MATROSKA)
        }

        return exoMediaItemBuilder.build()
    }

    override suspend fun load(
        item: org.lumio.core.model.media.MediaItem,
        queue: List<org.lumio.core.model.media.MediaItem>,
        startPosition: Duration,
    ) = kotlinx.coroutines.withContext(mainDispatcher) {
        beginDecoderSession(item.id)
        reconcileStage()
        loadInternal(item, queue, startPosition)
    }

    private suspend fun loadInternal(
        item: org.lumio.core.model.media.MediaItem,
        queue: List<org.lumio.core.model.media.MediaItem>,
        startPosition: Duration,
    ) = kotlinx.coroutines.withContext(mainDispatcher) {
        PlaybackActivityGate.isVideoPlaybackActive = !item.isAudio
        PlaybackActivityGate.isPlaybackActive = true
        loadStartTimeMs = System.currentTimeMillis()
        _currentMedia.value = item
        _isAudioOnlyMode.value = item.isAudio
        if (!item.isAudio) {
            try {
                trackSelector.parameters = trackSelector.buildUponParameters()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                    .build()
            } catch (_: Throwable) {}
        }
        _chapterFractions.value = emptyList()
        val effectiveQueue = if (queue.none { it.id == item.id }) queue + item else queue
        _queue.value = effectiveQueue
        val targetIdx = effectiveQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _currentIndex.value = targetIdx
        _state.value = PlaybackState.Buffering
        if (item.durationMs > 0L) {
            _duration.value = item.durationMs.milliseconds
        }

        if (_isShuffleEnabled.value) {
            initShuffleOrder(effectiveQueue.size, targetIdx)
        }
        shuffleHistory.clear()

        val effectiveUri = item.uri.ifBlank { item.path }
        if (effectiveUri.startsWith("smb://", ignoreCase = true)) {
            val domainError = PlaybackError.NetworkFailure(message = "SMB network streaming requires extended network module configuration.")
            _state.value = PlaybackState.Error(domainError)
            scope.launch { _errors.emit(domainError) }
            return@withContext
        }
        val artBytes = if (item.isAudio) {
            withContext(ioDispatcher) {
                extractArtworkBytes(effectiveUri)
            }
        } else {
            null
        }

        val uriToUse = if (effectiveUri.startsWith("/") && !effectiveUri.startsWith("file://")) {
            "file://$effectiveUri"
        } else {
            effectiveUri
        }

        if (uriToUse.contains(".mkv", ignoreCase = true)) {
            clusterIndexJob?.cancel()
            clusterIndexJob = scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                delay(3000L)
                if (!isActive) return@launch
                org.lumio.media.playback.media3.extractor.FastClusterIndexer.index(
                    context,
                    android.net.Uri.parse(uriToUse)
                )
            }
        }

        val currentExoMediaItem = buildExoMediaItem(item, artBytes)

        if (!isActive) return@withContext

        val audioContentType = if (item.isAudio) C.AUDIO_CONTENT_TYPE_MUSIC else C.AUDIO_CONTENT_TYPE_MOVIE
        val updatedAudioAttributes = androidx.media3.common.AudioAttributes.Builder()
            .setContentType(audioContentType)
            .setUsage(C.USAGE_MEDIA)
            .build()
        player.setAudioAttributes(updatedAudioAttributes, true)

        isNewMediaLoadedWithPosition = startPosition > Duration.ZERO
        resumeAttemptedPositionMs = if (startPosition > Duration.ZERO) startPosition.inWholeMilliseconds else 0L
        resumeRestartAnchorMs = null
        // See the matching reset in the single-item path: never let the previous clip's
        // dimensions describe the one being prepared.
        onClipDimensionsUnknown()
        val isRtsp = uriToUse.startsWith("rtsp://", ignoreCase = true) ||
            item.mimeType == androidx.media3.common.MimeTypes.APPLICATION_RTSP ||
            item.mimeType == "application/x-rtsp"

        if (isRtsp) {
            val rtspMediaSource = androidx.media3.exoplayer.rtsp.RtspMediaSource.Factory()
                .setForceUseRtpTcp(true)
                .setDebugLoggingEnabled(false)
                .createMediaSource(currentExoMediaItem)
            player.setMediaSource(rtspMediaSource, startPosition.inWholeMilliseconds)
        } else if (effectiveQueue.size <= 1) {
            player.setMediaItem(currentExoMediaItem, startPosition.inWholeMilliseconds)
        } else {
            val exoMediaItems = effectiveQueue.map { qItem ->
                if (qItem.id == item.id) currentExoMediaItem else buildExoMediaItem(qItem)
            }
            player.setMediaItems(exoMediaItems, targetIdx, startPosition.inWholeMilliseconds)
        }
        prepareTimeMs = System.currentTimeMillis()
        player.prepare()
    }

    override fun play() {
        PlaybackActivityGate.isPlaybackActive = true
        // Video extraction yields to the player; audio playback leaves the video decoders free,
        // so library thumbnails keep being produced while music plays.
        PlaybackActivityGate.isVideoPlaybackActive =
            !isAudioOnlyMode.value && _currentMedia.value?.isAudio == false
        registerNoisyReceiver()
        ensurePlaybackServiceStarted()
        if (!isNewMediaLoadedWithPosition && (player.playbackState == Player.STATE_ENDED || player.playbackState == Player.STATE_IDLE || player.playerError != null)) {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            prepareTimeMs = System.currentTimeMillis()
            player.prepare()
        }
        isNewMediaLoadedWithPosition = false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val isInCall = audioManager?.mode == AudioManager.MODE_IN_CALL ||
            audioManager?.mode == AudioManager.MODE_IN_COMMUNICATION

        if (isInCall) {
            isBypassingAudioFocus = true
            player.setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ false)
        } else if (isBypassingAudioFocus) {
            isBypassingAudioFocus = false
            player.setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ true)
        }

        player.play()

        if (player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
            isBypassingAudioFocus = true
            player.setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ false)
            player.play()
        }

        // The frame watchdog gave up on its first picture, and a resume is the one moment a
        // decoder can come back wedged: the vendor component may have been reclaimed while
        // paused, so playback advances with no picture and nothing ever reports an error.
        // Never let a resume run unobserved. A watchdog already running for this stage is left
        // alone, so double-tapping play does not restart its window.
        if (shouldArmWatchdogOnPlay(
                isAudioOnlyMode = isAudioOnlyMode.value,
                isAudioItem = _currentMedia.value?.isAudio == true,
                playbackState = player.playbackState,
                firstFrameRendered = firstFrameRendered,
                frameWatchdogRunning = frameWatchdogRunning,
            )
        ) {
            armFirstFrameWatchdog()
        }
    }

    override fun pause() {
        PlaybackActivityGate.isPlaybackActive = false
        PlaybackActivityGate.isVideoPlaybackActive = false
        unregisterNoisyReceiver()
        player.pause()
        if (isBypassingAudioFocus) {
            isBypassingAudioFocus = false
            player.setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ true)
        }
    }

    override fun seekTo(position: Duration) {
        seekTo(position, fastSync = false)
    }

    override fun seekTo(position: Duration, fastSync: Boolean) {
        val isVideo = !_isAudioOnlyMode.value && _currentMedia.value?.isAudio == false
        val now = System.currentTimeMillis()
        val timeSinceLastSeek = now - lastSeekTimestampMs
        lastSeekTimestampMs = now

        if (fastSync && isVideo) {
            if (preScrubVolume == null) {
                preScrubVolume = player.volume
                player.volume = 0f
            }
            player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.CLOSEST_SYNC)
        } else {
            preScrubVolume?.let { savedVol ->
                player.volume = savedVol
                preScrubVolume = null
            }
            player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
        }

        isSeeking = true
        lastSeekTimestamp = now
        _position.value = position
        val wasPlaying = player.playWhenReady
        if (player.playbackState == Player.STATE_ENDED ||
            player.playbackState == Player.STATE_IDLE ||
            player.playerError != null
        ) {
            player.seekTo(position.inWholeMilliseconds)
            player.prepare()
            if (wasPlaying) {
                player.play()
            }
        } else {
            player.seekTo(position.inWholeMilliseconds)
            if (wasPlaying) {
                player.play()
            }
        }
    }

    override fun playNext() {
        val q = _queue.value
        val idx = _currentIndex.value
        if (q.isEmpty()) return

        if (_isShuffleEnabled.value) {
            val nextIdx = getNextShuffleIndex(idx, q.size)
            if (nextIdx != null) {
                shuffleHistory.addLast(idx)
                if (nextIdx in 0 until player.mediaItemCount) {
                    player.seekToDefaultPosition(nextIdx)
                    player.play()
                } else {
                    playQueueIndex(nextIdx)
                }
            }
        } else if (player.hasNextMediaItem()) {
            shuffleHistory.addLast(idx)
            player.seekToNextMediaItem()
            player.play()
        } else if (idx < q.lastIndex) {
            shuffleHistory.addLast(idx)
            playQueueIndex(idx + 1)
        } else if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
            shuffleHistory.addLast(idx)
            if (player.mediaItemCount > 0) {
                player.seekToDefaultPosition(0)
                player.play()
            } else {
                playQueueIndex(0)
            }
        }
    }

    override fun playPrevious() {
        val now = System.currentTimeMillis()
        val isDoublePress = (now - lastPlayPreviousTimestamp) < 2000L
        lastPlayPreviousTimestamp = now

        if (_position.value.inWholeSeconds > 3 && !isDoublePress) {
            seekTo(Duration.ZERO)
            return
        }
        val q = _queue.value
        val idx = _currentIndex.value
        if (q.isEmpty()) {
            seekTo(Duration.ZERO)
            return
        }

        if (_isShuffleEnabled.value && shuffleHistory.isNotEmpty()) {
            val prevIdx = shuffleHistory.removeLast()
            if (prevIdx in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(prevIdx)
                player.play()
            } else {
                playQueueIndex(prevIdx)
            }
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
            player.play()
        } else if (idx > 0) {
            if (idx - 1 in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(idx - 1)
                player.play()
            } else {
                playQueueIndex(idx - 1)
            }
        } else if (_repeatMode.value == org.lumio.media.playback.api.RepeatMode.ALL || player.repeatMode == Player.REPEAT_MODE_ALL) {
            val lastIdx = q.lastIndex
            if (lastIdx in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(lastIdx)
                player.play()
            } else {
                playQueueIndex(lastIdx)
            }
        } else {
            seekTo(Duration.ZERO)
        }
    }

    override fun toggleShuffle() {
        val newShuffle = !_isShuffleEnabled.value
        _isShuffleEnabled.value = newShuffle
        player.shuffleModeEnabled = newShuffle
        if (newShuffle) {
            initShuffleOrder(_queue.value.size, _currentIndex.value)
        } else {
            unplayedShuffleIndices.clear()
        }
    }

    override fun toggleRepeat() {
        val nextMode = when (_repeatMode.value) {
            org.lumio.media.playback.api.RepeatMode.OFF -> org.lumio.media.playback.api.RepeatMode.ALL
            org.lumio.media.playback.api.RepeatMode.ALL -> org.lumio.media.playback.api.RepeatMode.ONE
            org.lumio.media.playback.api.RepeatMode.ONE -> org.lumio.media.playback.api.RepeatMode.OFF
        }
        _repeatMode.value = nextMode
        player.repeatMode = when (nextMode) {
            org.lumio.media.playback.api.RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            org.lumio.media.playback.api.RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            org.lumio.media.playback.api.RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        _isRepeatOneEnabled.value = (nextMode == org.lumio.media.playback.api.RepeatMode.ONE)
    }

    override fun playQueueIndex(index: Int) {
        val q = _queue.value
        if (index in q.indices) {
            if (index in 0 until player.mediaItemCount) {
                player.seekToDefaultPosition(index)
                play()
            } else {
                val item = q[index]
                loadJob?.cancel()
                loadJob = scope.launch {
                    load(item, q, Duration.ZERO)
                    play()
                }
            }
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val q = _queue.value.toMutableList()
        if (fromIndex in q.indices && toIndex in q.indices && fromIndex != toIndex) {
            val item = q.removeAt(fromIndex)
            q.add(toIndex, item)
            _queue.value = q
            if (fromIndex in 0 until player.mediaItemCount && toIndex in 0 until player.mediaItemCount) {
                player.moveMediaItem(fromIndex, toIndex)
            }
            val current = _currentMedia.value
            if (current != null) {
                val newIdx = q.indexOfFirst { it.id == current.id }
                if (newIdx != -1) {
                    _currentIndex.value = newIdx
                }
            }
        }
    }

    override fun removeQueueItem(index: Int) {
        val q = _queue.value.toMutableList()
        if (index in q.indices && q.size > 1) {
            q.removeAt(index)
            _queue.value = q
            if (index in 0 until player.mediaItemCount) {
                player.removeMediaItem(index)
            }
            val current = _currentMedia.value
            if (current != null) {
                val newIdx = q.indexOfFirst { it.id == current.id }
                if (newIdx != -1) {
                    _currentIndex.value = newIdx
                }
            }
        }
    }

    override fun addToQueue(item: org.lumio.core.model.media.MediaItem) {
        val q = _queue.value.toMutableList()
        q.add(item)
        _queue.value = q
        try {
            player.addMediaItem(buildExoMediaItem(item))
        } catch (_: Exception) {}
    }

    override fun updateQueue(items: List<org.lumio.core.model.media.MediaItem>, currentItem: org.lumio.core.model.media.MediaItem) {
        val targetIdx = items.indexOfFirst { it.id == currentItem.id }.coerceAtLeast(0)
        _queue.value = items
        _currentIndex.value = targetIdx
        try {
            val subsequentItems = items.drop(targetIdx + 1)
            if (subsequentItems.isNotEmpty() && player.mediaItemCount <= 1) {
                val exoItems = subsequentItems.map { buildExoMediaItem(it) }
                player.addMediaItems(exoItems)
            }
        } catch (_: Exception) {}
    }

    override fun playNext(item: org.lumio.core.model.media.MediaItem) {
        val q = _queue.value.toMutableList()
        val currentIdx = _currentIndex.value
        val insertIdx = (currentIdx + 1).coerceAtMost(q.size)
        q.add(insertIdx, item)
        _queue.value = q
        try {
            player.addMediaItem(insertIdx.coerceAtMost(player.mediaItemCount), buildExoMediaItem(item))
        } catch (_: Exception) {}
    }

    override fun stop() {
        PlaybackActivityGate.isPlaybackActive = false
        PlaybackActivityGate.isVideoPlaybackActive = false
        unregisterNoisyReceiver()
        detachVideoOutput()
        loadJob?.cancel()
        loadJob = null
        isNewMediaLoadedWithPosition = false
        preScrubVolume?.let { savedVol ->
            player.volume = savedVol
            preScrubVolume = null
        }
        if (isBypassingAudioFocus) {
            isBypassingAudioFocus = false
            try {
                player.setAudioAttributes(defaultAudioAttributes, /* handleAudioFocus = */ true)
            } catch (_: Exception) {}
        }
        player.stop()
        player.clearMediaItems()
        _state.value = PlaybackState.Idle
        _currentMedia.value = null
        _chapterFractions.value = emptyList()
        _currentCuesText.value = null
        _currentCueBitmap.value = null
        try {
            context.stopService(Intent(context, LumioPlaybackService::class.java))
        } catch (e: Exception) {}
    }

    override fun setSpeed(speed: Float) {
        player.setPlaybackSpeed(speed)
    }

    override fun selectAudioTrack(trackId: String) {
        val tracks = player.currentTracks
        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val id = format.id ?: "audio_${groupIndex}_$i"
                    if (id == trackId || format.id == trackId) {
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
            _currentCuesText.value = null
            _currentCueBitmap.value = null
        } else {
            val tracks = player.currentTracks
            for (groupIndex in 0 until tracks.groups.size) {
                val group = tracks.groups[groupIndex]
                if (group.type == C.TRACK_TYPE_TEXT) {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "sub_${groupIndex}_$i"
                        if (id == trackId || format.id == trackId) {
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
        currentSubtitleDelayMs = delayMs
    }

    override fun setAudioDelay(delayMs: Long) {
        audioDelayProcessor.setDelayMs(delayMs)
    }

    override fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null

        if (minutes == null) {
            _sleepTimerMinutes.value = null
            return
        }

        if (minutes == -1) {
            _sleepTimerMinutes.value = -1
            sleepTimerJob = scope.launch {
                state.collect { st ->
                    if (st is PlaybackState.Ended) {
                        pause()
                        _sleepTimerMinutes.value = null
                        sleepTimerJob?.cancel()
                    }
                }
            }
        } else if (minutes > 0) {
            _sleepTimerMinutes.value = minutes
            sleepTimerJob = scope.launch {
                val initialVolume = _player?.volume ?: 1.0f
                try {
                    var remaining = minutes
                    while (isActive && remaining > 1) {
                        delay(60_000L)
                        remaining -= 1
                        _sleepTimerMinutes.value = remaining
                    }
                    if (isActive && remaining == 1) {
                        // Wait 45 seconds before starting gentle fade-out
                        delay(45_000L)
                        val fadeSteps = 15
                        for (i in 1..fadeSteps) {
                            if (!isActive) break
                            val factor = (fadeSteps - i).toFloat() / fadeSteps
                            _player?.volume = initialVolume * factor
                            delay(1_000L)
                        }
                        _sleepTimerMinutes.value = 0
                    }
                    pause()
                    _sleepTimerMinutes.value = null
                } finally {
                    _player?.volume = initialVolume
                }
            }
        }
    }

    override fun attachVideoOutput(output: Any) {
        if (_isAudioOnlyMode.value) return
        currentVideoOutput = output
        val outputType = output.javaClass.simpleName
        val dimensions = when (output) {
            is android.view.View -> "${output.width}x${output.height}"
            else -> "unknown"
        }
        LumioLog.i(TAG, "attachVideoOutput: type=$outputType, dimensions=$dimensions")
        try {
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
                .build()
        } catch (_: Throwable) {}
        when (output) {
            is PlayerView -> {
                output.artworkDisplayMode = PlayerView.ARTWORK_DISPLAY_MODE_OFF
                output.player = player
            }
            is SurfaceView -> player.setVideoSurfaceView(output)
            is TextureView -> player.setVideoTextureView(output)
            is SurfaceHolder -> player.setVideoSurfaceHolder(output)
            is Surface -> player.setVideoSurface(output)
        }
        surfaceAwaiter?.complete(Unit)
    }

    override fun detachVideoOutput() {
        val prevType = currentVideoOutput?.javaClass?.simpleName ?: "none"
        LumioLog.i(TAG, "detachVideoOutput: previousOutput=$prevType")
        currentVideoOutput = null
        firstFrameRendered = false
        firstFrameWatchdogJob?.cancel()
        _player?.clearVideoSurface()
    }

    override fun setAudioOnlyMode(enabled: Boolean) {
        _isAudioOnlyMode.value = enabled
        try {
            trackSelector.parameters = trackSelector.buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, enabled)
                .build()
        } catch (_: Throwable) {}
        if (enabled) {
            detachVideoOutput()
        }
    }

    override fun setDecoderPriority(priority: DecoderPriority) {
        if (_decoderPriority.value == priority) return
        LumioLog.i(TAG, "Decoder mode requested: ${_decoderPriority.value} -> $priority")
        _decoderPriority.value = priority
        attemptedStages.clear()
        transientDecoderRetries = 0
        fallbackReason = null
        desiredStage = priority
        blockedHardwareFormatKey = null
        if (priority == DecoderPriority.HARDWARE) {
            // Explicitly forcing hardware is the user's override of any remembered failure.
            decoderOutcomes.clear()
        }
        scheduleStageReconcile()
    }

    override fun setStrictDecoding(enabled: Boolean) {
        strictDecoding = enabled
    }

    /** Resets per-media fallback state when a different media item starts. */
    private fun beginDecoderSession(mediaId: String) {
        if (lastLoadedMediaId == mediaId) return
        lastLoadedMediaId = mediaId
        attemptedStages.clear()
        transientDecoderRetries = 0
        stallFailuresOnCurrentItem = 0
        fallbackReason = null
        lastVideoFormat = null
        blockedHardwareFormatKey = null
        firstFrameRendered = false
        desiredStage = _decoderPriority.value
        _activeDecoder.value = null
        // decoderOutcomes is intentionally kept: known-bad hardware is per format, not per session.
    }

    private fun scheduleStageReconcile() {
        scope.launch(mainDispatcher) { reconcileStage() }
    }

    private suspend fun reconcileStage() = withContext(mainDispatcher) {
        stageMutex.withLock {
            val needsRebuild = stageRebuildRequested || activeStage != desiredStage || _player == null
            stageRebuildRequested = false
            if (needsRebuild) {
                rebuildPlayer()
            }
        }
    }

    private suspend fun rebuildPlayer() = withContext(mainDispatcher) {
        val oldPlayer = _player
        val currentItem = _currentMedia.value
        val currentQueue = _queue.value
        val currentIndex = oldPlayer?.currentMediaItemIndex ?: _currentIndex.value
        val currentPos = oldPlayer?.currentPosition?.milliseconds ?: Duration.ZERO
        val wasPlaying = oldPlayer?.playWhenReady == true
        val savedPlaybackParameters = oldPlayer?.playbackParameters ?: androidx.media3.common.PlaybackParameters.DEFAULT
        val trackOverrides = oldPlayer?.trackSelectionParameters?.overrides ?: emptyMap()
        val output = currentVideoOutput

        firstFrameWatchdogJob?.cancel()
        firstFrameWatchdogJob = null
        firstFrameRendered = false
        playerGeneration++

        if (output !is PlayerView) {
            detachVideoOutput()
        }

        if (oldPlayer != null) {
            oldPlayer.removeListener(playerListener)
            oldPlayer.release()
            _player = null
        }

        activeStage = desiredStage
        // Retain PlayerView directly without bumping videoSurfaceGeneration (which destroyed the view)

        val newPlayer = createPlayer().also { _player = it }
        generation = playerGeneration
        _mediaSession?.player = createSessionPlayer(newPlayer)

        // Restore playback parameters (speed/pitch)
        newPlayer.playbackParameters = savedPlaybackParameters

        // Restore track overrides if any
        if (trackOverrides.isNotEmpty()) {
            val builder = newPlayer.trackSelectionParameters.buildUpon()
            for ((_, override) in trackOverrides) {
                builder.setOverrideForType(override)
            }
            newPlayer.trackSelectionParameters = builder.build()
        }

        // Retain output: attach directly to newPlayer before prepare()
        if (output is PlayerView) {
            output.player = newPlayer
            currentVideoOutput = output
        } else if (output != null) {
            attachVideoOutput(output)
        }

        if (currentItem != null) {
            loadInternal(currentItem, currentQueue, currentPos)
            if (wasPlaying) {
                newPlayer.play()
            } else {
                newPlayer.seekTo(currentPos.inWholeMilliseconds)
            }
        }
    }

    /**
     * Applies [DecoderFallbackPolicy] to a video decoder failure.
     *
     * @return true when the failure is being handled (a retry or stage switch is scheduled or already
     * pending); false when nothing is left to try and the caller should surface the error.
     */
    private fun handleDecoderFailure(
        kind: DecoderFailureKind,
        detail: String,
        softwareSwitchMessage: String = "Hardware decoder unsupported for this video. Switched to Software.",
    ): Boolean {
        // A transient failure already being retried is not a reason to switch stages yet.
        if (kind == DecoderFailureKind.TRANSIENT && (stageRebuildRequested || desiredStage != activeStage)) {
            return true
        }

        val stage = activeStage

        // A hardware decoder that failed at all (unsupported *or* crashed mid-stream) must not be
        // retried on the next play of the same format. A retry can still happen in-process, but the
        // selector will exclude the codec, so the retry lands on a different decoder.
        if ((stage == DecoderPriority.HARDWARE || stage == DecoderPriority.AUTO) && kind != DecoderFailureKind.TRANSIENT) {
            lastVideoFormat?.let {
                val key = DecoderOutcomeStore.keyFor(it)
                decoderOutcomes.recordHardwareFailure(key, detail)
                if (!strictDecoding) blockedHardwareFormatKey = key
            }
        }

        val decision = DecoderFallbackPolicy.decide(
            requested = _decoderPriority.value,
            current = stage,
            attempted = attemptedStages,
            transientRetries = transientDecoderRetries,
            failure = kind,
            strict = strictDecoding,
        )
        LumioLog.w(
            TAG,
            "Decoder failure: kind=$kind, detail='$detail', activeStage=$stage, requestedPriority=${_decoderPriority.value} -> fallback decision=$decision",
        )

        return when (decision) {
            FallbackDecision.RetrySameStage -> {
                transientDecoderRetries++
                stageRebuildRequested = true
                scheduleStageReconcile()
                true
            }
            is FallbackDecision.SwitchTo -> {
                attemptedStages += stage
                transientDecoderRetries = 0
                desiredStage = decision.stage
                fallbackReason = decision.reason
                _userMessages.tryEmit(
                    when (decision.stage) {
                        DecoderPriority.SOFTWARE -> softwareSwitchMessage
                        DecoderPriority.HARDWARE -> "Software decoder failed. Switched to Hardware."
                        DecoderPriority.AUTO -> "Switched to Auto decoder."
                    },
                )
                stageRebuildRequested = true
                scheduleStageReconcile()
                true
            }
            is FallbackDecision.GiveUp -> {
                _userMessages.tryEmit(decision.reason)
                false
            }
        }
    }

    /**
     * Detects the cases ExoPlayer does not report as an error: the active stage has no decoder at all
     * for the video track (it would just play without picture), or this exact format is known to have
     * failed on this device's hardware decoder.
     */
    private fun verifyVideoDecoderAvailability(tracks: Tracks) {
        if (_isAudioOnlyMode.value || _currentMedia.value?.isAudio == true) return
        if (!tracks.containsType(C.TRACK_TYPE_VIDEO)) return

        tracks.groups
            .firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
            ?.let { group ->
                (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { index ->
                    lastVideoFormat = group.getTrackFormat(index)
                }
            }

        if (!tracks.isTypeSupported(C.TRACK_TYPE_VIDEO, /* allowExceedsCapabilities = */ true)) {
            val handled = handleDecoderFailure(DecoderFailureKind.UNSUPPORTED, "no $activeStage decoder for this video")
            if (!handled) {
                val format = lastVideoFormat
                failPlayback(
                    PlaybackError.UnsupportedFormat(
                        mimeType = format?.sampleMimeType,
                        codec = format?.codecs ?: format?.sampleMimeType,
                    ),
                )
            }
            return
        }

        val format = lastVideoFormat ?: return
        // Skip the whole hardware stage when this format already failed on hardware. The selector
        // also excludes the codec, but short-circuiting here avoids a wasted rebuild.
        val shouldSkipKnownBadHardware = (activeStage == DecoderPriority.HARDWARE || activeStage == DecoderPriority.AUTO) &&
            _decoderPriority.value != DecoderPriority.SOFTWARE &&
            !strictDecoding &&
            fallbackReason == null &&
            decoderOutcomes.isHardwareKnownBad(DecoderOutcomeStore.keyFor(format))
        if (shouldSkipKnownBadHardware) {
            blockedHardwareFormatKey = DecoderOutcomeStore.keyFor(format)
            handleDecoderFailure(DecoderFailureKind.UNSUPPORTED, "hardware decoding previously failed for this format")
        }
    }

    /**
     * True when the codec for [mimeType] failed on hardware and must not be offered again. The
     * selector is asked per MIME before the current format is known, so the format's own MIME is
     * used as the signal; the stored key carries the profile/size/bit-depth bucket.
     */
    private fun blockedHardwareForMime(mimeType: String): Boolean {
        if (strictDecoding) return false
        val blockedKey = blockedHardwareFormatKey ?: lastVideoFormat?.let {
            DecoderOutcomeStore.keyFor(it).takeIf { key -> decoderOutcomes.isHardwareKnownBad(key) }
        } ?: return false
        return blockedKey.startsWith("hw|$mimeType|")
    }

    /**
     * A decoder that initialises but never renders is a failure too. Armed when the video decoder
     * initialises, disarmed by the first rendered frame.
     */
    private fun armFirstFrameWatchdog() {
        firstFrameWatchdogJob?.cancel()
        val generation = playerGeneration
        val stage = activeStage

        val job = scope.launch {
            frameWatchdogRunning = true
            try {
                val startTimeMs = System.currentTimeMillis()
                val timeoutMs = 3_500L
                val pollIntervalMs = 250L

                while (System.currentTimeMillis() - startTimeMs < timeoutMs) {
                    delay(pollIntervalMs)
                    val current = _player ?: return@launch
                    if (generation != playerGeneration || stage != activeStage || _isAudioOnlyMode.value) {
                        return@launch
                    }
                    if (firstFrameRendered) {
                        return@launch
                    }
                    if (!current.playWhenReady) {
                        return@launch
                    }

                    val output = currentVideoOutput
                    val isViewLayoutPending =
                        output is android.view.View && (output.width == 0 || output.height == 0)
                    if (isViewLayoutPending) {
                        LumioLog.d(TAG, "First-frame watchdog skipped: surface layout pending")
                        return@launch
                    }
                }

                val current = _player ?: return@launch
                if (generation != playerGeneration || stage != activeStage || _isAudioOnlyMode.value) {
                    return@launch
                }

                val pos = current.currentPosition
                val buffered = current.totalBufferedDuration
                val state = current.playbackState
                if (!isWatchdogTimeoutStall(
                        firstFrameRendered = firstFrameRendered,
                        playWhenReady = current.playWhenReady,
                        hasVideoOutput = currentVideoOutput != null,
                        playbackState = state,
                        bufferedMs = buffered,
                    )
                ) {
                    LumioLog.d(
                        TAG,
                        "First-frame watchdog skipped: not a stall (firstFrameRendered=$firstFrameRendered, playWhenReady=${current.playWhenReady}, hasOutput=${currentVideoOutput != null}, state=$state, buffered=${buffered}ms)",
                    )
                    return@launch
                }

                stallFailuresOnCurrentItem++

                LumioLog.w(
                    TAG,
                    "First-frame watchdog timed out after 3.5s on stage $stage! State=$state, " +
                        "position=${pos}ms, buffered=${buffered}ms.",
                )

                val dealt = handleDecoderFailure(
                    DecoderFailureKind.UNSUPPORTED,
                    "Hardware decoder timed out after 3.5s",
                    softwareSwitchMessage = "Hardware decoder timed out. Switched to Software.",
                )
                android.util.Log.d(
                    "DECODER_DEBUG",
                    "[DECODER_ERROR / FALLBACK] error=FIRST_FRAME_TIMEOUT, cause=Watchdog 3.5s timeout, mode=$stage, fallbackTriggered=$dealt",
                )
                if (!dealt) {
                    failPlayback(
                        PlaybackError.UnsupportedFormat(
                            mimeType = lastVideoFormat?.sampleMimeType,
                            codec = lastVideoFormat?.codecs ?: lastVideoFormat?.sampleMimeType,
                        ),
                    )
                }
            } finally {
                if (firstFrameWatchdogJob === currentCoroutineContext()[Job]) {
                    frameWatchdogRunning = false
                }
            }
        }
        firstFrameWatchdogJob = job
    }

    private fun failPlayback(error: PlaybackError) {
        _state.value = PlaybackState.Error(error)
        scope.launch { _errors.emit(error) }
    }

    override fun setPreferredAudioDevice(deviceInfo: Any?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                player.setPreferredAudioDevice(deviceInfo as? android.media.AudioDeviceInfo)
            } catch (e: Exception) {
                LumioLog.w("Media3PlaybackEngine", "Failed to setPreferredAudioDevice: ${e.message}")
            }
        }
    }

    override fun release() {
        PlaybackActivityGate.isPlaybackActive = false
        PlaybackActivityGate.isVideoPlaybackActive = false
        unregisterNoisyReceiver()
        firstFrameWatchdogJob?.cancel()
        firstFrameWatchdogJob = null
        playerGeneration++
        surfaceAwaiter?.complete(Unit)
        _activeDecoder.value = null
        loadJob?.cancel()
        loadJob = null
        stopPositionTicker()
        clusterIndexJob?.cancel()
        clusterIndexJob = null
        synchronized(this) {
            _mediaSession?.run {
                release()
            }
            _mediaSession = null
            _player?.let { p ->
                p.removeListener(playerListener)
                p.release()
            }
            _player = null
        }
        _audioSessionId.value = 0
        _currentCuesText.value = null
        _currentCueBitmap.value = null
        _state.value = PlaybackState.Idle
    }

    private fun updatePlaybackState() {
        val rawDur = player.duration
        if (rawDur > 0L && rawDur != C.TIME_UNSET) {
            _duration.value = rawDur.milliseconds
        } else if (_duration.value == Duration.ZERO && (_currentMedia.value?.durationMs ?: 0L) > 0L) {
            _duration.value = (_currentMedia.value?.durationMs ?: 0L).milliseconds
        }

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

        for (groupIndex in 0 until tracks.groups.size) {
            val group = tracks.groups[groupIndex]
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val format = group.getTrackFormat(i)
                        val id = format.id ?: "audio_${groupIndex}_$i"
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
                        val id = format.id ?: "sub_${groupIndex}_$i"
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
                        val id = format.id ?: "video_${groupIndex}_$i"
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

        pendingSelectedAudioTrackId?.let { targetId ->
            if (audioList.any { it.id == targetId }) {
                pendingSelectedAudioTrackId = null
                selectAudioTrack(targetId)
            }
        }
        pendingSelectedSubtitleTrackId?.let { targetId ->
            if (targetId == "off" || subtitleList.any { it.id == targetId }) {
                pendingSelectedSubtitleTrackId = null
                selectSubtitleTrack(targetId)
            }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                try {
                    val p = _player
                    if (p != null && p.playbackState != Player.STATE_IDLE && p.playbackState != Player.STATE_ENDED) {
                        val now = System.currentTimeMillis()
                        val isBufferingSeek = isSeeking && p.playbackState == Player.STATE_BUFFERING
                        val seekTimedOut = now - lastSeekTimestamp > 5000L
                        if (!isSeeking || (!isBufferingSeek && (now - lastSeekTimestamp > 2000L)) || seekTimedOut) {
                            isSeeking = false
                            _position.value = p.currentPosition.coerceAtLeast(0L).milliseconds
                        }
                        _bufferedPosition.value = p.bufferedPosition.coerceAtLeast(0L).milliseconds
                    } else {
                        break
                    }
                } catch (_: Throwable) {
                    break
                }
                delay(POSITION_TICK_MS)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun mapExoPlayerError(error: PlaybackException): PlaybackError {
        var sampleMime: String? = null
        var codecName: String? = null
        val rendererFormat = (error as? androidx.media3.exoplayer.ExoPlaybackException)?.rendererFormat
        if (rendererFormat != null) {
            sampleMime = rendererFormat.sampleMimeType
            codecName = rendererFormat.codecs
        }
        var current: Throwable? = error.cause
        while (current != null) {
            when (current) {
                is androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException -> {
                    if (sampleMime == null) sampleMime = current.mimeType
                    if (codecName == null) codecName = current.codecInfo?.name ?: current.diagnosticInfo
                }
                is androidx.media3.exoplayer.audio.AudioSink.InitializationException -> {
                    if (sampleMime == null) sampleMime = current.format.sampleMimeType
                    if (codecName == null) codecName = current.format.codecs
                }
                is androidx.media3.exoplayer.audio.AudioSink.ConfigurationException -> {
                    if (sampleMime == null) sampleMime = current.format.sampleMimeType
                    if (codecName == null) codecName = current.format.codecs
                }
            }
            current = current.cause
        }

        val is10BitHevc = (sampleMime == "video/hevc" || codecName?.contains("hvc1.2", ignoreCase = true) == true) &&
            (codecName?.contains("hvc1.2", ignoreCase = true) == true || rendererFormat?.colorInfo?.colorTransfer == C.COLOR_TRANSFER_ST2084)

        val isExceedsCapabilities = error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
            error.message?.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) == true

        val displayCodec = when {
            is10BitHevc -> "10-bit HEVC (Main 10)"
            sampleMime == "audio/eac3" || sampleMime == "audio/eac3-joc" -> "Dolby Digital Plus (EAC3)"
            sampleMime == "audio/ac3" -> "Dolby Digital (AC3)"
            sampleMime == "audio/ac4" -> "Dolby AC-4"
            sampleMime == "audio/true-hd" -> "Dolby TrueHD"
            sampleMime == "audio/vnd.dts" || sampleMime == "audio/vnd.dts.hd" -> "DTS / DTS-HD"
            sampleMime == "video/hevc" -> "HEVC / H.265"
            sampleMime == "video/av01" -> "AV1"
            sampleMime == "video/avc" -> "AVC / H.264"
            else -> codecName ?: sampleMime
        }

        if (isExceedsCapabilities) {
            return PlaybackError.UnsupportedFormat(
                mimeType = sampleMime ?: "video/hevc",
                codec = if (is10BitHevc) "10-bit HEVC (exceeds device hardware capabilities)" else displayCodec,
            )
        }

        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> PlaybackError.FileNotFound
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> {
                val decoderInitException = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<androidx.media3.exoplayer.mediacodec.MediaCodecRenderer.DecoderInitializationException>()
                    .firstOrNull()
                if (decoderInitException != null && decoderInitException.codecInfo == null) {
                    PlaybackError.UnsupportedFormat(
                        mimeType = sampleMime,
                        codec = displayCodec,
                    )
                } else {
                    PlaybackError.DecoderFailure(
                        decoderName = displayCodec ?: decoderInitException?.codecInfo?.name ?: "MediaCodec",
                        isHardware = decoderInitException?.codecInfo?.hardwareAccelerated ?: true,
                    )
                }
            }
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> PlaybackError.UnsupportedFormat(
                mimeType = sampleMime,
                codec = displayCodec,
            )
            PlaybackException.ERROR_CODE_DECODING_FAILED -> {
                val isVideo = sampleMime?.startsWith("video/") == true
                PlaybackError.DecoderFailure(
                    decoderName = displayCodec ?: if (isVideo) "Video Decoder" else "Audio Decoder",
                    isHardware = activeStage == DecoderPriority.HARDWARE,
                )
            }
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> PlaybackError.NetworkFailure(
                message = error.message ?: "Network error",
            )
            else -> PlaybackError.Unknown(error.message ?: "Unknown playback failure")
        }
    }
}

private class AudioDelayProcessor : androidx.media3.common.audio.BaseAudioProcessor() {
    @Volatile
    private var targetDelayMs = 0L
    private var delayBuffer: ByteArray? = null
    private var delayBufferSize = 0
    private var ringPosition = 0
    private var bytesDiscardedSoFar = 0L

    fun setDelayMs(delayMs: Long) {
        val clamped = delayMs.coerceIn(-1000L, 1000L)
        if (targetDelayMs != clamped) {
            targetDelayMs = clamped
            reconfigureBuffer()
        }
    }

    override fun isActive(): Boolean {
        return targetDelayMs != 0L && inputAudioFormat != androidx.media3.common.audio.AudioProcessor.AudioFormat.NOT_SET
    }

    private fun reconfigureBuffer() {
        bytesDiscardedSoFar = 0L
        ringPosition = 0
        val format = inputAudioFormat
        if (format.sampleRate > 0 && format.bytesPerFrame > 0 && targetDelayMs > 0L) {
            val bytesPerMs = (format.sampleRate * format.bytesPerFrame) / 1000
            val rawBytes = (targetDelayMs * bytesPerMs).toInt()
            val alignedBytes = rawBytes - (rawBytes % format.bytesPerFrame)
            delayBufferSize = alignedBytes
            // Pre-fill with silence
            delayBuffer = ByteArray(alignedBytes)
        } else {
            delayBufferSize = 0
            delayBuffer = null
        }
    }

    override fun onConfigure(inputAudioFormat: androidx.media3.common.audio.AudioProcessor.AudioFormat): androidx.media3.common.audio.AudioProcessor.AudioFormat {
        reconfigureBuffer()
        return inputAudioFormat
    }

    override fun onFlush() {
        reconfigureBuffer()
    }

    override fun onReset() {
        delayBuffer = null
        delayBufferSize = 0
        ringPosition = 0
        bytesDiscardedSoFar = 0L
    }

    override fun queueInput(inputBuffer: java.nio.ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bpf = inputAudioFormat.bytesPerFrame.coerceAtLeast(1)
        val alignedRemaining = remaining - (remaining % bpf)
        if (alignedRemaining <= 0) return

        if (targetDelayMs > 0L && delayBufferSize > 0) {
            val ring = delayBuffer
            if (ring == null) {
                val out = replaceOutputBuffer(alignedRemaining)
                val originalLimit = inputBuffer.limit()
                inputBuffer.limit(inputBuffer.position() + alignedRemaining)
                out.put(inputBuffer)
                inputBuffer.limit(originalLimit)
                out.flip()
                return
            }

            // Output delayed audio from ring buffer and store incoming audio into ring buffer
            val out = replaceOutputBuffer(alignedRemaining)
            var bytesProcessed = 0
            while (bytesProcessed < alignedRemaining) {
                val chunk = kotlin.math.min(alignedRemaining - bytesProcessed, delayBufferSize - ringPosition)
                out.put(ring, ringPosition, chunk)
                inputBuffer.get(ring, ringPosition, chunk)
                ringPosition = (ringPosition + chunk) % delayBufferSize
                bytesProcessed += chunk
            }
            out.flip()
        } else if (targetDelayMs < 0L) {
            // Negative delay: discard initial lead audio aligned to bytesPerFrame up to targetDelayMs
            val format = inputAudioFormat
            val bytesPerMs = if (format.sampleRate > 0 && format.bytesPerFrame > 0) (format.sampleRate.toLong() * format.bytesPerFrame) / 1000L else 0L
            val totalDiscardTarget = (-targetDelayMs) * bytesPerMs
            val totalAlignedDiscard = totalDiscardTarget - (totalDiscardTarget % bpf)
            val neededDiscard = (totalAlignedDiscard - bytesDiscardedSoFar).coerceAtLeast(0L)

            val discardNow = kotlin.math.min(neededDiscard, alignedRemaining.toLong()).toInt()
            if (discardNow > 0) {
                inputBuffer.position(inputBuffer.position() + discardNow)
                bytesDiscardedSoFar += discardNow
            }
            val afterDiscard = inputBuffer.remaining()
            val alignedAfter = afterDiscard - (afterDiscard % bpf)
            if (alignedAfter > 0) {
                val out = replaceOutputBuffer(alignedAfter)
                val origLimit = inputBuffer.limit()
                val targetEnd = inputBuffer.position() + alignedAfter
                inputBuffer.limit(targetEnd)

                // Smooth micro fade-in (64 frames = ~1.3ms) to eliminate DC offset pop after sample truncation
                if (discardNow > 0 && bpf == 4 && inputAudioFormat.encoding == androidx.media3.common.C.ENCODING_PCM_16BIT) {
                    val fadeFrames = kotlin.math.min(64, alignedAfter / bpf)
                    for (i in 0 until fadeFrames) {
                        val factor = i.toFloat() / fadeFrames
                        val leftSample = (inputBuffer.short * factor).toInt().toShort()
                        val rightSample = (inputBuffer.short * factor).toInt().toShort()
                        out.putShort(leftSample)
                        out.putShort(rightSample)
                    }
                    if (inputBuffer.hasRemaining()) {
                        out.put(inputBuffer)
                    }
                } else {
                    out.put(inputBuffer)
                }

                inputBuffer.limit(origLimit)
                out.flip()
            } else {
                replaceOutputBuffer(0).flip()
            }
        } else {
            val out = replaceOutputBuffer(alignedRemaining)
            val origLimit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + alignedRemaining)
            out.put(inputBuffer)
            inputBuffer.limit(origLimit)
            out.flip()
        }
    }
}

private class DelayedTextRenderer(
    private val delegate: androidx.media3.exoplayer.Renderer,
    private val getDelayMs: () -> Long,
) : androidx.media3.exoplayer.Renderer {

    private fun getOffsetUs(): Long = getDelayMs() * 1000L

    override fun getName(): String = delegate.name
    override fun getTrackType(): Int = delegate.trackType
    override fun getCapabilities(): androidx.media3.exoplayer.RendererCapabilities = delegate.capabilities
    override fun init(index: Int, playerId: androidx.media3.exoplayer.analytics.PlayerId, clock: androidx.media3.common.util.Clock) {
        delegate.init(index, playerId, clock)
    }
    override fun getMediaClock(): androidx.media3.exoplayer.MediaClock? = delegate.mediaClock
    override fun getState(): Int = delegate.state
    override fun enable(
        configuration: androidx.media3.exoplayer.RendererConfiguration,
        formats: Array<androidx.media3.common.Format>,
        stream: androidx.media3.exoplayer.source.SampleStream,
        positionUs: Long,
        joining: Boolean,
        mayRenderStartOfStream: Boolean,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: androidx.media3.exoplayer.source.MediaSource.MediaPeriodId,
    ) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        val adjustedStart = (startPositionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.enable(configuration, formats, stream, adjustedPos, joining, mayRenderStartOfStream, adjustedStart, offsetUs, mediaPeriodId)
    }
    override fun start() { delegate.start() }
    override fun replaceStream(
        formats: Array<androidx.media3.common.Format>,
        stream: androidx.media3.exoplayer.source.SampleStream,
        startPositionUs: Long,
        offsetUs: Long,
        mediaPeriodId: androidx.media3.exoplayer.source.MediaSource.MediaPeriodId,
    ) {
        val adjustedStart = (startPositionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.replaceStream(formats, stream, adjustedStart, offsetUs, mediaPeriodId)
    }
    override fun getStream(): androidx.media3.exoplayer.source.SampleStream? = delegate.stream
    override fun hasReadStreamToEnd(): Boolean = delegate.hasReadStreamToEnd()
    override fun getReadingPositionUs(): Long = delegate.readingPositionUs
    override fun setCurrentStreamFinal() { delegate.setCurrentStreamFinal() }
    override fun isCurrentStreamFinal(): Boolean = delegate.isCurrentStreamFinal()
    override fun maybeThrowStreamError() { delegate.maybeThrowStreamError() }
    override fun resetPosition(positionUs: Long) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.resetPosition(adjustedPos)
    }
    override fun setPlaybackSpeed(currentPlaybackSpeed: Float, targetPlaybackSpeed: Float) {
        delegate.setPlaybackSpeed(currentPlaybackSpeed, targetPlaybackSpeed)
    }
    override fun enableMayRenderStartOfStream() { delegate.enableMayRenderStartOfStream() }
    override fun setTimeline(timeline: androidx.media3.common.Timeline) { delegate.setTimeline(timeline) }
    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        val adjustedPos = (positionUs - getOffsetUs()).coerceAtLeast(0L)
        delegate.render(adjustedPos, elapsedRealtimeUs)
    }
    override fun isReady(): Boolean = delegate.isReady
    override fun isEnded(): Boolean = delegate.isEnded
    override fun stop() { delegate.stop() }
    override fun disable() { delegate.disable() }
    override fun reset() { delegate.reset() }
    override fun release() { delegate.release() }
    override fun handleMessage(messageType: Int, message: Any?) {
        delegate.handleMessage(messageType, message)
    }
}


