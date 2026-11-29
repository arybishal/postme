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

class InstagramProvider(
    private val client: OkHttpClient,
    private val graphBaseUrl: String = "https://graph.facebook.com/v21.0"
) : SocialProvider {

    override val platform = PlatformType.INSTAGRAM

    override val credentialFields = listOf(
        CredentialField("igUserId", "IG Business User ID", "Numeric Instagram Professional Account ID"),
        CredentialField("accessToken", "Access Token", "Meta Access Token (instagram_content_publish)", isSecret = true)
    )

    override val setupInstructions =
        "Instagram Professional Account linked to a FB Page → Meta Graph API Token with instagram_basic & instagram_content_publish. Also configure Cloudinary in Settings for local image uploads."

    override val portalUrl = "https://developers.facebook.com/tools/explorer/"

    override val setupSteps = listOf(
        "Link your Instagram Professional (Business/Creator) account to a Facebook Page.",
        "In Meta Graph API Explorer, generate a token with instagram_basic and instagram_content_publish.",
        "Query /{page-id}?fields=instagram_business_account to copy your numeric IG Business User ID.",
        "Configure Cloudinary in PostMe Account tab if you want to upload local photos from your phone."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val igId = credentials["igUserId"].orEmpty().trim()
        val token = credentials["accessToken"].orEmpty().trim()
        if (igId.isBlank() || token.isBlank()) {
            return ConnectionTestResult(false, message = "IG User ID and Access Token are required")
        }
        val req = Request.Builder()
            .url("${graphBaseUrl.trimEnd('/')}/$igId?fields=username&access_token=$token")
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        val username = HttpProviderHelper.parseJsonObject(resp)?.get("username")?.jsonPrimitive?.content
        return if (code in 200..299 && !username.isNullOrBlank()) {
            ConnectionTestResult(true, resolvedHandle = "@$username", message = "Connected as @$username")
        } else {
            ConnectionTestResult(false, message = "Instagram error ($code): ${resp.take(180)}")
        }
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val igId = credentials["igUserId"].orEmpty().trim()
        val token = credentials["accessToken"].orEmpty().trim()
        val imageUrl = publicMediaUrl?.trim().orEmpty()
        if (imageUrl.isBlank()) {
            return PublishResult(
                false,
                message = "Instagram requires a public HTTPS image URL (attach an image + configure Cloudinary in Settings, or supply a media URL in CSV)."
            )
        }

        val base = graphBaseUrl.trimEnd('/')
        val createBody = buildJsonObject {
            put("image_url", imageUrl)
            put("caption", text)
            put("access_token", token)
        }.toString()

        val createReq = Request.Builder()
            .url("$base/$igId/media")
            .post(createBody.toRequestBody("application/json".toMediaType()))
            .build()

        val (cCode, cResp) = HttpProviderHelper.execute(client, createReq)
        val creationId = HttpProviderHelper.parseJsonObject(cResp)?.get("id")?.jsonPrimitive?.content
        if (cCode !in 200..299 || creationId.isNullOrBlank()) {
            return PublishResult(false, message = "IG container error ($cCode): ${cResp.take(180)}")
        }

        val publishBody = buildJsonObject {
            put("creation_id", creationId)
            put("access_token", token)
        }.toString()

        val publishReq = Request.Builder()
            .url("$base/$igId/media_publish")
            .post(publishBody.toRequestBody("application/json".toMediaType()))
            .build()

        val (pCode, pResp) = HttpProviderHelper.execute(client, publishReq)
        val publishedId = HttpProviderHelper.parseJsonObject(pResp)?.get("id")?.jsonPrimitive?.content
        return if (pCode in 200..299) {
            PublishResult(true, remoteId = publishedId, message = "Published to Instagram")
        } else {
            PublishResult(false, message = "IG publish error ($pCode): ${pResp.take(180)}")
        }
    }
}
