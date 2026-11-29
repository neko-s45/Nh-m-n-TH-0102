package com.nhom.ngonnow.core

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Lưu phiên đăng nhập bằng EncryptedSharedPreferences (khoá AES256 trong Android Keystore).
 * Nhờ vậy mở lại app khi OFFLINE vẫn biết người dùng đã đăng nhập.
 */
class SecureStore(private val context: Context) {
    private val prefs: SharedPreferences = create()

    /** uid đang đăng nhập (null = chưa đăng nhập). Đổi khi đăng nhập/đăng xuất để các màn tự chuyển sang dữ liệu của tài khoản mới. */
    private val _uidFlow = MutableStateFlow(prefs.getString(KEY_UID, null))
    val uidFlow: StateFlow<String?> = _uidFlow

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

    fun saveSession(uid: String, email: String, name: String) {
        prefs.edit {
            putString(KEY_UID, uid)
            putString(KEY_EMAIL, email)
            putString(KEY_NAME, name)
        }
        _uidFlow.value = uid
    }

    fun clear() {
        prefs.edit { clear() }
        _uidFlow.value = null
    }

    private companion object {
        const val FILE = "secure_session"
        const val KEY_UID = "uid"
        const val KEY_EMAIL = "email"
        const val KEY_NAME = "name"
    }
}
