package com.postme.app.scheduler

import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.data.model.PostStatus
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class BulkParseResult(
    val posts: List<ScheduledPostEntity>,
    val errors: List<String>
)

/**
 * Parses bulk CSV rows into ScheduledPostEntity items.
 * Expected columns: content,scheduled_at_iso,platforms,media_url
 * - platforms: semicolon/pipe-separated platform IDs (e.g., "bluesky;mastodon;telegram") or "all"
 * - scheduled_at_iso: ISO-8601 instant (2026-12-01T14:30:00Z) or local datetime (2026-12-01T14:30)
 */
object BulkCsvParser {

    fun parse(
        csvText: String,
        availableAccounts: List<ChannelAccountEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BulkParseResult {
        val lines = csvText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return BulkParseResult(emptyList(), listOf("CSV input is empty"))
        }

        val startIndex = if (lines.first().lowercase().startsWith("content,")) 1 else 0
        val posts = mutableListOf<ScheduledPostEntity>()
        val errors = mutableListOf<String>()

        for (i in startIndex until lines.size) {
            val rowNum = i + 1
            val cols = parseCsvRow(lines[i])
            val content = cols.getOrNull(0)?.trim().orEmpty()
            if (content.isBlank()) {
                errors += "Row $rowNum: content is empty"
                continue
            }

            val timeRaw = cols.getOrNull(1)?.trim().orEmpty()
            val scheduledAt = parseTimestamp(timeRaw, zoneId)
            if (scheduledAt == null) {
                errors += "Row $rowNum: invalid timestamp '$timeRaw' (use 2026-12-01T14:30)"
                continue
            }

            val platformsRaw = cols.getOrNull(2)?.trim().orEmpty()
            val targetIds = resolveTargetAccountIds(platformsRaw, availableAccounts)
            if (targetIds.isEmpty()) {
                errors += "Row $rowNum: no matching enabled channel for '$platformsRaw'"
                continue
            }

            val mediaUrl = cols.getOrNull(3)?.trim()?.takeIf { it.isNotBlank() }
            val status = if (scheduledAt <= nowMillis) PostStatus.SCHEDULED else PostStatus.SCHEDULED
            posts += ScheduledPostEntity(
                content = content,
                mediaUri = mediaUrl,
                targetAccountIds = targetIds,
                scheduledAtMillis = scheduledAt,
                status = status
            )
        }

        return BulkParseResult(posts, errors)
    }

    private fun resolveTargetAccountIds(
        platformsRaw: String,
        accounts: List<ChannelAccountEntity>
    ): List<String> {
        val enabled = accounts.filter { it.isEnabled }
        if (platformsRaw.isBlank() || platformsRaw.equals("all", ignoreCase = true)) {
            return enabled.map { it.id }
        }
        val tokens = platformsRaw.split(";", "|").map { it.trim() }.filter { it.isNotEmpty() }
        val requestedPlatforms = tokens.mapNotNull { PlatformType.fromId(it) }.toSet()
        return enabled.filter { it.platform in requestedPlatforms }.map { it.id }
    }

    private fun parseTimestamp(raw: String, zoneId: ZoneId): Long? {
        if (raw.isBlank()) return null
        return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
            ?: runCatching {
                LocalDateTime.parse(raw).atZone(zoneId).toInstant().toEpochMilli()
            }.getOrNull()
    }

    internal fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var idx = 0
        while (idx < line.length) {
            val ch = line[idx]
            when {
                ch == '"' -> {
                    if (inQuotes && idx + 1 < line.length && line[idx + 1] == '"') {
                        current.append('"')
                        idx++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            idx++
        }
        result += current.toString()
        return result
    }
}
