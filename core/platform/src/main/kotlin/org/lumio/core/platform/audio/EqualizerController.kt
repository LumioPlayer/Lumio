package org.lumio.core.platform.audio

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import org.lumio.core.logging.LumioLog

private const val TAG = "EqualizerController"

/**
 * Represents a single frequency band in the audio equalizer.
 */
data class EqualizerBandModel(
    val index: Int,
    val centerFreqHz: Int,
    val formattedFreq: String,
    val levelMb: Int, // Millibels (-1500 to +1500)
    val formattedGain: String, // e.g. "+3 dB", "0 dB", "-4 dB"
    val minMb: Int = -1500,
    val maxMb: Int = 1500,
)

/**
 * UI State for the Equalizer sheet.
 */
data class EqualizerState(
    val isAvailable: Boolean = false,
    val isEnabled: Boolean = false,
    val currentPresetIndex: Int = -1, // -1 means Custom
    val presets: List<String> = emptyList(),
    val bands: List<EqualizerBandModel> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val loudnessGainMb: Int = 0, // 0 to 1200 mB (+12 dB Safe Audio Boost)
    val isDialogueClarityEnabled: Boolean = false,
    val isVolumeLevelingEnabled: Boolean = false,
)

/**
 * Manages native Android audio equalizer effect (`android.media.audiofx.Equalizer`).
 * Integrates directly with the active ExoPlayer audio session ID.
 * Updates in real-time, survives track changes and playback transitions,
 * and releases resources cleanly to avoid leaking audio sessions.
 */
@Singleton
class EqualizerController @Inject constructor() {

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    @Volatile
    private var nativeEqualizer: Equalizer? = null
    @Volatile
    private var nativeLoudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    private var currentSessionId: Int = 0

    // Cache user selections across session recreation
    private var cachedEnabled: Boolean = false
    private var cachedPresetIndex: Int = -1
    private val cachedBandLevels = mutableMapOf<Int, Int>()
    private var cachedLoudnessGainMb: Int = 0

    /**
     * Attach native equalizer to the specified Android audio session ID.
     */
    @Synchronized
    fun attachAudioSession(sessionId: Int) {
        if (sessionId <= 0) {
            LumioLog.d(TAG, "Invalid audio session: $sessionId. Releasing equalizer.")
            releaseNative()
            currentSessionId = 0
            _state.update { it.copy(isAvailable = false) }
            return
        }

        if (sessionId == currentSessionId && nativeEqualizer != null) {
            return
        }

        releaseNative()
        currentSessionId = sessionId

        try {
            val eq = Equalizer(0, sessionId).apply {
                enabled = cachedEnabled
            }
            nativeEqualizer = eq

            val minRange = try { eq.bandLevelRange[0].toInt() } catch (_: Throwable) { -1500 }
            val maxRange = try { eq.bandLevelRange[1].toInt() } catch (_: Throwable) { 1500 }
            val numBands = try { eq.numberOfBands.toInt() } catch (_: Throwable) { 0 }

            // Query native presets
            val presetList = mutableListOf<String>()
            val numPresets = try { eq.numberOfPresets.toInt() } catch (_: Throwable) { 0 }
            for (i in 0 until numPresets) {
                try {
                    presetList.add(eq.getPresetName(i.toShort()))
                } catch (_: Throwable) {
                    presetList.add("Preset $i")
                }
            }

            // Restore cached preset or custom levels
            if (cachedPresetIndex in 0 until numPresets) {
                try {
                    eq.usePreset(cachedPresetIndex.toShort())
                } catch (e: Throwable) {
                    LumioLog.w(TAG, "Failed to apply cached preset $cachedPresetIndex", e)
                }
            } else if (cachedBandLevels.isNotEmpty()) {
                cachedBandLevels.forEach { (bandIdx, levelMb) ->
                    if (bandIdx in 0 until numBands) {
                        try {
                            eq.setBandLevel(bandIdx.toShort(), levelMb.toShort())
                        } catch (e: Throwable) {
                            LumioLog.w(TAG, "Failed to apply cached level $levelMb to band $bandIdx", e)
                        }
                    }
                }
            }

            // Attach LoudnessEnhancer if available
            try {
                val le = android.media.audiofx.LoudnessEnhancer(sessionId).apply {
                    setTargetGain(cachedLoudnessGainMb)
                    enabled = cachedLoudnessGainMb > 0
                }
                nativeLoudnessEnhancer = le
            } catch (e: Throwable) {
                LumioLog.w(TAG, "LoudnessEnhancer not supported on this device/session: ${e.message}")
            }

            val bands = buildBandModels(eq, numBands, minRange, maxRange)

            _state.value = EqualizerState(
                isAvailable = true,
                isEnabled = try { eq.enabled } catch (_: Throwable) { false },
                currentPresetIndex = if (cachedPresetIndex in 0 until numPresets) cachedPresetIndex else -1,
                presets = presetList,
                bands = bands,
                minLevelMb = minRange,
                maxLevelMb = maxRange,
                loudnessGainMb = cachedLoudnessGainMb,
            )
            LumioLog.i(TAG, "Equalizer attached to session $sessionId with $numBands bands and ${presetList.size} presets.")
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to initialize native Equalizer on session $sessionId", e)
            releaseNative()
            _state.update { it.copy(isAvailable = false) }
        }
    }

    private fun buildBandModels(
        eq: Equalizer,
        numBands: Int,
        minRange: Int,
        maxRange: Int,
    ): List<EqualizerBandModel> {
        val bands = mutableListOf<EqualizerBandModel>()
        for (i in 0 until numBands) {
            try {
                val freqMh = eq.getCenterFreq(i.toShort())
                val freqHz = freqMh / 1000
                val formattedFreq = if (freqHz >= 1000) {
                    if (freqHz % 1000 == 0) "${freqHz / 1000} kHz" else "%.1f kHz".format(freqHz / 1000.0)
                } else {
                    "$freqHz Hz"
                }
                val level = eq.getBandLevel(i.toShort()).toInt()
                val gainDb = level / 100
                val formattedGain = if (gainDb > 0) "+${gainDb} dB" else "${gainDb} dB"

                bands.add(
                    EqualizerBandModel(
                        index = i,
                        centerFreqHz = freqHz,
                        formattedFreq = formattedFreq,
                        levelMb = level,
                        formattedGain = formattedGain,
                        minMb = minRange,
                        maxMb = maxRange,
                    ),
                )
            } catch (_: Throwable) {
                // Ignore failure for individual band query if native effect disconnected
            }
        }
        return bands
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        cachedEnabled = enabled
        try {
            nativeEqualizer?.enabled = enabled
            _state.update { it.copy(isEnabled = enabled) }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to toggle equalizer state", e)
        }
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        cachedBandLevels[bandIndex] = levelMb
        cachedPresetIndex = -1 // Switched to custom curve
        try {
            nativeEqualizer?.setBandLevel(bandIndex.toShort(), levelMb.toShort())
            _state.update { current ->
                val updatedBands = current.bands.map { band ->
                    if (band.index == bandIndex) {
                        val gainDb = levelMb / 100
                        val formattedGain = if (gainDb > 0) "+${gainDb} dB" else "${gainDb} dB"
                        band.copy(levelMb = levelMb, formattedGain = formattedGain)
                    } else band
                }
                current.copy(bands = updatedBands, currentPresetIndex = -1)
            }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to set band $bandIndex level to $levelMb", e)
        }
    }

    @Synchronized
    fun selectPreset(presetIndex: Int) {
        cachedPresetIndex = presetIndex
        cachedBandLevels.clear()
        try {
            val eq = nativeEqualizer ?: return
            eq.usePreset(presetIndex.toShort())

            val numBands = eq.numberOfBands.toInt()
            val minRange = eq.bandLevelRange[0].toInt()
            val maxRange = eq.bandLevelRange[1].toInt()
            val bands = buildBandModels(eq, numBands, minRange, maxRange)

            _state.update { it.copy(currentPresetIndex = presetIndex, bands = bands) }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to select preset $presetIndex", e)
        }
    }

    @Synchronized
    fun resetToFlat() {
        cachedPresetIndex = -1
        cachedBandLevels.clear()
        try {
            val eq = nativeEqualizer
            if (eq != null) {
                val numBands = eq.numberOfBands.toInt()
                for (i in 0 until numBands) {
                    eq.setBandLevel(i.toShort(), 0)
                }
                val minRange = eq.bandLevelRange[0].toInt()
                val maxRange = eq.bandLevelRange[1].toInt()
                val bands = buildBandModels(eq, numBands, minRange, maxRange)
                _state.update { it.copy(currentPresetIndex = -1, bands = bands) }
            } else {
                _state.update { current ->
                    val flatBands = current.bands.map {
                        it.copy(levelMb = 0, formattedGain = "0 dB")
                    }
                    current.copy(currentPresetIndex = -1, bands = flatBands)
                }
            }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to reset equalizer to flat", e)
        }
    }

    @Synchronized
    fun setDialogueClarity(enabled: Boolean) {
        if (!enabled) {
            resetToFlat()
            _state.update { it.copy(isDialogueClarityEnabled = false) }
            return
        }

        setEnabled(true)
        val bands = _state.value.bands
        val numBands = bands.size
        if (numBands == 0) return

        for (i in 0 until numBands) {
            val centerFreq = bands[i].centerFreqHz
            val targetLevel = when {
                centerFreq < 150 -> -300
                centerFreq in 800..4000 -> 450
                centerFreq > 4000 -> 150
                else -> 0
            }
            setBandLevel(i, targetLevel)
        }
        _state.update { it.copy(isDialogueClarityEnabled = true) }
    }

    @Synchronized
    fun setVolumeLeveling(enabled: Boolean) {
        _state.update { it.copy(isVolumeLevelingEnabled = enabled) }
        if (enabled) {
            setLoudnessGain(450) // Normalize and boost lower dynamics (+4.5 dB)
        } else {
            setLoudnessGain(0)
        }
    }

    @Synchronized
    fun setLoudnessGain(gainMb: Int) {
        cachedLoudnessGainMb = gainMb.coerceIn(0, 1200)
        try {
            val le = nativeLoudnessEnhancer
            if (le != null) {
                le.setTargetGain(cachedLoudnessGainMb)
                le.enabled = cachedLoudnessGainMb > 0
            }
            _state.update { it.copy(loudnessGainMb = cachedLoudnessGainMb) }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to set loudness gain to $gainMb", e)
        }
    }

    @Synchronized
    fun release() {
        releaseNative()
        currentSessionId = 0
        _state.update { it.copy(isAvailable = false) }
    }

    private fun releaseNative() {
        try {
            nativeEqualizer?.release()
        } catch (e: Throwable) {
            LumioLog.w(TAG, "Error releasing native equalizer: ${e.message}")
        }
        nativeEqualizer = null

        try {
            nativeLoudnessEnhancer?.release()
        } catch (e: Throwable) {
            LumioLog.w(TAG, "Error releasing native loudness enhancer: ${e.message}")
        }
        nativeLoudnessEnhancer = null
    }
}
