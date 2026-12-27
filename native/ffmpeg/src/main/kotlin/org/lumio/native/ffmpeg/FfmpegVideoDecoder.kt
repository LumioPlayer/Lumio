package org.lumio.native.ffmpeg

import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.decoder.DecoderInputBuffer
import androidx.media3.decoder.SimpleDecoder
import androidx.media3.decoder.VideoDecoderOutputBuffer
import java.nio.ByteBuffer

class FfmpegVideoDecoder(
    private val format: Format,
    numInputBuffers: Int = 8,
    numOutputBuffers: Int = 8,
    initialInputBufferSize: Int = 1024 * 1024,
) : SimpleDecoder<DecoderInputBuffer, VideoDecoderOutputBuffer, FfmpegVideoDecoderException>(
    Array(numInputBuffers) { DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_DIRECT) },
    Array(numOutputBuffers) { VideoDecoderOutputBuffer { /* temporary until createOutputBuffer populates */ } },
) {

    var outputMode: Int = C.VIDEO_OUTPUT_MODE_SURFACE_YUV
    private var nativeHandle: Long = 0
    private val outputMetadata = LongArray(4) // [width, height, slotIndex, pts]
    private var consecutiveDecodeErrors = 0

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

    public override fun releaseOutputBuffer(outputBuffer: VideoDecoderOutputBuffer) {
        val slot = outputBuffer.decoderPrivate
        if (slot >= 0) {
            if (nativeHandle != 0L) {
                nativeReleaseFrame(nativeHandle, slot)
            }
            outputBuffer.decoderPrivate = -1
        }
        super.releaseOutputBuffer(outputBuffer)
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
            consecutiveDecodeErrors = 0
        }

        if (inputBuffer.isEndOfStream) {
            outputBuffer.addFlag(C.BUFFER_FLAG_END_OF_STREAM)
            return null
        }

        val inputData: ByteBuffer? = inputBuffer.data
        val inputSize = inputData?.remaining() ?: 0
        val timeUs = inputBuffer.timeUs

        val result = nativeDecode(nativeHandle, inputData, inputSize, timeUs, outputMetadata)
        return when (result) {
            0 -> {
                val width = outputMetadata[0].toInt()
                val height = outputMetadata[1].toInt()
                val slot = outputMetadata[2].toInt()
                val pts = outputMetadata[3]
                outputBuffer.init(pts, outputMode, null)
                outputBuffer.width = width
                outputBuffer.height = height
                outputBuffer.format = format
                outputBuffer.decoderPrivate = slot
                consecutiveDecodeErrors = 0
                null
            }
            1 -> {
                outputBuffer.shouldBeSkipped = true
                null
            }
            2 -> {
                outputBuffer.addFlag(C.BUFFER_FLAG_END_OF_STREAM)
                null
            }
            else -> {
                consecutiveDecodeErrors++
                if (consecutiveDecodeErrors <= 60) {
                    outputBuffer.shouldBeSkipped = true
                    null
                } else {
                    FfmpegVideoDecoderException("FFmpeg native decode error: $result")
                }
            }
        }
    }

    fun renderToSurface(outputBuffer: VideoDecoderOutputBuffer, surface: Surface) {
        val slot = outputBuffer.decoderPrivate
        if (nativeHandle != 0L && slot >= 0 && surface.isValid) {
            nativeRenderToSurface(nativeHandle, surface, slot)
        }
    }

    fun clearSurface() {
        if (nativeHandle != 0L) {
            nativeClearSurface(nativeHandle)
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
        outputMetadata: LongArray,
    ): Int
    private external fun nativeRenderToSurface(handle: Long, surface: Surface, slot: Int): Int
    private external fun nativeClearSurface(handle: Long)
    private external fun nativeReleaseFrame(handle: Long, slot: Int)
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
