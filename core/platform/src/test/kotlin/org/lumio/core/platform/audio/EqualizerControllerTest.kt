package org.lumio.core.platform.audio

import android.content.Context
import android.content.SharedPreferences
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import org.junit.Before
import org.junit.Test

class EqualizerControllerTest {

    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor
    private lateinit var controller: EqualizerController

    @Before
    fun setUp() {
        mockContext = mockk(relaxed = true)
        mockPrefs = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)

        every { mockContext.getSharedPreferences("lumio_equalizer_prefs", Context.MODE_PRIVATE) } returns mockPrefs
        every { mockPrefs.edit() } returns mockEditor
        every { mockEditor.putBoolean(any(), any()) } returns mockEditor
        every { mockEditor.putInt(any(), any()) } returns mockEditor
        every { mockEditor.putString(any(), any()) } returns mockEditor

        controller = EqualizerController(mockContext)
    }

    @Test
    fun volumeLeveling_doesNotOverwriteVolumeBoost() {
        // Initially both are 0 / disabled
        assertThat(controller.state.value.isVolumeLevelingEnabled).isFalse()
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(0)

        // Turn on Volume Leveling
        controller.setVolumeLeveling(true)
        assertThat(controller.state.value.isVolumeLevelingEnabled).isTrue()
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(0)

        // User drags volume up above 100%, applying 600 mB of Volume Boost
        controller.setLoudnessGain(600, persist = false)
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(600)
        assertThat(controller.state.value.isVolumeLevelingEnabled).isTrue()

        // User drags volume back down to 100%, applying 0 mB of Volume Boost
        controller.setLoudnessGain(0, persist = false)
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(0)
        // Volume Leveling must remain ACTIVE!
        assertThat(controller.state.value.isVolumeLevelingEnabled).isTrue()
    }

    @Test
    fun volumeBoost_isNotWipedWhenTogglingVolumeLeveling() {
        // User has Volume Boost set to 800 mB
        controller.setLoudnessGain(800, persist = true)
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(800)

        // Toggle Volume Leveling on
        controller.setVolumeLeveling(true)
        assertThat(controller.state.value.isVolumeLevelingEnabled).isTrue()
        // Boost gain must remain untouched
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(800)

        // Toggle Volume Leveling off
        controller.setVolumeLeveling(false)
        assertThat(controller.state.value.isVolumeLevelingEnabled).isFalse()
        // Boost gain must still remain untouched
        assertThat(controller.state.value.loudnessGainMb).isEqualTo(800)
    }

    @Test
    fun release_resetsAvailabilityState() {
        controller.release()
        assertThat(controller.state.value.isAvailable).isFalse()
    }
}
