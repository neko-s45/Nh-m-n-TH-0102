package com.nhom.ngonnow.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// ===== NGƯỜI 1 =====
@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val uid: String,
    val name: String,
    val phone: String,
    val email: String,
    val pendingSync: Boolean,   // true = đã sửa trên máy, chưa gửi lên server
    val updatedAt: Long,
)

@Entity(tableName = "addresses", indices = [Index("uid")])
data class AddressEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val label: String,
    val line: String,
    val pendingSync: Boolean,
    val deleted: Boolean,       // xoá mềm: giữ lại đến khi báo được cho server
    val updatedAt: Long,
)

// File này chỉ chứa phần của Người 1.
// NGƯỜI 2: tạo file riêng CatalogEntities.kt (FoodEntity, CategoryEntity, ReviewEntity)
// NGƯỜI 3: tạo file riêng OrderEntities.kt (CartItemEntity, OrderEntity, OrderItemEntity)
