package com.postme.app.scheduler

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import kotlin.math.max

class PostScheduler(context: Context) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    fun schedule(postId: String, scheduledAtMillis: Long) {
        val delayMs = max(0L, scheduledAtMillis - System.currentTimeMillis())
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<PublishPostWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .setInputData(workDataOf(PublishPostWorker.KEY_POST_ID to postId))
            .addTag(workName(postId))
            .build()

        workManager.enqueueUniqueWork(
            workName(postId),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(postId: String) {
        workManager.cancelUniqueWork(workName(postId))
    }

    private fun workName(postId: String) = "publish_post_$postId"
}
