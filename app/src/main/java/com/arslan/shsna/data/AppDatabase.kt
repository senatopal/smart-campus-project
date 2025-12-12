package com.arslan.shsna.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arslan.shsna.data.dao.ReportDao
import com.arslan.shsna.data.dao.UserDao
import com.arslan.shsna.data.dao.FollowingDao
import com.arslan.shsna.data.entity.ReportEntity
import com.arslan.shsna.data.entity.UserEntity
import com.arslan.shsna.data.entity.FollowingEntity

@Database(
    entities =
        [
            UserEntity::class,
            ReportEntity::class,
            FollowingEntity::class
        ]
    , version = 7, // bumped to add followings table
    exportSchema = false
)

abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun reportDao(): ReportDao
    abstract fun followingDao(): FollowingDao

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