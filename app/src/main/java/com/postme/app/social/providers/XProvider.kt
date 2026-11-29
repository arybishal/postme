package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.OAuth1Signer
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class XProvider(
    private val client: OkHttpClient,
    private val apiBaseUrl: String = "https://api.twitter.com",
    private val uploadBaseUrl: String = "https://upload.twitter.com"
) : SocialProvider {

    override val platform = PlatformType.X_TWITTER

    override val credentialFields = listOf(
        CredentialField("apiKey", "API Key (Consumer Key)", "X Developer Portal Consumer Key", isSecret = true),
        CredentialField("apiSecret", "API Secret", "X Developer Portal Consumer Secret", isSecret = true),
        CredentialField("accessToken", "Access Token", "User Access Token", isSecret = true),
        CredentialField("accessSecret", "Access Token Secret", "User Access Token Secret", isSecret = true)
    )

    override val setupInstructions =
        "X Developer Portal → App → Keys and Tokens → generate Consumer Keys + Access Token & Secret with Read and Write permissions."

    override val portalUrl = "https://developer.x.com/en/portal/dashboard"

    override val setupSteps = listOf(
        "Open the X Developer Portal and select or create a Project and App.",
        "Under User authentication settings, enable OAuth 1.0a with Read and Write permissions.",
        "Go to Keys and Tokens and generate Consumer Keys (API Key & API Secret).",
        "Under Authentication Tokens, generate Access Token & Secret (must say Read and Write)."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val url = "${apiBaseUrl.trimEnd('/')}/2/users/me"
        val auth = sign("GET", url, credentials)
            ?: return ConnectionTestResult(false, message = "All 4 X OAuth 1.0a keys are required")

        val req = Request.Builder().url(url).addHeader("Authorization", auth).get().build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val username = HttpProviderHelper.parseJsonObject(resp)
            ?.get("data")?.jsonObject?.get("username")?.jsonPrimitive?.content
        return if (code in 200..299 && !username.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = "@$username", message = "Connected as @$username")
        } else {
            ConnectionTestResult(false, message = "X error ($code): ${resp.take(180)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        var mediaId: String? = null
        if (media != null && media.mimeType.startsWith("image/")) {
            val uploadUrl = "${uploadBaseUrl.trimEnd('/')}/1.1/media/upload.json"
            val uploadAuth = sign("POST", uploadUrl, credentials)
            if (uploadAuth != null) {
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("media", media.fileName, media.bytes.toRequestBody(media.mimeType.toMediaType()))
                    .build()
                val uploadReq = Request.Builder()
                    .url(uploadUrl)
                    .addHeader("Authorization", uploadAuth)
                    .post(multipart)
                    .build()
                val (mCode, mResp) = HttpProviderHelper.execute(client, uploadReq)
                if (mCode in 200..299) {
                    mediaId = HttpProviderHelper.parseJsonObject(mResp)?.get("media_id_string")?.jsonPrimitive?.content
                }
            }
        }

        val url = "${apiBaseUrl.trimEnd('/')}/2/tweets"
        val auth = sign("POST", url, credentials)
            ?: return PublishResult(false, message = "Missing X OAuth 1.0a credentials")

        val bodyJson = buildJsonObject {
            put("text", text)
            if (mediaId != null) {
                put(
                    "media",
                    buildJsonObject {
                        put("media_ids", JsonArray(listOf(JsonPrimitive(mediaId))))
                    }
                )
            }
        }.toString()

        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", auth)
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        val tweetId = HttpProviderHelper.parseJsonObject(resp)
            ?.get("data")?.jsonObject?.get("id")?.jsonPrimitive?.content
        return if (code in 200..299) {
            PublishResult(true, remoteId = tweetId, message = "Posted to X")
        } else {
            PublishResult(false, message = "X error ($code): ${resp.take(180)}")
        }
    }

    private fun sign(method: String, url: String, credentials: Map<String, String>): String? {
        val apiKey = credentials["apiKey"].orEmpty().trim()
        val apiSecret = credentials["apiSecret"].orEmpty().trim()
        val accessToken = credentials["accessToken"].orEmpty().trim()
        val accessSecret = credentials["accessSecret"].orEmpty().trim()
        if (apiKey.isBlank() || apiSecret.isBlank() || accessToken.isBlank() || accessSecret.isBlank()) {
            return null
        }
        return OAuth1Signer.buildAuthHeader(method, url, apiKey, apiSecret, accessToken, accessSecret)
    }
}
