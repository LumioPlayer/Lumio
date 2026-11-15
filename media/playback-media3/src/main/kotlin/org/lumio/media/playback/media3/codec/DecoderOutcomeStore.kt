package org.lumio.media.playback.media3.codec

import android.content.Context
import androidx.media3.common.Format
import org.lumio.core.logging.LumioLog
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "DecoderOutcomeStore"

/**
 * Session memory of video formats that failed on this device's hardware decoder.
 *
 * - A format that failed once (unsupported *or* crashed mid-stream) is skipped by the hardware
 *   stage for the rest of the app process, so the failure is not repeated on every play. It is
 *   **not** persisted across restarts: a transient device glitch must not permanently downgrade
 *   playback to software.
 * - Scoped to the running process (session). Keyed by codec/profile/size/bucket bit depth.
 * - Cleared when the user explicitly forces hardware decoding again.
 */
internal class DecoderOutcomeStore @JvmOverloads constructor(
    private val clock: () -> Long = System::currentTimeMillis,
) {

    constructor(@Suppress("UNUSED_PARAMETER") context: Context) : this()

    private val failures = ConcurrentHashMap<String, Failure>()

    fun isHardwareKnownBad(key: String): Boolean {
        val failure = failures[key] ?: return false
        if (clock() - failure.atMs < TTL_MS) return true
        failures.remove(key)
        return false
    }

    /**
     * Remembers a hardware failure for [key]. Deliberately records failures at any position: a
     * hardware error that occurs mid-video is exactly the symptom this store exists to stop.
     */
    fun recordHardwareFailure(key: String, errorCode: String = "") {
        val previous = failures[key]
        val failure = Failure(
            atMs = clock(),
            errorCode = errorCode.ifBlank { previous?.errorCode.orEmpty() },
            count = (previous?.count ?: 0) + 1,
        )
        failures[key] = failure
        LumioLog.w(
            TAG,
            "Hardware decoder marked known-bad: key=$key, error=${failure.errorCode}, occurrences=${failure.count}",
        )
    }

    fun forget(key: String) {
        failures.remove(key)
    }

    fun clear() {
        failures.clear()
    }

    private data class Failure(val atMs: Long, val errorCode: String, val count: Int)

    companion object {
        const val TTL_MS = 10 * 60_000L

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
