package com.rafa.pro30banddsp.dsp

import com.rafa.pro30banddsp.BuildConfig
import com.rafa.pro30banddsp.model.AiEqResult
import com.rafa.pro30banddsp.model.DEFAULT_LIMITER_THRESHOLD_DB
import com.rafa.pro30banddsp.model.EQ_MAX_GAIN_DB
import com.rafa.pro30banddsp.model.EQ_MIN_GAIN_DB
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
 * Generator preset AI Smart EQ yang memanggil proxy server terpusat.
 * Gemini API key hanya disimpan di server dan tidak pernah ditanamkan ke APK.
 */
object AiEqPresetGenerator {
    suspend fun generatePreset(userPrompt: String): Result<AiEqResult> = withContext(Dispatchers.IO) {
        val proxyUrl = BuildConfig.AI_PROXY_URL.trim().trimEnd('/')
        if (proxyUrl.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("AI proxy belum dikonfigurasi untuk aplikasi ini.")
            )
        }

        val cleanedPrompt = userPrompt.trim()
        if (cleanedPrompt.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Masukkan deskripsi karakter suara terlebih dahulu.")
            )
        }

        val requestJson = JSONObject().apply {
            put("prompt", cleanedPrompt)
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL("$proxyUrl/api/ai-eq")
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
                return@withContext Result.failure(
                    RuntimeException("AI proxy mengembalikan HTTP $code.")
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
