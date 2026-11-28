package com.postme.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.postme.app.data.model.PlatformType
import com.postme.app.data.model.PostStatus

class PostMeConverters {
    @TypeConverter
    fun fromPlatform(value: PlatformType): String = value.name

    @TypeConverter
    fun toPlatform(value: String): PlatformType = PlatformType.valueOf(value)

    @TypeConverter
    fun fromStatus(value: PostStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): PostStatus = PostStatus.valueOf(value)

    @TypeConverter
    fun fromStringList(value: List<String>): String = value.joinToString(",")

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Database(
    entities = [ChannelAccountEntity::class, ScheduledPostEntity::class, AppLogEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(PostMeConverters::class)
abstract class PostMeDatabase : RoomDatabase() {
    abstract fun channelAccountDao(): ChannelAccountDao
    abstract fun scheduledPostDao(): ScheduledPostDao
    abstract fun appLogDao(): AppLogDao

    companion object {
        @Volatile
        private var instance: PostMeDatabase? = null

        fun getInstance(context: Context): PostMeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PostMeDatabase::class.java,
                    "postme.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
