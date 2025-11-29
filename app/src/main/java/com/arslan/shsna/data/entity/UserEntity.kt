package com.arslan.shsna.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

// Tablo adı: users
@Entity(tableName = "users")
data class UserEntity(
    // Benzersiz ID (Otomatik artar: 1, 2, 3...)
    @PrimaryKey(autoGenerate = true)
    val userId: Int = 0,

    @ColumnInfo(name = "full_name")
    val fullName: String,

    @ColumnInfo(name = "email")
    val email: String,

    @ColumnInfo(name = "password")
    val password: String,

    @ColumnInfo(name = "unit_department")
    val unitDepartment: String, // Hangi birimden olduğu

    @ColumnInfo(name = "role")
    val role: String = "USER" // Varsayılan rol: USER
)