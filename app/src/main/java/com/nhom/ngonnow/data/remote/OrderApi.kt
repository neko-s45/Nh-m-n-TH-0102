package com.nhom.ngonnow.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** NGƯỜI 3. X-API-Key và Firebase token do ApiClient tự gắn. Tạo bằng ApiClient.service(OrderApi::class.java). */
interface OrderApi {
    @GET("orders")
    suspend fun getOrders(): List<OrderDto>

    @POST("orders")
    suspend fun createOrder(@Body body: OrderDto): Response<OrderAckDto>
}
