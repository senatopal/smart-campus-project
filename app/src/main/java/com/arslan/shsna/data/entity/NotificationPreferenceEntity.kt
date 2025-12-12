package com.arslan.shsna.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(tableName = "user_notification_prefs", primaryKeys = ["user_id", "category"])
data class NotificationPreferenceEntity(
    @ColumnInfo(name = "user_id")
    val userId: Int,

    @ColumnInfo(name = "category")
    val category: String
)
