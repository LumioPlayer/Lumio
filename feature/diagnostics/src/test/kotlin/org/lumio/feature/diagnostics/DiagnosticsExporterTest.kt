package org.lumio.feature.diagnostics

import android.content.Context
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.lumio.core.model.playback.CodecCapability
import org.lumio.media.decoder.DecoderCapabilityProbe

class DiagnosticsExporterTest {

    private val mockContext = mockk<Context>(relaxed = true)
    private val mockProbe = mockk<DecoderCapabilityProbe>(relaxed = true)

    @Test
    fun generateRedactedReport_hashesMediaPath_doesNotExposeRawPath() = runTest {
        val rawPath = "/storage/emulated/0/DCIM/SecretHomeVideo_2026.mp4"
        val mockCodec = CodecCapability(
            name = "c2.android.avc.decoder",
            mimeType = "video/avc",
            isHardwareAccelerated = true,
            isSoftwareOnly = false,
            maxSupportedWidth = 3840,
            maxSupportedHeight = 2160,
            maxSupportedFrameRate = 60.0,
            supportedHdrProfiles = emptyList(),
        )
        coEvery { mockProbe.getAvailableDecoders() } returns listOf(mockCodec)

        val exporter = DiagnosticsExporter(mockContext, mockProbe)
        val report = exporter.generateRedactedReport(rawPath)

        assertThat(report).doesNotContain("SecretHomeVideo")
        assertThat(report).doesNotContain("/storage/emulated/0/DCIM")
        assertThat(report).contains("Path SHA-256:")
        assertThat(report).contains("File Extension: mp4")
        assertThat(report).contains("c2.android.avc.decoder")
    }
}
