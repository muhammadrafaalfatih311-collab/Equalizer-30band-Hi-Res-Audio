package com.rafa.pro30banddsp.data

import android.content.Context
import android.content.SharedPreferences
import com.rafa.pro30banddsp.BuildConfig
import com.rafa.pro30banddsp.model.DEFAULT_LIMITER_THRESHOLD_DB
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.LIMITER_MAX_THRESHOLD_DB
import com.rafa.pro30banddsp.model.LIMITER_MIN_THRESHOLD_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MAX_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MIN_DB

/** Penyimpanan lokal ringan berbasis SharedPreferences untuk pengaturan DSP. */
class DspPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveMasterEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MASTER_ENABLED, enabled).apply()
    }

    fun getMasterEnabled(): Boolean = prefs.getBoolean(KEY_MASTER_ENABLED, true)

    fun saveBandGains(gains: List<Float>) {
        val serialized = gains.joinToString(",") {
            String.format("%.2f", it.coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB))
        }
        prefs.edit().putString(KEY_BAND_GAINS, serialized).apply()
    }

    fun getBandGains(): List<Float> {
        val raw = prefs.getString(KEY_BAND_GAINS, null) ?: return List(30) { 0f }
        val parsed = raw.split(",").mapNotNull { it.toFloatOrNull() }
        return if (parsed.size == 30) {
            parsed.map { it.coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB) }
        } else {
            List(30) { 0f }
        }
    }

    fun savePreAmpDb(gainDb: Float) {
        prefs.edit().putFloat(KEY_PRE_AMP_DB, gainDb.coerceIn(PRE_AMP_MIN_DB, PRE_AMP_MAX_DB)).apply()
    }

    fun getPreAmpDb(): Float =
        prefs.getFloat(KEY_PRE_AMP_DB, 0f).coerceIn(PRE_AMP_MIN_DB, PRE_AMP_MAX_DB)

    fun saveLimiterThresholdDb(thresholdDb: Float) {
        prefs.edit()
            .putFloat(
                KEY_LIMITER_THRESHOLD_DB,
                thresholdDb.coerceIn(LIMITER_MIN_THRESHOLD_DB, LIMITER_MAX_THRESHOLD_DB)
            )
            .apply()
    }

    fun getLimiterThresholdDb(): Float =
        prefs.getFloat(KEY_LIMITER_THRESHOLD_DB, DEFAULT_LIMITER_THRESHOLD_DB)
            .coerceIn(LIMITER_MIN_THRESHOLD_DB, LIMITER_MAX_THRESHOLD_DB)

    fun saveLimiterRatio(ratio: Float) {
        prefs.edit().putFloat(KEY_LIMITER_RATIO, ratio.coerceIn(10f, 100f)).apply()
    }

    fun getLimiterRatio(): Float = prefs.getFloat(KEY_LIMITER_RATIO, 20f).coerceIn(10f, 100f)

    fun saveActivePresetId(presetId: String) {
        prefs.edit().putString(KEY_ACTIVE_PRESET_ID, presetId).apply()
    }

    fun getActivePresetId(): String = prefs.getString(KEY_ACTIVE_PRESET_ID, "flat") ?: "flat"

    fun saveCustomGoogleApiKey(apiKey: String) {
        prefs.edit().putString(KEY_CUSTOM_GOOGLE_API_KEY, apiKey.trim()).apply()
    }

    fun getCustomGoogleApiKey(): String =
        prefs.getString(KEY_CUSTOM_GOOGLE_API_KEY, "")?.trim().orEmpty()

    fun getGoogleApiKey(): String =
        getCustomGoogleApiKey().takeIf { it.isNotEmpty() }
            ?: BuildConfig.GOOGLE_API_KEY.trim()

    companion object {
        private const val PREFS_NAME = "pro_30_band_global_dsp_prefs"
        private const val KEY_MASTER_ENABLED = "master_enabled"
        private const val KEY_BAND_GAINS = "band_gains_db"
        private const val KEY_PRE_AMP_DB = "pre_amp_db"
        private const val KEY_LIMITER_THRESHOLD_DB = "limiter_threshold_db"
        private const val KEY_LIMITER_RATIO = "limiter_ratio"
        private const val KEY_ACTIVE_PRESET_ID = "active_preset_id"
        private const val KEY_CUSTOM_GOOGLE_API_KEY = "custom_google_api_key"
    }
}
