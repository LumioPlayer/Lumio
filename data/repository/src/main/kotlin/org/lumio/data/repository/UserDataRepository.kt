package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ScrubberStyle
import org.lumio.data.datastore.model.TimeDisplayMode
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences

interface UserDataRepository {
    val userPreferences: Flow<UserPreferences>
    fun getCachedPreferences(): UserPreferences = UserPreferences()
    suspend fun setTheme(theme: ThemeConfig)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setPlaybackSpeed(speed: Float)
    suspend fun setDecoderPriority(priority: DecoderPriority)
    suspend fun setStrictDecoding(enabled: Boolean)
    suspend fun setDebugOverlayEnabled(enabled: Boolean)
    suspend fun setCrashReportingOptIn(enabled: Boolean)
    suspend fun setDoubleTapSeekSeconds(seconds: Int)
    suspend fun setEdgeGesturesEnabled(enabled: Boolean)
    suspend fun setBrightnessGestureEnabled(enabled: Boolean)
    suspend fun setVolumeGestureEnabled(enabled: Boolean)
    suspend fun setSeekGestureEnabled(enabled: Boolean)
    suspend fun setSubtitleFontSize(sizeSp: Int)
    suspend fun setSubtitlePreferences(subtitles: org.lumio.data.datastore.model.SubtitlePreferences)
    suspend fun setSubtitleEncoding(encoding: String)
    suspend fun setVolumeBoostLimit(limit: Int)
    suspend fun setDefaultAspectRatio(aspectRatio: String)
    suspend fun setSleepTimerMinutes(minutes: Int)
    suspend fun setWatchHistoryEnabled(enabled: Boolean)
    suspend fun setDefaultAudioDelayMs(delayMs: Long)
    suspend fun setAudioNormalization(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setViewMode(viewMode: String)
    suspend fun setVideoViewMode(viewMode: String) { setViewMode(viewMode) }
    suspend fun setMusicViewMode(viewMode: String) { setViewMode(viewMode) }
    suspend fun setFolderViewMode(viewMode: String) { setViewMode(viewMode) }
    suspend fun setFoldersDisplayMode(mode: String)
    suspend fun setSortOrder(order: String)
    suspend fun updateProfile(username: String, avatarId: String, customAvatarUri: String? = null)
    suspend fun setCoverImageUri(uri: String?)
    suspend fun setAvatarFrameId(frameId: String)
    suspend fun setCustomAccentColor(hex: String?)
    suspend fun setCustomFolderColor(hex: String?)
    suspend fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float)
    suspend fun setBackgroundDimLevel(dimLevel: Float)
    suspend fun setBackgroundBlurRadius(radius: Float)
    suspend fun setCardGlassmorphism(enabled: Boolean)
    suspend fun setPureBlackOled(enabled: Boolean)
    suspend fun setVibePreset(preset: String?)
    suspend fun setThemePreset(preset: String?)
    suspend fun setTimeDisplayMode(mode: TimeDisplayMode)
    suspend fun setPlayerDockActions(actions: List<String>)
    suspend fun setScrubberStyle(style: ScrubberStyle)
    suspend fun setShowTechnicalBadges(enabled: Boolean)
    suspend fun setSavedThemes(json: String)
    suspend fun applyThemePreset(
        presetId: String,
        theme: ThemeConfig,
        pureBlackOled: Boolean,
        accentHex: String?,
        folderHex: String?,
        bgUri: String?,
        gradientPreset: String?,
        dim: Float,
        blur: Float,
        glass: Boolean,
        scrubberStyle: ScrubberStyle,
    )
    suspend fun applyVibe(
        presetId: String,
        theme: ThemeConfig,
        pureBlackOled: Boolean,
        accentHex: String?,
        folderHex: String?,
        bgUri: String?,
        gradientPreset: String?,
        dim: Float,
        blur: Float,
        glass: Boolean,
        scrubberStyle: ScrubberStyle,
    ) = applyThemePreset(
        presetId, theme, pureBlackOled, accentHex, folderHex, bgUri, gradientPreset, dim, blur, glass, scrubberStyle
    )
    suspend fun addRecentStream(url: String)
    suspend fun removeRecentStream(url: String)
}
