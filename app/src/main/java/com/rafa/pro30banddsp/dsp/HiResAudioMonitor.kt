package com.rafa.pro30banddsp.dsp

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.rafa.pro30banddsp.model.OutputAudioFormat

/**
 * Memantau perangkat output audio aktif (USB DAC, Wired Headset, Bluetooth LDAC/aptX, Speaker)
 * serta mendeteksi kemampuan Hi-Res 24-bit / 192 kHz secara real-time.
 */
class HiResAudioMonitor(
    context: Context,
    private val onFormatChanged: (OutputAudioFormat) -> Unit
) {

    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var registered = false

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            onFormatChanged(inspectCurrentOutput())
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            onFormatChanged(inspectCurrentOutput())
        }
    }

    fun start() {
        if (registered) return
        registered = true
        audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
        onFormatChanged(inspectCurrentOutput())
    }

    fun stop() {
        if (!registered) return
        registered = false
        try {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
        } catch (_: Throwable) {
            // Aman diabaikan bila callback belum terpasang
        }
    }

    fun inspectCurrentOutput(): OutputAudioFormat {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val preferredDevice = selectHighestPriorityOutput(outputs) ?: return OutputAudioFormat()

        val sampleRates = preferredDevice.sampleRates
        val encodings = preferredDevice.encodings

        val maxSampleRate = when {
            sampleRates.contains(192_000) -> 192_000
            sampleRates.contains(176_400) -> 176_400
            sampleRates.contains(96_000) -> 96_000
            sampleRates.contains(88_200) -> 88_200
            sampleRates.contains(48_000) -> 48_000
            sampleRates.isNotEmpty() -> sampleRates.maxOrNull() ?: 48_000
            else -> 48_000
        }

        val supports24BitPacked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            encodings.contains(AudioFormat.ENCODING_PCM_24BIT_PACKED)
        } else {
            false
        }
        val supports32BitPacked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            encodings.contains(AudioFormat.ENCODING_PCM_32BIT)
        } else {
            false
        }
        val supportsFloat = encodings.contains(AudioFormat.ENCODING_PCM_FLOAT)

        val bitDepth = when {
            supports32BitPacked || supportsFloat -> 32
            supports24BitPacked -> 24
            else -> 16
        }

        val encodingLabel = when {
            supportsFloat -> "PCM FLOAT 32-BIT"
            supports32BitPacked -> "PCM 32-BIT"
            supports24BitPacked -> "PCM 24-BIT"
            else -> "PCM 16-BIT"
        }

        val isBt = preferredDevice.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                preferredDevice.type == AudioDeviceInfo.TYPE_BLE_HEADSET)

        val typeLabel = when (preferredDevice.type) {
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB DAC"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headset"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> if (maxSampleRate >= 96_000) "Bluetooth LDAC/aptX" else "Bluetooth A2DP"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker Internal"
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                preferredDevice.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            ) "LE Audio" else "Audio Output"
        }

        val isHiRes = maxSampleRate >= 96_000 || bitDepth >= 24
        val displayName = preferredDevice.productName?.toString()?.takeIf { it.isNotBlank() }
            ?: typeLabel

        return OutputAudioFormat(
            deviceName = displayName,
            deviceTypeLabel = typeLabel,
            sampleRateHz = maxSampleRate,
            bitDepth = bitDepth,
            encodingLabel = encodingLabel,
            isHiRes = isHiRes,
            isBluetoothHiRes = isBt && maxSampleRate >= 96_000
        )
    }

    private fun selectHighestPriorityOutput(devices: Array<AudioDeviceInfo>): AudioDeviceInfo? {
        if (devices.isEmpty()) return null
        val priorityOrder = listOf(
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_HDMI,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        )
        return devices.minByOrNull { device ->
            val idx = priorityOrder.indexOf(device.type)
            if (idx == -1) Int.MAX_VALUE else idx
        }
    }
}
