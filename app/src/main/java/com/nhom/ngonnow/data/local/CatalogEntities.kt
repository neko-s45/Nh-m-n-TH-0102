package com.nhom.ngonnow.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** NGƯỜI 2: món ăn, khớp server/catalog.json (mỗi món thuộc một quán). */
@Entity(tableName = "foods", indices = [Index("category")])
data class FoodEntity(
    @PrimaryKey val id: String,
    val restaurant: String,
    val dish: String,
    val category: String,
    val rating: Double,
    val timeText: String,        // "20–25 phút"
    val distanceText: String,    // "1.2 km"
    val distanceKm: Double,      // để sắp xếp theo khoảng cách
    val price: Double,
    val originalPrice: Double,
    val discount: String,        // "-25%" hoặc rỗng
    val imageUrl: String?,
    val isCombo: Boolean,
    val searchText: String,      // món + quán + loại, không dấu, chữ thường: dùng để tìm kiếm
    val origin: String,          // giới thiệu theo loại món (catalog.details)
    val story: String,
    val ingredients: String,     // mỗi nguyên liệu một dòng
    val process: String,         // mỗi bước một dòng
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val icon: String,
    val sortOrder: Int,
)

/** Đánh giá. Tạo trên máy trước (synced = false), có mạng thì gửi POST /reviews. */
@Entity(tableName = "reviews", indices = [Index("foodId")])
data class ReviewEntity(
    @PrimaryKey val id: String,
    val foodId: String,
    val userId: String,
    val userName: String,
    val rating: Int,
    val text: String,
    val createdAt: Long,
    val synced: Boolean,
    val rejected: Boolean = false,
)
