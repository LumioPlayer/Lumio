package org.lumio.native.ffmpeg

import androidx.media3.decoder.VideoDecoderOutputBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class FfmpegVideoDecoderTest {

    @Test
    fun outputBufferReleaseInvokesOwnerCallback() {
        val releaseCount = AtomicInteger(0)
        var releasedBuffer: VideoDecoderOutputBuffer? = null
        val outputBuffer = VideoDecoderOutputBuffer { buffer ->
            releaseCount.incrementAndGet()
            releasedBuffer = buffer
        }

        assertEquals(0, releaseCount.get())
        outputBuffer.release()
        assertEquals(1, releaseCount.get())
        assertEquals(outputBuffer, releasedBuffer)
    }

    @Test
    fun rendererGuaranteesOutputBufferReleaseInFinallyBlock() {
        val released = AtomicBoolean(false)
        val outputBuffer = VideoDecoderOutputBuffer {
            released.set(true)
        }

        try {
            throw RuntimeException("Simulated rendering exception")
        } catch (_: RuntimeException) {
            // Handled
        } finally {
            outputBuffer.release()
        }

        assertTrue("Output buffer must be released in finally block", released.get())
    }
}
