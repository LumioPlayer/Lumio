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
import org.lumio.data.datastore.model.PrivacyPreferences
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
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences {
        val legacyViewMode = prefs[Keys.VIEW_MODE] ?: "GRID"
        return UserPreferences(
            appearance = AppearancePreferences(
                theme = prefs[Keys.THEME]?.let { runCatching { ThemeConfig.valueOf(it) }.getOrNull() } ?: ThemeConfig.DARK,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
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
                decoderPriority = prefs[Keys.DECODER_PRIORITY]?.let { runCatching { DecoderPriority.valueOf(it) }.getOrNull() } ?: DecoderPriority.AUTO,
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
            isOnboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    @Volatile
    private var cachedPreferences: UserPreferences = runCatching {
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            context.dataStore.data.first()
        }
    }.getOrNull()?.let { mapPreferences(it) } ?: UserPreferences()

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
}
