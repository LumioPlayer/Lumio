package org.lumio.media.decoder

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "DecoderCapabilityProbe"

data class CodecCapability(
    val name: String,
    val mimeType: String,
    val isHardwareAccelerated: Boolean,
    val isSoftwareOnly: Boolean,
    val maxSupportedWidth: Int,
    val maxSupportedHeight: Int,
    val maxSupportedFrameRate: Double,
    val supportedHdrProfiles: List<String>,
)

@Singleton
class DecoderCapabilityProbe @Inject constructor(
    @Dispatcher(AppDispatchers.Default) private val defaultDispatcher: CoroutineDispatcher,
) {
    suspend fun getAvailableDecoders(): List<CodecCapability> = withContext(defaultDispatcher) {
        val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
        val capabilities = mutableListOf<CodecCapability>()

        for (info in codecList.codecInfos) {
            if (info.isEncoder) continue

            for (mime in info.supportedTypes) {
                if (!mime.startsWith("video/") && !mime.startsWith("audio/")) continue

                try {
                    val caps = info.getCapabilitiesForType(mime)
                    val videoCaps = caps.videoCapabilities

                    val isHw = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        info.isHardwareAccelerated
                    } else {
                        !info.name.startsWith("OMX.google.") && !info.name.startsWith("c2.android.")
                    }

                    val isSw = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        info.isSoftwareOnly
                    } else {
                        info.name.startsWith("OMX.google.") || info.name.startsWith("c2.android.")
                    }

                    capabilities.add(
                        CodecCapability(
                            name = info.name,
                            mimeType = mime,
                            isHardwareAccelerated = isHw,
                            isSoftwareOnly = isSw,
                            maxSupportedWidth = videoCaps?.supportedWidths?.upper ?: 0,
                            maxSupportedHeight = videoCaps?.supportedHeights?.upper ?: 0,
                            maxSupportedFrameRate = videoCaps?.supportedFrameRates?.upper?.toDouble() ?: 0.0,
                            supportedHdrProfiles = emptyList(),
                        ),
                    )
                } catch (e: Exception) {
                    LumioLog.w(TAG, "Error probing codec ${info.name} for $mime: ${e.message}")
                }
            }
        }
        capabilities
    }

    suspend fun canHardwareDecode(mimeType: String, width: Int, height: Int): Boolean = withContext(defaultDispatcher) {
        val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
        for (info in codecList.codecInfos) {
            if (info.isEncoder) continue
            val isHw = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                !info.name.startsWith("OMX.google.") && !info.name.startsWith("c2.android.")
            }
            if (!isHw) continue

            for (mime in info.supportedTypes) {
                if (mime.equals(mimeType, ignoreCase = true)) {
                    val caps = try {
                        info.getCapabilitiesForType(mime)
                    } catch (e: Exception) {
                        null
                    } ?: continue

                    val videoCaps = caps.videoCapabilities
                    if (videoCaps != null) {
                        if (width <= 0 || height <= 0 || videoCaps.isSizeSupported(width, height)) {
                            return@withContext true
                        }
                    } else {
                        return@withContext true
                    }
                }
            }
        }
        false
    }
}
