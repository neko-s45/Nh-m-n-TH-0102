package com.nhom.ngonnow.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

interface ApiService {
    // ===== NGƯỜI 1: hồ sơ và địa chỉ (cần Firebase ID token) =====
    @GET("me")
    suspend fun getProfile(): ProfileDto

    @PUT("me")
    suspend fun putProfile(@Body profile: ProfileDto): ProfileDto

    @GET("me/addresses")
    suspend fun getAddresses(): List<AddressDto>

    @PUT("me/addresses/{id}")
    suspend fun putAddress(@Path("id") id: String, @Body address: AddressDto): AddressDto

    @DELETE("me/addresses/{id}")
    suspend fun deleteAddress(@Path("id") id: String)

}

// Interface này chỉ chứa API của Người 1.
// NGƯỜI 2: tạo CatalogApi.kt (GET catalog, POST reviews) · NGƯỜI 3: tạo OrderApi.kt (POST/GET orders)
// Tạo bằng ApiClient.service(CatalogApi::class.java)
