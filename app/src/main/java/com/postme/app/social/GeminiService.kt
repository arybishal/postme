package com.postme.app.social

import android.net.Uri
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Base64

class GeminiService(
    private val client: OkHttpClient,
    private val baseUrl: String = "https://generativelanguage.googleapis.com/v1beta"
) {

    suspend fun generatePost(apiKey: String, topic: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add your Gemini API key in Settings first."))
        }
        val prompt = buildString {
            append("Write an engaging, concise social media post")
            if (topic.isNotBlank()) append(" about: $topic")
            append(". Return only the post text without quotes or markdown headings.")
        }
        return generateText(apiKey, prompt)
    }

    suspend fun generateHashtags(apiKey: String, caption: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add your Gemini API key in Settings first."))
        }
        val prompt = "Generate 5 to 8 relevant, high-reach hashtags for this social media post. " +
            "Return only space-separated #hashtags:\n\n${caption.ifBlank { "social media marketing productivity" }}"
        return generateText(apiKey, prompt)
    }

    suspend fun generateImage(apiKey: String, prompt: String, outputDir: File): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add your Gemini API key in Settings first."))
        }
        val cleanPrompt = prompt.ifBlank { "Minimalist modern social media graphic" }
        val payload = buildJsonObject {
            put(
                "instances",
                JsonArray(listOf(buildJsonObject { put("prompt", cleanPrompt) }))
            )
            put(
                "parameters",
                buildJsonObject { put("sampleCount", 1) }
            )
        }.toString()

        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/models/imagen-3.0-generate-002:predict?key=${apiKey.trim()}")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code !in 200..299) {
            return Result.failure(IllegalStateException("Gemini image error ($code): ${resp.take(180)}"))
        }

        val json = HttpProviderHelper.parseJsonObject(resp)
        val b64 = json?.get("predictions")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("bytesBase64Encoded")?.jsonPrimitive?.content
            ?: return Result.failure(IllegalStateException("No image data returned by Gemini Imagen."))

        return runCatching {
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "gemini_${System.currentTimeMillis()}.png")
            file.writeBytes(Base64.getDecoder().decode(b64))
            Uri.fromFile(file).toString()
        }
    }

    private suspend fun generateText(apiKey: String, prompt: String): Result<String> {
        val payload = buildJsonObject {
            put(
                "contents",
                JsonArray(
                    listOf(
                        buildJsonObject {
                            put(
                                "parts",
                                JsonArray(listOf(buildJsonObject { put("text", prompt) }))
                            )
                        }
                    )
                )
            )
        }.toString()

        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code !in 200..299) {
            return Result.failure(IllegalStateException("Gemini error ($code): ${resp.take(180)}"))
        }

        val text = HttpProviderHelper.parseJsonObject(resp)
            ?.get("candidates")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("content")?.jsonObject
            ?.get("parts")?.jsonArray?.firstOrNull()
            ?.jsonObject?.get("text")?.jsonPrimitive?.content
            ?.trim()

        return if (!text.isNullOrBlank()) {
            Result.success(text)
        } else {
            Result.failure(IllegalStateException("Empty response from Gemini"))
        }
    }
}
