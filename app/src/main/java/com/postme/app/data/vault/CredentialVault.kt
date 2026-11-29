package com.postme.app.data.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores all API keys, OAuth tokens, bot tokens, and app passwords encrypted
 * on-device via Android Keystore, keeping secrets out of the Room SQLite DB.
 */
class CredentialVault(context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveAccountCredentials(accountId: String, credentials: Map<String, String>) {
        val encoded = json.encodeToString(credentials)
        prefs.edit().putString(accountKey(accountId), encoded).apply()
    }

    fun getAccountCredentials(accountId: String): Map<String, String> {
        val raw = prefs.getString(accountKey(accountId), null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun deleteAccountCredentials(accountId: String) {
        prefs.edit().remove(accountKey(accountId)).apply()
    }

    fun saveMediaHostConfig(cloudName: String, uploadPreset: String) {
        prefs.edit()
            .putString(KEY_CLOUDINARY_CLOUD, cloudName.trim())
            .putString(KEY_CLOUDINARY_PRESET, uploadPreset.trim())
            .apply()
    }

    fun getMediaHostConfig(): Pair<String, String> {
        val cloud = prefs.getString(KEY_CLOUDINARY_CLOUD, "").orEmpty()
        val preset = prefs.getString(KEY_CLOUDINARY_PRESET, "").orEmpty()
        return cloud to preset
    }

    fun saveGeminiApiKey(apiKey: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, apiKey.trim()).apply()
    }

    fun getGeminiApiKey(): String = prefs.getString(KEY_GEMINI_API_KEY, "").orEmpty()

    fun saveVerifiedGeminiModel(modelId: String) {
        prefs.edit().putString(KEY_GEMINI_MODEL, modelId.removePrefix("models/").trim()).apply()
    }

    fun getVerifiedGeminiModel(): String = prefs.getString(KEY_GEMINI_MODEL, "").orEmpty()

    fun isOnboardingCompleted(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(completed: Boolean = true) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
    }

    fun isAppLockConfigured(): Boolean =
        hasAppLockPasscode() || isBiometricLockEnabled()

    fun isAppLockEnabled(): Boolean =
        isAppLockConfigured() || prefs.getBoolean(KEY_LOCK_ENABLED, false)

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
    }

    fun isBiometricLockEnabled(): Boolean =
        prefs.getBoolean(KEY_LOCK_BIOMETRIC, false)

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_BIOMETRIC, enabled).apply()
    }

    fun hasAppLockPasscode(): Boolean =
        !prefs.getString(KEY_LOCK_HASH, null).isNullOrBlank()

    fun saveAppLockPasscode(passcode: String) {
        val clean = passcode.trim()
        require(clean.length >= 4) { "Passcode must be at least 4 characters" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPasscode(clean, salt)
        prefs.edit()
            .putString(KEY_LOCK_SALT, salt.joinToString("") { "%02x".format(it) })
            .putString(KEY_LOCK_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .apply()
    }

    fun verifyAppLockPasscode(passcode: String): Boolean {
        val saltHex = prefs.getString(KEY_LOCK_SALT, null) ?: return false
        val expectedHash = prefs.getString(KEY_LOCK_HASH, null) ?: return false
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val actualHash = hashPasscode(passcode.trim(), salt)
        return MessageDigest.isEqual(actualHash.toByteArray(), expectedHash.toByteArray())
    }

    fun clearAppLock() {
        prefs.edit()
            .remove(KEY_LOCK_SALT)
            .remove(KEY_LOCK_HASH)
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_LOCK_BIOMETRIC, false)
            .apply()
    }

    private fun hashPasscode(passcode: String, salt: ByteArray): String {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passcode.toCharArray(), salt, 60_000, 256)
        return factory.generateSecret(spec).encoded.joinToString("") { "%02x".format(it) }
    }

    private fun accountKey(accountId: String) = "acct_$accountId"

    companion object {
        private const val PREFS_NAME = "postme_secure_vault"
        private const val KEY_CLOUDINARY_CLOUD = "media_cloudinary_cloud"
        private const val KEY_CLOUDINARY_PRESET = "media_cloudinary_preset"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_verified_model"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_LOCK_BIOMETRIC = "app_lock_biometric"
        private const val KEY_LOCK_SALT = "app_lock_salt"
        private const val KEY_LOCK_HASH = "app_lock_hash"
    }
}
