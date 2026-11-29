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

data class GeminiModelInfo(
    val id: String,
    val displayName: String
)

class GeminiService(
    private val client: OkHttpClient,
    private val baseUrl: String = "https://generativelanguage.googleapis.com/v1beta"
) {

    suspend fun listModels(apiKey: String): Result<List<GeminiModelInfo>> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Enter your Gemini API key first."))
        }
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/models?key=${apiKey.trim()}")
            .get()
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code !in 200..299) {
            return Result.failure(IllegalStateException("Gemini models error ($code): ${resp.take(180)}"))
        }

        val root = HttpProviderHelper.parseJsonObject(resp)
            ?: return Result.failure(IllegalStateException("Invalid response from Gemini models API"))
        val modelsArray = root["models"]?.jsonArray
            ?: return Result.failure(IllegalStateException("No models returned by Gemini API"))

        val models = modelsArray.mapNotNull { el ->
            val obj = el.jsonObject
            val methods = obj["supportedGenerationMethods"]?.jsonArray
                ?.mapNotNull { it.jsonPrimitive.content }
                .orEmpty()
            if ("generateContent" !in methods) return@mapNotNull null

            val rawName = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val id = rawName.removePrefix("models/")
            val display = obj["displayName"]?.jsonPrimitive?.content ?: id
            GeminiModelInfo(id = id, displayName = display)
        }

        return if (models.isNotEmpty()) {
            Result.success(models)
        } else {
            Result.failure(IllegalStateException("No generateContent models available for this API key."))
        }
    }

    suspend fun testModel(apiKey: String, modelId: String): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Enter your Gemini API key first."))
        }
        if (modelId.isBlank()) {
            return Result.failure(IllegalStateException("Select a Gemini model to test."))
        }
        return generateText(
            apiKey = apiKey,
            prompt = "Reply with OK.",
            modelId = modelId
        )
    }

    suspend fun generatePost(
        apiKey: String,
        topic: String,
        modelId: String = DEFAULT_MODEL
    ): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add and test your Gemini API key in Account first."))
        }
        val prompt = buildString {
            append("Write an engaging, concise social media post")
            if (topic.isNotBlank()) append(" about: $topic")
            append(". Return only the post text without quotes or markdown headings.")
        }
        return generateText(apiKey, prompt, modelId)
    }

    suspend fun generateHashtags(
        apiKey: String,
        caption: String,
        modelId: String = DEFAULT_MODEL
    ): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add and test your Gemini API key in Account first."))
        }
        val prompt = "Analyze this social media caption and fetch 5 to 8 trending, high-reach, topic-relevant hashtags. " +
            "Return only space-separated #hashtags with no extra text:\n\n${caption.ifBlank { "social media marketing productivity" }}"
        return generateText(apiKey, prompt, modelId).map { raw ->
            raw.split(Regex("\\s+"))
                .map { it.trim().trimEnd(',', '.') }
                .filter { it.isNotBlank() }
                .map { if (it.startsWith("#")) it else "#$it" }
                .distinctBy { it.lowercase() }
                .take(8)
                .joinToString(" ")
        }
    }

    suspend fun generateImage(apiKey: String, prompt: String, outputDir: File): Result<String> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add your Gemini API key in Account first."))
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

    private suspend fun generateText(
        apiKey: String,
        prompt: String,
        modelId: String
    ): Result<String> {
        val cleanModel = modelId.removePrefix("models/").trim().ifBlank { DEFAULT_MODEL }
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
            .url("${baseUrl.trimEnd('/')}/models/$cleanModel:generateContent?key=${apiKey.trim()}")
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

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
    }
}
