package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class TelegramProvider(
    private val client: OkHttpClient,
    private val apiBaseUrl: String = "https://api.telegram.org"
) : SocialProvider {

    override val platform = PlatformType.TELEGRAM

    override val credentialFields = listOf(
        CredentialField("botToken", "Bot Token", "123456:ABC-DEF...", isSecret = true),
        CredentialField("chatId", "Channel / Chat ID", "@mychannel or -1001234567890")
    )

    override val setupInstructions =
        "Create a bot with @BotFather, add it as an admin to your channel/group, and enter the Bot Token + @channel_username or numeric chat ID."

    override val portalUrl = "https://t.me/BotFather"

    override val setupSteps = listOf(
        "Open Telegram, search for @BotFather, and send /newbot.",
        "Follow the prompts to name your bot and copy the HTTP API Bot Token.",
        "Add the bot as an Administrator to your Telegram Channel or Group with Post Messages enabled.",
        "Enter @channel_username (public) or numeric chat ID (e.g. -1001234567890)."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val token = credentials["botToken"].orEmpty().trim()
        if (token.isBlank()) return ConnectionTestResult(false, message = "Bot token is required")

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/bot$token/getMe")
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val json = HttpProviderHelper.parseJsonObject(resp)
        val username = json?.get("result")?.jsonObject?.get("username")?.jsonPrimitive?.content
        return if (code in 200..299 && !username.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = "@$username", message = "Bot @$username verified")
        } else {
            ConnectionTestResult(false, message = "Telegram error ($code): ${resp.take(160)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val token = credentials["botToken"].orEmpty().trim()
        val chatId = credentials["chatId"].orEmpty().trim()
        val base = "${apiBaseUrl.trimEnd('/')}/bot$token"

        val req = if (media != null && media.mimeType.startsWith("image/")) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId)
                .addFormDataPart("caption", text.take(1024))
                .addFormDataPart("photo", media.fileName, media.bytes.toRequestBody(media.mimeType.toMediaType()))
                .build()
            Request.Builder().url("$base/sendPhoto").post(multipart).build()
        } else {
            val body = buildJsonObject {
                put("chat_id", chatId)
                put("text", text)
            }.toString()
            Request.Builder()
                .url("$base/sendMessage")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
        }

        val (code, resp) = HttpProviderHelper.execute(client, req)
        val json = HttpProviderHelper.parseJsonObject(resp)
        val msgId = json?.get("result")?.jsonObject?.get("message_id")?.jsonPrimitive?.content
        return if (code in 200..299) {
            PublishResult(true, remoteId = msgId, message = "Sent to Telegram")
        } else {
            PublishResult(false, message = "Telegram error ($code): ${resp.take(180)}")
        }
    }
}
