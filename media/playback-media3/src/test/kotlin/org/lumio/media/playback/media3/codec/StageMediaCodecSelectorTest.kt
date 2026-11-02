package org.lumio.media.playback.media3.codec

import android.media.MediaCodecInfo.CodecCapabilities
import android.media.MediaCodecInfo.CodecProfileLevel
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.lumio.core.model.playback.DecoderPriority
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class StageMediaCodecSelectorTest {

    private fun decoder(
        name: String,
        mime: String,
        hardware: Boolean,
        capabilities: CodecCapabilities? = null,
    ): MediaCodecInfo = MediaCodecInfo.newInstance(
        name,
        mime,
        mime,
        capabilities,
        hardware,
        !hardware,
        hardware,
        false,
        false,
    )

    private val hwHevc = decoder("c2.vendor.hevc.decoder", "video/hevc", hardware = true)
    private val swHevc = decoder("c2.android.hevc.decoder", "video/hevc", hardware = false)
    private val hwAac = decoder("c2.vendor.aac.decoder", "audio/mp4a-latm", hardware = true)
    private val swAac = decoder("c2.android.aac.decoder", "audio/mp4a-latm", hardware = false)

    private fun selector(vararg infos: MediaCodecInfo) =
        MediaCodecSelector { mime, _, _ -> infos.filter { it.mimeType == mime } }

    @Test
    fun `hardware stage returns only hardware video decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.HARDWARE, "video/hevc")
        assertThat(result).containsExactly(hwHevc)
    }

    @Test
    fun `software stage returns only software video decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.SOFTWARE, "video/hevc")
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `hardware stage does not silently append software decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(swHevc), DecoderPriority.HARDWARE, "video/hevc")
        assertThat(result).isEmpty()
    }

    @Test
    fun `audio decoders are never filtered by the video stage`() {
        listOf(DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE).forEach { stage ->
            val result = StageMediaCodecSelector.filterForStage(listOf(hwAac, swAac), stage, "audio/mp4a-latm")
            assertThat(result).containsExactly(hwAac, swAac).inOrder()
        }
    }

    @Test
    fun `selector never mutates decoder capabilities`() {
        val original = arrayOf(
            CodecProfileLevel().apply {
                profile = CodecProfileLevel.HEVCProfileMain
                level = CodecProfileLevel.HEVCMainTierLevel41
            },
        )
        val capabilities = CodecCapabilities().apply { profileLevels = original }
        val hw = decoder("c2.vendor.hevc.decoder", "video/hevc", hardware = true, capabilities = capabilities)

        listOf(DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE).forEach { stage ->
            StageMediaCodecSelector.create(stage, selector(hw, swHevc)).getDecoderInfos("video/hevc", false, false)
        }

        assertThat(capabilities.profileLevels).isSameInstanceAs(original)
        assertThat(capabilities.profileLevels).hasLength(1)
        assertThat(capabilities.profileLevels[0].profile).isEqualTo(CodecProfileLevel.HEVCProfileMain)
    }

    @Test
    fun `switching stages repeatedly is deterministic`() {
        val base = selector(hwHevc, swHevc)
        val sequence = listOf(
            DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE, DecoderPriority.HARDWARE,
            DecoderPriority.SOFTWARE, DecoderPriority.SOFTWARE, DecoderPriority.HARDWARE,
        )
        sequence.forEach { stage ->
            val result = StageMediaCodecSelector.create(stage, base).getDecoderInfos("video/hevc", false, false)
            val expected = if (stage == DecoderPriority.HARDWARE) hwHevc else swHevc
            assertThat(result).containsExactly(expected)
        }
    }
}
