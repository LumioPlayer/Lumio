package org.lumio.media.playback.media3.codec

import android.content.Context

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DecoderOutcomeStoreTest {

    private var now = 1_000_000L
    private val prefs by lazy {
        RuntimeEnvironment.getApplication()
            .getSharedPreferences("outcome-store-test", Context.MODE_PRIVATE)
    }

    @Before
    fun setUp() {
        prefs.edit().clear().commit()
        now = 1_000_000L
    }

    private fun store(fingerprint: String = "build-1") = DecoderOutcomeStore(prefs, { now }, fingerprint)

    private val hevc10 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.2.4.L120.B0", 3840, 2160, 10)
    private val avc = DecoderOutcomeStore.keyFor("video/avc", "avc1.64001F", 1920, 1080, 8)

    @Test
    fun `unknown formats are not marked bad`() {
        assertThat(store().isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `recorded failure is remembered per format only`() {
        val store = store()
        store.recordHardwareFailure(hevc10)
        assertThat(store.isHardwareKnownBad(hevc10)).isTrue()
        assertThat(store.isHardwareKnownBad(avc)).isFalse()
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
    fun `a new os build discards everything`() {
        store("build-1").recordHardwareFailure(hevc10)
        assertThat(store("build-2").isHardwareKnownBad(hevc10)).isFalse()
    }

    @Test
    fun `size and bit depth are part of the key`() {
        val uhd10 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.2.4.L120", 3840, 2160, 10)
        val fhd8 = DecoderOutcomeStore.keyFor("video/hevc", "hvc1.1.6.L93", 1920, 1080, 8)
        assertThat(uhd10).isNotEqualTo(fhd8)
    }
}
