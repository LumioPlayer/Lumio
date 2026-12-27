package org.lumio.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.lumio.data.datastore.model.AdvancedPreferences
import org.lumio.data.datastore.model.AppearancePreferences
import org.lumio.data.datastore.model.AudioPreferences
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.GesturePreferences
import org.lumio.data.datastore.model.LibraryPreferences
import org.lumio.data.datastore.model.PlaybackPreferences
import org.lumio.data.datastore.model.TimeDisplayMode
import org.lumio.data.datastore.model.PrivacyPreferences
import org.lumio.data.datastore.model.ProfilePreferences
import org.lumio.data.datastore.model.ScrubberStyle
import org.lumio.data.datastore.model.SubtitlePreferences
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.datastore.model.VideoPreferences
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lumio_user_preferences")

@Singleton
class LumioDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME = stringPreferencesKey("appearance_theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("appearance_dynamic_color")
        val DEFAULT_SPEED = floatPreferencesKey("playback_default_speed")
        val SLEEP_TIMER_MINUTES = intPreferencesKey("playback_sleep_timer_minutes")
        val RESUME_MIN_PERCENT = floatPreferencesKey("playback_resume_min_percent")
        val RESUME_MAX_PERCENT = floatPreferencesKey("playback_resume_max_percent")
        val ASPECT_RATIO = stringPreferencesKey("video_aspect_ratio")
        val ROTATION_MODE = stringPreferencesKey("video_rotation_mode")
        val VOLUME_BOOST_LIMIT = intPreferencesKey("audio_volume_boost_limit")
        val DEFAULT_AUDIO_DELAY = longPreferencesKey("audio_default_delay")
        val SUBTITLE_FONT_SIZE = intPreferencesKey("subtitle_font_size")
        val SUBTITLE_SCALE = floatPreferencesKey("subtitle_scale")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_OPACITY = floatPreferencesKey("subtitle_opacity")
        val SUBTITLE_EDGE_TYPE = stringPreferencesKey("subtitle_edge_type")
        val SUBTITLE_BACKGROUND_TYPE = stringPreferencesKey("subtitle_background_type")
        val SUBTITLE_HORIZONTAL_ALIGNMENT = stringPreferencesKey("subtitle_horizontal_alignment")
        val SUBTITLE_VERTICAL_PLACEMENT = stringPreferencesKey("subtitle_vertical_placement")
        val SUBTITLE_VERTICAL_OFFSET = intPreferencesKey("subtitle_vertical_offset")
        val SUBTITLE_ENCODING = stringPreferencesKey("subtitle_encoding")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gesture_brightness")
        val GESTURE_VOLUME = booleanPreferencesKey("gesture_volume")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GESTURE_SEEK = booleanPreferencesKey("gesture_seek")
        val GESTURE_DOUBLE_TAP_SECONDS = intPreferencesKey("gesture_double_tap_seconds")
        val DECODER_PRIORITY = stringPreferencesKey("advanced_decoder_priority")
        val STRICT_DECODING = booleanPreferencesKey("advanced_strict_decoding")
        val DEBUG_OVERLAY = booleanPreferencesKey("advanced_debug_overlay")
        val CRASH_REPORTING_OPT_IN = booleanPreferencesKey("privacy_crash_reporting")
        val AUDIO_NORMALIZATION = booleanPreferencesKey("audio_normalization")
        val WATCH_HISTORY_ENABLED = booleanPreferencesKey("privacy_watch_history")
        val VIEW_MODE = stringPreferencesKey("library_view_mode")
        val VIDEO_VIEW_MODE = stringPreferencesKey("library_video_view_mode")
        val MUSIC_VIEW_MODE = stringPreferencesKey("library_music_view_mode")
        val FOLDER_VIEW_MODE = stringPreferencesKey("library_folder_view_mode")
        val FOLDERS_DISPLAY_MODE = stringPreferencesKey("library_folders_display_mode")
        val SORT_ORDER = stringPreferencesKey("library_sort_order")
        val PROFILE_USERNAME = stringPreferencesKey("profile_username")
        val PROFILE_AVATAR_ID = stringPreferencesKey("profile_avatar_id")
        val PROFILE_CUSTOM_AVATAR_URI = stringPreferencesKey("profile_custom_avatar_uri")
        val CUSTOM_ACCENT_COLOR = stringPreferencesKey("custom_accent_color")
        val CUSTOM_FOLDER_COLOR = stringPreferencesKey("custom_folder_color")
        val CUSTOM_BACKGROUND_URI = stringPreferencesKey("custom_background_uri")
        val BACKGROUND_GRADIENT_PRESET = stringPreferencesKey("background_gradient_preset")
        val BACKGROUND_DIM_LEVEL = floatPreferencesKey("background_dim_level")
        val BACKGROUND_BLUR_RADIUS = floatPreferencesKey("background_blur_radius")
        val CARD_GLASSMORPHISM = booleanPreferencesKey("card_glassmorphism")
        val PURE_BLACK_OLED = booleanPreferencesKey("pure_black_oled")
        val VIBE_PRESET = stringPreferencesKey("appearance_vibe_preset")
        val THEME_PRESET = stringPreferencesKey("appearance_theme_preset")
        val TIME_DISPLAY_MODE = stringPreferencesKey("appearance_time_display_mode")
        val PLAYER_DOCK_ACTIONS = stringPreferencesKey("appearance_player_dock_actions")
        val SCRUBBER_STYLE = stringPreferencesKey("appearance_scrubber_style")
        val SHOW_TECHNICAL_BADGES = booleanPreferencesKey("appearance_show_technical_badges")
        val SAVED_THEMES = stringPreferencesKey("appearance_saved_themes")
        val RECENT_STREAMS = stringSetPreferencesKey("profile_recent_streams")
        val PROFILE_COVER_IMAGE_URI = stringPreferencesKey("profile_cover_image_uri")
        val PROFILE_AVATAR_FRAME_ID = stringPreferencesKey("profile_avatar_frame_id")
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences {
        val legacyViewMode = prefs[Keys.VIEW_MODE] ?: "GRID"
        return UserPreferences(
            appearance = AppearancePreferences(
                theme = prefs[Keys.THEME]?.let { runCatching { ThemeConfig.valueOf(it) }.getOrNull() } ?: ThemeConfig.DARK,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                customAccentColorHex = prefs[Keys.CUSTOM_ACCENT_COLOR],
                customFolderColorHex = prefs[Keys.CUSTOM_FOLDER_COLOR],
                customBackgroundUri = prefs[Keys.CUSTOM_BACKGROUND_URI],
                backgroundGradientPreset = prefs[Keys.BACKGROUND_GRADIENT_PRESET],
                backgroundDimLevel = prefs[Keys.BACKGROUND_DIM_LEVEL] ?: 0.80f,
                backgroundBlurRadius = prefs[Keys.BACKGROUND_BLUR_RADIUS] ?: 0f,
                cardGlassmorphism = prefs[Keys.CARD_GLASSMORPHISM] ?: false,
                pureBlackOled = prefs[Keys.PURE_BLACK_OLED] ?: false,
                vibePreset = prefs[Keys.VIBE_PRESET],
                themePreset = prefs[Keys.THEME_PRESET] ?: prefs[Keys.VIBE_PRESET],
                playerDockActions = prefs[Keys.PLAYER_DOCK_ACTIONS]?.split(",")?.filter { it.isNotBlank() } ?: listOf("SUBTITLES", "AUDIO_TRACK", "SPEED", "AB_LOOP", "LOCK"),
                timeDisplayMode = prefs[Keys.TIME_DISPLAY_MODE]?.let { runCatching { TimeDisplayMode.valueOf(it) }.getOrNull() } ?: TimeDisplayMode.ELAPSED_TOTAL,
                scrubberStyle = prefs[Keys.SCRUBBER_STYLE]?.let { runCatching { ScrubberStyle.valueOf(it) }.getOrNull() } ?: ScrubberStyle.CAPSULE,
                showTechnicalBadges = prefs[Keys.SHOW_TECHNICAL_BADGES] ?: true,
                savedThemesJson = prefs[Keys.SAVED_THEMES] ?: "",
            ),
            playback = PlaybackPreferences(
                defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
                defaultSleepTimerMinutes = prefs[Keys.SLEEP_TIMER_MINUTES] ?: 30,
                resumeMinPercent = prefs[Keys.RESUME_MIN_PERCENT] ?: 5.0f,
                resumeMaxPercent = prefs[Keys.RESUME_MAX_PERCENT] ?: 95.0f,
            ),
            video = VideoPreferences(
                defaultAspectRatio = prefs[Keys.ASPECT_RATIO] ?: "Fit",
                defaultRotationMode = prefs[Keys.ROTATION_MODE] ?: "Sensor",
            ),
            audio = AudioPreferences(
                volumeBoostLimit = prefs[Keys.VOLUME_BOOST_LIMIT] ?: 200,
                defaultAudioDelayMs = prefs[Keys.DEFAULT_AUDIO_DELAY] ?: 0L,
                normalizationEnabled = prefs[Keys.AUDIO_NORMALIZATION] ?: false,
            ),
            subtitles = SubtitlePreferences(
                fontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18,
                scale = prefs[Keys.SUBTITLE_SCALE] ?: 1.0f,
                fontColorHex = prefs[Keys.SUBTITLE_COLOR] ?: "#FFFFFF",
                opacity = prefs[Keys.SUBTITLE_OPACITY] ?: 1.0f,
                edgeType = prefs[Keys.SUBTITLE_EDGE_TYPE] ?: "Outline",
                backgroundType = prefs[Keys.SUBTITLE_BACKGROUND_TYPE] ?: "None",
                horizontalAlignment = prefs[Keys.SUBTITLE_HORIZONTAL_ALIGNMENT] ?: "Center",
                verticalPlacement = prefs[Keys.SUBTITLE_VERTICAL_PLACEMENT] ?: "Bottom",
                verticalOffsetPercent = prefs[Keys.SUBTITLE_VERTICAL_OFFSET] ?: 0,
                defaultEncoding = prefs[Keys.SUBTITLE_ENCODING] ?: "UTF-8",
            ),
            gestures = GesturePreferences(
                brightnessGestureEnabled = prefs[Keys.GESTURE_BRIGHTNESS] ?: true,
                volumeGestureEnabled = prefs[Keys.GESTURE_VOLUME] ?: true,
                seekGestureEnabled = prefs[Keys.GESTURE_SEEK] ?: true,
                doubleTapSeekSeconds = prefs[Keys.GESTURE_DOUBLE_TAP_SECONDS] ?: 10,
            ),
            privacy = PrivacyPreferences(
                crashReportingOptIn = prefs[Keys.CRASH_REPORTING_OPT_IN] ?: false,
                watchHistoryEnabled = prefs[Keys.WATCH_HISTORY_ENABLED] ?: true,
            ),
            advanced = AdvancedPreferences(
                decoderPriority = DecoderPriority.fromPersisted(prefs[Keys.DECODER_PRIORITY]),
                strictDecoding = prefs[Keys.STRICT_DECODING] ?: false,
                debugOverlayEnabled = prefs[Keys.DEBUG_OVERLAY] ?: false,
            ),
            library = LibraryPreferences(
                viewMode = legacyViewMode,
                videoViewMode = prefs[Keys.VIDEO_VIEW_MODE] ?: legacyViewMode,
                musicViewMode = prefs[Keys.MUSIC_VIEW_MODE] ?: "DETAILED",
                folderViewMode = prefs[Keys.FOLDER_VIEW_MODE] ?: legacyViewMode,
                foldersDisplayMode = prefs[Keys.FOLDERS_DISPLAY_MODE] ?: "MEDIA_FOLDERS",
                sortOrder = prefs[Keys.SORT_ORDER] ?: "NAME_ASC",
            ),
            profile = ProfilePreferences(
                username = prefs[Keys.PROFILE_USERNAME] ?: "Lumio User",
                avatarId = prefs[Keys.PROFILE_AVATAR_ID] ?: "avatar_1",
                customAvatarUri = prefs[Keys.PROFILE_CUSTOM_AVATAR_URI],
                coverImageUri = prefs[Keys.PROFILE_COVER_IMAGE_URI],
                avatarFrameId = prefs[Keys.PROFILE_AVATAR_FRAME_ID] ?: "none",
                recentStreams = prefs[Keys.RECENT_STREAMS]?.toList() ?: emptyList(),
            ),
            isOnboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    @Volatile
    private var cachedPreferences: UserPreferences = UserPreferences()

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val mapped = mapPreferences(prefs)
        cachedPreferences = mapped
        mapped
    }

    fun getCachedPreferences(): UserPreferences = cachedPreferences

    suspend fun setViewMode(viewMode: String) {
        context.dataStore.edit {
            it[Keys.VIEW_MODE] = viewMode
            it[Keys.VIDEO_VIEW_MODE] = viewMode
        }
    }

    suspend fun setVideoViewMode(viewMode: String) {
        context.dataStore.edit { it[Keys.VIDEO_VIEW_MODE] = viewMode }
    }

    suspend fun setMusicViewMode(viewMode: String) {
        context.dataStore.edit { it[Keys.MUSIC_VIEW_MODE] = viewMode }
    }

    suspend fun setFolderViewMode(viewMode: String) {
        context.dataStore.edit { it[Keys.FOLDER_VIEW_MODE] = viewMode }
    }

    suspend fun setFoldersDisplayMode(mode: String) {
        context.dataStore.edit { it[Keys.FOLDERS_DISPLAY_MODE] = mode }
    }

    suspend fun setSortOrder(order: String) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setTheme(theme: ThemeConfig) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setDefaultAspectRatio(aspectRatio: String) {
        context.dataStore.edit { it[Keys.ASPECT_RATIO] = aspectRatio }
    }

    suspend fun setSleepTimerMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.SLEEP_TIMER_MINUTES] = minutes }
    }

    suspend fun setDecoderPriority(priority: DecoderPriority) {
        context.dataStore.edit { it[Keys.DECODER_PRIORITY] = priority.name }
    }

    suspend fun setStrictDecoding(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_DECODING] = enabled }
    }

    suspend fun setDebugOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEBUG_OVERLAY] = enabled }
    }

    suspend fun setCrashReportingOptIn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CRASH_REPORTING_OPT_IN] = enabled }
    }

    suspend fun setWatchHistoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WATCH_HISTORY_ENABLED] = enabled }
    }

    suspend fun setDoubleTapSeekSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.GESTURE_DOUBLE_TAP_SECONDS] = seconds }
    }

    suspend fun setBrightnessGestureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GESTURE_BRIGHTNESS] = enabled }
    }

    suspend fun setVolumeGestureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GESTURE_VOLUME] = enabled }
    }

    suspend fun setSeekGestureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GESTURE_SEEK] = enabled }
    }

    suspend fun setEdgeGesturesEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.GESTURE_BRIGHTNESS] = enabled
            it[Keys.GESTURE_VOLUME] = enabled
        }
    }

    suspend fun setSubtitlePreferences(subtitles: SubtitlePreferences) {
        context.dataStore.edit {
            it[Keys.SUBTITLE_FONT_SIZE] = subtitles.fontSizeSp
            it[Keys.SUBTITLE_SCALE] = subtitles.scale
            it[Keys.SUBTITLE_COLOR] = subtitles.fontColorHex
            it[Keys.SUBTITLE_OPACITY] = subtitles.opacity
            it[Keys.SUBTITLE_EDGE_TYPE] = subtitles.edgeType
            it[Keys.SUBTITLE_BACKGROUND_TYPE] = subtitles.backgroundType
            it[Keys.SUBTITLE_HORIZONTAL_ALIGNMENT] = subtitles.horizontalAlignment
            it[Keys.SUBTITLE_VERTICAL_PLACEMENT] = subtitles.verticalPlacement
            it[Keys.SUBTITLE_VERTICAL_OFFSET] = subtitles.verticalOffsetPercent
            it[Keys.SUBTITLE_ENCODING] = subtitles.defaultEncoding
        }
    }

    suspend fun setSubtitleFontSize(sizeSp: Int) {
        context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = sizeSp }
    }

    suspend fun setSubtitleEncoding(encoding: String) {
        context.dataStore.edit { it[Keys.SUBTITLE_ENCODING] = encoding }
    }

    suspend fun setVolumeBoostLimit(limit: Int) {
        context.dataStore.edit { it[Keys.VOLUME_BOOST_LIMIT] = limit }
    }

    suspend fun setDefaultAudioDelayMs(delayMs: Long) {
        context.dataStore.edit { it[Keys.DEFAULT_AUDIO_DELAY] = delayMs }
    }

    suspend fun setAudioNormalization(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUDIO_NORMALIZATION] = enabled }
    }

    suspend fun updateProfile(username: String, avatarId: String, customAvatarUri: String? = null) {
        context.dataStore.edit {
            it[Keys.PROFILE_USERNAME] = username
            it[Keys.PROFILE_AVATAR_ID] = avatarId
            if (customAvatarUri != null) {
                it[Keys.PROFILE_CUSTOM_AVATAR_URI] = customAvatarUri
            } else {
                it.remove(Keys.PROFILE_CUSTOM_AVATAR_URI)
            }
        }
    }

    suspend fun setCoverImageUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[Keys.PROFILE_COVER_IMAGE_URI] = uri
            else it.remove(Keys.PROFILE_COVER_IMAGE_URI)
        }
    }

    suspend fun setAvatarFrameId(frameId: String) {
        context.dataStore.edit {
            it[Keys.PROFILE_AVATAR_FRAME_ID] = frameId
        }
    }

    suspend fun setCustomAccentColor(hex: String?) {
        context.dataStore.edit {
            if (hex != null) it[Keys.CUSTOM_ACCENT_COLOR] = hex
            else it.remove(Keys.CUSTOM_ACCENT_COLOR)
        }
    }

    suspend fun setCustomFolderColor(hex: String?) {
        context.dataStore.edit {
            if (hex != null) it[Keys.CUSTOM_FOLDER_COLOR] = hex
            else it.remove(Keys.CUSTOM_FOLDER_COLOR)
        }
    }

    suspend fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float) {
        context.dataStore.edit {
            if (uri != null) it[Keys.CUSTOM_BACKGROUND_URI] = uri
            else it.remove(Keys.CUSTOM_BACKGROUND_URI)

            if (gradientPreset != null) it[Keys.BACKGROUND_GRADIENT_PRESET] = gradientPreset
            else it.remove(Keys.BACKGROUND_GRADIENT_PRESET)

            it[Keys.BACKGROUND_DIM_LEVEL] = dimLevel
        }
    }

    suspend fun setBackgroundDimLevel(dimLevel: Float) {
        context.dataStore.edit { it[Keys.BACKGROUND_DIM_LEVEL] = dimLevel }
    }

    suspend fun setBackgroundBlurRadius(radius: Float) {
        context.dataStore.edit { it[Keys.BACKGROUND_BLUR_RADIUS] = radius }
    }

    suspend fun setCardGlassmorphism(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CARD_GLASSMORPHISM] = enabled }
    }

    suspend fun setPureBlackOled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PURE_BLACK_OLED] = enabled }
    }

    suspend fun setVibePreset(preset: String?) {
        setThemePreset(preset)
    }

    suspend fun setThemePreset(preset: String?) {
        context.dataStore.edit {
            if (preset != null) {
                it[Keys.THEME_PRESET] = preset
                it[Keys.VIBE_PRESET] = preset
            } else {
                it.remove(Keys.THEME_PRESET)
                it.remove(Keys.VIBE_PRESET)
            }
        }
    }

    suspend fun setTimeDisplayMode(mode: TimeDisplayMode) {
        context.dataStore.edit { it[Keys.TIME_DISPLAY_MODE] = mode.name }
    }

    suspend fun setPlayerDockActions(actions: List<String>) {
        context.dataStore.edit { it[Keys.PLAYER_DOCK_ACTIONS] = actions.joinToString(",") }
    }

    suspend fun setScrubberStyle(style: ScrubberStyle) {
        context.dataStore.edit { it[Keys.SCRUBBER_STYLE] = style.name }
    }

    suspend fun setShowTechnicalBadges(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TECHNICAL_BADGES] = enabled }
    }

    suspend fun setSavedThemes(json: String) {
        context.dataStore.edit { it[Keys.SAVED_THEMES] = json }
    }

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
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET] = presetId
            prefs[Keys.VIBE_PRESET] = presetId
            prefs[Keys.THEME] = theme.name
            prefs[Keys.PURE_BLACK_OLED] = pureBlackOled

            if (accentHex != null) prefs[Keys.CUSTOM_ACCENT_COLOR] = accentHex
            else prefs.remove(Keys.CUSTOM_ACCENT_COLOR)

            if (folderHex != null) prefs[Keys.CUSTOM_FOLDER_COLOR] = folderHex
            else prefs.remove(Keys.CUSTOM_FOLDER_COLOR)

            if (bgUri != null) prefs[Keys.CUSTOM_BACKGROUND_URI] = bgUri
            else prefs.remove(Keys.CUSTOM_BACKGROUND_URI)

            if (gradientPreset != null) prefs[Keys.BACKGROUND_GRADIENT_PRESET] = gradientPreset
            else prefs.remove(Keys.BACKGROUND_GRADIENT_PRESET)

            prefs[Keys.BACKGROUND_DIM_LEVEL] = dim
            prefs[Keys.BACKGROUND_BLUR_RADIUS] = blur
            prefs[Keys.CARD_GLASSMORPHISM] = glass
            prefs[Keys.SCRUBBER_STYLE] = scrubberStyle.name
        }
    }

    suspend fun addRecentStream(url: String) {
        val trimmed = url.trim()
        if (trimmed.isNotBlank()) {
            context.dataStore.edit { prefs ->
                val current = prefs[Keys.RECENT_STREAMS] ?: emptySet()
                prefs[Keys.RECENT_STREAMS] = (listOf(trimmed) + (current - trimmed)).take(15).toSet()
            }
        }
    }

    suspend fun removeRecentStream(url: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_STREAMS] ?: emptySet()
            prefs[Keys.RECENT_STREAMS] = current - url.trim()
        }
    }
}
