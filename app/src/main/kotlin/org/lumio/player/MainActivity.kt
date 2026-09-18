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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.ThemeMode
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import androidx.fragment.app.FragmentActivity
import org.lumio.data.repository.UserDataRepository
import org.lumio.player.navigation.LumioApp
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var userDataRepository: UserDataRepository

    @Inject
    lateinit var playbackEngine: org.lumio.media.playback.api.PlaybackEngine

    private val externalMediaUri = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        handleIntent(intent)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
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
                initialValue = UserPreferences(),
            )

            val themeMode = when (preferences.appearance.theme) {
                ThemeConfig.SYSTEM -> ThemeMode.System
                ThemeConfig.LIGHT -> ThemeMode.Light
                ThemeConfig.DARK -> ThemeMode.Dark
                ThemeConfig.BLACK -> ThemeMode.Black
                ThemeConfig.AMBER -> ThemeMode.Amber
            }

            LumioTheme(
                themeMode = themeMode,
                dynamicColor = preferences.appearance.dynamicColor,
            ) {
                LumioApp(initialMediaUri = externalMediaUri.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                externalMediaUri.value = uri.toString()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
                        enterPictureInPictureMode(pipBuilder.build())
                    } catch (e: Exception) {
                        // Ignore if PiP unavailable
                    }
                }
            }
        }
    }

    private fun updatePictureInPictureParams(currentMedia: org.lumio.core.model.media.MediaItem?, isPlaying: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val shouldAutoEnter = currentMedia != null && !currentMedia.isAudio && isPlaying
            try {
                val pipBuilder = android.app.PictureInPictureParams.Builder()
                    .setAutoEnterEnabled(shouldAutoEnter)
                if (currentMedia != null) {
                    val w = (currentMedia.width ?: 16).coerceAtLeast(1)
                    val h = (currentMedia.height ?: 9).coerceAtLeast(1)
                    val clampedRatio = (w.toFloat() / h.toFloat()).coerceIn(0.41841f, 2.39000f)
                    pipBuilder.setAspectRatio(android.util.Rational((clampedRatio * 1000).toInt(), 1000))
                }
                setPictureInPictureParams(pipBuilder.build())
            } catch (e: Exception) {
                // Ignore if PiP not supported on device
            }
        }
    }
}
