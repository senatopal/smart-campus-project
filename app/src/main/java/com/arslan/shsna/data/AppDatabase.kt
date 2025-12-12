package com.arslan.shsna.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arslan.shsna.data.dao.ReportDao
import com.arslan.shsna.data.dao.UserDao
import com.arslan.shsna.data.dao.FollowingDao
import com.arslan.shsna.data.dao.NotificationDao
import com.arslan.shsna.data.dao.NotificationPreferenceDao
import com.arslan.shsna.data.entity.ReportEntity
import com.arslan.shsna.data.entity.UserEntity
import com.arslan.shsna.data.entity.FollowingEntity
import com.arslan.shsna.data.entity.NotificationEntity
import com.arslan.shsna.data.entity.NotificationPreferenceEntity

@Database(
    entities =
        [
            UserEntity::class,
            ReportEntity::class,
            FollowingEntity::class,
            NotificationEntity::class,
            NotificationPreferenceEntity::class
        ]
    , version = 9, // bumped to add notification preferences table
    exportSchema = false
)

abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun reportDao(): ReportDao
    abstract fun followingDao(): FollowingDao
    abstract fun notificationDao(): NotificationDao
    abstract fun notificationPreferenceDao(): NotificationPreferenceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            // Eğer daha önce oluşturulmuşsa onu döndür.
            return INSTANCE ?: synchronized(this) {
                // Oluşturulmamışsa yeni bir tane yap.
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "campus_app_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}