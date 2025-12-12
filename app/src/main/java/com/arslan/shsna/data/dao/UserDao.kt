package com.arslan.shsna.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import com.arslan.shsna.data.entity.UserEntity

@Dao
interface UserDao {

    // 1. KULLANICI EKLEME (KAYIT OL)
    @Insert
    suspend fun insertUser(user: UserEntity): Long

    // 2. GİRİŞ YAPMA (LOGIN)
    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    suspend fun login(email: String, password: String): UserEntity?

    // 3. MAİL KONTROLÜ
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?



    // 4. ID İLE KULLANICI BULMA
    // Giriş yapmış kullanıcının bilgilerini profil sayfasına çekmek için.
    @Query("SELECT * FROM users WHERE userId = :userId")
    suspend fun getUserById(userId: Int): UserEntity?

    // 5. KULLANICI GÜNCELLEME
    // Profil sayfasında yapılan değişiklikleri (ad, şifre, birim) kaydetmek için.
    // Room, UserEntity içindeki 'userId'ye (Primary Key) bakar ve o satırı günceller.
    @Update
    suspend fun updateUser(user: UserEntity)

    // 6. Tüm kullanıcıları listele (Admin Paneli için)
    @Query("SELECT * FROM users ORDER BY userId DESC")
    fun getAllUsers(): Flow<List<UserEntity>>

    // 6b. Tüm kullanıcıları tek seferlik almak (repository helper)
    @Query("SELECT * FROM users ORDER BY userId DESC")
    suspend fun getAllUsersOnce(): List<UserEntity>

    // 7. Rol degistirme
    @Query("UPDATE users SET role = :newRole WHERE userId = :userId")
    suspend fun updateUserRole(userId: Int, newRole: String)
    // 8. ŞİFRE SIFIRLAMA
    @Query("UPDATE users SET password = :newPassword WHERE userId = :userId")
    suspend fun updateUserPassword(userId: Int, newPassword: String)

}