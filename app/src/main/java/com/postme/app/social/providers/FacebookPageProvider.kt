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

class FacebookPageProvider(
    private val client: OkHttpClient,
    private val graphBaseUrl: String = "https://graph.facebook.com/v21.0"
) : SocialProvider {

    override val platform = PlatformType.FACEBOOK_PAGE

    override val credentialFields = listOf(
        CredentialField("pageId", "Page ID", "Numeric Facebook Page ID"),
        CredentialField("pageAccessToken", "Page Access Token", "Long-lived Page Access Token", isSecret = true)
    )

    override val setupInstructions =
        "Meta Graph API Explorer → Select your Page → generate a Page Access Token with pages_manage_posts & pages_read_engagement."

    override val portalUrl = "https://developers.facebook.com/tools/explorer/"

    override val setupSteps = listOf(
        "Open Meta Graph API Explorer and select your Meta App.",
        "Under User or Page, choose Get Page Access Token and select your Facebook Page.",
        "Add permissions pages_manage_posts and pages_read_engagement, then generate the token.",
        "Enter your numeric Page ID (from Page About > Page transparency) and Page Access Token."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val pageId = credentials["pageId"].orEmpty().trim()
        val token = credentials["pageAccessToken"].orEmpty().trim()
        if (pageId.isBlank() || token.isBlank()) {
            return ConnectionTestResult(false, message = "Page ID and Page Access Token are required")
        }
        val req = Request.Builder()
            .url("${graphBaseUrl.trimEnd('/')}/$pageId?fields=name&access_token=$token")
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val name = HttpProviderHelper.parseJsonObject(resp)?.get("name")?.jsonPrimitive?.content
        return if (code in 200..299 && !name.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = name, message = "Connected to Page: $name")
        } else {
            ConnectionTestResult(false, message = "Facebook error ($code): ${resp.take(180)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val pageId = credentials["pageId"].orEmpty().trim()
        val token = credentials["pageAccessToken"].orEmpty().trim()
        val base = graphBaseUrl.trimEnd('/')

        val req = if (media != null && media.mimeType.startsWith("image/")) {
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("caption", text)
                .addFormDataPart("access_token", token)
                .addFormDataPart("source", media.fileName, media.bytes.toRequestBody(media.mimeType.toMediaType()))
                .build()
            Request.Builder().url("$base/$pageId/photos").post(multipart).build()
        } else {
            val body = buildJsonObject {
                put("message", text)
                put("access_token", token)
            }.toString()
            Request.Builder()
                .url("$base/$pageId/feed")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
        }

        val (code, resp) = HttpProviderHelper.execute(client, req)
        val postId = HttpProviderHelper.parseJsonObject(resp)?.get("id")?.jsonPrimitive?.content
        return if (code in 200..299) {
            PublishResult(true, remoteId = postId, message = "Posted to Facebook Page")
        } else {
            PublishResult(false, message = "Facebook error ($code): ${resp.take(180)}")
        }
    }
}
