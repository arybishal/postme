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
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class TikTokProvider(
    private val client: OkHttpClient,
    private val apiBaseUrl: String = "https://open.tiktokapis.com"
) : SocialProvider {

    override val platform = PlatformType.TIKTOK

    override val credentialFields = listOf(
        CredentialField("accessToken", "OAuth Access Token", "TikTok Content Posting API token (video.publish)", isSecret = true)
    )

    override val setupInstructions =
        "TikTok for Developers → Create App → Enable Content Posting API (user.info.basic, video.publish) → Paste Access Token. Configure Cloudinary in Account for media URLs."

    override val portalUrl = "https://developers.tiktok.com/apps/"

    override val setupSteps = listOf(
        "Open TikTok for Developers and create a new App.",
        "Enable Login Kit and Content Posting API with scopes user.info.basic and video.publish.",
        "Authorize your account via OAuth and copy the User Access Token.",
        "Configure Cloudinary in PostMe's Account tab so local videos or photos get a public URL for TikTok."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val token = credentials["accessToken"].orEmpty().trim()
        if (token.isBlank()) {
            return ConnectionTestResult(false, message = "TikTok Access Token is required")
        }

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/v2/user/info/?fields=open_id,display_name,username")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code in 200..299) {
            val user = HttpProviderHelper.parseJsonObject(resp)
                ?.get("data")?.jsonObject
                ?.get("user")?.jsonObject
            val display = user?.get("username")?.jsonPrimitive?.content
                ?: user?.get("display_name")?.jsonPrimitive?.content
                ?: "TikTok"
            return ConnectionTestResult(true, resolvedHandle = "@${display.removePrefix("@")}", message = "Connected as @$display")
        }
        return ConnectionTestResult(false, message = "TikTok error ($code): ${resp.take(160)}")
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val token = credentials["accessToken"].orEmpty().trim()
        if (token.isBlank()) {
            return PublishResult(false, message = "TikTok Access Token is missing")
        }
        if (publicMediaUrl.isNullOrBlank()) {
            return PublishResult(
                false,
                message = "TikTok requires a public video or image URL. Attach media and configure Cloudinary in Account."
            )
        }

        val isImage = media?.mimeType?.startsWith("image/") == true ||
            publicMediaUrl.lowercase().let { it.endsWith(".jpg") || it.endsWith(".jpeg") || it.endsWith(".png") || it.endsWith(".webp") }

        val endpoint = if (isImage) {
            "${apiBaseUrl.trimEnd('/')}/v2/post/publish/content/init/"
        } else {
            "${apiBaseUrl.trimEnd('/')}/v2/post/publish/video/init/"
        }

        val payload = if (isImage) {
            buildJsonObject {
                put(
                    "post_info",
                    buildJsonObject {
                        put("title", text.take(90))
                        put("description", text.take(2200))
                        put("privacy_level", "PUBLIC_TO_EVERYONE")
                    }
                )
                put(
                    "source_info",
                    buildJsonObject {
                        put("source", "PULL_FROM_URL")
                        put("photo_cover_index", 0)
                        put("photo_images", JsonArray(listOf(JsonPrimitive(publicMediaUrl))))
                    }
                )
                put("post_mode", "DIRECT_POST")
                put("media_type", "PHOTO")
            }.toString()
        } else {
            buildJsonObject {
                put(
                    "post_info",
                    buildJsonObject {
                        put("title", text.take(2200))
                        put("privacy_level", "PUBLIC_TO_EVERYONE")
                    }
                )
                put(
                    "source_info",
                    buildJsonObject {
                        put("source", "PULL_FROM_URL")
                        put("video_url", publicMediaUrl)
                    }
                )
            }.toString()
        }

        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $token")
            .post(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        return if (code in 200..299) {
            val publishId = HttpProviderHelper.parseJsonObject(resp)
                ?.get("data")?.jsonObject
                ?.get("publish_id")?.jsonPrimitive?.content
            PublishResult(true, remoteId = publishId, message = "Published to TikTok")
        } else {
            PublishResult(false, message = "TikTok error ($code): ${resp.take(180)}")
        }
    }
}
