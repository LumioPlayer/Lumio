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

                    val hdrProfiles = mutableListOf<String>()
                    caps.profileLevels?.forEach { pl ->
                        when {
                            mime.equals("video/hevc", ignoreCase = true) -> {
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10) hdrProfiles.add("HEVC Main 10")
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10) hdrProfiles.add("HDR10")
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus) hdrProfiles.add("HDR10+")
                            }
                            mime.equals("video/av01", ignoreCase = true) -> {
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10) hdrProfiles.add("AV1 Main 10")
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.AV1ProfileMain10HDR10) hdrProfiles.add("AV1 HDR10")
                            }
                            mime.equals("video/x-vnd.on2.vp9", ignoreCase = true) -> {
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2) hdrProfiles.add("VP9 Profile 2 (10-bit)")
                                if (pl.profile == MediaCodecInfo.CodecProfileLevel.VP9Profile2HDR) hdrProfiles.add("VP9 HDR")
                            }
                        }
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
                            supportedHdrProfiles = hdrProfiles.distinct(),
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
