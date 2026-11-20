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

        assertThat(prefs.appearance.theme).isEqualTo(ThemeConfig.SYSTEM)
        assertThat(prefs.appearance.dynamicColor).isFalse()
        assertThat(prefs.appearance.pureBlackOled).isFalse()
        assertThat(prefs.profile.avatarFrameId).isEqualTo("none")
        assertThat(prefs.profile.coverImageUri).isNull()
        assertThat(prefs.advanced.decoderPriority).isEqualTo(DecoderPriority.HARDWARE)
                assertThat(prefs.advanced.strictDecoding).isFalse()
        assertThat(prefs.gestures.doubleTapSeekSeconds).isEqualTo(10)
        assertThat(prefs.audio.volumeBoostLimit).isEqualTo(200)
    }

    @Test
    fun appearancePreferences_copyUpdatesTheme() {
        val appearance = AppearancePreferences(theme = ThemeConfig.DARK)
        val updated = appearance.copy(theme = ThemeConfig.LIGHT, customFolderColorHex = "#F59E0B", pureBlackOled = true)

        assertThat(updated.theme).isEqualTo(ThemeConfig.LIGHT)
        assertThat(updated.customFolderColorHex).isEqualTo("#F59E0B")
        assertThat(updated.pureBlackOled).isTrue()
    }
}
