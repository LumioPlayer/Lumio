package org.lumio.core.model.playback

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DecoderPriorityTest {

    @Test
    fun `auto string migrates to AUTO`() {
        assertThat(DecoderPriority.fromPersisted("AUTO")).isEqualTo(DecoderPriority.AUTO)
    }

    @Test
    fun `legacy hardware flavours migrate to HARDWARE`() {
        listOf("FORCE_HARDWARE", "FORCE_HARDWARE_PLUS", "HARDWARE").forEach {
            assertThat(DecoderPriority.fromPersisted(it)).isEqualTo(DecoderPriority.HARDWARE)
        }
    }

    @Test
    fun `legacy software migrates to SOFTWARE`() {
        assertThat(DecoderPriority.fromPersisted("FORCE_SOFTWARE")).isEqualTo(DecoderPriority.SOFTWARE)
        assertThat(DecoderPriority.fromPersisted("SOFTWARE")).isEqualTo(DecoderPriority.SOFTWARE)
    }

    @Test
    fun `missing or unknown values default to AUTO`() {
        assertThat(DecoderPriority.fromPersisted(null)).isEqualTo(DecoderPriority.AUTO)
        assertThat(DecoderPriority.fromPersisted("garbage")).isEqualTo(DecoderPriority.AUTO)
    }

    @Test
    fun `opposite flips the stage`() {
        assertThat(DecoderPriority.AUTO.opposite).isEqualTo(DecoderPriority.SOFTWARE)
        assertThat(DecoderPriority.HARDWARE.opposite).isEqualTo(DecoderPriority.SOFTWARE)
        assertThat(DecoderPriority.SOFTWARE.opposite).isEqualTo(DecoderPriority.AUTO)
    }
}
