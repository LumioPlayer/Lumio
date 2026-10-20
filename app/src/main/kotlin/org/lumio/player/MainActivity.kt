package org.lumio.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.ThemeMode
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import androidx.fragment.app.FragmentActivity
import org.lumio.core.model.media.hasAudioExtension
import org.lumio.core.model.media.hasVideoExtension
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import org.lumio.core.designsystem.component.wallpaper.LumioWallpaperBackdrop
import org.lumio.player.navigation.LumioApp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var userDataRepository: UserDataRepository

    @Inject
    lateinit var mediaRepository: org.lumio.data.repository.MediaRepository

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    private val externalMediaUri = mutableStateOf<String?>(null)
    private val externalMediaMimeType = mutableStateOf<String?>(null)
    private val externalMediaIsAudio = mutableStateOf<Boolean?>(null)
    private val isExternalLaunch = mutableStateOf(false)

    private val pipReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> {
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

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    private var isPlayerScreenActive: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        handleIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val filter = android.content.IntentFilter().apply {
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
                combine(playbackEngine.currentMedia, playbackEngine.state) { media, state ->
                    Pair(media, (state as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true)
                }.collect { (media, isPlaying) ->
                    updatePictureInPictureParams(media, isPlaying)
                }
            }
        }
        setContent {
            val preferences by userDataRepository.userPreferences.collectAsStateWithLifecycle(
                initialValue = userDataRepository.getCachedPreferences(),
            )

            val themeMode = when (preferences.appearance.theme) {
                ThemeConfig.LIGHT -> ThemeMode.Light
                else -> ThemeMode.Dark
            }

            val customAccent = remember(preferences.appearance.customAccentColorHex) {
                preferences.appearance.customAccentColorHex?.let {
                    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
                }
            }

            val customFolder = remember(preferences.appearance.customFolderColorHex) {
                preferences.appearance.customFolderColorHex?.let {
                    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
                }
            }

            LumioTheme(
                themeMode = themeMode,
                dynamicColor = preferences.appearance.dynamicColor,
                customAccentColor = customAccent,
                customFolderColor = customFolder,
            ) {
                LumioWallpaperBackdrop(
                    customBackgroundUri = preferences.appearance.customBackgroundUri,
                    gradientPresetId = preferences.appearance.backgroundGradientPreset,
                    dimLevel = preferences.appearance.backgroundDimLevel,
                ) {
                    LumioApp(
                        initialMediaUri = externalMediaUri.value,
                        initialMediaMimeType = externalMediaMimeType.value,
                        initialMediaIsAudio = externalMediaIsAudio.value,
                        isExternalLaunch = isExternalLaunch.value,
                        onResetInitialMediaUri = {
                            externalMediaUri.value = null
                            externalMediaMimeType.value = null
                            externalMediaIsAudio.value = null
                            isExternalLaunch.value = false
                        },
                        onFinishActivity = { finish() },
                        onPlayerActiveChanged = { active ->
                            isPlayerScreenActive = active
                            val currentMedia = playbackEngine.currentMedia.value
                            val isPlaying = (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
                            updatePictureInPictureParams(currentMedia, isPlaying)
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val uri = when (action) {
            Intent.ACTION_VIEW -> {
                intent.data ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? android.net.Uri
                }
                streamUri ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            }
            else -> null
        }

        if (uri != null) {
            try {
                val takeFlags = intent.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                if (takeFlags != 0) {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } catch (_: SecurityException) {
                // Not persistable (granted for current activity lifecycle only, which is fine)
            } catch (_: Exception) {}

            val rawMimeType = intent.type?.ifBlank { null }
                ?: try { contentResolver.getType(uri) } catch (_: Exception) { null }

            val uriStr = uri.toString()
            val isAudioGuessed: Boolean? = when {
                rawMimeType?.startsWith("video/") == true -> false
                rawMimeType?.startsWith("audio/") == true -> true
                uriStr.hasVideoExtension -> false
                uriStr.hasAudioExtension -> true
                else -> null
            }

            if (isAudioGuessed == false) {
                PlayerActivity.start(this, uriStr, isExternal = true)
                finish()
                return
            }

            externalMediaUri.value = uriStr
            externalMediaMimeType.value = rawMimeType
            externalMediaIsAudio.value = isAudioGuessed
            isExternalLaunch.value = true
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (org.lumio.core.platform.permission.PermissionUtils.hasMediaPermission(this)) {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    mediaRepository.rescanMedia()
                } catch (_: Exception) {}
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // On Android 12+ (API 31+), setAutoEnterEnabled handles seamless transition automatically.
            // Calling enterPictureInPictureMode manually in onUserLeaveHint causes IllegalStateException / transition collision.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                val currentMedia = playbackEngine.currentMedia.value
                val isPlaying = (playbackEngine.state.value as? org.lumio.media.playback.api.PlaybackState.Ready)?.isPlaying == true
                if (currentMedia != null && !currentMedia.isAudio && isPlaying) {
                    try {
                        val w = (currentMedia.width ?: 16).coerceAtLeast(1)
                        val h = (currentMedia.height ?: 9).coerceAtLeast(1)
                        val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                        val rational = android.util.Rational((clampedRatio * 1000).toInt(), 1000)
                        val pipBuilder = android.app.PictureInPictureParams.Builder()
                            .setAspectRatio(rational)
                            .setActions(createPipActions(isPlaying))
                        enterPictureInPictureMode(pipBuilder.build())
                    } catch (e: Exception) {
                        // Ignore if PiP unavailable
                    }
                }
            }
        }
    }

    private fun createPipActions(isPlaying: Boolean): List<android.app.RemoteAction> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return emptyList()

        val actions = mutableListOf<android.app.RemoteAction>()

        // 1. Rewind 10s
        val rewIntent = android.app.PendingIntent.getBroadcast(
            this,
            1,
            Intent(ACTION_PIP_REWIND).setPackage(packageName),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val rewIcon = android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_media_rew)
        actions.add(android.app.RemoteAction(rewIcon, "Rewind 10s", "Rewind 10 seconds", rewIntent))

        // 2. Play / Pause
        val playPauseIntent = android.app.PendingIntent.getBroadcast(
            this,
            2,
            Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val playPauseIcon = android.graphics.drawable.Icon.createWithResource(
            this,
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
        )
        val playPauseLabel = if (isPlaying) "Pause" else "Play"
        actions.add(android.app.RemoteAction(playPauseIcon, playPauseLabel, playPauseLabel, playPauseIntent))

        // 3. Forward 10s
        val ffIntent = android.app.PendingIntent.getBroadcast(
            this,
            3,
            Intent(ACTION_PIP_FORWARD).setPackage(packageName),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val ffIcon = android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_media_ff)
        actions.add(android.app.RemoteAction(ffIcon, "Forward 10s", "Forward 10 seconds", ffIntent))

        return actions
    }

    private fun updatePictureInPictureParams(currentMedia: org.lumio.core.model.media.MediaItem?, isPlaying: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val pipBuilder = android.app.PictureInPictureParams.Builder()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val shouldAutoEnter = isPlayerScreenActive && currentMedia != null && !currentMedia.isAudio && isPlaying
                    pipBuilder.setAutoEnterEnabled(shouldAutoEnter)
                }
                if (currentMedia != null) {
                    val w = (currentMedia.width ?: 16).coerceAtLeast(1)
                    val h = (currentMedia.height ?: 9).coerceAtLeast(1)
                    val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                    pipBuilder.setAspectRatio(android.util.Rational((clampedRatio * 1000).toInt(), 1000))
                }
                pipBuilder.setActions(createPipActions(isPlaying))
                setPictureInPictureParams(pipBuilder.build())
            } catch (e: Exception) {
                // Ignore if PiP not supported on device
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(pipReceiver)
        } catch (_: Exception) {}
    }

    companion object {
        private const val ACTION_PIP_PLAY_PAUSE = "org.lumio.player.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "org.lumio.player.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "org.lumio.player.PIP_FORWARD"
    }
}
