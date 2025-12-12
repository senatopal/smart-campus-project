package com.arslan.shsna.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Notifications table.
 * - one-to-many: one User -> many Notifications
 * - used for: new reports (by category), system alerts, updates to followed reports
 */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    @ColumnInfo(name = "user_id")
    val userId: Int,

    /**
     * Type of notification: e.g. "CATEGORY", "SYSTEM", "FOLLOWED_REPORT"
     */
    @ColumnInfo(name = "type")
    val type: String,

    // optional linked report id for report-related notifications
    @ColumnInfo(name = "report_id")
    val reportId: Int? = null,

    // optional category (e.g. "SAĞLIK", "GÜVENLİK") when type is CATEGORY
    @ColumnInfo(name = "category")
    val category: String? = null,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "message")
    val message: String,

    @ColumnInfo(name = "is_read")
    val isRead: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
