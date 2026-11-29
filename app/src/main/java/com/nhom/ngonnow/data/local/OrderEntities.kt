package com.nhom.ngonnow.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** NGƯỜI 3: giỏ hàng (chỉ nằm trong Room, dùng được khi offline). */
@Entity(tableName = "cart_items", primaryKeys = ["userId", "foodId"])
data class CartItemEntity(
    val userId: String,   // giỏ hàng riêng của từng tài khoản
    val foodId: String,
    val dish: String,
    val restaurant: String,
    val unitPrice: Double,
    val imageUrl: String?,
    val quantity: Int,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Đơn hàng. syncStatus: PENDING_SYNC (chưa gửi) | SYNCED | REJECTED. */
@Entity(tableName = "orders", indices = [Index("userId"), Index("createdAt")])
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val userId: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val note: String,
    val paymentMethod: String,
    val status: String,
    val syncStatus: String,
    val summary: String, // "Cơm tấm ×1, Phở bò ×2": hiện nhanh trong danh sách
    val totalAmount: Double,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "order_items", indices = [Index("orderId")])
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val orderId: String,
    val foodId: String,
    val dish: String,
    val restaurant: String,
    val unitPrice: Double,
    val quantity: Int,
    val imageUrl: String?,
)
