package com.nhom.ngonnow.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.nhom.ngonnow.BuildConfig
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Retrofit dùng chung. Mọi request tự gắn:
 *  - X-API-Key: lấy từ local.properties qua BuildConfig (không nằm trong Git)
 *  - Authorization: Bearer <Firebase ID token> của người đang đăng nhập
 *
 * Mỗi người tự viết interface API của mình trong FILE RIÊNG rồi tạo bằng:
 *     ApiClient.service(CatalogApi::class.java)
 */
object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val builder = chain.request().newBuilder().header("X-API-Key", BuildConfig.API_KEY)
            currentIdToken()?.let { builder.header("Authorization", "Bearer $it") }
            chain.proceed(builder.build())
        }
        .build()

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun <T> service(api: Class<T>): T = retrofit.create(api)

    /** API của Người 1 (hồ sơ, địa chỉ). */
    fun create(): ApiService = service(ApiService::class.java)

    /** Interceptor chạy trên luồng của OkHttp nên dùng runBlocking là an toàn. */
    private fun currentIdToken(): String? = try {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) null else runBlocking { user.getIdToken(false).await().token }
    } catch (e: Exception) {
        null // chưa cấu hình Firebase hoặc đang offline và token hết hạn
    }
}
