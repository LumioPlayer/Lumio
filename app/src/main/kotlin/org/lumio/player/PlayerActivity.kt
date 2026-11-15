package org.lumio.player

import android.Manifest
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.ThemeMode
import org.lumio.core.model.media.MediaItem
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.repository.UserDataRepository
import org.lumio.feature.player.PlayerRoute
import org.lumio.feature.player.PlayerViewModel
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class PlayerActivity : FragmentActivity() {

    @Inject
    lateinit var userDataRepository: UserDataRepository

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    private val playerViewModel: PlayerViewModel by viewModels()

    private var activeMediaItemId by mutableStateOf("")
    private var activeQueueIds by mutableStateOf<List<String>?>(null)
    private var activeStartOver by mutableStateOf(false)
    private var activeSuppressResumePrompt by mutableStateOf(false)

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> {
                    // togglePlayPause already forwards to the receiver while casting.

                    val isPlaying = (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
                    if (isPlaying) {
                        playbackEngine.pause()
                    } else {
                        playbackEngine.play()
                    }
                }
                ACTION_PIP_REWIND -> {
                    val currentPos = playbackEngine.position.value
                    playbackEngine.seekTo((currentPos - 10000L.milliseconds).coerceAtLeast(Duration.ZERO))
                }
                ACTION_PIP_FORWARD -> {
                    val currentPos = playbackEngine.position.value
                    val dur = playbackEngine.duration.value
                    playbackEngine.seekTo((currentPos + 10000L.milliseconds).coerceAtMost(dur))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        org.lumio.core.common.PlaybackActivityGate.isPlaybackActive = true
        org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive = true

        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(pipReceiver, filter)
        }

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                // Pause/resume and progress while casting are owned by the receiver, not the local
                // engine, so PiP has to read the cast state to reflect what the user actually sees.
                combine(
                    playbackEngine.currentMedia,
                    playerViewModel.uiState,
                    playbackEngine.isAudioOnlyMode,
                ) { media, ui, audioOnly ->
                    Triple(media, ui, audioOnly)
                }.collect { (media, ui, audioOnly) ->
                    val isPlaying = if (ui.isCastingMedia) ui.isRemotePlaying else {
                        (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) {
                        if (media != null && (media.isAudio || audioOnly)) {
                            finish()
                            return@collect
                        }
                    }
                    updatePictureInPictureParams(media, isPlaying)
                }
            }
        }

        activeMediaItemId = intent.getStringExtra(EXTRA_MEDIA_ID) ?: ""
        activeQueueIds = intent.getStringArrayListExtra(EXTRA_QUEUE_IDS)
        activeStartOver = intent.getBooleanExtra(EXTRA_START_OVER, false)
        activeSuppressResumePrompt = intent.getBooleanExtra(EXTRA_SUPPRESS_RESUME_PROMPT, false)

        setContent {
            val preferences by userDataRepository.userPreferences.collectAsStateWithLifecycle(
                initialValue = userDataRepository.getCachedPreferences(),
            )
            val themeMode = when (preferences.appearance.theme) {
                ThemeConfig.LIGHT -> ThemeMode.Light
                else -> ThemeMode.Dark
            }

            val customAccent = preferences.appearance.customAccentColorHex?.let {
                runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
            }

            LumioTheme(
                themeMode = themeMode,
                dynamicColor = preferences.appearance.dynamicColor,
                customAccentColor = customAccent,
                pureBlackOled = preferences.appearance.pureBlackOled,
                timeDisplayMode = preferences.appearance.timeDisplayMode,
                scrubberStyle = preferences.appearance.scrubberStyle,
                showTechnicalBadges = preferences.appearance.showTechnicalBadges,
            ) {
                PlayerRoute(
                    mediaItemId = activeMediaItemId,
                    initialIsAudio = false,
                    startOver = activeStartOver,
                    suppressResumePrompt = activeSuppressResumePrompt,
                    queueIds = activeQueueIds,
                    viewModel = playerViewModel,
                    onAudioModeMinimized = {
                        finish()
                    },
                    onBackClick = {
                        finish()
                    },
                    onSearchClick = {
                        finish()
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newMediaId = intent.getStringExtra(EXTRA_MEDIA_ID)
        if (!newMediaId.isNullOrBlank()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode) {
                val expandIntent = Intent(this, PlayerActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_MEDIA_ID, newMediaId)
                    putExtra(EXTRA_START_OVER, intent.getBooleanExtra(EXTRA_START_OVER, false))
                    putStringArrayListExtra(
                        EXTRA_QUEUE_IDS,
                        intent.getStringArrayListExtra(EXTRA_QUEUE_IDS),
                    )
                }
                startActivity(expandIntent)
                playerViewModel.setPipMode(false)
            }

            val startOver = intent.getBooleanExtra(EXTRA_START_OVER, false)
            val suppressResumePrompt = intent.getBooleanExtra(EXTRA_SUPPRESS_RESUME_PROMPT, false)

            val queueIds = intent.getStringArrayListExtra(EXTRA_QUEUE_IDS)
            val mimeType = intent.getStringExtra(EXTRA_MIME_TYPE)

            activeMediaItemId = newMediaId
            activeQueueIds = queueIds
            activeStartOver = startOver
            activeSuppressResumePrompt = suppressResumePrompt

            playerViewModel.loadMedia(
                mediaItemId = newMediaId,
                startOver = startOver,
                suppressResumePrompt = suppressResumePrompt,
                callerMimeType = mimeType,
                queueIds = queueIds,
            )
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            activePipActivity = java.lang.ref.WeakReference(this)
        } else if (activePipActivity?.get() == this) {
            activePipActivity = null
        }
        playerViewModel.setPipMode(isInPictureInPictureMode)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val currentMedia = playbackEngine.currentMedia.value
            val isPlaying = (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
            if (currentMedia != null && !currentMedia.isAudio && isPlaying) {
                try {
                    val w = (currentMedia.width ?: 16).coerceAtLeast(1)
                    val h = (currentMedia.height ?: 9).coerceAtLeast(1)
                    val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                    val rational = Rational((clampedRatio * 1000).toInt(), 1000)
                    val pipBuilder = PictureInPictureParams.Builder()
                        .setAspectRatio(rational)
                        .setActions(createPipActions(isPlaying))
                    calculateSourceRectHint(clampedRatio)?.let { pipBuilder.setSourceRectHint(it) }
                    enterPictureInPictureMode(pipBuilder.build())
                } catch (_: Exception) {}
            }
        }
    }

    // While casting, the keys must reach the TV in PiP too; otherwise the system adjusts the
    // phone's media stream. Locally we still defer to the system in PiP so the PiP volume UI works.
    private fun interceptsVolumeKey(): Boolean =
        playerViewModel.uiState.value.isCastingMedia || !isCurrentlyInPip()

    private fun isCurrentlyInPip(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (!isFinishing && interceptsVolumeKey()) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    playerViewModel.onHardwareVolumeKey(0.05f)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    playerViewModel.onHardwareVolumeKey(-0.05f)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (!isFinishing && interceptsVolumeKey()) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                return true
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun updatePictureInPictureParams(media: MediaItem?, isPlaying: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val pipBuilder = PictureInPictureParams.Builder()
                val w = (media?.width ?: 16).coerceAtLeast(1)
                val h = (media?.height ?: 9).coerceAtLeast(1)
                val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                val rational = Rational((clampedRatio * 1000).toInt(), 1000)
                pipBuilder.setAspectRatio(rational)
                pipBuilder.setActions(createPipActions(isPlaying))
                calculateSourceRectHint(clampedRatio)?.let { pipBuilder.setSourceRectHint(it) }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val canAutoEnter = media != null && !media.isAudio && isPlaying
                    pipBuilder.setAutoEnterEnabled(canAutoEnter)
                    pipBuilder.setSeamlessResizeEnabled(true)
                }

                setPictureInPictureParams(pipBuilder.build())
            } catch (_: Exception) {}
        }
    }

    private fun calculateSourceRectHint(clampedRatio: Float): android.graphics.Rect? {
        val decorView = window.decorView
        val viewWidth = decorView.width
        val viewHeight = decorView.height
        if (viewWidth <= 0 || viewHeight <= 0) return null
        val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
        return if (clampedRatio > viewAspect) {
            val rectHeight = (viewWidth / clampedRatio).toInt()
            val top = (viewHeight - rectHeight) / 2
            android.graphics.Rect(0, top, viewWidth, top + rectHeight)
        } else {
            val rectWidth = (viewHeight * clampedRatio).toInt()
            val left = (viewWidth - rectWidth) / 2
            android.graphics.Rect(left, 0, left + rectWidth, viewHeight)
        }
    }

    private fun createPipActions(isPlaying: Boolean): List<RemoteAction> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()

        val actions = mutableListOf<RemoteAction>()

        val rewIntent = PendingIntent.getBroadcast(
            this,
            1,
            Intent(ACTION_PIP_REWIND).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val rewIcon = Icon.createWithResource(this, android.R.drawable.ic_media_rew)
        actions.add(RemoteAction(rewIcon, "Rewind 10s", "Rewind 10 seconds", rewIntent))

        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            2,
            Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val playPauseIcon = if (isPlaying) {
            Icon.createWithResource(this, android.R.drawable.ic_media_pause)
        } else {
            Icon.createWithResource(this, android.R.drawable.ic_media_play)
        }
        val playPauseDesc = if (isPlaying) "Pause" else "Play"
        actions.add(RemoteAction(playPauseIcon, playPauseDesc, playPauseDesc, playPauseIntent))

        val ffIntent = PendingIntent.getBroadcast(
            this,
            3,
            Intent(ACTION_PIP_FORWARD).setPackage(packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val ffIcon = Icon.createWithResource(this, android.R.drawable.ic_media_ff)
        actions.add(RemoteAction(ffIcon, "Forward 10s", "Forward 10 seconds", ffIntent))

        return actions
    }

    override fun onPause() {
        super.onPause()
        playerViewModel.saveCurrentPositionImmediately()
    }

    override fun onStart() {
        super.onStart()
        org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive = true
    }

    override fun onStop() {
        super.onStop()
        org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive = false
        playerViewModel.saveCurrentPositionImmediately()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activePipActivity?.get() == this) {
            activePipActivity = null
        }
        org.lumio.core.common.PlaybackActivityGate.isPlaybackActive = false
        org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive = false
        try {
            unregisterReceiver(pipReceiver)
        } catch (_: Exception) {}
    }

    companion object {
        private var activePipActivity: java.lang.ref.WeakReference<PlayerActivity>? = null

        const val EXTRA_MEDIA_ID = "extra_media_id"
        const val EXTRA_MIME_TYPE = "extra_mime_type"
        const val EXTRA_QUEUE_IDS = "extra_queue_ids"
        const val EXTRA_START_OVER = "extra_start_over"
        const val EXTRA_SUPPRESS_RESUME_PROMPT = "extra_suppress_resume_prompt"

        const val ACTION_PIP_PLAY_PAUSE = "org.lumio.player.PIP_PLAY_PAUSE"
        const val ACTION_PIP_REWIND = "org.lumio.player.PIP_REWIND"
        const val ACTION_PIP_FORWARD = "org.lumio.player.PIP_FORWARD"

        fun start(
            context: Context,
            mediaItemId: String,
            mimeType: String? = null,
            queueIds: List<String>? = null,
            startOver: Boolean = false,
            suppressResumePrompt: Boolean = false,
        ) {
            val pipAct = activePipActivity?.get()
            if (pipAct != null && !pipAct.isFinishing) {
                pipAct.finish()
                activePipActivity = null
            }
            org.lumio.core.common.PlaybackActivityGate.isPlaybackActive = true
            org.lumio.core.common.PlaybackActivityGate.isVideoPlaybackActive = true
            val intent = Intent(context, PlayerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_MEDIA_ID, mediaItemId)
                putExtra(EXTRA_MIME_TYPE, mimeType)
                putStringArrayListExtra(EXTRA_QUEUE_IDS, queueIds?.let { ArrayList(it) })
                putExtra(EXTRA_START_OVER, startOver)
                putExtra(EXTRA_SUPPRESS_RESUME_PROMPT, suppressResumePrompt)
            }
            context.startActivity(intent)
        }
    }
}
