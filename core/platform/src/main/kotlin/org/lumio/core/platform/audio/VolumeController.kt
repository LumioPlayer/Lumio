package org.lumio.core.platform.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Manages native Android media stream volume (AudioManager.STREAM_MUSIC).
 * Kept in perfect synchronization with hardware volume buttons, Bluetooth/headset output changes,
 * and in-app slider interaction.
 */
@Singleton
class VolumeController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val minVolume: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
        } else {
            0
        }

    private val maxVolume: Int
        get() = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    private val _volumeFraction = MutableStateFlow(getCurrentVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _isMuted = MutableStateFlow(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) <= minVolume)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var previousNonZeroVolume = 0.5f

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            syncVolume()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction("android.media.STREAM_DEVICES_CHANGED_ACTION")
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(volumeReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(volumeReceiver, filter)
            }
        } catch (e: Exception) {
            // Fallback if system restricts custom broadcasts
        }
        syncVolume()
    }

    fun syncVolume() {
        val frac = getCurrentVolumeFraction()
        _volumeFraction.value = frac
        _isMuted.value = frac <= 0.001f
        if (frac > 0.001f) {
            previousNonZeroVolume = frac
        }
    }

    private fun getCurrentVolumeFraction(): Float {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val min = minVolume
        val max = maxVolume
        val range = (max - min).coerceAtLeast(1)
        return ((current - min).toFloat() / range.toFloat()).coerceIn(0f, 1f)
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val min = minVolume
        val max = maxVolume
        val target = min + (clamped * (max - min)).roundToInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _volumeFraction.value = clamped
        _isMuted.value = clamped <= 0.001f
        if (clamped > 0.001f) {
            previousNonZeroVolume = clamped
        }
    }

    fun toggleMute() {
        if (_isMuted.value) {
            val restoreFrac = if (previousNonZeroVolume > 0.05f) previousNonZeroVolume else 0.4f
            setVolume(restoreFrac)
        } else {
            previousNonZeroVolume = _volumeFraction.value
            setVolume(0f)
        }
    }

    fun stepUp() {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
        syncVolume()
    }

    fun stepDown() {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
        syncVolume()
    }
}
