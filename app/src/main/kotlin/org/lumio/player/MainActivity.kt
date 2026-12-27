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
        setContent {
            val preferences by userDataRepository.userPreferences.collectAsStateWithLifecycle(
                initialValue = userDataRepository.getCachedPreferences(),
            )

            val themeMode = when (preferences.appearance.theme) {
                ThemeConfig.SYSTEM -> ThemeMode.System
                ThemeConfig.LIGHT -> ThemeMode.Light
                ThemeConfig.DARK -> ThemeMode.Dark
            }

            val customAccent = remember(preferences.appearance.customAccentColorHex, themeMode) {
                preferences.appearance.customAccentColorHex?.let { hex ->
                    if (hex.equals("#FFFFFF", ignoreCase = true) && themeMode == ThemeMode.Light) {
                        Color(0xFF0F172A)
                    } else {
                        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
                    }
                }
            }

            val customFolder = remember(preferences.appearance.customFolderColorHex) {
                preferences.appearance.customFolderColorHex?.let {
                    runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
                }
            }

            val hasCustomBackdrop = !preferences.appearance.customBackgroundUri.isNullOrBlank() ||
                !preferences.appearance.backgroundGradientPreset.isNullOrBlank()

            LumioTheme(
                themeMode = themeMode,
                dynamicColor = preferences.appearance.dynamicColor,
                customAccentColor = customAccent,
                customFolderColor = customFolder,
                cardGlassmorphism = preferences.appearance.cardGlassmorphism,
                pureBlackOled = preferences.appearance.pureBlackOled,
                hasCustomBackdrop = hasCustomBackdrop,
                timeDisplayMode = preferences.appearance.timeDisplayMode,
                scrubberStyle = preferences.appearance.scrubberStyle,
                showTechnicalBadges = preferences.appearance.showTechnicalBadges,
            ) {
                LumioWallpaperBackdrop(
                    customBackgroundUri = preferences.appearance.customBackgroundUri,
                    gradientPresetId = preferences.appearance.backgroundGradientPreset,
                    dimLevel = preferences.appearance.backgroundDimLevel,
                    blurRadius = preferences.appearance.backgroundBlurRadius,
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

            if (isAudioGuessed != true) {
                val intent = Intent(this, PlayerActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    data = uri
                    putExtra(PlayerActivity.EXTRA_MEDIA_ID, uriStr)
                    putExtra(PlayerActivity.EXTRA_MIME_TYPE, rawMimeType)
                }
                startActivity(intent)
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
}
