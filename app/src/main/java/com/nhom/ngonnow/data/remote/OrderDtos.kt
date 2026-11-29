package com.nhom.ngonnow.data.remote

/**
 * NGƯỜI 3: khớp server/server.js: POST /orders cần `id` và `items` (không rỗng), server lưu nguyên JSON gửi lên
 * rồi thêm userId, status = CONFIRMED. GET /orders trả lại đúng các đơn của người dùng đó.
 */
data class OrderDto(
    val id: String?,
    val customerName: String?,
    val phone: String?,
    val address: String?,
    val note: String?,
    val paymentMethod: String?,
    val totalAmount: Double?,
    val createdAt: Long?,
    val status: String? = null,
    val items: List<OrderItemDto>?,
)

data class OrderItemDto(
    val foodId: String?,
    val dish: String?,
    val restaurant: String?,
    val unitPrice: Double?,
    val quantity: Int?,
    val imageUrl: String? = null,
)

/** Server trả { id, status } khi tạo đơn. */
data class OrderAckDto(
    val id: String?,
    val status: String?,
)
