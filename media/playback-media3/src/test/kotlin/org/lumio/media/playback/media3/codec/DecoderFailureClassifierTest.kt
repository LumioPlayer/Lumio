package org.lumio.media.playback.media3.codec

import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.common.Format
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.lumio.core.model.playback.DecoderFailureKind
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DecoderFailureClassifierTest {

    private fun error(code: Int, cause: Throwable? = null) =
        PlaybackException("test", cause, code)

    private fun initException(mime: String) = MediaCodecRenderer.DecoderInitializationException(
        Format.Builder().setSampleMimeType(mime).build(),
        RuntimeException("init"),
        /* secureDecoderRequired = */ false,
        /* errorCode = */ -50_000,
    )

    @Test
    fun `capability errors are unsupported`() {
        listOf(
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
        ).forEach {
            assertThat(DecoderFailureClassifier.classify(error(it))).isEqualTo(DecoderFailureKind.UNSUPPORTED)
        }
    }

    @Test
    fun `decoding failure is a runtime failure`() {
        assertThat(DecoderFailureClassifier.classify(error(PlaybackException.ERROR_CODE_DECODING_FAILED)))
            .isEqualTo(DecoderFailureKind.RUNTIME_FAILURE)
    }

    @Test
    fun `resources reclaimed is transient`() {
        assertThat(DecoderFailureClassifier.classify(error(PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED)))
            .isEqualTo(DecoderFailureKind.TRANSIENT)
    }

    @Test
    fun `network and io errors never trigger a decoder fallback`() {
        listOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        ).forEach {
            assertThat(DecoderFailureClassifier.classify(error(it))).isNull()
        }
    }

    @Test
    fun `unspecified error without a decoder in the cause chain is not a decoder failure`() {
        assertThat(DecoderFailureClassifier.classify(error(PlaybackException.ERROR_CODE_UNSPECIFIED))).isNull()
        assertThat(
            DecoderFailureClassifier.classify(
                error(PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK, IllegalStateException("surface lost")),
            ),
        ).isNull()
    }

    @Test
    fun `unspecified error caused by a decoder is a runtime failure`() {
        assertThat(
            DecoderFailureClassifier.classify(
                error(PlaybackException.ERROR_CODE_UNSPECIFIED, initException("video/hevc")),
            ),
        ).isEqualTo(DecoderFailureKind.RUNTIME_FAILURE)
    }

    @Test
    fun `audio decoder failures are left to audio recovery`() {
        assertThat(
            DecoderFailureClassifier.classify(
                error(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, initException("audio/ac3")),
            ),
        ).isNull()
    }

    @Test
    fun `resume failure at decoder init is still a decoder failure`() {
        // Regression: a decoder init failure while resuming from a saved position used to be
        // treated as a bad seek point and retried from zero with the same codec.
        assertThat(
            DecoderFailureClassifier.classify(
                error(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, initException("video/hevc")),
            ),
        ).isEqualTo(DecoderFailureKind.UNSUPPORTED)
    }

    @Test
    fun `insufficient resources reported by the codec is transient`() {
        // The classifier matches the diagnostic on the the error message and the cause chain.
        val cause = MediaCodecDecoderException(
            IllegalStateException("start failed: ERROR_INSUFFICIENT_RESOURCE"),
            null as MediaCodecInfo?,
        )
        assertThat(
            DecoderFailureClassifier.classify(error(PlaybackException.ERROR_CODE_DECODING_FAILED, cause)),
        ).isEqualTo(DecoderFailureKind.TRANSIENT)
    }

    @Test
    fun `runtime codec failure mid-stream is not transient`() {
        val cause = MediaCodecDecoderException(
            IllegalStateException("decode failed (codec in state 0)"),
            null as MediaCodecInfo?,
        )
        assertThat(
            DecoderFailureClassifier.classify(error(PlaybackException.ERROR_CODE_DECODING_FAILED, cause)),
        ).isEqualTo(DecoderFailureKind.RUNTIME_FAILURE)
    }
}
