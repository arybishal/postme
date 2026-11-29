package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class DevToProvider(
    private val client: OkHttpClient,
    private val apiBaseUrl: String = "https://dev.to/api"
) : SocialProvider {

    override val platform = PlatformType.DEV_TO

    override val credentialFields = listOf(
        CredentialField("apiKey", "Dev.to API Key", "Paste your Dev.to API Key", isSecret = true)
    )

    override val setupInstructions =
        "Dev.to → Settings → Extensions → DEV Community API Keys → Generate API Key."

    override val portalUrl = "https://dev.to/settings/extensions"

    override val setupSteps = listOf(
        "Sign in to Dev.to and open Settings > Extensions.",
        "Scroll to DEV Community API Keys and enter PostMe as the description.",
        "Click Generate API Key and paste the key below."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val apiKey = credentials["apiKey"].orEmpty().trim()
        if (apiKey.isBlank()) return ConnectionTestResult(false, message = "API Key is required")

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/users/me")
            .addHeader("api-key", apiKey)
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val username = HttpProviderHelper.parseJsonObject(resp)?.get("username")?.jsonPrimitive?.content
        return if (code in 200..299 && !username.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = "@$username", message = "Connected as @$username")
        } else {
            ConnectionTestResult(false, message = "Dev.to error ($code): ${resp.take(160)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val apiKey = credentials["apiKey"].orEmpty().trim()
        val lines = text.lines()
        val title = lines.firstOrNull()?.take(100)?.ifBlank { "New Post" } ?: "New Post"
        val bodyMarkdown = if (lines.size > 1) lines.drop(1).joinToString("\n").ifBlank { text } else text

        val payload = buildJsonObject {
            put(
                "article",
                buildJsonObject {
                    put("title", title)
                    put("body_markdown", bodyMarkdown)
                    put("published", true)
                }
            )
        }.toString()

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/articles")
            .addHeader("api-key", apiKey)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        val id = HttpProviderHelper.parseJsonObject(resp)?.get("id")?.jsonPrimitive?.content
        return if (code in 200..299) {
            PublishResult(true, remoteId = id, message = "Published to Dev.to")
        } else {
            PublishResult(false, message = "Dev.to error ($code): ${resp.take(180)}")
        }
    }
}
