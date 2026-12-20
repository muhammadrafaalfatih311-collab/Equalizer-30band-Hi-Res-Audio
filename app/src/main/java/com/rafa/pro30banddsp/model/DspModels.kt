package com.rafa.pro30banddsp.model

import androidx.compose.runtime.Immutable

/**
 * Standar 30 pita frekuensi ISO 1/3 oktaf (25 Hz hingga 20 kHz).
 */
val ISO_30_BAND_FREQUENCIES_HZ: List<Float> = listOf(
    25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f, 200f,
    250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f, 2000f,
    2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
)

val ISO_30_BAND_LABELS: List<String> = listOf(
    "25", "31.5", "40", "50", "63", "80", "100", "125", "160", "200",
    "250", "315", "400", "500", "630", "800", "1k", "1.25k", "1.6k", "2k",
    "2.5k", "3.15k", "4k", "5k", "6.3k", "8k", "10k", "12.5k", "16k", "20k"
)

const val EQ_MIN_GAIN_DB = -15.0f
const val EQ_MAX_GAIN_DB = 15.0f
const val PRE_AMP_MIN_DB = -12.0f
const val PRE_AMP_MAX_DB = 12.0f
const val LIMITER_MIN_THRESHOLD_DB = -12.0f
const val LIMITER_MAX_THRESHOLD_DB = 0.0f
const val DEFAULT_LIMITER_THRESHOLD_DB = -0.5f

enum class EqEditorMode {
    SLIDERS,
    TOUCH_DRAW
}

@Immutable
data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val bandGainsDb: List<Float>,
    val preAmpDb: Float = 0f,
    val limiterThresholdDb: Float = DEFAULT_LIMITER_THRESHOLD_DB
)

@Immutable
data class OutputAudioFormat(
    val deviceName: String = "Speaker Internal",
    val deviceTypeLabel: String = "Speaker",
    val sampleRateHz: Int = 48_000,
    val bitDepth: Int = 16,
    val encodingLabel: String = "PCM 16-BIT",
    val isHiRes: Boolean = false,
    val isBluetoothHiRes: Boolean = false
) {
    val badgeText: String
        get() {
            val khz = if (sampleRateHz % 1000 == 0) {
                "${sampleRateHz / 1000} kHz"
            } else {
                String.format("%.1f kHz", sampleRateHz / 1000f)
            }
            return "$bitDepth-BIT / $khz"
        }
}

@Immutable
data class AiEqResult(
    val presetName: String,
    val description: String,
    val bandGainsDb: List<Float>,
    val preAmpDb: Float,
    val limiterThresholdDb: Float
)

@Immutable
data class DspUiState(
    val masterEnabled: Boolean = true,
    val bandGainsDb: List<Float> = List(30) { 0f },
    val preAmpDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = DEFAULT_LIMITER_THRESHOLD_DB,
    val limiterRatio: Float = 20f,
    val limiterActive: Boolean = false,
    val activePresetId: String = "flat",
    val editorMode: EqEditorMode = EqEditorMode.SLIDERS,
    val outputFormat: OutputAudioFormat = OutputAudioFormat(),
    val engineStatus: String = "Global Session 0 Aktif",
    val engineUsingFallback: Boolean = false,
    val visualizerGranted: Boolean = false,
    val visualizerLevels: List<Float> = List(30) { 0f },
    val visualizerPeaks: List<Float> = List(30) { 0f },
    val hasApiKey: Boolean = false
)

val BUILT_IN_PRESETS: List<EqPreset> = listOf(
    EqPreset(
        id = "flat",
        name = "Flat Reference",
        description = "Respon frekuensi netral 0.0 dB di seluruh 30 pita.",
        bandGainsDb = List(30) { 0f },
        preAmpDb = 0f,
        limiterThresholdDb = -0.5f
    ),
    EqPreset(
        id = "bass_boost",
        name = "Deep Bass",
        description = "Sub-bass dalam dengan punch bersih dan mid tetap seimbang.",
        bandGainsDb = listOf(
            6.5f, 7.0f, 6.8f, 6.0f, 5.0f, 4.0f, 2.8f, 1.8f, 0.8f, 0.0f,
            -0.5f, -0.5f, 0.0f, 0.0f, 0.3f, 0.5f, 0.8f, 1.0f, 1.0f, 1.2f,
            1.2f, 1.5f, 1.5f, 1.5f, 1.2f, 1.0f, 1.0f, 1.2f, 1.5f, 1.5f
        ),
        preAmpDb = -3.0f,
        limiterThresholdDb = -0.8f
    ),
    EqPreset(
        id = "vocal_clarity",
        name = "Vocal Clarity",
        description = "Fokus artikulasi vokal jernih dan pengurangan resonansi rendah.",
        bandGainsDb = listOf(
            -3.0f, -2.5f, -2.0f, -1.5f, -1.0f, -0.5f, -0.5f, -1.0f, -1.2f, -1.0f,
            -0.5f, 0.5f, 1.5f, 2.5f, 3.2f, 3.8f, 4.2f, 4.5f, 4.0f, 3.5f,
            3.0f, 2.5f, 2.0f, 1.5f, 1.5f, 1.8f, 2.0f, 1.8f, 1.5f, 1.0f
        ),
        preAmpDb = -1.5f,
        limiterThresholdDb = -0.5f
    ),
    EqPreset(
        id = "edm_club",
        name = "EDM Club",
        description = "Energy tinggi sub-bass dan kilau treble dengan vokal tetap terbaca.",
        bandGainsDb = listOf(
            7.0f, 7.5f, 7.0f, 5.5f, 4.2f, 2.8f, 1.2f, -0.5f, -1.2f, -1.5f,
            -1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 1.5f, 2.0f, 2.2f, 2.0f, 2.5f,
            3.0f, 3.5f, 4.2f, 4.8f, 5.2f, 5.5f, 5.8f, 5.2f, 4.5f, 3.8f
        ),
        preAmpDb = -4.0f,
        limiterThresholdDb = -0.6f
    ),
    EqPreset(
        id = "warm_acoustic",
        name = "Warm Acoustic",
        description = "Kehangatan gitar akustik dan timbre natural untuk headset.",
        bandGainsDb = listOf(
            1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 3.0f, 2.8f, 2.2f, 1.5f, 1.0f,
            0.5f, 0.2f, 0.0f, 0.2f, 0.5f, 0.8f, 1.0f, 1.2f, 1.5f, 1.5f,
            1.2f, 1.0f, 0.8f, 0.5f, 0.2f, -0.2f, -0.5f, -0.8f, -1.0f, -1.2f
        ),
        preAmpDb = -1.5f,
        limiterThresholdDb = -0.5f
    ),
    EqPreset(
        id = "v_shape",
        name = "Hi-Fi V-Shape",
        description = "Kontur klasik audiophile dengan rendah punchy dan udara atas luas.",
        bandGainsDb = listOf(
            5.0f, 5.5f, 5.2f, 4.5f, 3.8f, 2.8f, 1.8f, 0.8f, 0.0f, -0.8f,
            -1.5f, -2.0f, -2.2f, -2.0f, -1.8f, -1.2f, -0.5f, 0.2f, 1.0f, 1.8f,
            2.5f, 3.2f, 3.8f, 4.5f, 5.0f, 5.2f, 5.0f, 4.5f, 4.0f, 3.2f
        ),
        preAmpDb = -2.5f,
        limiterThresholdDb = -0.5f
    )
)

/**
 * Menghaluskan kurva 30 pita menggunakan kernel rata-rata tertimbang 5-tap.
 */
fun smoothEqCurve(gains: List<Float>): List<Float> {
    if (gains.size != 30) return gains
    return List(30) { index ->
        var weightedSum = 0f
        var weightTotal = 0f
        val weights = floatArrayOf(0.08f, 0.22f, 0.40f, 0.22f, 0.08f)
        for (offset in -2..2) {
            val target = (index + offset).coerceIn(0, 29)
            val w = weights[offset + 2]
            weightedSum += gains[target] * w
            weightTotal += w
        }
        (weightedSum / weightTotal).coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)
    }
}
