package com.arslan.shsna.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.arslan.shsna.data.dao.ReportDao
import com.arslan.shsna.data.dao.UserDao
import com.arslan.shsna.data.entity.ReportEntity
import com.arslan.shsna.data.entity.UserEntity

@Database(
    entities =
        [
            UserEntity::class,
            ReportEntity::class,
        ]
    , version = 4, // 3'tü 4 yaptık diyelim
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10),

    ])

abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun reportDao(): ReportDao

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
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}