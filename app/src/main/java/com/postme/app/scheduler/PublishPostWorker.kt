package com.postme.app.scheduler

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.postme.app.PostMeApp
import com.postme.app.data.db.AppLogEntity
import com.postme.app.data.model.PostStatus
import com.postme.app.social.MediaPayload
import com.postme.app.social.PublishResult
import java.io.File

class PublishPostWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val postId = inputData.getString(KEY_POST_ID) ?: return Result.failure()
        val app = applicationContext as PostMeApp
        val postDao = app.database.scheduledPostDao()
        val accountDao = app.database.channelAccountDao()
        val logDao = app.database.appLogDao()

        val post = postDao.getById(postId) ?: return Result.success()
        postDao.updateStatus(postId, PostStatus.PUBLISHING, null, null)

        val accounts = accountDao.getByIds(post.targetAccountIds).filter { it.isEnabled }
        if (accounts.isEmpty()) {
            val err = "No enabled target channels found."
            postDao.updateStatus(postId, PostStatus.FAILED, err, null)
            logDao.insert(AppLogEntity(level = "ERROR", source = "Scheduler", message = err))
            return Result.failure()
        }

        val localMedia = loadLocalMedia(post.mediaUri)
        var publicMediaUrl: String? = post.mediaUri?.takeIf { it.startsWith("https://") }

        val needsPublicUrl = accounts.any { it.platform.requiresPublicMediaUrl }
        if (needsPublicUrl && publicMediaUrl == null && localMedia != null) {
            val (cloudName, preset) = app.vault.getMediaHostConfig()
            val uploaded = app.providerRegistry.mediaHostUploader
                .uploadToCloudinary(cloudName, preset, localMedia)
            uploaded.onSuccess { publicMediaUrl = it }
            uploaded.onFailure { ex ->
                logDao.insert(
                    AppLogEntity(
                        level = "ERROR",
                        source = "MediaHost",
                        message = ex.message ?: "Cloudinary upload failed"
                    )
                )
            }
        }

        val fullText = if (post.title.isNotBlank() && !post.content.startsWith(post.title)) {
            "${post.title}\n\n${post.content}".trim()
        } else {
            post.content
        }

        val successes = mutableListOf<String>()
        val failures = mutableListOf<String>()

        for (account in accounts) {
            val provider = app.providerRegistry.get(account.platform)
            val creds = app.vault.getAccountCredentials(account.id)
            val result = runCatching {
                provider.publish(creds, fullText, localMedia, publicMediaUrl)
            }.getOrElse { ex ->
                PublishResult(false, message = ex.message ?: "Unknown error")
            }

            if (result.success) {
                successes += "${account.platform.displayName} (${account.handle})"
                logDao.insert(
                    AppLogEntity(
                        level = "INFO",
                        source = account.platform.displayName,
                        message = "Published to ${account.handle}"
                    )
                )
            } else {
                failures += "${account.platform.displayName}: ${result.message}"
                logDao.insert(
                    AppLogEntity(
                        level = "ERROR",
                        source = account.platform.displayName,
                        message = result.message
                    )
                )
            }
        }

        val finalStatus = if (failures.isEmpty()) PostStatus.PUBLISHED else PostStatus.FAILED
        val summary = if (successes.isNotEmpty()) "Sent: ${successes.joinToString(", ")}" else null
        val error = if (failures.isNotEmpty()) failures.joinToString("\n") else null

        postDao.updateStatus(postId, finalStatus, error, summary)
        notifyResult(postId, finalStatus, summary ?: error ?: "Done")
        return if (failures.isEmpty()) Result.success() else Result.failure()
    }

    private fun loadLocalMedia(mediaUri: String?): MediaPayload? {
        if (mediaUri.isNullOrBlank() || mediaUri.startsWith("http")) return null
        return runCatching {
            val uri = Uri.parse(mediaUri)
            if (uri.scheme == "file") {
                val file = File(uri.path ?: return null)
                if (!file.exists()) return null
                val mime = if (file.name.endsWith(".mp4", true)) "video/mp4" else "image/png"
                return MediaPayload(file.readBytes(), mime, file.name)
            }
            val resolver = applicationContext.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val ext = mimeType.substringAfter("/", "jpg")
            MediaPayload(bytes, mimeType, "upload.$ext")
        }.getOrNull()
    }

    private fun notifyResult(postId: String, status: PostStatus, body: String) {
        if (ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val title = if (status == PostStatus.PUBLISHED) "Post Published" else "Post Failed"
        val notification = NotificationCompat.Builder(applicationContext, PostMeApp.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_send)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(postId.hashCode(), notification)
    }

    companion object {
        const val KEY_POST_ID = "post_id"
    }
}
