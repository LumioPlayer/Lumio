package org.lumio.native.ffmpeg

import androidx.media3.decoder.DecoderException

class FfmpegVideoDecoderException(
    message: String,
    cause: Throwable? = null,
) : DecoderException(message, cause)
