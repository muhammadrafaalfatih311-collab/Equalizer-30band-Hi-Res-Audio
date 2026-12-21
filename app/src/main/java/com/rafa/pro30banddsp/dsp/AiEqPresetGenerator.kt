package com.rafa.pro30banddsp.dsp

import com.rafa.pro30banddsp.model.AiEqResult
import com.rafa.pro30banddsp.model.DEFAULT_LIMITER_THRESHOLD_DB
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
import com.rafa.pro30banddsp.model.LIMITER_MAX_THRESHOLD_DB
import com.rafa.pro30banddsp.model.LIMITER_MIN_THRESHOLD_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MAX_DB
import com.rafa.pro30banddsp.model.PRE_AMP_MIN_DB
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object AiEqPresetGenerator {
    private const val GEMINI_ENDPOINT =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    suspend fun generatePreset(userPrompt: String, apiKey: String): Result<AiEqResult> =
        withContext(Dispatchers.IO) {
            val cleanedApiKey = apiKey.trim()
            if (cleanedApiKey.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "API key Google belum diatur. Isi kunci di dialog AI Smart EQ atau jalankan setup-api-key.sh. DSP tetap dapat digunakan offline."
                    )
                )
            }

            val cleanedPrompt = userPrompt.trim()
            if (cleanedPrompt.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Masukkan deskripsi karakter suara terlebih dahulu.")
                )
            }

            val requestJson = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put(
                                    "text",
                                    """
                                    Buat preset equalizer audio berdasarkan permintaan ini: $cleanedPrompt
                                    Kembalikan hanya JSON dengan properti presetName (string), description (string),
                                    bandGainsDb (array berisi tepat 30 angka dB), preAmpDb (angka dB),
                                    dan limiterThresholdDb (angka dB).
                                    """.trimIndent()
                                )
                            )
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().put("responseMimeType", "application/json")
                )
            }

            var connection: HttpURLConnection? = null
            try {
                val encodedKey = URLEncoder.encode(cleanedApiKey, Charsets.UTF_8.name())
                val url = URL("$GEMINI_ENDPOINT?key=$encodedKey")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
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
                    val message = runCatching {
                        JSONObject(body).getJSONObject("error").optString("message")
                    }.getOrNull().orEmpty()
                    return@withContext Result.failure(
                        RuntimeException(
                            if (message.isNotBlank()) "Gemini API: $message"
                            else "Gemini API mengembalikan HTTP $code."
                        )
                    )
                }

                val responseText = JSONObject(body)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                Result.success(parseResponseJson(responseText))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(
                    RuntimeException(
                        "Gagal menghubungi AI Smart EQ: ${e.message ?: "kesalahan jaringan"}"
                    )
                )
            } finally {
                connection?.disconnect()
            }
        }

    private fun parseResponseJson(rawResponse: String): AiEqResult {
        val eqJson = JSONObject(rawResponse)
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
