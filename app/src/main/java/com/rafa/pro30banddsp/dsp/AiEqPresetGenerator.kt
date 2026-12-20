package com.rafa.pro30banddsp.dsp

import com.rafa.pro30banddsp.BuildConfig
import com.rafa.pro30banddsp.model.AiEqResult
import com.rafa.pro30banddsp.model.DEFAULT_LIMITER_THRESHOLD_DB
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.ISO_30_BAND_LABELS
import com.rafa.pro30banddsp.model.LIMITER_MAX_THRESHOLD_DB
import com.rafa.pro30banddsp.model.LIMITER_MIN_THRESHOLD_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MAX_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MIN_DB
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Generator preset AI Smart EQ ringan berbasis HttpURLConnection dan org.json
 * (tanpa dependensi SDK eksternal). Memanggil Gemini API menggunakan kunci kustom
 * dari SharedPreferences atau BuildConfig.GOOGLE_API_KEY hasil injeksi Gradle.
 * Aplikasi tetap berjalan 100% offline bila kunci belum diisi.
 */
object AiEqPresetGenerator {

    private const val ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    fun resolveEffectiveApiKey(customApiKey: String): String {
        val custom = customApiKey.trim()
        if (custom.isNotEmpty()) return custom
        return BuildConfig.GOOGLE_API_KEY.trim()
    }

    suspend fun generatePreset(
        userPrompt: String,
        customApiKey: String = ""
    ): Result<AiEqResult> = withContext(Dispatchers.IO) {
        val apiKey = resolveEffectiveApiKey(customApiKey)
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Google API Key belum diatur. Jalankan setup-api-key atau masukkan kunci pada kolom Pengaturan API Key di bawah."
                )
            )
        }

        val cleanedPrompt = userPrompt.trim()
        if (cleanedPrompt.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Masukkan deskripsi karakter suara terlebih dahulu.")
            )
        }

        val systemInstruction = """
            Anda adalah Senior Audio Mastering & DSP Engineer.
            Rancang kurva Equalizer 30-band ISO 1/3 oktaf untuk frekuensi:
            ${ISO_30_BAND_LABELS.joinToString(", ")} Hz.
            Balas HANYA JSON valid tanpa markdown dengan struktur:
            {
              "presetName": "string singkat",
              "description": "ringkasan 1 kalimat dalam Bahasa Indonesia",
              "bandGainsDb": [30 angka desimal antara -15.0 dan 15.0],
              "preAmpDb": angka desimal antara -12.0 dan 12.0 (turunkan bila ada boost besar untuk mencegah clipping),
              "limiterThresholdDb": angka desimal antara -12.0 dan 0.0 (rekomendasi aman -0.5 hingga -1.5)
            }
        """.trimIndent()

        val requestJson = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put("text", "Karakter suara yang diinginkan: $cleanedPrompt")
                        )
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.4)
                    put("responseMimeType", "application/json")
                }
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL("$ENDPOINT?key=$apiKey")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestJson.toString())
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (code !in 200..299) {
                return@withContext Result.failure(
                    RuntimeException("Gemini API mengembalikan HTTP $code. Periksa validitas Google API Key Anda.")
                )
            }

            val parsed = parseResponseJson(body)
            Result.success(parsed)
        } catch (t: Throwable) {
            Result.failure(
                RuntimeException("Gagal menghubungi AI Smart EQ: ${t.message ?: "kesalahan jaringan"}")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseResponseJson(rawResponse: String): AiEqResult {
        val root = JSONObject(rawResponse)
        val candidates = root.getJSONArray("candidates")
        val content = candidates.getJSONObject(0).getJSONObject("content")
        val parts = content.getJSONArray("parts")
        val text = parts.getJSONObject(0).getString("text").trim()

        val eqJson = JSONObject(text)
        val rawGains = eqJson.getJSONArray("bandGainsDb")
        if (rawGains.length() != 30) {
            throw IllegalStateException("Respons AI tidak mengembalikan tepat 30 nilai pita frekuensi.")
        }

        val gains = List(30) { idx ->
            rawGains.optDouble(idx, 0.0).toFloat().coerceIn(EQ_MIN_GAIN_DB, EQ_MAX_GAIN_DB)
        }
        val preAmp = eqJson.optDouble("preAmpDb", 0.0)
            .toFloat()
            .coerceIn(PRE_AMP_MIN_DB, PRE_AMP_MAX_DB)
        val limiter = eqJson.optDouble("limiterThresholdDb", DEFAULT_LIMITER_THRESHOLD_DB.toDouble())
            .toFloat()
            .coerceIn(LIMITER_MIN_THRESHOLD_DB, LIMITER_MAX_THRESHOLD_DB)

        return AiEqResult(
            presetName = eqJson.optString("presetName", "AI Custom Curve").ifBlank { "AI Custom Curve" },
            description = eqJson.optString("description", "Kurva EQ hasil generasi AI."),
            bandGainsDb = gains,
            preAmpDb = preAmp,
            limiterThresholdDb = limiter
        )
    }
}
