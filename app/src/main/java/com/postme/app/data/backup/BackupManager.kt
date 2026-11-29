package com.postme.app.data.backup

import com.postme.app.data.db.AppLogEntity
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.data.model.PostStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class BackupAccount(
    val id: String,
    val platform: String,
    val displayName: String,
    val handle: String,
    val isEnabled: Boolean,
    val createdAt: Long,
    val credentials: Map<String, String>
)

@Serializable
data class BackupPost(
    val id: String,
    val title: String,
    val content: String,
    val mediaUri: String? = null,
    val targetAccountIds: List<String>,
    val scheduledAtMillis: Long,
    val status: String,
    val errorMessage: String? = null,
    val publishedSummary: String? = null,
    val createdAt: Long
)

@Serializable
data class BackupLog(
    val level: String,
    val source: String,
    val message: String,
    val timestampMillis: Long
)

@Serializable
data class PostMeBackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val geminiApiKey: String = "",
    val mediaHostCloudName: String = "",
    val mediaHostUploadPreset: String = "",
    val accounts: List<BackupAccount> = emptyList(),
    val posts: List<BackupPost> = emptyList(),
    val logs: List<BackupLog> = emptyList()
)

object BackupManager {

    private val MAGIC = byteArrayOf('P'.code.toByte(), 'M'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val ENTRY_ENCRYPTED_DATA = "postme_data.enc"
    private const val ENTRY_README = "README.txt"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportEncryptedZip(
        payload: PostMeBackupPayload,
        passphrase: String,
        outputStream: OutputStream
    ) {
        require(passphrase.isNotBlank()) { "Passphrase cannot be empty" }

        val rawJson = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val compressed = ByteArrayOutputStream().use { baos ->
            GZIPOutputStream(baos).use { it.write(rawJson) }
            baos.toByteArray()
        }

        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(compressed)

        val encryptedBlob = ByteArrayOutputStream(MAGIC.size + SALT_LEN + IV_LEN + ciphertext.size).apply {
            write(MAGIC)
            write(salt)
            write(iv)
            write(ciphertext)
        }.toByteArray()

        ZipOutputStream(outputStream).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRY_README))
            zip.write(
                (
                    "PostMe Encrypted Backup\n" +
                        "All posts, schedules, API keys, and social channel credentials are AES-256-GCM encrypted in $ENTRY_ENCRYPTED_DATA.\n" +
                        "Import this ZIP inside PostMe -> Account -> Backup & Restore.\n"
                    ).toByteArray(Charsets.UTF_8)
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry(ENTRY_ENCRYPTED_DATA))
            zip.write(encryptedBlob)
            zip.closeEntry()
        }
    }

    fun importEncryptedZip(
        inputStream: InputStream,
        passphrase: String
    ): PostMeBackupPayload {
        require(passphrase.isNotBlank()) { "Passphrase cannot be empty" }

        var encryptedBlob: ByteArray? = null
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == ENTRY_ENCRYPTED_DATA) {
                    encryptedBlob = zip.readBytes()
                    break
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val blob = encryptedBlob
            ?: throw IllegalArgumentException("Invalid backup ZIP: missing $ENTRY_ENCRYPTED_DATA")

        val headerLen = MAGIC.size + SALT_LEN + IV_LEN
        if (blob.size <= headerLen || !blob.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw IllegalArgumentException("Unrecognized or corrupted PostMe backup file")
        }

        val salt = blob.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = blob.copyOfRange(MAGIC.size + SALT_LEN, headerLen)
        val ciphertext = blob.copyOfRange(headerLen, blob.size)

        val key = deriveKey(passphrase, salt)
        val compressed = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("Incorrect passphrase or tampered backup file")
        }

        val rawJson = GZIPInputStream(compressed.inputStream()).use {
            it.readBytes().toString(Charsets.UTF_8)
        }
        return json.decodeFromString<PostMeBackupPayload>(rawJson)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}

fun ChannelAccountEntity.toBackup(credentials: Map<String, String>) = BackupAccount(
    id = id,
    platform = platform.name,
    displayName = displayName,
    handle = handle,
    isEnabled = isEnabled,
    createdAt = createdAt,
    credentials = credentials
)

fun BackupAccount.toEntity(): ChannelAccountEntity? {
    val parsedPlatform = runCatching { PlatformType.valueOf(platform) }.getOrNull() ?: return null
    return ChannelAccountEntity(
        id = id,
        platform = parsedPlatform,
        displayName = displayName,
        handle = handle,
        isEnabled = isEnabled,
        createdAt = createdAt
    )
}

fun ScheduledPostEntity.toBackup() = BackupPost(
    id = id,
    title = title,
    content = content,
    mediaUri = mediaUri,
    targetAccountIds = targetAccountIds,
    scheduledAtMillis = scheduledAtMillis,
    status = status.name,
    errorMessage = errorMessage,
    publishedSummary = publishedSummary,
    createdAt = createdAt
)

fun BackupPost.toEntity(): ScheduledPostEntity {
    val parsedStatus = runCatching { PostStatus.valueOf(status) }.getOrDefault(PostStatus.SCHEDULED)
    return ScheduledPostEntity(
        id = id,
        title = title,
        content = content,
        mediaUri = mediaUri,
        targetAccountIds = targetAccountIds,
        scheduledAtMillis = scheduledAtMillis,
        status = parsedStatus,
        errorMessage = errorMessage,
        publishedSummary = publishedSummary,
        createdAt = createdAt
    )
}

fun AppLogEntity.toBackup() = BackupLog(
    level = level,
    source = source,
    message = message,
    timestampMillis = timestampMillis
)

fun BackupLog.toEntity() = AppLogEntity(
    level = level,
    source = source,
    message = message,
    timestampMillis = timestampMillis
)
