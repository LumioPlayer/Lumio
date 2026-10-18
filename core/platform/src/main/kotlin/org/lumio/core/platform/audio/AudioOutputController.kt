package org.lumio.core.platform.audio

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class AudioDeviceType {
    SPEAKER,
    WIRED_HEADPHONES,
    BLUETOOTH,
    USB,
    OTHER,
}

data class AudioOutputDevice(
    val id: Int,
    val name: String,
    val type: AudioDeviceType,
    val isSelected: Boolean = false,
)

@Singleton
class AudioOutputController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _availableDevices = MutableStateFlow<List<AudioOutputDevice>>(emptyList())
    val availableDevices: StateFlow<List<AudioOutputDevice>> = _availableDevices.asStateFlow()

    private val deviceCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                refreshDevices()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                refreshDevices()
            }
        }
    } else null

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && deviceCallback != null) {
            try {
                audioManager.registerAudioDeviceCallback(deviceCallback, null)
            } catch (_: Exception) {}
        }
        refreshDevices()
    }

    fun refreshDevices() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val rawDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val currentCommunication = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.communicationDevice
            } else null

            // Filter out non-media outputs like Earpiece (telephony call receiver)
            val filteredRaw = rawDevices.filter { dev ->
                dev.type != AudioDeviceInfo.TYPE_BUILTIN_EARPIECE &&
                dev.type != AudioDeviceInfo.TYPE_TELEPHONY
            }

            val hasExternalAudio = filteredRaw.any {
                it.type in listOf(
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_USB_DEVICE,
                )
            }

            val list = filteredRaw.map { dev ->
                val type = when (dev.type) {
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioDeviceType.SPEAKER

                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> AudioDeviceType.WIRED_HEADPHONES

                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                    AudioDeviceInfo.TYPE_BLE_HEADSET,
                    AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioDeviceType.BLUETOOTH

                    AudioDeviceInfo.TYPE_USB_DEVICE,
                    AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_USB_ACCESSORY -> AudioDeviceType.USB

                    else -> AudioDeviceType.OTHER
                }

                val displayName = dev.productName?.toString()?.takeIf { it.isNotBlank() }
                    ?: when (type) {
                        AudioDeviceType.SPEAKER -> "Phone Speaker"
                        AudioDeviceType.WIRED_HEADPHONES -> "Wired Headphones"
                        AudioDeviceType.BLUETOOTH -> "Bluetooth Audio Device"
                        AudioDeviceType.USB -> "USB Audio Device"
                        AudioDeviceType.OTHER -> "Audio Device (${dev.id})"
                    }

                val isSelected = if (currentCommunication != null) {
                    dev.id == currentCommunication.id
                } else if (hasExternalAudio) {
                    type in listOf(AudioDeviceType.BLUETOOTH, AudioDeviceType.WIRED_HEADPHONES, AudioDeviceType.USB)
                } else {
                    type == AudioDeviceType.SPEAKER
                }

                AudioOutputDevice(
                    id = dev.id,
                    name = displayName,
                    type = type,
                    isSelected = isSelected,
                )
            }.distinctBy { "${it.type}_${it.name}" }

            _availableDevices.value = list
        } else {
            _availableDevices.value = listOf(
                AudioOutputDevice(id = 0, name = "Default Speaker", type = AudioDeviceType.SPEAKER, isSelected = true),
            )
        }
    }

    fun getAudioDeviceInfoById(id: Int): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == id }
        }
        return null
    }

    fun selectDevice(device: AudioOutputDevice): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val rawDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val target = rawDevices.firstOrNull { it.id == device.id }
            if (target != null) {
                val ok = audioManager.setCommunicationDevice(target)
                refreshDevices()
                return ok
            }
        }
        return false
    }

    fun clearDeviceOverride() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioManager.clearCommunicationDevice()
            refreshDevices()
        }
    }

    fun openSoundSettings() {
        try {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }
}
