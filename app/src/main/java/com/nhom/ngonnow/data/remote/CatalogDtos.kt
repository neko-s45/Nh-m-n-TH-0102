package com.nhom.ngonnow.data.remote

/** NGƯỜI 2: khớp server/catalog.json (GET /catalog) và server.js (POST /reviews, GET /reviews/{foodId}). */
data class CatalogDto(
    val categories: List<CategoryDto>?,
    val foods: List<FoodDto>?,
    val details: Map<String, FoodDetailDto>?,   // chìa khoá là tên loại món
    val fallbackDetail: FoodDetailDto?,
)

data class CategoryDto(val name: String?, val icon: String?)

data class FoodDto(
    val id: String?,
    val restaurant: String?,
    val dish: String?,
    val category: String?,
    val rating: Double?,
    val time: String?,
    val distance: String?,
    val price: Double?,
    val originalPrice: Double?,
    val discount: String?,
    val imageUrl: String?,
    val isCombo: Boolean?,
)

data class FoodDetailDto(
    val origin: String?,
    val story: String?,
    val ingredients: List<String>?,
    val process: List<String>?,
)

/** Server cần id, foodId, text; lưu nguyên các trường còn lại và thêm userId. */
data class ReviewDto(
    val id: String?,
    val foodId: String?,
    val rating: Int?,
    val text: String?,
    val userName: String?,
    val createdAt: Long?,
    val userId: String? = null,
)
