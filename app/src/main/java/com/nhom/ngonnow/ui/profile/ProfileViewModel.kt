package com.nhom.ngonnow.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.Event
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.data.local.AddressEntity
import com.nhom.ngonnow.data.local.ProfileEntity
import kotlinx.coroutines.launch

/** NGƯỜI 1: hồ sơ cá nhân + sổ địa chỉ. Dữ liệu từ Room (LiveData), đồng bộ với server khi có mạng. */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val nowApp = app as NgonNowApp
    private val repo = nowApp.profileRepository
    private val uid = nowApp.secureStore.uid.orEmpty()

    val profile: LiveData<ProfileEntity?> = repo.profile(uid)
    val addresses: LiveData<List<AddressEntity>> = repo.addresses(uid)
    val isOnline: LiveData<Boolean> = nowApp.networkMonitor.isOnline

    private val _syncState = MutableLiveData<UiState<Unit>>()
    val syncState: LiveData<UiState<Unit>> = _syncState

    private val _message = MutableLiveData<Event<String>>()
    val message: LiveData<Event<String>> = _message

    /** Tải lại từ server. Offline thì giữ nguyên dữ liệu trong Room. */
    fun refresh() {
        _syncState.value = UiState.Loading
        viewModelScope.launch {
            _syncState.value = repo.refresh(uid).fold(
                onSuccess = { UiState.Success(Unit) },
                onFailure = { UiState.Error(it.message ?: "Không đồng bộ được") },
            )
        }
    }

    fun saveProfile(name: String, phone: String) {
        if (name.isBlank()) { _message.value = Event("Họ tên không được để trống"); return }
        val digits = phone.filter { it.isDigit() }
        if (phone.isNotBlank() && digits.length !in 9..11) {
            _message.value = Event("Số điện thoại không hợp lệ"); return
        }
        viewModelScope.launch {
            val synced = repo.saveProfile(uid, name, phone)
            _message.value = Event(if (synced) "Đã lưu thông tin" else "Đã lưu trên máy, sẽ đồng bộ khi có mạng")
        }
    }

    fun addAddress(label: String, line: String) {
        if (line.isBlank()) { _message.value = Event("Vui lòng nhập địa chỉ"); return }
        viewModelScope.launch {
            val synced = repo.addAddress(uid, label, line)
            _message.value = Event(if (synced) "Đã thêm địa chỉ" else "Đã lưu trên máy, sẽ đồng bộ khi có mạng")
        }
    }

    fun deleteAddress(id: String) {
        viewModelScope.launch {
            val synced = repo.deleteAddress(uid, id)
            _message.value = Event(if (synced) "Đã xoá địa chỉ" else "Đã xoá trên máy, sẽ đồng bộ khi có mạng")
        }
    }

    fun logout() = nowApp.authRepository.logout()
}
