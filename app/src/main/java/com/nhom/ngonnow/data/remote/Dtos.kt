package com.nhom.ngonnow.data.remote

// ===== NGƯỜI 1 =====
data class ProfileDto(
    val uid: String,
    val name: String,
    val phone: String,
    val email: String,
    val updatedAt: Long,
)

data class AddressDto(
    val id: String,
    val label: String,
    val line: String,
    val updatedAt: Long,
)

// File này chỉ chứa DTO của Người 1.
// NGƯỜI 2: tạo CatalogDtos.kt · NGƯỜI 3: tạo OrderDtos.kt
