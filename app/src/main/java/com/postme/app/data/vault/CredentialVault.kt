package com.postme.app.data.vault

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

    private fun accountKey(accountId: String) = "acct_$accountId"

    companion object {
        private const val PREFS_NAME = "postme_secure_vault"
        private const val KEY_CLOUDINARY_CLOUD = "media_cloudinary_cloud"
        private const val KEY_CLOUDINARY_PRESET = "media_cloudinary_preset"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    }
}
