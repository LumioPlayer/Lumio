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
                try {
                    audioManager.communicationDevice
                } catch (_: Throwable) {
                    null
                }
            } else null

            val isInternalSpeaker = { dev: AudioDeviceInfo ->
                dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dev.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE)
            }

            val hasInternalSpeaker = rawDevices.any(isInternalSpeaker)

            // Whitelist only genuine media output device types:
            // Discard internal virtual buses (TYPE_BUS, TYPE_AUX_LINE, TYPE_REMOTE_SUBMIX, TYPE_FM, TYPE_TELEPHONY, TYPE_BUILTIN_EARPIECE, unmapped OTHER)
            val isGenuineExternalMediaDevice: (AudioDeviceInfo) -> Boolean = { dev ->
                when (dev.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_USB_DEVICE,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> true

                    else -> {
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)) ||
                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                            dev.type == AudioDeviceInfo.TYPE_HEARING_AID)
                    }
                }
            }

            val externalDevices = rawDevices.filter(isGenuineExternalMediaDevice)
            val hasExternalAudio = externalDevices.isNotEmpty()

            val externalList = externalDevices.map { dev ->
                val type = when (dev.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> AudioDeviceType.WIRED_HEADPHONES

                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> AudioDeviceType.BLUETOOTH

                    AudioDeviceInfo.TYPE_USB_DEVICE,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> AudioDeviceType.USB

                    else -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                            (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                        ) {
                            AudioDeviceType.BLUETOOTH
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                            dev.type == AudioDeviceInfo.TYPE_HEARING_AID
                        ) {
                            AudioDeviceType.OTHER
                        } else {
                            AudioDeviceType.OTHER
                        }
                    }
                }

                val displayName = dev.productName?.toString()?.takeIf { it.isNotBlank() }
                    ?: when (type) {
                        AudioDeviceType.WIRED_HEADPHONES -> "Wired Headphones"
                        AudioDeviceType.BLUETOOTH -> "Bluetooth Audio Device"
                        AudioDeviceType.USB -> "USB Audio Device"
                        AudioDeviceType.OTHER -> "Audio Device (${dev.id})"
                        else -> "Audio Output"
                    }

                val isSelected = if (currentCommunication != null) {
                    dev.id == currentCommunication.id
                } else {
                    hasExternalAudio && type in listOf(AudioDeviceType.BLUETOOTH, AudioDeviceType.WIRED_HEADPHONES, AudioDeviceType.USB)
                }

                AudioOutputDevice(
                    id = dev.id,
                    name = displayName,
                    type = type,
                    isSelected = isSelected,
                )
            }.distinctBy { "${it.type}_${it.name}_${it.id}" }

            val resultList = mutableListOf<AudioOutputDevice>()
            if (hasInternalSpeaker || externalList.isEmpty()) {
                val isSpeakerSelected = if (currentCommunication != null) {
                    isInternalSpeaker(currentCommunication)
                } else {
                    !hasExternalAudio
                }
                resultList.add(
                    AudioOutputDevice(
                        id = 0,
                        name = "Phone Speaker",
                        type = AudioDeviceType.SPEAKER,
                        isSelected = isSpeakerSelected,
                    ),
                )
            }
            resultList.addAll(externalList)

            _availableDevices.value = resultList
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
        if (device.type == AudioDeviceType.SPEAKER || device.id == 0) {
            clearDeviceOverride()
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val rawDevices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                val target = rawDevices.firstOrNull { it.id == device.id }
                if (target != null) {
                    val available = audioManager.availableCommunicationDevices
                    if (available.any { it.id == target.id }) {
                        val ok = audioManager.setCommunicationDevice(target)
                        refreshDevices()
                        return ok
                    }
                }
            } catch (_: Throwable) {
                // Fail gracefully without crashing
            }
        }
        return false
    }

    fun clearDeviceOverride() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                audioManager.clearCommunicationDevice()
            } catch (_: Throwable) {}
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
