package com.arslan.shsna.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.arslan.shsna.data.entity.FollowingEntity
import com.arslan.shsna.data.entity.ReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowingDao {
    @Insert
    suspend fun insertFollowing(following: FollowingEntity)

    @Query("DELETE FROM followings WHERE user_id = :userId AND report_id = :reportId")
    suspend fun deleteFollowingByUserAndReport(userId: Int, reportId: Int)

    @Query("SELECT COUNT(*) FROM followings WHERE user_id = :userId AND report_id = :reportId")
    suspend fun countFollowing(userId: Int, reportId: Int): Int

    @Query("SELECT r.* FROM reports r INNER JOIN followings f ON r.reportId = f.report_id WHERE f.user_id = :userId ORDER BY f.created_at DESC")
    fun getFollowedReports(userId: Int): Flow<List<ReportEntity>>

    @Query("SELECT user_id FROM followings WHERE report_id = :reportId")
    suspend fun getFollowersForReport(reportId: Int): List<Int>

    @Query("SELECT user_id FROM followings WHERE report_id = :reportId")
    suspend fun getFollowersOfReport(reportId: Int): List<Int>
}
