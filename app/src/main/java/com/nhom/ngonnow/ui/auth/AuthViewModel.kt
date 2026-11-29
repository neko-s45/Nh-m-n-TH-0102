package com.nhom.ngonnow.ui.auth

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.UiState
import kotlinx.coroutines.launch

/** NGƯỜI 1: đăng nhập / đăng ký / quên mật khẩu. Mỗi thao tác phát ra Loading → Success | Error. */
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as NgonNowApp).authRepository

    private val _login = MutableLiveData<UiState<Unit>?>()
    val login: LiveData<UiState<Unit>?> = _login

    private val _register = MutableLiveData<UiState<Unit>?>()
    val register: LiveData<UiState<Unit>?> = _register

    private val _reset = MutableLiveData<UiState<Unit>?>()
    val reset: LiveData<UiState<Unit>?> = _reset

    fun login(email: String, password: String) {
        val mail = email.trim().lowercase()
        validateEmail(mail)?.let { _login.value = UiState.Error(it); return }
        if (password.isEmpty()) { _login.value = UiState.Error("Vui lòng nhập mật khẩu"); return }
        run(_login) { repo.login(mail, password) }
    }

    fun register(name: String, email: String, password: String, confirm: String) {
        val mail = email.trim().lowercase()
        when {
            name.isBlank() -> { _register.value = UiState.Error("Vui lòng nhập họ tên"); return }
            validateEmail(mail) != null -> { _register.value = UiState.Error(validateEmail(mail)!!); return }
            password.length < 6 -> { _register.value = UiState.Error("Mật khẩu tối thiểu 6 ký tự"); return }
            password != confirm -> { _register.value = UiState.Error("Mật khẩu nhập lại không khớp"); return }
        }
        run(_register) { repo.register(name.trim(), mail, password) }
    }

    fun sendReset(email: String) {
        val mail = email.trim().lowercase()
        validateEmail(mail)?.let { _reset.value = UiState.Error(it); return }
        run(_reset) { repo.sendPasswordReset(mail) }
    }

    /** Gọi sau khi đã điều hướng để không xử lý lại trạng thái cũ. */
    fun consumeLogin() { _login.value = null }
    fun consumeRegister() { _register.value = null }

    private fun run(target: MutableLiveData<UiState<Unit>?>, block: suspend () -> Result<Unit>) {
        target.value = UiState.Loading
        viewModelScope.launch {
            target.value = block().fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Đã xảy ra lỗi") },
            )
        }
    }

    /** Chỉ chấp nhận Gmail theo yêu cầu của nhóm: ten@gmail.com (dùng chung cho đăng nhập, đăng ký, quên mật khẩu). */
    private fun validateEmail(email: String): String? = when {
        email.isEmpty() -> "Vui lòng nhập email"
        !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Email không hợp lệ"
        !GMAIL_REGEX.matches(email) -> "Chỉ chấp nhận email dạng tenban@gmail.com"
        else -> null
    }

    private companion object {
        val GMAIL_REGEX = Regex("^[a-z0-9._%+-]+@gmail\\.com$")
    }
}
