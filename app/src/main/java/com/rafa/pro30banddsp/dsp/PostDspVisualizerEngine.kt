package com.rafa.pro30banddsp.dsp

import android.media.audiofx.Visualizer
import android.util.Log
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pembaca spektrum FFT Post-DSP real-time menggunakan android.media.audiofx.Visualizer
 * pada Audio Session ID 0. Data FFT dipetakan secara logaritmik ke 30 batang EQ
 * dengan smooth decay dan peak-hold.
 */
class PostDspVisualizerEngine(
    private val onSpectrumUpdate: (levels: List<Float>, peaks: List<Float>) -> Unit
) {

    private var visualizer: Visualizer? = null
    private val smoothedLevels = FloatArray(BAR_COUNT) { 0f }
    private val peakHoldLevels = FloatArray(BAR_COUNT) { 0f }
    private val peakHoldFrames = IntArray(BAR_COUNT) { 0 }

    fun start(audioSessionId: Int = GlobalDsp30Engine.GLOBAL_AUDIO_SESSION_ID): Boolean {
        stop()
        return try {
            val captureSizeRange = Visualizer.getCaptureSizeRange()
            val targetSize = captureSizeRange[1].coerceAtMost(1024)
            val maxRate = Visualizer.getMaxCaptureRate()

            val vis = Visualizer(audioSessionId).apply {
                captureSize = targetSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            v: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) = Unit

                        override fun onFftDataCapture(
                            v: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft != null) {
                                processFft(fft)
                            }
                        }
                    },
                    (maxRate / 2).coerceAtLeast(1000),
                    false,
                    true
                )
                enabled = true
            }
            visualizer = vis
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Visualizer tidak dapat diaktifkan (pastikan izin RECORD_AUDIO): ${t.message}")
            false
        }
    }

    private fun processFft(fft: ByteArray) {
        val binCount = fft.size / 2
        if (binCount < 4) return

        val minLog = ln(1f)
        val maxLog = ln((binCount - 1).toFloat())

        for (bar in 0 until BAR_COUNT) {
            val tStart = bar.toFloat() / BAR_COUNT
            val tEnd = (bar + 1).toFloat() / BAR_COUNT
            val startBin = kotlin.math.exp(minLog + (maxLog - minLog) * tStart)
                .toInt()
                .coerceIn(1, binCount - 1)
            val endBin = kotlin.math.exp(minLog + (maxLog - minLog) * tEnd)
                .toInt()
                .coerceIn(startBin, binCount - 1)

            var maxMag = 0f
            for (k in startBin..endBin) {
                val real = fft[k * 2].toFloat()
                val imag = fft[k * 2 + 1].toFloat()
                val mag = hypot(real, imag) / 128f
                if (mag > maxMag) maxMag = mag
            }

            // Kompresi persepsi agar bar responsif di level rendah maupun tinggi
            val normalized = maxMag.coerceIn(0f, 1f).pow(0.62f)
            val current = smoothedLevels[bar]
            val next = if (normalized > current) {
                current + (normalized - current) * ATTACK_FACTOR
            } else {
                (current * DECAY_FACTOR).coerceAtLeast(0f)
            }
            smoothedLevels[bar] = next

            if (next >= peakHoldLevels[bar]) {
                peakHoldLevels[bar] = next
                peakHoldFrames[bar] = PEAK_HOLD_COUNT
            } else if (peakHoldFrames[bar] > 0) {
                peakHoldFrames[bar] -= 1
            } else {
                peakHoldLevels[bar] = (peakHoldLevels[bar] - PEAK_FALL_STEP).coerceAtLeast(next)
            }
        }

        onSpectrumUpdate(smoothedLevels.toList(), peakHoldLevels.toList())
    }

    fun stop() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Throwable) {
            // Aman diabaikan
        } finally {
            visualizer = null
        }
    }

    companion object {
        private const val TAG = "PostDspVisualizerEngine"
        private const val BAR_COUNT = 30
        private const val ATTACK_FACTOR = 0.72f
        private const val DECAY_FACTOR = 0.84f
        private const val PEAK_HOLD_COUNT = 10
        private const val PEAK_FALL_STEP = 0.018f
    }
}
