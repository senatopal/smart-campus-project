package com.arslan.shsna.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.arslan.shsna.data.entity.NotificationPreferenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationPreferenceDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(pref: NotificationPreferenceEntity)

    @Query("DELETE FROM user_notification_prefs WHERE user_id = :userId AND category = :category")
    suspend fun delete(userId: Int, category: String)

    @Query("SELECT category FROM user_notification_prefs WHERE user_id = :userId")
    fun getCategoriesForUser(userId: Int): Flow<List<String>>

    @Query("SELECT user_id FROM user_notification_prefs WHERE category = :category")
    suspend fun getUserIdsForCategory(category: String): List<Int>

    @Query("DELETE FROM user_notification_prefs WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: Int)
}
