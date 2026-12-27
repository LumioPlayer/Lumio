package org.lumio.media.playback.media3.codec

import android.media.MediaCodec
import androidx.media3.common.PlaybackException
import androidx.media3.decoder.DecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecRenderer
import org.lumio.core.model.playback.DecoderFailureKind
import org.lumio.native.ffmpeg.FfmpegVideoDecoderException

/**
 * Maps a [PlaybackException] to a [DecoderFailureKind], or `null` when the error is not a video
 * decoder problem (network, I/O, container, audio decoder, ...). Only genuine decoder failures may
 * trigger a decoder fallback; a network hiccup must never downgrade the decoder.
 */
internal object DecoderFailureClassifier {

    fun classify(error: PlaybackException): DecoderFailureKind? {
        val causes = generateSequence<Throwable>(error) { it.cause }.take(MAX_CAUSE_DEPTH).toList()

        // Audio decoder failures have their own recovery path.
        if (causes.any { it is MediaCodecRenderer.DecoderInitializationException && it.mimeType?.startsWith("audio/") == true }) {
            return null
        }

        when (error.errorCode) {
            PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED -> return DecoderFailureKind.TRANSIENT
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
            -> return if (causes.any(::isTransientCodecError)) DecoderFailureKind.TRANSIENT else DecoderFailureKind.UNSUPPORTED
            PlaybackException.ERROR_CODE_DECODING_FAILED ->
                return if (causes.any(::isTransientCodecError)) DecoderFailureKind.TRANSIENT else DecoderFailureKind.RUNTIME_FAILURE
        }

        // Generic error codes only count when a decoder is actually part of the cause chain.
        if (error.errorCode == PlaybackException.ERROR_CODE_UNSPECIFIED ||
            error.errorCode == PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK
        ) {
            if (causes.any(::isTransientCodecError)) return DecoderFailureKind.TRANSIENT
            if (causes.any(::isDecoderThrowable)) return DecoderFailureKind.RUNTIME_FAILURE
        }
        return null
    }

    private fun isTransientCodecError(throwable: Throwable): Boolean {
        if (throwable is MediaCodec.CodecException) {
            if (throwable.isTransient) return true
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M &&
                throwable.errorCode == MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE
            ) {
                return true
            }
            if (throwable.diagnosticInfo?.contains("INSUFFICIENT_RESOURCE", ignoreCase = true) == true) {
                return true
            }
        }
        val msg = throwable.message.orEmpty()
        if (msg.contains("ERROR_INSUFFICIENT_RESOURCE", ignoreCase = true) ||
            msg.contains("insufficient resource", ignoreCase = true) ||
            msg.contains("resource exhaustion", ignoreCase = true) ||
            (msg.contains("surface", ignoreCase = true) && msg.contains("invalid", ignoreCase = true))
        ) {
            return true
        }
        if (throwable is MediaCodecRenderer.DecoderInitializationException) {
            val diag = throwable.diagnosticInfo.orEmpty()
            if (diag.contains("INSUFFICIENT_RESOURCE", ignoreCase = true)) return true
        }
        return false
    }

    private fun isDecoderThrowable(throwable: Throwable): Boolean =
        throwable is MediaCodecRenderer.DecoderInitializationException ||
            throwable is MediaCodecDecoderException ||
            throwable is MediaCodec.CodecException ||
            throwable is DecoderException ||
            throwable is FfmpegVideoDecoderException

    private const val MAX_CAUSE_DEPTH = 8
}
