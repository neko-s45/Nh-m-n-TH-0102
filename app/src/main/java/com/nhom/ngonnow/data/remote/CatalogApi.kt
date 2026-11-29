package com.nhom.ngonnow.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** NGƯỜI 2. Tạo bằng ApiClient.service(CatalogApi::class.java). /catalog chỉ cần API key, /reviews cần đăng nhập. */
interface CatalogApi {
    @GET("catalog")
    suspend fun getCatalog(): CatalogDto

    @POST("reviews")
    suspend fun postReview(@Body body: ReviewDto): Response<Unit>

    @GET("reviews/{foodId}")
    suspend fun getReviews(@Path("foodId") foodId: String): List<ReviewDto>
}
