package com.nhom.ngonnow.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.nhom.ngonnow.NgonNowApp
import com.nhom.ngonnow.core.Event
import com.nhom.ngonnow.data.local.FoodEntity
import com.nhom.ngonnow.data.local.ReviewEntity
import com.nhom.ngonnow.data.repo.ReviewResult
import kotlinx.coroutines.launch

/** Kết quả hiện bằng Toast; clearInput = true thì xoá ô nhập đánh giá. */
data class DetailMessage(val text: String, val clearInput: Boolean = false)

/** NGƯỜI 2: chi tiết món + đánh giá. Đọc từ Room; đánh giá của người khác cần mạng để tải. */
class DetailViewModel(app: Application, savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val nowApp = app as NgonNowApp
    private val repo = nowApp.catalogRepository
    private val foodId: String = savedState["foodId"] ?: error("Thiếu đối số foodId")

    val food: LiveData<FoodEntity?> = repo.food(foodId).asLiveData()
    val reviews: LiveData<List<ReviewEntity>> = repo.reviews(foodId).asLiveData()

    private val _message = MutableLiveData<Event<DetailMessage>>()
    val message: LiveData<Event<DetailMessage>> = _message

    init {
        // Có mạng thì lấy đánh giá của mọi người; offline thì chỉ hiện những gì đã lưu
        viewModelScope.launch { repo.refreshReviews(foodId) }
    }

    /** Thêm món vào giỏ hàng (Room, dùng được offline) qua OrderRepository của Người 3. */
    fun addToCart() {
        val f = food.value ?: return
        viewModelScope.launch {
            val text = runCatching { nowApp.orderRepository.addFood(f.id, f.dish, f.restaurant, f.price, f.imageUrl) }
                .fold({ "Đã thêm \"${f.dish}\" vào giỏ hàng." }, { it.message ?: "Không thể thêm món." })
            _message.value = Event(DetailMessage(text))
        }
    }

    fun submitReview(rating: Int, text: String) {
        if (rating !in 1..5 || text.isBlank()) {
            _message.value = Event(DetailMessage("Hãy chọn số sao và nhập nội dung đánh giá."))
            return
        }
        val uid = nowApp.secureStore.uid
        if (uid.isNullOrBlank()) {
            _message.value = Event(DetailMessage("Vui lòng đăng nhập để đánh giá."))
            return
        }
        val name = nowApp.secureStore.name?.takeIf { it.isNotBlank() } ?: "Người dùng"
        viewModelScope.launch {
            val result = repo.submitReview(foodId, uid, name, rating, text.trim())
            _message.value = Event(
                when (result) {
                    ReviewResult.SENT -> DetailMessage("Đã gửi đánh giá.", clearInput = true)
                    ReviewResult.QUEUED -> DetailMessage("Đã lưu trên máy, sẽ gửi khi có mạng.", clearInput = true)
                    ReviewResult.REJECTED -> DetailMessage("Máy chủ từ chối đánh giá này.")
                },
            )
        }
    }
}
