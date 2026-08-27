package org.lumio.data.datastore

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.data.datastore.model.AppearancePreferences
import org.lumio.data.datastore.model.DecoderPriority
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences

class UserPreferencesTest {

    @Test
    fun defaultUserPreferences_hasSensibleDefaults() {
        val prefs = UserPreferences()

        assertThat(prefs.appearance.theme).isEqualTo(ThemeConfig.DARK)
        assertThat(prefs.appearance.dynamicColor).isTrue()
        assertThat(prefs.advanced.decoderPriority).isEqualTo(DecoderPriority.AUTO)
        assertThat(prefs.playback.doubleTapSeekSeconds).isEqualTo(10)
        assertThat(prefs.audio.volumeBoostCeilingPercent).isEqualTo(200)
    }

    @Test
    fun appearancePreferences_copyUpdatesTheme() {
        val appearance = AppearancePreferences(theme = ThemeConfig.DARK)
        val updated = appearance.copy(theme = ThemeConfig.BLACK)

        assertThat(updated.theme).isEqualTo(ThemeConfig.BLACK)
    }
}
