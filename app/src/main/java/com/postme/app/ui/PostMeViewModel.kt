package com.postme.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.postme.app.BuildConfig
import com.postme.app.PostMeApp
import com.postme.app.data.backup.BackupManager
import com.postme.app.data.backup.PostMeBackupPayload
import com.postme.app.data.backup.toBackup
import com.postme.app.data.backup.toEntity
import com.postme.app.data.db.AppLogEntity
import com.postme.app.data.db.ChannelAccountEntity
import com.postme.app.data.db.ScheduledPostEntity
import com.postme.app.data.model.PlatformType
import com.postme.app.data.model.PostStatus
import com.postme.app.scheduler.BulkCsvParser
import com.postme.app.social.ConnectionTestResult
import com.postme.app.social.GeminiModelInfo
import com.postme.app.update.UpdateInfo
import com.postme.app.update.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class UpdateUiState(
    val checking: Boolean = false,
    val available: UpdateInfo? = null,
    val downloading: Boolean = false,
    val progress: Int = 0,
    val downloadedFile: File? = null
)

data class GeminiUiState(
    val busy: Boolean = false,
    val models: List<GeminiModelInfo> = emptyList(),
    val selectedModel: String = "",
    val verifiedModel: String = "",
    val lastTestMessage: String? = null,
    val lastTestSuccess: Boolean = false
)

class PostMeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PostMeApp
    private val accountDao = app.database.channelAccountDao()
    private val postDao = app.database.scheduledPostDao()
    private val logDao = app.database.appLogDao()

    val accounts: StateFlow<List<ChannelAccountEntity>> = accountDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val posts: StateFlow<List<ScheduledPostEntity>> = postDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<AppLogEntity>> = logDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val updateManager = UpdateManager(application, app.httpClient)
    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _geminiState = MutableStateFlow(
        GeminiUiState(
            selectedModel = app.vault.getVerifiedGeminiModel(),
            verifiedModel = app.vault.getVerifiedGeminiModel()
        )
    )
    val geminiState: StateFlow<GeminiUiState> = _geminiState.asStateFlow()

    val providers = app.providerRegistry.all()

    fun addOrUpdateChannel(
        platform: PlatformType,
        displayName: String,
        credentials: Map<String, String>,
        verifyFirst: Boolean,
        existingAccount: ChannelAccountEntity? = null
    ) {
        viewModelScope.launch {
            var resolvedHandle = existingAccount?.handle ?: displayName.ifBlank { platform.displayName }
            if (verifyFirst) {
                val res = runCatching {
                    app.providerRegistry.get(platform).testConnection(credentials)
                }.getOrNull()
                if (res == null || !res.success) {
                    val msg = res?.message ?: "Connection check failed"
                    logDao.insert(AppLogEntity(level = "ERROR", source = platform.displayName, message = msg))
                    _events.emit(msg)
                    return@launch
                }
                resolvedHandle = res.resolvedHandle ?: resolvedHandle
            }

            val id = existingAccount?.id ?: UUID.randomUUID().toString()
            app.vault.saveAccountCredentials(id, credentials)
            accountDao.upsert(
                ChannelAccountEntity(
                    id = id,
                    platform = platform,
                    displayName = displayName.ifBlank { platform.displayName },
                    handle = resolvedHandle,
                    isEnabled = existingAccount?.isEnabled ?: true
                )
            )
            val msg = "Configured ${platform.displayName} ($resolvedHandle)"
            logDao.insert(AppLogEntity(level = "INFO", source = platform.displayName, message = msg))
            _events.emit(msg)
        }
    }

    fun getAccountCredentials(accountId: String): Map<String, String> =
        app.vault.getAccountCredentials(accountId)

    fun testChannel(account: ChannelAccountEntity) {
        viewModelScope.launch {
            val creds = app.vault.getAccountCredentials(account.id)
            val res = runCatching {
                app.providerRegistry.get(account.platform).testConnection(creds)
            }.getOrElse {
                ConnectionTestResult(false, message = it.message ?: "Error")
            }
            logDao.insert(
                AppLogEntity(
                    level = if (res.success) "INFO" else "ERROR",
                    source = account.platform.displayName,
                    message = res.message
                )
            )
            _events.emit(res.message)
        }
    }

    fun toggleChannel(account: ChannelAccountEntity, enabled: Boolean) {
        viewModelScope.launch {
            accountDao.setEnabled(account.id, enabled)
        }
    }

    fun deleteChannel(account: ChannelAccountEntity) {
        viewModelScope.launch {
            app.vault.deleteAccountCredentials(account.id)
            accountDao.delete(account)
            logDao.insert(
                AppLogEntity(
                    level = "INFO",
                    source = account.platform.displayName,
                    message = "Disconnected ${account.handle}"
                )
            )
            _events.emit("Disconnected ${account.platform.displayName}")
        }
    }

    fun schedulePost(
        title: String,
        content: String,
        mediaUri: String?,
        targetAccountIds: List<String>,
        scheduledAtMillis: Long,
        postNow: Boolean
    ) {
        viewModelScope.launch {
            if (title.isBlank() && content.isBlank() && mediaUri.isNullOrBlank()) {
                _events.emit("Enter a title, caption, or attach media")
                return@launch
            }
            if (targetAccountIds.isEmpty()) {
                _events.emit("Select at least one connected channel")
                return@launch
            }
            val effectiveTime = if (postNow) System.currentTimeMillis() else scheduledAtMillis
            val post = ScheduledPostEntity(
                title = title.trim(),
                content = content.trim(),
                mediaUri = mediaUri,
                targetAccountIds = targetAccountIds,
                scheduledAtMillis = effectiveTime,
                status = PostStatus.SCHEDULED
            )
            postDao.upsert(post)
            app.postScheduler.schedule(post.id, effectiveTime)
            logDao.insert(
                AppLogEntity(
                    level = "INFO",
                    source = "Composer",
                    message = if (postNow) "Queued post for immediate publishing" else "Scheduled post for ${targetAccountIds.size} channel(s)"
                )
            )
            _events.emit(if (postNow) "Publishing now..." else "Post scheduled")
        }
    }

    fun importBulkCsv(csvText: String) {
        viewModelScope.launch {
            val enabledAccounts = accountDao.getEnabledAccounts()
            val result = BulkCsvParser.parse(csvText, enabledAccounts)
            if (result.posts.isNotEmpty()) {
                postDao.upsertAll(result.posts)
                result.posts.forEach { app.postScheduler.schedule(it.id, it.scheduledAtMillis) }
            }
            val msg = buildString {
                append("Imported ${result.posts.size} post(s)")
                if (result.errors.isNotEmpty()) {
                    append(". ${result.errors.size} skipped: ${result.errors.first()}")
                }
            }
            logDao.insert(
                AppLogEntity(
                    level = if (result.errors.isEmpty()) "INFO" else "ERROR",
                    source = "BulkCSV",
                    message = msg
                )
            )
            _events.emit(msg)
        }
    }

    fun retryOrPublishNow(post: ScheduledPostEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            postDao.upsert(post.copy(scheduledAtMillis = now, status = PostStatus.SCHEDULED, errorMessage = null))
            app.postScheduler.schedule(post.id, now)
            _events.emit("Queued for immediate publishing")
        }
    }

    fun deletePost(post: ScheduledPostEntity) {
        viewModelScope.launch {
            app.postScheduler.cancel(post.id)
            postDao.delete(post)
            _events.emit("Post deleted")
        }
    }

    fun generatePostWithAi(topic: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val key = app.vault.getGeminiApiKey()
            val model = app.vault.getVerifiedGeminiModel()
            if (key.isBlank() || model.isBlank()) {
                _events.emit("Save and test a Gemini model in Account first")
                return@launch
            }
            _aiBusy.value = true
            val res = app.geminiService.generatePost(key, topic, model)
            _aiBusy.value = false
            res.onSuccess { text ->
                logDao.insert(AppLogEntity(level = "INFO", source = "Gemini ($model)", message = "Generated post draft"))
                onSuccess(text)
            }.onFailure { ex ->
                val msg = ex.message ?: "Gemini post generation failed"
                logDao.insert(AppLogEntity(level = "ERROR", source = "Gemini ($model)", message = msg))
                _events.emit(msg)
            }
        }
    }

    fun generateHashtagsWithAi(caption: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            val key = app.vault.getGeminiApiKey()
            val model = app.vault.getVerifiedGeminiModel()
            if (key.isBlank() || model.isBlank()) {
                _events.emit("Save and test a Gemini model in Account first")
                return@launch
            }
            _aiBusy.value = true
            val res = app.geminiService.generateHashtags(key, caption, model)
            _aiBusy.value = false
            res.onSuccess { tags ->
                logDao.insert(AppLogEntity(level = "INFO", source = "Gemini ($model)", message = "Generated trending hashtags"))
                onSuccess(tags)
            }.onFailure { ex ->
                val msg = ex.message ?: "Gemini hashtag generation failed"
                logDao.insert(AppLogEntity(level = "ERROR", source = "Gemini ($model)", message = msg))
                _events.emit(msg)
            }
        }
    }

    fun generateImageWithAi(prompt: String, onSuccess: (String) -> Unit) {
        viewModelScope.launch {
            _aiBusy.value = true
            val key = app.vault.getGeminiApiKey()
            val outDir = File(app.filesDir, "generated_media")
            val res = app.geminiService.generateImage(key, prompt, outDir)
            _aiBusy.value = false
            res.onSuccess { uri ->
                logDao.insert(AppLogEntity(level = "INFO", source = "Gemini", message = "Generated image attachment"))
                onSuccess(uri)
            }.onFailure { ex ->
                val msg = ex.message ?: "Gemini image generation failed"
                logDao.insert(AppLogEntity(level = "ERROR", source = "Gemini", message = msg))
                _events.emit(msg)
            }
        }
    }

    fun getMediaHostConfig(): Pair<String, String> = app.vault.getMediaHostConfig()

    fun saveMediaHostConfig(cloudName: String, uploadPreset: String) {
        viewModelScope.launch {
            app.vault.saveMediaHostConfig(cloudName, uploadPreset)
            _events.emit("Media host settings saved")
        }
    }

    fun getGeminiApiKey(): String = app.vault.getGeminiApiKey()

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            app.vault.saveGeminiApiKey(apiKey)
            logDao.insert(AppLogEntity(level = "INFO", source = "Settings", message = "Updated Gemini API key"))
            _events.emit("Gemini API key saved")
        }
    }

    fun fetchGeminiModels(apiKey: String) {
        viewModelScope.launch {
            app.vault.saveGeminiApiKey(apiKey)
            _geminiState.update { it.copy(busy = true, lastTestMessage = null) }
            val res = app.geminiService.listModels(apiKey)
            res.onSuccess { allModels ->
                val latestModels = rankLatestGeminiModels(allModels).take(6)
                val currentVerified = app.vault.getVerifiedGeminiModel()
                val preferred = when {
                    currentVerified.isNotBlank() && latestModels.any { it.id == currentVerified } -> currentVerified
                    else -> latestModels.firstOrNull { it.id.contains("flash", ignoreCase = true) }?.id
                        ?: latestModels.first().id
                }
                _geminiState.update {
                    it.copy(
                        busy = false,
                        models = latestModels,
                        selectedModel = preferred
                    )
                }
                logDao.insert(AppLogEntity(level = "INFO", source = "Gemini", message = "Loaded top ${latestModels.size} models"))
                _events.emit("Loaded ${latestModels.size} latest Gemini models")
            }.onFailure { ex ->
                val msg = ex.message ?: "Failed to load Gemini models"
                _geminiState.update {
                    it.copy(busy = false, lastTestSuccess = false, lastTestMessage = msg)
                }
                logDao.insert(AppLogEntity(level = "ERROR", source = "Gemini", message = msg))
                _events.emit(msg)
            }
        }
    }

    fun selectGeminiModel(modelId: String) {
        _geminiState.update { it.copy(selectedModel = modelId, lastTestMessage = null) }
    }

    fun testAndActivateGeminiModel(apiKey: String, modelId: String) {
        viewModelScope.launch {
            app.vault.saveGeminiApiKey(apiKey)
            _geminiState.update { it.copy(busy = true, lastTestMessage = null) }
            val res = app.geminiService.testModel(apiKey, modelId)
            res.onSuccess {
                app.vault.saveVerifiedGeminiModel(modelId)
                _geminiState.update {
                    it.copy(
                        busy = false,
                        selectedModel = modelId,
                        verifiedModel = modelId,
                        lastTestSuccess = true,
                        lastTestMessage = "Test OK — active model: $modelId"
                    )
                }
                logDao.insert(AppLogEntity(level = "INFO", source = "Gemini", message = "Verified model $modelId"))
                _events.emit("Test OK! Using $modelId")
            }.onFailure { ex ->
                val msg = ex.message ?: "API test failed for $modelId"
                _geminiState.update {
                    it.copy(
                        busy = false,
                        lastTestSuccess = false,
                        lastTestMessage = msg
                    )
                }
                logDao.insert(AppLogEntity(level = "ERROR", source = "Gemini", message = "Test failed ($modelId): $msg"))
                _events.emit(msg)
            }
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            logDao.clearAll()
            _events.emit("Logs cleared")
        }
    }

    fun checkForUpdate(background: Boolean = false) {
        if (_updateState.value.checking || _updateState.value.downloading) return
        _updateState.update { it.copy(checking = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { updateManager.checkForUpdate(BuildConfig.VERSION_NAME) }
            }
            result.onSuccess { info ->
                _updateState.update { it.copy(checking = false, available = info) }
                if (info == null) {
                    if (!background) _events.emit("PostMe is up to date")
                } else {
                    logDao.insert(
                        AppLogEntity(
                            level = "INFO",
                            source = "Updates",
                            message = "Update available: v${info.versionName}"
                        )
                    )
                }
            }.onFailure { error ->
                _updateState.update { it.copy(checking = false) }
                if (!background) _events.emit(error.message ?: "Update check failed")
            }
        }
    }

    fun downloadUpdate() {
        val info = _updateState.value.available ?: return
        if (_updateState.value.downloading) return
        _updateState.update { it.copy(downloading = true, progress = 0) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    updateManager.download(info) { percent ->
                        _updateState.update { it.copy(progress = percent) }
                    }
                }
            }
            result.onSuccess { file ->
                _updateState.update { it.copy(downloading = false, downloadedFile = file) }
                logDao.insert(
                    AppLogEntity(
                        level = "INFO",
                        source = "Updates",
                        message = "Downloaded update v${info.versionName}"
                    )
                )
            }.onFailure { error ->
                _updateState.update { it.copy(downloading = false, progress = 0) }
                _events.emit(error.message ?: "Update download failed")
            }
        }
    }

    fun dismissUpdate() {
        _updateState.value = UpdateUiState()
    }

    fun isOnboardingCompleted(): Boolean = app.vault.isOnboardingCompleted()

    fun completeOnboarding() {
        app.vault.setOnboardingCompleted(true)
    }

    fun isAppLockConfigured(): Boolean = app.vault.isAppLockConfigured()

    fun isAppLockEnabled(): Boolean = app.vault.isAppLockEnabled()

    fun isBiometricLockEnabled(): Boolean = app.vault.isBiometricLockEnabled()

    fun hasAppLockPasscode(): Boolean = app.vault.hasAppLockPasscode()

    fun saveAppLockPasscode(passcode: String) {
        viewModelScope.launch {
            runCatching {
                app.vault.saveAppLockPasscode(passcode)
            }.onSuccess {
                logDao.insert(AppLogEntity(level = "INFO", source = "Security", message = "App lock passcode updated"))
                _events.emit("App lock enabled")
            }.onFailure { ex ->
                _events.emit(ex.message ?: "Could not save passcode")
            }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        app.vault.setAppLockEnabled(enabled)
        viewModelScope.launch {
            _events.emit(if (enabled) "App lock enabled" else "App lock disabled")
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        app.vault.setBiometricLockEnabled(enabled)
        if (enabled && !app.vault.isAppLockEnabled()) {
            app.vault.setAppLockEnabled(true)
        }
        viewModelScope.launch {
            _events.emit(if (enabled) "Fingerprint / Device PIN enabled" else "Fingerprint / Device PIN disabled")
        }
    }

    fun verifyAppLockPasscode(passcode: String): Boolean =
        app.vault.verifyAppLockPasscode(passcode)

    fun clearAppLock() {
        app.vault.clearAppLock()
        viewModelScope.launch {
            _events.emit("App lock cleared")
        }
    }

    private fun rankLatestGeminiModels(models: List<GeminiModelInfo>): List<GeminiModelInfo> {
        val versionRegex = Regex("""(\d+)\.(\d+)""")
        return models
            .filterNot { m ->
                val id = m.id.lowercase()
                id.contains("tts") || id.contains("audio") || id.contains("robotics")
            }
            .ifEmpty { models }
            .sortedWith(
                compareByDescending<GeminiModelInfo> { m ->
                    val match = versionRegex.find(m.id)
                    val major = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    val minor = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                    major * 100 + minor
                }.thenByDescending { m ->
                    val id = m.id.lowercase()
                    when {
                        id.contains("flash") && !id.contains("lite") && !id.contains("exp") -> 3
                        id.contains("pro") && !id.contains("exp") -> 2
                        id.contains("flash") -> 1
                        else -> 0
                    }
                }.thenBy { m -> m.id }
            )
    }

    fun exportEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val allAccounts = accountDao.getAll()
                    val backupAccounts = allAccounts.map { account ->
                        account.toBackup(app.vault.getAccountCredentials(account.id))
                    }
                    val allPosts = postDao.getAll().map { it.toBackup() }
                    val allLogs = logDao.getAll().map { it.toBackup() }
                    val (cloud, preset) = app.vault.getMediaHostConfig()
                    val payload = PostMeBackupPayload(
                        geminiApiKey = app.vault.getGeminiApiKey(),
                        mediaHostCloudName = cloud,
                        mediaHostUploadPreset = preset,
                        accounts = backupAccounts,
                        posts = allPosts,
                        logs = allLogs
                    )
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        BackupManager.exportEncryptedZip(payload, passphrase, out)
                    } ?: error("Could not open destination file")
                    "${backupAccounts.size} channels, ${allPosts.size} posts"
                }
            }
            result.onSuccess { summary ->
                logDao.insert(AppLogEntity(level = "INFO", source = "Backup", message = "Exported encrypted ZIP ($summary)"))
                _events.emit("Encrypted backup exported ($summary)")
            }.onFailure { ex ->
                val msg = ex.message ?: "Backup export failed"
                logDao.insert(AppLogEntity(level = "ERROR", source = "Backup", message = msg))
                _events.emit(msg)
            }
        }
    }

    fun importEncryptedBackup(uri: Uri, passphrase: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = app.contentResolver.openInputStream(uri)?.use { input ->
                        BackupManager.importEncryptedZip(input, passphrase)
                    } ?: error("Could not open backup file")

                    if (payload.geminiApiKey.isNotBlank()) {
                        app.vault.saveGeminiApiKey(payload.geminiApiKey)
                    }
                    if (payload.mediaHostCloudName.isNotBlank() || payload.mediaHostUploadPreset.isNotBlank()) {
                        app.vault.saveMediaHostConfig(payload.mediaHostCloudName, payload.mediaHostUploadPreset)
                    }

                    var restoredAccounts = 0
                    payload.accounts.forEach { backupAccount ->
                        val entity = backupAccount.toEntity() ?: return@forEach
                        app.vault.saveAccountCredentials(entity.id, backupAccount.credentials)
                        accountDao.upsert(entity)
                        restoredAccounts++
                    }

                    val postEntities = payload.posts.map { it.toEntity() }
                    if (postEntities.isNotEmpty()) {
                        postDao.upsertAll(postEntities)
                        postEntities.filter { it.status == PostStatus.SCHEDULED }.forEach { post ->
                            app.postScheduler.schedule(post.id, post.scheduledAtMillis)
                        }
                    }

                    payload.logs.forEach { logDao.insert(it.toEntity()) }
                    "$restoredAccounts channels, ${postEntities.size} posts"
                }
            }
            result.onSuccess { summary ->
                logDao.insert(AppLogEntity(level = "INFO", source = "Backup", message = "Restored encrypted ZIP ($summary)"))
                _events.emit("Restored $summary")
            }.onFailure { ex ->
                val msg = ex.message ?: "Backup import failed"
                logDao.insert(AppLogEntity(level = "ERROR", source = "Backup", message = msg))
                _events.emit(msg)
            }
        }
    }
}
