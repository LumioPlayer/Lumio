package org.lumio.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.lumio.core.platform.util.findActivity
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.storage.StorageAuditResult
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.core.common.util.FileSizeFormatter
import org.lumio.feature.settings.dialog.PrivateVaultDialog
import org.lumio.feature.settings.dialog.SettingsDialog
import org.lumio.feature.settings.dialog.StorageDetectiveDialog
import org.lumio.feature.settings.dialog.TrashBinDialog
import java.util.Locale

@Composable
fun SettingsRoute(
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    onVaultClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val isRescanning by viewModel.isRescanning.collectAsStateWithLifecycle()
    val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val storageAudit by viewModel.storageAudit.collectAsStateWithLifecycle()
    val isAuditing by viewModel.isAuditing.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.actionFeedback.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    val deleteConsentLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            viewModel.onDuplicateConsentSuccess()
        } else {
            viewModel.onDuplicateConsentCancelled()
        }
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
            vaultItems = vaultItems,
            storageAudit = storageAudit,
            isAuditing = isAuditing,
            onVaultClick = onVaultClick,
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
            onEmptyTrash = viewModel::emptyTrash,
            onRestoreFromVault = viewModel::restoreFromVault,
            onAuditStorage = viewModel::auditStorage,
            onCleanGhosts = viewModel::cleanGhosts,
            onDeleteDuplicate = { item ->
                viewModel.deleteDuplicate(
                    context = context,
                    item = item,
                    onConsentRequired = { req -> deleteConsentLauncher.launch(req) }
                )
            },
            onBackClick = onBackClick,
            modifier = Modifier.padding(contentPadding),
        )
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    isRescanning: Boolean,
    trashItems: List<MediaItem> = emptyList(),
    vaultItems: List<MediaItem> = emptyList(),
    storageAudit: StorageAuditResult? = null,
    isAuditing: Boolean = false,
    onVaultClick: () -> Unit = {},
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
    onEmptyTrash: () -> Unit = {},
    onRestoreFromVault: (MediaItem) -> Unit = {},
    onAuditStorage: () -> Unit = {},
    onCleanGhosts: () -> Unit = {},
    onDeleteDuplicate: (MediaItem) -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    // Dialog state holder
    var activeDialog by remember { mutableStateOf<SettingsDialog?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val fragmentActivity = context.findActivity() as? androidx.fragment.app.FragmentActivity

    Column(modifier = modifier.fillMaxSize()) {
        LumioTopBar(
            title = "Settings",
            onBackClick = onBackClick,
        )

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
                    onClick = { activeDialog = SettingsDialog.Theme },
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
                    onClick = { activeDialog = SettingsDialog.Speed },
                )
                SettingsClickableItem(
                    title = "Default Aspect Ratio",
                    subtitle = prefs.video.defaultAspectRatio,
                    onClick = { activeDialog = SettingsDialog.AspectRatio },
                )
                SettingsClickableItem(
                    title = "Default Sleep Timer",
                    subtitle = "${prefs.playback.defaultSleepTimerMinutes} minutes",
                    onClick = { activeDialog = SettingsDialog.SleepTimer },
                )
            }

            item { HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f)) }

            // 3. Touch & Gestures Section
            item {
                SettingsSectionHeader(title = "Gestures & Controls")
                SettingsClickableItem(
                    title = "Double-tap to Seek Duration",
                    subtitle = "${prefs.gestures.doubleTapSeekSeconds} seconds",
                    onClick = { activeDialog = SettingsDialog.DoubleTap },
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
                    onClick = { activeDialog = SettingsDialog.VolumeBoost },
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
                    onClick = { activeDialog = SettingsDialog.SubtitleSize },
                )
                SettingsClickableItem(
                    title = "Subtitle Character Encoding",
                    subtitle = prefs.subtitles.defaultEncoding,
                    onClick = { activeDialog = SettingsDialog.SubtitleEncoding },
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
                            val space = FileSizeFormatter.formatBytes(storageAudit.reclaimableBytes)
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
                        activeDialog = SettingsDialog.StorageDetective
                    },
                )
                SettingsClickableItem(
                    title = "Trash Bin (7-Day Safety Net)",
                    subtitle = if (trashItems.isEmpty()) "Empty • Deleted items stay safe for 7 days"
                    else "${trashItems.size} item(s) pending auto-purge",
                    onClick = { activeDialog = SettingsDialog.Trash },
                )
                SettingsClickableItem(
                    title = "Private Vault",
                    subtitle = if (vaultItems.isEmpty()) "Empty • Hidden media storage"
                    else "${vaultItems.size} hidden item(s) • Protected",
                    onClick = onVaultClick,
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
                    onClick = { activeDialog = SettingsDialog.ViewMode },
                )
                SettingsClickableItem(
                    title = "Clear Watch History",
                    subtitle = "Erase all saved positions and timeline history",
                    onClick = { activeDialog = SettingsDialog.ClearHistoryConfirm },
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
                    onClick = { activeDialog = SettingsDialog.DecoderPriority },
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
                    onClick = { activeDialog = SettingsDialog.Telemetry },
                )
                SettingsClickableItem(
                    title = "Open Source Licenses",
                    subtitle = "Media3, Compose, Coil, Room, Kotlin Coroutines",
                    onClick = { activeDialog = SettingsDialog.Licenses },
                )
                SettingsClickableItem(
                    title = "About Lumio",
                    subtitle = "Version 1.0.0 (Production Build)",
                    onClick = { activeDialog = SettingsDialog.About },
                )
                Spacer(modifier = Modifier.height(168.dp))
            }
        }
    }

    // Modal Dialogs
    when (activeDialog) {
        SettingsDialog.Theme -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.Speed -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.AspectRatio -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.SleepTimer -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.DoubleTap -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.SubtitleSize -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.SubtitleEncoding -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.VolumeBoost -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.DecoderPriority -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.ViewMode -> {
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
                    activeDialog = null
                },
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.ClearHistoryConfirm -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text("Clear Watch History?") },
                text = { Text("This will permanently remove all saved playback positions and media watch records from your local database.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearWatchHistory()
                            activeDialog = null
                        },
                    ) {
                        Text("Clear", color = LumioTheme.colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Cancel", color = LumioTheme.colors.onSurfaceVariant)
                    }
                },
                containerColor = LumioTheme.colors.surfaceContainer,
            )
        }
        SettingsDialog.Trash -> {
            TrashBinDialog(
                items = trashItems,
                onRestore = onRestoreFromTrash,
                onEmptyTrash = onEmptyTrash,
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.Vault -> {
            PrivateVaultDialog(
                items = vaultItems,
                onRestore = onRestoreFromVault,
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.StorageDetective -> {
            StorageDetectiveDialog(
                audit = storageAudit,
                isAuditing = isAuditing,
                onAudit = onAuditStorage,
                onCleanGhosts = onCleanGhosts,
                onDeleteDuplicate = onDeleteDuplicate,
                onDismiss = { activeDialog = null },
            )
        }
        SettingsDialog.Telemetry -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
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
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Got It", color = LumioTheme.colors.primary)
                    }
                },
                containerColor = LumioTheme.colors.surfaceContainer,
            )
        }
        SettingsDialog.Licenses -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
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
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Close", color = LumioTheme.colors.primary)
                    }
                },
                containerColor = LumioTheme.colors.surfaceContainer,
            )
        }
        SettingsDialog.About -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                icon = {
                    LumioLogo(size = 56.dp)
                },
                title = { Text("About Lumio") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Lumio Media Player", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Version 1.0.0", style = LumioTheme.typography.bodyMedium, color = LumioTheme.colors.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "A modern, open, and offline media player designed for high-fidelity audio and cinematic video playback.",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "No ads. No tracking. Pure local playback.",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text("Close", color = LumioTheme.colors.primary)
                    }
                },
                containerColor = LumioTheme.colors.surfaceContainer,
            )
        }
        null -> {}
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
        text = title.uppercase(),
        style = LumioTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp,
        ),
        color = LumioTheme.colors.primary,
        modifier = Modifier.padding(top = LumioTheme.spacing.space12, bottom = LumioTheme.spacing.space4),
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
        } else {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(14.dp),
            )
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
