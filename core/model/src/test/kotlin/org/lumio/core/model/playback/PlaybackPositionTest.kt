package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PlaybackPositionTest {

    @Test
    fun isContinueWatching_within5and95percent_returnsTrue() {
        val position = PlaybackPosition(
            mediaItemId = "item-1",
            positionMs = 50_000L,
            durationMs = 100_000L, // 50%
        )
        assertThat(position.isContinueWatching).isTrue()
        assertThat(position.progressPercentage).isEqualTo(50f)
    }

    @Test
    fun isContinueWatching_below5percent_returnsFalse() {
        val position = PlaybackPosition(
            mediaItemId = "item-2",
            positionMs = 2_000L,
            durationMs = 100_000L, // 2%
        )
        assertThat(position.isContinueWatching).isFalse()
    }

    @Test
    fun isContinueWatching_above95percent_returnsFalse() {
        val position = PlaybackPosition(
            mediaItemId = "item-3",
            positionMs = 98_000L,
            durationMs = 100_000L, // 98%
        )
        assertThat(position.isContinueWatching).isFalse()
    }
}
