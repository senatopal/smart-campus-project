package com.arslan.shsna.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true)
    val reportId: Int = 0,

    @ColumnInfo(name = "user_id")
    val userId: Int, // Bildirimi kimin attığını bilmek için

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "description")
    val description: String,

    @ColumnInfo(name = "type")
    val type: String,

    @ColumnInfo(name = "status")
    val status: String = "AÇIK", // varsayılan: AÇIK, İNCELENİYOR, ÇÖZÜLDÜ

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(), // Sıralama için zaman damgası

    @ColumnInfo(name = "latitude")
    val latitude: Double = 0.0, // Varsayılan 0.0 (Harita seçilmezse)

    @ColumnInfo(name = "longitude")
    val longitude: Double = 0.0,

    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null
)