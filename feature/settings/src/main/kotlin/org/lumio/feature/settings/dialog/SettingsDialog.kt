package org.lumio.feature.settings.dialog

sealed interface SettingsDialog {
    data object Theme : SettingsDialog
    data object Speed : SettingsDialog
    data object AspectRatio : SettingsDialog
    data object SleepTimer : SettingsDialog
    data object DoubleTap : SettingsDialog
    data object SubtitleSize : SettingsDialog
    data object SubtitleEncoding : SettingsDialog
    data object VolumeBoost : SettingsDialog
    data object DecoderPriority : SettingsDialog
    data object ViewMode : SettingsDialog
    data object ClearHistoryConfirm : SettingsDialog
    data object Trash : SettingsDialog
    data object Vault : SettingsDialog
    data object StorageDetective : SettingsDialog
    data object Telemetry : SettingsDialog
    data object Licenses : SettingsDialog
    data object About : SettingsDialog
}
