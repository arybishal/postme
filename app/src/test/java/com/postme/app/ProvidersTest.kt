package com.postme.app

import com.postme.app.social.providers.BlueskyProvider
import com.postme.app.social.providers.InstagramProvider
import com.postme.app.social.providers.TelegramProvider
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ProvidersTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun `bluesky testConnection and publish succeed`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"did":"did:plc:123","handle":"alice.bsky.social","accessJwt":"jwt123"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"did":"did:plc:123","handle":"alice.bsky.social","accessJwt":"jwt123"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"uri":"at://did:plc:123/app.bsky.feed.post/1"}""")
        )

        val provider = BlueskyProvider(client, server.url("/").toString())
        val creds = mapOf("handle" to "alice.bsky.social", "appPassword" to "xxxx")

        val testRes = provider.testConnection(creds)
        assertTrue(testRes.success)
        assertEquals("alice.bsky.social", testRes.resolvedHandle)

        val pubRes = provider.publish(creds, "Hello Bluesky")
        assertTrue(pubRes.success)
        assertEquals("at://did:plc:123/app.bsky.feed.post/1", pubRes.remoteId)
    }

    @Test
    fun `telegram publish sends message`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true,"result":{"message_id":42}}""")
        )
        val provider = TelegramProvider(client, server.url("/").toString())
        val res = provider.publish(
            mapOf("botToken" to "123:abc", "chatId" to "@chan"),
            "Hello Telegram"
        )
        assertTrue(res.success)
        assertEquals("42", res.remoteId)
    }

    @Test
    fun `instagram rejects publish without public media url`() = runTest {
        val provider = InstagramProvider(client, server.url("/").toString())
        val res = provider.publish(
            mapOf("igUserId" to "999", "accessToken" to "tok"),
            "Caption"
        )
        assertFalse(res.success)
    }
}
