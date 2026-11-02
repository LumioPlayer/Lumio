package org.lumio.core.model.playback

/**
 * The user's decoding preference (the *requested* mode).
 *
 * This is intent only. What is actually decoding is described by [ActiveDecoder], which can differ
 * when a fallback happened. Fallbacks never rewrite the requested mode.
 */
enum class DecoderPriority {
    /** Hardware (SoC) decoders. Falls back to software automatically unless strict decoding is on. */
    HARDWARE,

    /** Software decoders (platform software codecs and FFmpeg). */
    SOFTWARE,
    ;

    /** The other decoding stage. */
    val opposite: DecoderPriority
        get() = if (this == HARDWARE) SOFTWARE else HARDWARE

    companion object {
        val Default: DecoderPriority = HARDWARE

        /**
         * Parses a persisted value, migrating the legacy four-mode names
         * (`AUTO`, `FORCE_HARDWARE`, `FORCE_HARDWARE_PLUS`, `FORCE_SOFTWARE`).
         */
        fun fromPersisted(raw: String?): DecoderPriority = when (raw) {
            null -> Default
            "SOFTWARE", "FORCE_SOFTWARE" -> SOFTWARE
            else -> HARDWARE
        }
    }
}
