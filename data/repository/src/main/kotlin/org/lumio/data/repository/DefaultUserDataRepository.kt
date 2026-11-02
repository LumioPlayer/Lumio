package org.lumio.data.repository

import kotlinx.coroutines.flow.Flow
import org.lumio.data.datastore.LumioDataStore
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ScrubberStyle
import org.lumio.data.datastore.model.TimeDisplayMode
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultUserDataRepository @Inject constructor(
    private val dataStore: LumioDataStore,
) : UserDataRepository {

    override val userPreferences: Flow<UserPreferences> = dataStore.userPreferences
    override fun getCachedPreferences(): UserPreferences = dataStore.getCachedPreferences()

    override suspend fun setTheme(theme: ThemeConfig) {
        dataStore.setTheme(theme)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.setDynamicColor(enabled)
    }

    override suspend fun setPlaybackSpeed(speed: Float) {
        dataStore.setPlaybackSpeed(speed)
    }

    override suspend fun setDecoderPriority(priority: DecoderPriority) {
        dataStore.setDecoderPriority(priority)
    }

    override suspend fun setStrictDecoding(enabled: Boolean) {
        dataStore.setStrictDecoding(enabled)
    }

    override suspend fun setDebugOverlayEnabled(enabled: Boolean) {
        dataStore.setDebugOverlayEnabled(enabled)
    }

    override suspend fun setCrashReportingOptIn(enabled: Boolean) {
        dataStore.setCrashReportingOptIn(enabled)
    }

    override suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        dataStore.setDoubleTapSeekSeconds(seconds)
    }

    override suspend fun setEdgeGesturesEnabled(enabled: Boolean) {
        dataStore.setEdgeGesturesEnabled(enabled)
    }

    override suspend fun setBrightnessGestureEnabled(enabled: Boolean) {
        dataStore.setBrightnessGestureEnabled(enabled)
    }

    override suspend fun setVolumeGestureEnabled(enabled: Boolean) {
        dataStore.setVolumeGestureEnabled(enabled)
    }

    override suspend fun setSeekGestureEnabled(enabled: Boolean) {
        dataStore.setSeekGestureEnabled(enabled)
    }

    override suspend fun setSubtitleFontSize(sizeSp: Int) {
        dataStore.setSubtitleFontSize(sizeSp)
    }

    override suspend fun setSubtitlePreferences(subtitles: org.lumio.data.datastore.model.SubtitlePreferences) {
        dataStore.setSubtitlePreferences(subtitles)
    }

    override suspend fun setSubtitleEncoding(encoding: String) {
        dataStore.setSubtitleEncoding(encoding)
    }

    override suspend fun setVolumeBoostLimit(limit: Int) {
        dataStore.setVolumeBoostLimit(limit)
    }

    override suspend fun setDefaultAspectRatio(aspectRatio: String) {
        dataStore.setDefaultAspectRatio(aspectRatio)
    }

    override suspend fun setSleepTimerMinutes(minutes: Int) {
        dataStore.setSleepTimerMinutes(minutes)
    }

    override suspend fun setWatchHistoryEnabled(enabled: Boolean) {
        dataStore.setWatchHistoryEnabled(enabled)
    }

    override suspend fun setDefaultAudioDelayMs(delayMs: Long) {
        dataStore.setDefaultAudioDelayMs(delayMs)
    }

    override suspend fun setAudioNormalization(enabled: Boolean) {
        dataStore.setAudioNormalization(enabled)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.setOnboardingCompleted(completed)
    }

    override suspend fun setViewMode(viewMode: String) {
        dataStore.setViewMode(viewMode)
    }

    override suspend fun setVideoViewMode(viewMode: String) {
        dataStore.setVideoViewMode(viewMode)
    }

    override suspend fun setMusicViewMode(viewMode: String) {
        dataStore.setMusicViewMode(viewMode)
    }

    override suspend fun setFolderViewMode(viewMode: String) {
        dataStore.setFolderViewMode(viewMode)
    }

    override suspend fun setFoldersDisplayMode(mode: String) {
        dataStore.setFoldersDisplayMode(mode)
    }

    override suspend fun setSortOrder(order: String) {
        dataStore.setSortOrder(order)
    }

    override suspend fun updateProfile(username: String, avatarId: String, customAvatarUri: String?) {
        dataStore.updateProfile(username, avatarId, customAvatarUri)
    }

    override suspend fun setCoverImageUri(uri: String?) {
        dataStore.setCoverImageUri(uri)
    }

    override suspend fun setAvatarFrameId(frameId: String) {
        dataStore.setAvatarFrameId(frameId)
    }

    override suspend fun setCustomAccentColor(hex: String?) {
        dataStore.setCustomAccentColor(hex)
    }

    override suspend fun setCustomFolderColor(hex: String?) {
        dataStore.setCustomFolderColor(hex)
    }

    override suspend fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float) {
        dataStore.setCustomBackground(uri, gradientPreset, dimLevel)
    }

    override suspend fun setBackgroundDimLevel(dimLevel: Float) {
        dataStore.setBackgroundDimLevel(dimLevel)
    }

    override suspend fun setBackgroundBlurRadius(radius: Float) {
        dataStore.setBackgroundBlurRadius(radius)
    }

    override suspend fun setCardGlassmorphism(enabled: Boolean) {
        dataStore.setCardGlassmorphism(enabled)
    }

    override suspend fun setPureBlackOled(enabled: Boolean) {
        dataStore.setPureBlackOled(enabled)
    }

    override suspend fun setVibePreset(preset: String?) {
        dataStore.setThemePreset(preset)
    }

    override suspend fun setThemePreset(preset: String?) {
        dataStore.setThemePreset(preset)
    }

    override suspend fun setTimeDisplayMode(mode: TimeDisplayMode) {
        dataStore.setTimeDisplayMode(mode)
    }

    override suspend fun setPlayerDockActions(actions: List<String>) {
        dataStore.setPlayerDockActions(actions)
    }

    override suspend fun setScrubberStyle(style: ScrubberStyle) {
        dataStore.setScrubberStyle(style)
    }

    override suspend fun setShowTechnicalBadges(enabled: Boolean) {
        dataStore.setShowTechnicalBadges(enabled)
    }

    override suspend fun setSavedThemes(json: String) {
        dataStore.setSavedThemes(json)
    }

    override suspend fun applyThemePreset(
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
    ) {
        dataStore.applyThemePreset(
            presetId = presetId,
            theme = theme,
            pureBlackOled = pureBlackOled,
            accentHex = accentHex,
            folderHex = folderHex,
            bgUri = bgUri,
            gradientPreset = gradientPreset,
            dim = dim,
            blur = blur,
            glass = glass,
            scrubberStyle = scrubberStyle,
        )
    }

    override suspend fun addRecentStream(url: String) {
        dataStore.addRecentStream(url)
    }

    override suspend fun removeRecentStream(url: String) {
        dataStore.removeRecentStream(url)
    }
}
