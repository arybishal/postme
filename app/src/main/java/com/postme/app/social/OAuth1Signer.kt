package com.postme.app.social

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Generates RFC 5849 OAuth 1.0a Authorization headers (HMAC-SHA1)
 * so X (Twitter) developer keys work directly on-device without a backend.
 */
object OAuth1Signer {
    private val random = SecureRandom()

    fun buildAuthHeader(
        method: String,
        url: String,
        consumerKey: String,
        consumerSecret: String,
        accessToken: String,
        accessSecret: String,
        timestampSeconds: Long = System.currentTimeMillis() / 1000L,
        nonce: String = generateNonce()
    ): String {
        val oauthParams = sortedMapOf(
            "oauth_consumer_key" to consumerKey,
            "oauth_nonce" to nonce,
            "oauth_signature_method" to "HMAC-SHA1",
            "oauth_timestamp" to timestampSeconds.toString(),
            "oauth_token" to accessToken,
            "oauth_version" to "1.0"
        )

        val paramString = oauthParams.entries.joinToString("&") { (k, v) ->
            "${percentEncode(k)}=${percentEncode(v)}"
        }

        val baseString = listOf(
            method.uppercase(),
            percentEncode(url),
            percentEncode(paramString)
        ).joinToString("&")

        val signingKey = "${percentEncode(consumerSecret)}&${percentEncode(accessSecret)}"
        val mac = Mac.getInstance("HmacSHA1").apply {
            init(SecretKeySpec(signingKey.toByteArray(StandardCharsets.UTF_8), "HmacSHA1"))
        }
        val signature = Base64.getEncoder()
            .encodeToString(mac.doFinal(baseString.toByteArray(StandardCharsets.UTF_8)))

        val allParams = oauthParams + ("oauth_signature" to signature)
        val headerBody = allParams.entries.joinToString(", ") { (k, v) ->
            """${percentEncode(k)}="${percentEncode(v)}""""
        }
        return "OAuth $headerBody"
    }

    private fun generateNonce(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun percentEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
}
