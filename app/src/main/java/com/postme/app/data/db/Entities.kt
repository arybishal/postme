package com.postme.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.postme.app.data.model.PlatformType
import com.postme.app.data.model.PostStatus
import java.util.UUID

@Entity(tableName = "channel_accounts")
data class ChannelAccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val platform: PlatformType,
    val displayName: String,
    val handle: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_posts")
data class ScheduledPostEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val content: String,
    val mediaUri: String? = null,
    val targetAccountIds: List<String>,
    val scheduledAtMillis: Long,
    val status: PostStatus,
    val errorMessage: String? = null,
    val publishedSummary: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_logs")
data class AppLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String,
    val source: String,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
