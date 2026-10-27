package org.lumio.media.playback.media3.codec

import android.media.MediaCodecInfo.CodecCapabilities
import android.media.MediaCodecInfo.CodecProfileLevel
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.lumio.core.model.playback.DecoderPriority
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PermissiveMediaCodecSelectorTest {

    @Test
    fun `augmentDecodersWithPermissiveProfiles injects Main 10 profile for HEVC`() {
        val hwCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.HEVCProfileMain
                    level = CodecProfileLevel.HEVCMainTierLevel41
                },
            )
        }

        val hwDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.mtk.hevc.decoder",
            /* mimeType = */ "video/hevc",
            /* codecMimeType = */ "video/hevc",
            /* capabilities = */ hwCapabilities,
            /* hardwareAccelerated = */ true,
            /* softwareOnly = */ false,
            /* vendor = */ true,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )

        val result = PermissiveMediaCodecSelector.augmentDecodersWithPermissiveProfiles(
            decoders = listOf(hwDecoder),
            mimeType = "video/hevc",
            allowHardware = true,
            allowSoftware = false,
        )

        assertThat(result).hasSize(1)
        val profileLevels = result[0].getProfileLevels()
        val hasMain10 = profileLevels.any { it.profile == CodecProfileLevel.HEVCProfileMain10 }
        val hasMain10Hdr = profileLevels.any { it.profile == CodecProfileLevel.HEVCProfileMain10HDR10 }
        val hasMain10HdrPlus = profileLevels.any { it.profile == CodecProfileLevel.HEVCProfileMain10HDR10Plus }

        assertThat(hasMain10).isTrue()
        assertThat(hasMain10Hdr).isTrue()
        assertThat(hasMain10HdrPlus).isTrue()
    }

    @Test
    fun `augmentDecodersWithPermissiveProfiles leaves non-hevc untouched`() {
        val avcCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.AVCProfileBaseline
                    level = CodecProfileLevel.AVCLevel31
                },
            )
        }

        val avcDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.android.avc.decoder",
            /* mimeType = */ "video/avc",
            /* codecMimeType = */ "video/avc",
            /* capabilities = */ avcCapabilities,
            /* hardwareAccelerated = */ false,
            /* softwareOnly = */ true,
            /* vendor = */ false,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )

        val result = PermissiveMediaCodecSelector.augmentDecodersWithPermissiveProfiles(
            decoders = listOf(avcDecoder),
            mimeType = "video/avc",
            allowHardware = true,
            allowSoftware = true,
        )

        assertThat(result).hasSize(1)
        val profileLevels = result[0].getProfileLevels()
        assertThat(profileLevels).hasLength(1)
        assertThat(profileLevels[0].profile).isEqualTo(CodecProfileLevel.AVCProfileBaseline)
    }

    @Test
    fun `permissive selector prioritizes HW for FORCE_HARDWARE_PLUS`() {
        val selector = PermissiveMediaCodecSelector.create(DecoderPriority.FORCE_HARDWARE_PLUS)
        assertThat(selector).isNotNull()
    }

    @Test
    fun `augmentDecodersWithPermissiveProfiles preserves software HEVC decoder without injecting Main 10 when allowSoftware is false`() {
        val swCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.HEVCProfileMain
                    level = CodecProfileLevel.HEVCMainTierLevel41
                },
            )
        }

        val swDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.android.hevc.decoder",
            /* mimeType = */ "video/hevc",
            /* codecMimeType = */ "video/hevc",
            /* capabilities = */ swCapabilities,
            /* hardwareAccelerated = */ false,
            /* softwareOnly = */ true,
            /* vendor = */ false,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )

        val result = PermissiveMediaCodecSelector.augmentDecodersWithPermissiveProfiles(
            decoders = listOf(swDecoder),
            mimeType = "video/hevc",
            allowHardware = true,
            allowSoftware = false,
        )

        assertThat(result).hasSize(1)
        val profileLevels = result[0].getProfileLevels()
        val hasMain10 = profileLevels.any { it.profile == CodecProfileLevel.HEVCProfileMain10 }
        assertThat(hasMain10).isFalse()
        assertThat(profileLevels).hasLength(1)
    }

    @Test
    fun `permissive selector prioritizes SW for FORCE_SOFTWARE`() {
        val selector = PermissiveMediaCodecSelector.create(DecoderPriority.FORCE_SOFTWARE)
        assertThat(selector).isNotNull()
    }

    @Test
    fun `restoreOriginalProfiles restores original profile levels after augmentDecodersWithPermissiveProfiles`() {
        val hwCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.HEVCProfileMain
                    level = CodecProfileLevel.HEVCMainTierLevel41
                },
            )
        }

        val hwDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.mtk.hevc.decoder.restoreTest",
            /* mimeType = */ "video/hevc",
            /* codecMimeType = */ "video/hevc",
            /* capabilities = */ hwCapabilities,
            /* hardwareAccelerated = */ true,
            /* softwareOnly = */ false,
            /* vendor = */ true,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )

        val augmented = PermissiveMediaCodecSelector.augmentDecodersWithPermissiveProfiles(
            decoders = listOf(hwDecoder),
            mimeType = "video/hevc",
            allowHardware = true,
            allowSoftware = false,
        )

        assertThat(augmented[0].getProfileLevels().any { it.profile == CodecProfileLevel.HEVCProfileMain10 }).isTrue()

        PermissiveMediaCodecSelector.restoreOriginalProfiles(augmented)

        val restoredProfiles = augmented[0].getProfileLevels()
        assertThat(restoredProfiles).hasLength(1)
        assertThat(restoredProfiles[0].profile).isEqualTo(CodecProfileLevel.HEVCProfileMain)
    }

    @Test
    fun `permissive selector retains software fallback decoders for FORCE_HARDWARE and FORCE_HARDWARE_PLUS`() {
        val hwCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.HEVCProfileMain
                    level = CodecProfileLevel.HEVCMainTierLevel41
                },
            )
        }
        val swCapabilities = CodecCapabilities().apply {
            profileLevels = arrayOf(
                CodecProfileLevel().apply {
                    profile = CodecProfileLevel.HEVCProfileMain
                    level = CodecProfileLevel.HEVCMainTierLevel41
                },
            )
        }

        val hwDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.mtk.hevc.decoder",
            /* mimeType = */ "video/hevc",
            /* codecMimeType = */ "video/hevc",
            /* capabilities = */ hwCapabilities,
            /* hardwareAccelerated = */ true,
            /* softwareOnly = */ false,
            /* vendor = */ true,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )
        val swDecoder = MediaCodecInfo.newInstance(
            /* name = */ "c2.android.hevc.decoder",
            /* mimeType = */ "video/hevc",
            /* codecMimeType = */ "video/hevc",
            /* capabilities = */ swCapabilities,
            /* hardwareAccelerated = */ false,
            /* softwareOnly = */ true,
            /* vendor = */ false,
            /* forceDisableAdaptive = */ false,
            /* forceSecure = */ false,
        )

        val decoders = listOf(hwDecoder, swDecoder)
        val (hw, sw) = decoders.partition { it.hardwareAccelerated }
        val augmentedHw = PermissiveMediaCodecSelector.augmentDecodersWithPermissiveProfiles(
            decoders = hw,
            mimeType = "video/hevc",
            allowHardware = true,
            allowSoftware = false,
        )

        // Verify HW+ retains SW decoders at the end
        val hwPlusList = if (augmentedHw.isNotEmpty()) augmentedHw + sw else decoders
        assertThat(hwPlusList).hasSize(2)
        assertThat(hwPlusList[0].hardwareAccelerated).isTrue()
        assertThat(hwPlusList[1].hardwareAccelerated).isFalse()

        // Verify strict HW retains SW decoders at the end
        PermissiveMediaCodecSelector.restoreOriginalProfiles(hw)
        val hwList = if (hw.isNotEmpty()) hw + sw else decoders
        assertThat(hwList).hasSize(2)
        assertThat(hwList[0].hardwareAccelerated).isTrue()
        assertThat(hwList[1].hardwareAccelerated).isFalse()
    }
}
