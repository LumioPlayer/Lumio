package org.lumio.media.playback.api

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.lumio.core.model.playback.PlaybackError
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class MockPlaybackEngineTest {

    private val engine = MockPlaybackEngine()

    @Test
    fun load_setsUriAndBufferingState() = runTest {
        engine.load("content://media/1", 5.seconds)

        assertThat(engine.lastLoadedUri).isEqualTo("content://media/1")
        assertThat(engine.position.value).isEqualTo(5.seconds)
        assertThat(engine.state.value).isEqualTo(PlaybackState.Buffering)
    }

    @Test
    fun playAndPause_updatesReadyState() {
        engine.play()
        assertThat(engine.state.value).isEqualTo(PlaybackState.Ready(isPlaying = true))

        engine.pause()
        assertThat(engine.state.value).isEqualTo(PlaybackState.Ready(isPlaying = false))
    }

    @Test
    fun seekTo_updatesPosition() {
        engine.seekTo(30_000.milliseconds)
        assertThat(engine.position.value).isEqualTo(30_000.milliseconds)
    }

    @Test
    fun trackSelection_updatesTracksState() {
        engine.selectAudioTrack("audio_2")
        assertThat(engine.tracks.value.selectedAudioTrackId).isEqualTo("audio_2")

        engine.selectSubtitleTrack("sub_1")
        assertThat(engine.tracks.value.selectedSubtitleTrackId).isEqualTo("sub_1")

        engine.selectSubtitleTrack(null)
        assertThat(engine.tracks.value.selectedSubtitleTrackId).isNull()
    }

    @Test
    fun simulateError_emitsError() = runTest {
        engine.simulateError(PlaybackError.FileNotFound)

        assertThat(engine.state.value).isEqualTo(PlaybackState.Error(PlaybackError.FileNotFound))
    }
}
