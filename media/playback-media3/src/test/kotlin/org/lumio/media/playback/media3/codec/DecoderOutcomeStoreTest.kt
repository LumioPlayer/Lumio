package org.lumio.media.playback.media3.codec

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test

class DecoderOutcomeStoreTest {

    private var now = 1_000_000L

    @Before
    fun setUp() {
        now = 1_000_000L
    }

    private fun store() = DecoderOutcomeStore(clock = { now })

    private val hevc10 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.2.4.L120.B0", 3840, 2160, 10)
    private val hevc10SameBucket = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.2.4.L153.B0", 3840, 2160, 10)
    private val avc = DecoderOutcomeStore.keyFor("video/avc", "avc1.64001F", 1920, 1080, 8)

    @Test
    fun `unknown formats are not marked bad`() {
        assertThat(store().isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `recorded failure is remembered per format only`() {
        val store = store()
        store.recordHardwareFailure(hevc10, "ERROR_CODE_DECODING_FAILED")
        assertThat(store.isHardwareKnownBad(hevc10)).isTrue()
        assertThat(store.isHardwareKnownBad(avc)).isFalse()
    }

    @Test
    fun `a mid-stream runtime failure is remembered`() {
        // Regression: runtime (non-UNSUPPORTED) failures used to be dropped, so every session
        // retried the same crashing hardware decoder at the same position.
        val store = store()
        store.recordHardwareFailure(hevc10, "ERROR_CODE_DECODING_FAILED")
        assertThat(store.isHardwareKnownBad(hevc10)).isTrue()
    }

    @Test
    fun `a repeated failure refreshes the ttl`() {
        val store = store()
        store.recordHardwareFailure(hevc10)
        now += DecoderOutcomeStore.TTL_MS - 1_000L
        store.recordHardwareFailure(hevc10)
        now += DecoderOutcomeStore.TTL_MS - 1_000L
        assertThat(store.isHardwareKnownBad(hevc10)).isTrue()
    }

    @Test
    fun `failures expire so a transient problem is not permanent`() {
        val store = store()
        store.recordHardwareFailure(hevc10)
        now += DecoderOutcomeStore.TTL_MS + 1
        assertThat(store.isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `forget clears a recorded failure`() {
        val store = store()
        store.recordHardwareFailure(hevc10)
        store.forget(hevc10)
        assertThat(store.isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `a new session does not inherit failures`() {
        store().recordHardwareFailure(hevc10)
        assertThat(store().isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `size and bit depth are part of the key`() {
        val uhd10 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.2.4.L120", 3840, 2160, 10)
        val fhd8 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.1.6.L93", 1920, 1080, 8)
        assertThat(uhd10).isNotEqualTo(fhd8)
    }

    @Test
    fun `same bucket and bit depth share the key`() {
        assertThat(hevc10).isEqualTo(hevc10SameBucket)
    }
}
