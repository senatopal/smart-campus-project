package com.arslan.shsna.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.arslan.shsna.data.entity.UserEntity

@Dao
interface UserDao {

    // 1. KULLANICI EKLEME (KAYIT OL)
    // Veritabanına yeni bir satır ekler.
    @Insert
    suspend fun insertUser(user: UserEntity): Long

    // 2. GİRİŞ YAPMA (LOGIN)
    // E-posta ve şifresi eşleşen kullanıcıyı bulup getirir.
    // Eğer bulamazsa 'null' (boş) döner.
    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    suspend fun login(email: String, password: String): UserEntity?

    // 3. MAİL KONTROLÜ
    // Kayıt olurken "Bu mail zaten var mı?" diye bakmak için.
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?
}