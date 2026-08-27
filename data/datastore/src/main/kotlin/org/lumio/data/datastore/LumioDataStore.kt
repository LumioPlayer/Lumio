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
import kotlinx.coroutines.flow.map
import org.lumio.data.datastore.model.AdvancedPreferences
import org.lumio.data.datastore.model.AppearancePreferences
import org.lumio.data.datastore.model.AudioPreferences
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.GesturePreferences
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
        val SUBTITLE_ENCODING = stringPreferencesKey("subtitle_encoding")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gesture_brightness")
        val GESTURE_VOLUME = booleanPreferencesKey("gesture_volume")
        val GESTURE_SEEK = booleanPreferencesKey("gesture_seek")
        val GESTURE_DOUBLE_TAP_SECONDS = intPreferencesKey("gesture_double_tap_seconds")
        val DECODER_PRIORITY = stringPreferencesKey("advanced_decoder_priority")
        val DEBUG_OVERLAY = booleanPreferencesKey("advanced_debug_overlay")
        val CRASH_REPORTING_OPT_IN = booleanPreferencesKey("privacy_crash_reporting")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appearance = AppearancePreferences(
                theme = prefs[Keys.THEME]?.let { ThemeConfig.valueOf(it) } ?: ThemeConfig.DARK,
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
            ),
            subtitles = SubtitlePreferences(
                fontSizeSp = prefs[Keys.SUBTITLE_FONT_SIZE] ?: 18,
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
            ),
            advanced = AdvancedPreferences(
                decoderPriority = prefs[Keys.DECODER_PRIORITY]?.let { DecoderPriority.valueOf(it) } ?: DecoderPriority.AUTO,
                debugOverlayEnabled = prefs[Keys.DEBUG_OVERLAY] ?: false,
            ),
        )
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

    suspend fun setDecoderPriority(priority: DecoderPriority) {
        context.dataStore.edit { it[Keys.DECODER_PRIORITY] = priority.name }
    }

    suspend fun setDebugOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEBUG_OVERLAY] = enabled }
    }

    suspend fun setCrashReportingOptIn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CRASH_REPORTING_OPT_IN] = enabled }
    }
}
