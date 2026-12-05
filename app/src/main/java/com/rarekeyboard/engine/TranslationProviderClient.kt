package com.rarekeyboard.engine

import com.rarekeyboard.model.KeyboardLanguage
import com.rarekeyboard.model.TranslationProviderConfig
import com.rarekeyboard.model.TranslationProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TranslationProviderClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    suspend fun translate(
        text: String,
        source: KeyboardLanguage,
        target: KeyboardLanguage,
        config: TranslationProviderConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext Result.success("")
        if (source == target) return@withContext Result.success(text)
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Translation provider is not configured. Set an API endpoint in Translation Settings.")
            )
        }

        try {
            val jsonMediaType = "application/json; charset=utf-8".toMediaType()
            when (config.providerType) {
                TranslationProviderType.UNCONFIGURED -> {
                    Result.failure(IllegalStateException("Translation provider is not configured."))
                }

                TranslationProviderType.LIBRE_TRANSLATE -> {
                    val payload = JSONObject().apply {
                        put("q", text)
                        put("source", source.code)
                        put("target", target.code)
                        put("format", "text")
                        if (config.apiKey.isNotBlank()) {
                            put("api_key", config.apiKey)
                        }
                    }
                    val request = Request.Builder()
                        .url(config.endpointUrl)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("Translation HTTP ${response.code}: ${body.take(120)}")
                            )
                        }
                        val parsed = JSONObject(body)
                        val translated = parsed.optString("translatedText", "")
                        if (translated.isBlank()) {
                            Result.failure(IllegalStateException("Empty translation response from server"))
                        } else {
                            Result.success(translated)
                        }
                    }
                }

                TranslationProviderType.GOOGLE_CLOUD_TRANSLATE -> {
                    val base = config.endpointUrl.trimEnd('/')
                    val url = if (base.contains("?key=")) base else "$base?key=${config.apiKey}"
                    val payload = JSONObject().apply {
                        put("q", text)
                        put("source", source.code)
                        put("target", target.code)
                        put("format", "text")
                    }
                    val request = Request.Builder()
                        .url(url)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("Google Translate HTTP ${response.code}: ${body.take(120)}")
                            )
                        }
                        val parsed = JSONObject(body)
                        val translated = parsed
                            .optJSONObject("data")
                            ?.optJSONArray("translations")
                            ?.optJSONObject(0)
                            ?.optString("translatedText")
                            .orEmpty()
                        if (translated.isBlank()) {
                            Result.failure(IllegalStateException("Empty translation response"))
                        } else {
                            Result.success(translated)
                        }
                    }
                }

                TranslationProviderType.CUSTOM_HTTP -> {
                    val payload = JSONObject().apply {
                        put("text", text)
                        put("q", text)
                        put("source", source.code)
                        put("target", target.code)
                    }
                    val reqBuilder = Request.Builder()
                        .url(config.endpointUrl)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                    if (config.apiKey.isNotBlank()) {
                        reqBuilder.header("Authorization", "Bearer ${config.apiKey}")
                    }
                    httpClient.newCall(reqBuilder.build()).execute().use { response ->
                        val body = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            return@withContext Result.failure(
                                IllegalStateException("Translation HTTP ${response.code}: ${body.take(120)}")
                            )
                        }
                        val parsed = JSONObject(body)
                        val translated = parsed.optString("translatedText")
                            .ifBlank { parsed.optString("translation") }
                            .ifBlank { parsed.optString("text") }
                        if (translated.isBlank()) {
                            Result.failure(IllegalStateException("Translation response missing translatedText/translation/text"))
                        } else {
                            Result.success(translated)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
