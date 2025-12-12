package com.arslan.shsna.data.repository

import android.util.Log
import com.arslan.shsna.data.dao.FollowingDao
import com.arslan.shsna.data.dao.NotificationDao
import com.arslan.shsna.data.dao.UserDao
import com.arslan.shsna.data.entity.NotificationEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Bu sınıf bildirim oluşturma işlevlerini merkezileştirir. Aşağıdaki görevleri yerine getirir:
 * - Belirli bir kategori için tüm kullanıcılara bildirim gönderme ("CATEGORY").
 * - Sisteme ait acil mesajları tüm kullanıcılara gönderme ("SYSTEM").
 * - Bir raporu takip eden kullanıcılara ilgili rapor güncellemelerini bildirme ("FOLLOWED_REPORT").
 *
 * "Repository" nedir (kısaca):
 * Repository, veri erişimini ve ilgili iş mantığını soyutlayan katmandır. Veritabanı, ağ
 * veya diğer veri kaynaklarını tek bir yerden yönetir; uygulamanın diğer kısımları
 * veri alma/yazma detaylarından izole olur.
 */
class NotificationsRepository(
    private val notificationDao: NotificationDao,
    private val userDao: UserDao,
    private val followingDao: FollowingDao,
    private val notificationPreferenceDao: com.arslan.shsna.data.dao.NotificationPreferenceDao
) {

    suspend fun notifyAllUsersForCategory(category: String, title: String, message: String) {
        // sadece bu kategoriye abone olan kullanıcılara bildirim gönder
            withContext(Dispatchers.IO) {
                val userIds = notificationPreferenceDao.getUserIdsForCategory(category)
                Log.d("NotificationsRepo", "notifyAllUsersForCategory category=$category userCount=${userIds.size}")
                if (userIds.isEmpty()) return@withContext
                userIds.forEach { userId ->
                    val n = NotificationEntity(
                        userId = userId,
                        type = "CATEGORY",
                        category = category,
                        title = title,
                        message = message
                    )
                    notificationDao.insert(n)
                }
            }
    }

    suspend fun notifySystemAlertToAll(title: String, message: String) {
        withContext(Dispatchers.IO) {
            val users = userDao.getAllUsersOnce()
            users.forEach { user ->
                val n = NotificationEntity(
                    userId = user.userId,
                    type = "SYSTEM",
                    title = title,
                    message = message
                )
                notificationDao.insert(n)
            }
        }
    }

    suspend fun notifyFollowersOfReport(reportId: Int, title: String, message: String) {
        withContext(Dispatchers.IO) {
            val followerIds = followingDao.getFollowersForReport(reportId)
            Log.d("NotificationsRepo", "notifyFollowersOfReport reportId=$reportId followerCount=${followerIds.size}")
            followerIds.forEach { userId ->
                val n = NotificationEntity(
                    userId = userId,
                    type = "FOLLOWED_REPORT",
                    reportId = reportId,
                    title = title,
                    message = message
                )
                notificationDao.insert(n)
            }
        }
    }
}
