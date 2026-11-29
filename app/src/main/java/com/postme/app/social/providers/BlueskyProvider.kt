package com.postme.app.social.providers

import com.postme.app.data.model.PlatformType
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.CredentialField
import com.postme.app.social.HttpProviderHelper
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import com.postme.app.social.SocialProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant

class BlueskyProvider(
    private val client: OkHttpClient,
    private val pdsBaseUrl: String = "https://bsky.social"
) : SocialProvider {

    override val platform = PlatformType.BLUESKY

    override val credentialFields = listOf(
        CredentialField("handle", "Bluesky Handle", "yourname.bsky.social"),
        CredentialField("appPassword", "App Password", "xxxx-xxxx-xxxx-xxxx", isSecret = true)
    )

    override val setupInstructions =
        "Bluesky → Settings → Privacy and Security → App Passwords → Add App Password."

    override val portalUrl = "https://bsky.app/settings/app-passwords"

    override val setupSteps = listOf(
        "Open Bluesky and go to Settings > Privacy and Security > App Passwords.",
        "Tap Add App Password, name it PostMe, and tap Next.",
        "Copy the generated xxxx-xxxx-xxxx-xxxx password (do not use your main password).",
        "Enter your full handle (e.g. yourname.bsky.social) and App Password below."
    )

    override suspend fun testConnection(credentials: Map<String, String>): ConnectionTestResult {
        val session = createSession(credentials)
            ?: return ConnectionTestResult(false, message = "Authentication failed. Check handle & app password.")
        return ConnectionTestResult(
            success = true,
            resolvedHandle = session.handle,
            message = "Connected as @${session.handle}"
        )
    }

    override suspend fun publish(
        credentials: Map<String, String>,
        text: String,
        media: MediaPayload?,
        publicMediaUrl: String?
    ): PublishResult {
        val session = createSession(credentials)
            ?: return PublishResult(false, message = "Bluesky login failed")

        val base = pdsBaseUrl.trimEnd('/')
        var uploadedBlob: JsonObject? = null
        if (media != null && media.mimeType.startsWith("image/")) {
            val blobReq = Request.Builder()
                .url("$base/xrpc/com.atproto.repo.uploadBlob")
                .addHeader("Authorization", "Bearer ${session.accessJwt}")
                .post(media.bytes.toRequestBody(media.mimeType.toMediaType()))
                .build()
            val (code, body) = HttpProviderHelper.execute(client, blobReq)
            if (code in 200..299) {
                uploadedBlob = HttpProviderHelper.parseJsonObject(body)?.get("blob")?.jsonObject
            }
        }

        val record = buildJsonObject {
            put("\$type", "app.bsky.feed.post")
            put("text", text)
            put("createdAt", Instant.now().toString())
            if (uploadedBlob != null) {
                put(
                    "embed",
                    buildJsonObject {
                        put("\$type", "app.bsky.embed.images")
                        put(
                            "images",
                            JsonArray(
                                listOf(
                                    buildJsonObject {
                                        put("alt", text.take(100))
                                        put("image", uploadedBlob)
                                    }
                                )
                            )
                        )
                    }
                )
            }
        }

        val payload = buildJsonObject {
            put("repo", session.did)
            put("collection", "app.bsky.feed.post")
            put("record", record)
        }.toString()

        val req = Request.Builder()
            .url("$base/xrpc/com.atproto.repo.createRecord")
            .addHeader("Authorization", "Bearer ${session.accessJwt}")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, body) = HttpProviderHelper.execute(client, req)
        val json = HttpProviderHelper.parseJsonObject(body)
        return if (code in 200..299) {
            PublishResult(true, remoteId = json?.get("uri")?.jsonPrimitive?.content, message = "Posted to Bluesky")
        } else {
            PublishResult(false, message = "Bluesky error ($code): ${body.take(180)}")
        }
    }

    private data class Session(val did: String, val handle: String, val accessJwt: String)

    private suspend fun createSession(credentials: Map<String, String>): Session? {
        val handle = credentials["handle"].orEmpty().trim()
        val password = credentials["appPassword"].orEmpty().trim()
        if (handle.isBlank() || password.isBlank()) return null

        val bodyJson = buildJsonObject {
            put("identifier", handle)
            put("password", password)
        }.toString()

        val req = Request.Builder()
            .url("${pdsBaseUrl.trimEnd('/')}/xrpc/com.atproto.server.createSession")
            .post(bodyJson.toRequestBody("application/json".toMediaType()))
            .build()

        val (code, resp) = HttpProviderHelper.execute(client, req)
        if (code !in 200..299) return null
        val json = HttpProviderHelper.parseJsonObject(resp) ?: return null
        val did = json["did"]?.jsonPrimitive?.content ?: return null
        val jwt = json["accessJwt"]?.jsonPrimitive?.content ?: return null
        val resolvedHandle = (json["handle"] as? JsonPrimitive)?.content ?: handle
        return Session(did, resolvedHandle, jwt)
    }
}
