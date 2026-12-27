package org.lumio.data.datastore.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeConfig {
    SYSTEM,
    DARK,
    LIGHT,
}

typealias DecoderPriority = org.lumio.core.model.playback.DecoderPriority
typealias ScrubberStyle = org.lumio.core.model.appearance.ScrubberStyle
typealias TimeDisplayMode = org.lumio.core.model.appearance.TimeDisplayMode


@Serializable
data class PlaybackPreferences(
    val defaultSpeed: Float = 1.0f,
    val resumeMinPercent: Float = 5.0f,
    val resumeMaxPercent: Float = 95.0f,
    val defaultSleepTimerMinutes: Int = 30,
)

@Serializable
data class VideoPreferences(
    val defaultAspectRatio: String = "Fit",
    val defaultRotationMode: String = "Sensor",
    val hdrHandlingEnabled: Boolean = true,
)

@Serializable
data class AudioPreferences(
    val volumeBoostLimit: Int = 200,
    val defaultAudioDelayMs: Long = 0L,
    val normalizationEnabled: Boolean = false,
    val equalizerEnabled: Boolean = false,
)

@Serializable
data class SubtitlePreferences(
    val fontSizeSp: Int = 18,
    val fontColorHex: String = "#FFFFFF",
    val backgroundColorHex: String = "#00000000",
    val outlineEnabled: Boolean = true,
    val defaultEncoding: String = "UTF-8",
    val autoSelectLanguage: String = "eng",
    val scale: Float = 1.0f,
    val opacity: Float = 1.0f,
    val edgeType: String = "Outline",
    val backgroundType: String = "None",
    val horizontalAlignment: String = "Center",
    val verticalPlacement: String = "Bottom",
    val verticalOffsetPercent: Int = 0,
)

@Serializable
data class GesturePreferences(
    val brightnessGestureEnabled: Boolean = true,
    val volumeGestureEnabled: Boolean = true,
    val seekGestureEnabled: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val longPressSpeedHoldEnabled: Boolean = true,
)

@Serializable
data class AppearancePreferences(
    val theme: ThemeConfig = ThemeConfig.SYSTEM,
    val dynamicColor: Boolean = false,
    val customAccentColorHex: String? = null,
    val customFolderColorHex: String? = null,
    val customBackgroundUri: String? = null,
    val backgroundGradientPreset: String? = null,
    val backgroundDimLevel: Float = 0.80f,
    val backgroundBlurRadius: Float = 0f,
    val cardGlassmorphism: Boolean = false,
    val pureBlackOled: Boolean = false,
    val vibePreset: String? = null,
    val themePreset: String? = null,
    val playerDockActions: List<String> = listOf("SUBTITLES", "AUDIO_TRACK", "SPEED", "AB_LOOP", "LOCK"),
    val timeDisplayMode: TimeDisplayMode = TimeDisplayMode.ELAPSED_TOTAL,
    val scrubberStyle: ScrubberStyle = ScrubberStyle.CAPSULE,
    val showTechnicalBadges: Boolean = true,
    val savedThemesJson: String = "",
)

@Serializable
data class PrivacyPreferences(
    val crashReportingOptIn: Boolean = false,
    val watchHistoryEnabled: Boolean = true,
)

@Serializable
data class AdvancedPreferences(
    val decoderPriority: DecoderPriority = DecoderPriority.Default,
    /** When true, a failing requested decoder stage is reported instead of falling back. */
    val strictDecoding: Boolean = false,
    val debugOverlayEnabled: Boolean = false,
    val droppedFrameLogging: Boolean = false,
)

@Serializable
data class LibraryPreferences(
    val viewMode: String = "GRID",
    val videoViewMode: String = "GRID",
    val musicViewMode: String = "DETAILED",
    val folderViewMode: String = "GRID",
    val foldersDisplayMode: String = "MEDIA_FOLDERS",
    val sortOrder: String = "NAME_ASC",
)

@Serializable
data class ProfilePreferences(
    val username: String = "Lumio User",
    val avatarId: String = "avatar_1",
    val customAvatarUri: String? = null,
    val coverImageUri: String? = null,
    val avatarFrameId: String = "none",
    val recentStreams: List<String> = emptyList(),
)

@Serializable
data class UserPreferences(
    val playback: PlaybackPreferences = PlaybackPreferences(),
    val video: VideoPreferences = VideoPreferences(),
    val audio: AudioPreferences = AudioPreferences(),
    val subtitles: SubtitlePreferences = SubtitlePreferences(),
    val gestures: GesturePreferences = GesturePreferences(),
    val appearance: AppearancePreferences = AppearancePreferences(),
    val privacy: PrivacyPreferences = PrivacyPreferences(),
    val advanced: AdvancedPreferences = AdvancedPreferences(),
    val library: LibraryPreferences = LibraryPreferences(),
    val profile: ProfilePreferences = ProfilePreferences(),
    val isOnboardingCompleted: Boolean = false,
)
