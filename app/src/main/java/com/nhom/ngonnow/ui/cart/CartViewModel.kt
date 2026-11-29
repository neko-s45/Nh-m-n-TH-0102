package com.nhom.ngonnow.ui.cart

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.data.local.CartItemEntity
import kotlinx.coroutines.launch

data class CartUiState(val items: List<CartItemEntity>, val total: Double, val isEmpty: Boolean)

/** NGƯỜI 3: giỏ hàng. Dữ liệu từ Room (Flow -> LiveData), không cần mạng. */
class CartViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as NgonNowApp).orderRepository

    val cart: LiveData<CartUiState> = repo.cart.asLiveData().map { rows ->
        CartUiState(rows, rows.sumOf { it.unitPrice * it.quantity }, rows.isEmpty())
    }

    fun changeQuantity(foodId: String, quantity: Int) {
        viewModelScope.launch { repo.changeQuantity(foodId, quantity) }
    }

    fun remove(foodId: String) {
        viewModelScope.launch { repo.removeFood(foodId) }
    }
}
