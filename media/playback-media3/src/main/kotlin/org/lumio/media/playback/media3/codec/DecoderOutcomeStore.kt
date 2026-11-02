package org.lumio.media.playback.media3.codec

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.media3.common.Format

/**
 * Remembers which video formats failed on the hardware decoder of *this* device build, so the next
 * attempt can skip a decoder that is known not to work instead of failing again first.
 *
 * - Keyed by codec/profile/size bucket/bit depth, so one failing 10-bit stream does not disable
 *   hardware decoding for every stream of that codec.
 * - Entries expire ([TTL_MS]) so a transient failure is not permanent, and everything is discarded
 *   when the OS build fingerprint changes (a system update may fix or break decoders).
 * - Only ever consulted by the engine; it never changes the user's requested mode.
 */
internal class DecoderOutcomeStore(
    private val prefs: SharedPreferences,
    private val clock: () -> Long = System::currentTimeMillis,
    private val fingerprint: String = Build.FINGERPRINT.orEmpty(),
) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE),
    )

    fun isHardwareKnownBad(key: String): Boolean {
        ensureFingerprint()
        val failedAt = prefs.getLong(key, 0L)
        return failedAt > 0L && clock() - failedAt < TTL_MS
    }

    fun recordHardwareFailure(key: String) {
        ensureFingerprint()
        prefs.edit().putLong(key, clock()).apply()
    }

    fun forget(key: String) {
        if (prefs.contains(key)) prefs.edit().remove(key).apply()
    }

    private fun ensureFingerprint() {
        if (prefs.getString(FINGERPRINT_KEY, null) != fingerprint) {
            prefs.edit().clear().putString(FINGERPRINT_KEY, fingerprint).apply()
        }
    }

    companion object {
        const val FILE_NAME = "lumio_decoder_outcomes"
        const val TTL_MS = 3L * 24 * 60 * 60 * 1000
        private const val FINGERPRINT_KEY = "__fingerprint"

        fun keyFor(format: Format): String = keyFor(
            mimeType = format.sampleMimeType,
            codecs = format.codecs,
            width = format.width,
            height = format.height,
            bitDepth = format.colorInfo?.lumaBitdepth ?: Format.NO_VALUE,
        )

        fun keyFor(mimeType: String?, codecs: String?, width: Int, height: Int, bitDepth: Int): String {
            val profile = codecs?.split('.')?.take(2)?.joinToString(".").orEmpty()
            val pixels = if (width > 0 && height > 0) width.toLong() * height else 0L
            val size = when {
                pixels <= 0L -> "unknown"
                pixels <= 921_600L -> "sd"
                pixels <= 2_073_600L -> "fhd"
                pixels <= 8_294_400L -> "uhd"
                else -> "8k"
            }
            val depth = if (bitDepth > 0) bitDepth.toString() else "?"
            return "hw|${mimeType.orEmpty()}|$profile|$size|$depth"
        }
    }
}
