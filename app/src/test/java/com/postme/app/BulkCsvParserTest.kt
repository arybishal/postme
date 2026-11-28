package com.postme.app

import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.scheduler.BulkCsvParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class BulkCsvParserTest {

    private val accounts = listOf(
        ChannelAccountEntity(
            id = "acc-bsky",
            platform = PlatformType.BLUESKY,
            displayName = "Bsky",
            handle = "@me.bsky.social",
            isEnabled = true
        ),
        ChannelAccountEntity(
            id = "acc-tg",
            platform = PlatformType.TELEGRAM,
            displayName = "TG",
            handle = "@mychan",
            isEnabled = true
        ),
        ChannelAccountEntity(
            id = "acc-x-disabled",
            platform = PlatformType.X_TWITTER,
            displayName = "X",
            handle = "@x",
            isEnabled = false
        )
    )

    @Test
    fun `parses valid csv with quoted commas and platform filters`() {
        val csv = """
            content,scheduled_at_iso,platforms,media_url
            "Hello, world!",2026-12-01T14:30:00Z,bluesky;telegram,
            "Second post",2026-12-02T09:00,all,https://example.com/pic.jpg
        """.trimIndent()

        val result = BulkCsvParser.parse(csv, accounts, nowMillis = 0L, zoneId = ZoneOffset.UTC)
        assertTrue(result.errors.isEmpty())
        assertEquals(2, result.posts.size)
        assertEquals("Hello, world!", result.posts[0].content)
        assertEquals(listOf("acc-bsky", "acc-tg"), result.posts[0].targetAccountIds)
        assertEquals("https://example.com/pic.jpg", result.posts[1].mediaUri)
    }

    @Test
    fun `reports row errors for bad timestamp or missing enabled channel`() {
        val csv = """
            content,scheduled_at_iso,platforms,media_url
            "Bad time",not-a-date,bluesky,
            "Disabled channel",2026-12-01T14:30,x,
        """.trimIndent()

        val result = BulkCsvParser.parse(csv, accounts, nowMillis = 0L, zoneId = ZoneOffset.UTC)
        assertEquals(0, result.posts.size)
        assertEquals(2, result.errors.size)
    }
}
