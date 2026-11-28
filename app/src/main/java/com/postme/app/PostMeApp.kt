package com.postme.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.postme.app.data.db.PostMeDatabase
import com.postme.app.data.vault.CredentialVault
import com.postme.app.scheduler.PostScheduler
import com.postme.app.social.GeminiService
import com.postme.app.social.ProviderRegistry
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class PostMeApp : Application() {

    lateinit var database: PostMeDatabase
        private set
    lateinit var vault: CredentialVault
        private set
    lateinit var httpClient: OkHttpClient
        private set
    lateinit var providerRegistry: ProviderRegistry
        private set
    lateinit var geminiService: GeminiService
        private set
    lateinit var postScheduler: PostScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        database = PostMeDatabase.getInstance(this)
        vault = CredentialVault(this)
        httpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build()
        providerRegistry = ProviderRegistry(httpClient, vault)
        geminiService = GeminiService(httpClient)
        postScheduler = PostScheduler(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Scheduled Posts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Status notifications for scheduled and published social posts"
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "postme_publishing"
    }
}
