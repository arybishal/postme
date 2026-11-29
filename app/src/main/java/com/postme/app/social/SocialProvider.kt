package com.postme.app.social

import com.postme.app.data.model.PlatformType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import okhttp3.Request

data class CredentialField(
    val key: String,
    val label: String,
    val hint: String,
    val isSecret: Boolean = false,
    val defaultValue: String = ""
)

data class MediaPayload(
    val bytes: ByteArray,
    val mimeType: String,
    val fileName: String
)

data class ConnectionTestResult(
    val success: Boolean,
    val resolvedHandle: String? = null,
    val message: String
)

data class PublishResult(
    val success: Boolean,
    val remoteId: String? = null,
    val message: String
)

interface SocialProvider {
    val platform: PlatformType
    val credentialFields: List<CredentialField>
    val setupInstructions: String
    val setupSteps: List<String>
        get() = listOf(setupInstructions)
    val portalUrl: String?
        get() = null

    suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult

    suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload? = null,
        publicMediaUrl: String? = null
    ): PublishResult
}

object HttpProviderHelper {
    val json = Json { ignoreUnknownKeys = true }

    suspend fun execute(client: OkHttpClient, request: Request): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                response.code to body
            }
        }

    fun parseJsonObject(body: String): JsonObject? =
        runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
}
