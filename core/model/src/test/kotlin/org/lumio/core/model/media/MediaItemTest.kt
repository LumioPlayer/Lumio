package org.lumio.core.model.media

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MediaItemTest {

    @Test
    fun formattedResolution_4k_returns4K() {
        val item = MediaItem(
            id = "test-1",
            title = "Test 4K Video",
            width = 3840,
            height = 2160,
        )
        assertThat(item.formattedResolution).isEqualTo("4K")
    }

    @Test
    fun formattedResolution_1080p_returns1080p() {
        val item = MediaItem(
            id = "test-2",
            title = "Test 1080p Video",
            width = 1920,
            height = 1080,
        )
        assertThat(item.formattedResolution).isEqualTo("1080p")
    }

    @Test
    fun isHdr_whenHdrFormatPresent_returnsTrue() {
        val item = MediaItem(
            id = "test-3",
            title = "Test HDR Video",
            hdrFormat = "HDR10",
        )
        assertThat(item.isHdr).isTrue()
    }

    @Test
    fun isHdr_whenHdrFormatNull_returnsFalse() {
        val item = MediaItem(
            id = "test-4",
            title = "Test SDR Video",
            hdrFormat = null,
        )
        assertThat(item.isHdr).isFalse()
    }
}
