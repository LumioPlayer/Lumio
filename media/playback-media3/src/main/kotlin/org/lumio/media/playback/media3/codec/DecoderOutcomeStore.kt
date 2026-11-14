package org.lumio.media.playback.media3.codec

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.media3.common.Format
import java.util.concurrent.ConcurrentHashMap

/**
 * Ephemeral session cache remembering which video formats failed on the hardware decoder,
 * so the engine can avoid repeating failing decoders during the active playback session.
 *
 * - In-memory and non-blocking: Never persists locks across app restarts.
 * - Keyed by codec/profile/size bucket/bit depth.
 * - Expires within [TTL_MS] (10 minutes) and is explicitly cleared on media change or preference toggle.
 */
internal class DecoderOutcomeStore(
    private val prefs: SharedPreferences? = null,
    private val clock: () -> Long = System::currentTimeMillis,
    private val fingerprint: String = Build.FINGERPRINT.orEmpty(),
) {

    constructor(context: Context) : this(
        prefs = null,
    )

    private val failedTimestamps = ConcurrentHashMap<String, Long>()

    fun isHardwareKnownBad(key: String): Boolean {
        val failedAt = failedTimestamps[key] ?: return false
        if (clock() - failedAt < TTL_MS) {
            return true
        }
        failedTimestamps.remove(key)
        return false
    }

    fun recordHardwareFailure(key: String, hasSurface: Boolean = true, positionMs: Long = 0L) {
        if (!hasSurface || positionMs > 0L) return
        failedTimestamps[key] = clock()
    }

    fun forget(key: String) {
        failedTimestamps.remove(key)
    }

    fun clear() {
        failedTimestamps.clear()
    }

    companion object {
        const val FILE_NAME = "lumio_decoder_outcomes"
        const val TTL_MS = 30_000L // 30 seconds transient penalty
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
