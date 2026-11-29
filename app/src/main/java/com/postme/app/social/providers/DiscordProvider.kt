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
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class DiscordProvider(
    private val client: OkHttpClient
) : SocialProvider {

    override val platform = PlatformType.DISCORD

    override val credentialFields = listOf(
        CredentialField("webhookUrl", "Webhook URL", "https://discord.com/api/webhooks/...", isSecret = true)
    )

    override val setupInstructions =
        "Discord Channel Settings → Integrations → Webhooks → New Webhook → Copy Webhook URL."

    override val setupSteps = listOf(
        "Open Discord and tap the gear icon (Edit Channel) on your target channel.",
        "Go to Integrations > Webhooks and tap New Webhook.",
        "Tap Copy Webhook URL and paste the full https://discord.com/api/webhooks/... link below."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val url = credentials["webhookUrl"].orEmpty().trim()
        if (!url.startsWith("http")) {
            return ConnectionTestResult(false, message = "Valid Discord Webhook URL is required")
        }
        val req = Request.Builder().url(url).get().build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val name = HttpProviderHelper.parseJsonObject(resp)?.get("name")?.jsonPrimitive?.content
        return if (code in 200..299) {
            ConnectionTestResult(true, resolvedHandle = name ?: "Discord Webhook", message = "Webhook verified")
        } else {
            ConnectionTestResult(false, message = "Discord error ($code): ${resp.take(160)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val url = credentials["webhookUrl"].orEmpty().trim()
        val payloadJson = buildJsonObject { put("content", text) }.toString()

        val req = if (media != null) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("payload_json", payloadJson)
                .addFormDataPart("files[0]", media.fileName, media.bytes.toRequestBody(media.mimeType.toMediaType()))
                .build()
            Request.Builder().url(url).post(multipart).build()
        } else {
            Request.Builder()
                .url(url)
                .post(payloadJson.toRequestBody("application/json".toMediaType()))
                .build()
        }

        val (code, resp) = HttpProviderHelper.execute(client, req)
        return if (code in 200..299) {
            PublishResult(true, message = "Posted to Discord")
        } else {
            PublishResult(false, message = "Discord error ($code): ${resp.take(180)}")
        }
    }
}
