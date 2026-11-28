package com.postme.app.social

import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Optional BYOK media uploader (Cloudinary unsigned preset) for platforms
 * like Instagram that strictly require a public HTTPS image/video URL.
 */
class MediaHostUploader(
    private val client: OkHttpClient,
    private val baseUrl: String = "https://api.cloudinary.com"
) {
    suspend fun uploadToCloudinary(
        cloudName: String,
        uploadPreset: String,
        media: MediaPayload
    ): Result<String> {
        if (cloudName.isBlank() || uploadPreset.isBlank()) {
            return Result.failure(
                IllegalStateException("Configure Cloudinary Cloud Name & Upload Preset in Settings for Instagram/public URL media.")
            )
        }
        val resourceType = if (media.mimeType.startsWith("video/")) "video" else "image"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset.trim())
            .addFormDataPart(
                "file",
                media.fileName,
                media.bytes.toRequestBody(media.mimeType.toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/v1_1/${cloudName.trim()}/$resourceType/upload")
            .post(body)
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, request)
        val json = HttpProviderHelper.parseJsonObject(resp)
        val secureUrl = json?.get("secure_url")?.jsonPrimitive?.content
        return if (code in 200..299 && !secureUrl.isNullOrBlank()) {
            Result.success(secureUrl)
        } else {
            val err = json?.get("error")?.toString() ?: resp.take(200)
            Result.failure(IllegalStateException("Media host upload failed ($code): $err"))
        }
    }
}
