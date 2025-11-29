package com.arslan.shsna

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

object SessionManager {
    private const val PREF_NAME = "UserSession"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USER_NAME = "user_name"

    // Oturumu Kaydet
    fun saveUser(context: Context, userId: Int, userName: String) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putInt(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, userName)
        }
    }

    // Giriş Yapan Kullanıcının ID'sini Al
    fun getUserId(context: Context): Int {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_USER_ID, -1) // -1 dönerse kimse giriş yapmamış demektir
    }

    // Çıkış Yap
    fun clearSession(context: Context) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit { clear() }
    }
}