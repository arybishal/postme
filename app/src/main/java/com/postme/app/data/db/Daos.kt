package com.postme.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.postme.app.data.model.PostStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelAccountDao {
    @Query("SELECT * FROM channel_accounts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ChannelAccountEntity>>

    @Query("SELECT * FROM channel_accounts ORDER BY createdAt DESC")
    suspend fun getAll(): List<ChannelAccountEntity>

    @Query("SELECT * FROM channel_accounts WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledAccounts(): List<ChannelAccountEntity>

    @Query("SELECT * FROM channel_accounts WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<ChannelAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: ChannelAccountEntity)

    @Query("UPDATE channel_accounts SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Delete
    suspend fun delete(account: ChannelAccountEntity)
}

@Dao
interface ScheduledPostDao {
    @Query("SELECT * FROM scheduled_posts ORDER BY scheduledAtMillis ASC, createdAt DESC")
    fun observeAll(): Flow<List<ScheduledPostEntity>>

    @Query("SELECT * FROM scheduled_posts ORDER BY scheduledAtMillis ASC, createdAt DESC")
    suspend fun getAll(): List<ScheduledPostEntity>

    @Query("SELECT * FROM scheduled_posts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScheduledPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(post: ScheduledPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(posts: List<ScheduledPostEntity>)

    @Query(
        "UPDATE scheduled_posts SET status = :status, errorMessage = :errorMessage, " +
            "publishedSummary = :publishedSummary WHERE id = :id"
    )
    suspend fun updateStatus(
        id: String,
        status: PostStatus,
        errorMessage: String?,
        publishedSummary: String?
    )

    @Delete
    suspend fun delete(post: ScheduledPostEntity)
}

@Dao
interface AppLogDao {
    @Query("SELECT * FROM app_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<AppLogEntity>>

    @Query("SELECT * FROM app_logs ORDER BY timestampMillis DESC")
    suspend fun getAll(): List<AppLogEntity>

    @Insert
    suspend fun insert(log: AppLogEntity)

    @Query("DELETE FROM app_logs")
    suspend fun clearAll()
}
