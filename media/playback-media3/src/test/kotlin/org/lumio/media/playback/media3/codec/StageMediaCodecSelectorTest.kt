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
    fun `hardware stage places hardware decoders first followed by software fallback`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.HARDWARE, "video/hevc")
        assertThat(result).containsExactly(hwHevc, swHevc).inOrder()
    }

    @Test
    fun `software stage returns only software video decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.SOFTWARE, "video/hevc")
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `slow single-threaded platform av1 decoders are excluded`() {
        val swAv1Slow = decoder("c2.android.av1.decoder", "video/av01", hardware = false)
        val hwAv1 = decoder("c2.vendor.av1.decoder", "video/av01", hardware = true)
        val result = StageMediaCodecSelector.filterForStage(listOf(hwAv1, swAv1Slow), DecoderPriority.HARDWARE, "video/av01")
        assertThat(result).containsExactly(hwAv1)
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
            val expected = if (stage == DecoderPriority.HARDWARE) listOf(hwHevc, swHevc) else listOf(swHevc)
            assertThat(result).containsExactlyElementsIn(expected).inOrder()
        }
    }

    @Test
    fun `software stage returns platform software decoders`() {
        val hwAvc = decoder("c2.vendor.avc.decoder", "video/avc", hardware = true)
        val swAvc = decoder("c2.android.avc.decoder", "video/avc", hardware = false)

        val hevcResult = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, swHevc),
            stage = DecoderPriority.SOFTWARE,
            mimeType = "video/hevc",
        )
        assertThat(hevcResult).containsExactly(swHevc)

        val avcResult = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwAvc, swAvc),
            stage = DecoderPriority.SOFTWARE,
            mimeType = "video/avc",
        )
        assertThat(avcResult).containsExactly(swAvc)
    }

    @Test
    fun `known-bad hardware decoder is skipped but software fallback remains`() {
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, swHevc),
            stage = DecoderPriority.HARDWARE,
            mimeType = "video/hevc",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `blocking hardware for a format drops every hardware decoder`() {
        // All vendor codecs for one format wrap the same driver; retrying a sibling would just
        // reproduce the failure, so none of them are offered.
        val hwHevcSecond = decoder("c2.vendor.hevc.decoder2", "video/hevc", hardware = true)
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, hwHevcSecond, swHevc),
            stage = DecoderPriority.HARDWARE,
            mimeType = "video/hevc",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `blocklist is scoped per mime type`() {
        var queriedFor = ""
        val selector = StageMediaCodecSelector.create(
            stageProvider = { DecoderPriority.HARDWARE },
            blockKnownBadHardware = { mime ->
                queriedFor = mime
                mime == "video/hevc"
            },
            base = selector(hwHevc, swHevc),
        )
        assertThat(selector.getDecoderInfos("video/hevc", false, false)).containsExactly(swHevc)
        assertThat(selector.getDecoderInfos("video/av01", false, false)).isEmpty()
        assertThat(queriedFor).isEqualTo("video/av01")
    }

    @Test
    fun `blocklist is ignored for audio`() {
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwAac, swAac),
            stage = DecoderPriority.HARDWARE,
            mimeType = "audio/mp4a-latm",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(hwAac, swAac).inOrder()
    }

    @Test
    fun `create with stage provider dynamically tracks stage changes`() {
        var currentStage = DecoderPriority.HARDWARE
        val selector = StageMediaCodecSelector.create(
            stageProvider = { currentStage },
            base = selector(hwHevc, swHevc),
        )

        val hwResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(hwResult).containsExactly(hwHevc, swHevc).inOrder()

        currentStage = DecoderPriority.SOFTWARE
        val swResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(swResult).containsExactly(swHevc)

        currentStage = DecoderPriority.HARDWARE
        val revertedResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(revertedResult).containsExactly(hwHevc, swHevc).inOrder()
    }
}
