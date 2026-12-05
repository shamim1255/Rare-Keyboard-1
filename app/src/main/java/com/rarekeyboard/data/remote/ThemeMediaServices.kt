package com.rarekeyboard.data.remote

import android.content.Context
import android.net.Uri
import com.rarekeyboard.model.CloudinaryConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class ThemeImageCacheManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val cacheDir: File
        get() = File(context.filesDir, "theme_cache").apply { if (!exists()) mkdirs() }

    fun getCachedFileIfExists(themeId: String): File? {
        val file = File(cacheDir, "${sanitizeFileName(themeId)}.img")
        return if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun downloadAndCache(themeId: String, imageUrl: String): Result<String> = withContext(Dispatchers.IO) {
        if (imageUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Theme image URL is empty"))
        }
        val target = File(cacheDir, "${sanitizeFileName(themeId)}.img")
        try {
            val req = Request.Builder().url(imageUrl).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Image download failed (HTTP ${resp.code})")
                    )
                }
                val bytes = resp.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty image body"))
                FileOutputStream(target).use { it.write(bytes) }
                Result.success(target.absolutePath)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyPickedUriToLocal(themeKey: String, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val target = File(cacheDir, "custom_${sanitizeFileName(themeKey)}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected photo"))
            Result.success(target.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
}

class CloudinaryUploader(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(40, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    /**
     * Uploads a local theme image file to Cloudinary using a restricted unsigned upload preset.
     * Private Cloudinary API secrets are NEVER stored in the APK.
     */
    suspend fun uploadImage(
        localFilePath: String,
        config: CloudinaryConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("Cloudinary upload is not configured (set cloud name & unsigned upload preset).")
            )
        }
        val file = File(localFilePath)
        if (!file.exists()) {
            return@withContext Result.failure(IllegalArgumentException("Local image file not found"))
        }
        try {
            val endpoint = "https://api.cloudinary.com/v1_1/${config.cloudName}/image/upload"
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", config.uploadPreset)
                .addFormDataPart("folder", config.folder)
                .addFormDataPart(
                    "file",
                    file.name,
                    file.readBytes().toRequestBody("image/*".toMediaType())
                )
                .build()

            val req = Request.Builder().url(endpoint).post(body).build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Cloudinary upload failed (${resp.code}): ${raw.take(140)}")
                    )
                }
                val json = JSONObject(raw)
                val secureUrl = json.optString("secure_url")
                if (secureUrl.isBlank()) {
                    Result.failure(IllegalStateException("Cloudinary response missing secure_url"))
                } else {
                    Result.success(secureUrl)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
