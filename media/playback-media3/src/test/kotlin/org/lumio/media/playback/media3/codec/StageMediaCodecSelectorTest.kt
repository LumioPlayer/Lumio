package org.lumio.media.playback.media3.codec

import android.media.MediaCodecInfo.CodecCapabilities
import android.media.MediaCodecInfo.CodecProfileLevel
import androidx.media3.common.MimeTypes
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
    fun `auto stage places hardware decoders first followed by software fallback`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.AUTO, "video/hevc")
        assertThat(result).containsExactly(hwHevc, swHevc).inOrder()
    }

    @Test
    fun `hardware stage returns strictly hardware decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.HARDWARE, "video/hevc")
        assertThat(result).containsExactly(hwHevc)
    }

    @Test
    fun `software stage returns only software video decoders`() {
        val result = StageMediaCodecSelector.filterForStage(listOf(hwHevc, swHevc), DecoderPriority.SOFTWARE, "video/hevc")
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `hardware heuristic correctly identifies prefixes`() {
        val qti = decoder("c2.qti.hevc.decoder", "video/hevc", hardware = false)
        val exynos = decoder("omx.exynos.h264.dec", "video/avc", hardware = false)
        val mtk = decoder("c2.mtk.av1.decoder", "video/av01", hardware = false)
        val kirin = decoder("c2.k3v3.hevc.decoder", "video/hevc", hardware = false)

        val androidSw = decoder("c2.android.hevc.decoder", "video/hevc", hardware = true)
        val googleSw = decoder("omx.google.h264.decoder", "video/avc", hardware = true)
        val dotSw = decoder("c2.vendor.sw.decoder", "video/hevc", hardware = true)
        val ffmpegSw = decoder("ffmpeg.video.decoder", "video/hevc", hardware = true)

        assertThat(StageMediaCodecSelector.isHardwareDecoderName(qti.name)).isTrue()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(exynos.name)).isTrue()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(mtk.name)).isTrue()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(kirin.name)).isTrue()

        assertThat(StageMediaCodecSelector.isHardwareDecoderName(androidSw.name)).isFalse()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(googleSw.name)).isFalse()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(dotSw.name)).isFalse()
        assertThat(StageMediaCodecSelector.isHardwareDecoderName(ffmpegSw.name)).isFalse()
    }

    @Test
    fun `dolby vision falls back to hevc decoders when no hardware dv decoder matches`() {
        val swDv = decoder("c2.android.dv.decoder", MimeTypes.VIDEO_DOLBY_VISION, hardware = false)
        val hwHevcDec = decoder("c2.qti.hevc.decoder", "video/hevc", hardware = true)

        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(swDv),
            stage = DecoderPriority.AUTO,
            mimeType = MimeTypes.VIDEO_DOLBY_VISION,
            fallbackDecoders = listOf(hwHevcDec),
        )
        assertThat(result).containsExactly(hwHevcDec, swDv).inOrder()
    }

    @Test
    fun `hi10p routes to software stage`() {
        val hwAvc = decoder("c2.qti.avc.decoder", MimeTypes.VIDEO_H264, hardware = true)
        val swAvc = decoder("c2.android.avc.decoder", MimeTypes.VIDEO_H264, hardware = false)

        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwAvc, swAvc),
            stage = DecoderPriority.HARDWARE,
            mimeType = MimeTypes.VIDEO_H264,
            formatCodecs = "avc1.6e0028", // High 10 Profile
        )
        assertThat(result).containsExactly(swAvc)
    }

    @Test
    fun `slow single-threaded platform av1 decoders are excluded`() {
        val swAv1Slow = decoder("c2.android.av1.decoder", "video/av01", hardware = false)
        val hwAv1 = decoder("c2.vendor.av1.decoder", "video/av01", hardware = true)
        val result = StageMediaCodecSelector.filterForStage(listOf(hwAv1, swAv1Slow), DecoderPriority.AUTO, "video/av01")
        assertThat(result).containsExactly(hwAv1)
    }

    @Test
    fun `audio decoders are never filtered by the video stage`() {
        listOf(DecoderPriority.AUTO, DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE).forEach { stage ->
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

        listOf(DecoderPriority.AUTO, DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE).forEach { stage ->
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
            DecoderPriority.AUTO, DecoderPriority.HARDWARE, DecoderPriority.SOFTWARE,
            DecoderPriority.AUTO, DecoderPriority.SOFTWARE, DecoderPriority.HARDWARE,
        )
        sequence.forEach { stage ->
            val result = StageMediaCodecSelector.create(stage, base).getDecoderInfos("video/hevc", false, false)
            val expected = when (stage) {
                DecoderPriority.AUTO -> listOf(hwHevc, swHevc)
                DecoderPriority.HARDWARE -> listOf(hwHevc)
                DecoderPriority.SOFTWARE -> listOf(swHevc)
            }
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
    fun `known-bad hardware decoder is skipped in AUTO but software fallback remains`() {
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, swHevc),
            stage = DecoderPriority.AUTO,
            mimeType = "video/hevc",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `known-bad hardware decoder in HARDWARE returns empty list`() {
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, swHevc),
            stage = DecoderPriority.HARDWARE,
            mimeType = "video/hevc",
            hardwareBlocked = true,
        )
        assertThat(result).isEmpty()
    }

    @Test
    fun `blocking hardware for a format drops every hardware decoder`() {
        val hwHevcSecond = decoder("c2.vendor.hevc.decoder2", "video/hevc", hardware = true)
        val result = StageMediaCodecSelector.filterForStage(
            decoders = listOf(hwHevc, hwHevcSecond, swHevc),
            stage = DecoderPriority.AUTO,
            mimeType = "video/hevc",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(swHevc)
    }

    @Test
    fun `blocklist is scoped per mime type`() {
        var queriedFor = ""
        val selector = StageMediaCodecSelector.create(
            stageProvider = { DecoderPriority.AUTO },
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
            stage = DecoderPriority.AUTO,
            mimeType = "audio/mp4a-latm",
            hardwareBlocked = true,
        )
        assertThat(result).containsExactly(hwAac, swAac).inOrder()
    }

    @Test
    fun `create with stage provider dynamically tracks stage changes`() {
        var currentStage = DecoderPriority.AUTO
        val selector = StageMediaCodecSelector.create(
            stageProvider = { currentStage },
            base = selector(hwHevc, swHevc),
        )

        val autoResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(autoResult).containsExactly(hwHevc, swHevc).inOrder()

        currentStage = DecoderPriority.HARDWARE
        val hwResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(hwResult).containsExactly(hwHevc)

        currentStage = DecoderPriority.SOFTWARE
        val swResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(swResult).containsExactly(swHevc)

        currentStage = DecoderPriority.AUTO
        val revertedResult = selector.getDecoderInfos("video/hevc", false, false)
        assertThat(revertedResult).containsExactly(hwHevc, swHevc).inOrder()
    }
}
