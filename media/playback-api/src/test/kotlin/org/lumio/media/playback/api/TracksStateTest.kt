package org.lumio.media.playback.api

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.lumio.core.model.playback.TrackInfo
import org.lumio.core.model.playback.TrackType

class TracksStateTest {

    @Test
    fun selectedAudioTrack_returnsMatchingTrack() {
        val audioTrack1 = TrackInfo(id = "a1", type = TrackType.AUDIO, language = "eng", label = "English 5.1")
        val audioTrack2 = TrackInfo(id = "a2", type = TrackType.AUDIO, language = "jpn", label = "Japanese Stereo")

        val state = TracksState(
            audioTracks = listOf(audioTrack1, audioTrack2),
            selectedAudioTrackId = "a2",
        )

        assertThat(state.selectedAudioTrack).isEqualTo(audioTrack2)
        assertThat(state.hasMultipleAudioTracks).isTrue()
    }

    @Test
    fun selectedSubtitleTrack_whenNull_returnsNull() {
        val subTrack = TrackInfo(id = "s1", type = TrackType.SUBTITLE, language = "eng", label = "English")

        val state = TracksState(
            subtitleTracks = listOf(subTrack),
            selectedSubtitleTrackId = null,
        )

        assertThat(state.selectedSubtitleTrack).isNull()
        assertThat(state.hasSubtitles).isTrue()
    }
}
