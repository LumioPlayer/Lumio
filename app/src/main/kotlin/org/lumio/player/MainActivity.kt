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
import dagger.hilt.android.AndroidEntryPoint
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.ThemeMode
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import org.lumio.player.navigation.LumioApp
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userDataRepository: UserDataRepository

    private val externalMediaUri = mutableStateOf<String?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            val preferences by userDataRepository.userPreferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences(),
            )

            val themeMode = when (preferences.appearance.theme) {
                ThemeConfig.SYSTEM -> ThemeMode.System
                ThemeConfig.LIGHT -> ThemeMode.Light
                ThemeConfig.DARK -> ThemeMode.Dark
                ThemeConfig.BLACK -> ThemeMode.Black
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
}
