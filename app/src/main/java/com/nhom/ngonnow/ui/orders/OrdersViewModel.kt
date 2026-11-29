package com.nhom.ngonnow.ui.orders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.Event
import com.nhom.ngonnow.core.UiState
import com.nhom.ngonnow.data.local.EatenRestaurant
import com.nhom.ngonnow.data.local.OrderEntity
import kotlinx.coroutines.launch

/** NGƯỜI 3: lịch sử đơn (cần mạng để làm mới) + "Quán đã ăn" (đọc từ Room, dùng được offline). */
class OrdersViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as NgonNowApp).orderRepository

    val orders: LiveData<List<OrderEntity>> = repo.orders().asLiveData()
    val eaten: LiveData<List<EatenRestaurant>> = repo.eatenRestaurants().asLiveData()

    /** false = tab Đơn hàng, true = tab Quán đã ăn. */
    val showEaten = MutableLiveData(false)

    private val _state = MutableLiveData<UiState<Unit>>()
    val state: LiveData<UiState<Unit>> = _state

    private val _message = MutableLiveData<Event<String>>()
    val message: LiveData<Event<String>> = _message

    fun refresh() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = repo.refreshOrders().fold(
                { UiState.Success(Unit) },
                { UiState.Error(it.message ?: "Không tải được đơn hàng.") },
            )
        }
    }

    fun reorder(orderId: String) {
        viewModelScope.launch {
            val text = runCatching { repo.reorder(orderId) }
                .fold({ "Đã thêm các món của đơn cũ vào giỏ hàng." }, { it.message ?: "Không thể đặt lại đơn hàng." })
            _message.value = Event(text)
        }
    }
}
