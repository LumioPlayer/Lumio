package org.lumio.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.storage.StorageAuditResult
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import java.util.Locale

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val isRescanning by viewModel.isRescanning.collectAsStateWithLifecycle()
    val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
    val trashItemsWithTimestamps by viewModel.trashItemsWithTimestamps.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val storageAudit by viewModel.storageAudit.collectAsStateWithLifecycle()
    val isAuditing by viewModel.isAuditing.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.actionFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val context = LocalContext.current
    var pendingTrashConsentId by remember { mutableStateOf<String?>(null) }
    val trashConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            pendingTrashConsentId?.let { viewModel.onConsentDeleteTrashSuccess(it) }
        }
        pendingTrashConsentId = null
    }

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            viewModel.dismissFeedback()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = LumioTheme.colors.background,
    ) { contentPadding ->
        SettingsScreen(
            prefs = prefs,
            isRescanning = isRescanning,
            trashItems = trashItems,
            trashItemsWithTimestamps = trashItemsWithTimestamps,
            vaultItems = vaultItems,
            storageAudit = storageAudit,
            isAuditing = isAuditing,
            onThemeChange = viewModel::setTheme,
            onDynamicColorChange = viewModel::setDynamicColor,
            onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
            onAspectRatioChange = viewModel::setDefaultAspectRatio,
            onSleepTimerMinutesChange = viewModel::setSleepTimerMinutes,
            onDoubleTapSecondsChange = viewModel::setDoubleTapSeekSeconds,
            onBrightnessGestureChange = viewModel::setBrightnessGestureEnabled,
            onVolumeGestureChange = viewModel::setVolumeGestureEnabled,
            onSeekGestureChange = viewModel::setSeekGestureEnabled,
            onSubtitleFontSizeChange = viewModel::setSubtitleFontSize,
            onSubtitleEncodingChange = viewModel::setSubtitleEncoding,
            onVolumeBoostLimitChange = viewModel::setVolumeBoostLimit,
            onAudioNormalizationChange = viewModel::setAudioNormalization,
            onDecoderPriorityChange = viewModel::setDecoderPriority,
            onDebugOverlayChange = viewModel::setDebugOverlayEnabled,
            onWatchHistoryChange = viewModel::setWatchHistoryEnabled,
            onClearWatchHistory = viewModel::clearWatchHistory,
            onRescanMedia = viewModel::rescanMedia,
            onViewModeChange = viewModel::setViewMode,
            onRestoreFromTrash = viewModel::restoreFromTrash,
            onDeletePermanentlyFromTrash = { item ->
                viewModel.deletePermanentlyFromTrash(
                    item = item,
                    context = context,
                    onConsentRequired = {
                        pendingTrashConsentId = item.id
                        trashConsentLauncher.launch(it)
                    },
                )
            },
            onEmptyTrash = viewModel::emptyTrash,
            onRestoreFromVault = viewModel::restoreFromVault,
            onAuditStorage = viewModel::auditStorage,
            onCleanGhosts = viewModel::cleanGhosts,
            onDeleteDuplicate = viewModel::deleteDuplicate,
            modifier = Modifier.padding(contentPadding),
        )
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    isRescanning: Boolean,
    trashItems: List<MediaItem> = emptyList(),
    trashItemsWithTimestamps: List<Pair<MediaItem, Long>> = emptyList(),
    vaultItems: List<MediaItem> = emptyList(),
    storageAudit: StorageAuditResult? = null,
    isAuditing: Boolean = false,
    onThemeChange: (ThemeConfig) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onAspectRatioChange: (String) -> Unit,
    onSleepTimerMinutesChange: (Int) -> Unit,
    onDoubleTapSecondsChange: (Int) -> Unit,
    onBrightnessGestureChange: (Boolean) -> Unit,
    onVolumeGestureChange: (Boolean) -> Unit,
    onSeekGestureChange: (Boolean) -> Unit,
    onSubtitleFontSizeChange: (Int) -> Unit,
    onSubtitleEncodingChange: (String) -> Unit,
    onVolumeBoostLimitChange: (Int) -> Unit,
    onAudioNormalizationChange: (Boolean) -> Unit,
    onDecoderPriorityChange: (DecoderPriority) -> Unit,
    onDebugOverlayChange: (Boolean) -> Unit,
    onWatchHistoryChange: (Boolean) -> Unit,
    onClearWatchHistory: () -> Unit,
    onRescanMedia: () -> Unit,
    onViewModeChange: (String) -> Unit = {},
    onRestoreFromTrash: (MediaItem) -> Unit = {},
    onDeletePermanentlyFromTrash: (MediaItem) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onRestoreFromVault: (MediaItem) -> Unit = {},
    onAuditStorage: () -> Unit = {},
    onCleanGhosts: () -> Unit = {},
    onDeleteDuplicate: (MediaItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Dialog state holders
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAspectRatioDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showDoubleTapDialog by remember { mutableStateOf(false) }
    var showSubtitleSizeDialog by remember { mutableStateOf(false) }
    var showSubtitleEncodingDialog by remember { mutableStateOf(false) }
    var showVolumeBoostDialog by remember { mutableStateOf(false) }
    var showDecoderPriorityDialog by remember { mutableStateOf(false) }
    var showViewModeDialog by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showTrashDialog by remember { mutableStateOf(false) }
    var showVaultDialog by remember { mutableStateOf(false) }
    var showStorageDetectiveDialog by remember { mutableStateOf(false) }
    var showTelemetryDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val fragmentActivity = context as? androidx.fragment.app.FragmentActivity

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(title = "Settings")

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = LumioTheme.spacing.marginMobile),
            verticalArrangement = Arrangement.spacedBy(LumioTheme.spacing.space12),
        ) {
            // 1. Appearance Section
            item {
                SettingsSectionHeader(title = "Appearance")
                SettingsClickableItem(
                    title = "Theme",
                    subtitle = when (prefs.appearance.theme) {
                        ThemeConfig.SYSTEM -> "System Default"
                        ThemeConfig.DARK -> "Cinematic Dark"
                        ThemeConfig.BLACK -> "OLED True Black"
                        ThemeConfig.LIGHT -> "Light Canvas"
                        ThemeConfig.AMBER -> "Amber Orange (VLC Vibe)"
                    },
                    onClick = { showThemeDialog = true },
                )
                SettingsSwitchItem(
                    title = "Dynamic Wallpaper Color",
                    subtitle = "Extract accents from Android 12+ wallpaper",
                    checked = prefs.appearance.dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 2. Playback Defaults Section
            item {
                SettingsSectionHeader(title = "Playback")
                SettingsClickableItem(
                    title = "Default Playback Speed",
                    subtitle = "${prefs.playback.defaultSpeed}x",
                    onClick = { showSpeedDialog = true },
                )
                SettingsClickableItem(
                    title = "Default Aspect Ratio",
                    subtitle = prefs.video.defaultAspectRatio,
                    onClick = { showAspectRatioDialog = true },
                )
                SettingsClickableItem(
                    title = "Default Sleep Timer",
                    subtitle = "${prefs.playback.defaultSleepTimerMinutes} minutes",
                    onClick = { showSleepTimerDialog = true },
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 3. Touch & Gestures Section
            item {
                SettingsSectionHeader(title = "Gestures & Controls")
                SettingsClickableItem(
                    title = "Double-tap to Seek Duration",
                    subtitle = "${prefs.gestures.doubleTapSeekSeconds} seconds",
                    onClick = { showDoubleTapDialog = true },
                )
                SettingsSwitchItem(
                    title = "Volume Edge Gesture",
                    subtitle = "Swipe vertically on right edge of player screen",
                    checked = prefs.gestures.volumeGestureEnabled,
                    onCheckedChange = onVolumeGestureChange,
                )
                SettingsSwitchItem(
                    title = "Brightness Edge Gesture",
                    subtitle = "Swipe vertically on left edge of player screen",
                    checked = prefs.gestures.brightnessGestureEnabled,
                    onCheckedChange = onBrightnessGestureChange,
                )
                SettingsSwitchItem(
                    title = "Horizontal Seek Swipe Gesture",
                    subtitle = "Swipe horizontally anywhere to scrub timeline",
                    checked = prefs.gestures.seekGestureEnabled,
                    onCheckedChange = onSeekGestureChange,
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 4. Audio & Subtitles Section
            item {
                SettingsSectionHeader(title = "Audio & Subtitles")
                SettingsClickableItem(
                    title = "Volume Boost Limit",
                    subtitle = "${prefs.audio.volumeBoostLimit}%",
                    onClick = { showVolumeBoostDialog = true },
                )
                SettingsSwitchItem(
                    title = "Audio Normalization",
                    subtitle = "Equalize loud sound effects and quiet dialogue",
                    checked = prefs.audio.normalizationEnabled,
                    onCheckedChange = onAudioNormalizationChange,
                )
                SettingsClickableItem(
                    title = "Subtitle Font Size",
                    subtitle = "${prefs.subtitles.fontSizeSp}sp (${when (prefs.subtitles.fontSizeSp) { 14 -> "Small"; 18 -> "Normal"; 22 -> "Large"; else -> "Extra Large" }})",
                    onClick = { showSubtitleSizeDialog = true },
                )
                SettingsClickableItem(
                    title = "Subtitle Character Encoding",
                    subtitle = prefs.subtitles.defaultEncoding,
                    onClick = { showSubtitleEncodingDialog = true },
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 5. Media Library & Storage Section
            item {
                SettingsSectionHeader(title = "Media Library & Storage")
                SettingsClickableItem(
                    title = "Rescan Media Library",
                    subtitle = if (isRescanning) "Scanning storage for videos and audio..." else "Index new videos and audio tracks from storage",
                    trailing = {
                        if (isRescanning) {
                            CircularProgressIndicator(
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = LumioTheme.colors.primary,
                            )
                        }
                    },
                    onClick = { if (!isRescanning) onRescanMedia() },
                )
                SettingsClickableItem(
                    title = "Storage Detective",
                    subtitle = when {
                        isAuditing -> "Auditing storage for duplicates & ghosts..."
                        storageAudit != null -> {
                            val dupeSets = storageAudit.duplicateGroups.size
                            val ghosts = storageAudit.ghostItems.size
                            val space = formatBytes(storageAudit.reclaimableBytes)
                            if (dupeSets == 0 && ghosts == 0) "Storage healthy • 0 issues found"
                            else "$dupeSets duplicate sets, $ghosts ghost files ($space reclaimable)"
                        }
                        else -> "Find duplicate media and 0-byte ghost entries"
                    },
                    trailing = {
                        if (isAuditing) {
                            CircularProgressIndicator(
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    },
                    onClick = {
                        if (storageAudit == null && !isAuditing) {
                            onAuditStorage()
                        }
                        showStorageDetectiveDialog = true
                    },
                )
                SettingsClickableItem(
                    title = "Trash Bin (30-Day Safety Net)",
                    subtitle = if (trashItemsWithTimestamps.isEmpty()) "Empty • Deleted items stay safe for 30 days"
                    else "${trashItemsWithTimestamps.size} item(s) pending auto-purge",
                    onClick = { showTrashDialog = true },
                )
                SettingsClickableItem(
                    title = "Private Vault",
                    subtitle = if (vaultItems.isEmpty()) "Empty • Hidden media storage"
                    else "${vaultItems.size} hidden item(s) • Protected",
                    onClick = {
                        if (fragmentActivity != null) {
                            org.lumio.core.platform.security.BiometricAuthHelper.authenticate(
                                activity = fragmentActivity,
                                title = "Unlock Private Vault",
                                subtitle = "Verify your biometric credentials or device PIN",
                                onSuccess = { showVaultDialog = true },
                                onError = { errorMsg ->
                                    android.widget.Toast.makeText(context, errorMsg, android.widget.Toast.LENGTH_SHORT).show()
                                },
                            )
                        } else {
                            showVaultDialog = true
                        }
                    },
                )
                SettingsSwitchItem(
                    title = "Record Watch History",
                    subtitle = "Save progress and recently watched media locally",
                    checked = prefs.privacy.watchHistoryEnabled,
                    onCheckedChange = onWatchHistoryChange,
                )
                SettingsClickableItem(
                    title = "Default Library Layout",
                    subtitle = when (prefs.library.viewMode) {
                        "LIST" -> "Detailed List View (Media Info)"
                        "COMPACT" -> "Compact List View (High Density)"
                        else -> "Grid View (Visual Posters)"
                    },
                    onClick = { showViewModeDialog = true },
                )
                SettingsClickableItem(
                    title = "Clear Watch History",
                    subtitle = "Erase all saved positions and timeline history",
                    onClick = { showClearHistoryConfirm = true },
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 6. Decoder & Diagnostics Section
            item {
                SettingsSectionHeader(title = "Decoder & Hardware")
                SettingsClickableItem(
                    title = "Decoder Priority",
                    subtitle = when (prefs.advanced.decoderPriority) {
                        DecoderPriority.AUTO -> "Auto (Prefer Hardware MediaCodec)"
                        DecoderPriority.FORCE_HARDWARE -> "Force Hardware Only"
                        DecoderPriority.FORCE_SOFTWARE -> "Force Software Decoders"
                    },
                    onClick = { showDecoderPriorityDialog = true },
                )
                SettingsSwitchItem(
                    title = "Technical Debug Overlay",
                    subtitle = "Display live decoder, bitrate, FPS, and drops HUD during playback",
                    checked = prefs.advanced.debugOverlayEnabled,
                    onCheckedChange = onDebugOverlayChange,
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 7. Privacy, Legal & About Section
            item {
                SettingsSectionHeader(title = "Privacy & About")
                SettingsClickableItem(
                    title = "Zero Telemetry Policy",
                    subtitle = "100% offline player. No tracking, analytics, or profiling.",
                    onClick = { showTelemetryDialog = true },
                )
                SettingsClickableItem(
                    title = "Open Source Licenses",
                    subtitle = "Media3, Compose, Coil, Room, Kotlin Coroutines",
                    onClick = { showLicensesDialog = true },
                )
                SettingsClickableItem(
                    title = "About Lumio",
                    subtitle = "Version 1.0.0 (Production Build)",
                    onClick = { showAboutDialog = true },
                )
                Spacer(modifier = Modifier.height(168.dp))
            }
        }
    }

    // Modal Dialogs
    if (showThemeDialog) {
        OptionPickerDialog(
            title = "Choose Theme",
            options = listOf(
                ThemeConfig.SYSTEM to "System Default",
                ThemeConfig.DARK to "Cinematic Dark",
                ThemeConfig.BLACK to "OLED True Black",
                ThemeConfig.AMBER to "Amber Orange (VLC Vibe)",
                ThemeConfig.LIGHT to "Light Canvas",
            ),
            selectedOption = prefs.appearance.theme,
            onOptionSelected = {
                onThemeChange(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false },
        )
    }

    if (showSpeedDialog) {
        OptionPickerDialog(
            title = "Default Playback Speed",
            options = listOf(
                0.5f to "0.5x (Half speed)",
                0.75f to "0.75x",
                1.0f to "1.0x (Normal speed)",
                1.25f to "1.25x",
                1.5f to "1.5x",
                1.75f to "1.75x",
                2.0f to "2.0x (Double speed)",
            ),
            selectedOption = prefs.playback.defaultSpeed,
            onOptionSelected = {
                onPlaybackSpeedChange(it)
                showSpeedDialog = false
            },
            onDismiss = { showSpeedDialog = false },
        )
    }

    if (showAspectRatioDialog) {
        OptionPickerDialog(
            title = "Default Aspect Ratio",
            options = listOf(
                "Fit" to "Fit (Letterbox)",
                "Fill" to "Fill (Stretch to screen)",
                "Crop" to "Crop (Zoom to fill)",
                "16:9" to "16:9 Widescreen",
                "4:3" to "4:3 Classic",
                "Original" to "Original Source Ratio",
            ),
            selectedOption = prefs.video.defaultAspectRatio,
            onOptionSelected = {
                onAspectRatioChange(it)
                showAspectRatioDialog = false
            },
            onDismiss = { showAspectRatioDialog = false },
        )
    }

    if (showSleepTimerDialog) {
        OptionPickerDialog(
            title = "Default Sleep Timer Duration",
            options = listOf(
                15 to "15 minutes",
                30 to "30 minutes",
                45 to "45 minutes",
                60 to "60 minutes",
            ),
            selectedOption = prefs.playback.defaultSleepTimerMinutes,
            onOptionSelected = {
                onSleepTimerMinutesChange(it)
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false },
        )
    }

    if (showDoubleTapDialog) {
        OptionPickerDialog(
            title = "Double-tap Seek Duration",
            options = listOf(
                5 to "5 seconds",
                10 to "10 seconds",
                15 to "15 seconds",
                30 to "30 seconds",
            ),
            selectedOption = prefs.gestures.doubleTapSeekSeconds,
            onOptionSelected = {
                onDoubleTapSecondsChange(it)
                showDoubleTapDialog = false
            },
            onDismiss = { showDoubleTapDialog = false },
        )
    }

    if (showSubtitleSizeDialog) {
        OptionPickerDialog(
            title = "Subtitle Font Size",
            options = listOf(
                14 to "14sp (Small)",
                18 to "18sp (Normal)",
                22 to "22sp (Large)",
                26 to "26sp (Extra Large)",
            ),
            selectedOption = prefs.subtitles.fontSizeSp,
            onOptionSelected = {
                onSubtitleFontSizeChange(it)
                showSubtitleSizeDialog = false
            },
            onDismiss = { showSubtitleSizeDialog = false },
        )
    }

    if (showSubtitleEncodingDialog) {
        OptionPickerDialog(
            title = "Subtitle Character Encoding",
            options = listOf(
                "UTF-8" to "UTF-8 (Universal)",
                "ISO-8859-1" to "ISO-8859-1 (Latin 1)",
                "Windows-1252" to "Windows-1252 (Western European)",
                "UTF-16" to "UTF-16",
            ),
            selectedOption = prefs.subtitles.defaultEncoding,
            onOptionSelected = {
                onSubtitleEncodingChange(it)
                showSubtitleEncodingDialog = false
            },
            onDismiss = { showSubtitleEncodingDialog = false },
        )
    }

    if (showVolumeBoostDialog) {
        OptionPickerDialog(
            title = "Volume Boost Limit",
            options = listOf(
                100 to "100% (Standard max volume)",
                125 to "125% (+25% software boost)",
                150 to "150% (+50% software boost)",
                200 to "200% (2x maximum boost)",
            ),
            selectedOption = prefs.audio.volumeBoostLimit,
            onOptionSelected = {
                onVolumeBoostLimitChange(it)
                showVolumeBoostDialog = false
            },
            onDismiss = { showVolumeBoostDialog = false },
        )
    }

    if (showDecoderPriorityDialog) {
        OptionPickerDialog(
            title = "Decoder Priority",
            options = listOf(
                DecoderPriority.AUTO to "Auto (Hardware with software fallback)",
                DecoderPriority.FORCE_HARDWARE to "Force Hardware Only",
                DecoderPriority.FORCE_SOFTWARE to "Force Software Decoders",
            ),
            selectedOption = prefs.advanced.decoderPriority,
            onOptionSelected = {
                onDecoderPriorityChange(it)
                showDecoderPriorityDialog = false
            },
            onDismiss = { showDecoderPriorityDialog = false },
        )
    }

    if (showViewModeDialog) {
        OptionPickerDialog(
            title = "Choose Library View Mode",
            options = listOf(
                "GRID" to "Grid View (Visual Posters)",
                "LIST" to "Detailed List View (Media Info)",
                "COMPACT" to "Compact List View (High Density)",
            ),
            selectedOption = prefs.library.viewMode,
            onOptionSelected = {
                onViewModeChange(it)
                showViewModeDialog = false
            },
            onDismiss = { showViewModeDialog = false },
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("Clear Watch History?") },
            text = { Text("This will permanently remove all saved playback positions and media watch records from your local database.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearWatchHistory()
                        showClearHistoryConfirm = false
                    },
                ) {
                    Text("Clear", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    if (showTrashDialog) {
        TrashBinDialog(
            items = trashItemsWithTimestamps,
            onRestore = onRestoreFromTrash,
            onDeletePermanently = onDeletePermanentlyFromTrash,
            onEmptyTrash = onEmptyTrash,
            onDismiss = { showTrashDialog = false },
        )
    }

    if (showVaultDialog) {
        PrivateVaultDialog(
            items = vaultItems,
            onRestore = onRestoreFromVault,
            onDismiss = { showVaultDialog = false },
        )
    }

    if (showStorageDetectiveDialog) {
        StorageDetectiveDialog(
            audit = storageAudit,
            isAuditing = isAuditing,
            onAudit = onAuditStorage,
            onCleanGhosts = onCleanGhosts,
            onDeleteDuplicate = onDeleteDuplicate,
            onDismiss = { showStorageDetectiveDialog = false },
        )
    }

    if (showTelemetryDialog) {
        AlertDialog(
            onDismissRequest = { showTelemetryDialog = false },
            title = { Text("Zero Telemetry Guarantee") },
            text = {
                Text(
                    "Lumio is built with privacy as a foundational principle:\n\n" +
                    "• No Telemetry: We do not include Firebase, Google Analytics, Facebook SDK, or any tracking libraries.\n" +
                    "• 100% Local: All your play counts, playback positions, and media indices remain strictly on your device in local Room storage.\n" +
                    "• Zero Network Leaks: Media file paths, URIs, and titles are never transmitted over the internet.\n" +
                    "• Diagnostics: Diagnostic exports are SHA-256 redacted and only generated when you explicitly export them.",
                    style = LumioTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showTelemetryDialog = false }) {
                    Text("Got It", color = LumioTheme.colors.primary)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open Source Licenses") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LicenseItem("AndroidX Media3 (ExoPlayer)", "Apache License 2.0")
                    LicenseItem("Jetpack Compose & Material 3", "Apache License 2.0")
                    LicenseItem("Coil Image Loader", "Apache License 2.0")
                    LicenseItem("AndroidX Room Database", "Apache License 2.0")
                    LicenseItem("KotlinX Coroutines & Serialization", "Apache License 2.0")
                    LicenseItem("Google Dagger / Hilt", "Apache License 2.0")
                    LicenseItem("AndroidX DataStore", "Apache License 2.0")
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Close", color = LumioTheme.colors.primary)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                LumioLogo(size = 56.dp)
            },
            title = { Text("About Lumio") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lumio Media Player", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Version 1.0.0 (Production Build)", style = LumioTheme.typography.bodyMedium, color = LumioTheme.colors.primary)
                    Text("Architecture: Multi-Module Clean Architecture + UDF", style = LumioTheme.typography.bodySmall)
                    Text("Engine: AndroidX Media3 1.4.1 (ExoPlayer)", style = LumioTheme.typography.bodySmall)
                    Text("UI: 100% Jetpack Compose + Material 3", style = LumioTheme.typography.bodySmall)
                    Text("Engineered for privacy, battery efficiency, and cinematic playback.", style = LumioTheme.typography.bodySmall, color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = LumioTheme.colors.primary)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = LumioTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                options.forEach { (value, label) ->
                    val isSelected = value == selectedOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOptionSelected(value) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onOptionSelected(value) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = LumioTheme.colors.primary,
                                unselectedColor = LumioTheme.colors.outline,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = LumioTheme.typography.bodyLarge,
                            color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
    )
}

@Composable
private fun LicenseItem(name: String, license: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = name, style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = LumioTheme.colors.onSurface)
        Text(text = license, style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = LumioTheme.colors.primary,
        modifier = Modifier.padding(vertical = LumioTheme.spacing.space8),
    )
}

@Composable
private fun SettingsClickableItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = LumioTheme.spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyLarge,
                color = LumioTheme.colors.onSurface,
            )
            Text(
                text = subtitle,
                style = LumioTheme.typography.bodyMedium,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = LumioTheme.spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = LumioTheme.typography.bodyLarge,
                color = LumioTheme.colors.onSurface,
            )
            Text(
                text = subtitle,
                style = LumioTheme.typography.bodyMedium,
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = LumioTheme.colors.onPrimary,
                checkedTrackColor = LumioTheme.colors.primary,
                uncheckedThumbColor = LumioTheme.colors.outline,
                uncheckedTrackColor = LumioTheme.colors.surfaceContainerHighest,
            ),
        )
    }
}

@Composable
private fun TrashBinDialog(
    items: List<Pair<MediaItem, Long>>,
    onRestore: (MediaItem) -> Unit,
    onDeletePermanently: (MediaItem) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showConfirmEmpty by remember { mutableStateOf(false) }
    var itemToDeletePermanently by remember { mutableStateOf<MediaItem?>(null) }

    if (showConfirmEmpty) {
        AlertDialog(
            onDismissRequest = { showConfirmEmpty = false },
            title = { Text("Empty Trash Permanently?") },
            text = { Text("This will permanently delete all ${items.size} item(s) from your device storage. This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEmptyTrash()
                        showConfirmEmpty = false
                    },
                ) {
                    Text("Empty Trash", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmEmpty = false }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    if (itemToDeletePermanently != null) {
        val target = itemToDeletePermanently!!
        AlertDialog(
            onDismissRequest = { itemToDeletePermanently = null },
            title = { Text("Delete Permanently?") },
            text = { Text("Permanently delete '${target.title}' from your device storage? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePermanently(target)
                        itemToDeletePermanently = null
                    },
                ) {
                    Text("Delete Permanently", color = LumioTheme.colors.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDeletePermanently = null }) {
                    Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = LumioTheme.colors.surfaceContainer,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Trash Bin", style = LumioTheme.typography.titleLarge)
                if (items.isNotEmpty()) {
                    TextButton(onClick = { showConfirmEmpty = true }) {
                        Text("Empty Trash", color = LumioTheme.colors.error, style = LumioTheme.typography.labelMedium)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
            ) {
                Text(
                    text = "Items in trash are automatically purged after 30 days. You can restore them to their original location or permanently delete them from device storage.",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = LumioTheme.colors.outline,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Trash is empty",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    val now = remember { System.currentTimeMillis() }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items, key = { it.first.id }) { (item, trashedAt) ->
                            val elapsedDays = ((now - trashedAt) / (1000 * 60 * 60 * 24L)).coerceAtLeast(0)
                            val daysLeft = (30L - elapsedDays).coerceAtLeast(0)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildString {
                                        if (item.sizeBytes > 0) append(formatBytes(item.sizeBytes))
                                        if (item.isVideo) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Video")
                                        } else if (item.isAudio) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Audio")
                                        }
                                        if (isNotEmpty()) append(" • ")
                                        append(if (daysLeft == 1L) "1 day left" else "$daysLeft days left")
                                    }
                                    Text(
                                        text = meta,
                                        style = LumioTheme.typography.labelSmall,
                                        color = if (daysLeft <= 3) LumioTheme.colors.error else LumioTheme.colors.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { onRestore(item) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Restore",
                                            modifier = Modifier.size(16.dp),
                                            tint = LumioTheme.colors.primary,
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Restore",
                                            color = LumioTheme.colors.primary,
                                            style = LumioTheme.typography.labelMedium,
                                        )
                                    }
                                    IconButton(
                                        onClick = { itemToDeletePermanently = item },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteForever,
                                            contentDescription = "Delete Permanently",
                                            tint = LumioTheme.colors.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LumioTheme.colors.primary)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
    )
}

@Composable
private fun PrivateVaultDialog(
    items: List<MediaItem>,
    onRestore: (MediaItem) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text("Private Vault", style = LumioTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
            ) {
                Text(
                    text = "Vaulted media is hidden from public library and search. You can unhide and restore media anytime.",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = LumioTheme.colors.outline,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Vault is empty",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = LumioTheme.colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = buildString {
                                        if (item.sizeBytes > 0) append(formatBytes(item.sizeBytes))
                                        if (item.isVideo) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Video")
                                        } else if (item.isAudio) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Audio")
                                        }
                                    }
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(onClick = { onRestore(item) }) {
                                    Text("Restore", color = LumioTheme.colors.primary, style = LumioTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LumioTheme.colors.primary)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
    )
}

@Composable
private fun StorageDetectiveDialog(
    audit: StorageAuditResult?,
    isAuditing: Boolean,
    onAudit: () -> Unit,
    onCleanGhosts: () -> Unit,
    onDeleteDuplicate: (MediaItem) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Storage Detective", style = LumioTheme.typography.titleLarge)
                if (!isAuditing) {
                    IconButton(onClick = onAudit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Re-scan",
                            tint = LumioTheme.colors.primary,
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
            ) {
                if (isAuditing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = LumioTheme.colors.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Scanning storage for duplicates & ghost files...",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                } else if (audit != null) {
                    // Summary Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LumioTheme.colors.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Reclaimable Storage: ${formatBytes(audit.reclaimableBytes)}",
                                style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${audit.ghostItems.size} zero-byte/missing ghost entries • ${audit.duplicateGroups.size} duplicate sets",
                                style = LumioTheme.typography.bodySmall,
                                color = LumioTheme.colors.onSurface,
                            )
                        }
                    }

                    if (audit.ghostItems.isEmpty() && audit.duplicateGroups.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Storage is healthy!\nNo duplicates or ghost entries detected.",
                                style = LumioTheme.typography.bodyMedium,
                                color = LumioTheme.colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Ghost items section
                            if (audit.ghostItems.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Ghost Files (${audit.ghostItems.size})",
                                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                        TextButton(onClick = onCleanGhosts) {
                                            Text("Clean All", color = LumioTheme.colors.error, style = LumioTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                items(audit.ghostItems.take(5), key = { "ghost_${it.id}" }) { ghost ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.4f))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ghost.title,
                                                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = LumioTheme.colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (ghost.sizeBytes <= 0) "0-byte file" else "File missing on disk",
                                                style = LumioTheme.typography.labelSmall,
                                                color = LumioTheme.colors.outline,
                                            )
                                        }
                                    }
                                }
                                if (audit.ghostItems.size > 5) {
                                    item {
                                        Text(
                                            text = "+${audit.ghostItems.size - 5} more ghost files",
                                            style = LumioTheme.typography.labelSmall,
                                            color = LumioTheme.colors.outline,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                }
                            }

                            // Duplicate groups section
                            if (audit.duplicateGroups.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Duplicate Sets (${audit.duplicateGroups.size})",
                                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = LumioTheme.colors.onSurface,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                items(audit.duplicateGroups) { group ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.5f))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Set of ${group.size} copies (${formatBytes(group.firstOrNull()?.sizeBytes ?: 0L)} each)",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = LumioTheme.colors.primary,
                                        )
                                        group.forEachIndexed { index, copyItem ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = copyItem.title,
                                                        style = LumioTheme.typography.bodySmall,
                                                        color = LumioTheme.colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = copyItem.path,
                                                        style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = LumioTheme.colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (index > 0) {
                                                    IconButton(
                                                        onClick = { onDeleteDuplicate(copyItem) },
                                                        modifier = Modifier.size(28.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete copy",
                                                            tint = LumioTheme.colors.error,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TextButton(onClick = onAudit) {
                            Text("Start Storage Audit", color = LumioTheme.colors.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LumioTheme.colors.primary)
            }
        },
        containerColor = LumioTheme.colors.surfaceContainer,
    )
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.1f KB", kb)
        else -> "$bytes B"
    }
}
