package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class LinkedInProvider(
    private val client: OkHttpClient,
    private val apiBaseUrl: String = "https://api.linkedin.com"
) : SocialProvider {

    override val platform = PlatformType.LINKEDIN

    override val credentialFields = listOf(
        CredentialField("accessToken", "OAuth Access Token", "Paste LinkedIn OAuth 2.0 token (w_member_social)", isSecret = true),
        CredentialField("authorUrn", "Author URN (Optional)", "urn:li:person:... or urn:li:organization:... (leave blank for profile)")
    )

    override val setupInstructions =
        "LinkedIn Developers → Create App → Products: Share on LinkedIn + OpenID Connect → Auth > OAuth 2.0 tools → generate token with openid, profile, w_member_social."

    override val portalUrl = "https://www.linkedin.com/developers/apps"

    override val setupSteps = listOf(
        "Open LinkedIn Developers and create an App linked to your LinkedIn Page.",
        "Under Products, add Share on LinkedIn and Sign In with LinkedIn using OpenID Connect.",
        "Open Auth > OAuth 2.0 tools and generate a token with openid, profile, and w_member_social scopes.",
        "Paste the Access Token below (leave Author URN blank for personal profile, or enter urn:li:organization:ID for a Page)."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val token = credentials["accessToken"].orEmpty().trim()
        val customUrn = credentials["authorUrn"].orEmpty().trim()
        if (token.isBlank()) {
            return ConnectionTestResult(false, message = "LinkedIn Access Token is required")
        }

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/v2/userinfo")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code in 200..299) {
            val json = HttpProviderHelper.parseJsonObject(resp)
            val name = json?.get("name")?.jsonPrimitive?.content ?: "LinkedIn"
            return ConnectionTestResult(true, resolvedHandle = name, message = "Connected as $name")
        }
        if (customUrn.isNotBlank()) {
            return ConnectionTestResult(true, resolvedHandle = customUrn, message = "Saved with custom URN $customUrn")
        }
        return ConnectionTestResult(false, message = "LinkedIn error ($code): ${resp.take(160)}")
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val token = credentials["accessToken"].orEmpty().trim()
        if (token.isBlank()) {
            return PublishResult(false, message = "LinkedIn Access Token is missing")
        }

        val authorUrn = credentials["authorUrn"].orEmpty().trim().ifBlank {
            resolvePersonUrn(token)
                ?: return PublishResult(false, message = "Could not resolve LinkedIn profile URN. Enter Author URN manually.")
        }

        val shareCategory = if (!publicMediaUrl.isNullOrBlank()) "ARTICLE" else "NONE"
        val payload = buildJsonObject {
            put("author", authorUrn)
            put("lifecycleState", "PUBLISHED")
            put(
                "specificContent",
                buildJsonObject {
                    put(
                        "com.linkedin.ugc.ShareContent",
                        buildJsonObject {
                            put(
                                "shareCommentary",
                                buildJsonObject { put("text", text) }
                            )
                            put("shareMediaCategory", shareCategory)
                            if (!publicMediaUrl.isNullOrBlank()) {
                                put(
                                    "media",
                                    JsonArray(
                                        listOf(
                                            buildJsonObject {
                                                put("status", "READY")
                                                put("originalUrl", publicMediaUrl)
                                            }
                                        )
                                    )
                                )
                            }
                        }
                    )
                }
            )
            put(
                "visibility",
                buildJsonObject {
                    put("com.linkedin.ugc.MemberNetworkVisibility", "PUBLIC")
                }
            )
        }.toString()

        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/v2/ugcPosts")
            .header("Authorization", "Bearer $token")
            .header("X-Restli-Protocol-Version", "2.0.0")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        return if (code in 200..299) {
            val postId = HttpProviderHelper.parseJsonObject(resp)?.get("id")?.jsonPrimitive?.content
            PublishResult(true, remoteId = postId, message = "Published to LinkedIn")
        } else {
            PublishResult(false, message = "LinkedIn error ($code): ${resp.take(180)}")
        }
    }

    private suspend fun resolvePersonUrn(token: String): String? {
        val req = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/v2/userinfo")
            .header("Authorization", "Bearer $token")
            .get()
            .build()
        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code !in 200..299) return null
        val sub = HttpProviderHelper.parseJsonObject(resp)?.get("sub")?.jsonPrimitive?.content ?: return null
        return "urn:li:person:$sub"
    }
}
