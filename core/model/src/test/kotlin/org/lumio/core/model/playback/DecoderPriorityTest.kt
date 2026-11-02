package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DecoderPriorityTest {

    @Test
    fun `legacy hardware flavours migrate to HARDWARE`() {
        listOf("AUTO", "FORCE_HARDWARE", "FORCE_HARDWARE_PLUS", "HARDWARE").forEach {
            assertThat(DecoderPriority.fromPersisted(it)).isEqualTo(DecoderPriority.HARDWARE)
        }
    }

    @Test
    fun `legacy software migrates to SOFTWARE`() {
        assertThat(DecoderPriority.fromPersisted("FORCE_SOFTWARE")).isEqualTo(DecoderPriority.SOFTWARE)
        assertThat(DecoderPriority.fromPersisted("SOFTWARE")).isEqualTo(DecoderPriority.SOFTWARE)
    }

    @Test
    fun `missing or unknown values default to hardware`() {
        assertThat(DecoderPriority.fromPersisted(null)).isEqualTo(DecoderPriority.HARDWARE)
        assertThat(DecoderPriority.fromPersisted("garbage")).isEqualTo(DecoderPriority.HARDWARE)
    }

    @Test
    fun `opposite flips the stage`() {
        assertThat(DecoderPriority.HARDWARE.opposite).isEqualTo(DecoderPriority.SOFTWARE)
        assertThat(DecoderPriority.SOFTWARE.opposite).isEqualTo(DecoderPriority.HARDWARE)
    }
}
