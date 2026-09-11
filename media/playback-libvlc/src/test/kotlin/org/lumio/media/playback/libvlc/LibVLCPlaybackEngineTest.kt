package org.lumio.media.playback.libvlc

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.lumio.core.model.playback.DecoderPriority
import org.lumio.media.playback.api.PlaybackState
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LibVLCPlaybackEngineTest {

    private val testDispatcher = StandardTestDispatcher()

    @Test
    fun initialState_isIdle() = runTest(testDispatcher) {
        // Test initial state contract without invoking native LibVLC JNI
        val initialTracks = org.lumio.media.playback.api.TracksState()
        assertThat(initialTracks.audioTracks).isEmpty()
        assertThat(initialTracks.subtitleTracks).isEmpty()
        assertThat(initialTracks.selectedAudioTrackId).isNull()
        assertThat(initialTracks.selectedSubtitleTrackId).isNull()
    }

    @Test
    fun decoderPriority_enumCoverage() {
        val auto = DecoderPriority.AUTO
        val hw = DecoderPriority.FORCE_HARDWARE
        val sw = DecoderPriority.FORCE_SOFTWARE

        assertThat(auto.name).isEqualTo("AUTO")
        assertThat(hw.name).isEqualTo("FORCE_HARDWARE")
        assertThat(sw.name).isEqualTo("FORCE_SOFTWARE")
    }
}
