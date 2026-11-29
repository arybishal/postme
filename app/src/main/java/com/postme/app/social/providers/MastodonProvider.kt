package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class MastodonProvider(
    private val client: OkHttpClient
) : SocialProvider {

    override val platform = PlatformType.MASTODON

    override val credentialFields = listOf(
        CredentialField("instanceUrl", "Instance URL", "https://mastodon.social", defaultValue = "https://mastodon.social"),
        CredentialField("accessToken", "Access Token", "Paste token with write:statuses & write:media", isSecret = true)
    )

    override val setupInstructions =
        "Mastodon → Preferences → Development → New Application (scopes: read, write:statuses, write:media) → copy Your access token."

    override val setupSteps = listOf(
        "Open your Mastodon server (e.g. https://mastodon.social) in a browser.",
        "Go to Preferences > Development > New Application.",
        "Name the app PostMe and enable scopes: read, write:statuses, and write:media.",
        "Click Submit, open the created app, and copy Your access token."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val base = credentials["instanceUrl"].orEmpty().trim().trimEnd('/')
        val token = credentials["accessToken"].orEmpty().trim()
        if (base.isBlank() || token.isBlank()) {
            return ConnectionTestResult(false, message = "Instance URL and Access Token are required")
        }
        val req = Request.Builder()
            .url("$base/api/v1/accounts/verify_credentials")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val json = HttpProviderHelper.parseJsonObject(resp)
        val acct = json?.get("acct")?.jsonPrimitive?.content
        return if (code in 200..299 && !acct.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = "@$acct", message = "Connected as @$acct")
        } else {
            ConnectionTestResult(false, message = "Mastodon error ($code): ${resp.take(160)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val base = credentials["instanceUrl"].orEmpty().trim().trimEnd('/')
        val token = credentials["accessToken"].orEmpty().trim()
        var mediaId: String? = null

        if (media != null) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", media.fileName, media.bytes.toRequestBody(media.mimeType.toMediaType()))
                .build()
            val mediaReq = Request.Builder()
                .url("$base/api/v2/media")
                .addHeader("Authorization", "Bearer $token")
                .post(multipart)
                .build()
            val (mCode, mBody) = HttpProviderHelper.execute(client, mediaReq)
            if (mCode in 200..299) {
                mediaId = HttpProviderHelper.parseJsonObject(mBody)?.get("id")?.jsonPrimitive?.content
            }
        }

        val payload = buildJsonObject {
            put("status", text)
            if (mediaId != null) {
                put("media_ids", JsonArray(listOf(JsonPrimitive(mediaId))))
            }
        }.toString()

        val req = Request.Builder()
            .url("$base/api/v1/statuses")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        val json = HttpProviderHelper.parseJsonObject(resp)
        return if (code in 200..299) {
            PublishResult(true, remoteId = json?.get("id")?.jsonPrimitive?.content, message = "Posted to Mastodon")
        } else {
            PublishResult(false, message = "Mastodon error ($code): ${resp.take(180)}")
        }
    }
}
