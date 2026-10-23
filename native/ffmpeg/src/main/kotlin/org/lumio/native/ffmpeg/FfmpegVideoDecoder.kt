package org.lumio.native.ffmpeg

import android.view.Surface
import androidx.media3.common.Format
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.decoder.SimpleDecoder
import androidx.media3.decoder.VideoDecoderOutputBuffer
import java.nio.ByteBuffer

class FfmpegVideoDecoder(
    private val format: Format,
    numInputBuffers: Int = 4,
    numOutputBuffers: Int = 4,
    initialInputBufferSize: Int = 1024 * 1024,
) : SimpleDecoder<DecoderInputBuffer, VideoDecoderOutputBuffer, FfmpegVideoDecoderException>(
    Array(numInputBuffers) { DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_DIRECT) },
    Array(numOutputBuffers) { VideoDecoderOutputBuffer { /* owner handled by SimpleDecoder */ } },
) {

    private var nativeHandle: Long = 0
    private val outputMetadata = IntArray(3) // [width, height, format]

    init {
        val codecName = FfmpegDecoderExtension.getFfmpegVideoCodecName(format.sampleMimeType)
            ?: throw FfmpegVideoDecoderException("Unsupported MIME type: ${format.sampleMimeType}")

        val extraData: ByteArray? = format.initializationData.let { list ->
            if (list.isNotEmpty()) {
                val totalSize = list.sumOf { it.size }
                val combined = ByteArray(totalSize)
                var offset = 0
                for (arr in list) {
                    System.arraycopy(arr, 0, combined, offset, arr.size)
                    offset += arr.size
                }
                combined
            } else null
        }

        nativeHandle = nativeInit(codecName, extraData)
        if (nativeHandle == 0L) {
            throw FfmpegVideoDecoderException("Failed to initialize FFmpeg video decoder for $codecName")
        }
        setInitialInputBufferSize(initialInputBufferSize)
    }

    override fun getName(): String = "FfmpegVideoDecoder"

    override fun createInputBuffer(): DecoderInputBuffer {
        return DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_DIRECT)
    }

    override fun createOutputBuffer(): VideoDecoderOutputBuffer {
        return VideoDecoderOutputBuffer { releaseOutputBuffer(it) }
    }

    override fun createUnexpectedDecodeException(error: Throwable): FfmpegVideoDecoderException {
        return FfmpegVideoDecoderException("Unexpected decode error", error)
    }

    override fun decode(
        inputBuffer: DecoderInputBuffer,
        outputBuffer: VideoDecoderOutputBuffer,
        reset: Boolean,
    ): FfmpegVideoDecoderException? {
        if (reset) {
            nativeFlush(nativeHandle)
        }

        val inputData: ByteBuffer? = inputBuffer.data
        val inputSize = inputData?.remaining() ?: 0
        val timeUs = inputBuffer.timeUs

        val result = nativeDecode(nativeHandle, inputData, inputSize, timeUs, outputMetadata)
        return when (result) {
            0 -> {
                val width = outputMetadata[0]
                val height = outputMetadata[1]
                outputBuffer.initForPrivateFrame(width, height)
                outputBuffer.timeUs = timeUs
                outputBuffer.format = format
                null
            }
            1 -> {
                outputBuffer.shouldBeSkipped = true
                null
            }
            2 -> {
                outputBuffer.setFlags(androidx.media3.common.C.BUFFER_FLAG_END_OF_STREAM)
                null
            }
            else -> {
                FfmpegVideoDecoderException("FFmpeg native decode error: $result")
            }
        }
    }

    fun renderToSurface(outputBuffer: VideoDecoderOutputBuffer, surface: Surface) {
        if (nativeHandle != 0L) {
            nativeRenderToSurface(nativeHandle, surface)
        }
    }

    override fun release() {
        super.release()
        if (nativeHandle != 0L) {
            nativeRelease(nativeHandle)
            nativeHandle = 0L
        }
    }

    private external fun nativeInit(codecName: String, extraData: ByteArray?): Long
    private external fun nativeDecode(
        handle: Long,
        inputBuffer: ByteBuffer?,
        inputSize: Int,
        timeUs: Long,
        outputMetadata: IntArray,
    ): Int
    private external fun nativeRenderToSurface(handle: Long, surface: Surface): Int
    private external fun nativeFlush(handle: Long)
    private external fun nativeRelease(handle: Long)

    companion object {
        init {
            FfmpegDecoderExtension.loadVideoLibrary()
        }

        @JvmStatic
        external fun nativeIsCodecSupported(codecName: String): Boolean
    }
}
