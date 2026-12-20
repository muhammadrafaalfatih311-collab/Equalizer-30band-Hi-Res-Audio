package com.rafa.pro30banddsp.dsp

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.util.Log
import com.rafa.pro30banddsp.model.DEFAULT_LIMITER_THRESHOLD_DB
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.ISO_30_BAND_FREQUENCIES_HZ
import com.rafa.pro30banddsp.model.LIMITER_MAX_THRESHOLD_DB
import com.rafa.pro30banddsp.model.LIMITER_MIN_THRESHOLD_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MAX_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MIN_DB
import kotlin.math.abs

/**
 * Engine DSP Global 30-Band berbasis Android native DynamicsProcessing (Audio Session ID 0).
 * Mencakup Post-EQ 30 pita standar ISO 1/3 oktaf, Pre-Amp Gain, serta Limiter anti-pecah.
 * Dilengkapi fallback Equalizer standar bila ROM/perangkat membatasi DynamicsProcessing session 0.
 */
class GlobalDsp30Engine {

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var fallbackEqualizer: Equalizer? = null

    private var currentGainsDb: FloatArray = FloatArray(BAND_COUNT) { 0f }
    private var currentPreAmpDb: Float = 0f
    private var currentLimiterThresholdDb: Float = DEFAULT_LIMITER_THRESHOLD_DB
    private var currentLimiterRatio: Float = 20f
    private var limiterEnabled: Boolean = true
    private var masterEnabled: Boolean = true

    var isUsingFallback: Boolean = false
        private set

    var statusMessage: String = "Belum diinisialisasi"
        private set

    fun initialize(audioSessionId: Int = GLOBAL_AUDIO_SESSION_ID) {
        release()
        try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                CHANNEL_COUNT,
                false, // preEqInUse
                0,     // preEqBandCount
                false, // mbcInUse
                0,     // mbcBandCount
                true,  // postEqInUse
                BAND_COUNT,
                true   // limiterInUse
            )
                .setPreferredFrameDuration(10.0f)
                .build()

            val dp = DynamicsProcessing(PRIORITY, audioSessionId, config).apply {
                for (bandIndex in 0 until BAND_COUNT) {
                    val cutoffFreq = computeUpperCutoffHz(bandIndex)
                    val band = DynamicsProcessing.EqBand(
                        true,
                        cutoffFreq,
                        currentGainsDb[bandIndex]
                    )
                    setPostEqBandAllChannelsTo(bandIndex, band)
                }

                setInputGainAllChannelsTo(currentPreAmpDb)
                setLimiterAllChannelsTo(buildLimiter())
                enabled = masterEnabled
            }

            dynamicsProcessing = dp
            isUsingFallback = false
            statusMessage = "Global Session $audioSessionId Aktif (DynamicsProcessing 30-Band)"
        } catch (t: Throwable) {
            Log.w(TAG, "DynamicsProcessing session $audioSessionId dibatasi, mencoba fallback: ${t.message}")
            initializeFallbackEqualizer(audioSessionId)
        }
    }

    private fun initializeFallbackEqualizer(audioSessionId: Int) {
        try {
            val eq = Equalizer(PRIORITY, audioSessionId).apply {
                enabled = masterEnabled
            }
            fallbackEqualizer = eq
            isUsingFallback = true
            statusMessage = "Mode Kompatibilitas (${eq.numberOfBands}-Band Fallback)"
            applyFallbackBands()
        } catch (t: Throwable) {
            Log.e(TAG, "Fallback Equalizer gagal: ${t.message}")
            isUsingFallback = true
            statusMessage = "Session Audio Dibatasi Perangkat (Preview Mode)"
        }
    }

    private fun computeUpperCutoffHz(bandIndex: Int): Float {
        if (bandIndex >= BAND_COUNT - 1) return 22_000f
        val current = ISO_30_BAND_FREQUENCIES_HZ[bandIndex]
        val next = ISO_30_BAND_FREQUENCIES_HZ[bandIndex + 1]
        return kotlin.math.sqrt(current * next)
    }

    private fun buildLimiter(): DynamicsProcessing.Limiter {
        return DynamicsProcessing.Limiter(
            limiterEnabled,
            true,                 // linkGroup
            0,                    // linkGroupIndex
            LIMITER_ATTACK_MS,    // attackTime = 1 ms
            LIMITER_RELEASE_MS,   // releaseTime = 50 ms
            currentLimiterRatio,  // ratio 10:1 hingga Limit (100:1)
            currentLimiterThresholdDb,
            0f                    // postGain
        )
    }

    fun setMasterEnabled(enabled: Boolean) {
        masterEnabled = enabled
        safeRun {
            dynamicsProcessing?.enabled = enabled
            fallbackEqualizer?.enabled = enabled
        }
    }

    fun setBandGain(index: Int, gainDb: Float) {
        if (index !in 0 until BAND_COUNT) return
        val clamped = gainDb.coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)
        currentGainsDb[index] = clamped
        safeRun {
            val dp = dynamicsProcessing
            if (dp != null) {
                val band = DynamicsProcessing.EqBand(
                    true,
                    computeUpperCutoffHz(index),
                    clamped
                )
                dp.setPostEqBandAllChannelsTo(index, band)
            } else {
                applyFallbackBands()
            }
        }
    }

    fun setAllBandGains(gainsDb: List<Float>) {
        if (gainsDb.size != BAND_COUNT) return
        for (i in 0 until BAND_COUNT) {
            currentGainsDb[i] = gainsDb[i].coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)
        }
        safeRun {
            val dp = dynamicsProcessing
            if (dp != null) {
                for (i in 0 until BAND_COUNT) {
                    val band = DynamicsProcessing.EqBand(
                        true,
                        computeUpperCutoffHz(i),
                        currentGainsDb[i]
                    )
                    dp.setPostEqBandAllChannelsTo(i, band)
                }
            } else {
                applyFallbackBands()
            }
        }
    }

    fun setPreAmpGain(gainDb: Float) {
        currentPreAmpDb = gainDb.coerceIn(PRE_AMP_MIN_DB, PRE_AMP_MAX_DB)
        safeRun {
            dynamicsProcessing?.setInputGainAllChannelsTo(currentPreAmpDb)
        }
    }

    fun setLimiterConfig(enabled: Boolean, thresholdDb: Float, ratio: Float) {
        limiterEnabled = enabled
        currentLimiterThresholdDb = thresholdDb.coerceIn(
            LIMITER_MIN_THRESHOLD_DB,
            LIMITER_MAX_THRESHOLD_DB
        )
        currentLimiterRatio = ratio.coerceIn(10f, 100f)
        safeRun {
            dynamicsProcessing?.setLimiterAllChannelsTo(buildLimiter())
        }
    }

    /**
     * Estimasi aktifnya proteksi limiter berdasarkan headroom puncak EQ + Pre-Amp terhadap threshold.
     */
    fun isLimiterLikelyEngaging(): Boolean {
        if (!masterEnabled || !limiterEnabled) return false
        val maxBoost = currentGainsDb.maxOrNull() ?: 0f
        val estimatedPeakDb = maxBoost + currentPreAmpDb
        return estimatedPeakDb > currentLimiterThresholdDb
    }

    private fun applyFallbackBands() {
        val eq = fallbackEqualizer ?: return
        val numBands = eq.numberOfBands.toInt()
        val levelRange = eq.bandLevelRange
        val minMb = levelRange[0].toFloat()
        val maxMb = levelRange[1].toFloat()

        for (b in 0 until numBands) {
            val centerFreqHz = eq.getCenterFreq(b.toShort()) / 1000f
            val nearestIdx = ISO_30_BAND_FREQUENCIES_HZ.indices.minByOrNull { idx ->
                abs(ISO_30_BAND_FREQUENCIES_HZ[idx] - centerFreqHz)
            } ?: 0
            val gainMb = (currentGainsDb[nearestIdx] * 100f).coerceIn(minMb, maxMb)
            eq.setBandLevel(b.toShort(), gainMb.toInt().toShort())
        }
    }

    private inline fun safeRun(block: () -> Unit) {
        try {
            block()
        } catch (t: Throwable) {
            Log.w(TAG, "Operasi audio DSP dilewati: ${t.message}")
        }
    }

    fun release() {
        safeRun { dynamicsProcessing?.release() }
        safeRun { fallbackEqualizer?.release() }
        dynamicsProcessing = null
        fallbackEqualizer = null
    }

    companion object {
        private const val TAG = "GlobalDsp30Engine"
        const val GLOBAL_AUDIO_SESSION_ID = 0
        const val BAND_COUNT = 30
        private const val CHANNEL_COUNT = 2
        private const val PRIORITY = 100
        private const val LIMITER_ATTACK_MS = 1.0f
        private const val LIMITER_RELEASE_MS = 50.0f
    }
}
