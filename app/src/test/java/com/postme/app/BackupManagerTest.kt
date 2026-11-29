package com.postme.app

import com.postme.app.data.backup.BackupAccount
import com.postme.app.data.backup.BackupLog
import com.postme.app.data.backup.BackupManager
import com.postme.app.data.backup.BackupPost
import com.postme.app.data.backup.PostMeBackupPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class BackupManagerTest {

    private fun samplePayload() = PostMeBackupPayload(
        exportedAtMillis = 1_700_000_000_000L,
        geminiApiKey = "AIzaSySecretGeminiKey123",
        mediaHostCloudName = "my-cloud",
        mediaHostUploadPreset = "unsigned-preset",
        accounts = listOf(
            BackupAccount(
                id = "acct-1",
                platform = "TELEGRAM",
                displayName = "My Channel",
                handle = "@postme_news",
                isEnabled = true,
                createdAt = 1_700_000_000_000L,
                credentials = mapOf("botToken" to "123456:ABC-SecretBotToken", "chatId" to "@postme_news")
            )
        ),
        posts = listOf(
            BackupPost(
                id = "post-1",
                title = "Launch Announcement",
                content = "Hello world!",
                mediaUri = null,
                targetAccountIds = listOf("acct-1"),
                scheduledAtMillis = 1_800_000_000_000L,
                status = "SCHEDULED",
                createdAt = 1_700_000_000_000L
            )
        ),
        logs = listOf(
            BackupLog(
                level = "INFO",
                source = "Telegram",
                message = "Connected",
                timestampMillis = 1_700_000_000_000L
            )
        )
    )

    @Test
    fun exportAndImportRoundTripPreservesAllData() {
        val original = samplePayload()
        val out = ByteArrayOutputStream()
        BackupManager.exportEncryptedZip(original, "strong-pass-123", out)
        val zipBytes = out.toByteArray()

        // Ensure raw ZIP does not expose plaintext secrets
        val rawString = zipBytes.toString(Charsets.ISO_8859_1)
        assertFalse(rawString.contains("AIzaSySecretGeminiKey123"))
        assertFalse(rawString.contains("123456:ABC-SecretBotToken"))
        assertFalse(rawString.contains("Launch Announcement"))

        val restored = BackupManager.importEncryptedZip(zipBytes.inputStream(), "strong-pass-123")
        assertEquals(original.geminiApiKey, restored.geminiApiKey)
        assertEquals(original.mediaHostCloudName, restored.mediaHostCloudName)
        assertEquals(original.mediaHostUploadPreset, restored.mediaHostUploadPreset)
        assertEquals(original.accounts, restored.accounts)
        assertEquals(original.posts, restored.posts)
        assertEquals(original.logs, restored.logs)
    }

    @Test
    fun importWithWrongPassphraseThrows() {
        val out = ByteArrayOutputStream()
        BackupManager.exportEncryptedZip(samplePayload(), "correct-password", out)
        val zipBytes = out.toByteArray()

        assertThrows(IllegalArgumentException::class.java) {
            BackupManager.importEncryptedZip(zipBytes.inputStream(), "wrong-password")
        }
    }
}
