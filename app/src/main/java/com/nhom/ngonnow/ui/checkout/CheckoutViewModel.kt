package com.nhom.ngonnow.ui.checkout

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.data.local.AddressEntity
import com.nhom.ngonnow.data.local.ProfileEntity
import kotlinx.coroutines.launch

/** NGƯỜI 3: thanh toán COD. Tự điền họ tên, số điện thoại, địa chỉ từ hồ sơ của Người 1. */
class CheckoutViewModel(app: Application) : AndroidViewModel(app) {
    private val nowApp = app as NgonNowApp
    private val repo = nowApp.orderRepository
    private val uidLive = nowApp.secureStore.uidFlow.asLiveData()

    // Theo tài khoản đang đăng nhập; đổi tài khoản thì tự chuyển sang hồ sơ/địa chỉ mới
    val profile: LiveData<ProfileEntity?> = uidLive.switchMap { id ->
        if (id == null) MutableLiveData<ProfileEntity?>(null) else nowApp.profileRepository.profile(id)
    }
    val addresses: LiveData<List<AddressEntity>> = uidLive.switchMap { id ->
        if (id == null) MutableLiveData<List<AddressEntity>>(emptyList()) else nowApp.profileRepository.addresses(id)
    }

    /** null = chưa đặt hoặc đã xử lý xong kết quả. Success chứa mã đơn. */
    private val _state = MutableLiveData<UiState<String>?>()
    val state: LiveData<UiState<String>?> = _state

    fun placeCod(name: String, phone: String, address: String, note: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = runCatching { repo.placeCodOrder(name, phone, address, note) }
                .fold({ UiState.Success(it) }, { UiState.Error(it.message ?: "Không thể tạo đơn.") })
        }
    }

    /** Gọi sau khi Fragment đã hiện thông báo, tránh hiện lại khi xoay màn hình. */
    fun consumed() { _state.value = null }
}
