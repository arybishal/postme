package com.postme.app

import com.postme.app.social.GeminiService
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeminiServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: GeminiService

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        service = GeminiService(OkHttpClient(), server.url("/").toString())
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun `generatePost returns parsed text`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"candidates":[{"content":{"parts":[{"text":"Shipped PostMe v1 today!"}]}}]}""")
        )
        val res = service.generatePost("fake-key", "launch")
        assertTrue(res.isSuccess)
        assertEquals("Shipped PostMe v1 today!", res.getOrNull())
    }

    @Test
    fun `generateHashtags fails cleanly when apiKey is blank`() = runTest {
        val res = service.generateHashtags("", "hello")
        assertTrue(res.isFailure)
    }

    @Test
    fun `listModels returns only generateContent models`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "models": [
                        {
                          "name": "models/gemini-2.5-flash",
                          "displayName": "Gemini 2.5 Flash",
                          "supportedGenerationMethods": ["generateContent"]
                        },
                        {
                          "name": "models/embedding-001",
                          "displayName": "Embedding 001",
                          "supportedGenerationMethods": ["embedContent"]
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )
        val res = service.listModels("fake-key")
        assertTrue(res.isSuccess)
        val models = res.getOrThrow()
        assertEquals(1, models.size)
        assertEquals("gemini-2.5-flash", models.first().id)
    }

    @Test
    fun `testModel hits selected model endpoint`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}""")
        )
        val res = service.testModel("fake-key", "gemini-2.5-flash")
        assertTrue(res.isSuccess)
        val req = server.takeRequest()
        assertTrue(req.path.orEmpty().contains("/models/gemini-2.5-flash:generateContent"))
    }
}
