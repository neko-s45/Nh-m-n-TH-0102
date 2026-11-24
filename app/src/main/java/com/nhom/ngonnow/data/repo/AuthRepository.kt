package com.nhom.ngonnow.data.repo

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserProfileChangeRequest
import com.nhom.ngonnow.core.NetworkMonitor
import com.nhom.ngonnow.core.SecureStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** NGƯỜI 1: đăng ký / đăng nhập / quên mật khẩu bằng Firebase Authentication. */
class AuthRepository(
    private val store: SecureStore,
    private val network: NetworkMonitor,
    private val profiles: ProfileRepository,
    private val firebaseReady: () -> Boolean,
) {
    private val auth get() = FirebaseAuth.getInstance()

    /** Dựa vào phiên mã hoá trên máy nên hoạt động được cả khi offline. */
    fun isLoggedIn(): Boolean = store.uid != null

    suspend fun register(name: String, email: String, password: String): Result<Unit> = guarded {
        val user = auth.createUserWithEmailAndPassword(email, password).await().user
            ?: error("Không tạo được tài khoản")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name).build()).await()
        store.saveSession(user.uid, email, name)
        profiles.ensureLocal(user.uid, name, email)
        profiles.refresh(user.uid) // đẩy hồ sơ mới lên server (thất bại cũng không sao, sẽ gửi lại sau)
    }

    suspend fun login(email: String, password: String): Result<Unit> = guarded {
        val user = auth.signInWithEmailAndPassword(email, password).await().user
            ?: error("Không đăng nhập được")
        val name = user.displayName ?: email.substringBefore("@")
        store.saveSession(user.uid, email, name)
        profiles.ensureLocal(user.uid, name, email)
        profiles.refresh(user.uid)
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = guarded {
        auth.sendPasswordResetEmail(email).await()
    }

    fun logout() {
        if (firebaseReady()) auth.signOut()
        store.clear()
    }

    /** Các chức năng này BẮT BUỘC có mạng và Firebase đã được cấu hình. */
    private suspend fun guarded(block: suspend () -> Unit): Result<Unit> {
        if (!firebaseReady()) {
            return Result.failure(Exception("Chưa cấu hình Firebase (thiếu app/google-services.json)"))
        }
        if (!network.isOnlineNow()) {
            return Result.failure(Exception("Chức năng này cần kết nối mạng"))
        }
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(describe(e)))
        }
    }

    private fun describe(e: Exception): String = when {
        e is FirebaseNetworkException -> "Mất kết nối mạng, vui lòng thử lại"
        e is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Email không hợp lệ"
            "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" ->
                "Email hoặc mật khẩu không đúng"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Email này đã được đăng ký"
            "ERROR_WEAK_PASSWORD" -> "Mật khẩu quá yếu (tối thiểu 6 ký tự)"
            "ERROR_USER_DISABLED" -> "Tài khoản đã bị khoá"
            "ERROR_TOO_MANY_REQUESTS" -> "Thử quá nhiều lần, vui lòng đợi một lát"
            else -> e.message ?: "Lỗi xác thực"
        }
        else -> e.message ?: "Đã xảy ra lỗi"
    }
}
