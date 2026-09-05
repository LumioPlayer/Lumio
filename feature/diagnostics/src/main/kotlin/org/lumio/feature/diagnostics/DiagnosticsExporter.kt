package org.lumio.feature.diagnostics

import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import org.lumio.media.decoder.DecoderCapabilityProbe
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates an exportable diagnostic report with strictly redacted private data per ADR-010.
 * Media paths, URLs, account names, and device serials are SHA-256 hashed or anonymized.
 */
@Singleton
class DiagnosticsExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val decoderProbe: DecoderCapabilityProbe,
) {
    suspend fun generateRedactedReport(rawMediaPath: String? = null): String {
        val decoders = decoderProbe.getAvailableDecoders()

        return buildString {
            appendLine("=== LUMIO DIAGNOSTIC REPORT ===")
            appendLine("Generated: ${System.currentTimeMillis()}")
            appendLine("App Version: 1.0.0 (Play Store / Extended)")
            appendLine()
            appendLine("--- Device Information ---")
            appendLine("Manufacturer: ${Build.MANUFACTURER ?: "Generic"}")
            appendLine("Model: ${Build.MODEL ?: "Generic"}")
            appendLine("Android Version: ${Build.VERSION.RELEASE ?: "Unknown"} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Supported ABIs: ${Build.SUPPORTED_ABIS?.joinToString(", ") ?: "Unknown"}")
            appendLine()
            appendLine("--- Media Source (Anonymized per ADR-010) ---")
            if (rawMediaPath != null) {
                appendLine("Path SHA-256: ${hashString(rawMediaPath)}")
                appendLine("File Extension: ${rawMediaPath.substringAfterLast('.', "none")}")
            } else {
                appendLine("No active media item")
            }
            appendLine()
            appendLine("--- Hardware & Software Decoders (${decoders.size} probed) ---")
            decoders.forEach { d ->
                val type = if (d.isHardwareAccelerated) "HW" else if (d.isSoftwareOnly) "SW" else "DEFAULT"
                appendLine("[$type] ${d.name} -> ${d.mimeType} (Max: ${d.maxSupportedWidth}x${d.maxSupportedHeight} @ ${d.maxSupportedFrameRate}fps)")
            }
            appendLine()
            appendLine("=== END OF REPORT ===")
        }
    }

    private fun hashString(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
