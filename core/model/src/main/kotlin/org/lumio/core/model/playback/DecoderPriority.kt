package org.lumio.core.model.playback

/**
 * The user's decoding preference (the *requested* mode).
 *
 * This is intent only. What is actually decoding is described by [ActiveDecoder], which can differ
 * when a fallback happened. Fallbacks never rewrite the requested mode.
 */
enum class DecoderPriority {
    /** Everyday default. Hardware first with automatic fallback to software. */
    AUTO,

    /** Strict hardware only (diagnostic / settings). */
    HARDWARE,

    /** Forced software decoding (CPU / native FFmpeg). */
    SOFTWARE,
    ;

    /** The opposite decoding stage for toggles. */
    val opposite: DecoderPriority
        get() = if (this == SOFTWARE) AUTO else SOFTWARE

    companion object {
        val Default: DecoderPriority = AUTO

        /**
         * Parses a persisted value, migrating legacy names.
         * - null -> AUTO
         * - "AUTO" -> AUTO
         * - "HARDWARE", "FORCE_HARDWARE", "FORCE_HARDWARE_PLUS" -> HARDWARE
         * - "SOFTWARE", "FORCE_SOFTWARE" -> SOFTWARE
         * - else -> AUTO
         */
        fun fromPersisted(raw: String?): DecoderPriority = when (raw) {
            null, "AUTO" -> AUTO
            "HARDWARE", "FORCE_HARDWARE", "FORCE_HARDWARE_PLUS" -> HARDWARE
            "SOFTWARE", "FORCE_SOFTWARE" -> SOFTWARE
            else -> AUTO
        }
    }
}
