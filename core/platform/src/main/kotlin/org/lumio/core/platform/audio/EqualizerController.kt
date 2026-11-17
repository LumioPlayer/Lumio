package org.lumio.core.platform.audio

import android.content.Context
import android.media.AudioManager
import dagger.hilt.android.qualifiers.ApplicationContext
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
    val bassBoostStrength: Int = 0, // 0 to 1000 (0% - 100%)
    val virtualizerStrength: Int = 0, // 0 to 1000 (0% - 100%)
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
class EqualizerController @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    @Volatile
    private var nativeEqualizer: Equalizer? = null
    @Volatile
    private var nativeLoudnessEnhancer: android.media.audiofx.LoudnessEnhancer? = null
    @Volatile
    private var nativeBassBoost: android.media.audiofx.BassBoost? = null
    @Volatile
    private var nativeVirtualizer: android.media.audiofx.Virtualizer? = null
    private var currentSessionId: Int = 0

    private val prefs: android.content.SharedPreferences? = try {
        context.getSharedPreferences("lumio_equalizer_prefs", Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }

    // Cache user selections across session recreation & app launch
    private var cachedEnabled: Boolean = false
    private var cachedPresetIndex: Int = -1
    private val cachedBandLevels = mutableMapOf<Int, Int>()
    private var cachedLoudnessGainMb: Int = 0
    private var isVolumeLevelingActive: Boolean = false
    private var cachedBassBoost: Int = 0
    private var cachedVirtualizer: Int = 0

    init {
        prefs?.let { p ->
            cachedEnabled = p.getBoolean("eq_enabled", false)
            cachedPresetIndex = p.getInt("eq_preset", -1)
            cachedLoudnessGainMb = p.getInt("eq_loudness_gain", 0)
            isVolumeLevelingActive = p.getBoolean("eq_volume_leveling", false)
            cachedBassBoost = p.getInt("eq_bass_boost", 0)
            cachedVirtualizer = p.getInt("eq_virtualizer", 0)
            val bandsStr = p.getString("eq_bands", null)
            if (!bandsStr.isNullOrBlank()) {
                bandsStr.split(";").forEach { pair ->
                    val parts = pair.split(":")
                    if (parts.size == 2) {
                        val b = parts[0].toIntOrNull()
                        val l = parts[1].toIntOrNull()
                        if (b != null && l != null) {
                            cachedBandLevels[b] = l
                        }
                    }
                }
            }
            _state.value = EqualizerState(
                isEnabled = cachedEnabled,
                currentPresetIndex = cachedPresetIndex,
                loudnessGainMb = cachedLoudnessGainMb,
                bassBoostStrength = cachedBassBoost,
                virtualizerStrength = cachedVirtualizer,
                isVolumeLevelingEnabled = isVolumeLevelingActive,
            )
        }
    }

    private fun savePreferences() {
        prefs?.edit()?.let { editor ->
            val bandsStr = cachedBandLevels.entries.joinToString(";") { "${it.key}:${it.value}" }
            editor.putBoolean("eq_enabled", cachedEnabled)
                .putInt("eq_preset", cachedPresetIndex)
                .putInt("eq_loudness_gain", cachedLoudnessGainMb)
                .putBoolean("eq_volume_leveling", isVolumeLevelingActive)
                .putInt("eq_bass_boost", cachedBassBoost)
                .putInt("eq_virtualizer", cachedVirtualizer)
                .putString("eq_bands", bandsStr)
                .apply()
        }
    }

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

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && (audioManager.mode == AudioManager.MODE_IN_CALL || audioManager.mode == AudioManager.MODE_IN_COMMUNICATION)) {
            LumioLog.w(TAG, "Audio hardware busy in communication/call mode (${audioManager.mode}); delaying equalizer attachment.")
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
                val le = android.media.audiofx.LoudnessEnhancer(sessionId)
                nativeLoudnessEnhancer = le
                applyEffectiveLoudnessGain()
            } catch (e: Throwable) {
                LumioLog.w(TAG, "LoudnessEnhancer not supported on this device/session: ${e.message}")
            }

            // Attach BassBoost if available
            try {
                val bb = android.media.audiofx.BassBoost(0, sessionId).apply {
                    if (strengthSupported) {
                        setStrength(cachedBassBoost.toShort())
                    }
                    enabled = cachedBassBoost > 0
                }
                nativeBassBoost = bb
            } catch (e: Throwable) {
                LumioLog.w(TAG, "BassBoost not supported: ${e.message}")
            }

            // Attach Virtualizer if available
            try {
                val virt = android.media.audiofx.Virtualizer(0, sessionId).apply {
                    if (strengthSupported) {
                        setStrength(cachedVirtualizer.toShort())
                    }
                    enabled = cachedVirtualizer > 0
                }
                nativeVirtualizer = virt
            } catch (e: Throwable) {
                LumioLog.w(TAG, "Virtualizer not supported: ${e.message}")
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
                bassBoostStrength = cachedBassBoost,
                virtualizerStrength = cachedVirtualizer,
                isVolumeLevelingEnabled = isVolumeLevelingActive,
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
            savePreferences()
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
            savePreferences()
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
            savePreferences()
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
            savePreferences()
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

    private fun applyEffectiveLoudnessGain() {
        val levelingGain = if (isVolumeLevelingActive) 450 else 0
        val effectiveGain = (cachedLoudnessGainMb + levelingGain).coerceIn(0, 2000)
        try {
            val le = nativeLoudnessEnhancer
            if (le != null) {
                le.setTargetGain(effectiveGain)
                le.enabled = effectiveGain > 0
            }
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to apply effective loudness gain $effectiveGain", e)
        }
    }

    @Synchronized
    fun setVolumeLeveling(enabled: Boolean) {
        isVolumeLevelingActive = enabled
        _state.update { it.copy(isVolumeLevelingEnabled = enabled) }
        applyEffectiveLoudnessGain()
        savePreferences()
    }

    @Synchronized
    fun setLoudnessGain(gainMb: Int, persist: Boolean = true) {
        cachedLoudnessGainMb = gainMb.coerceIn(0, 1200)
        applyEffectiveLoudnessGain()
        _state.update { it.copy(loudnessGainMb = cachedLoudnessGainMb) }
        if (persist) {
            savePreferences()
        }
    }

    @Synchronized
    fun setBassBoost(strength: Int) {
        cachedBassBoost = strength.coerceIn(0, 1000)
        try {
            val bb = nativeBassBoost
            if (bb != null) {
                if (bb.strengthSupported) {
                    bb.setStrength(cachedBassBoost.toShort())
                }
                bb.enabled = cachedBassBoost > 0
            }
            _state.update { it.copy(bassBoostStrength = cachedBassBoost) }
            savePreferences()
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to set bass boost to $strength", e)
        }
    }

    @Synchronized
    fun setVirtualizer(strength: Int) {
        cachedVirtualizer = strength.coerceIn(0, 1000)
        try {
            val virt = nativeVirtualizer
            if (virt != null) {
                if (virt.strengthSupported) {
                    virt.setStrength(cachedVirtualizer.toShort())
                }
                virt.enabled = cachedVirtualizer > 0
            }
            _state.update { it.copy(virtualizerStrength = cachedVirtualizer) }
            savePreferences()
        } catch (e: Throwable) {
            LumioLog.e(TAG, "Failed to set virtualizer to $strength", e)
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

        try {
            nativeBassBoost?.release()
        } catch (e: Throwable) {
            LumioLog.w(TAG, "Error releasing native bass boost: ${e.message}")
        }
        nativeBassBoost = null

        try {
            nativeVirtualizer?.release()
        } catch (e: Throwable) {
            LumioLog.w(TAG, "Error releasing native virtualizer: ${e.message}")
        }
        nativeVirtualizer = null
    }
}
