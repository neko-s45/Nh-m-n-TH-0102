package com.nhom.ngonnow.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Lưu phiên đăng nhập bằng EncryptedSharedPreferences (khoá AES256 trong Android Keystore).
 * Nhờ vậy mở lại app khi OFFLINE vẫn biết người dùng đã đăng nhập.
 */
class SecureStore(private val context: Context) {
    private val prefs: SharedPreferences = create()

    private fun create(): SharedPreferences = try {
        build()
    } catch (e: Exception) {
        // Keystore hỏng (hiếm gặp): xoá file cũ rồi tạo lại
        context.deleteSharedPreferences(FILE)
        build()
    }

    private fun build(): SharedPreferences {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        return EncryptedSharedPreferences.create(
            context, FILE, key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    val uid: String? get() = prefs.getString(KEY_UID, null)
    val email: String? get() = prefs.getString(KEY_EMAIL, null)
    val name: String? get() = prefs.getString(KEY_NAME, null)

    fun saveSession(uid: String, email: String, name: String) = prefs.edit {
        putString(KEY_UID, uid)
        putString(KEY_EMAIL, email)
        putString(KEY_NAME, name)
    }

    fun clear() = prefs.edit { clear() }

    private companion object {
        const val FILE = "secure_session"
        const val KEY_UID = "uid"
        const val KEY_EMAIL = "email"
        const val KEY_NAME = "name"
    }
}
