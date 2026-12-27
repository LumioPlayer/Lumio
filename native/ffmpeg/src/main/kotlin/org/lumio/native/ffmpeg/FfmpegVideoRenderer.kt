package org.lumio.native.ffmpeg

import android.os.Handler
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.decoder.CryptoConfig
import androidx.media3.decoder.VideoDecoderOutputBuffer
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.RendererCapabilities.ADAPTIVE_SEAMLESS
import androidx.media3.exoplayer.RendererCapabilities.TUNNELING_NOT_SUPPORTED
import androidx.media3.exoplayer.video.DecoderVideoRenderer
import androidx.media3.exoplayer.video.VideoRendererEventListener

class FfmpegVideoRenderer(
    allowedJoiningTimeMs: Long,
    eventHandler: Handler?,
    eventListener: VideoRendererEventListener?,
    maxDroppedFramesToNotify: Int,
) : DecoderVideoRenderer(allowedJoiningTimeMs, eventHandler, eventListener, maxDroppedFramesToNotify) {

    private var activeDecoder: FfmpegVideoDecoder? = null
    private var currentOutputMode: Int = C.VIDEO_OUTPUT_MODE_SURFACE_YUV

    override fun getName(): String = "FfmpegVideoRenderer"

    override fun supportsFormat(format: Format): Int {
        if (!FfmpegDecoderExtension.isVideoAvailable) {
            return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_TYPE)
        }
        val mimeType = format.sampleMimeType ?: return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_TYPE)
        val codecName = FfmpegDecoderExtension.getFfmpegVideoCodecName(mimeType)
            ?: return RendererCapabilities.create(C.FORMAT_UNSUPPORTED_SUBTYPE)

        return if (FfmpegVideoDecoder.nativeIsCodecSupported(codecName)) {
            RendererCapabilities.create(C.FORMAT_HANDLED, ADAPTIVE_SEAMLESS, TUNNELING_NOT_SUPPORTED)
        } else {
            RendererCapabilities.create(C.FORMAT_UNSUPPORTED_SUBTYPE)
        }
    }

    override fun createDecoder(format: Format, cryptoConfig: CryptoConfig?): FfmpegVideoDecoder {
        val decoder = FfmpegVideoDecoder(format)
        decoder.outputMode = currentOutputMode
        activeDecoder = decoder
        return decoder
    }

    override fun renderOutputBufferToSurface(outputBuffer: VideoDecoderOutputBuffer, surface: Surface) {
        try {
            activeDecoder?.renderToSurface(outputBuffer, surface)
        } finally {
            outputBuffer.release()
        }
    }

    override fun setDecoderOutputMode(outputMode: Int) {
        currentOutputMode = outputMode
        activeDecoder?.outputMode = outputMode
        if (outputMode == C.VIDEO_OUTPUT_MODE_NONE) {
            activeDecoder?.clearSurface()
        }
    }

    override fun onDisabled() {
        activeDecoder?.clearSurface()
        super.onDisabled()
    }

    override fun onReset() {
        activeDecoder?.clearSurface()
        super.onReset()
    }

    override fun releaseDecoder() {
        activeDecoder?.clearSurface()
        super.releaseDecoder()
        activeDecoder = null
    }
}
